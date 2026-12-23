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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddLink
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.RssFeed
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ServerConfigEntity
import com.example.data.model.ConnectionState
import com.example.data.model.VpnProtocol
import com.example.ui.components.CyberEmptyState
import com.example.ui.components.GlassNeonCard
import com.example.ui.components.PingPill
import com.example.ui.components.ProtocolBadge
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalCrimson
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.vpn.ConfigParser

@Composable
fun ServersScreen(
    servers: List<ServerConfigEntity>,
    selectedServerId: Long?,
    connectionState: ConnectionState,
    isProbing: Boolean,
    onSelectAndConnect: (ServerConfigEntity) -> Unit,
    onProbeSingle: (ServerConfigEntity) -> Unit,
    onProbeAll: () -> Unit,
    onConnectFastest: () -> Unit,
    onToggleFavorite: (ServerConfigEntity) -> Unit,
    onDeleteServer: (ServerConfigEntity) -> Unit,
    onNavigateImport: () -> Unit,
    onNavigateSubscriptions: () -> Unit
) {
    val s = LocalAppStrings.current
    var query by remember { mutableStateOf("") }
    var selectedProtocol by remember { mutableStateOf<String?>(null) }
    var selectedCountry by remember { mutableStateOf<String?>(null) }
    var sortByPing by remember { mutableStateOf(true) }

    val availableCountries = remember(servers) {
        servers.map { it.countryCode }.distinct().sorted()
    }

    val filtered = remember(servers, query, selectedProtocol, selectedCountry, sortByPing) {
        servers.filter { srv ->
            val q = query.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                srv.name.lowercase().contains(q) ||
                srv.host.lowercase().contains(q) ||
                srv.countryName.lowercase().contains(q) ||
                srv.protocol.lowercase().contains(q)
            val matchesProto = selectedProtocol == null || srv.protocol == selectedProtocol
            val matchesCountry = selectedCountry == null || srv.countryCode == selectedCountry
            matchesQuery && matchesProto && matchesCountry
        }.let { list ->
            if (sortByPing) {
                list.sortedWith(
                    compareByDescending<ServerConfigEntity> { it.isFavorite }
                        .thenBy { if (it.isReachable == false) 1 else 0 }
                        .thenBy { it.pingMs ?: Int.MAX_VALUE }
                        .thenBy { it.name.lowercase() }
                )
            } else {
                list.sortedWith(
                    compareByDescending<ServerConfigEntity> { it.isFavorite }
                        .thenBy { it.name.lowercase() }
                )
            }
        }
    }

    val protocols = remember {
        listOf(
            VpnProtocol.WIREGUARD,
            VpnProtocol.VLESS,
            VpnProtocol.VMESS,
            VpnProtocol.TROJAN,
            VpnProtocol.SHADOWSOCKS,
            VpnProtocol.SOCKS5,
            VpnProtocol.OPENVPN,
            VpnProtocol.V2RAY
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 760.dp)
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(s.serversTitle, style = MaterialTheme.typography.headlineMedium.copy(color = TextPrimary))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(
                    onClick = onNavigateImport,
                    modifier = Modifier.testTag("servers_import_icon")
                ) {
                    Icon(Icons.Rounded.AddLink, contentDescription = s.actionImport, tint = NeonCyan)
                }
                IconButton(
                    onClick = onNavigateSubscriptions,
                    modifier = Modifier.testTag("servers_subs_icon")
                ) {
                    Icon(Icons.Rounded.RssFeed, contentDescription = s.actionSubscriptions, tint = SignalAmber)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(s.searchServersHint, color = TextSecondary) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = NeonCyan) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = NeonCyan,
                unfocusedBorderColor = ObsidianOutline,
                focusedContainerColor = ObsidianCard,
                unfocusedContainerColor = ObsidianCard,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("servers_search_input")
        )

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onProbeAll,
                enabled = servers.isNotEmpty() && !isProbing,
                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianVoid),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).testTag("probe_all_button")
            ) {
                if (isProbing) {
                    CircularProgressIndicator(strokeWidth = 2.dp, color = ObsidianVoid, modifier = Modifier.size(16.dp))
                } else {
                    Icon(Icons.Rounded.NetworkCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isProbing) s.testingInProgress else s.testAllPings, maxLines = 1)
            }
            OutlinedButton(
                onClick = onConnectFastest,
                enabled = servers.isNotEmpty(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).testTag("connect_fastest_button")
            ) {
                Icon(Icons.Rounded.Bolt, contentDescription = null, tint = SignalEmerald, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(s.connectFastest, color = SignalEmerald, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FilterChip(
                    selected = selectedProtocol == null,
                    onClick = { selectedProtocol = null },
                    label = { Text(s.filterAll) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NeonCyan.copy(alpha = 0.2f),
                        selectedLabelColor = NeonCyan
                    )
                )
            }
            items(protocols) { proto ->
                FilterChip(
                    selected = selectedProtocol == proto.name,
                    onClick = { selectedProtocol = if (selectedProtocol == proto.name) null else proto.name },
                    label = { Text(proto.shortLabel) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NeonCyan.copy(alpha = 0.2f),
                        selectedLabelColor = NeonCyan
                    )
                )
            }
            item {
                FilterChip(
                    selected = sortByPing,
                    onClick = { sortByPing = !sortByPing },
                    label = { Text(if (sortByPing) s.sortPing else s.sortName) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SignalEmerald.copy(alpha = 0.18f),
                        selectedLabelColor = SignalEmerald
                    )
                )
            }
        }

        if (availableCountries.size > 1) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedCountry == null,
                        onClick = { selectedCountry = null },
                        label = { Text("🌐 ${s.filterAll}") }
                    )
                }
                items(availableCountries) { code ->
                    FilterChip(
                        selected = selectedCountry == code,
                        onClick = { selectedCountry = if (selectedCountry == code) null else code },
                        label = { Text(ConfigParser.countryDisplay(code, s.isPersian)) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        if (filtered.isEmpty()) {
            CyberEmptyState(
                title = s.emptyServersTitle,
                body = s.emptyServersBody,
                action = {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onNavigateImport,
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianVoid),
                            modifier = Modifier.testTag("empty_import_button")
                        ) {
                            Icon(Icons.Rounded.AddLink, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(s.actionImport)
                        }
                        OutlinedButton(
                            onClick = onNavigateSubscriptions,
                            modifier = Modifier.testTag("empty_subs_button")
                        ) {
                            Text(s.actionSubscriptions, color = NeonCyan)
                        }
                    }
                }
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { srv ->
                    val isSelected = srv.id == selectedServerId
                    val isConnectedToThis = connectionState is ConnectionState.Connected && connectionState.serverId == srv.id
                    GlassNeonCard(
                        glowColor = when {
                            isConnectedToThis -> SignalEmerald
                            isSelected -> NeonCyan
                            else -> ObsidianOutline
                        },
                        onClick = { onSelectAndConnect(srv) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("server_card_${srv.id}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = ConfigParser.flagEmoji(srv.countryCode),
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = srv.name,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            color = if (isConnectedToThis) SignalEmerald else TextPrimary,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    ProtocolBadge(VpnProtocol.fromName(srv.protocol))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "${srv.host}:${srv.port}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFamily,
                                            color = TextSecondary
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (srv.lastTestedAt != null) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "${s.jitterLabel}: ${srv.jitterMs ?: 0}ms  •  ${s.packetLossLabel}: ${srv.packetLossPercent}%  •  ${s.stabilityLabel}: ${srv.stabilityScore}%",
                                        style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary)
                                    )
                                }
                            }
                            PingPill(
                                pingMs = srv.pingMs,
                                isReachable = srv.isReachable,
                                fallbackText = if (srv.isReachable == false) s.unreachableLabel else s.untestedLabel
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { onProbeSingle(srv) }) {
                                Icon(Icons.Rounded.NetworkCheck, contentDescription = s.testAllPings, tint = NeonCyan, modifier = Modifier.size(20.dp))
                            }
                            IconButton(onClick = { onToggleFavorite(srv) }) {
                                Icon(
                                    imageVector = if (srv.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                    contentDescription = s.favoriteLabel,
                                    tint = if (srv.isFavorite) SignalAmber else TextSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(onClick = { onDeleteServer(srv) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = s.deleteLabel, tint = SignalCrimson, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
