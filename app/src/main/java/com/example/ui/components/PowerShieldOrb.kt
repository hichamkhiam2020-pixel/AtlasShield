package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AtlasTheme
import com.example.vpn.VpnStatus

@Composable
fun PowerShieldOrb(
    status: VpnStatus,
    onClick: () -> Unit,
    contentDescriptionText: String,
    modifier: Modifier = Modifier,
) {
    val ext = AtlasTheme.colors
    val targetAccent = when (status) {
        VpnStatus.CONNECTED -> ext.protectedGreen
        VpnStatus.CONNECTING -> ext.connectingCyan
        VpnStatus.ERROR -> ext.blockedRed
        VpnStatus.DISCONNECTED -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val accent by animateColorAsState(
        targetValue = targetAccent,
        animationSpec = tween(350),
        label = "orb_accent",
    )

    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "orb_scale",
    )

    val infiniteTransition = rememberInfiniteTransition(label = "orb_rings")
    val pulseProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pulse",
    )
    val spinAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "spin",
    )

    Box(
        modifier = modifier
            .size(236.dp)
            .scale(scale),
        contentAlignment = Alignment.Center,
    ) {
        // Outer ambient halo and animated rings
        Canvas(modifier = Modifier.size(236.dp)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxRadius = size.minDimension / 2f

            // Radial glow backdrop
            if (status == VpnStatus.CONNECTED || status == VpnStatus.CONNECTING) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.24f),
                            accent.copy(alpha = 0.06f),
                            Color.Transparent,
                        ),
                        center = center,
                        radius = maxRadius,
                    ),
                    radius = maxRadius,
                    center = center,
                )
            }

            // Concentric sonar pulse rings when connected
            if (status == VpnStatus.CONNECTED) {
                val r1 = (maxRadius * 0.62f) + (maxRadius * 0.36f * pulseProgress)
                val alpha1 = (1f - pulseProgress) * 0.45f
                drawCircle(
                    color = accent.copy(alpha = alpha1),
                    radius = r1,
                    center = center,
                    style = Stroke(width = 2.dp.toPx()),
                )

                val p2 = (pulseProgress + 0.5f) % 1f
                val r2 = (maxRadius * 0.62f) + (maxRadius * 0.36f * p2)
                val alpha2 = (1f - p2) * 0.35f
                drawCircle(
                    color = accent.copy(alpha = alpha2),
                    radius = r2,
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx()),
                )
            }

            // Crisp base ring track
            val trackRadius = maxRadius * 0.72f
            drawCircle(
                color = accent.copy(alpha = if (status == VpnStatus.DISCONNECTED) 0.18f else 0.32f),
                radius = trackRadius,
                center = center,
                style = Stroke(width = 2.dp.toPx()),
            )

            // Rotating sweep arc while connecting
            if (status == VpnStatus.CONNECTING) {
                val arcSize = trackRadius * 2f
                drawArc(
                    color = accent,
                    startAngle = spinAngle,
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = Offset(center.x - trackRadius, center.y - trackRadius),
                    size = Size(arcSize, arcSize),
                    style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round),
                )
            }

            // Solid precision tick markers around ring
            val tickCount = 24
            for (i in 0 until tickCount) {
                val angleRad = Math.toRadians(i * (360.0 / tickCount))
                val innerR = trackRadius + 8.dp.toPx()
                val outerR = innerR + if (i % 6 == 0) 6.dp.toPx() else 3.dp.toPx()
                val start = Offset(
                    center.x + (innerR * kotlin.math.cos(angleRad)).toFloat(),
                    center.y + (innerR * kotlin.math.sin(angleRad)).toFloat(),
                )
                val end = Offset(
                    center.x + (outerR * kotlin.math.cos(angleRad)).toFloat(),
                    center.y + (outerR * kotlin.math.sin(angleRad)).toFloat(),
                )
                drawLine(
                    color = accent.copy(alpha = if (i % 6 == 0) 0.5f else 0.2f),
                    start = start,
                    end = end,
                    strokeWidth = if (i % 6 == 0) 2.dp.toPx() else 1.2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        }

        // Tactile core power button
        val innerFill = when (status) {
            VpnStatus.CONNECTED -> Brush.linearGradient(
                listOf(ext.protectedContainer.copy(alpha = 0.95f), MaterialTheme.colorScheme.surface)
            )
            VpnStatus.CONNECTING -> Brush.linearGradient(
                listOf(ext.connectingContainer.copy(alpha = 0.95f), MaterialTheme.colorScheme.surface)
            )
            VpnStatus.ERROR -> Brush.linearGradient(
                listOf(ext.blockedContainer.copy(alpha = 0.95f), MaterialTheme.colorScheme.surface)
            )
            VpnStatus.DISCONNECTED -> Brush.linearGradient(
                listOf(MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.colorScheme.surface)
            )
        }

        Box(
            modifier = Modifier
                .size(144.dp)
                .clip(CircleShape)
                .background(innerFill)
                .border(
                    width = 2.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            accent.copy(alpha = if (status == VpnStatus.DISCONNECTED) 0.4f else 0.95f),
                            accent.copy(alpha = 0.2f),
                        )
                    ),
                    shape = CircleShape,
                )
                .testTag("power_shield_button")
                .semantics {
                    role = Role.Button
                    contentDescription = contentDescriptionText
                }
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true, color = accent),
                    onClick = onClick,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = if (status == VpnStatus.CONNECTED) Icons.Rounded.Shield else Icons.Rounded.PowerSettingsNew,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(48.dp),
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = when (status) {
                        VpnStatus.CONNECTED -> "ON"
                        VpnStatus.CONNECTING -> "..."
                        VpnStatus.ERROR -> "RETRY"
                        VpnStatus.DISCONNECTED -> "OFF"
                    },
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.6.sp,
                    ),
                    color = accent,
                )
            }
        }
    }
}
