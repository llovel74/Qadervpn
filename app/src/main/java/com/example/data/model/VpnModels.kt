package com.example.data.model

enum class AppLanguage(val code: String, val displayName: String, val isRtl: Boolean) {
    PERSIAN("fa", "فارسی", true),
    ENGLISH("en", "English", false);

    companion object {
        fun fromCode(code: String): AppLanguage = entries.firstOrNull { it.code == code } ?: PERSIAN
    }
}

enum class VpnProtocol(
    val shortLabel: String,
    val fullName: String,
    val requiresExternalCore: Boolean
) {
    WIREGUARD("WG", "WireGuard", true),
    VLESS("VLESS", "VLESS", true),
    VMESS("VMESS", "VMess", true),
    V2RAY("V2RAY", "V2Ray", true),
    TROJAN("TROJAN", "Trojan", true),
    SHADOWSOCKS("SS", "Shadowsocks", true),
    SOCKS5("SOCKS5", "SOCKS5", false),
    OPENVPN("OVPN", "OpenVPN", true),
    UNKNOWN("CFG", "Unknown", true);

    companion object {
        fun fromName(value: String): VpnProtocol =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) || it.shortLabel.equals(value, ignoreCase = true) }
                ?: UNKNOWN
    }
}

enum class GamingProfile(
    val id: String,
    val defaultMtu: Int,
    val recommendedDns: DnsPreset
) {
    BALANCED("balanced", 1420, DnsPreset.CLOUDFLARE),
    LOW_LATENCY("low_latency", 1280, DnsPreset.CLOUDFLARE),
    STABILITY("stability", 1360, DnsPreset.GOOGLE),
    BATTERY_SAVER("battery_saver", 1400, DnsPreset.QUAD9);

    companion object {
        fun fromId(id: String): GamingProfile = entries.firstOrNull { it.id == id } ?: LOW_LATENCY
    }
}

enum class DnsPreset(val id: String, val primaryIp: String, val secondaryIp: String, val label: String) {
    CLOUDFLARE("cloudflare", "1.1.1.1", "1.0.0.1", "Cloudflare Gaming (1.1.1.1)"),
    GOOGLE("google", "8.8.8.8", "8.8.4.4", "Google DNS (8.8.8.8)"),
    QUAD9("quad9", "9.9.9.9", "149.112.112.112", "Quad9 Secure (9.9.9.9)"),
    OPENDNS("opendns", "208.67.222.222", "208.67.220.220", "OpenDNS (208.67.222.222)");

    companion object {
        fun fromId(id: String): DnsPreset = entries.firstOrNull { it.id == id } ?: CLOUDFLARE
    }
}

sealed interface ConnectionState {
    data object Disconnected : ConnectionState
    data class Connecting(val serverName: String) : ConnectionState
    data class Connected(
        val serverId: Long,
        val serverName: String,
        val protocol: VpnProtocol,
        val host: String,
        val port: Int,
        val connectedAtMillis: Long,
        val mtu: Int,
        val dnsIp: String,
        val splitTunnelCodm: Boolean,
        val nativeCoreNoteRequired: Boolean
    ) : ConnectionState
    data class Error(val message: String) : ConnectionState
}

data class ParsedServerConfig(
    val name: String,
    val protocol: VpnProtocol,
    val host: String,
    val port: Int,
    val countryCode: String = "UN",
    val countryName: String = "Global",
    val sniOrSecurity: String = "",
    val rawConfig: String
)

data class NetworkProbeResult(
    val isReachable: Boolean,
    val pingMs: Int?,
    val jitterMs: Int?,
    val packetLossPercent: Int,
    val stabilityScore: Int,
    val testedAtMillis: Long = System.currentTimeMillis()
)

data class LiveTunnelMetrics(
    val downloadBps: Long = 0L,
    val uploadBps: Long = 0L,
    val totalRxBytes: Long = 0L,
    val totalTxBytes: Long = 0L,
    val activePingMs: Int? = null,
    val activeJitterMs: Int? = null,
    val activePacketLossPercent: Int = 0,
    val stabilityScore: Int = 0
)

data class DeviceHardwareInfo(
    val model: String,
    val manufacturer: String,
    val androidVersion: String,
    val sdkInt: Int,
    val socHardware: String,
    val cpuCores: Int,
    val supportedAbi: String,
    val totalRamMb: Long,
    val availableRamMb: Long,
    val usedRamMb: Long,
    val isLowMemory: Boolean,
    val batteryTempCelsius: Float?,
    val displayRefreshRateHz: Int,
    val cpuUsagePercent: Float? // null when OS restricts /proc/stat
)

data class CodmGraphicsAdvice(
    val graphicQuality: String,
    val frameRateTarget: String,
    val tierCode: String, // "flagship", "midrange", "entry"
    val antiAliasing: Boolean,
    val realTimeShadows: Boolean,
    val noteKey: String
)

data class ActiveNetworkInfo(
    val isOnline: Boolean,
    val transportLabel: String, // Wi-Fi / Cellular / Ethernet / VPN
    val isVpnTransportActive: Boolean,
    val linkDownstreamKbps: Int,
    val linkUpstreamKbps: Int,
    val dnsServers: List<String>
)

data class SyncSummary(
    val subscriptionsProcessed: Int,
    val serversAdded: Int,
    val serversUpdated: Int,
    val failedSubscriptions: Int,
    val lastError: String? = null
)

data class CountryInfo(
    val code: String,
    val nameEn: String,
    val nameFa: String,
    val flagEmoji: String
)
