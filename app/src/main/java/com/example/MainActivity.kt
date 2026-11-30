package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.ui.OptimizerDashboardScreen
import com.example.ui.OptimizerViewModel
import com.example.ui.ShizukuGateScreen
import com.example.ui.theme.OptimizTheme

const val ROUTE_SHIZUKU_GATE = "shizuku_gate"
const val ROUTE_OPTIMIZER_DASHBOARD = "optimizer_dashboard"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            OptimizTheme {
                val viewModel: OptimizerViewModel = viewModel()
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                val navController = rememberNavController()
                val lifecycleOwner = LocalLifecycleOwner.current

                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            viewModel.refreshEnvironment()
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                    }
                }

                LaunchedEffect(uiState.shizuku.hasPermission) {
                    val currentRoute = navController.currentBackStackEntry?.destination?.route
                    if (uiState.shizuku.hasPermission && currentRoute == ROUTE_SHIZUKU_GATE) {
                        navController.navigate(ROUTE_OPTIMIZER_DASHBOARD) {
                            popUpTo(ROUTE_SHIZUKU_GATE) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                }

                val startRoute = if (uiState.shizuku.hasPermission) {
                    ROUTE_OPTIMIZER_DASHBOARD
                } else {
                    ROUTE_SHIZUKU_GATE
                }

                NavHost(
                    navController = navController,
                    startDestination = startRoute
                ) {
                    composable(ROUTE_SHIZUKU_GATE) {
                        ShizukuGateScreen(
                            shizukuState = uiState.shizuku,
                            onRequestPermission = viewModel::requestShizukuPermission,
                            onOpenShizukuOrStore = viewModel::openShizukuAppOrStore,
                            onRefreshStatus = viewModel::refreshEnvironment
                        )
                    }

                    composable(ROUTE_OPTIMIZER_DASHBOARD) {
                        OptimizerDashboardScreen(
                            uiState = uiState,
                            events = viewModel.events,
                            onToggleFeature = viewModel::toggleFeature,
                            onActivateAll = viewModel::activateAllAntiLag,
                            onRefreshEnvironment = viewModel::refreshEnvironment,
                            onRequestShizukuPermission = viewModel::requestShizukuPermission,
                            onLaunchGame = viewModel::onLaunchGameClicked,
                            onOpenGameInPlayStore = viewModel::openGameInPlayStore
                        )
                    }
                }
            }
        }
    }
}
