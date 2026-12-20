package com.example.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.CubicBezierEasing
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.example.data.update.AppUpdateChecker
import com.example.ui.components.AppNotificationOverlay
import com.example.ui.components.LiquidGlassBackdrop
import com.example.ui.components.LocalAppHazeState
import com.example.ui.components.PaymentSuccessOverlay
import com.example.ui.components.UpdateDialogHost
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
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
    // Exact BitChord update lifecycle: clear stale APKs on cold start, poll once per launch,
    // rememberSaveable keeps auto-popup once-per-launch across rotations while top-bar icon stays available.
    var updateDialogShown by rememberSaveable { mutableStateOf(false) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    val updateAvailable by AppUpdateChecker.available.collectAsStateWithLifecycle()
    var createdDebtAmount by remember { mutableStateOf<Double?>(null) }
    var createdDebtIsReceivable by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        AppUpdateChecker.clearCache(context)
        if (BuildConfig.ENABLE_GITHUB_UPDATER) {
            AppUpdateChecker.check()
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

    LaunchedEffect(updateAvailable, authUiPhase) {
        if (updateAvailable != null && authUiPhase == 2 && !updateDialogShown) {
            updateDialogShown = true
            showUpdateDialog = true
        }
    }

    BackHandler(enabled = showUpdateDialog) { showUpdateDialog = false }

    val isReceivableRoot = authUiPhase == 2 && dashboardState.selectedDirection == DebtDirection.ME_DEBEN
    // Exact BitChord / UIKit spring-like cubic-bezier curve (0.32, 0.72, 0, 1)
    val iosEase = remember { CubicBezierEasing(0.32f, 0.72f, 0f, 1f) }
    val slideSpec = remember(iosEase) { tween<IntOffset>(durationMillis = 340, easing = iosEase) }
    val fadeSpec = remember(iosEase) { tween<Float>(durationMillis = 260, easing = iosEase) }
    val appHazeState = remember { HazeState() }

    // Single continuous LiquidGlassBackdrop + root HazeState shared across ALL screens & overlays
    CompositionLocalProvider(LocalAppHazeState provides appHazeState) {
        LiquidGlassBackdrop(isReceivable = isReceivableRoot) {
            Box(modifier = Modifier.fillMaxSize()) {
                AnimatedContent(
                    targetState = authUiPhase,
                    modifier = Modifier
                        .fillMaxSize()
                        .hazeSource(appHazeState),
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
                                        initialOffsetX = { fullWidth -> fullWidth },
                                        animationSpec = slideSpec,
                                    )
                                },
                                exitTransition = {
                                    slideOutHorizontally(
                                        targetOffsetX = { fullWidth -> -(fullWidth * 0.25f).toInt() },
                                        animationSpec = slideSpec,
                                    ) + fadeOut(tween(340, easing = iosEase), targetAlpha = 0.85f)
                                },
                                popEnterTransition = {
                                    slideInHorizontally(
                                        initialOffsetX = { fullWidth -> -(fullWidth * 0.25f).toInt() },
                                        animationSpec = slideSpec,
                                    ) + fadeIn(tween(340, easing = iosEase), initialAlpha = 0.85f)
                                },
                                popExitTransition = {
                                    slideOutHorizontally(
                                        targetOffsetX = { fullWidth -> fullWidth },
                                        animationSpec = slideSpec,
                                    )
                                },
                            ) {
        composable(Routes.ROUTE_DASHBOARD) {
            DashboardScreen(
                uiState = dashboardState,
                cloudSync = cloudSync,
                userAvatarUrl = viewModel.currentUserAvatarUrl(),
                updateAvailable = updateAvailable,
                onOpenUpdateDialog = { showUpdateDialog = true },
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
                userAvatarUrl = viewModel.currentUserAvatarUrl(),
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
                onOpenUpdateDialog = { showUpdateDialog = true },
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

        if (showUpdateDialog && authUiPhase == 2) {
            updateAvailable?.let { update ->
                UpdateDialogHost(
                    update = update,
                    hazeState = appHazeState,
                    onClose = { showUpdateDialog = false },
                )
            }
        }
    }
    }
    }
}
