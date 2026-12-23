package com.example.ui.navigation

import android.content.Intent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.NetworkCheck
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.model.AppLanguage
import com.example.data.model.ConnectionState
import com.example.ui.components.CyberBackdrop
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.CodmBoosterScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FpsMonitorScreen
import com.example.ui.screens.ImportConfigScreen
import com.example.ui.screens.NetworkMonitorScreen
import com.example.ui.screens.ServersScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.SubscriptionScreen
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianCardElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.QaderViewModel

object QaderRoutes {
    const val SPLASH = "splash"
    const val DASHBOARD = "dashboard"
    const val SERVERS = "servers"
    const val IMPORT = "import_config"
    const val SUBSCRIPTION = "subscription"
    const val BOOSTER = "codm_booster"
    const val FPS = "fps_monitor"
    const val NETWORK = "network_monitor"
    const val SETTINGS = "settings"
    const val ABOUT = "about"
}

private data class TopTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@Composable
fun QaderNavHost(
    viewModel: QaderViewModel,
    onLaunchVpnConsent: (Intent) -> Unit
) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val s = LocalAppStrings.current
    val snackbarHostState = remember { SnackbarHostState() }

    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val servers by viewModel.servers.collectAsStateWithLifecycle()
    val subscriptions by viewModel.subscriptions.collectAsStateWithLifecycle()
    val selectedServer by viewModel.selectedServer.collectAsStateWithLifecycle()
    val bestGamingServer by viewModel.bestGamingServer.collectAsStateWithLifecycle()
    val connectionState by viewModel.connectionState.collectAsStateWithLifecycle()
    val liveMetrics by viewModel.liveTunnelMetrics.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    val isProbing by viewModel.isProbing.collectAsStateWithLifecycle()
    val fpsTelemetry by viewModel.fpsTelemetry.collectAsStateWithLifecycle()
    val hardwareInfo by viewModel.hardwareInfo.collectAsStateWithLifecycle()
    val codmAdvice by viewModel.codmGraphicsAdvice.collectAsStateWithLifecycle()
    val installedCodmPkg by viewModel.installedCodmPackage.collectAsStateWithLifecycle()
    val activeNetwork by viewModel.activeNetworkInfo.collectAsStateWithLifecycle()
    val networkSamples by viewModel.networkSamples.collectAsStateWithLifecycle()
    val speedDown by viewModel.speedDownHistory.collectAsStateWithLifecycle()
    val speedUp by viewModel.speedUpHistory.collectAsStateWithLifecycle()
    val isNetLoopActive by viewModel.isNetworkMonitorLoopActive.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

    LaunchedEffect(toastMessage) {
        toastMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearToast()
        }
    }

    val tabs = listOf(
        TopTab(QaderRoutes.DASHBOARD, s.navDashboard, Icons.Rounded.Shield, Icons.Outlined.Shield, "tab_dashboard"),
        TopTab(QaderRoutes.SERVERS, s.navServers, Icons.Rounded.Dns, Icons.Outlined.Dns, "tab_servers"),
        TopTab(QaderRoutes.BOOSTER, s.navBooster, Icons.Rounded.SportsEsports, Icons.Outlined.SportsEsports, "tab_booster"),
        TopTab(QaderRoutes.NETWORK, s.navMonitor, Icons.Rounded.NetworkCheck, Icons.Outlined.NetworkCheck, "tab_network"),
        TopTab(QaderRoutes.SETTINGS, s.navSettings, Icons.Rounded.Settings, Icons.Outlined.Settings, "tab_settings")
    )
    val showChrome = currentRoute != null && currentRoute != QaderRoutes.SPLASH

    fun navigateTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        CyberBackdrop {
            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (showChrome && !useRail) {
                        NavigationBar(containerColor = ObsidianSurface.copy(alpha = 0.96f)) {
                            tabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTab(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label, maxLines = 1) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = NeonCyan,
                                        selectedTextColor = NeonCyan,
                                        indicatorColor = ObsidianCardElevated,
                                        unselectedIconColor = TextSecondary,
                                        unselectedTextColor = TextSecondary
                                    ),
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (showChrome && useRail) {
                        NavigationRail(containerColor = ObsidianSurface.copy(alpha = 0.96f)) {
                            tabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTab(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label, maxLines = 1) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = NeonCyan,
                                        selectedTextColor = NeonCyan,
                                        indicatorColor = ObsidianCardElevated,
                                        unselectedIconColor = TextSecondary,
                                        unselectedTextColor = TextSecondary
                                    )
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.fillMaxSize()) {
                        NavHost(
                            navController = navController,
                            startDestination = QaderRoutes.SPLASH
                        ) {
                            composable(QaderRoutes.SPLASH) {
                                SplashScreen(
                                    onFinished = {
                                        navController.navigate(QaderRoutes.DASHBOARD) {
                                            popUpTo(QaderRoutes.SPLASH) { inclusive = true }
                                        }
                                    }
                                )
                            }

                            composable(QaderRoutes.DASHBOARD) {
                                DashboardScreen(
                                    connectionState = connectionState,
                                    liveMetrics = liveMetrics,
                                    selectedServer = selectedServer,
                                    servers = servers,
                                    preferences = preferences,
                                    isSyncing = isSyncing,
                                    onToggleConnect = {
                                        if (connectionState is ConnectionState.Connected || connectionState is ConnectionState.Connecting) {
                                            viewModel.disconnectVpn()
                                        } else {
                                            val srv = selectedServer
                                            if (srv != null) {
                                                viewModel.prepareAndConnect(srv, onLaunchVpnConsent)
                                            } else {
                                                viewModel.showMessage(s.selectServerPrompt)
                                                navController.navigate(QaderRoutes.IMPORT)
                                            }
                                        }
                                    },
                                    onFastestConnect = {
                                        val best = bestGamingServer ?: servers.firstOrNull()
                                        if (best != null) {
                                            viewModel.prepareAndConnect(best, onLaunchVpnConsent)
                                        } else {
                                            viewModel.showMessage(s.emptyServersTitle)
                                            navController.navigate(QaderRoutes.IMPORT)
                                        }
                                    },
                                    onToggleLanguage = {
                                        val next = if (preferences.language == AppLanguage.PERSIAN) AppLanguage.ENGLISH else AppLanguage.PERSIAN
                                        viewModel.setLanguage(next)
                                    },
                                    onSyncNow = {
                                        viewModel.syncAllSubscriptions { summary ->
                                            val msg = when {
                                                summary.subscriptionsProcessed == 0 -> s.emptySubsTitle
                                                summary.lastError != null -> summary.lastError
                                                else -> s.importSuccessMsg.format(summary.serversAdded, summary.serversUpdated)
                                            }
                                            viewModel.showMessage(msg)
                                        }
                                    },
                                    onNavigateServers = { navigateTab(QaderRoutes.SERVERS) },
                                    onNavigateImport = { navController.navigate(QaderRoutes.IMPORT) },
                                    onNavigateSubscriptions = { navController.navigate(QaderRoutes.SUBSCRIPTION) },
                                    onNavigateBooster = { navigateTab(QaderRoutes.BOOSTER) },
                                    onNavigateFps = { navController.navigate(QaderRoutes.FPS) },
                                    onNavigateNetwork = { navigateTab(QaderRoutes.NETWORK) },
                                    onNavigateAbout = { navController.navigate(QaderRoutes.ABOUT) }
                                )
                            }

                            composable(QaderRoutes.SERVERS) {
                                ServersScreen(
                                    servers = servers,
                                    selectedServerId = selectedServer?.id,
                                    connectionState = connectionState,
                                    isProbing = isProbing,
                                    onSelectAndConnect = { srv ->
                                        viewModel.prepareAndConnect(srv, onLaunchVpnConsent)
                                        navigateTab(QaderRoutes.DASHBOARD)
                                    },
                                    onProbeSingle = { viewModel.probeSingleServer(it) },
                                    onProbeAll = { viewModel.probeAllServers() },
                                    onConnectFastest = {
                                        val best = bestGamingServer ?: servers.firstOrNull()
                                        if (best != null) {
                                            viewModel.prepareAndConnect(best, onLaunchVpnConsent)
                                            navigateTab(QaderRoutes.DASHBOARD)
                                        }
                                    },
                                    onToggleFavorite = { viewModel.toggleFavorite(it) },
                                    onDeleteServer = { viewModel.deleteServer(it) },
                                    onNavigateImport = { navController.navigate(QaderRoutes.IMPORT) },
                                    onNavigateSubscriptions = { navController.navigate(QaderRoutes.SUBSCRIPTION) }
                                )
                            }

                            composable(QaderRoutes.IMPORT) {
                                ImportConfigScreen(
                                    onSaveConfigs = { configs, done -> viewModel.importParsedConfigs(configs, done) },
                                    onShowMessage = { viewModel.showMessage(it) },
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(QaderRoutes.SUBSCRIPTION) {
                                SubscriptionScreen(
                                    subscriptions = subscriptions,
                                    preferences = preferences,
                                    isSyncing = isSyncing,
                                    onAddSubscription = { name, url ->
                                        viewModel.addSubscription(name, url, autoSyncNow = true) { summary ->
                                            summary?.let {
                                                viewModel.showMessage(
                                                    it.lastError ?: s.importSuccessMsg.format(it.serversAdded, it.serversUpdated)
                                                )
                                            }
                                        }
                                    },
                                    onToggleSubscription = { viewModel.toggleSubscription(it) },
                                    onSyncSingle = { sub ->
                                        viewModel.syncSingleSubscription(sub) { summary ->
                                            viewModel.showMessage(
                                                summary.lastError ?: s.importSuccessMsg.format(summary.serversAdded, summary.serversUpdated)
                                            )
                                        }
                                    },
                                    onSyncAll = {
                                        viewModel.syncAllSubscriptions { summary ->
                                            viewModel.showMessage(
                                                summary.lastError ?: s.importSuccessMsg.format(summary.serversAdded, summary.serversUpdated)
                                            )
                                        }
                                    },
                                    onDeleteSubscription = { sub, del -> viewModel.deleteSubscription(sub, del) },
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(QaderRoutes.BOOSTER) {
                                CodmBoosterScreen(
                                    bestServer = bestGamingServer ?: selectedServer,
                                    connectionState = connectionState,
                                    liveMetrics = liveMetrics,
                                    preferences = preferences,
                                    graphicsAdvice = codmAdvice,
                                    installedCodmPackage = installedCodmPkg,
                                    isProbing = isProbing,
                                    onToggleGamingMode = { viewModel.setGamingMode(it) },
                                    onSelectProfile = { viewModel.applyGamingProfile(it) },
                                    onToggleSplitTunnel = { viewModel.setSplitTunnelCodm(it) },
                                    onRunPreGameTest = {
                                        val target = bestGamingServer ?: selectedServer
                                        if (target != null) viewModel.probeSingleServer(target)
                                    },
                                    onConnectBestServer = { srv ->
                                        viewModel.prepareAndConnect(srv, onLaunchVpnConsent)
                                    },
                                    onOptimizeMemory = {
                                        val freed = viewModel.optimizeMemory()
                                        viewModel.showMessage(s.memoryFreedMsg.format(freed))
                                    },
                                    onLaunchCodm = {
                                        if (!viewModel.launchCodm()) {
                                            viewModel.showMessage(s.codmNotDetected)
                                        }
                                    },
                                    onNavigateServers = { navigateTab(QaderRoutes.SERVERS) }
                                )
                            }

                            composable(QaderRoutes.FPS) {
                                FpsMonitorScreen(
                                    fpsTelemetry = fpsTelemetry,
                                    hardwareInfo = hardwareInfo,
                                    onStartSampling = { viewModel.startFpsMonitoring() },
                                    onPauseSampling = { viewModel.pauseFpsMonitoring() },
                                    onResetStats = { viewModel.resetFpsStats() },
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(QaderRoutes.NETWORK) {
                                NetworkMonitorScreen(
                                    activeNetworkInfo = activeNetwork,
                                    networkSamples = networkSamples,
                                    speedDownHistory = speedDown,
                                    speedUpHistory = speedUp,
                                    servers = servers,
                                    isLoopActive = isNetLoopActive,
                                    onToggleLoop = { viewModel.toggleNetworkMonitorLoop() },
                                    onClearHistory = { viewModel.clearNetworkHistory() },
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(QaderRoutes.SETTINGS) {
                                SettingsScreen(
                                    preferences = preferences,
                                    onSetLanguage = { viewModel.setLanguage(it) },
                                    onSetAutoSync = { en, hrs -> viewModel.setAutoSync(en, hrs) },
                                    onSetDns = { preset, custom -> viewModel.setDns(preset, custom) },
                                    onSetMtu = { viewModel.setMtu(it) },
                                    onSetAutoReconnect = { viewModel.setAutoReconnect(it) },
                                    onResetPreferences = {
                                        viewModel.resetPreferences()
                                        viewModel.showMessage(s.prefsResetMsg)
                                    },
                                    onNavigateImport = { navController.navigate(QaderRoutes.IMPORT) },
                                    onNavigateSubscriptions = { navController.navigate(QaderRoutes.SUBSCRIPTION) },
                                    onNavigateFps = { navController.navigate(QaderRoutes.FPS) },
                                    onNavigateNetwork = { navigateTab(QaderRoutes.NETWORK) },
                                    onNavigateAbout = { navController.navigate(QaderRoutes.ABOUT) }
                                )
                            }

                            composable(QaderRoutes.ABOUT) {
                                AboutScreen(onBack = { navController.popBackStack() })
                            }
                        }
                    }
                }
            }
        }
    }
}
