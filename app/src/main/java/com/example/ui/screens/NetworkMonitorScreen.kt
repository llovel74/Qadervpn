package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.NetworkSampleEntity
import com.example.data.local.ServerConfigEntity
import com.example.data.model.ActiveNetworkInfo
import com.example.data.model.VpnProtocol
import com.example.ui.components.GlassNeonCard
import com.example.ui.components.LiveLineChart
import com.example.ui.components.MetricMiniTile
import com.example.ui.components.ProtocolBadge
import com.example.ui.components.StatusPill
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalCrimson
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun NetworkMonitorScreen(
    activeNetworkInfo: ActiveNetworkInfo,
    networkSamples: List<NetworkSampleEntity>,
    speedDownHistory: List<Float>,
    speedUpHistory: List<Float>,
    servers: List<ServerConfigEntity>,
    isLoopActive: Boolean,
    onToggleLoop: () -> Unit,
    onClearHistory: () -> Unit,
    onBack: () -> Unit
) {
    val s = LocalAppStrings.current
    val orderedSamples = remember(networkSamples) { networkSamples.reversed() }
    val pingSeries = remember(orderedSamples) { orderedSamples.mapNotNull { it.pingMs?.toFloat() } }
    val jitterSeries = remember(orderedSamples) { orderedSamples.mapNotNull { it.jitterMs?.toFloat() } }

    val breakdown = remember(servers) {
        servers.groupingBy { VpnProtocol.fromName(it.protocol) }.eachCount()
            .entries.sortedByDescending { it.value }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = s.backContentDesc, tint = NeonCyan)
                }
                Text(s.networkTitle, style = MaterialTheme.typography.headlineMedium.copy(color = TextPrimary))
            }
        }

        // Active Transport Card
        item {
            GlassNeonCard(
                glowColor = if (activeNetworkInfo.isVpnTransportActive) SignalEmerald else NeonCyan,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(s.transportLabel, style = MaterialTheme.typography.labelMedium.copy(color = TextSecondary))
                        Text(
                            text = activeNetworkInfo.transportLabel,
                            style = MaterialTheme.typography.titleLarge.copy(color = TextPrimary, fontWeight = FontWeight.Bold)
                        )
                    }
                    StatusPill(
                        text = if (activeNetworkInfo.isVpnTransportActive) s.vpnTransportActive else s.vpnTransportInactive,
                        color = if (activeNetworkInfo.isVpnTransportActive) SignalEmerald else SignalAmber
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricMiniTile(s.linkDownLabel, "${activeNetworkInfo.linkDownstreamKbps / 1000} Mbps", NeonCyan, Modifier.weight(1f))
                    MetricMiniTile(s.linkUpLabel, "${activeNetworkInfo.linkUpstreamKbps / 1000} Mbps", SignalEmerald, Modifier.weight(1f))
                }
                if (activeNetworkInfo.dnsServers.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "${s.activeDnsLabel}: ${activeNetworkInfo.dnsServers.joinToString(", ")}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily, color = TextSecondary)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onToggleLoop,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isLoopActive) SignalCrimson else NeonCyan,
                            contentColor = if (isLoopActive) TextPrimary else ObsidianVoid
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("network_loop_button")
                    ) {
                        Icon(
                            imageVector = if (isLoopActive) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isLoopActive) s.stopProbeLoop else s.startProbeLoop)
                    }
                    OutlinedButton(onClick = onClearHistory, shape = RoundedCornerShape(12.dp)) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = s.clearHistoryLabel, tint = TextSecondary)
                    }
                }
            }
        }

        // Throughput chart
        item {
            GlassNeonCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(s.speedChartTitle, style = MaterialTheme.typography.titleMedium.copy(color = TextPrimary))
                    Text(
                        text = "↓ ${"%.0f".format(speedDownHistory.lastOrNull() ?: 0f)}  ↑ ${"%.0f".format(speedUpHistory.lastOrNull() ?: 0f)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily, color = NeonCyan)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                if (speedDownHistory.size < 2) {
                    Text(s.noHistoryYet, style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary))
                } else {
                    LiveLineChart(
                        primarySeries = speedDownHistory,
                        secondarySeries = speedUpHistory,
                        primaryColor = NeonCyan,
                        secondaryColor = SignalEmerald,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                    )
                }
            }
        }

        // Ping & Jitter Chart
        item {
            GlassNeonCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(s.latencyChartTitle, style = MaterialTheme.typography.titleMedium.copy(color = TextPrimary))
                    Text(
                        text = "${pingSeries.lastOrNull()?.toInt() ?: 0} ms",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily, color = SignalAmber)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                if (pingSeries.size < 2) {
                    Text(s.noHistoryYet, style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary))
                } else {
                    LiveLineChart(
                        primarySeries = pingSeries,
                        secondarySeries = jitterSeries,
                        primaryColor = SignalAmber,
                        secondaryColor = SignalCrimson,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                    )
                }
            }
        }

        // Protocol Breakdown
        if (breakdown.isNotEmpty()) {
            item {
                GlassNeonCard(modifier = Modifier.fillMaxWidth()) {
                    Text(s.protocolBreakdownTitle, style = MaterialTheme.typography.titleMedium.copy(color = TextPrimary))
                    Spacer(modifier = Modifier.height(8.dp))
                    breakdown.forEach { (proto, count) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ProtocolBadge(proto)
                            Text(
                                text = count.toString(),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    color = TextPrimary
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}
