package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.AtlasUiState
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AtlasStrings
import com.example.ui.theme.AtlasTheme
import com.example.ui.theme.MonoSmallStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: AtlasUiState,
    strings: AtlasStrings,
    onSetThemeMode: (String) -> Unit,
    onSetLanguage: (String) -> Unit,
    onSetStrictDns: (Boolean) -> Unit,
    onSetIpv6Guard: (Boolean) -> Unit,
    onSetLanBypass: (Boolean) -> Unit,
    onSetMtu: (Int) -> Unit,
    onAddBypassedPackage: (String) -> Unit,
    onRemoveBypassedPackage: (String) -> Unit,
    onResetStats: () -> Unit,
    onClearLogs: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = AtlasTheme.colors
    var packageInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text(
                text = strings.settingsTitle,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        // Appearance & Language
        item {
            SectionHeader(strings.appearanceSection)
            Spacer(modifier = Modifier.height(8.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, ext.cardBorder),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Palette, contentDescription = null, tint = ext.protectedGreen, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.themeLabel, style = MaterialTheme.typography.titleMedium)
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            "DARK" to strings.themeDark,
                            "LIGHT" to strings.themeLight,
                            "SYSTEM" to strings.themeSystem,
                        ).forEach { (key, label) ->
                            FilterChip(
                                selected = state.settings.themeMode == key,
                                onClick = { onSetThemeMode(key) },
                                label = { Text(label) },
                                modifier = Modifier.testTag("theme_chip_$key"),
                            )
                        }
                    }

                    HorizontalDivider(color = ext.cardBorder.copy(alpha = 0.5f))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Language, contentDescription = null, tint = ext.connectingCyan, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.languageLabel, style = MaterialTheme.typography.titleMedium)
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = state.settings.languageCode == lang.code,
                                onClick = { onSetLanguage(lang.code) },
                                label = { Text(lang.displayLabel) },
                                modifier = Modifier.testTag("lang_chip_${lang.code}"),
                            )
                        }
                    }
                }
            }
        }

        // VPN Engine Controls
        item {
            SectionHeader(strings.tunnelSection)
            Spacer(modifier = Modifier.height(8.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, ext.cardBorder),
            ) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    SettingSwitchRow(
                        title = strings.strictDnsTitle,
                        description = strings.strictDnsDesc,
                        checked = state.settings.strictDns,
                        onCheckedChange = onSetStrictDns,
                        testTag = "toggle_strict_dns",
                    )
                    HorizontalDivider(color = ext.cardBorder.copy(alpha = 0.5f), modifier = Modifier.padding(horizontal = 16.dp))
                    SettingSwitchRow(
                        title = strings.ipv6ShieldTitle,
                        description = strings.ipv6ShieldDesc,
                        checked = state.settings.ipv6Guard,
                        onCheckedChange = onSetIpv6Guard,
                        testTag = "toggle_ipv6_guard",
                    )
                    HorizontalDivider(color = ext.cardBorder.copy(alpha = 0.5f), modifier = Modifier.padding(horizontal = 16.dp))
                    SettingSwitchRow(
                        title = strings.lanBypassTitle,
                        description = strings.lanBypassDesc,
                        checked = state.settings.allowLanBypass,
                        onCheckedChange = onSetLanBypass,
                        testTag = "toggle_lan_bypass",
                    )
                    HorizontalDivider(color = ext.cardBorder.copy(alpha = 0.5f), modifier = Modifier.padding(horizontal = 16.dp))

                    // MTU Selector
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "${strings.mtuLabel}: ${state.settings.mtu}",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(1280, 1360, 1400, 1420, 1500).forEach { mtuVal ->
                                FilterChip(
                                    selected = state.settings.mtu == mtuVal,
                                    onClick = { onSetMtu(mtuVal) },
                                    label = { Text("$mtuVal", style = MonoSmallStyle) },
                                    modifier = Modifier.testTag("mtu_chip_$mtuVal"),
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = ext.cardBorder.copy(alpha = 0.5f), modifier = Modifier.padding(horizontal = 16.dp))

                    // Manual Package Bypass (zero-permission split tunneling)
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(strings.bypassAppsTitle, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = strings.bypassAppsHint,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedTextField(
                                value = packageInput,
                                onValueChange = { packageInput = it },
                                placeholder = { Text(strings.addPackageHint) },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("bypass_package_input"),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            IconButton(
                                onClick = {
                                    if (packageInput.isNotBlank()) {
                                        onAddBypassedPackage(packageInput.trim())
                                        packageInput = ""
                                    }
                                },
                                modifier = Modifier.testTag("add_bypass_package_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = stringResource(R.string.cd_add_profile),
                                    tint = ext.protectedGreen,
                                )
                            }
                        }
                        if (state.settings.bypassedPackages.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                state.settings.bypassedPackages.forEach { pkg ->
                                    InputChip(
                                        selected = false,
                                        onClick = { onRemoveBypassedPackage(pkg) },
                                        label = { Text(pkg, style = MonoSmallStyle) },
                                        trailingIcon = {
                                            Icon(
                                                Icons.Rounded.Close,
                                                contentDescription = stringResource(R.string.cd_delete_item),
                                                modifier = Modifier.size(16.dp),
                                            )
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Diagnostics & Data
        item {
            SectionHeader(strings.diagnosticsSection)
            Spacer(modifier = Modifier.height(8.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, ext.cardBorder),
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reset_stats_row")
                            .clickable(onClick = onResetStats)
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = ext.warningAmber)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(strings.resetStatsTitle, style = MaterialTheme.typography.titleMedium)
                    }
                    HorizontalDivider(color = ext.cardBorder.copy(alpha = 0.5f), modifier = Modifier.padding(horizontal = 16.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("clear_logs_row")
                            .clickable(onClick = onClearLogs)
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = null, tint = ext.blockedRed)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(strings.clearLogsTitle, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }

        // About Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, ext.cardBorder.copy(alpha = 0.7f)),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = ext.protectedGreen,
                        modifier = Modifier.size(28.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "${strings.aboutTitle} • v1.0",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = strings.aboutDesc,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title.uppercase(),
        style = MonoSmallStyle,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp),
    )
}

@Composable
private fun SettingSwitchRow(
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
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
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
