package com.example.rgr.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.kpi.energymonitor.ui.screens.AlertsScreen
import com.kpi.energymonitor.ui.screens.CalculatorScreen
import com.kpi.energymonitor.ui.screens.DashboardScreen
import com.kpi.energymonitor.ui.screens.HistoryScreen
import com.kpi.energymonitor.ui.viewmodel.EnergyViewModel

sealed class Screen(val route: String, val label: String, val icon: ImageVector) {
    data object Dashboard : Screen("dashboard", "Монитор", Icons.Default.Home)
    data object History : Screen("history", "История", Icons.Default.List)
    data object Alerts : Screen("alerts", "Аварии", Icons.Default.Warning)
    data object Calculator : Screen("calculator", "Тариф", Icons.Default.Build)
}

@Composable
fun EnergyApp(viewModel: EnergyViewModel) {
    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsState()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val screens = listOf(
        Screen.Dashboard,
        Screen.History,
        Screen.Alerts,
        Screen.Calculator
    )

    Scaffold(
        bottomBar = {
            NavigationBar {
                screens.forEach { screen ->
                    NavigationBarItem(
                        selected = currentRoute == screen.route,
                        onClick = {
                            navController.navigate(screen.route) {
                                popUpTo(navController.graph.startDestinationId) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(screen.icon, contentDescription = screen.label) },
                        label = { Text(screen.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Dashboard.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Dashboard.route) {
                DashboardScreen(
                    uiState = uiState,
                    onSyncClick = viewModel::syncFromApi,
                    onSimulateClick = viewModel::simulateReading,
                    onDismissError = viewModel::dismissError
                )
            }
            composable(Screen.History.route) {
                HistoryScreen(
                    uiState = uiState,
                    onAddManual = viewModel::addManualReading,
                    onClearHistory = viewModel::clearHistory
                )
            }
            composable(Screen.Alerts.route) {
                AlertsScreen(
                    alerts = uiState.alerts,
                    onAcknowledge = viewModel::acknowledgeAlert
                )
            }
            composable(Screen.Calculator.route) {
                CalculatorScreen(
                    uiState = uiState,
                    onThresholdChange = viewModel::updateThreshold,
                    onCalculateCost = viewModel::calculateCost
                )
            }
        }
    }
}