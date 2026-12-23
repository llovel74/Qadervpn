package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ServerConfigEntity
import com.example.data.local.UserPreferences
import com.example.data.model.CodmGraphicsAdvice
import com.example.data.model.ConnectionState
import com.example.data.model.GamingProfile
import com.example.data.model.LiveTunnelMetrics
import com.example.data.model.VpnProtocol
import com.example.ui.components.GaugeRing
import com.example.ui.components.GlassNeonCard
import com.example.ui.components.MetricMiniTile
import com.example.ui.components.PingPill
import com.example.ui.components.ProtocolBadge
import com.example.ui.components.StatusPill
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.vpn.ConfigParser

@Composable
fun CodmBoosterScreen(
    bestServer: ServerConfigEntity?,
    connectionState: ConnectionState,
    liveMetrics: LiveTunnelMetrics,
    preferences: UserPreferences,
    graphicsAdvice: CodmGraphicsAdvice,
    installedCodmPackage: String?,
    isProbing: Boolean,
    onToggleGamingMode: (Boolean) -> Unit,
    onSelectProfile: (GamingProfile) -> Unit,
    onToggleSplitTunnel: (Boolean) -> Unit,
    onRunPreGameTest: () -> Unit,
    onConnectBestServer: (ServerConfigEntity) -> Unit,
    onOptimizeMemory: () -> Unit,
    onLaunchCodm: () -> Unit,
    onNavigateServers: () -> Unit
) {
    val s = LocalAppStrings.current
    val activePing = if (connectionState is ConnectionState.Connected) {
        liveMetrics.activePingMs ?: bestServer?.pingMs
    } else {
        bestServer?.pingMs
    }
    val activeJitter = if (connectionState is ConnectionState.Connected) {
        liveMetrics.activeJitterMs ?: bestServer?.jitterMs
    } else {
        bestServer?.jitterMs
    }
    val activeLoss = if (connectionState is ConnectionState.Connected) {
        liveMetrics.activePacketLossPercent
    } else {
        bestServer?.packetLossPercent ?: 0
    }
    val stability = if (connectionState is ConnectionState.Connected && liveMetrics.stabilityScore > 0) {
        liveMetrics.stabilityScore
    } else {
        bestServer?.stabilityScore ?: 0
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(152.dp)
                    .clip(RoundedCornerShape(20.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_codm_banner),
                    contentDescription = s.boosterTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(ObsidianVoid.copy(alpha = 0.92f), ObsidianVoid.copy(alpha = 0.55f), Color.Transparent)
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    StatusPill(
                        text = if (installedCodmPackage != null) s.codmDetected else s.codmNotDetected,
                        color = if (installedCodmPackage != null) SignalEmerald else SignalAmber
                    )
                    Column {
                        Text(
                            text = s.boosterTitle,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = SpaceGroteskFamily,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = s.boosterSubtitle,
                            style = MaterialTheme.typography.bodySmall.copy(color = NeonCyan)
                        )
                    }
                }
            }
        }

        // Gaming Mode Toggle + Action Buttons
        item {
            GlassNeonCard(
                glowColor = if (preferences.gamingModeActive) SignalEmerald else NeonCyan,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Rounded.SportsEsports,
                            contentDescription = null,
                            tint = if (preferences.gamingModeActive) SignalEmerald else NeonCyan,
                            modifier = Modifier.size(30.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(s.gamingModeTitle, style = MaterialTheme.typography.titleMedium.copy(color = TextPrimary))
                            Text(
                                text = if (preferences.gamingModeActive) s.gamingModeActive else s.gamingModeInactive,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = if (preferences.gamingModeActive) SignalEmerald else TextSecondary
                                )
                            )
                        }
                    }
                    Switch(
                        checked = preferences.gamingModeActive,
                        onCheckedChange = onToggleGamingMode,
                        colors = SwitchDefaults.colors(checkedTrackColor = SignalEmerald.copy(alpha = 0.7f)),
                        modifier = Modifier.testTag("codm_gaming_mode_switch")
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onOptimizeMemory,
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianVoid),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("codm_optimize_ram_button")
                    ) {
                        Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(s.optimizeMemoryButton, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Button(
                        onClick = onLaunchCodm,
                        enabled = installedCodmPackage != null,
                        colors = ButtonDefaults.buttonColors(containerColor = SignalEmerald, contentColor = ObsidianVoid),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("codm_launch_button")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(s.launchCodmButton, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        // Connection Stability Gauge + Metrics
        item {
            GlassNeonCard(modifier = Modifier.fillMaxWidth(), glowColor = NeonCyan.copy(alpha = 0.55f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    GaugeRing(
                        valueText = "$stability",
                        label = s.stabilityLabel,
                        progress = stability / 100f,
                        color = when {
                            stability >= 75 -> SignalEmerald
                            stability >= 45 -> SignalAmber
                            else -> NeonCyan
                        },
                        ringSize = 114.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricMiniTile(
                                label = s.pingLabel,
                                value = activePing?.let { "${it}ms" } ?: "—",
                                valueColor = if (activePing != null && activePing <= 85) SignalEmerald else TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            MetricMiniTile(
                                label = s.jitterLabel,
                                value = activeJitter?.let { "${it}ms" } ?: "—",
                                valueColor = if (activeJitter != null && activeJitter <= 20) SignalEmerald else SignalAmber,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricMiniTile(
                                label = s.packetLossLabel,
                                value = "$activeLoss%",
                                valueColor = if (activeLoss == 0) SignalEmerald else SignalAmber,
                                modifier = Modifier.weight(1f)
                            )
                            MetricMiniTile(
                                label = s.downloadLabel,
                                value = formatSpeed(liveMetrics.downloadBps),
                                valueColor = NeonCyan,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onRunPreGameTest,
                    enabled = bestServer != null && !isProbing,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("codm_pregame_probe_button")
                ) {
                    Icon(Icons.Rounded.NetworkCheck, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isProbing) s.testingInProgress else s.preGameTestButton, color = NeonCyan)
                }
            }
        }

        // Best Gaming Server Card
        item {
            GlassNeonCard(
                modifier = Modifier.fillMaxWidth(),
                glowColor = SignalEmerald.copy(alpha = 0.6f),
                onClick = if (bestServer != null) { { onConnectBestServer(bestServer) } } else onNavigateServers
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(s.recommendedServerTitle, style = MaterialTheme.typography.titleMedium.copy(color = TextPrimary))
                    StatusPill(text = s.bestWireGuardBadge, color = SignalEmerald)
                }
                Spacer(modifier = Modifier.height(8.dp))
                if (bestServer != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${ConfigParser.flagEmoji(bestServer.countryCode)} ${bestServer.name}",
                                style = MaterialTheme.typography.titleMedium.copy(color = TextPrimary, fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ProtocolBadge(VpnProtocol.fromName(bestServer.protocol))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "${bestServer.host}:${bestServer.port}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        color = TextSecondary
                                    )
                                )
                            }
                        }
                        PingPill(
                            pingMs = bestServer.pingMs,
                            isReachable = bestServer.isReachable,
                            fallbackText = s.untestedLabel
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { onConnectBestServer(bestServer) },
                        colors = ButtonDefaults.buttonColors(containerColor = SignalEmerald, contentColor = ObsidianVoid),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(s.connectFastest)
                    }
                } else {
                    Text(s.emptyServersBody, style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary))
                }
            }
        }

        // Gaming Profiles + Split Tunnel
        item {
            GlassNeonCard(modifier = Modifier.fillMaxWidth()) {
                Text(s.gamingProfilesTitle, style = MaterialTheme.typography.titleMedium.copy(color = TextPrimary))
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        GamingProfile.LOW_LATENCY to s.profileLowLatency,
                        GamingProfile.STABILITY to s.profileStability,
                        GamingProfile.BALANCED to s.profileBalanced,
                        GamingProfile.BATTERY_SAVER to s.profileBattery
                    ).forEach { (profile, label) ->
                        FilterChip(
                            selected = preferences.activeGamingProfile == profile,
                            onClick = { onSelectProfile(profile) },
                            label = { Text(label, maxLines = 1, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonCyan.copy(alpha = 0.2f),
                                selectedLabelColor = NeonCyan
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(s.splitTunnelCodmTitle, style = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary, fontWeight = FontWeight.SemiBold))
                        Text(s.splitTunnelCodmDesc, style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary))
                    }
                    Switch(
                        checked = preferences.splitTunnelCodm,
                        onCheckedChange = onToggleSplitTunnel,
                        colors = SwitchDefaults.colors(checkedTrackColor = NeonCyan.copy(alpha = 0.6f))
                    )
                }
            }
        }

        // Hardware-Based Graphics Recommendations
        item {
            GlassNeonCard(modifier = Modifier.fillMaxWidth(), glowColor = NeonCyan.copy(alpha = 0.4f)) {
                Text(s.graphicsAdviceTitle, style = MaterialTheme.typography.titleMedium.copy(color = TextPrimary))
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricMiniTile(s.qualityLabel, graphicsAdvice.graphicQuality, NeonCyan, Modifier.weight(1f))
                    MetricMiniTile(s.frameRateLabel, graphicsAdvice.frameRateTarget, SignalEmerald, Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricMiniTile(s.antiAliasingLabel, if (graphicsAdvice.antiAliasing) s.onLabel else s.offLabel, TextPrimary, Modifier.weight(1f))
                    MetricMiniTile(s.shadowsLabel, if (graphicsAdvice.realTimeShadows) s.onLabel else s.offLabel, TextPrimary, Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(8.dp))
                val note = when (graphicsAdvice.tierCode) {
                    "flagship" -> s.tierFlagshipNote
                    "midrange" -> s.tierMidrangeNote
                    else -> s.tierEntryNote
                }
                Text(note, style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary))
            }
        }

        // Fair-play honesty note
        item {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = NeonCyan.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = s.fairPlayDisclaimer,
                    style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary),
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
    }
}
