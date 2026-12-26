package com.example.data.repository

import com.example.data.local.AtlasDao
import com.example.data.local.CustomProfileEntity
import com.example.data.local.DnsLogEntity
import com.example.data.local.DomainRuleEntity
import com.example.data.local.PreferencesManager
import com.example.data.local.UserSettings
import com.example.data.model.PublicIpInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.TimeUnit

class AtlasRepository(
    private val dao: AtlasDao,
    private val preferencesManager: PreferencesManager,
) {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .build()

    val settings: Flow<UserSettings> = preferencesManager.settingsFlow
    val customProfiles: Flow<List<CustomProfileEntity>> = dao.observeProfiles()
    val domainRules: Flow<List<DomainRuleEntity>> = dao.observeDomainRules()
    val dnsLogs: Flow<List<DnsLogEntity>> = dao.observeDnsLogs()

    suspend fun setThemeMode(mode: String) = preferencesManager.setThemeMode(mode)
    suspend fun setLanguage(code: String) = preferencesManager.setLanguage(code)
    suspend fun setSelectedGateway(id: String) = preferencesManager.setSelectedGateway(id)
    suspend fun setBlockAds(enabled: Boolean) = preferencesManager.setBlockAds(enabled)
    suspend fun setBlockMalware(enabled: Boolean) = preferencesManager.setBlockMalware(enabled)
    suspend fun setBlockSocial(enabled: Boolean) = preferencesManager.setBlockSocial(enabled)
    suspend fun setBlockAdult(enabled: Boolean) = preferencesManager.setBlockAdult(enabled)
    suspend fun setStrictDns(enabled: Boolean) = preferencesManager.setStrictDns(enabled)
    suspend fun setIpv6Guard(enabled: Boolean) = preferencesManager.setIpv6Guard(enabled)
    suspend fun setAllowLanBypass(enabled: Boolean) = preferencesManager.setAllowLanBypass(enabled)
    suspend fun setMtu(mtu: Int) = preferencesManager.setMtu(mtu)
    suspend fun addBypassedPackage(pkg: String) = preferencesManager.addBypassedPackage(pkg)
    suspend fun removeBypassedPackage(pkg: String) = preferencesManager.removeBypassedPackage(pkg)

    suspend fun addCustomProfile(
        name: String,
        dnsIp: String,
        regionLabel: String,
        isImportedConf: Boolean = false,
        rawConfig: String = "",
    ): Long = dao.insertProfile(
        CustomProfileEntity(
            name = name.trim(),
            dnsIp = dnsIp.trim(),
            regionLabel = regionLabel.trim().ifBlank { "Custom" },
            isImportedConf = isImportedConf,
            rawConfig = rawConfig,
        )
    )

    suspend fun deleteCustomProfile(id: Long) = dao.deleteProfile(id)

    suspend fun setDomainRule(domain: String, isBlocked: Boolean) {
        val clean = domain.trim().lowercase().removePrefix("https://").removePrefix("http://")
            .substringBefore("/").trimEnd('.')
        if (clean.isEmpty()) return
        dao.deleteRuleByDomain(clean)
        dao.insertDomainRule(DomainRuleEntity(domain = clean, isBlocked = isBlocked))
    }

    suspend fun deleteDomainRule(id: Long) = dao.deleteDomainRule(id)

    suspend fun getDomainRulesOnce(): List<DomainRuleEntity> = dao.getDomainRulesOnce()

    suspend fun recordDnsLog(
        domain: String,
        isBlocked: Boolean,
        reason: String,
        resolverIp: String,
        latencyMs: Int,
    ) {
        dao.insertDnsLog(
            DnsLogEntity(
                domain = domain,
                isBlocked = isBlocked,
                reason = reason,
                resolverIp = resolverIp,
                latencyMs = latencyMs,
            )
        )
        dao.trimOldLogs()
    }

    suspend fun clearDnsLogs() = dao.clearAllLogs()

    /**
     * Fetches the device's real public IP and ISP info via HTTPS with graceful offline fallback.
     */
    suspend fun fetchPublicIpInfo(): PublicIpInfo = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url("https://ipwho.is/")
                .header("User-Agent", "AtlasShield-Android/1.0")
                .build()
            httpClient.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (response.isSuccessful && body.isNotBlank()) {
                    val json = JSONObject(body)
                    if (json.optBoolean("success", true)) {
                        val connection = json.optJSONObject("connection")
                        return@withContext PublicIpInfo(
                            ip = json.optString("ip", "Unknown"),
                            city = json.optString("city", ""),
                            country = json.optString("country", ""),
                            countryCode = json.optString("country_code", ""),
                            isp = connection?.optString("isp", "") ?: json.optString("isp", ""),
                            isLoaded = true,
                            isOffline = false,
                        )
                    }
                }
            }
        } catch (_: Exception) {
            // Fall through to fallback endpoint
        }

        try {
            val fallbackReq = Request.Builder()
                .url("https://api.ipify.org?format=json")
                .build()
            httpClient.newCall(fallbackReq).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (response.isSuccessful && body.isNotBlank()) {
                    val json = JSONObject(body)
                    return@withContext PublicIpInfo(
                        ip = json.optString("ip", "Unavailable"),
                        city = "",
                        country = "",
                        countryCode = "",
                        isp = "",
                        isLoaded = true,
                        isOffline = false,
                    )
                }
            }
        } catch (_: Exception) {
            // Offline
        }

        PublicIpInfo(
            ip = "Offline / Local",
            city = "",
            country = "",
            countryCode = "",
            isp = "No internet reachability",
            isLoaded = true,
            isOffline = true,
        )
    }

    /**
     * Measures real TCP port 53 connect latency (ms) to a DNS gateway.
     * Returns null if unreachable within timeout.
     */
    suspend fun measureGatewayLatencyMs(ip: String): Int? = withContext(Dispatchers.IO) {
        val ports = intArrayOf(53, 443)
        for (port in ports) {
            try {
                val start = System.nanoTime()
                Socket().use { socket ->
                    socket.connect(InetSocketAddress(ip, port), 1500)
                }
                val elapsedMs = ((System.nanoTime() - start) / 1_000_000L).toInt()
                return@withContext elapsedMs.coerceAtLeast(1)
            } catch (_: Exception) {
                // Try fallback port
            }
        }
        null
    }

    companion object {
        fun isValidIpv4(ip: String): Boolean {
            val trimmed = ip.trim()
            val parts = trimmed.split(".")
            if (parts.size != 4) return false
            return parts.all { part ->
                part.isNotEmpty() && part.length <= 3 && part.all { it.isDigit() } &&
                    (part.toIntOrNull() in 0..255)
            }
        }

        fun extractEndpointFromWireGuardConf(confText: String): Triple<String?, String?, String?> {
            var dnsIp: String? = null
            var endpointHost: String? = null
            for (line in confText.lineSequence()) {
                val clean = line.trim()
                if (clean.startsWith("#") || clean.isEmpty()) continue
                if (clean.startsWith("DNS", ignoreCase = true) && clean.contains("=")) {
                    val value = clean.substringAfter("=").split(",").firstOrNull()?.trim()
                    if (value != null && isValidIpv4(value)) dnsIp = value
                } else if (clean.startsWith("Endpoint", ignoreCase = true) && clean.contains("=")) {
                    endpointHost = clean.substringAfter("=").trim()
                }
            }
            return Triple(dnsIp, endpointHost, null)
        }
    }
}
