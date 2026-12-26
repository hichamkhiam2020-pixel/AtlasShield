package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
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
import com.example.ui.i18n.AtlasStrings
import com.example.ui.theme.AtlasTheme
import com.example.ui.theme.MonoSmallStyle

@Composable
fun FirewallScreen(
    state: AtlasUiState,
    strings: AtlasStrings,
    onToggleAds: (Boolean) -> Unit,
    onToggleMalware: (Boolean) -> Unit,
    onToggleSocial: (Boolean) -> Unit,
    onToggleAdult: (Boolean) -> Unit,
    onSetDomainRule: (domain: String, isBlocked: Boolean) -> Unit,
    onDeleteDomainRule: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = AtlasTheme.colors
    var domainInput by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }
    var logFilter by remember { mutableStateOf("ALL") }

    val filteredLogs = remember(state.dnsLogs, searchQuery, logFilter) {
        state.dnsLogs.filter { log ->
            val matchesFilter = when (logFilter) {
                "BLOCKED" -> log.isBlocked
                "ALLOWED" -> !log.isBlocked
                else -> true
            }
            val matchesSearch = searchQuery.isBlank() ||
                log.domain.contains(searchQuery.trim(), ignoreCase = true)
            matchesFilter && matchesSearch
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Hero Banner Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, ext.cardBorder),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 6.5f),
                ) {
                    val previewPainter = if (LocalInspectionMode.current) {
                        painterResource(R.drawable.img_dns_shield_banner)
                    } else null

                    AsyncImage(
                        model = R.drawable.img_dns_shield_banner,
                        contentDescription = stringResource(R.string.cd_firewall_banner),
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize(),
                    )

                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(Color(0xE8070B10), Color(0x44070B10))
                                )
                            )
                    )

                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(18.dp),
                    ) {
                        Text(
                            text = strings.firewallTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = strings.firewallSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFC2D4E6),
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            color = ext.blockedContainer.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, ext.blockedRed.copy(alpha = 0.5f)),
                        ) {
                            Text(
                                text = "${state.telemetry.queriesBlocked} ${strings.trackersBlocked}",
                                style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold),
                                color = ext.blockedRed,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
        }

        // Category Blocklist Switches
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, ext.cardBorder),
            ) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    FirewallToggleRow(
                        icon = Icons.Rounded.Block,
                        iconTint = ext.blockedRed,
                        title = strings.blockAdsTitle,
                        description = strings.blockAdsDesc,
                        checked = state.settings.blockAds,
                        onCheckedChange = onToggleAds,
                        testTag = "toggle_block_ads",
                    )
                    HorizontalDivider(color = ext.cardBorder.copy(alpha = 0.5f), modifier = Modifier.padding(horizontal = 16.dp))
                    FirewallToggleRow(
                        icon = Icons.Rounded.Security,
                        iconTint = ext.warningAmber,
                        title = strings.blockMalwareTitle,
                        description = strings.blockMalwareDesc,
                        checked = state.settings.blockMalware,
                        onCheckedChange = onToggleMalware,
                        testTag = "toggle_block_malware",
                    )
                    HorizontalDivider(color = ext.cardBorder.copy(alpha = 0.5f), modifier = Modifier.padding(horizontal = 16.dp))
                    FirewallToggleRow(
                        icon = Icons.Rounded.Share,
                        iconTint = ext.connectingCyan,
                        title = strings.blockSocialTitle,
                        description = strings.blockSocialDesc,
                        checked = state.settings.blockSocial,
                        onCheckedChange = onToggleSocial,
                        testTag = "toggle_block_social",
                    )
                    HorizontalDivider(color = ext.cardBorder.copy(alpha = 0.5f), modifier = Modifier.padding(horizontal = 16.dp))
                    FirewallToggleRow(
                        icon = Icons.Rounded.VisibilityOff,
                        iconTint = ext.protectedGreen,
                        title = strings.blockAdultTitle,
                        description = strings.blockAdultDesc,
                        checked = state.settings.blockAdult,
                        onCheckedChange = onToggleAdult,
                        testTag = "toggle_block_adult",
                    )
                }
            }
        }

        // Custom Domain Rule Editor
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, ext.cardBorder),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = strings.customRulesTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    OutlinedTextField(
                        value = domainInput,
                        onValueChange = { domainInput = it },
                        placeholder = { Text(strings.addDomainPlaceholder) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_domain_input"),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = {
                                if (domainInput.isNotBlank()) {
                                    onSetDomainRule(domainInput, true)
                                    domainInput = ""
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("block_domain_button"),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Rounded.Block, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.blockAction)
                        }
                        OutlinedButton(
                            onClick = {
                                if (domainInput.isNotBlank()) {
                                    onSetDomainRule(domainInput, false)
                                    domainInput = ""
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("allow_domain_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, ext.protectedGreen.copy(alpha = 0.6f)),
                        ) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = ext.protectedGreen,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.allowAction, color = ext.protectedGreen)
                        }
                    }

                    if (state.domainRules.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        state.domainRules.forEach { rule ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp, top = 4.dp, bottom = 4.dp, end = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Surface(
                                        color = if (rule.isBlocked) ext.blockedContainer else ext.protectedContainer,
                                        shape = RoundedCornerShape(6.dp),
                                    ) {
                                        Text(
                                            text = if (rule.isBlocked) strings.blockedBadge else strings.allowedBadge,
                                            style = MonoSmallStyle,
                                            color = if (rule.isBlocked) ext.blockedRed else ext.protectedGreen,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = rule.domain,
                                        style = MonoSmallStyle,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    IconButton(
                                        onClick = { onDeleteDomainRule(rule.id) },
                                        modifier = Modifier.testTag("delete_rule_${rule.id}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = stringResource(R.string.cd_delete_item),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Live DNS Activity Header + Search + Filters
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = strings.liveLogTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(strings.searchDomainHint) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_dns_logs_input"),
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val chips = listOf(
                        "ALL" to strings.filterAll,
                        "BLOCKED" to strings.filterBlocked,
                        "ALLOWED" to strings.filterAllowed,
                    )
                    items(chips) { (key, label) ->
                        FilterChip(
                            selected = logFilter == key,
                            onClick = { logFilter = key },
                            label = { Text(label) },
                            modifier = Modifier.testTag("log_filter_$key"),
                        )
                    }
                }
            }
        }

        if (filteredLogs.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, ext.cardBorder),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Policy,
                            contentDescription = null,
                            tint = ext.connectingCyan,
                            modifier = Modifier.size(40.dp),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = strings.emptyLogsTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = strings.emptyLogsHint,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else {
            items(filteredLogs, key = { it.id }) { log ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSetDomainRule(log.domain, !log.isBlocked) },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, ext.cardBorder.copy(alpha = 0.7f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = log.domain,
                                style = MonoSmallStyle.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${Formatters.formatTimestamp(log.timestamp)} • ${log.reason}" +
                                    if (!log.isBlocked && log.latencyMs > 0) " • ${log.latencyMs}ms" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                        Surface(
                            color = if (log.isBlocked) ext.blockedContainer else ext.protectedContainer,
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Text(
                                text = if (log.isBlocked) strings.blockedBadge else strings.allowedBadge,
                                style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold),
                                color = if (log.isBlocked) ext.blockedRed else ext.protectedGreen,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun FirewallToggleRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(22.dp),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
        )
    }
}
