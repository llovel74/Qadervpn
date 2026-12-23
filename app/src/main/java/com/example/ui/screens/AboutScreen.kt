package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.model.VpnProtocol
import com.example.ui.components.GlassNeonCard
import com.example.ui.components.ProtocolBadge
import com.example.ui.components.StatusPill
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val s = LocalAppStrings.current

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
                Text(s.aboutTitle, style = MaterialTheme.typography.headlineMedium.copy(color = TextPrimary))
            }
        }

        item {
            GlassNeonCard(glowColor = NeonCyan, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.img_qader_logo),
                        contentDescription = s.appName,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.dp, NeonCyan.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = s.appName,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = SpaceGroteskFamily,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(s.tagline, style = MaterialTheme.typography.bodySmall.copy(color = NeonCyan))
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${s.versionLabel}: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFamily,
                                color = TextSecondary
                            )
                        )
                    }
                }
            }
        }

        item {
            GlassNeonCard(glowColor = SignalEmerald.copy(alpha = 0.6f), modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = SignalEmerald)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(s.securitySectionTitle, style = MaterialTheme.typography.titleMedium.copy(color = TextPrimary))
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(s.securitySummary, style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary))
            }
        }

        item {
            GlassNeonCard(modifier = Modifier.fillMaxWidth()) {
                Text(s.protocolMatrixTitle, style = MaterialTheme.typography.titleMedium.copy(color = TextPrimary))
                Spacer(modifier = Modifier.height(8.dp))
                VpnProtocol.entries.filter { it != VpnProtocol.UNKNOWN }.forEach { proto ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ProtocolBadge(proto)
                            Text(proto.fullName, style = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary))
                        }
                        StatusPill(
                            text = if (!proto.requiresExternalCore) s.engineReadyTag else s.enginePluginTag,
                            color = if (!proto.requiresExternalCore) SignalEmerald else SignalAmber
                        )
                    }
                }
            }
        }

        item {
            GlassNeonCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = NeonCyan)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(s.methodologyTitle, style = MaterialTheme.typography.titleMedium.copy(color = TextPrimary))
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(s.methodologyBody, style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary))
            }
        }

        item {
            GlassNeonCard(modifier = Modifier.fillMaxWidth()) {
                Text(s.architectureSectionTitle, style = MaterialTheme.typography.titleMedium.copy(color = TextPrimary))
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Kotlin • Jetpack Compose • Material 3 • MVVM • Room Database (KSP) • DataStore Preferences • WorkManager • OkHttp • Android VpnService • Android Keystore AES-256-GCM • Choreographer FPS • TrafficStats",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = JetBrainsMonoFamily,
                        color = NeonCyan
                    )
                )
            }
        }
    }
}
