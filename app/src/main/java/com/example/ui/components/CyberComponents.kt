package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ConnectionState
import com.example.data.model.VpnProtocol
import com.example.ui.theme.BadgeOpenVpn
import com.example.ui.theme.BadgeShadowsocks
import com.example.ui.theme.BadgeSocks5
import com.example.ui.theme.BadgeTrojan
import com.example.ui.theme.BadgeVless
import com.example.ui.theme.BadgeVmess
import com.example.ui.theme.BadgeWireGuard
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonCyanBright
import com.example.ui.theme.NeonSapphire
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianCardElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalCrimson
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.max

@Composable
fun CyberBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .drawBehind {
                // Top neon atmospheric glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(NeonSapphire.copy(alpha = 0.22f), Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.08f),
                        radius = size.width * 0.9f
                    )
                )
                // Subtle cyber grid lines
                val step = 42.dp.toPx()
                val lineColor = NeonCyan.copy(alpha = 0.035f)
                var x = 0f
                while (x < size.width) {
                    drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                    x += step
                }
                var y = 0f
                while (y < size.height) {
                    drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                    y += step
                }
            }
    ) {
        content()
    }
}

@Composable
fun GlassNeonCard(
    modifier: Modifier = Modifier,
    glowColor: Color = ObsidianOutline,
    cornerRadius: Dp = 18.dp,
    elevated: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val bg = if (elevated) ObsidianCardElevated.copy(alpha = 0.88f) else ObsidianCard.copy(alpha = 0.84f)
    val shape = RoundedCornerShape(cornerRadius)
    Surface(
        modifier = modifier
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = bg,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                listOf(glowColor.copy(alpha = 0.72f), ObsidianOutline.copy(alpha = 0.35f))
            )
        )
    ) {
        Column(modifier = Modifier.padding(16.dp), content = content)
    }
}

@Composable
fun NeonConnectButton(
    connectionState: ConnectionState,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "connect_pulse")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (connectionState is ConnectionState.Connecting) 1400 else 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring_rotation"
    )

    val accent = when (connectionState) {
        is ConnectionState.Connected -> SignalEmerald
        is ConnectionState.Connecting -> SignalAmber
        is ConnectionState.Error -> SignalCrimson
        ConnectionState.Disconnected -> NeonCyan
    }

    val coreScale by animateFloatAsState(
        targetValue = if (connectionState is ConnectionState.Connected) 1.03f else 1f,
        animationSpec = spring(dampingRatio = 0.6f),
        label = "core_scale"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(214.dp)
            .testTag("main_connect_button")
    ) {
        // Outer glow & rotating arc
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .scale(if (connectionState is ConnectionState.Disconnected) 1f else pulse)
        ) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.28f), accent.copy(alpha = 0.04f), Color.Transparent)
                )
            )
            val inset = 14.dp.toPx()
            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
            drawArc(
                color = accent.copy(alpha = 0.22f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = 3.dp.toPx())
            )
            drawArc(
                brush = Brush.sweepGradient(listOf(accent.copy(alpha = 0.1f), accent, NeonCyanBright)),
                startAngle = rotation,
                sweepAngle = 115f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
            )
            drawArc(
                color = accent.copy(alpha = 0.7f),
                startAngle = rotation + 180f,
                sweepAngle = 60f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        // Inner clickable reactor core
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(146.dp)
                .scale(coreScale)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        listOf(ObsidianCardElevated, ObsidianVoid)
                    )
                )
                .border(2.dp, accent.copy(alpha = 0.85f), CircleShape)
                .clickable(onClick = onClick)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Rounded.PowerSettingsNew,
                    contentDescription = label,
                    tint = accent,
                    modifier = Modifier.size(44.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        letterSpacing = 0.6.sp
                    ),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun ProtocolBadge(protocol: VpnProtocol, modifier: Modifier = Modifier) {
    val color = when (protocol) {
        VpnProtocol.WIREGUARD -> BadgeWireGuard
        VpnProtocol.VLESS -> BadgeVless
        VpnProtocol.VMESS -> BadgeVmess
        VpnProtocol.TROJAN -> BadgeTrojan
        VpnProtocol.SHADOWSOCKS -> BadgeShadowsocks
        VpnProtocol.SOCKS5 -> BadgeSocks5
        VpnProtocol.OPENVPN -> BadgeOpenVpn
        VpnProtocol.V2RAY -> NeonBlue
        VpnProtocol.UNKNOWN -> TextSecondary
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.6f))
    ) {
        Text(
            text = protocol.shortLabel,
            style = MaterialTheme.typography.labelSmall.copy(
                color = color,
                fontWeight = FontWeight.Bold
            ),
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

fun pingColor(pingMs: Int?, isReachable: Boolean?): Color = when {
    isReachable == false -> SignalCrimson
    pingMs == null -> TextMuted
    pingMs <= 80 -> SignalEmerald
    pingMs <= 160 -> SignalAmber
    else -> SignalCrimson
}

@Composable
fun PingPill(
    pingMs: Int?,
    isReachable: Boolean?,
    fallbackText: String,
    modifier: Modifier = Modifier
) {
    val color = pingColor(pingMs, isReachable)
    val label = when {
        isReachable == false -> fallbackText
        pingMs != null -> "$pingMs ms"
        else -> fallbackText
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.55f))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(color = color, fontWeight = FontWeight.Bold)
            )
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = color.copy(alpha = 0.15f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.6f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(color = color, fontWeight = FontWeight.Bold),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun LiveLineChart(
    primarySeries: List<Float>,
    secondarySeries: List<Float> = emptyList(),
    primaryColor: Color = NeonCyan,
    secondaryColor: Color = SignalEmerald,
    fixedMax: Float? = null,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val gridLines = 4
        val gridColor = ObsidianOutline.copy(alpha = 0.45f)
        for (i in 0..gridLines) {
            val y = h * i / gridLines
            drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
        }

        val combinedMax = fixedMax ?: max(
            10f,
            max(primarySeries.maxOrNull() ?: 10f, secondarySeries.maxOrNull() ?: 10f) * 1.15f
        )

        fun drawSeries(values: List<Float>, color: Color, fill: Boolean) {
            if (values.size < 2) return
            val stepX = w / (values.size - 1).coerceAtLeast(1)
            val linePath = Path()
            val fillPath = Path()
            values.forEachIndexed { idx, v ->
                val x = idx * stepX
                val normalized = (v / combinedMax).coerceIn(0f, 1f)
                val y = h - (normalized * (h - 8.dp.toPx())) - 4.dp.toPx()
                if (idx == 0) {
                    linePath.moveTo(x, y)
                    fillPath.moveTo(x, h)
                    fillPath.lineTo(x, y)
                } else {
                    linePath.lineTo(x, y)
                    fillPath.lineTo(x, y)
                }
            }
            if (fill) {
                fillPath.lineTo((values.size - 1) * stepX, h)
                fillPath.close()
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(listOf(color.copy(alpha = 0.28f), Color.Transparent))
                )
            }
            drawPath(
                path = linePath,
                color = color,
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            // Last dot indicator
            val lastIdx = values.lastIndex
            val lastX = lastIdx * stepX
            val lastY = h - ((values[lastIdx] / combinedMax).coerceIn(0f, 1f) * (h - 8.dp.toPx())) - 4.dp.toPx()
            drawCircle(color = color, radius = 4.dp.toPx(), center = Offset(lastX, lastY))
            drawCircle(color = ObsidianVoid, radius = 1.8.dp.toPx(), center = Offset(lastX, lastY))
        }

        drawSeries(secondarySeries, secondaryColor, fill = false)
        drawSeries(primarySeries, primaryColor, fill = true)
    }
}

@Composable
fun GaugeRing(
    valueText: String,
    label: String,
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
    ringSize: Dp = 128.dp
) {
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(550, easing = FastOutSlowInEasing),
        label = "gauge_progress"
    )
    Box(contentAlignment = Alignment.Center, modifier = modifier.size(ringSize)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 9.dp.toPx()
            val inset = stroke / 2f
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawArc(
                color = ObsidianOutline.copy(alpha = 0.5f),
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            drawArc(
                brush = Brush.sweepGradient(listOf(color.copy(alpha = 0.6f), color, NeonCyanBright)),
                startAngle = 135f,
                sweepAngle = 270f * animated,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = valueText,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(color = TextSecondary)
            )
        }
    }
}

@Composable
fun CyberEmptyState(
    icon: ImageVector = Icons.Rounded.WifiOff,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) {
    GlassNeonCard(
        modifier = modifier.fillMaxWidth(),
        glowColor = NeonCyan.copy(alpha = 0.45f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 18.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(NeonCyan.copy(alpha = 0.12f))
                    .border(1.dp, NeonCyan.copy(alpha = 0.4f), CircleShape)
            ) {
                Icon(icon, contentDescription = title, tint = NeonCyan, modifier = Modifier.size(28.dp))
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(color = TextPrimary),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary),
                textAlign = TextAlign.Center
            )
            if (action != null) {
                Spacer(modifier = Modifier.height(16.dp))
                action()
            }
        }
    }
}

@Composable
fun MetricMiniTile(
    label: String,
    value: String,
    valueColor: Color = TextPrimary,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = ObsidianCard.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, ObsidianOutline.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary),
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    color = valueColor,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
        }
    }
}
