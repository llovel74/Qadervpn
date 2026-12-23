package com.example.vpn

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.data.model.ActiveNetworkInfo
import com.example.data.model.NetworkProbeResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Performs real TCP socket RTT probes to measure Ping, Jitter, Packet Loss, and Stability Score.
 */
object NetworkProber {

    suspend fun probeEndpoint(
        host: String,
        port: Int,
        attempts: Int = 3,
        timeoutMs: Int = 2500
    ): NetworkProbeResult = withContext(Dispatchers.IO) {
        val safeAttempts = attempts.coerceIn(1, 6)
        val rtts = mutableListOf<Int>()
        var failures = 0

        repeat(safeAttempts) {
            val startNs = System.nanoTime()
            try {
                Socket().use { socket ->
                    socket.connect(InetSocketAddress(host, port), timeoutMs)
                }
                val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).toInt().coerceAtLeast(1)
                rtts.add(elapsedMs)
            } catch (_: Exception) {
                failures++
            }
        }

        val lossPercent = ((failures.toFloat() / safeAttempts.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
        if (rtts.isEmpty()) {
            return@withContext NetworkProbeResult(
                isReachable = false,
                pingMs = null,
                jitterMs = null,
                packetLossPercent = 100,
                stabilityScore = 0
            )
        }

        val avgPing = rtts.average().roundToInt()
        val jitter = if (rtts.size >= 2) {
            rtts.zipWithNext { a, b -> abs(b - a) }.average().roundToInt()
        } else {
            0
        }

        val stability = calculateStabilityScore(avgPing, jitter, lossPercent)
        NetworkProbeResult(
            isReachable = true,
            pingMs = avgPing,
            jitterMs = jitter,
            packetLossPercent = lossPercent,
            stabilityScore = stability
        )
    }

    fun calculateStabilityScore(pingMs: Int, jitterMs: Int, lossPercent: Int): Int {
        val pingPenalty = (pingMs / 5).coerceIn(0, 45)
        val jitterPenalty = (jitterMs * 1.4f).roundToInt().coerceIn(0, 30)
        val lossPenalty = (lossPercent * 0.8f).roundToInt().coerceIn(0, 60)
        return (100 - pingPenalty - jitterPenalty - lossPenalty).coerceIn(0, 100)
    }

    fun getActiveNetworkInfo(context: Context): ActiveNetworkInfo {
        val cm = context.getSystemService(ConnectivityManager::class.java)
            ?: return ActiveNetworkInfo(false, "Offline", false, 0, 0, emptyList())
        val activeNetwork = cm.activeNetwork
            ?: return ActiveNetworkInfo(false, "Offline", false, 0, 0, emptyList())
        val caps = cm.getNetworkCapabilities(activeNetwork)
            ?: return ActiveNetworkInfo(false, "Offline", false, 0, 0, emptyList())
        val linkProps = cm.getLinkProperties(activeNetwork)

        val isVpn = caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
        val transport = when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            isVpn -> "VPN"
            else -> "Network"
        }

        val dnsServers = linkProps?.dnsServers?.mapNotNull { it.hostAddress }.orEmpty()
        val hasInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)

        return ActiveNetworkInfo(
            isOnline = hasInternet,
            transportLabel = transport,
            isVpnTransportActive = isVpn,
            linkDownstreamKbps = caps.linkDownstreamBandwidthKbps.coerceAtLeast(0),
            linkUpstreamKbps = caps.linkUpstreamBandwidthKbps.coerceAtLeast(0),
            dnsServers = dnsServers
        )
    }
}
