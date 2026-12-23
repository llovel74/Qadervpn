package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppLanguage
import com.example.data.model.DnsPreset
import com.example.data.model.GamingProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.qaderDataStore: DataStore<Preferences> by preferencesDataStore(name = "qadervpn_prefs")

data class UserPreferences(
    val language: AppLanguage = AppLanguage.PERSIAN,
    val selectedServerId: Long? = null,
    val autoSyncEnabled: Boolean = true,
    val autoSyncIntervalHours: Int = 24,
    val lastGlobalSyncMillis: Long? = null,
    val dnsPreset: DnsPreset = DnsPreset.CLOUDFLARE,
    val customDnsIp: String = "",
    val mtu: Int = 1280,
    val splitTunnelCodm: Boolean = false,
    val autoReconnect: Boolean = true,
    val gamingModeActive: Boolean = false,
    val activeGamingProfile: GamingProfile = GamingProfile.LOW_LATENCY,
    val preferredCodmPackage: String = "com.activision.callofduty.shooter"
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("app_language")
        val SELECTED_SERVER_ID = longPreferencesKey("selected_server_id")
        val AUTO_SYNC_ENABLED = booleanPreferencesKey("auto_sync_enabled")
        val AUTO_SYNC_INTERVAL_HOURS = intPreferencesKey("auto_sync_interval_hours")
        val LAST_GLOBAL_SYNC = longPreferencesKey("last_global_sync_millis")
        val DNS_PRESET = stringPreferencesKey("dns_preset")
        val CUSTOM_DNS_IP = stringPreferencesKey("custom_dns_ip")
        val MTU = intPreferencesKey("vpn_mtu")
        val SPLIT_TUNNEL_CODM = booleanPreferencesKey("split_tunnel_codm")
        val AUTO_RECONNECT = booleanPreferencesKey("auto_reconnect")
        val GAMING_MODE_ACTIVE = booleanPreferencesKey("gaming_mode_active")
        val GAMING_PROFILE = stringPreferencesKey("gaming_profile")
        val CODM_PACKAGE = stringPreferencesKey("codm_package")
    }

    val preferencesFlow: Flow<UserPreferences> = context.qaderDataStore.data.map { prefs ->
        val rawSelectedId = prefs[Keys.SELECTED_SERVER_ID] ?: -1L
        UserPreferences(
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE] ?: AppLanguage.PERSIAN.code),
            selectedServerId = if (rawSelectedId > 0L) rawSelectedId else null,
            autoSyncEnabled = prefs[Keys.AUTO_SYNC_ENABLED] ?: true,
            autoSyncIntervalHours = prefs[Keys.AUTO_SYNC_INTERVAL_HOURS] ?: 24,
            lastGlobalSyncMillis = prefs[Keys.LAST_GLOBAL_SYNC],
            dnsPreset = DnsPreset.fromId(prefs[Keys.DNS_PRESET] ?: DnsPreset.CLOUDFLARE.id),
            customDnsIp = prefs[Keys.CUSTOM_DNS_IP] ?: "",
            mtu = (prefs[Keys.MTU] ?: 1280).coerceIn(1280, 1500),
            splitTunnelCodm = prefs[Keys.SPLIT_TUNNEL_CODM] ?: false,
            autoReconnect = prefs[Keys.AUTO_RECONNECT] ?: true,
            gamingModeActive = prefs[Keys.GAMING_MODE_ACTIVE] ?: false,
            activeGamingProfile = GamingProfile.fromId(prefs[Keys.GAMING_PROFILE] ?: GamingProfile.LOW_LATENCY.id),
            preferredCodmPackage = prefs[Keys.CODM_PACKAGE] ?: "com.activision.callofduty.shooter"
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.qaderDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setSelectedServerId(id: Long?) {
        context.qaderDataStore.edit { it[Keys.SELECTED_SERVER_ID] = id ?: -1L }
    }

    suspend fun setAutoSync(enabled: Boolean, intervalHours: Int) {
        context.qaderDataStore.edit {
            it[Keys.AUTO_SYNC_ENABLED] = enabled
            it[Keys.AUTO_SYNC_INTERVAL_HOURS] = intervalHours
        }
    }

    suspend fun setLastGlobalSync(timestampMillis: Long) {
        context.qaderDataStore.edit { it[Keys.LAST_GLOBAL_SYNC] = timestampMillis }
    }

    suspend fun setDns(preset: DnsPreset, customIp: String = "") {
        context.qaderDataStore.edit {
            it[Keys.DNS_PRESET] = preset.id
            it[Keys.CUSTOM_DNS_IP] = customIp.trim()
        }
    }

    suspend fun setMtu(mtu: Int) {
        context.qaderDataStore.edit { it[Keys.MTU] = mtu.coerceIn(1280, 1500) }
    }

    suspend fun setSplitTunnelCodm(enabled: Boolean) {
        context.qaderDataStore.edit { it[Keys.SPLIT_TUNNEL_CODM] = enabled }
    }

    suspend fun setAutoReconnect(enabled: Boolean) {
        context.qaderDataStore.edit { it[Keys.AUTO_RECONNECT] = enabled }
    }

    suspend fun setGamingModeActive(active: Boolean) {
        context.qaderDataStore.edit { it[Keys.GAMING_MODE_ACTIVE] = active }
    }

    suspend fun setGamingProfile(profile: GamingProfile) {
        context.qaderDataStore.edit {
            it[Keys.GAMING_PROFILE] = profile.id
            it[Keys.MTU] = profile.defaultMtu
            it[Keys.DNS_PRESET] = profile.recommendedDns.id
        }
    }

    suspend fun resetAll() {
        context.qaderDataStore.edit { it.clear() }
    }
}
