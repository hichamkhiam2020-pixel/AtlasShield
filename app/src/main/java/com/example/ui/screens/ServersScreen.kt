package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.DnsGateway
import com.example.data.model.GatewayCategory
import com.example.data.repository.AtlasRepository
import com.example.ui.AtlasUiState
import com.example.ui.components.Formatters
import com.example.ui.i18n.AtlasStrings
import com.example.ui.theme.AtlasTheme
import com.example.ui.theme.MonoSmallStyle

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ServersScreen(
    state: AtlasUiState,
    strings: AtlasStrings,
    onSelectGateway: (DnsGateway) -> Unit,
    onScanLatency: () -> Unit,
    onAddCustomGateway: (name: String, ip: String, region: String, onDone: () -> Unit) -> Unit,
    onImportConf: (android.net.Uri) -> Unit,
    onDeleteCustomProfile: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = AtlasTheme.colors
    var selectedFilter by remember { mutableStateOf("ALL") }
    var showAddSheet by remember { mutableStateOf(false) }

    val confPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) onImportConf(uri)
    }

    val filtered = remember(state.gateways, selectedFilter) {
        when (selectedFilter) {
            "PRIVACY" -> state.gateways.filter { it.category == GatewayCategory.PRIVACY }
            "ADBLOCK" -> state.gateways.filter { it.category == GatewayCategory.ADBLOCK }
            "CUSTOM" -> state.gateways.filter { it.category == GatewayCategory.CUSTOM }
            else -> state.gateways
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddSheet = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_gateway_fab"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.cd_add_profile),
                )
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Column {
                    Text(
                        text = strings.serversTitle,
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = strings.serversSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Action row: Scan Ping + Import .conf
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = onScanLatency,
                        enabled = !state.isScanningLatency,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("scan_latency_button"),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        if (state.isScanningLatency) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.NetworkCheck,
                                contentDescription = stringResource(R.string.cd_scan_latency),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (state.isScanningLatency) strings.scanningPing else strings.scanPing,
                            maxLines = 1,
                        )
                    }

                    OutlinedButton(
                        onClick = { confPicker.launch(arrayOf("*/*")) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("import_conf_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ext.cardBorder),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FileUpload,
                            contentDescription = stringResource(R.string.cd_import_conf),
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = strings.importConf, maxLines = 1)
                    }
                }
            }

            // Filter Chips
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val chips = listOf(
                        "ALL" to strings.filterAll,
                        "PRIVACY" to strings.filterPrivacy,
                        "ADBLOCK" to strings.filterAdBlock,
                        "CUSTOM" to strings.filterCustom,
                    )
                    items(chips) { (key, label) ->
                        FilterChip(
                            selected = selectedFilter == key,
                            onClick = { selectedFilter = key },
                            label = { Text(label, maxLines = 1) },
                            modifier = Modifier.testTag("gateway_filter_$key"),
                        )
                    }
                }
            }

            // Empty Custom State
            if (selectedFilter == "CUSTOM" && filtered.isEmpty()) {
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
                                imageVector = Icons.Rounded.VpnKey,
                                contentDescription = null,
                                tint = ext.connectingCyan,
                                modifier = Modifier.size(40.dp),
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = strings.customVaultTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = strings.emptyCustomHint,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            items(filtered, key = { it.id }) { gw ->
                val isSelected = gw.id == state.activeGateway.id
                val pingMs = state.latencyMap[gw.id]
                val pingColor = when {
                    pingMs == null -> MaterialTheme.colorScheme.onSurfaceVariant
                    pingMs < 60 -> ext.protectedGreen
                    pingMs < 140 -> ext.warningAmber
                    else -> ext.blockedRed
                }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gateway_item_${gw.id}")
                        .clickable { onSelectGateway(gw) },
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) ext.protectedContainer.copy(alpha = 0.45f)
                        else MaterialTheme.colorScheme.surface,
                    ),
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) ext.protectedGreen else ext.cardBorder,
                    ),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Country/type code badge
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Box(
                                modifier = Modifier.size(44.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = Formatters.countryBadge(gw.countryCode),
                                    style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold),
                                    color = if (isSelected) ext.protectedGreen else ext.connectingCyan,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = gw.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${gw.ip} • ${gw.region}",
                                style = MonoSmallStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                gw.badges.forEach { badge ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        shape = RoundedCornerShape(6.dp),
                                    ) {
                                        Text(
                                            text = badge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            if (state.latencyMap.containsKey(gw.id)) {
                                Text(
                                    text = if (pingMs != null) "${pingMs}ms" else "--",
                                    style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold),
                                    color = pingColor,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (gw.isCustom && gw.customProfileId != null) {
                                    IconButton(
                                        onClick = { onDeleteCustomProfile(gw.customProfileId) },
                                        modifier = Modifier.testTag("delete_profile_${gw.customProfileId}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = stringResource(R.string.cd_delete_item),
                                            tint = ext.blockedRed,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = if (isSelected) ext.protectedGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                        }
                    }
                }
            }

            if (state.customProfiles.any { it.isImportedConf }) {
                item {
                    Text(
                        text = strings.confNote,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp, bottom = 72.dp),
                    )
                }
            } else {
                item { Spacer(modifier = Modifier.height(72.dp)) }
            }
        }
    }

    if (showAddSheet) {
        AddGatewayBottomSheet(
            strings = strings,
            onDismiss = { showAddSheet = false },
            onSave = { name, ip, region ->
                onAddCustomGateway(name, ip, region) {
                    showAddSheet = false
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddGatewayBottomSheet(
    strings: AtlasStrings,
    onDismiss: () -> Unit,
    onSave: (name: String, ip: String, region: String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var ip by remember { mutableStateOf("") }
    var region by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = strings.addGateway,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(strings.profileNameLabel) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("custom_gateway_name_input"),
            )
            OutlinedTextField(
                value = ip,
                onValueChange = {
                    ip = it
                    error = null
                },
                label = { Text(strings.dnsIpLabel) },
                placeholder = { Text("94.140.14.14") },
                isError = error != null,
                supportingText = error?.let { { Text(it) } },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("custom_gateway_ip_input"),
            )
            OutlinedTextField(
                value = region,
                onValueChange = { region = it },
                label = { Text(strings.regionLabel) },
                placeholder = { Text("Casablanca / Europe") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("custom_gateway_region_input"),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 20.dp),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("cancel_gateway_button"),
                ) {
                    Text(strings.cancelLabel)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        if (!AtlasRepository.isValidIpv4(ip)) {
                            error = strings.invalidIpError
                        } else {
                            val finalName = name.trim().ifBlank { "Custom DNS" }
                            onSave(finalName, ip.trim(), region.trim().ifBlank { "Custom" })
                        }
                    },
                    modifier = Modifier.testTag("save_gateway_button"),
                ) {
                    Text(strings.saveLabel)
                }
            }
        }
    }
}
