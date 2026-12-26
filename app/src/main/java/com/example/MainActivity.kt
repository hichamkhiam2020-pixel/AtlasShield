package com.example

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.AtlasViewModel
import com.example.ui.i18n.stringsFor
import com.example.ui.screens.FirewallScreen
import com.example.ui.screens.ServersScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ShieldScreen
import com.example.ui.theme.AtlasShieldTheme
import com.example.vpn.VpnStatus

private enum class AtlasTab(
    val route: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    SHIELD("shield", Icons.Rounded.Shield, Icons.Outlined.Shield),
    SERVERS("servers", Icons.Rounded.Dns, Icons.Outlined.Dns),
    FIREWALL("firewall", Icons.Rounded.Policy, Icons.Outlined.Policy),
    SETTINGS("settings", Icons.Rounded.Settings, Icons.Outlined.Settings),
}

class MainActivity : ComponentActivity() {
    private val viewModel: AtlasViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
            val strings = remember(uiState.settings.languageCode) {
                stringsFor(uiState.settings.languageCode)
            }
            val layoutDirection = if (uiState.settings.languageCode == "MA") {
                LayoutDirection.Rtl
            } else {
                LayoutDirection.Ltr
            }

            AtlasShieldTheme(themeMode = uiState.settings.themeMode) {
                CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
                    AtlasRootScaffold(
                        viewModel = viewModel,
                        uiState = uiState,
                        strings = strings,
                        snackbarMessage = snackbarMessage,
                    )
                }
            }
        }
    }
}

@Composable
private fun AtlasRootScaffold(
    viewModel: AtlasViewModel,
    uiState: com.example.ui.AtlasUiState,
    strings: com.example.ui.i18n.AtlasStrings,
    snackbarMessage: String?,
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMessage) {
        if (!snackbarMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(snackbarMessage)
            viewModel.consumeSnackbar()
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ ->
        // Proceed with VPN connection regardless of notification choice on Android 13+
        viewModel.connectVpn(context)
    }

    val vpnPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                viewModel.connectVpn(context)
            }
        } else {
            viewModel.postMessage(strings.vpnPermissionDenied)
        }
    }

    val handleToggleVpn: () -> Unit = {
        if (uiState.telemetry.status == VpnStatus.CONNECTED ||
            uiState.telemetry.status == VpnStatus.CONNECTING
        ) {
            viewModel.disconnectVpn(context)
        } else {
            val prepareIntent = VpnService.prepare(context)
            if (prepareIntent != null) {
                vpnPermissionLauncher.launch(prepareIntent)
            } else {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED
                ) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    viewModel.connectVpn(context)
                }
            }
        }
    }

    val tabLabels = mapOf(
        AtlasTab.SHIELD to strings.navShield,
        AtlasTab.SERVERS to strings.navServers,
        AtlasTab.FIREWALL to strings.navFirewall,
        AtlasTab.SETTINGS to strings.navSettings,
    )

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val navigateToTab: (AtlasTab) -> Unit = { tab ->
        navController.navigate(tab.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isExpanded = maxWidth >= 600.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!isExpanded) {
                        NavigationBar(
                            windowInsets = WindowInsets.navigationBars,
                            containerColor = MaterialTheme.colorScheme.surface,
                        ) {
                            AtlasTab.entries.forEach { tab ->
                                val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tabLabels[tab],
                                        )
                                    },
                                    label = { Text(tabLabels[tab].orEmpty(), maxLines = 1) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    ),
                                    modifier = Modifier.testTag("nav_tab_${tab.route}"),
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (isExpanded) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                        ) {
                            Spacer(modifier = Modifier.weight(1f))
                            AtlasTab.entries.forEach { tab ->
                                val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tabLabels[tab],
                                        )
                                    },
                                    label = { Text(tabLabels[tab].orEmpty(), maxLines = 1) },
                                    modifier = Modifier.testTag("rail_tab_${tab.route}"),
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = AtlasTab.SHIELD.route,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 720.dp),
                        ) {
                            composable(AtlasTab.SHIELD.route) {
                                ShieldScreen(
                                    state = uiState,
                                    strings = strings,
                                    onToggleVpn = handleToggleVpn,
                                    onRefreshIp = viewModel::refreshPublicIp,
                                    onOpenGateways = { navigateToTab(AtlasTab.SERVERS) },
                                    onIpCopied = { viewModel.postMessage(strings.ipCopied) },
                                )
                            }
                            composable(AtlasTab.SERVERS.route) {
                                ServersScreen(
                                    state = uiState,
                                    strings = strings,
                                    onSelectGateway = viewModel::selectGateway,
                                    onScanLatency = viewModel::scanAllLatencies,
                                    onAddCustomGateway = viewModel::addCustomGateway,
                                    onImportConf = { uri ->
                                        viewModel.importWireGuardConf(
                                            context,
                                            uri,
                                            strings.importedProfileSaved,
                                        )
                                    },
                                    onDeleteCustomProfile = viewModel::deleteCustomProfile,
                                )
                            }
                            composable(AtlasTab.FIREWALL.route) {
                                FirewallScreen(
                                    state = uiState,
                                    strings = strings,
                                    onToggleAds = viewModel::setBlockAds,
                                    onToggleMalware = viewModel::setBlockMalware,
                                    onToggleSocial = viewModel::setBlockSocial,
                                    onToggleAdult = viewModel::setBlockAdult,
                                    onSetDomainRule = viewModel::setDomainRule,
                                    onDeleteDomainRule = viewModel::deleteDomainRule,
                                )
                            }
                            composable(AtlasTab.SETTINGS.route) {
                                SettingsScreen(
                                    state = uiState,
                                    strings = strings,
                                    onSetThemeMode = viewModel::setThemeMode,
                                    onSetLanguage = viewModel::setLanguage,
                                    onSetStrictDns = viewModel::setStrictDns,
                                    onSetIpv6Guard = viewModel::setIpv6Guard,
                                    onSetLanBypass = viewModel::setAllowLanBypass,
                                    onSetMtu = viewModel::setMtu,
                                    onAddBypassedPackage = viewModel::addBypassedPackage,
                                    onRemoveBypassedPackage = viewModel::removeBypassedPackage,
                                    onResetStats = { viewModel.resetStats(strings.statsResetToast) },
                                    onClearLogs = { viewModel.clearLogs(strings.logsClearedToast) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
