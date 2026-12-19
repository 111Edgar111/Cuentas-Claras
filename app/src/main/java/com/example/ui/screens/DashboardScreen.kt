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
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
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
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.zIndex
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
import com.example.ui.components.GroupedDebtCard
import com.example.ui.components.HeroSummaryCard
import com.example.ui.components.LiquidBottomSheetOverlay
import com.example.ui.components.LiquidGlassBackdrop
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.LocalLiquidBackdrop
import com.example.ui.components.OverdueAlertBanner
import com.example.ui.components.UpcomingPaymentCard
import com.example.ui.components.paymentMethodIcon
import com.example.ui.components.liquid.LiquidBottomTab
import com.example.ui.components.liquid.LiquidBottomTabs
import com.example.ui.components.liquid.LiquidButton
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.example.ui.theme.debtColors
import com.example.ui.viewmodel.CreditorDebtGroup
import com.example.ui.viewmodel.DashboardUiState
import com.example.ui.viewmodel.DebtFilter
import com.example.ui.viewmodel.RecentActivityItem
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sign
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    uiState: DashboardUiState,
    cloudSync: CloudSyncSummary,
    onSelectDirection: (DebtDirection) -> Unit,
    onSelectFilter: (DebtFilter) -> Unit,
    onDebtClick: (Long) -> Unit,
    onGroupClick: (String) -> Unit,
    onAddDebtClick: (DebtDirection) -> Unit,
    onSettingsClick: () -> Unit,
) {
    val semantic = MaterialTheme.debtColors
    val isReceivable = uiState.selectedDirection == DebtDirection.ME_DEBEN

    val backdrop = LocalLiquidBackdrop.current
    val isLightTheme = MaterialTheme.colorScheme.background.red > 0.5f
    val glassSurfaceColor = if (isLightTheme) Color.White.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.12f)
    var showSettledSheet by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets.systemBars,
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
            if (backdrop != null) {
                LiquidButton(
                    onClick = { onAddDebtClick(uiState.selectedDirection) },
                    backdrop = backdrop,
                    tint = fabAccent,
                    modifier = Modifier
                        .size(58.dp)
                        .testTag("fab_new_debt"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = if (isReceivable) "Nuevo cobro" else stringResource(R.string.action_new_debt),
                        tint = Color.White,
                        modifier = Modifier.size(26.dp),
                    )
                }
            } else {
                ExtendedFloatingActionButton(
                    onClick = { onAddDebtClick(uiState.selectedDirection) },
                    containerColor = fabAccent,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("fab_new_debt"),
                    icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    text = {},
                )
            }
        },
    ) { innerPadding ->
        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            )
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Exact Kyant0 LiquidBottomTabs outside LazyColumn so the 78dp lens never clips at the top/sides
            if (backdrop != null) {
                LiquidBottomTabs(
                    selectedTabIndex = { DebtDirection.entries.indexOf(uiState.selectedDirection) },
                    onTabSelected = { index ->
                        DebtDirection.entries.getOrNull(index)?.let(onSelectDirection)
                    },
                    backdrop = backdrop,
                    tabsCount = DebtDirection.entries.size,
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 36.dp, vertical = 10.dp)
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
                                modifier = Modifier.size(22.dp),
                            )
                            Text(
                                text = dir.displayName,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = tabContentColor,
                            )
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 6.dp,
                    bottom = 104.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {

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

                // 4. Accounts Zone (active accounts only + discreet "Liquidadas >" access when any exist)
                item(key = "dashboard_accounts_zone") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (uiState.groupedDebts.isNotEmpty() || uiState.settledItems.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (isReceivable) "Cobros" else "Cuentas",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                                if (uiState.settledItems.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .clickable { showSettledSheet = true }
                                            .padding(horizontal = 6.dp, vertical = 4.dp)
                                            .testTag("open_settled_sheet"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = if (isReceivable) "Cobradas" else "Liquidadas",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }

                        if (uiState.groupedDebts.isEmpty()) {
                            val (emptyTitle, emptySubtitle) = if (isReceivable) {
                                "Sin cuentas por cobrar" to
                                    "Toca el botón + para registrar dinero que prestaste."
                            } else {
                                stringResource(R.string.empty_state_title) to
                                    stringResource(R.string.empty_state_subtitle)
                            }
                            EmptyDebtsState(
                                title = emptyTitle,
                                subtitle = emptySubtitle,
                            )
                        } else {
                            StackedDashboardDebtsCarousel(
                                groups = uiState.groupedDebts,
                                onDebtClick = onDebtClick,
                                onGroupClick = onGroupClick,
                            )
                        }
                    }
                }

                // 5. Recent Activity Zone (generous 28dp visual break + compact secondary cards)
                if (uiState.recentActivity.isNotEmpty()) {
                    item(key = "recent_activity_zone") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Actividad reciente",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.padding(start = 2.dp),
                            )
                            RecentActivityCard(
                                items = uiState.recentActivity.take(4),
                                onItemClick = onDebtClick,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSettledSheet && uiState.settledItems.isNotEmpty()) {
        LiquidBottomSheetOverlay(onDismiss = { showSettledSheet = false }) {
            Text(
                text = if (isReceivable) "Cuentas cobradas" else "Cuentas liquidadas",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                uiState.settledItems.forEach { displayItem ->
                    val debt = displayItem.data.debt
                    LiquidGlassSurface(
                        shape = RoundedCornerShape(16.dp),
                        elevation = 2.dp,
                        onClick = {
                            showSettledSheet = false
                            onDebtClick(debt.id)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(semantic.settledContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = semantic.settled,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = debt.creditorName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (debt.title.isNotBlank()) {
                                    Text(
                                        text = debt.title,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Text(
                                text = Formatters.formatMxn(debt.totalAmount),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = semantic.settled,
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun StackedDashboardDebtsCarousel(
    groups: List<CreditorDebtGroup>,
    onDebtClick: (Long) -> Unit,
    onGroupClick: (String) -> Unit,
) {
    if (groups.isEmpty()) return
    if (groups.size == 1) {
        val group = groups.first()
        if (group.items.size == 1) {
            val single = group.items.first()
            DebtItemCard(
                item = single.data,
                schedule = single.schedule,
                onClick = { onDebtClick(single.data.debt.id) },
            )
        } else {
            GroupedDebtCard(
                group = group,
                onClick = { onGroupClick(group.groupKey) },
            )
        }
        return
    }

    val pagerState = rememberPagerState(pageCount = { groups.size })
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val flingBehavior = PagerDefaults.flingBehavior(
        state = pagerState,
        snapAnimationSpec = spring(
            dampingRatio = 0.78f,
            stiffness = 360f,
        ),
    )
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }
            .drop(1)
            .collect {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
    }
    val cardHeight = 90.dp
    val peekPadding = 62.dp

    VerticalPager(
        state = pagerState,
        pageSize = PageSize.Fixed(cardHeight),
        flingBehavior = flingBehavior,
        beyondViewportPageCount = 2,
        contentPadding = PaddingValues(vertical = peekPadding),
        modifier = Modifier
            .fillMaxWidth()
            .height(cardHeight + peekPadding * 2)
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
            .drawWithContent {
                drawContent()
                drawRect(
                    brush = Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.16f to Color.Black,
                        0.84f to Color.Black,
                        1.0f to Color.Transparent,
                    ),
                    blendMode = BlendMode.DstIn,
                )
            },
    ) { page ->
        val group = groups[page]
        val distanceFromCurrent by remember(page) {
            derivedStateOf { abs(pagerState.currentPage - page) }
        }
        val isFrontCard = distanceFromCurrent == 0

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(cardHeight)
                .zIndex(10f - distanceFromCurrent)
                .graphicsLayer {
                    val pageOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                    val absOffset = abs(pageOffset).coerceIn(0f, 2.5f)
                    val pageHeightPx = cardHeight.toPx()
                    val stepVisiblePx = 56.dp.toPx()

                    val overlapHalfPx = (pageHeightPx - stepVisiblePx) * 0.34f
                    val clearanceArc = if (absOffset < 1f) {
                        -pageOffset.sign * sin(absOffset * PI).toFloat() * overlapHalfPx
                    } else {
                        0f
                    }

                    cameraDistance = 14f * density
                    rotationX = (pageOffset * 22f).coerceIn(-38f, 38f)

                    val scale = 1f - (0.10f * absOffset.coerceAtMost(2f))
                    scaleX = scale
                    scaleY = scale
                    translationY = pageOffset * (pageHeightPx - stepVisiblePx) + clearanceArc

                    alpha = when {
                        absOffset <= 1f -> 1f - (0.34f * absOffset)
                        absOffset <= 2f -> (0.66f - (absOffset - 1f) * 0.66f).coerceIn(0f, 0.66f)
                        else -> 0f
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            val handleClick: () -> Unit = if (isFrontCard) {
                if (group.items.size == 1) {
                    { onDebtClick(group.items.first().data.debt.id) }
                } else {
                    { onGroupClick(group.groupKey) }
                }
            } else {
                { scope.launch { pagerState.animateScrollToPage(page) } }
            }

            if (group.items.size == 1) {
                val single = group.items.first()
                DebtItemCard(
                    item = single.data,
                    schedule = single.schedule,
                    onClick = handleClick,
                )
            } else {
                GroupedDebtCard(
                    group = group,
                    onClick = handleClick,
                )
            }
        }
    }
}

@Composable
private fun RecentActivityCard(
    items: List<RecentActivityItem>,
    onItemClick: (Long) -> Unit,
) {
    val semantic = MaterialTheme.debtColors

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("recent_activity_card"),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        items.forEach { activity ->
            LiquidGlassSurface(
                shape = RoundedCornerShape(14.dp),
                elevation = 2.dp,
                onClick = { onItemClick(activity.debtId) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(semantic.settledContainer.copy(alpha = 0.85f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = paymentMethodIcon(activity.paymentMethod),
                            contentDescription = null,
                            tint = semantic.settled,
                            modifier = Modifier.size(16.dp),
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activity.creditorName,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${Formatters.formatDateShort(activity.dateMillis)} · ${activity.paymentMethod.displayName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Text(
                        text = "+${Formatters.formatMxn(activity.amount)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = semantic.settled,
                    )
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

