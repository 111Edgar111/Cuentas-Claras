package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.example.ui.components.OverdueAlertBanner
import com.example.ui.components.UpcomingPaymentCard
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

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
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
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { onAddDebtClick(uiState.selectedDirection) },
                containerColor = if (isReceivable) semantic.settled else MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.testTag("fab_new_debt"),
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                    )
                },
                text = {
                    Text(
                        text = if (isReceivable) "Me deben" else stringResource(R.string.action_new_debt),
                        style = MaterialTheme.typography.labelLarge,
                    )
                },
            )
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
                .padding(innerPadding),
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
                // 0. Direction Switcher (Yo debo vs Me deben) + Net Balance
                item(key = "direction_switcher") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SingleChoiceSegmentedButtonRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("direction_segmented_row"),
                        ) {
                            DebtDirection.entries.forEachIndexed { index, dir ->
                                val count = if (dir == DebtDirection.YO_DEBO) {
                                    uiState.toPayActiveCount
                                } else {
                                    uiState.toCollectActiveCount
                                }
                                SegmentedButton(
                                    selected = uiState.selectedDirection == dir,
                                    onClick = { onSelectDirection(dir) },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = index,
                                        count = DebtDirection.entries.size,
                                    ),
                                    modifier = Modifier.testTag("direction_tab_${dir.name.lowercase()}"),
                                    label = {
                                        Text(
                                            text = if (count > 0) "${dir.displayName} ($count)" else dir.displayName,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    },
                                )
                            }
                        }

                        if (uiState.totalToPay > 0.0 || uiState.totalToCollect > 0.0) {
                            val net = uiState.netBalance
                            val netPositive = net >= 0.0
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (netPositive) semantic.settledContainer.copy(alpha = 0.65f) else semantic.upcomingContainer.copy(alpha = 0.65f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "Balance neto (Me deben − Yo debo)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (netPositive) semantic.onSettledContainer else semantic.onUpcomingContainer,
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

                // 1. Hero Summary Card
                item(key = "hero_summary") {
                    HeroSummaryCard(
                        direction = uiState.selectedDirection,
                        totalPending = uiState.totalPending,
                        personasPending = uiState.personasPending,
                        institucionesPending = uiState.institucionesPending,
                        totalOriginalActive = uiState.totalOriginalActive,
                        totalPaidActive = uiState.totalPaidActive,
                        activeCount = uiState.activeCount,
                        settledCount = uiState.settledCount,
                    )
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
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(DebtFilter.entries) { filter ->
                                val directionTotalCount = uiState.activeCount + uiState.settledCount
                                val count = when (filter) {
                                    DebtFilter.TODAS -> directionTotalCount
                                    DebtFilter.PERSONAS -> uiState.personasActiveCount
                                    DebtFilter.INSTITUCIONES -> uiState.institucionesActiveCount
                                    DebtFilter.LIQUIDADAS -> uiState.settledCount
                                }
                                val selected = uiState.selectedFilter == filter
                                val chipSelectedBg = when (filter) {
                                    DebtFilter.PERSONAS -> semantic.personContainer
                                    DebtFilter.INSTITUCIONES -> semantic.institutionContainer
                                    DebtFilter.LIQUIDADAS -> semantic.settledContainer
                                    DebtFilter.TODAS -> MaterialTheme.colorScheme.primaryContainer
                                }
                                val chipSelectedFg = when (filter) {
                                    DebtFilter.PERSONAS -> semantic.onPersonContainer
                                    DebtFilter.INSTITUCIONES -> semantic.onInstitutionContainer
                                    DebtFilter.LIQUIDADAS -> semantic.onSettledContainer
                                    DebtFilter.TODAS -> MaterialTheme.colorScheme.onPrimaryContainer
                                }

                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectFilter(filter) },
                                    modifier = Modifier.testTag("filter_chip_${filter.name.lowercase()}"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = chipSelectedBg,
                                        selectedLabelColor = chipSelectedFg,
                                    ),
                                    label = {
                                        Text(
                                            text = "${filter.label} ($count)",
                                            style = MaterialTheme.typography.labelMedium,
                                        )
                                    },
                                )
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
                                    "Toca el botón + Me deben para registrar dinero que prestaste."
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

