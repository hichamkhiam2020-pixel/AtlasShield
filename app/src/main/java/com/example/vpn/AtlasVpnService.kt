package com.example.vpn

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.core.app.NotificationCompat
import com.example.AtlasShieldApp
import com.example.MainActivity
import com.example.R
import com.example.data.local.UserSettings
import com.example.data.repository.AtlasRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.util.concurrent.atomic.AtomicBoolean

class AtlasVpnService : VpnService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var vpnInterface: ParcelFileDescriptor? = null
    private var tunnelJob: Job? = null
    private var configJob: Job? = null
    private val isRunning = AtomicBoolean(false)

    @Volatile
    private var activeSettings = UserSettings()

    @Volatile
    private var customBlockedDomains: Set<String> = emptySet()

    @Volatile
    private var customAllowedDomains: Set<String> = emptySet()

    @Volatile
    private var upstreamDnsIp: String = "1.1.1.1"

    @Volatile
    private var upstreamDnsName: String = "Cloudflare Fast"

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_DISCONNECT -> {
                stopVpn()
                return START_NOT_STICKY
            }
            ACTION_CONNECT, null -> {
                val gwName = intent?.getStringExtra(EXTRA_GATEWAY_NAME) ?: upstreamDnsName
                val gwIp = intent?.getStringExtra(EXTRA_GATEWAY_IP) ?: upstreamDnsIp
                upstreamDnsName = gwName
                upstreamDnsIp = if (AtlasRepository.isValidIpv4(gwIp)) gwIp else "1.1.1.1"
                startVpn()
                return START_STICKY
            }
            else -> return START_NOT_STICKY
        }
    }

    private fun startVpn() {
        createNotificationChannel()
        startForegroundSafe(
            buildNotification(
                title = getString(R.string.vpn_notification_title_connecting),
                content = "$upstreamDnsName ($upstreamDnsIp)",
            )
        )
        VpnRuntimeState.setConnecting(upstreamDnsName, upstreamDnsIp)

        // Tear down existing tunnel cleanly before establishing a new one
        tunnelJob?.cancel()
        closeInterface()

        val repo = (application as AtlasShieldApp).repository
        observeLiveRules(repo)

        tunnelJob = serviceScope.launch {
            try {
                val settings = repo.settings.first()
                activeSettings = settings

                val builder = Builder()
                    .setSession("AtlasShield • $upstreamDnsName")
                    .setMtu(settings.mtu.coerceIn(1280, 1500))
                    .addAddress(VIRTUAL_IPV4_CLIENT, 24)
                    .addDnsServer(upstreamDnsIp)
                    .addRoute(upstreamDnsIp, 32)
                    .setBlocking(true)

                // Always exclude AtlasShield itself to prevent routing loops
                runCatching { builder.addDisallowedApplication(packageName) }

                // Apply user-configured bypassed packages
                for (pkg in settings.bypassedPackages) {
                    runCatching { builder.addDisallowedApplication(pkg) }
                }

                if (settings.allowLanBypass) {
                    builder.allowBypass()
                }

                // Optional IPv6 DNS blackhole route to prevent silent DNS leaks on IPv6-only queries
                if (settings.ipv6Guard) {
                    runCatching {
                        builder.addAddress("fd00:10:8::2", 64)
                    }
                }

                val pfd = builder.establish()
                if (pfd == null) {
                    VpnRuntimeState.setError("Could not establish VPN tunnel interface.")
                    stopVpn()
                    return@launch
                }

                vpnInterface = pfd
                isRunning.set(true)
                VpnRuntimeState.setConnected(upstreamDnsName, upstreamDnsIp)

                updateNotification(
                    title = getString(R.string.vpn_notification_title_connected),
                    content = "$upstreamDnsName • $upstreamDnsIp",
                )

                runDnsPacketLoop(pfd, repo)
            } catch (e: Exception) {
                if (isActive && isRunning.get()) {
                    VpnRuntimeState.setError(e.message ?: "VPN tunnel error")
                }
                stopVpn()
            }
        }
    }

    private fun observeLiveRules(repo: AtlasRepository) {
        configJob?.cancel()
        configJob = serviceScope.launch {
            launch {
                repo.settings.collect { activeSettings = it }
            }
            launch {
                repo.domainRules.collect { rules ->
                    customBlockedDomains = rules.filter { it.isBlocked }.map { it.domain }.toSet()
                    customAllowedDomains = rules.filter { !it.isBlocked }.map { it.domain }.toSet()
                }
            }
        }
    }

    private suspend fun runDnsPacketLoop(
        pfd: ParcelFileDescriptor,
        repo: AtlasRepository,
    ) {
        val input = FileInputStream(pfd.fileDescriptor)
        val output = FileOutputStream(pfd.fileDescriptor)
        val buffer = ByteArray(32767)
        val writeLock = Any()

        val upstreamAddress = InetAddress.getByName(upstreamDnsIp)

        while (isRunning.get() && serviceScope.isActive) {
            val readLen = try {
                input.read(buffer)
            } catch (_: Exception) {
                break
            }
            if (readLen <= 0) continue

            val request = DnsPacketHelper.parseIpv4UdpDnsRequest(buffer, readLen) ?: continue
            val settings = activeSettings
            val decision = DnsBlocklist.evaluate(
                domain = request.domain,
                blockAds = settings.blockAds,
                blockMalware = settings.blockMalware,
                blockSocial = settings.blockSocial,
                blockAdult = settings.blockAdult,
                customBlocked = customBlockedDomains,
                customAllowed = customAllowedDomains,
            )

            if (decision.blocked) {
                val nxPayload = DnsPacketHelper.buildNxDomainDnsResponse(request)
                val respPacket = DnsPacketHelper.buildIpv4UdpResponsePacket(request, nxPayload)
                synchronized(writeLock) {
                    runCatching {
                        output.write(respPacket)
                        output.flush()
                    }
                }
                VpnRuntimeState.addTraffic(
                    outDelta = readLen.toLong(),
                    inDelta = respPacket.size.toLong(),
                    blocked = true,
                )
                serviceScope.launch {
                    repo.recordDnsLog(
                        domain = request.domain,
                        isBlocked = true,
                        reason = decision.reason,
                        resolverIp = "sinkhole",
                        latencyMs = 0,
                    )
                }
            } else {
                serviceScope.launch {
                    val startNs = System.nanoTime()
                    val dnsResp = forwardDnsQuery(request.dnsPayload, upstreamAddress)
                    val latencyMs = ((System.nanoTime() - startNs) / 1_000_000L).toInt().coerceAtLeast(1)
                    if (dnsResp != null && isRunning.get()) {
                        val respPacket = DnsPacketHelper.buildIpv4UdpResponsePacket(request, dnsResp)
                        synchronized(writeLock) {
                            runCatching {
                                output.write(respPacket)
                                output.flush()
                            }
                        }
                        VpnRuntimeState.addTraffic(
                            outDelta = readLen.toLong(),
                            inDelta = respPacket.size.toLong(),
                            blocked = false,
                        )
                        repo.recordDnsLog(
                            domain = request.domain,
                            isBlocked = false,
                            reason = decision.reason,
                            resolverIp = upstreamDnsIp,
                            latencyMs = latencyMs,
                        )
                    }
                }
            }
        }
    }

    private fun forwardDnsQuery(queryPayload: ByteArray, upstream: InetAddress): ByteArray? {
        return try {
            DatagramSocket().use { socket ->
                if (!protect(socket)) return null
                socket.soTimeout = 3000
                val sendPacket = DatagramPacket(queryPayload, queryPayload.size, upstream, 53)
                socket.send(sendPacket)
                val recvBuf = ByteArray(4096)
                val recvPacket = DatagramPacket(recvBuf, recvBuf.size)
                socket.receive(recvPacket)
                recvBuf.copyOfRange(0, recvPacket.length)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun stopVpn() {
        isRunning.set(false)
        tunnelJob?.cancel()
        configJob?.cancel()
        closeInterface()
        VpnRuntimeState.setDisconnected()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun closeInterface() {
        runCatching { vpnInterface?.close() }
        vpnInterface = null
    }

    override fun onRevoke() {
        stopVpn()
        super.onRevoke()
    }

    override fun onDestroy() {
        isRunning.set(false)
        closeInterface()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.vpn_notification_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = getString(R.string.vpn_notification_channel_desc)
                setShowBadge(false)
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(title: String, content: String): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val disconnectIntent = Intent(this, AtlasVpnService::class.java).apply {
            action = ACTION_DISCONNECT
        }
        val disconnectPending = PendingIntent.getService(
            this,
            1,
            disconnectIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_shield)
            .setContentTitle(title)
            .setContentText(content)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openPending)
            .addAction(
                0,
                getString(R.string.vpn_notification_action_disconnect),
                disconnectPending,
            )
            .build()
    }

    private fun startForegroundSafe(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun updateNotification(title: String, content: String) {
        val nm = getSystemService(NotificationManager::class.java)
        nm.notify(NOTIFICATION_ID, buildNotification(title, content))
    }

    companion object {
        const val ACTION_CONNECT = "com.example.atlasshield.ACTION_CONNECT"
        const val ACTION_DISCONNECT = "com.example.atlasshield.ACTION_DISCONNECT"
        const val EXTRA_GATEWAY_NAME = "extra_gateway_name"
        const val EXTRA_GATEWAY_IP = "extra_gateway_ip"
        private const val VIRTUAL_IPV4_CLIENT = "10.8.0.2"
        private const val CHANNEL_ID = "atlasshield_vpn_channel"
        private const val NOTIFICATION_ID = 4201

        fun start(context: Context, gatewayName: String, gatewayIp: String) {
            val intent = Intent(context, AtlasVpnService::class.java).apply {
                action = ACTION_CONNECT
                putExtra(EXTRA_GATEWAY_NAME, gatewayName)
                putExtra(EXTRA_GATEWAY_IP, gatewayIp)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, AtlasVpnService::class.java).apply {
                action = ACTION_DISCONNECT
            }
            context.startService(intent)
        }
    }
}
