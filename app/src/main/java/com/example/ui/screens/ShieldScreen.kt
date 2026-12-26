package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.AtlasUiState
import com.example.ui.components.Formatters
import com.example.ui.components.PowerShieldOrb
import com.example.ui.components.TrafficSparkline
import com.example.ui.i18n.AtlasStrings
import com.example.ui.theme.AtlasTheme
import com.example.ui.theme.MonoLargeStyle
import com.example.ui.theme.MonoMediumStyle
import com.example.ui.theme.MonoSmallStyle
import com.example.vpn.VpnStatus
import kotlinx.coroutines.delay

@Composable
fun ShieldScreen(
    state: AtlasUiState,
    strings: AtlasStrings,
    onToggleVpn: () -> Unit,
    onRefreshIp: () -> Unit,
    onOpenGateways: () -> Unit,
    onIpCopied: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val ext = AtlasTheme.colors
    val status = state.telemetry.status

    val statusColor by animateColorAsState(
        targetValue = when (status) {
            VpnStatus.CONNECTED -> ext.protectedGreen
            VpnStatus.CONNECTING -> ext.connectingCyan
            VpnStatus.ERROR -> ext.blockedRed
            VpnStatus.DISCONNECTED -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        label = "status_color",
    )

    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(status, state.telemetry.connectedSinceMs) {
        if (status == VpnStatus.CONNECTED && state.telemetry.connectedSinceMs > 0L) {
            while (true) {
                nowMs = System.currentTimeMillis()
                delay(1000L)
            }
        }
    }
    val elapsedMs = if (status == VpnStatus.CONNECTED && state.telemetry.connectedSinceMs > 0L) {
        (nowMs - state.telemetry.connectedSinceMs).coerceAtLeast(0L)
    } else 0L

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Top Brand Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = ext.protectedContainer,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ext.protectedGreen.copy(alpha = 0.35f)),
                    ) {
                        Box(
                            modifier = Modifier.size(38.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = ext.protectedGreen,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = if (status == VpnStatus.CONNECTED) strings.modeBadgeActive else strings.modeBadgeIdle,
                            style = MaterialTheme.typography.labelSmall,
                            color = statusColor,
                        )
                    }
                }

                // Live status indicator pill
                Surface(
                    shape = CircleShape,
                    color = statusColor.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.4f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(statusColor)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when (status) {
                                VpnStatus.CONNECTED -> strings.statusProtected
                                VpnStatus.CONNECTING -> strings.statusConnecting
                                VpnStatus.ERROR -> strings.statusError
                                VpnStatus.DISCONNECTED -> strings.statusUnprotected
                            },
                            style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold),
                            color = statusColor,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        // Network Map Hero Card with Real Public IP
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, ext.cardBorder),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 7.2f),
                ) {
                    val previewPainter = if (LocalInspectionMode.current) {
                        painterResource(R.drawable.img_network_map)
                    } else null

                    AsyncImage(
                        model = R.drawable.img_network_map,
                        contentDescription = stringResource(R.string.cd_network_map_bg),
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize(),
                    )

                    // Gradient readability overlay
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0x88070B10),
                                        Color(0xDD070B10),
                                    )
                                )
                            )
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Public,
                                    contentDescription = null,
                                    tint = ext.connectingCyan,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = strings.publicIpLabel,
                                    style = MonoSmallStyle,
                                    color = Color(0xFFB5C7DA),
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (!state.publicIp.isOffline && state.publicIp.isLoaded) {
                                    IconButton(
                                        onClick = {
                                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            cb.setPrimaryClip(ClipData.newPlainText("Public IP", state.publicIp.ip))
                                            onIpCopied()
                                        },
                                        modifier = Modifier.testTag("copy_ip_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ContentCopy,
                                            contentDescription = stringResource(R.string.cd_copy_ip),
                                            tint = Color(0xFFEBF2F7),
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = onRefreshIp,
                                    modifier = Modifier.testTag("refresh_ip_button"),
                                ) {
                                    if (state.isRefreshingIp) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = ext.protectedGreen,
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = stringResource(R.string.cd_refresh_ip),
                                            tint = Color(0xFFEBF2F7),
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }
                        }

                        Column {
                            Text(
                                text = when {
                                    !state.publicIp.isLoaded -> strings.loadingIp
                                    state.publicIp.isOffline -> strings.offlineIp
                                    else -> state.publicIp.ip
                                },
                                style = MonoLargeStyle.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val locationLine = listOf(
                                state.publicIp.city,
                                state.publicIp.country,
                                state.publicIp.isp,
                            ).filter { it.isNotBlank() }.joinToString(" • ")
                            if (locationLine.isNotBlank()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = locationLine,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFFB5C7DA),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Power Shield Orb Centerpiece
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                PowerShieldOrb(
                    status = status,
                    onClick = onToggleVpn,
                    contentDescriptionText = stringResource(R.string.cd_connect_shield),
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = Formatters.formatDuration(elapsedMs),
                    style = MonoLargeStyle,
                    color = if (status == VpnStatus.CONNECTED) ext.protectedGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = when (status) {
                        VpnStatus.CONNECTED -> strings.tapToDisconnect
                        VpnStatus.CONNECTING -> strings.connectingLabel
                        VpnStatus.ERROR -> state.telemetry.errorMessage ?: strings.statusError
                        VpnStatus.DISCONNECTED -> strings.tapToConnect
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (status == VpnStatus.ERROR) ext.blockedRed else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Active DNS Gateway Quick Selector
        item {
            val active = state.activeGateway
            val latency = state.latencyMap[active.id]
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("active_gateway_card")
                    .clickable(onClick = onOpenGateways),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, ext.cardBorder),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = ext.connectingContainer,
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Box(
                            modifier = Modifier.size(44.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Dns,
                                contentDescription = null,
                                tint = ext.connectingCyan,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.selectedGateway,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = active.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${active.ip} • ${active.region}",
                            style = MonoSmallStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    if (latency != null) {
                        Surface(
                            color = ext.protectedContainer,
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text(
                                text = "${latency}ms",
                                style = MonoSmallStyle,
                                color = ext.protectedGreen,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }

        // Real-Time Telemetry Bento Grid
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, ext.cardBorder),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        TelemetryTile(
                            icon = Icons.Rounded.ArrowDownward,
                            label = strings.downloadLabel,
                            value = Formatters.formatBytes(state.telemetry.bytesIn),
                            accent = ext.connectingCyan,
                            modifier = Modifier.weight(1f),
                        )
                        TelemetryTile(
                            icon = Icons.Rounded.ArrowUpward,
                            label = strings.uploadLabel,
                            value = Formatters.formatBytes(state.telemetry.bytesOut),
                            accent = ext.warningAmber,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    TrafficSparkline(
                        samples = state.telemetry.sparklineSamples,
                        lineColor = if (status == VpnStatus.CONNECTED) ext.protectedGreen else ext.connectingCyan,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        TelemetryTile(
                            icon = Icons.Rounded.CheckCircle,
                            label = strings.queriesAllowed,
                            value = state.telemetry.queriesAllowed.toString(),
                            accent = ext.protectedGreen,
                            modifier = Modifier.weight(1f),
                        )
                        TelemetryTile(
                            icon = Icons.Rounded.Block,
                            label = strings.trackersBlocked,
                            value = state.telemetry.queriesBlocked.toString(),
                            accent = ext.blockedRed,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        // Transparent Technical Mode Note
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, ext.cardBorder.copy(alpha = 0.6f)),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = if (status == VpnStatus.CONNECTED) Icons.Rounded.VerifiedUser else Icons.Rounded.Info,
                        contentDescription = null,
                        tint = if (status == VpnStatus.CONNECTED) ext.protectedGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = strings.shieldInfoNote,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun TelemetryTile(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MonoMediumStyle.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}
