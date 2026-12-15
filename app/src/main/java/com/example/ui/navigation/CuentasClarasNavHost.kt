package com.example.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.local.DebtDirection
import com.example.data.update.AppUpdateInfo
import com.example.data.update.GitHubUpdateChecker
import com.example.ui.components.AppNotificationOverlay
import com.example.ui.components.UpdateAvailableDialog
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DebtDetailScreen
import com.example.ui.screens.DebtFormScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WelcomeAuthScreen
import com.example.ui.viewmodel.DebtViewModel
import io.github.jan.supabase.auth.status.SessionStatus

object Routes {
    const val ROUTE_DASHBOARD = "dashboard"
    const val ROUTE_DEBT_DETAIL = "debt_detail/{debtId}"
    const val ROUTE_DEBT_ADD = "debt_add?direction={direction}"
    const val ROUTE_DEBT_EDIT = "debt_edit/{debtId}"
    const val ROUTE_SETTINGS = "settings"

    fun debtDetail(debtId: Long): String = "debt_detail/$debtId"
    fun debtAdd(direction: DebtDirection): String = "debt_add?direction=${direction.name}"
    fun debtEdit(debtId: Long): String = "debt_edit/$debtId"
}

@Composable
fun CuentasClarasNavHost(
    viewModel: DebtViewModel,
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val dashboardState by viewModel.dashboardState.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val cloudSync by viewModel.cloudSyncSummary.collectAsStateWithLifecycle()
    val sessionStatus by viewModel.authSessionStatus.collectAsStateWithLifecycle()
    var availableUpdate by remember { mutableStateOf<AppUpdateInfo?>(null) }

    LaunchedEffect(Unit) {
        availableUpdate = GitHubUpdateChecker.checkForUpdate()
    }

    LaunchedEffect(sessionStatus) {
        if (sessionStatus is SessionStatus.Authenticated) {
            viewModel.onAppForeground()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (sessionStatus) {
            is SessionStatus.Initializing -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }
            is SessionStatus.Authenticated -> {
                NavHost(
                    navController = navController,
                    startDestination = Routes.ROUTE_DASHBOARD,
                ) {
        composable(Routes.ROUTE_DASHBOARD) {
            DashboardScreen(
                uiState = dashboardState,
                cloudSync = cloudSync,
                onSelectDirection = viewModel::selectDirection,
                onSelectFilter = viewModel::selectFilter,
                onDebtClick = { debtId ->
                    navController.navigate(Routes.debtDetail(debtId))
                },
                onAddDebtClick = { direction ->
                    navController.navigate(Routes.debtAdd(direction))
                },
                onSettingsClick = {
                    navController.navigate(Routes.ROUTE_SETTINGS)
                },
            )
        }

        composable(
            route = Routes.ROUTE_DEBT_DETAIL,
            arguments = listOf(navArgument("debtId") { type = NavType.LongType }),
        ) { backStackEntry ->
            val debtId = backStackEntry.arguments?.getLong("debtId") ?: return@composable
            val debtFlow = remember(debtId) { viewModel.observeDebt(debtId) }
            val debtWithPayments by debtFlow.collectAsStateWithLifecycle(initialValue = null)

            DebtDetailScreen(
                debtWithPayments = debtWithPayments,
                onBack = { navController.popBackStack() },
                onEditDebt = { id ->
                    navController.navigate(Routes.debtEdit(id))
                },
                onDeleteDebt = { id ->
                    viewModel.deleteDebt(id) {
                        navController.popBackStack()
                    }
                },
                onSavePayment = { payment ->
                    viewModel.savePayment(payment)
                },
                onDeletePayment = { paymentId ->
                    viewModel.deletePayment(paymentId)
                },
            )
        }

        composable(
            route = Routes.ROUTE_DEBT_ADD,
            arguments = listOf(
                navArgument("direction") {
                    type = NavType.StringType
                    defaultValue = DebtDirection.YO_DEBO.name
                }
            ),
        ) { backStackEntry ->
            val dirArg = backStackEntry.arguments?.getString("direction")
            val initialDir = runCatching { DebtDirection.valueOf(dirArg.orEmpty()) }
                .getOrDefault(DebtDirection.YO_DEBO)
            DebtFormScreen(
                existingDebt = null,
                initialDirection = initialDir,
                onBack = { navController.popBackStack() },
                onSave = { debt ->
                    viewModel.saveDebt(debt) {
                        navController.popBackStack()
                    }
                },
            )
        }

        composable(
            route = Routes.ROUTE_DEBT_EDIT,
            arguments = listOf(navArgument("debtId") { type = NavType.LongType }),
        ) { backStackEntry ->
            val debtId = backStackEntry.arguments?.getLong("debtId") ?: return@composable
            val debtFlow = remember(debtId) { viewModel.observeDebt(debtId) }
            val debtWithPayments by debtFlow.collectAsStateWithLifecycle(initialValue = null)

            debtWithPayments?.let { loaded ->
                DebtFormScreen(
                    existingDebt = loaded.debt,
                    onBack = { navController.popBackStack() },
                    onSave = { updated ->
                        viewModel.saveDebt(updated) {
                            navController.popBackStack()
                        }
                    },
                )
            }
        }

        composable(Routes.ROUTE_SETTINGS) {
            SettingsScreen(
                themeMode = themeMode,
                userDisplayName = viewModel.currentUserDisplayName(),
                userEmail = viewModel.currentUserEmail(),
                totalDebts = dashboardState.totalDebtCount,
                totalPayments = dashboardState.totalPaymentCount,
                cloudSync = cloudSync,
                onBack = { navController.popBackStack() },
                onSelectThemeMode = viewModel::setThemeMode,
                onToggleAutoSync = viewModel::setAutoSyncEnabled,
                onSignInSupabase = viewModel::signInSupabase,
                onSignUpSupabase = viewModel::signUpSupabase,
                onSignOutSupabase = { onDone ->
                    viewModel.signOutGoogle(context, onDone)
                },
                onSyncNow = viewModel::syncNow,
                onExportJson = viewModel::exportBackupJson,
                onParseJson = viewModel::parseBackupJson,
                onRestoreBackup = viewModel::restoreBackup,
                onLoadSamples = viewModel::loadSampleDebts,
                onClearAllData = viewModel::clearAllData,
            )
        }
    }
            }
            else -> {
                WelcomeAuthScreen(
                    onSignInWithGoogleToken = { idToken, rawNonce, onDone ->
                        viewModel.signInWithGoogle(idToken, rawNonce, onDone)
                    }
                )
            }
        }

        AppNotificationOverlay(
            onRetrySync = { viewModel.syncNow {} },
            modifier = Modifier.align(Alignment.TopCenter),
        )

        availableUpdate?.let { update ->
            UpdateAvailableDialog(
                update = update,
                onDismiss = { availableUpdate = null },
            )
        }
    }
}
