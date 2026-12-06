package com.nexos.app

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.NavDestination.Companion.hierarchy
import com.nexos.app.BuildConfig
import com.nexos.app.dashboard.LandscapeDashboardScreen
import com.nexos.app.navigation.Route
import com.nexos.app.shizuku.ShizukuConnectionScreen
import com.nexos.app.ui.device.scan.DeviceScanScreen
import com.nexos.app.ui.game.details.GameDetailsScreen
import com.nexos.app.ui.home.HomeScreen
import com.nexos.app.ui.library.LibraryScreen
import com.nexos.app.ui.optimizer.OptimizationScreen
import com.nexos.app.ui.overlay.OverlaySettingsScreen
import com.nexos.app.ui.performance.PerformanceScreen
import com.nexos.app.ui.permissions.PermissionManagerScreen
import com.nexos.app.ui.settings.SettingsScreen
import com.nexos.app.ui.updates.UpdatesScreen
import androidx.compose.material.icons.filled.*

@Composable
fun NexosApp() {
    val navController = rememberNavController()
    val backStackEntry = navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry.value?.destination

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            NavigationBar(
                modifier = Modifier.fillMaxWidth(),
                containerColor = androidx.compose.ui.graphics.Color(0xFF0E1628)
            ) {
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
                    label = { Text("Home") },
                    selected = currentDestination?.hierarchy?.any { it.route == Route.Home } == true,
                    onClick = {
                        navController.navigate(Route.Home) {
                            popUpTo(navController.graph.startDestinationId) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.LibraryBooks, contentDescription = "Library") },
                    label = { Text("Library") },
                    selected = currentDestination?.hierarchy?.any { it.route == Route.Library } == true,
                    onClick = {
                        navController.navigate(Route.Library) {
                            popUpTo(navController.graph.startDestinationId) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Tune, contentDescription = "Settings") },
                    label = { Text("Settings") },
                    selected = currentDestination?.hierarchy?.any { it.route == Route.Settings } == true,
                    onClick = {
                        navController.navigate(Route.Settings) {
                            popUpTo(navController.graph.startDestinationId) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
        }
    ) { paddingValues ->
        NavHost(
            navController = navController,
            startDestination = Route.Home,
            modifier = Modifier.padding(paddingValues)
        ) {
            composable(Route.Home) {
                HomeScreen(
                    modifier = Modifier.fillMaxSize(),
                    onNavigateToLibrary = { navController.navigate(Route.Library) },
                    onNavigateToSettings = { navController.navigate(Route.Settings) },
                    onNavigateToDeviceScan = { navController.navigate(Route.DeviceScan) }
                )
            }
            composable(Route.Library) {
                LibraryScreen(
                    modifier = Modifier.fillMaxSize(),
                    onNavigateBack = { navController.popBackStack() },
                    onGameSelected = { packageName -> navController.navigate("game_details/$packageName") }
                )
            }
            composable(
                route = Route.GameDetails,
                arguments = listOf(navArgument("packageName") { type = NavType.StringType })
            ) { entry ->
                val packageName = entry.arguments?.getString("packageName").orEmpty()
                GameDetailsScreen(
                    modifier = Modifier.fillMaxSize(),
                    packageName = packageName,
                    onNavigateBack = { navController.popBackStack() },
                    onOpenDashboard = { navController.navigate(Route.LandscapeDashboard) }
                )
            }
            composable(Route.DeviceScan) {
                DeviceScanScreen(Modifier.fillMaxSize()) { navController.popBackStack() }
            }
            composable(Route.ShizukuSetup) {
                ShizukuConnectionScreen(Modifier.fillMaxSize()) { navController.popBackStack() }
            }
            composable(Route.Optimizer) {
                OptimizationScreen(Modifier.fillMaxSize()) { navController.popBackStack() }
            }
            composable(Route.Performance) {
                PerformanceScreen(Modifier.fillMaxSize()) { navController.popBackStack() }
            }
            composable(Route.LandscapeDashboard) {
                LandscapeDashboardScreen(
                    modifier = Modifier.fillMaxSize(),
                    gameName = "Unknown Game",
                    packageName = "",
                    onNavigateBack = { navController.popBackStack() }
                )
            }
            composable(Route.PermissionManager) {
                PermissionManagerScreen(Modifier.fillMaxSize()) { navController.popBackStack() }
            }
            composable(Route.Overlay) {
                androidx.compose.foundation.layout.Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = androidx.compose.ui.Alignment.Center
                ) {
                    Text(
                        text = "Floating Overlay",
                        style = com.nexos.app.design.NexosTypography.HeadlineMedium,
                        color = com.nexos.app.design.NexosColors.TextOnSurface
                    )
                }
            }
            composable(Route.OverlaySettings) {
                OverlaySettingsScreen(Modifier.fillMaxSize()) { navController.popBackStack() }
            }
            composable(Route.Updates) {
                UpdatesScreen(
                    modifier = Modifier.fillMaxSize(),
                    currentVersionCode = BuildConfig.VERSION_CODE,
                    currentVersionName = BuildConfig.VERSION_NAME,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
            composable(Route.Settings) {
                SettingsScreen(
                    modifier = Modifier.fillMaxSize(),
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateTo = { route -> navController.navigate(route) }
                )
            }
        }
    }
}
