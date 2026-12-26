package com.example.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.AtlasShieldApp
import com.example.data.local.CustomProfileEntity
import com.example.data.local.DnsLogEntity
import com.example.data.local.DomainRuleEntity
import com.example.data.local.UserSettings
import com.example.data.model.BuiltInGateways
import com.example.data.model.DnsGateway
import com.example.data.model.GatewayCategory
import com.example.data.model.PublicIpInfo
import com.example.data.repository.AtlasRepository
import com.example.vpn.AtlasVpnService
import com.example.vpn.VpnRuntimeState
import com.example.vpn.VpnStatus
import com.example.vpn.VpnTelemetry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class AtlasUiState(
    val settings: UserSettings = UserSettings(),
    val telemetry: VpnTelemetry = VpnTelemetry(),
    val publicIp: PublicIpInfo = PublicIpInfo(
        ip = "...",
        city = "",
        country = "",
        countryCode = "",
        isp = "",
        isLoaded = false,
    ),
    val isRefreshingIp: Boolean = false,
    val gateways: List<DnsGateway> = BuiltInGateways.list,
    val activeGateway: DnsGateway = BuiltInGateways.default(),
    val latencyMap: Map<String, Int?> = emptyMap(),
    val isScanningLatency: Boolean = false,
    val customProfiles: List<CustomProfileEntity> = emptyList(),
    val domainRules: List<DomainRuleEntity> = emptyList(),
    val dnsLogs: List<DnsLogEntity> = emptyList(),
)

class AtlasViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: AtlasRepository = (application as AtlasShieldApp).repository

    private val _publicIp = MutableStateFlow(
        PublicIpInfo(ip = "...", city = "", country = "", countryCode = "", isp = "", isLoaded = false)
    )
    private val _isRefreshingIp = MutableStateFlow(false)
    private val _latencyMap = MutableStateFlow<Map<String, Int?>>(emptyMap())
    private val _isScanningLatency = MutableStateFlow(false)
    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    val uiState: StateFlow<AtlasUiState> = combine(
        repository.settings,
        VpnRuntimeState.telemetry,
        repository.customProfiles,
        repository.domainRules,
        repository.dnsLogs,
    ) { settings, telemetry, profiles, rules, logs ->
        val customGateways = profiles.map { p ->
            DnsGateway(
                id = "custom_${p.id}",
                name = p.name,
                ip = p.dnsIp,
                region = p.regionLabel,
                countryCode = if (p.isImportedConf) "WG" else "CS",
                category = GatewayCategory.CUSTOM,
                badges = if (p.isImportedConf) listOf(".conf", "Vault") else listOf("Custom"),
                isCustom = true,
                customProfileId = p.id,
                isImportedConf = p.isImportedConf,
            )
        }
        val allGateways = BuiltInGateways.list + customGateways
        val selected = allGateways.find { it.id == settings.selectedGatewayId }
            ?: BuiltInGateways.default()

        AtlasUiState(
            settings = settings,
            telemetry = telemetry,
            customProfiles = profiles,
            domainRules = rules,
            dnsLogs = logs,
            gateways = allGateways,
            activeGateway = selected,
        )
    }.combine(
        combine(_publicIp, _isRefreshingIp, _latencyMap, _isScanningLatency) { ip, refreshing, lat, scanning ->
            Tuple4(ip, refreshing, lat, scanning)
        }
    ) { base, extras ->
        base.copy(
            publicIp = extras.a,
            isRefreshingIp = extras.b,
            latencyMap = extras.c,
            isScanningLatency = extras.d,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AtlasUiState(),
    )

    init {
        refreshPublicIp()
    }

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }

    fun postMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun refreshPublicIp() {
        if (_isRefreshingIp.value) return
        viewModelScope.launch {
            _isRefreshingIp.value = true
            val info = repository.fetchPublicIpInfo()
            _publicIp.value = info
            _isRefreshingIp.value = false
        }
    }

    fun scanAllLatencies() {
        if (_isScanningLatency.value) return
        viewModelScope.launch {
            _isScanningLatency.value = true
            val currentGateways = uiState.value.gateways
            val results = currentGateways.map { gw ->
                async(Dispatchers.IO) {
                    gw.id to repository.measureGatewayLatencyMs(gw.ip)
                }
            }.awaitAll().toMap()
            _latencyMap.value = results
            _isScanningLatency.value = false
        }
    }

    fun selectGateway(gateway: DnsGateway) {
        viewModelScope.launch {
            repository.setSelectedGateway(gateway.id)
            // If currently connected, seamlessly restart tunnel with the new DNS resolver
            if (VpnRuntimeState.telemetry.value.status == VpnStatus.CONNECTED) {
                AtlasVpnService.start(getApplication(), gateway.name, gateway.ip)
            }
        }
    }

    fun connectVpn(context: Context) {
        val active = uiState.value.activeGateway
        AtlasVpnService.start(context.applicationContext, active.name, active.ip)
    }

    fun disconnectVpn(context: Context) {
        AtlasVpnService.stop(context.applicationContext)
    }

    fun addCustomGateway(name: String, ip: String, region: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            val id = repository.addCustomProfile(name = name, dnsIp = ip, regionLabel = region)
            repository.setSelectedGateway("custom_$id")
            onSuccess()
        }
    }

    fun importWireGuardConf(context: Context, uri: Uri, savedMessage: String) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val fileName = uri.lastPathSegment?.substringAfterLast('/')
                        ?.removeSuffix(".conf")
                        ?.take(28)
                        ?.ifBlank { "Imported Tunnel" } ?: "Imported Tunnel"
                    val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use {
                        it.readText()
                    }.orEmpty()
                    val (extractedDns, endpoint, _) = AtlasRepository.extractEndpointFromWireGuardConf(raw)
                    Triple(fileName, extractedDns ?: "1.1.1.1", (endpoint ?: "WireGuard Vault") to raw)
                }.getOrNull()
            }
            if (result != null) {
                val (name, dnsIp, meta) = result
                repository.addCustomProfile(
                    name = name,
                    dnsIp = dnsIp,
                    regionLabel = meta.first,
                    isImportedConf = true,
                    rawConfig = meta.second,
                )
                postMessage(savedMessage)
            } else {
                postMessage("Unable to read configuration file")
            }
        }
    }

    fun deleteCustomProfile(id: Long) {
        viewModelScope.launch {
            repository.deleteCustomProfile(id)
            if (uiState.value.settings.selectedGatewayId == "custom_$id") {
                repository.setSelectedGateway(BuiltInGateways.default().id)
            }
        }
    }

    fun setBlockAds(enabled: Boolean) = viewModelScope.launch { repository.setBlockAds(enabled) }
    fun setBlockMalware(enabled: Boolean) = viewModelScope.launch { repository.setBlockMalware(enabled) }
    fun setBlockSocial(enabled: Boolean) = viewModelScope.launch { repository.setBlockSocial(enabled) }
    fun setBlockAdult(enabled: Boolean) = viewModelScope.launch { repository.setBlockAdult(enabled) }

    fun setDomainRule(domain: String, isBlocked: Boolean) = viewModelScope.launch {
        repository.setDomainRule(domain, isBlocked)
    }

    fun deleteDomainRule(id: Long) = viewModelScope.launch {
        repository.deleteDomainRule(id)
    }

    fun clearLogs(toastMsg: String) = viewModelScope.launch {
        repository.clearDnsLogs()
        postMessage(toastMsg)
    }

    fun resetStats(toastMsg: String) {
        VpnRuntimeState.resetStats()
        postMessage(toastMsg)
    }

    fun setThemeMode(mode: String) = viewModelScope.launch { repository.setThemeMode(mode) }
    fun setLanguage(code: String) = viewModelScope.launch { repository.setLanguage(code) }
    fun setStrictDns(enabled: Boolean) = viewModelScope.launch { repository.setStrictDns(enabled) }
    fun setIpv6Guard(enabled: Boolean) = viewModelScope.launch { repository.setIpv6Guard(enabled) }
    fun setAllowLanBypass(enabled: Boolean) = viewModelScope.launch { repository.setAllowLanBypass(enabled) }
    fun setMtu(mtu: Int) = viewModelScope.launch { repository.setMtu(mtu) }
    fun addBypassedPackage(pkg: String) = viewModelScope.launch { repository.addBypassedPackage(pkg) }
    fun removeBypassedPackage(pkg: String) = viewModelScope.launch { repository.removeBypassedPackage(pkg) }

    private data class Tuple4<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
}
