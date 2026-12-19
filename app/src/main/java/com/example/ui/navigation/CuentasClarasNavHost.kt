package com.example.ui.navigation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.ui.unit.IntOffset
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import android.net.Uri
import com.example.BuildConfig
import com.example.data.local.DebtCategory
import com.example.data.local.DebtDirection
import com.example.data.update.AppUpdateInfo
import com.example.data.update.GitHubUpdateChecker
import com.example.ui.components.AppNotificationOverlay
import com.example.ui.components.LiquidGlassBackdrop
import com.example.ui.components.PaymentSuccessOverlay
import com.example.ui.components.UpdateAvailableDialog
import com.example.ui.theme.debtColors
import com.example.ui.screens.CreditorDetailScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DebtDetailScreen
import com.example.ui.screens.DebtFormScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WelcomeAuthScreen
import com.example.ui.viewmodel.DebtViewModel
import com.example.ui.viewmodel.normalizeCreditorKey
import io.github.jan.supabase.auth.status.SessionStatus

object Routes {
    const val ROUTE_DASHBOARD = "dashboard"
    const val ROUTE_CREDITOR_DETAIL = "creditor_detail/{groupKey}"
    const val ROUTE_DEBT_DETAIL = "debt_detail/{debtId}"
    const val ROUTE_DEBT_ADD = "debt_add?direction={direction}&category={category}&creditor={creditor}"
    const val ROUTE_DEBT_EDIT = "debt_edit/{debtId}"
    const val ROUTE_SETTINGS = "settings"

    fun creditorDetail(groupKey: String): String = "creditor_detail/${Uri.encode(groupKey)}"
    fun debtDetail(debtId: Long): String = "debt_detail/$debtId"
    fun debtAdd(
        direction: DebtDirection,
        category: DebtCategory = DebtCategory.PERSONA,
        creditor: String = "",
    ): String = "debt_add?direction=${direction.name}&category=${category.name}&creditor=${Uri.encode(creditor)}"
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
    val devBypass by viewModel.devBypassAuth.collectAsStateWithLifecycle()
    var availableUpdate by remember { mutableStateOf<AppUpdateInfo?>(null) }
    var createdDebtAmount by remember { mutableStateOf<Double?>(null) }
    var createdDebtIsReceivable by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (BuildConfig.ENABLE_GITHUB_UPDATER) {
            availableUpdate = GitHubUpdateChecker.checkForUpdate()
        }
    }

    LaunchedEffect(sessionStatus) {
        if (sessionStatus is SessionStatus.Authenticated) {
            viewModel.onAppForeground()
        }
    }

    val authUiPhase = when {
        !devBypass && sessionStatus is SessionStatus.Initializing -> 0
        devBypass || sessionStatus is SessionStatus.Authenticated -> 2
        else -> 1
    }

    val isReceivableRoot = authUiPhase == 2 && dashboardState.selectedDirection == DebtDirection.ME_DEBEN
    val slideSpec = tween<IntOffset>(durationMillis = 300, easing = FastOutSlowInEasing)
    val fadeSpec = tween<Float>(durationMillis = 240, easing = FastOutSlowInEasing)

    // Single continuous LiquidGlassBackdrop shared across ALL screens (zero seam/jitter during transitions!)
    LiquidGlassBackdrop(isReceivable = isReceivableRoot) {
        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = authUiPhase,
                transitionSpec = {
                    if (targetState == 2) {
                        (slideInVertically(initialOffsetY = { it / 10 }, animationSpec = slideSpec) + fadeIn(tween(300)))
                            .togetherWith(fadeOut(tween(200)))
                    } else {
                        fadeIn(tween(260))
                            .togetherWith(slideOutVertically(targetOffsetY = { it / 12 }, animationSpec = slideSpec) + fadeOut(tween(200)))
                    }
                },
                label = "auth_root_transition",
            ) { phase ->
                when (phase) {
                    0 -> {
                        Box(modifier = Modifier.fillMaxSize())
                    }
                    2 -> {
                        NavHost(
                            navController = navController,
                            startDestination = Routes.ROUTE_DASHBOARD,
                            enterTransition = {
                                slideInHorizontally(
                                    initialOffsetX = { fullWidth -> (fullWidth * 0.25f).toInt() },
                                    animationSpec = slideSpec,
                                ) + fadeIn(fadeSpec)
                            },
                            exitTransition = {
                                slideOutHorizontally(
                                    targetOffsetX = { fullWidth -> -(fullWidth * 0.12f).toInt() },
                                    animationSpec = slideSpec,
                                ) + fadeOut(fadeSpec)
                            },
                            popEnterTransition = {
                                slideInHorizontally(
                                    initialOffsetX = { fullWidth -> -(fullWidth * 0.12f).toInt() },
                                    animationSpec = slideSpec,
                                ) + fadeIn(fadeSpec)
                            },
                            popExitTransition = {
                                slideOutHorizontally(
                                    targetOffsetX = { fullWidth -> (fullWidth * 0.25f).toInt() },
                                    animationSpec = slideSpec,
                                ) + fadeOut(fadeSpec)
                            },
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
                onGroupClick = { groupKey ->
                    navController.navigate(Routes.creditorDetail(groupKey))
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
            route = Routes.ROUTE_CREDITOR_DETAIL,
            arguments = listOf(navArgument("groupKey") { type = NavType.StringType }),
        ) { backStackEntry ->
            val groupKey = backStackEntry.arguments?.getString("groupKey").orEmpty()
            val group = dashboardState.groupedDebts.firstOrNull { it.groupKey == groupKey }

            CreditorDetailScreen(
                group = group,
                direction = dashboardState.selectedDirection,
                onBack = { navController.popBackStack() },
                onDebtClick = { debtId ->
                    navController.navigate(Routes.debtDetail(debtId))
                },
                onSavePayment = { payment ->
                    viewModel.savePayment(payment)
                },
                onAddDebtForCreditor = { dir, cat, name ->
                    navController.navigate(Routes.debtAdd(dir, cat, name))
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
                onAddDebtForCreditor = { dir, cat, name ->
                    navController.navigate(Routes.debtAdd(dir, cat, name))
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
                },
                navArgument("category") {
                    type = NavType.StringType
                    defaultValue = DebtCategory.PERSONA.name
                },
                navArgument("creditor") {
                    type = NavType.StringType
                    defaultValue = ""
                },
            ),
            enterTransition = {
                slideInVertically(
                    initialOffsetY = { fullHeight -> (fullHeight * 0.18f).toInt() },
                    animationSpec = slideSpec,
                ) + fadeIn(fadeSpec)
            },
            popExitTransition = {
                slideOutVertically(
                    targetOffsetY = { fullHeight -> (fullHeight * 0.18f).toInt() },
                    animationSpec = slideSpec,
                ) + fadeOut(fadeSpec)
            },
        ) { backStackEntry ->
            val dirArg = backStackEntry.arguments?.getString("direction")
            val catArg = backStackEntry.arguments?.getString("category")
            val creditorArg = backStackEntry.arguments?.getString("creditor").orEmpty()
            val initialDir = runCatching { DebtDirection.valueOf(dirArg.orEmpty()) }
                .getOrDefault(DebtDirection.YO_DEBO)
            val initialCat = runCatching { DebtCategory.valueOf(catArg.orEmpty()) }
                .getOrDefault(DebtCategory.PERSONA)
            DebtFormScreen(
                existingDebt = null,
                initialDirection = initialDir,
                initialCategory = initialCat,
                initialCreditorName = creditorArg,
                knownPeopleNames = dashboardState.knownPeopleNames,
                knownInstitutionNames = dashboardState.knownInstitutionNames,
                onBack = { navController.popBackStack() },
                onSave = { debt ->
                    val cameFromSingleDebt = navController.previousBackStackEntry?.destination?.route == Routes.ROUTE_DEBT_DETAIL
                    val samePerson = creditorArg.isNotBlank() &&
                        normalizeCreditorKey(debt.creditorName) == normalizeCreditorKey(creditorArg)
                    viewModel.saveDebt(debt) {
                        createdDebtIsReceivable = debt.direction == DebtDirection.ME_DEBEN
                        createdDebtAmount = debt.totalAmount
                        if (cameFromSingleDebt && samePerson) {
                            val groupKey = normalizeCreditorKey(debt.creditorName)
                            navController.navigate(Routes.creditorDetail(groupKey)) {
                                popUpTo(Routes.ROUTE_DASHBOARD) { inclusive = false }
                            }
                        } else {
                            navController.popBackStack()
                        }
                    }
                },
            )
        }

        composable(
            route = Routes.ROUTE_DEBT_EDIT,
            arguments = listOf(navArgument("debtId") { type = NavType.LongType }),
            enterTransition = {
                slideInVertically(
                    initialOffsetY = { fullHeight -> (fullHeight * 0.18f).toInt() },
                    animationSpec = slideSpec,
                ) + fadeIn(fadeSpec)
            },
            popExitTransition = {
                slideOutVertically(
                    targetOffsetY = { fullHeight -> (fullHeight * 0.18f).toInt() },
                    animationSpec = slideSpec,
                ) + fadeOut(fadeSpec)
            },
        ) { backStackEntry ->
            val debtId = backStackEntry.arguments?.getLong("debtId") ?: return@composable
            val debtFlow = remember(debtId) { viewModel.observeDebt(debtId) }
            val debtWithPayments by debtFlow.collectAsStateWithLifecycle(initialValue = null)

            debtWithPayments?.let { loaded ->
                DebtFormScreen(
                    existingDebt = loaded.debt,
                    knownPeopleNames = dashboardState.knownPeopleNames,
                    knownInstitutionNames = dashboardState.knownInstitutionNames,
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
                    },
                    onEnterDevMode = { viewModel.enterDevMode() },
                )
            }
            }
        }

        AppNotificationOverlay(
            onRetrySync = { viewModel.syncNow {} },
            modifier = Modifier.align(Alignment.TopCenter),
        )

        PaymentSuccessOverlay(
            amount = createdDebtAmount,
            isSettled = false,
            accentColor = if (createdDebtIsReceivable) {
                androidx.compose.material3.MaterialTheme.debtColors.settled
            } else {
                androidx.compose.material3.MaterialTheme.colorScheme.primary
            },
            onFinished = { createdDebtAmount = null },
        )

        availableUpdate?.let { update ->
            UpdateAvailableDialog(
                update = update,
                onDismiss = { availableUpdate = null },
            )
        }
    }
    }
}
