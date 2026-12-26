package com.hanna.netguard.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.hanna.netguard.R
import com.hanna.netguard.ui.screens.DeviceDetailScreen
import com.hanna.netguard.ui.screens.HomeScreen
import com.hanna.netguard.ui.screens.OnboardingScreen
import com.hanna.netguard.ui.screens.RouterScreen
import com.hanna.netguard.ui.screens.SettingsScreen
import com.hanna.netguard.ui.viewmodel.HannaViewModel
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

sealed class Route(val path: String) {
    data object Onboarding : Route("onboarding")
    data object Home : Route("home")
    data object Router : Route("router")
    data object Settings : Route("settings")
    data object DeviceDetail : Route("device/{mac}") {
        fun create(mac: String): String =
            "device/${URLEncoder.encode(mac, StandardCharsets.UTF_8.toString())}"
    }
}

private data class BottomTab(
    val route: Route,
    val labelRes: Int,
    val icon: ImageVector
)

@Composable
fun HannaNavGraph(viewModel: HannaViewModel) {
    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val startDestination = if (uiState.settings.onboardingCompleted) {
        Route.Home.path
    } else {
        Route.Onboarding.path
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val bottomTabs = listOf(
        BottomTab(Route.Home, R.string.nav_home, Icons.Rounded.Devices),
        BottomTab(Route.Router, R.string.nav_router, Icons.Rounded.Router),
        BottomTab(Route.Settings, R.string.nav_settings, Icons.Rounded.Settings)
    )

    val showBottomBar = currentRoute in listOf(
        Route.Home.path,
        Route.Router.path,
        Route.Settings.path
    )

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    bottomTabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route.path,
                            onClick = {
                                navController.navigate(tab.route.path) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = { Text(stringResource(tab.labelRes)) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Route.Onboarding.path) {
                OnboardingScreen(
                    onFinished = {
                        viewModel.completeOnboarding()
                        navController.navigate(Route.Home.path) {
                            popUpTo(Route.Onboarding.path) { inclusive = true }
                        }
                    }
                )
            }

            composable(Route.Home.path) {
                HomeScreen(
                    uiState = uiState,
                    onScanClick = viewModel::triggerScan,
                    onSearchChange = viewModel::setSearchQuery,
                    onFilterChange = viewModel::setFilter,
                    onToggleGuestMode = viewModel::updateGuestMode,
                    onToggleBlock = viewModel::toggleBlock,
                    onDeviceClick = { mac -> navController.navigate(Route.DeviceDetail.create(mac)) }
                )
            }

            composable(Route.Router.path) {
                RouterScreen(
                    routerInfo = uiState.routerInfo,
                    isProbingUpnp = uiState.isProbingUpnp,
                    onProbeUpnp = viewModel::refreshRouterAndProbeUpnp
                )
            }

            composable(Route.Settings.path) {
                SettingsScreen(
                    settings = uiState.settings,
                    rootStatus = uiState.rootStatus,
                    onMaxDevicesChange = viewModel::updateMaxAllowedDevices,
                    onAutoBlockChange = viewModel::updateAutoBlockOverLimit,
                    onUnknownAlertsChange = viewModel::updateUnknownAlerts,
                    onScanIntervalChange = viewModel::updateScanInterval,
                    onGuestModeChange = viewModel::updateGuestMode,
                    onGuestWindowChange = viewModel::updateGuestWindow,
                    onLanguageChange = viewModel::setLanguage,
                    onRecheckRoot = viewModel::recheckRoot
                )
            }

            composable(
                route = Route.DeviceDetail.path,
                arguments = listOf(navArgument("mac") { type = NavType.StringType })
            ) { entry ->
                val encodedMac = entry.arguments?.getString("mac").orEmpty()
                val mac = URLDecoder.decode(encodedMac, StandardCharsets.UTF_8.toString())
                val device by viewModel.observeDevice(mac).collectAsStateWithLifecycle(initialValue = null)
                val logs by viewModel.observeLogs(mac).collectAsStateWithLifecycle(initialValue = emptyList())
                val samples by viewModel.observeTraffic(mac).collectAsStateWithLifecycle(initialValue = emptyList())

                DeviceDetailScreen(
                    device = device,
                    logs = logs,
                    trafficSamples = samples,
                    settings = uiState.settings,
                    onBack = { navController.popBackStack() },
                    onToggleBlock = viewModel::toggleBlock,
                    onSetThrottle = { limit -> viewModel.setThrottleLimit(mac, limit) },
                    onUpdateIdentity = { alias, type -> viewModel.updateDeviceIdentity(mac, alias, type) },
                    onSetGuestPolicy = { isGuest, start, end ->
                        viewModel.setGuestPolicy(mac, isGuest, start, end)
                    },
                    onSetTrusted = { trusted -> viewModel.setTrusted(mac, trusted) }
                )
            }
        }
    }
}
