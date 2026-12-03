package com.workbuddy.ledger.core.ui

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.workbuddy.ledger.core.datastore.ThemeMode
import com.workbuddy.ledger.feature.assets.AssetsScreen
import com.workbuddy.ledger.feature.ledger.LedgerScreen
import com.workbuddy.ledger.feature.onboarding.OnboardingDraft
import com.workbuddy.ledger.feature.onboarding.OnboardingScreen
import com.workbuddy.ledger.feature.planning.PlanningScreen
import com.workbuddy.ledger.feature.settings.SettingsScreen
import com.workbuddy.ledger.feature.statistics.StatisticsScreen

object LedgerRoutes {
    const val LEDGER = "ledger"
    const val STATISTICS = "statistics"
    const val PLANNING = "planning"
    const val ASSETS = "assets"
    const val SETTINGS = "settings"
}

private data class MainTab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    MainTab(LedgerRoutes.LEDGER, "账本", Icons.Rounded.AccountBalanceWallet),
    MainTab(LedgerRoutes.STATISTICS, "统计", Icons.Rounded.BarChart),
    MainTab(LedgerRoutes.PLANNING, "计划", Icons.Rounded.CalendarMonth),
    MainTab(LedgerRoutes.ASSETS, "资产", Icons.Rounded.Diamond),
    MainTab(LedgerRoutes.SETTINGS, "我的", Icons.Rounded.Person),
)

@Composable
fun LedgerApp(
    onboarded: Boolean,
    themeMode: ThemeMode,
    onCompleteOnboarding: (OnboardingDraft) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
) {
    if (!onboarded) {
        OnboardingScreen(onComplete = onCompleteOnboarding)
        return
    }
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    Scaffold(
        bottomBar = {
            NavigationBar {
                tabs.forEach { tab ->
                    NavigationBarItem(
                        selected = currentRoute == tab.route,
                        onClick = {
                            navController.navigate(tab.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) },
                    )
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = LedgerRoutes.LEDGER,
            modifier = Modifier.padding(padding),
            enterTransition = { fadeIn() + slideInHorizontally(initialOffsetX = { it / 20 }) },
            exitTransition = { fadeOut() },
            popEnterTransition = { fadeIn() },
            popExitTransition = { fadeOut() + slideOutHorizontally(targetOffsetX = { it / 20 }) },
        ) {
            composable(LedgerRoutes.LEDGER) {
                LedgerScreen()
            }
            composable(LedgerRoutes.STATISTICS) {
                StatisticsScreen()
            }
            composable(LedgerRoutes.PLANNING) {
                PlanningScreen()
            }
            composable(LedgerRoutes.ASSETS) {
                AssetsScreen()
            }
            composable(LedgerRoutes.SETTINGS) {
                SettingsScreen(themeMode = themeMode, onThemeModeChange = onThemeModeChange)
            }
        }
    }
}

@Composable
private fun PlaceholderScreen(title: String, subtitle: String, icon: ImageVector) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(56.dp), tint = MaterialTheme.colorScheme.primary)
        Text(title, style = MaterialTheme.typography.headlineLarge, modifier = Modifier.padding(top = 20.dp))
        Text(
            subtitle,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}
