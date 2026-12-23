package com.example.ui.screens

import android.text.format.DateFormat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddLink
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.RssFeed
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ServerConfigEntity
import com.example.data.local.UserPreferences
import com.example.data.model.AppLanguage
import com.example.data.model.ConnectionState
import com.example.data.model.LiveTunnelMetrics
import com.example.data.model.VpnProtocol
import com.example.ui.components.GlassNeonCard
import com.example.ui.components.MetricMiniTile
import com.example.ui.components.NeonConnectButton
import com.example.ui.components.PingPill
import com.example.ui.components.ProtocolBadge
import com.example.ui.components.StatusPill
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalCrimson
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.vpn.ConfigParser
import kotlinx.coroutines.delay
import java.util.Date

@Composable
fun DashboardScreen(
    connectionState: ConnectionState,
    liveMetrics: LiveTunnelMetrics,
    selectedServer: ServerConfigEntity?,
    servers: List<ServerConfigEntity>,
    preferences: UserPreferences,
    isSyncing: Boolean,
    onToggleConnect: () -> Unit,
    onFastestConnect: () -> Unit,
    onToggleLanguage: () -> Unit,
    onSyncNow: () -> Unit,
    onNavigateServers: () -> Unit,
    onNavigateImport: () -> Unit,
    onNavigateSubscriptions: () -> Unit,
    onNavigateBooster: () -> Unit,
    onNavigateFps: () -> Unit,
    onNavigateNetwork: () -> Unit,
    onNavigateAbout: () -> Unit
) {
    val s = LocalAppStrings.current
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(connectionState) {
        while (connectionState is ConnectionState.Connected) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val statusText = when (connectionState) {
        is ConnectionState.Connected -> s.statusConnected
        is ConnectionState.Connecting -> s.statusConnecting
        is ConnectionState.Error -> s.statusError
        ConnectionState.Disconnected -> s.statusDisconnected
    }
    val statusColor = when (connectionState) {
        is ConnectionState.Connected -> SignalEmerald
        is ConnectionState.Connecting -> SignalAmber
        is ConnectionState.Error -> SignalCrimson
        ConnectionState.Disconnected -> NeonCyan
    }
    val reachableCount = remember(servers) { servers.count { it.isReachable == true } }

    Box(modifier = Modifier.fillMaxSize()) {
        // Atmospheric world map topology header backdrop
        Image(
            painter = painterResource(id = R.drawable.img_cyber_hero),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(310.dp)
                .alpha(0.32f)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(320.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, ObsidianVoid.copy(alpha = 0.72f), ObsidianVoid)
                    )
                )
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.img_qader_logo),
                            contentDescription = s.appName,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = s.appName,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = SpaceGroteskFamily,
                                    color = TextPrimary
                                )
                            )
                            Text(
                                text = s.tagline,
                                style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StatusPill(text = statusText, color = statusColor)
                        Spacer(modifier = Modifier.width(4.dp))
                        IconButton(
                            onClick = onToggleLanguage,
                            modifier = Modifier.testTag("dashboard_lang_toggle")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Language,
                                contentDescription = if (preferences.language == AppLanguage.PERSIAN) "Switch to English" else "تغییر به فارسی",
                                tint = NeonCyan
                            )
                        }
                    }
                }
            }

            // Center Connect Reactor + Live Session Timer
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(modifier = Modifier.height(6.dp))
                    NeonConnectButton(
                        connectionState = connectionState,
                        label = if (connectionState is ConnectionState.Connected || connectionState is ConnectionState.Connecting) {
                            s.tapToDisconnect
                        } else {
                            s.tapToConnect
                        },
                        onClick = onToggleConnect
                    )
                    if (connectionState is ConnectionState.Connected) {
                        val secs = ((nowMillis - connectionState.connectedAtMillis) / 1000L).coerceAtLeast(0L)
                        val hh = secs / 3600L
                        val mm = (secs % 3600L) / 60L
                        val ss = secs % 60L
                        Text(
                            text = "${s.sessionDuration}: ${"%02d:%02d:%02d".format(hh, mm, ss)}",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = JetBrainsMonoFamily,
                                color = SignalEmerald
                            )
                        )
                    } else if (connectionState is ConnectionState.Error) {
                        Text(
                            text = connectionState.message,
                            style = MaterialTheme.typography.bodySmall.copy(color = SignalCrimson),
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            }

            // Active Server Card
            item {
                GlassNeonCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dashboard_active_server_card"),
                    glowColor = statusColor,
                    onClick = if (selectedServer == null) onNavigateImport else onNavigateServers
                ) {
                    if (selectedServer != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = s.activeServer,
                                    style = MaterialTheme.typography.labelMedium.copy(color = TextSecondary)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${ConfigParser.flagEmoji(selectedServer.countryCode)} ${selectedServer.name}",
                                    style = MaterialTheme.typography.titleMedium.copy(color = TextPrimary),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    ProtocolBadge(VpnProtocol.fromName(selectedServer.protocol))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "${selectedServer.host}:${selectedServer.port}",
                                        style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            PingPill(
                                pingMs = if (connectionState is ConnectionState.Connected) {
                                    liveMetrics.activePingMs ?: selectedServer.pingMs
                                } else {
                                    selectedServer.pingMs
                                },
                                isReachable = selectedServer.isReachable,
                                fallbackText = if (selectedServer.isReachable == false) s.unreachableLabel else s.untestedLabel
                            )
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(NeonCyan.copy(alpha = 0.14f))
                            ) {
                                Icon(Icons.Rounded.AddLink, contentDescription = null, tint = NeonCyan)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(s.noServerSelected, style = MaterialTheme.typography.titleMedium.copy(color = TextPrimary))
                                Text(s.selectServerPrompt, style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary))
                            }
                        }
                    }
                }
            }

            // Native core honest status notice when connected to external-engine protocol
            if (connectionState is ConnectionState.Connected && connectionState.nativeCoreNoteRequired) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SignalAmber.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, SignalAmber.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = s.nativeCoreDisclosure,
                            style = MaterialTheme.typography.bodySmall.copy(color = TextPrimary),
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            // Live Telemetry Strip
            item {
                val activePing = if (connectionState is ConnectionState.Connected) {
                    liveMetrics.activePingMs ?: selectedServer?.pingMs
                } else {
                    selectedServer?.pingMs
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricMiniTile(
                        label = s.pingLabel,
                        value = activePing?.let { "$it ms" } ?: "—",
                        valueColor = if (activePing != null && activePing <= 90) SignalEmerald else if (activePing != null && activePing <= 160) SignalAmber else TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    MetricMiniTile(
                        label = s.downloadLabel,
                        value = formatSpeed(liveMetrics.downloadBps),
                        valueColor = NeonCyan,
                        modifier = Modifier.weight(1f)
                    )
                    MetricMiniTile(
                        label = s.uploadLabel,
                        value = formatSpeed(liveMetrics.uploadBps),
                        valueColor = SignalEmerald,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Server Pool Summary + Last Sync Timestamp
            item {
                GlassNeonCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = s.lastUpdatedLabel,
                                style = MaterialTheme.typography.labelMedium.copy(color = TextSecondary)
                            )
                            Text(
                                text = preferences.lastGlobalSyncMillis?.let {
                                    DateFormat.format("yyyy-MM-dd HH:mm", Date(it)).toString()
                                } ?: s.neverUpdated,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    color = TextPrimary
                                )
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = servers.size.toString(),
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        color = NeonCyan
                                    )
                                )
                                Text(s.serversCountLabel, style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary))
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = reachableCount.toString(),
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        color = SignalEmerald
                                    )
                                )
                                Text(s.onlineCountLabel, style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary))
                            }
                        }
                    }
                }
            }

            // Quick Actions Grid
            item {
                Text(
                    text = s.quickActions,
                    style = MaterialTheme.typography.titleMedium.copy(color = TextPrimary),
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickActionCard(
                            icon = Icons.Rounded.Bolt,
                            label = s.actionFastest,
                            accent = SignalEmerald,
                            onClick = onFastestConnect,
                            modifier = Modifier.weight(1f).testTag("quick_fastest_button")
                        )
                        QuickActionCard(
                            icon = Icons.Rounded.SportsEsports,
                            label = s.actionCodm,
                            accent = NeonCyan,
                            onClick = onNavigateBooster,
                            modifier = Modifier.weight(1f).testTag("quick_codm_button")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickActionCard(
                            icon = Icons.Rounded.AddLink,
                            label = s.actionImport,
                            accent = NeonCyan,
                            onClick = onNavigateImport,
                            modifier = Modifier.weight(1f).testTag("quick_import_button")
                        )
                        QuickActionCard(
                            icon = Icons.Rounded.RssFeed,
                            label = s.actionSubscriptions,
                            accent = SignalAmber,
                            onClick = onNavigateSubscriptions,
                            modifier = Modifier.weight(1f).testTag("quick_subs_button")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickActionCard(
                            icon = Icons.Rounded.Speed,
                            label = s.actionFpsMonitor,
                            accent = SignalEmerald,
                            onClick = onNavigateFps,
                            modifier = Modifier.weight(1f).testTag("quick_fps_button")
                        )
                        QuickActionCard(
                            icon = Icons.Rounded.NetworkCheck,
                            label = s.actionNetworkMonitor,
                            accent = NeonCyan,
                            onClick = onNavigateNetwork,
                            modifier = Modifier.weight(1f).testTag("quick_network_button")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickActionCard(
                            icon = Icons.Rounded.Sync,
                            label = if (isSyncing) s.syncingLabel else s.actionSyncNow,
                            accent = NeonCyan,
                            isLoading = isSyncing,
                            onClick = onSyncNow,
                            modifier = Modifier.weight(1f).testTag("quick_sync_button")
                        )
                        QuickActionCard(
                            icon = Icons.Rounded.Info,
                            label = s.actionAbout,
                            accent = TextSecondary,
                            onClick = onNavigateAbout,
                            modifier = Modifier.weight(1f).testTag("quick_about_button")
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun QuickActionCard(
    icon: ImageVector,
    label: String,
    accent: Color,
    isLoading: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = !isLoading, onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = ObsidianCard.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, ObsidianOutline.copy(alpha = 0.7f))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.14f))
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        color = accent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

fun formatSpeed(bytesPerSec: Long): String {
    val kb = bytesPerSec / 1024f
    return when {
        kb >= 1024f -> "%.1f MB/s".format(kb / 1024f)
        else -> "%.0f KB/s".format(kb)
    }
}
