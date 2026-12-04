package com.proofalarm.feature.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.padding
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.proofalarm.core.datastore.ThemeMode
import com.proofalarm.feature.alarms.AlarmListScreen
import com.proofalarm.feature.dashboard.DashboardScreen
import com.proofalarm.feature.dashboard.DashboardViewModel
import com.proofalarm.feature.settings.SettingsScreen
import com.proofalarm.feature.settings.SettingsViewModel

private data class Tab(val route: String, val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)
private val tabs = listOf(
    Tab("home", "Home", Icons.Rounded.Home),
    Tab("alarms", "Alarms", Icons.Rounded.Alarm),
    Tab("settings", "Settings", Icons.Rounded.Settings)
)

@Composable
fun ProofAlarmNavHost(modifier: Modifier = Modifier) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    Scaffold(
        modifier = modifier,
        bottomBar = {
            NavigationBar {
                tabs.forEach { tab ->
                    NavigationBarItem(
                        selected = currentRoute == tab.route,
                        onClick = { navController.navigate(tab.route) { popUpTo(navController.graph.findStartDestination().id) { saveState = true }; launchSingleTop = true; restoreState = true } },
                        icon = { Icon(tab.icon, contentDescription = null) },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { padding ->
        NavHost(navController, startDestination = "home", modifier = Modifier.padding(padding)) {
            composable("home") {
                val viewModel: DashboardViewModel = hiltViewModel()
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                DashboardScreen(state, onQuickAdd = { navController.navigate("alarms") })
            }
            composable("alarms") {
                AlarmListScreen(onBackHome = { navController.navigate("home") { popUpTo("home") { inclusive = false }; launchSingleTop = true } })
            }
            composable("settings") {
                val viewModel: SettingsViewModel = hiltViewModel()
                val mode by viewModel.themeMode.collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)
                SettingsScreen(mode, viewModel::setThemeMode)
            }
        }
    }
}



