package com.example.vpn

import android.util.Base64
import com.example.data.model.CountryInfo
import com.example.data.model.ParsedServerConfig
import com.example.data.model.VpnProtocol
import org.json.JSONArray
import org.json.JSONObject
import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

/**
 * Spec-compliant multi-protocol VPN config parser.
 * Supports: WireGuard (INI & wg://), VLESS, VMess (Base64 JSON), Trojan,
 * Shadowsocks (ss:// SIP002 & legacy + SIP008 JSON), SOCKS5, OpenVPN (.ovpn),
 * V2Ray JSON outbounds, and Base64 subscription feeds.
 */
object ConfigParser {

    private val knownCountries = listOf(
        CountryInfo("DE", "Germany", "آلمان", "🇩🇪"),
        CountryInfo("NL", "Netherlands", "هلند", "🇳🇱"),
        CountryInfo("FR", "France", "فرانسه", "🇫🇷"),
        CountryInfo("GB", "United Kingdom", "انگلستان", "🇬🇧"),
        CountryInfo("US", "United States", "آمریکا", "🇺🇸"),
        CountryInfo("TR", "Turkey", "ترکیه", "🇹🇷"),
        CountryInfo("AE", "UAE", "امارات", "🇦🇪"),
        CountryInfo("FI", "Finland", "فنلاند", "🇫🇮"),
        CountryInfo("SE", "Sweden", "سوئد", "🇸🇪"),
        CountryInfo("CH", "Switzerland", "سوئیس", "🇨🇭"),
        CountryInfo("PL", "Poland", "لهستان", "🇵🇱"),
        CountryInfo("IT", "Italy", "ایتالیا", "🇮🇹"),
        CountryInfo("CA", "Canada", "کانادا", "🇨🇦"),
        CountryInfo("SG", "Singapore", "سنگاپور", "🇸🇬"),
        CountryInfo("JP", "Japan", "ژاپن", "🇯🇵"),
        CountryInfo("KR", "South Korea", "کره جنوبی", "🇰🇷"),
        CountryInfo("IR", "Iran", "ایران", "🇮🇷"),
        CountryInfo("BH", "Bahrain", "بحرین", "🇧🇭"),
        CountryInfo("QA", "Qatar", "قطر", "🇶🇦"),
        CountryInfo("OM", "Oman", "عمان", "🇴🇲"),
        CountryInfo("RU", "Russia", "روسیه", "🇷🇺"),
        CountryInfo("AT", "Austria", "اتریش", "🇦🇹"),
        CountryInfo("ES", "Spain", "اسپانیا", "🇪🇸")
    )

    fun countryDisplay(code: String, isPersian: Boolean): String {
        val match = knownCountries.firstOrNull { it.code.equals(code, ignoreCase = true) }
        return if (match != null) {
            "${match.flagEmoji} ${if (isPersian) match.nameFa else match.nameEn}"
        } else {
            "🌐 ${if (isPersian) "جهانی" else "Global"}"
        }
    }

    fun flagEmoji(code: String): String =
        knownCountries.firstOrNull { it.code.equals(code, ignoreCase = true) }?.flagEmoji ?: "🌐"

    fun parseBulk(rawInput: String, fallbackNamePrefix: String = "Server"): List<ParsedServerConfig> {
        val trimmed = rawInput.trim().removePrefix("\uFEFF")
        if (trimmed.isEmpty()) return emptyList()

        // 1. WireGuard INI config
        if (trimmed.contains("[Interface]", ignoreCase = true) && trimmed.contains("[Peer]", ignoreCase = true)) {
            return listOfNotNull(parseWireGuardIni(trimmed, "$fallbackNamePrefix WireGuard"))
        }

        // 2. OpenVPN config (.ovpn)
        if (trimmed.contains("remote ") && (trimmed.contains("client") || trimmed.contains("<ca>") || trimmed.contains("proto "))) {
            return listOfNotNull(parseOpenVpn(trimmed, "$fallbackNamePrefix OpenVPN"))
        }

        // 3. JSON (V2Ray / SIP008 Shadowsocks array)
        if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
            val fromJson = parseJsonPayload(trimmed, fallbackNamePrefix)
            if (fromJson.isNotEmpty()) return fromJson
        }

        // 4. Plain multi-line URI list
        val direct = parseUriLines(trimmed)
        if (direct.isNotEmpty()) return direct

        // 5. Base64-encoded subscription feed
        val decoded = tryDecodeBase64(trimmed)
        if (!decoded.isNullOrBlank() && decoded != trimmed) {
            val fromDecoded = parseUriLines(decoded)
            if (fromDecoded.isNotEmpty()) return fromDecoded
        }

        return emptyList()
    }

    fun parseSingle(rawInput: String): ParsedServerConfig? = parseBulk(rawInput).firstOrNull()

    private fun parseUriLines(content: String): List<ParsedServerConfig> {
        val results = mutableListOf<ParsedServerConfig>()
        content.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") && !it.startsWith("//") }
            .forEach { line ->
                val parsed = when {
                    line.startsWith("vless://", ignoreCase = true) -> parseStandardUri(line, VpnProtocol.VLESS)
                    line.startsWith("trojan://", ignoreCase = true) -> parseStandardUri(line, VpnProtocol.TROJAN)
                    line.startsWith("vmess://", ignoreCase = true) -> parseVmess(line)
                    line.startsWith("ss://", ignoreCase = true) -> parseShadowsocks(line)
                    line.startsWith("socks5://", ignoreCase = true) ||
                        line.startsWith("socks://", ignoreCase = true) -> parseStandardUri(line, VpnProtocol.SOCKS5)
                    line.startsWith("wg://", ignoreCase = true) ||
                        line.startsWith("wireguard://", ignoreCase = true) -> parseStandardUri(line, VpnProtocol.WIREGUARD)
                    else -> null
                }
                if (parsed != null && parsed.host.isNotBlank() && parsed.port in 1..65535) {
                    results.add(parsed)
                }
            }
        return results
    }

    private fun parseStandardUri(raw: String, protocol: VpnProtocol): ParsedServerConfig? {
        return try {
            val fragment = raw.substringAfter("#", "")
            val decodedName = safeUrlDecode(fragment).trim()
            val normalized = raw.substringBefore("#")
                .replaceFirst(Regex("^(wireguard|wg|socks5|socks)://", RegexOption.IGNORE_CASE), "https://")
                .replaceFirst(Regex("^(vless|trojan)://", RegexOption.IGNORE_CASE), "https://")
            val uri = URI(normalized)
            val host = uri.host?.trim('[', ']') ?: return null
            val defaultPort = when (protocol) {
                VpnProtocol.SOCKS5 -> 1080
                VpnProtocol.WIREGUARD -> 51820
                else -> 443
            }
            val port = if (uri.port in 1..65535) uri.port else defaultPort
            val query = parseQueryParams(uri.rawQuery)
            val sni = query["sni"] ?: query["security"] ?: query["type"] ?: ""
            val name = decodedName.ifEmpty { "${protocol.fullName} $host:$port" }
            val country = detectCountry(name, host)
            ParsedServerConfig(
                name = name,
                protocol = protocol,
                host = host,
                port = port,
                countryCode = country.code,
                countryName = country.nameEn,
                sniOrSecurity = sni,
                rawConfig = raw
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun parseVmess(raw: String): ParsedServerConfig? {
        return try {
            val b64 = raw.removePrefix("vmess://").removePrefix("VMESS://").trim()
            val jsonStr = tryDecodeBase64(b64) ?: return null
            val json = JSONObject(jsonStr)
            val host = json.optString("add").trim()
            val port = json.optString("port").toIntOrNull() ?: json.optInt("port", -1)
            if (host.isEmpty() || port !in 1..65535) return null
            val ps = json.optString("ps").trim()
            val net = json.optString("net").trim()
            val tls = json.optString("tls").trim()
            val name = ps.ifEmpty { "VMess $host:$port" }
            val country = detectCountry(name, host)
            ParsedServerConfig(
                name = name,
                protocol = VpnProtocol.VMESS,
                host = host,
                port = port,
                countryCode = country.code,
                countryName = country.nameEn,
                sniOrSecurity = listOf(net, tls).filter { it.isNotEmpty() }.joinToString("/"),
                rawConfig = raw
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun parseShadowsocks(raw: String): ParsedServerConfig? {
        return try {
            val fragment = raw.substringAfter("#", "")
            val decodedName = safeUrlDecode(fragment).trim()
            val body = raw.substringAfter("://").substringBefore("#")

            // SIP002: base64(method:password)@host:port
            val hostPortPart = if (body.contains("@")) {
                body.substringAfterLast("@").substringBefore("?").substringBefore("/")
            } else {
                // Legacy: base64(method:password@host:port)
                val decoded = tryDecodeBase64(body) ?: return null
                decoded.substringAfterLast("@").substringBefore("?")
            }

            val lastColon = hostPortPart.lastIndexOf(':')
            if (lastColon <= 0) return null
            val host = hostPortPart.substring(0, lastColon).trim('[', ']', ' ')
            val port = hostPortPart.substring(lastColon + 1).trim().toIntOrNull() ?: return null
            if (host.isEmpty() || port !in 1..65535) return null

            val name = decodedName.ifEmpty { "Shadowsocks $host:$port" }
            val country = detectCountry(name, host)
            ParsedServerConfig(
                name = name,
                protocol = VpnProtocol.SHADOWSOCKS,
                host = host,
                port = port,
                countryCode = country.code,
                countryName = country.nameEn,
                sniOrSecurity = "AEAD",
                rawConfig = raw
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun parseWireGuardIni(raw: String, defaultName: String): ParsedServerConfig? {
        var endpointHost = ""
        var endpointPort = 51820
        var customName = ""

        raw.lineSequence().forEach { line ->
            val clean = line.trim()
            if (clean.startsWith("#") && customName.isEmpty()) {
                val comment = clean.removePrefix("#").trim()
                if (comment.length in 2..48) customName = comment
            }
            if (clean.startsWith("Endpoint", ignoreCase = true) && clean.contains("=")) {
                val value = clean.substringAfter("=").trim()
                val lastColon = value.lastIndexOf(':')
                if (lastColon > 0) {
                    endpointHost = value.substring(0, lastColon).trim('[', ']', ' ')
                    endpointPort = value.substring(lastColon + 1).trim().toIntOrNull() ?: 51820
                }
            }
        }

        if (endpointHost.isBlank()) return null
        val name = customName.ifEmpty { "$defaultName ($endpointHost)" }
        val country = detectCountry(name, endpointHost)
        return ParsedServerConfig(
            name = name,
            protocol = VpnProtocol.WIREGUARD,
            host = endpointHost,
            port = endpointPort.coerceIn(1, 65535),
            countryCode = country.code,
            countryName = country.nameEn,
            sniOrSecurity = "Noise/UDP",
            rawConfig = raw
        )
    }

    private fun parseOpenVpn(raw: String, defaultName: String): ParsedServerConfig? {
        val remoteRegex = Regex("^\\s*remote\\s+([^\\s]+)(?:\\s+(\\d{1,5}))?", RegexOption.MULTILINE)
        val match = remoteRegex.find(raw) ?: return null
        val host = match.groupValues[1].trim()
        val port = match.groupValues.getOrNull(2)?.toIntOrNull() ?: 1194
        if (host.isEmpty()) return null
        val proto = if (raw.contains("proto tcp", ignoreCase = true)) "TCP" else "UDP"
        val country = detectCountry(defaultName, host)
        return ParsedServerConfig(
            name = "$defaultName ($host)",
            protocol = VpnProtocol.OPENVPN,
            host = host,
            port = port.coerceIn(1, 65535),
            countryCode = country.code,
            countryName = country.nameEn,
            sniOrSecurity = proto,
            rawConfig = raw
        )
    }

    private fun parseJsonPayload(raw: String, prefix: String): List<ParsedServerConfig> {
        val list = mutableListOf<ParsedServerConfig>()
        try {
            if (raw.startsWith("[")) {
                val arr = JSONArray(raw)
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    parseSip008OrV2RayObj(obj, "$prefix ${i + 1}")?.let { list.add(it) }
                }
            } else {
                val obj = JSONObject(raw)
                // SIP008 { "servers": [...] }
                if (obj.has("servers")) {
                    val servers = obj.optJSONArray("servers")
                    if (servers != null) {
                        for (i in 0 until servers.length()) {
                            servers.optJSONObject(i)?.let {
                                parseSip008OrV2RayObj(it, "$prefix ${i + 1}")?.let { cfg -> list.add(cfg) }
                            }
                        }
                    }
                } else if (obj.has("outbounds")) {
                    val outbounds = obj.optJSONArray("outbounds")
                    if (outbounds != null) {
                        for (i in 0 until outbounds.length()) {
                            val ob = outbounds.optJSONObject(i) ?: continue
                            val protocolStr = ob.optString("protocol").lowercase()
                            val settings = ob.optJSONObject("settings") ?: continue
                            val vnext = settings.optJSONArray("vnext")?.optJSONObject(0)
                            val serverObj = settings.optJSONArray("servers")?.optJSONObject(0)
                            val target = vnext ?: serverObj ?: continue
                            val host = target.optString("address").trim()
                            val port = target.optInt("port", -1)
                            if (host.isNotEmpty() && port in 1..65535) {
                                val protocol = when (protocolStr) {
                                    "vless" -> VpnProtocol.VLESS
                                    "vmess" -> VpnProtocol.VMESS
                                    "trojan" -> VpnProtocol.TROJAN
                                    "shadowsocks" -> VpnProtocol.SHADOWSOCKS
                                    "socks" -> VpnProtocol.SOCKS5
                                    else -> VpnProtocol.V2RAY
                                }
                                val tag = ob.optString("tag").ifEmpty { "${protocol.fullName} $host" }
                                val country = detectCountry(tag, host)
                                list.add(
                                    ParsedServerConfig(
                                        name = tag,
                                        protocol = protocol,
                                        host = host,
                                        port = port,
                                        countryCode = country.code,
                                        countryName = country.nameEn,
                                        sniOrSecurity = "JSON",
                                        rawConfig = ob.toString()
                                    )
                                )
                            }
                        }
                    }
                }
            }
        } catch (_: Exception) {
            return emptyList()
        }
        return list
    }

    private fun parseSip008OrV2RayObj(obj: JSONObject, fallbackName: String): ParsedServerConfig? {
        val host = obj.optString("server").ifEmpty { obj.optString("address") }.trim()
        val port = obj.optInt("server_port", obj.optInt("port", -1))
        if (host.isEmpty() || port !in 1..65535) return null
        val name = obj.optString("remarks").ifEmpty { fallbackName }
        val country = detectCountry(name, host)
        return ParsedServerConfig(
            name = name,
            protocol = VpnProtocol.SHADOWSOCKS,
            host = host,
            port = port,
            countryCode = country.code,
            countryName = country.nameEn,
            sniOrSecurity = obj.optString("method", "AEAD"),
            rawConfig = obj.toString()
        )
    }

    private fun detectCountry(name: String, host: String): CountryInfo {
        val combined = "$name $host"
        // Match flag emoji first
        knownCountries.firstOrNull { combined.contains(it.flagEmoji) }?.let { return it }
        // Match English or Persian country name or explicit code token
        knownCountries.firstOrNull { info ->
            combined.contains(info.nameEn, ignoreCase = true) ||
                combined.contains(info.nameFa) ||
                Regex("(^|[^A-Za-z])${info.code}([^A-Za-z]|$)").containsMatchIn(name)
        }?.let { return it }

        return CountryInfo("UN", "Global", "جهانی", "🌐")
    }

    private fun parseQueryParams(rawQuery: String?): Map<String, String> {
        if (rawQuery.isNullOrBlank()) return emptyMap()
        return rawQuery.split("&").mapNotNull { pair ->
            val idx = pair.indexOf("=")
            if (idx <= 0) null
            else pair.substring(0, idx).lowercase() to safeUrlDecode(pair.substring(idx + 1))
        }.toMap()
    }

    private fun safeUrlDecode(value: String): String =
        try {
            URLDecoder.decode(value, StandardCharsets.UTF_8.name())
        } catch (_: Exception) {
            value
        }

    private fun tryDecodeBase64(input: String): String? {
        val cleaned = input.replace("\\s".toRegex(), "")
        if (cleaned.length < 8) return null
        val padded = when (cleaned.length % 4) {
            2 -> "$cleaned=="
            3 -> "$cleaned="
            else -> cleaned
        }
        return try {
            val bytes = Base64.decode(padded, Base64.DEFAULT)
            String(bytes, StandardCharsets.UTF_8)
        } catch (_: Exception) {
            try {
                val bytes = Base64.decode(padded, Base64.URL_SAFE)
                String(bytes, StandardCharsets.UTF_8)
            } catch (_: Exception) {
                null
            }
        }
    }
}
