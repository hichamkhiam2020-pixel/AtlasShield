package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.atlasDataStore: DataStore<Preferences> by preferencesDataStore(name = "atlas_prefs")

data class UserSettings(
    val themeMode: String = "DARK",
    val languageCode: String = "EN",
    val selectedGatewayId: String = "cf_standard",
    val blockAds: Boolean = true,
    val blockMalware: Boolean = true,
    val blockSocial: Boolean = false,
    val blockAdult: Boolean = false,
    val strictDns: Boolean = true,
    val ipv6Guard: Boolean = true,
    val allowLanBypass: Boolean = true,
    val mtu: Int = 1400,
    val bypassedPackages: Set<String> = emptySet(),
)

class PreferencesManager(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE = stringPreferencesKey("language_code")
        val SELECTED_GATEWAY = stringPreferencesKey("selected_gateway_id")
        val BLOCK_ADS = booleanPreferencesKey("block_ads")
        val BLOCK_MALWARE = booleanPreferencesKey("block_malware")
        val BLOCK_SOCIAL = booleanPreferencesKey("block_social")
        val BLOCK_ADULT = booleanPreferencesKey("block_adult")
        val STRICT_DNS = booleanPreferencesKey("strict_dns")
        val IPV6_GUARD = booleanPreferencesKey("ipv6_guard")
        val ALLOW_LAN_BYPASS = booleanPreferencesKey("allow_lan_bypass")
        val MTU = intPreferencesKey("mtu")
        val BYPASSED_PACKAGES = stringSetPreferencesKey("bypassed_packages")
    }

    val settingsFlow: Flow<UserSettings> = context.atlasDataStore.data.map { prefs ->
        UserSettings(
            themeMode = prefs[Keys.THEME_MODE] ?: "DARK",
            languageCode = prefs[Keys.LANGUAGE] ?: "EN",
            selectedGatewayId = prefs[Keys.SELECTED_GATEWAY] ?: "cf_standard",
            blockAds = prefs[Keys.BLOCK_ADS] ?: true,
            blockMalware = prefs[Keys.BLOCK_MALWARE] ?: true,
            blockSocial = prefs[Keys.BLOCK_SOCIAL] ?: false,
            blockAdult = prefs[Keys.BLOCK_ADULT] ?: false,
            strictDns = prefs[Keys.STRICT_DNS] ?: true,
            ipv6Guard = prefs[Keys.IPV6_GUARD] ?: true,
            allowLanBypass = prefs[Keys.ALLOW_LAN_BYPASS] ?: true,
            mtu = prefs[Keys.MTU] ?: 1400,
            bypassedPackages = prefs[Keys.BYPASSED_PACKAGES] ?: emptySet(),
        )
    }

    suspend fun setThemeMode(mode: String) {
        context.atlasDataStore.edit { it[Keys.THEME_MODE] = mode }
    }

    suspend fun setLanguage(code: String) {
        context.atlasDataStore.edit { it[Keys.LANGUAGE] = code }
    }

    suspend fun setSelectedGateway(id: String) {
        context.atlasDataStore.edit { it[Keys.SELECTED_GATEWAY] = id }
    }

    suspend fun setBlockAds(enabled: Boolean) {
        context.atlasDataStore.edit { it[Keys.BLOCK_ADS] = enabled }
    }

    suspend fun setBlockMalware(enabled: Boolean) {
        context.atlasDataStore.edit { it[Keys.BLOCK_MALWARE] = enabled }
    }

    suspend fun setBlockSocial(enabled: Boolean) {
        context.atlasDataStore.edit { it[Keys.BLOCK_SOCIAL] = enabled }
    }

    suspend fun setBlockAdult(enabled: Boolean) {
        context.atlasDataStore.edit { it[Keys.BLOCK_ADULT] = enabled }
    }

    suspend fun setStrictDns(enabled: Boolean) {
        context.atlasDataStore.edit { it[Keys.STRICT_DNS] = enabled }
    }

    suspend fun setIpv6Guard(enabled: Boolean) {
        context.atlasDataStore.edit { it[Keys.IPV6_GUARD] = enabled }
    }

    suspend fun setAllowLanBypass(enabled: Boolean) {
        context.atlasDataStore.edit { it[Keys.ALLOW_LAN_BYPASS] = enabled }
    }

    suspend fun setMtu(mtu: Int) {
        context.atlasDataStore.edit { it[Keys.MTU] = mtu }
    }

    suspend fun addBypassedPackage(pkg: String) {
        val clean = pkg.trim()
        if (clean.isEmpty()) return
        context.atlasDataStore.edit { prefs ->
            val current = prefs[Keys.BYPASSED_PACKAGES] ?: emptySet()
            prefs[Keys.BYPASSED_PACKAGES] = current + clean
        }
    }

    suspend fun removeBypassedPackage(pkg: String) {
        context.atlasDataStore.edit { prefs ->
            val current = prefs[Keys.BYPASSED_PACKAGES] ?: emptySet()
            prefs[Keys.BYPASSED_PACKAGES] = current - pkg
        }
    }
}
