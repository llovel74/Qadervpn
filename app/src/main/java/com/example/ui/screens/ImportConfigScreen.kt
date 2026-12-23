package com.example.ui.screens

import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ParsedServerConfig
import com.example.ui.components.GlassNeonCard
import com.example.ui.components.ProtocolBadge
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.vpn.ConfigParser

@Composable
fun ImportConfigScreen(
    onSaveConfigs: (List<ParsedServerConfig>, onDone: (Int, Int) -> Unit) -> Unit,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    var rawText by remember { mutableStateOf("") }

    val parsedPreview by remember(rawText) {
        derivedStateOf { ConfigParser.parseBulk(rawText) }
    }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (!content.isNullOrBlank()) {
                    rawText = content
                } else {
                    onShowMessage(s.fileReadErrorMsg)
                }
            } catch (_: Exception) {
                onShowMessage(s.fileReadErrorMsg)
            }
        }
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
                Column {
                    Text(s.importTitle, style = MaterialTheme.typography.headlineMedium.copy(color = TextPrimary))
                    Text(s.importSubtitle, style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary))
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        val clip = cm?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()
                        if (!clip.isNullOrBlank()) {
                            rawText = clip
                        } else {
                            onShowMessage(s.clipboardEmptyMsg)
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).testTag("import_paste_button")
                ) {
                    Icon(Icons.Rounded.ContentPaste, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(s.pasteFromClipboard, color = NeonCyan, maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        filePicker.launch(arrayOf("*/*"))
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).testTag("import_file_button")
                ) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = SignalEmerald, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(s.pickConfigFile, color = SignalEmerald, maxLines = 1)
                }
            }
        }

        item {
            OutlinedTextField(
                value = rawText,
                onValueChange = { rawText = it },
                placeholder = { Text(s.rawConfigHint, color = TextSecondary) },
                minLines = 6,
                maxLines = 12,
                shape = RoundedCornerShape(16.dp),
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    color = TextPrimary
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NeonCyan,
                    unfocusedBorderColor = ObsidianOutline,
                    focusedContainerColor = ObsidianCard,
                    unfocusedContainerColor = ObsidianCard
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("import_raw_input")
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = s.supportedFormatsLabel,
                style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary)
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        onSaveConfigs(parsedPreview) { added, updated ->
                            onShowMessage(s.importSuccessMsg.format(added, updated))
                            rawText = ""
                            onBack()
                        }
                    },
                    enabled = parsedPreview.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianVoid),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).testTag("import_save_button")
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("${s.saveConfigsButton} (${parsedPreview.size})")
                }
                OutlinedButton(
                    onClick = { rawText = "" },
                    enabled = rawText.isNotEmpty(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = s.clearButton, tint = TextSecondary)
                }
            }
        }

        item {
            Text(
                text = "${s.previewDetectedTitle} (${parsedPreview.size})",
                style = MaterialTheme.typography.titleMedium.copy(color = TextPrimary)
            )
        }

        if (parsedPreview.isEmpty()) {
            item {
                GlassNeonCard(modifier = Modifier.fillMaxWidth()) {
                    Text(s.noValidConfigsYet, style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary))
                }
            }
        } else {
            items(parsedPreview) { cfg ->
                GlassNeonCard(glowColor = SignalEmerald, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${ConfigParser.flagEmoji(cfg.countryCode)} ${cfg.name}",
                                style = MaterialTheme.typography.titleMedium.copy(color = TextPrimary, fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "${cfg.host}:${cfg.port}${if (cfg.sniOrSecurity.isNotBlank()) " • ${cfg.sniOrSecurity}" else ""}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily, color = TextSecondary)
                            )
                        }
                        ProtocolBadge(cfg.protocol)
                    }
                }
            }
        }
    }
}
