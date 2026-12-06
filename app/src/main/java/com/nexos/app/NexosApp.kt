package com.nexos.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Icons
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberNavigationBarItemSelectedState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.navArgument
import androidx.navigation.compose.rememberNavController
import com.nexos.app.navigation.Route
import com.nexos.app.ui.device.scan.DeviceScanScreen
import com.nexos.app.ui.game.details.GameDetailsScreen
import com.nexos.app.ui.home.HomeScreen
import com.nexos.app.ui.library.LibraryScreen
import com.nexos.app.ui.optimizer.OptimizationScreen
import com.nexos.app.ui.overlay.OverlaySettingsScreen
import com.nexos.app.ui.performance.PerformanceScreen
import com.nexos.app.ui.permissions.PermissionManagerScreen
import com.nexos.app.dashboard.LandscapeDashboardScreen
import com.nexos.app.ui.settings.SettingsScreen
import com.nexos.app.ui.updates.UpdatesScreen
import com.nexos.app.shizuku.ShizukuConnectionScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NexosApp() {
    val navController = rememberNavController()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        content = { paddingValues ->
            NavHost(
                navController = navController,
                startDestination = Route.Home.route,
                modifier = Modifier.padding(paddingValues)
            ) {
                composable(route = Route.Home.route) {
                    HomeScreen(
                        modifier = Modifier.fillMaxSize(),
                        onNavigateToLibrary = { navController.navigate(Route.Library.route) },
                        onNavigateToSettings = { navController.navigate(Route.Settings.route) },
                        onNavigateToDeviceScan = { navController.navigate(Route.DeviceScan.route) },
                    )
                }
                composable(route = Route.Library.route) {
                    LibraryScreen(
                        modifier = Modifier.fillMaxSize(),
                        onNavigateBack = { navController.popBackStack() },
                        onGameSelected = { packageName ->
                            navController.navigate("game_details/$packageName")
                        },
                    )
                }
                composable(
                    route = Route.GameDetails,
                    arguments = listOf(navArgument("packageName") { type = androidx.navigation.NavType.StringType })
                ) { backStackEntry ->
                    val packageName = backStackEntry.arguments?.getString("packageName") ?: ""
                    GameDetailsScreen(
                        modifier = Modifier.fillMaxSize(),
                        packageName = packageName,
                        onNavigateBack = { navController.popBackStack() },
                        onOpenDashboard = {
                            navController.navigate(Route.LandscapeDashboard.route)
                        },
                    )
                }
                composable(route = Route.DeviceScan.route) {
                    DeviceScanScreen(
                        modifier = Modifier.fillMaxSize(),
                        onScanComplete = { navController.popBackStack() },
                    )
                }
                composable(route = Route.ShizukuSetup.route) {
                    ShizukuConnectionScreen(
                        modifier = Modifier.fillMaxSize(),
                        onNavigateBack = { navController.popBackStack() },
                    )
                }
                composable(route = Route.Optimizer.route) {
                    OptimizationScreen(
                        modifier = Modifier.fillMaxSize(),
                        onNavigateBack = { navController.popBackStack() },
                    )
                }
                composable(route = Route.Performance.route) {
                    PerformanceScreen(
                        modifier = Modifier.fillMaxSize(),
                        onNavigateBack = { navController.popBackStack() },
                    )
                }
                composable(route = Route.LandscapeDashboard.route) {
                    LandscapeDashboardScreen(
                        modifier = Modifier.fillMaxSize(),
                        gameName = "Unknown Game",
                        packageName = "",
                        onNavigateBack = { navController.popBackStack() },
                    )
                }
                composable(route = Route.PermissionManager.route) {
                    PermissionManagerScreen(
                        modifier = Modifier.fillMaxSize(),
                        onNavigateBack = { navController.popBackStack() },
                    )
                }
                composable(route = Route.Overlay.route) {
                    androidx.compose.foundation.layout.Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = androidx.compose.ui.Alignment.Center,
                    ) {
                        androidx.compose.material3.Text(
                            text = "Floating Overlay",
                            style = com.nexos.app.design.NexosTypography.HeadlineMedium,
                            color = com.nexos.app.design.NexosColors.TextOnSurface,
                        )
                    }
                }
                composable(route = Route.OverlaySettings.route) {
                    OverlaySettingsScreen(
                        modifier = Modifier.fillMaxSize(),
                        onNavigateBack = { navController.popBackStack() },
                    )
                }
                composable(route = Route.Updates.route) {
                    UpdatesScreen(
                        modifier = Modifier.fillMaxSize(),
                        currentVersionCode = 1,
                        currentVersionName = "1.0.0",
                        onNavigateBack = { navController.popBackStack() },
                    )
                }
                composable(route = Route.Settings.route) {
                    SettingsScreen(
                        modifier = Modifier.fillMaxSize(),
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateTo = { route -> navController.navigate(route) },
                    )
                }
            }
        }
    ) { paddingValues ->
        NavigationBar(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            containerColor = androidx.compose.ui.graphics.Color(0xFF0E1628.toInt()),
        ) {
            NavigationBarItem(
                icon = {
                    Icon(imageVector = Icons.Default.Home, contentDescription = "Home")
                },
                label = { Text(text = "Home") },
                selected = rememberNavigationBarItemSelectedState(
                    route = Route.Home.route,
                    navController = navController,
                ),
                onClick = { navController.navigate(Route.Home.route) },
            )
            NavigationBarItem(
                icon = {
                    Icon(
                        imageVector = Icons.Default.LibraryBooks,
                        contentDescription = "Library",
                    )
                },
                label = { Text(text = "Library") },
                selected = rememberNavigationBarItemSelectedState(
                    route = Route.Library.route,
                    navController = navController,
                ),
                onClick = { navController.navigate(Route.Library.route) },
            )
            NavigationBarItem(
                icon = {
                    Icon(imageVector = Icons.Default.Tune, contentDescription = "Settings")
                },
                label = { Text(text = "Settings") },
                selected = rememberNavigationBarItemSelectedState(
                    route = Route.Settings.route,
                    navController = navController,
                ),
                onClick = { navController.navigate(Route.Settings.route) },
            )
        }
    }
}
