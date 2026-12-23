package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AddLink
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.RssFeed
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.UserPreferences
import com.example.data.model.AppLanguage
import com.example.data.model.DnsPreset
import com.example.ui.components.GlassNeonCard
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SignalCrimson
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetAutoSync: (enabled: Boolean, hours: Int) -> Unit,
    onSetDns: (DnsPreset, String) -> Unit,
    onSetMtu: (Int) -> Unit,
    onSetAutoReconnect: (Boolean) -> Unit,
    onResetPreferences: () -> Unit,
    onNavigateImport: () -> Unit,
    onNavigateSubscriptions: () -> Unit,
    onNavigateFps: () -> Unit,
    onNavigateNetwork: () -> Unit,
    onNavigateAbout: () -> Unit
) {
    val s = LocalAppStrings.current
    var customDnsText by remember(preferences.customDnsIp) { mutableStateOf(preferences.customDnsIp) }
    var mtuSlider by remember(preferences.mtu) { mutableFloatStateOf(preferences.mtu.toFloat()) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(s.settingsTitle, style = MaterialTheme.typography.headlineMedium.copy(color = TextPrimary))
        }

        // Language Selection
        item {
            GlassNeonCard(glowColor = NeonCyan.copy(alpha = 0.5f), modifier = Modifier.fillMaxWidth()) {
                Text(s.languageSectionTitle, style = MaterialTheme.typography.titleMedium.copy(color = TextPrimary))
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    AppLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = preferences.language == lang,
                            onClick = { onSetLanguage(lang) },
                            label = { Text(lang.displayName, fontWeight = FontWeight.SemiBold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonCyan.copy(alpha = 0.22f),
                                selectedLabelColor = NeonCyan
                            ),
                            modifier = Modifier.weight(1f).testTag("lang_chip_${lang.code}")
                        )
                    }
                }
            }
        }

        // Auto-sync Settings (WorkManager)
        item {
            GlassNeonCard(modifier = Modifier.fillMaxWidth()) {
                Text(s.syncSectionTitle, style = MaterialTheme.typography.titleMedium.copy(color = TextPrimary))
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(s.autoSyncToggle, style = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary))
                    Switch(
                        checked = preferences.autoSyncEnabled,
                        onCheckedChange = { onSetAutoSync(it, preferences.autoSyncIntervalHours) },
                        colors = SwitchDefaults.colors(checkedTrackColor = NeonCyan.copy(alpha = 0.6f))
                    )
                }
                if (preferences.autoSyncEnabled) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(6, 12, 24).forEach { hrs ->
                            FilterChip(
                                selected = preferences.autoSyncIntervalHours == hrs,
                                onClick = { onSetAutoSync(true, hrs) },
                                label = { Text("$hrs ${s.hoursSuffix}") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Tunnel DNS & MTU
        item {
            GlassNeonCard(modifier = Modifier.fillMaxWidth()) {
                Text(s.tunnelSectionTitle, style = MaterialTheme.typography.titleMedium.copy(color = TextPrimary))
                Spacer(modifier = Modifier.height(8.dp))
                Text(s.dnsPresetLabel, style = MaterialTheme.typography.labelMedium.copy(color = TextSecondary))
                Spacer(modifier = Modifier.height(4.dp))
                DnsPreset.entries.forEach { preset ->
                    FilterChip(
                        selected = preferences.dnsPreset == preset && preferences.customDnsIp.isBlank(),
                        onClick = {
                            customDnsText = ""
                            onSetDns(preset, "")
                        },
                        label = { Text(preset.label) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = customDnsText,
                        onValueChange = { customDnsText = it },
                        placeholder = { Text(s.customDnsHint, color = TextSecondary) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonCyan,
                            unfocusedBorderColor = ObsidianOutline,
                            focusedContainerColor = ObsidianCard,
                            unfocusedContainerColor = ObsidianCard,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = { onSetDns(preferences.dnsPreset, customDnsText.trim()) },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianVoid),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(s.applyDnsButton)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(s.mtuLabel, style = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary))
                    Text(
                        "${mtuSlider.toInt()}",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily, color = NeonCyan)
                    )
                }
                Slider(
                    value = mtuSlider,
                    onValueChange = { mtuSlider = it },
                    onValueChangeFinished = { onSetMtu(mtuSlider.toInt()) },
                    valueRange = 1280f..1500f,
                    colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan)
                )

                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(s.autoReconnectTitle, style = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary))
                        Text(s.autoReconnectDesc, style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary))
                    }
                    Switch(
                        checked = preferences.autoReconnect,
                        onCheckedChange = onSetAutoReconnect,
                        colors = SwitchDefaults.colors(checkedTrackColor = NeonCyan.copy(alpha = 0.6f))
                    )
                }
            }
        }

        // More Tools Navigation Hub
        item {
            GlassNeonCard(modifier = Modifier.fillMaxWidth()) {
                Text(s.moreLinksTitle, style = MaterialTheme.typography.titleMedium.copy(color = TextPrimary))
                Spacer(modifier = Modifier.height(6.dp))
                SettingsNavRow(Icons.Rounded.AddLink, s.actionImport, onNavigateImport)
                HorizontalDivider(color = ObsidianOutline.copy(alpha = 0.4f))
                SettingsNavRow(Icons.Rounded.RssFeed, s.actionSubscriptions, onNavigateSubscriptions)
                HorizontalDivider(color = ObsidianOutline.copy(alpha = 0.4f))
                SettingsNavRow(Icons.Rounded.Speed, s.actionFpsMonitor, onNavigateFps)
                HorizontalDivider(color = ObsidianOutline.copy(alpha = 0.4f))
                SettingsNavRow(Icons.Rounded.NetworkCheck, s.actionNetworkMonitor, onNavigateNetwork)
                HorizontalDivider(color = ObsidianOutline.copy(alpha = 0.4f))
                SettingsNavRow(Icons.Rounded.Info, s.actionAbout, onNavigateAbout)
            }
        }

        // Reset Preferences
        item {
            GlassNeonCard(modifier = Modifier.fillMaxWidth()) {
                Text(s.storageSectionTitle, style = MaterialTheme.typography.titleMedium.copy(color = TextPrimary))
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onResetPreferences,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(s.resetPrefsButton, color = SignalCrimson)
                }
            }
        }
    }
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(icon, contentDescription = null, tint = NeonCyan)
            Text(label, style = MaterialTheme.typography.bodyLarge.copy(color = TextPrimary))
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = TextSecondary)
    }
}
