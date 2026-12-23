package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.DeviceHardwareInfo
import com.example.telemetry.FpsTelemetry
import com.example.ui.components.GaugeRing
import com.example.ui.components.GlassNeonCard
import com.example.ui.components.LiveLineChart
import com.example.ui.components.MetricMiniTile
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalCrimson
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun FpsMonitorScreen(
    fpsTelemetry: FpsTelemetry,
    hardwareInfo: DeviceHardwareInfo,
    onStartSampling: () -> Unit,
    onPauseSampling: () -> Unit,
    onResetStats: () -> Unit,
    onBack: () -> Unit
) {
    val s = LocalAppStrings.current

    DisposableEffect(Unit) {
        onStartSampling()
        onDispose { onPauseSampling() }
    }

    val ramFraction = (hardwareInfo.usedRamMb.toFloat() / hardwareInfo.totalRamMb.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
    val tempColor = when {
        hardwareInfo.batteryTempCelsius == null -> TextSecondary
        hardwareInfo.batteryTempCelsius >= 43f -> SignalCrimson
        hardwareInfo.batteryTempCelsius >= 38f -> SignalAmber
        else -> SignalEmerald
    }
    val fpsColor = when {
        fpsTelemetry.currentFps >= hardwareInfo.displayRefreshRateHz * 0.85f -> SignalEmerald
        fpsTelemetry.currentFps >= 40f -> SignalAmber
        else -> NeonCyan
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
                Text(s.fpsTitle, style = MaterialTheme.typography.headlineMedium.copy(color = TextPrimary))
            }
        }

        // Big live FPS Gauge + Controls
        item {
            GlassNeonCard(glowColor = fpsColor.copy(alpha = 0.7f), modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    GaugeRing(
                        valueText = if (fpsTelemetry.currentFps > 0f) "%.0f".format(fpsTelemetry.currentFps) else "—",
                        label = s.fpsLiveLabel,
                        progress = (fpsTelemetry.currentFps / hardwareInfo.displayRefreshRateHz.coerceAtLeast(60)).coerceIn(0f, 1f),
                        color = fpsColor,
                        ringSize = 154.dp
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MetricMiniTile(s.fpsAvgLabel, if (fpsTelemetry.averageFps > 0f) "%.1f".format(fpsTelemetry.averageFps) else "—", NeonCyan, Modifier.weight(1f))
                        MetricMiniTile(s.fpsMinLabel, if (fpsTelemetry.minFps > 0f) "%.0f".format(fpsTelemetry.minFps) else "—", SignalAmber, Modifier.weight(1f))
                        MetricMiniTile(s.fpsMaxLabel, if (fpsTelemetry.maxFps > 0f) "%.0f".format(fpsTelemetry.maxFps) else "—", SignalEmerald, Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = if (fpsTelemetry.isSampling) onPauseSampling else onStartSampling,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (fpsTelemetry.isSampling) SignalAmber else SignalEmerald,
                                contentColor = ObsidianVoid
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).testTag("fps_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (fpsTelemetry.isSampling) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (fpsTelemetry.isSampling) s.pauseMonitor else s.startMonitor)
                        }
                        OutlinedButton(onClick = onResetStats, shape = RoundedCornerShape(12.dp)) {
                            Icon(Icons.Rounded.Refresh, contentDescription = s.resetStats, tint = NeonCyan)
                        }
                    }
                }
            }
        }

        // FPS Live Chart
        item {
            GlassNeonCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(s.fpsChartTitle, style = MaterialTheme.typography.titleMedium.copy(color = TextPrimary))
                    Text("${hardwareInfo.displayRefreshRateHz} Hz", style = MaterialTheme.typography.labelSmall.copy(color = NeonCyan))
                }
                Spacer(modifier = Modifier.height(10.dp))
                LiveLineChart(
                    primarySeries = fpsTelemetry.history,
                    primaryColor = SignalEmerald,
                    fixedMax = hardwareInfo.displayRefreshRateHz.coerceAtLeast(60).toFloat() + 10f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                )
            }
        }

        // Hardware Telemetry Card (RAM, Temp, CPU, Device Info)
        item {
            GlassNeonCard(modifier = Modifier.fillMaxWidth(), glowColor = NeonCyan.copy(alpha = 0.5f)) {
                Text(s.deviceHealthTitle, style = MaterialTheme.typography.titleMedium.copy(color = TextPrimary))
                Spacer(modifier = Modifier.height(12.dp))

                // RAM bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Memory, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(s.ramUsageLabel, style = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary))
                    }
                    Text(
                        text = "${hardwareInfo.usedRamMb} / ${hardwareInfo.totalRamMb} MB (${(ramFraction * 100).toInt()}%)",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily, color = NeonCyan)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { ramFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(6.dp)),
                    color = if (ramFraction > 0.85f) SignalCrimson else NeonCyan,
                    trackColor = ObsidianCard
                )

                Spacer(modifier = Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ObsidianCard,
                        border = BorderStroke(1.dp, tempColor.copy(alpha = 0.45f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.Thermostat, contentDescription = null, tint = tempColor, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = hardwareInfo.batteryTempCelsius?.let { "%.1f °C".format(it) } ?: s.tempUnavailable,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    color = tempColor,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(s.batteryTempLabel, style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary))
                        }
                    }
                    MetricMiniTile(
                        label = s.cpuCoresLabel,
                        value = "${hardwareInfo.cpuCores} cores",
                        valueColor = NeonCyan,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                InfoRow(s.cpuUsageLabel, hardwareInfo.cpuUsagePercent?.let { "%.1f%%".format(it) } ?: s.cpuRestrictedLabel)
                InfoRow(s.displayHzLabel, "${hardwareInfo.displayRefreshRateHz} Hz")
                InfoRow(s.hardwareModelLabel, "${hardwareInfo.manufacturer} ${hardwareInfo.model}")
                InfoRow(s.socLabel, "${hardwareInfo.socHardware} (${hardwareInfo.supportedAbi})")
            }
        }

        // Honest disclaimer
        item {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = NeonCyan.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(s.fpsDisclaimer, style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary), modifier = Modifier.padding(12.dp))
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary))
        Text(
            value,
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = JetBrainsMonoFamily,
                color = TextPrimary,
                fontWeight = FontWeight.Medium
            )
        )
    }
}
