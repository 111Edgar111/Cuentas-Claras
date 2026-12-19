package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.data.local.DebtCategory
import com.example.data.local.DebtDirection
import com.example.data.local.PaymentEntity
import com.example.ui.components.LazyScrollGlassCard
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.LocalLiquidBackdrop
import com.example.ui.components.PaymentSuccessOverlay
import com.example.ui.components.categoryIcon
import com.example.ui.components.liquid.LiquidButton
import com.example.ui.theme.debtColors
import com.example.ui.viewmodel.CreditorDebtGroup
import com.example.ui.viewmodel.DebtDisplayItem
import com.example.util.Formatters
import com.example.util.PaymentUrgency
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sign
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreditorDetailScreen(
    group: CreditorDebtGroup?,
    direction: DebtDirection,
    onBack: () -> Unit,
    onDebtClick: (Long) -> Unit,
    onSavePayment: (PaymentEntity) -> Unit,
    onAddDebtForCreditor: (DebtDirection, DebtCategory, String) -> Unit,
) {
    val semantic = MaterialTheme.debtColors
    val backdrop = LocalLiquidBackdrop.current
    val isReceivable = direction == DebtDirection.ME_DEBEN
    var showPaymentSheet by remember { mutableStateOf(false) }
    var celebratedAmount by remember { mutableStateOf<Double?>(null) }
    var celebratedSettled by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets.systemBars,
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                ),
                navigationIcon = {
                    if (backdrop != null) {
                        LiquidButton(
                            onClick = onBack,
                            backdrop = backdrop,
                            modifier = Modifier
                                .padding(start = 12.dp, end = 8.dp)
                                .testTag("creditor_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Regresar",
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    } else {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Regresar",
                            )
                        }
                    }
                },
                title = {
                    Text(
                        text = group?.displayName ?: "Detalle",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                actions = {
                    if (group != null) {
                        if (backdrop != null) {
                            LiquidButton(
                                onClick = {
                                    onAddDebtForCreditor(direction, group.category, group.displayName)
                                },
                                backdrop = backdrop,
                                modifier = Modifier
                                    .padding(end = 12.dp)
                                    .testTag("creditor_add_debt_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Agregar otra deuda",
                                    tint = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        } else {
                            IconButton(
                                onClick = {
                                    onAddDebtForCreditor(direction, group.category, group.displayName)
                                },
                                modifier = Modifier.testTag("creditor_add_debt_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Agregar otra deuda",
                                )
                            }
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        if (group == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "No hay cuentas registradas",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            return@Scaffold
        }

        val accentColor = when {
            group.isAllSettled || isReceivable -> semantic.settled
            group.category == DebtCategory.PERSONA -> semantic.person
            else -> semantic.institution
        }
        val onAccentContainer = when {
            group.isAllSettled || isReceivable -> semantic.onSettledContainer
            group.category == DebtCategory.PERSONA -> semantic.onPersonContainer
            else -> semantic.onInstitutionContainer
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
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // 1. Clean Summary Card
                item(key = "creditor_hero") {
                    val animatedProgress by animateFloatAsState(
                        targetValue = group.progress,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "creditor_detail_progress",
                    )
                    val animatedBalance by animateFloatAsState(
                        targetValue = group.totalRemaining.toFloat(),
                        animationSpec = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
                        label = "creditor_balance_counter",
                    )

                    LiquidGlassSurface(
                        shape = RoundedCornerShape(26.dp),
                        tintColor = accentColor,
                        elevation = 8.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Column {
                                Text(
                                    text = when {
                                        group.isAllSettled -> "¡Todo liquidado!"
                                        isReceivable -> "Total por cobrar"
                                        else -> "Saldo restante"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = onAccentContainer.copy(alpha = 0.8f),
                                )
                                Text(
                                    text = "${Formatters.formatMxn(animatedBalance.toDouble())} MXN",
                                    style = MaterialTheme.typography.displaySmall,
                                    color = onAccentContainer,
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.55f)),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .fillMaxWidth(animatedProgress)
                                            .clip(RoundedCornerShape(50))
                                            .background(accentColor),
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = (if (isReceivable) "Cobrado: " else "Abonado: ") +
                                            Formatters.formatMxn(group.totalPaid),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = onAccentContainer,
                                    )
                                    Text(
                                        text = "${(group.progress * 100).toInt()}% de ${Formatters.formatMxnCompact(group.totalOriginal)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = onAccentContainer,
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Register Payment button (opens manual debt picker sheet)
                val activeDebts = group.items.map { it.data }.filter { !it.isSettled }
                if (activeDebts.isNotEmpty()) {
                    item(key = "creditor_register_payment_cta") {
                        val ctaLabel = if (isReceivable) "Registrar Cobro" else "Registrar Abono"
                        if (backdrop != null) {
                            LiquidButton(
                                onClick = { showPaymentSheet = true },
                                backdrop = backdrop,
                                tint = accentColor,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("creditor_register_payment_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = Color.White,
                                )
                                Text(
                                    text = ctaLabel,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                )
                            }
                        } else {
                            Button(
                                onClick = { showPaymentSheet = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("creditor_register_payment_button"),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null)
                                Spacer(modifier = Modifier.size(8.dp))
                                Text(ctaLabel, style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                }

                // 3. Section header
                item(key = "accounts_header") {
                    Text(
                        text = if (isReceivable) "Cobros" else "Deudas",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }

                // 4. Individual accounts in 3D vertical Coverflow stack
                item(key = "creditor_debts_stack") {
                    StackedCreditorDebtsCarousel(
                        items = group.items,
                        onDebtClick = onDebtClick,
                    )
                }

                item { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }
    }

    if (showPaymentSheet && group != null) {
        val activeDebts = group.items.map { it.data }.filter { !it.isSettled }
        val firstActive = activeDebts.firstOrNull()
        if (firstActive != null) {
            PaymentBottomSheet(
                debtWithPayments = firstActive,
                editingPayment = null,
                preselectedInstallment = null,
                selectableDebts = activeDebts,
                onDismiss = { showPaymentSheet = false },
                onSave = { payment ->
                    val targetDebt = activeDebts.firstOrNull { it.debt.id == payment.debtId }
                    val willSettle = targetDebt != null && (targetDebt.remainingBalance - payment.amount) <= 0.01
                    onSavePayment(payment)
                    showPaymentSheet = false
                    celebratedSettled = willSettle
                    celebratedAmount = payment.amount
                },
            )
        }
    }

    PaymentSuccessOverlay(
        amount = celebratedAmount,
        isSettled = celebratedSettled,
        onFinished = { celebratedAmount = null },
    )
}

@Composable
private fun StackedCreditorDebtsCarousel(
    items: List<DebtDisplayItem>,
    onDebtClick: (Long) -> Unit,
) {
    if (items.isEmpty()) return
    if (items.size == 1) {
        val single = items.first()
        CreditorSubDebtCard(
            displayItem = single,
            onClick = { onDebtClick(single.data.debt.id) },
        )
        return
    }

    val pagerState = rememberPagerState(pageCount = { items.size })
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
    val cardHeight = 94.dp
    val peekPadding = 68.dp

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
        val displayItem = items[page]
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
                    val stepVisiblePx = 58.dp.toPx()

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
            CreditorSubDebtCard(
                displayItem = displayItem,
                onClick = if (isFrontCard) {
                    { onDebtClick(displayItem.data.debt.id) }
                } else {
                    { scope.launch { pagerState.animateScrollToPage(page) } }
                },
            )
        }
    }
}

@Composable
private fun CreditorSubDebtCard(
    displayItem: DebtDisplayItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    useGpuBackdrop: Boolean = true,
) {
    val semantic = MaterialTheme.debtColors
    val isDark = MaterialTheme.colorScheme.background.red < 0.2f
    val item = displayItem.data
    val debt = item.debt
    val schedule = displayItem.schedule

    val accentColor = when {
        item.isSettled -> semantic.settled
        debt.category == DebtCategory.PERSONA -> semantic.person
        else -> semantic.institution
    }
    val accentContainer = when {
        item.isSettled -> semantic.settledContainer
        debt.category == DebtCategory.PERSONA -> semantic.personContainer
        else -> semantic.institutionContainer
    }
    val animatedProgress by animateFloatAsState(
        targetValue = item.progress,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "sub_debt_progress_${debt.id}",
    )
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.975f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "sub_debt_press_${debt.id}",
    )

    val cardShape = RoundedCornerShape(24.dp)
    val cardModifier = modifier
        .fillMaxWidth()
        .graphicsLayer {
            scaleX = pressScale
            scaleY = pressScale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick,
        )
        .testTag("debt_card_${debt.id}")

    val cardContent: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(11.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accentContainer.copy(alpha = 0.85f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (item.isSettled) {
                            Icons.Rounded.CheckCircle
                        } else {
                            categoryIcon(debt.category, debt.institutionType)
                        },
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp),
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = debt.title.ifBlank {
                            debt.institutionType?.displayName ?: "Préstamo directo"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val subtitle = buildString {
                        append(Formatters.formatDateShort(debt.startDateMillis))
                        if (item.hasInstallments) {
                            append(" · ${item.paidInstallmentsCount}/${debt.totalInstallments} meses")
                        } else if (schedule.urgency == PaymentUrgency.OVERDUE ||
                            schedule.urgency == PaymentUrgency.DUE_TODAY ||
                            schedule.urgency == PaymentUrgency.UPCOMING_7_DAYS
                        ) {
                            append(" · ${schedule.statusLabel}")
                        }
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (schedule.urgency == PaymentUrgency.OVERDUE) {
                            semantic.overdue
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Column(horizontalAlignment = Alignment.End) {
                        if (item.isSettled) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = semantic.settledContainer.copy(alpha = 0.9f),
                            ) {
                                Text(
                                    text = "Liquidada",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = semantic.onSettledContainer,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                )
                            }
                        } else {
                            Text(
                                text = Formatters.formatMxn(item.remainingBalance),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "de ${Formatters.formatMxnCompact(debt.totalAmount)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            if (!item.isSettled) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(animatedProgress)
                                .clip(RoundedCornerShape(50))
                                .background(accentColor),
                        )
                    }
                    Text(
                        text = "${(item.progress * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }

    LazyScrollGlassCard(
        modifier = cardModifier.border(
            width = 1.dp,
            color = Color.White.copy(alpha = if (isDark) 0.24f else 0.78f),
            shape = cardShape,
        ),
        cornerRadius = 24.dp,
        tintColor = if (schedule.urgency == PaymentUrgency.OVERDUE) semantic.overdue else null,
    ) {
        cardContent()
    }
}
