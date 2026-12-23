package com.example.ui.screens

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.RssFeed
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.data.local.SubscriptionEntity
import com.example.data.local.UserPreferences
import com.example.ui.components.CyberEmptyState
import com.example.ui.components.GlassNeonCard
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
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Date

@Composable
fun SubscriptionScreen(
    subscriptions: List<SubscriptionEntity>,
    preferences: UserPreferences,
    isSyncing: Boolean,
    onAddSubscription: (name: String, url: String) -> Unit,
    onToggleSubscription: (SubscriptionEntity) -> Unit,
    onSyncSingle: (SubscriptionEntity) -> Unit,
    onSyncAll: () -> Unit,
    onDeleteSubscription: (SubscriptionEntity, deleteServers: Boolean) -> Unit,
    onBack: () -> Unit
) {
    val s = LocalAppStrings.current
    var showAddDialog by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<SubscriptionEntity?>(null) }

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
                Column(modifier = Modifier.weight(1f)) {
                    Text(s.subscriptionTitle, style = MaterialTheme.typography.headlineMedium.copy(color = TextPrimary))
                    Text(s.subscriptionSubtitle, style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary))
                }
            }
        }

        item {
            GlassNeonCard(glowColor = NeonCyan.copy(alpha = 0.6f), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusPill(
                            text = if (preferences.autoSyncEnabled) s.autoSyncDailyBadge else s.manualOnly,
                            color = if (preferences.autoSyncEnabled) SignalEmerald else SignalAmber
                        )
                        if (preferences.autoSyncEnabled) {
                            Text(
                                text = s.autoSyncIntervalLabel.format(preferences.autoSyncIntervalHours),
                                style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary)
                            )
                        }
                    }
                    Text(
                        text = preferences.lastGlobalSyncMillis?.let {
                            DateFormat.format("MM-dd HH:mm", Date(it)).toString()
                        } ?: s.neverUpdated,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily, color = TextSecondary)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { showAddDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianVoid),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("add_subscription_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(s.addSubscriptionButton, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = onSyncAll,
                        enabled = subscriptions.isNotEmpty() && !isSyncing,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("sync_all_subs_button")
                    ) {
                        if (isSyncing) {
                            CircularProgressIndicator(strokeWidth = 2.dp, color = NeonCyan, modifier = Modifier.size(16.dp))
                        } else {
                            Icon(Icons.Rounded.Sync, contentDescription = s.syncAllNow, tint = NeonCyan, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isSyncing) s.syncingLabel else s.actionSyncNow, color = NeonCyan)
                    }
                }
            }
        }

        if (subscriptions.isEmpty()) {
            item {
                CyberEmptyState(
                    icon = Icons.Rounded.RssFeed,
                    title = s.emptySubsTitle,
                    body = s.emptySubsBody,
                    action = {
                        Button(
                            onClick = { showAddDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianVoid)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(s.addSubscriptionButton)
                        }
                    }
                )
            }
        } else {
            items(subscriptions, key = { it.id }) { sub ->
                GlassNeonCard(
                    glowColor = if (sub.lastError != null) SignalCrimson else if (sub.isEnabled) NeonCyan else ObsidianOutline,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = sub.name,
                                style = MaterialTheme.typography.titleMedium.copy(color = TextPrimary, fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = sub.url,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    color = TextSecondary
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Switch(
                            checked = sub.isEnabled,
                            onCheckedChange = { onToggleSubscription(sub) },
                            colors = SwitchDefaults.colors(checkedTrackColor = NeonCyan.copy(alpha = 0.6f))
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${s.serversImportedCount.format(sub.serverCount)}  •  ${s.lastSyncLabel}: ${
                                sub.lastSyncedAt?.let { DateFormat.format("MM-dd HH:mm", Date(it)).toString() } ?: s.neverUpdated
                            }",
                            style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary)
                        )
                        Row {
                            IconButton(onClick = { onSyncSingle(sub) }, enabled = !isSyncing) {
                                Icon(Icons.Rounded.Sync, contentDescription = s.syncAllNow, tint = NeonCyan, modifier = Modifier.size(20.dp))
                            }
                            IconButton(onClick = { deleteTarget = sub }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = s.deleteLabel, tint = SignalCrimson, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                    if (!sub.lastError.isNullOrBlank()) {
                        Text(
                            text = sub.lastError,
                            style = MaterialTheme.typography.bodySmall.copy(color = SignalCrimson)
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var name by remember { mutableStateOf("") }
        var url by remember { mutableStateOf("") }
        val isHttps = url.trim().startsWith("https://", ignoreCase = true)

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            containerColor = ObsidianCard,
            title = { Text(s.addSubscriptionButton, color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(s.subNameLabel) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonCyan,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("sub_name_input")
                    )
                    OutlinedTextField(
                        value = url,
                        onValueChange = { url = it },
                        label = { Text(s.subUrlLabel) },
                        singleLine = true,
                        supportingText = {
                            if (url.isNotBlank() && !isHttps) {
                                Text(s.subUrlHttpsOnly, color = SignalCrimson)
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonCyan,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("sub_url_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddSubscription(name.trim().ifEmpty { "Subscription" }, url.trim())
                        showAddDialog = false
                    },
                    enabled = isHttps,
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianVoid),
                    modifier = Modifier.testTag("sub_save_confirm_button")
                ) {
                    Text(s.addSubscriptionButton)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text(s.cancelLabel, color = TextSecondary)
                }
            }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = ObsidianCard,
            title = { Text(s.deleteSubDialogTitle, color = TextPrimary) },
            text = { Text(s.deleteSubDialogBody, color = TextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteSubscription(target, true)
                        deleteTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SignalCrimson, contentColor = TextPrimary)
                ) {
                    Text(s.confirmDeleteLabel)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text(s.cancelLabel, color = TextSecondary)
                }
            }
        )
    }
}
