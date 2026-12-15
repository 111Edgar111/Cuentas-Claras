package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.SyncProblem
import androidx.compose.ui.draw.clip
import com.example.data.local.DebtDirection
import com.example.data.sync.CloudSyncStatus
import com.example.data.sync.CloudSyncSummary
import com.example.util.Formatters
import com.example.ui.components.DebtItemCard
import com.example.ui.components.EmptyDebtsState
import com.example.ui.components.HeroSummaryCard
import com.example.ui.components.LiquidGlassBackdrop
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.LocalLiquidBackdrop
import com.example.ui.components.OverdueAlertBanner
import com.example.ui.components.UpcomingPaymentCard
import com.example.ui.components.liquid.LiquidBottomTab
import com.example.ui.components.liquid.LiquidBottomTabs
import com.example.ui.components.liquid.LiquidButton
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.example.ui.theme.debtColors
import com.example.ui.viewmodel.DashboardUiState
import com.example.ui.viewmodel.DebtFilter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    uiState: DashboardUiState,
    cloudSync: CloudSyncSummary,
    onSelectDirection: (DebtDirection) -> Unit,
    onSelectFilter: (DebtFilter) -> Unit,
    onDebtClick: (Long) -> Unit,
    onAddDebtClick: (DebtDirection) -> Unit,
    onSettingsClick: () -> Unit,
) {
    val semantic = MaterialTheme.debtColors
    val isReceivable = uiState.selectedDirection == DebtDirection.ME_DEBEN

    val backdrop = LocalLiquidBackdrop.current
    val scrollContentBackdrop = rememberLayerBackdrop()
    val fabBackdrop = if (backdrop != null) {
        rememberCombinedBackdrop(backdrop, scrollContentBackdrop)
    } else null
    val isLightTheme = MaterialTheme.colorScheme.background.red > 0.5f
    val glassSurfaceColor = if (isLightTheme) Color.White.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.12f)

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                ),
                title = {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                },
                actions = {
                    if (backdrop != null) {
                        LiquidButton(
                            onClick = onSettingsClick,
                            backdrop = backdrop,
                            modifier = Modifier
                                .padding(end = 12.dp)
                                .testTag("settings_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = stringResource(R.string.action_settings),
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    } else {
                        IconButton(
                            onClick = onSettingsClick,
                            modifier = Modifier.testTag("settings_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = stringResource(R.string.action_settings),
                                tint = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            val fabAccent = if (isReceivable) semantic.settled else MaterialTheme.colorScheme.primary
            if (fabBackdrop != null) {
                LiquidButton(
                    onClick = { onAddDebtClick(uiState.selectedDirection) },
                    backdrop = fabBackdrop,
                    tint = fabAccent,
                    modifier = Modifier
                        .height(54.dp)
                        .testTag("fab_new_debt"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = Color.White,
                    )
                    Text(
                        text = if (isReceivable) "Nuevo cobro" else stringResource(R.string.action_new_debt),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                }
            } else {
                ExtendedFloatingActionButton(
                    onClick = { onAddDebtClick(uiState.selectedDirection) },
                    containerColor = fabAccent,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("fab_new_debt"),
                    icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    text = { Text(if (isReceivable) "Nuevo cobro" else stringResource(R.string.action_new_debt)) },
                )
            }
        },
    ) { innerPadding ->
        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .layerBackdrop(scrollContentBackdrop),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = 104.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // 0. Exact Kyant0 LiquidBottomTabs Direction Switcher (Yo debo vs Me deben) + Net Balance
                item(key = "direction_switcher") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (backdrop != null) {
                            LiquidBottomTabs(
                                selectedTabIndex = { DebtDirection.entries.indexOf(uiState.selectedDirection) },
                                onTabSelected = { index ->
                                    DebtDirection.entries.getOrNull(index)?.let(onSelectDirection)
                                },
                                backdrop = backdrop,
                                tabsCount = DebtDirection.entries.size,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("direction_segmented_row"),
                            ) {
                                DebtDirection.entries.forEach { dir ->
                                    LiquidBottomTab(
                                        onClick = { onSelectDirection(dir) },
                                        modifier = Modifier.testTag("direction_tab_${dir.name.lowercase()}"),
                                    ) {
                                        val tabContentColor = LocalContentColor.current
                                        Icon(
                                            imageVector = if (dir == DebtDirection.ME_DEBEN) {
                                                Icons.Rounded.ArrowDownward
                                            } else {
                                                Icons.Rounded.ArrowUpward
                                            },
                                            contentDescription = null,
                                            tint = tabContentColor,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = dir.displayName,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = tabContentColor,
                                        )
                                    }
                                }
                            }
                        }

                        if (uiState.totalToPay > 0.0 || uiState.totalToCollect > 0.0) {
                            val net = uiState.netBalance
                            val netPositive = net >= 0.0
                            LiquidGlassSurface(
                                shape = RoundedCornerShape(16.dp),
                                tintColor = if (netPositive) semantic.settled else semantic.upcoming,
                                elevation = 4.dp,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "Balance neto (Me deben − Yo debo)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = (if (net > 0) "+" else "") + Formatters.formatMxn(net),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (netPositive) semantic.settled else semantic.overdue,
                                    )
                                }
                            }
                        }
                    }
                }

                // 1. Hero Summary Card (smooth AGSL-safe fade on Yo debo <-> Me deben)
                item(key = "hero_summary") {
                    AnimatedContent(
                        targetState = uiState.selectedDirection,
                        transitionSpec = {
                            fadeIn(tween(220)).togetherWith(fadeOut(tween(180)))
                        },
                        label = "hero_direction_transition",
                    ) { dir ->
                        HeroSummaryCard(
                            direction = dir,
                            totalPending = uiState.totalPending,
                            personasPending = uiState.personasPending,
                            institucionesPending = uiState.institucionesPending,
                            totalOriginalActive = uiState.totalOriginalActive,
                            totalPaidActive = uiState.totalPaidActive,
                            activeCount = uiState.activeCount,
                            settledCount = uiState.settledCount,
                        )
                    }
                }

                // 2. Overdue Alert Banner
                if (uiState.overdueItems.isNotEmpty()) {
                    item(key = "overdue_banner") {
                        val firstOverdue = uiState.overdueItems.first()
                        AnimatedVisibility(
                            visible = true,
                            enter = fadeIn(),
                            exit = fadeOut(),
                        ) {
                            OverdueAlertBanner(
                                overdueCount = uiState.overdueItems.size,
                                firstOverdueName = firstOverdue.data.debt.creditorName,
                                firstOverdueStatus = firstOverdue.schedule.statusLabel,
                                onClick = { onDebtClick(firstOverdue.data.debt.id) },
                            )
                        }
                    }
                }

                // 3. Upcoming Payments (Next 7-15 days)
                if (uiState.upcomingItems.isNotEmpty()) {
                    item(key = "upcoming_section") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (isReceivable) "Próximos cobros" else stringResource(R.string.dashboard_upcoming_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                                Text(
                                    text = stringResource(R.string.dashboard_upcoming_subtitle),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                contentPadding = PaddingValues(end = 4.dp),
                            ) {
                                items(
                                    items = uiState.upcomingItems,
                                    key = { "upcoming_${it.data.debt.id}" },
                                ) { displayItem ->
                                    UpcomingPaymentCard(
                                        item = displayItem.data,
                                        schedule = displayItem.schedule,
                                        onClick = { onDebtClick(displayItem.data.debt.id) },
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. Filter Header & Chips
                item(key = "filters") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (isReceivable) "Cuentas por cobrar" else stringResource(R.string.dashboard_all_debts_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(vertical = 4.dp),
                        ) {
                            items(DebtFilter.entries) { filter ->
                                val selected = uiState.selectedFilter == filter
                                val filterIcon = when (filter) {
                                    DebtFilter.TODAS -> Icons.Rounded.GridView
                                    DebtFilter.PERSONAS -> Icons.Rounded.Person
                                    DebtFilter.INSTITUCIONES -> Icons.Rounded.AccountBalance
                                    DebtFilter.LIQUIDADAS -> Icons.Rounded.CheckCircle
                                }
                                val accentColor = when (filter) {
                                    DebtFilter.PERSONAS -> semantic.person
                                    DebtFilter.INSTITUCIONES -> semantic.institution
                                    DebtFilter.LIQUIDADAS -> semantic.settled
                                    DebtFilter.TODAS -> if (isReceivable) semantic.settled else MaterialTheme.colorScheme.primary
                                }
                                val fgColor by animateColorAsState(
                                    targetValue = if (selected) accentColor else MaterialTheme.colorScheme.onBackground,
                                    label = "chip_fg_${filter.name}",
                                )
                                val iconTint = if (selected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant

                                if (backdrop != null) {
                                    LiquidButton(
                                        onClick = { onSelectFilter(filter) },
                                        backdrop = backdrop,
                                        modifier = Modifier.testTag("filter_chip_${filter.name.lowercase()}"),
                                    ) {
                                        Icon(
                                            imageVector = filterIcon,
                                            contentDescription = null,
                                            tint = iconTint,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = if (isReceivable && filter == DebtFilter.LIQUIDADAS) "Cobradas" else filter.label,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = fgColor,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 5. Debt List or Empty State
                if (uiState.filteredDebts.isEmpty()) {
                    item(key = "empty_state") {
                        val (emptyTitle, emptySubtitle) = if (isReceivable) {
                            when (uiState.selectedFilter) {
                                DebtFilter.LIQUIDADAS -> "Sin cobros liquidados aún" to
                                    "Cuando alguien termine de pagarte y su saldo llegue a $0.00 aparecerá aquí."
                                DebtFilter.PERSONAS -> "Nadie te debe por ahora" to
                                    "No tienes préstamos pendientes de cobro a personas."
                                DebtFilter.INSTITUCIONES -> "Sin cobros a instituciones" to
                                    "No tienes reembolsos o cuentas por cobrar a empresas/instituciones."
                                DebtFilter.TODAS -> "Sin cuentas por cobrar" to
                                    "Toca el botón + Nuevo cobro para registrar dinero que prestaste."
                            }
                        } else {
                            when (uiState.selectedFilter) {
                                DebtFilter.LIQUIDADAS -> "Sin deudas liquidadas aún" to
                                    "Cuando termines de pagar una deuda y su saldo llegue a $0.00 aparecerá aquí."
                                DebtFilter.PERSONAS -> "Sin deudas con personas" to
                                    "No tienes préstamos personales activos en este momento."
                                DebtFilter.INSTITUCIONES -> "Sin deudas institucionales" to
                                    "No tienes tarjetas, MSI o créditos institucionales activos."
                                DebtFilter.TODAS -> stringResource(R.string.empty_state_title) to
                                    stringResource(R.string.empty_state_subtitle)
                            }
                        }
                        EmptyDebtsState(
                            title = emptyTitle,
                            subtitle = emptySubtitle,
                        )
                    }
                } else {
                    items(
                        items = uiState.filteredDebts,
                        key = { "debt_${it.data.debt.id}" },
                    ) { displayItem ->
                        DebtItemCard(
                            item = displayItem.data,
                            schedule = displayItem.schedule,
                            onClick = { onDebtClick(displayItem.data.debt.id) },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
            }
        }
    }
}

private data class Quad<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
)

