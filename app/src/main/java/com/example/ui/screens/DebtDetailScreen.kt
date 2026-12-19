package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.data.local.DebtWithPayments
import com.example.data.local.PaymentEntity
import com.example.ui.components.LiquidAlertDialog
import com.example.ui.components.LiquidGlassBackdrop
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.LocalLiquidBackdrop
import com.example.ui.components.PaymentSuccessOverlay
import com.example.ui.components.categoryIcon
import com.example.ui.components.liquid.LiquidButton
import com.example.ui.components.paymentMethodIcon
import com.example.ui.theme.debtColors
import com.example.util.DebtScheduleCalculator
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
fun DebtDetailScreen(
    debtWithPayments: DebtWithPayments?,
    onBack: () -> Unit,
    onEditDebt: (Long) -> Unit,
    onAddDebtForCreditor: (DebtDirection, DebtCategory, String) -> Unit = { _, _, _ -> },
    onDeleteDebt: (Long) -> Unit,
    onSavePayment: (PaymentEntity) -> Unit,
    onDeletePayment: (Long) -> Unit,
) {
    val semantic = MaterialTheme.debtColors

    var showPaymentSheet by remember { mutableStateOf(false) }
    var editingPayment by remember { mutableStateOf<PaymentEntity?>(null) }
    var preselectedInstallment by remember { mutableStateOf<Int?>(null) }
    var showDeleteDebtDialog by remember { mutableStateOf(false) }
    var paymentToDelete by remember { mutableStateOf<PaymentEntity?>(null) }
    var celebratedAmount by remember { mutableStateOf<Double?>(null) }
    var celebratedSettled by remember { mutableStateOf(false) }

    val backdrop = LocalLiquidBackdrop.current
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
                                .testTag("detail_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Regresar",
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    } else {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("detail_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Regresar",
                            )
                        }
                    }
                },
                title = {
                    Text(
                        text = debtWithPayments?.debt?.creditorName ?: "Detalle de deuda",
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                actions = {
                    if (debtWithPayments != null) {
                        IconButton(
                            onClick = {
                                onAddDebtForCreditor(
                                    debtWithPayments.debt.direction,
                                    debtWithPayments.debt.category,
                                    debtWithPayments.debt.creditorName,
                                )
                            },
                            modifier = Modifier.testTag("add_debt_same_person_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Agregar otra deuda",
                            )
                        }
                        IconButton(
                            onClick = { onEditDebt(debtWithPayments.debt.id) },
                            modifier = Modifier.testTag("edit_debt_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = "Editar deuda",
                            )
                        }
                        IconButton(
                            onClick = { showDeleteDebtDialog = true },
                            modifier = Modifier.testTag("delete_debt_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = "Eliminar deuda",
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        if (debtWithPayments == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Deuda no encontrada",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            return@Scaffold
        }

        val debt = debtWithPayments.debt
        val isReceivable = debt.direction == DebtDirection.ME_DEBEN
        val schedule = remember(debtWithPayments) { DebtScheduleCalculator.calculate(debtWithPayments) }

        val accentColor = when {
            debtWithPayments.isSettled || isReceivable -> semantic.settled
            debt.category == DebtCategory.PERSONA -> semantic.person
            else -> semantic.institution
        }
        val accentContainer = when {
            debtWithPayments.isSettled || isReceivable -> semantic.settledContainer
            debt.category == DebtCategory.PERSONA -> semantic.personContainer
            else -> semantic.institutionContainer
        }
        val onAccentContainer = when {
            debtWithPayments.isSettled || isReceivable -> semantic.onSettledContainer
            debt.category == DebtCategory.PERSONA -> semantic.onPersonContainer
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
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // 1. Balance Overview Card (Liquid Glass)
                item(key = "balance_header") {
                    val animatedProgress by animateFloatAsState(
                        targetValue = debtWithPayments.progress,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "detail_progress",
                    )
                    val animatedBalance by animateFloatAsState(
                        targetValue = debtWithPayments.remainingBalance.toFloat(),
                        animationSpec = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
                        label = "detail_balance_counter",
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
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = categoryIcon(debt.category, debt.institutionType),
                                        contentDescription = null,
                                        tint = accentColor,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Text(
                                        text = if (isReceivable) "Por cobrar" else "Por pagar",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = onAccentContainer,
                                    )
                                }

                                val badgeColor = when (schedule.urgency) {
                                    PaymentUrgency.OVERDUE -> semantic.overdueContainer
                                    PaymentUrgency.SETTLED -> semantic.settled.copy(alpha = 0.18f)
                                    PaymentUrgency.DUE_TODAY, PaymentUrgency.UPCOMING_7_DAYS ->
                                        semantic.upcomingContainer
                                    else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)
                                }
                                val badgeTextColor = when (schedule.urgency) {
                                    PaymentUrgency.OVERDUE -> semantic.onOverdueContainer
                                    PaymentUrgency.SETTLED -> semantic.onSettledContainer
                                    PaymentUrgency.DUE_TODAY, PaymentUrgency.UPCOMING_7_DAYS ->
                                        semantic.onUpcomingContainer
                                    else -> onAccentContainer
                                }

                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = badgeColor,
                                ) {
                                    Text(
                                        text = schedule.statusLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = badgeTextColor,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }

                            if (debt.title.isNotBlank()) {
                                Text(
                                    text = debt.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = onAccentContainer,
                                )
                            }

                            Column {
                                Text(
                                    text = if (debtWithPayments.isSettled) "¡Deuda liquidada!" else "Saldo restante",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = onAccentContainer.copy(alpha = 0.8f),
                                )
                                Text(
                                    text = "${Formatters.formatMxn(animatedBalance.toDouble())} MXN",
                                    style = MaterialTheme.typography.displaySmall,
                                    color = onAccentContainer,
                                )
                            }

                            // Progress bar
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
                                            .background(accentColor)
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = (if (isReceivable) "Cobrado: " else "Abonado: ") + Formatters.formatMxn(debtWithPayments.totalPaid),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = onAccentContainer,
                                    )
                                    Text(
                                        text = "${(debtWithPayments.progress * 100).toInt()}% de ${Formatters.formatMxnCompact(debt.totalAmount)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = onAccentContainer,
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Prominent Registrar Abono Button
                item(key = "register_payment_cta") {
                    if (debtWithPayments.isSettled) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = semantic.settledContainer,
                            border = BorderStroke(1.dp, semantic.settled.copy(alpha = 0.3f)),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = semantic.settled,
                                )
                                Spacer(modifier = Modifier.size(10.dp))
                                Text(
                                    text = if (isReceivable) "Esta cuenta está cobrada al 100%" else "Esta deuda está liquidada al 100%",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = semantic.onSettledContainer,
                                )
                            }
                        }
                    } else {
                        if (backdrop != null) {
                            LiquidButton(
                                onClick = {
                                    editingPayment = null
                                    preselectedInstallment = null
                                    showPaymentSheet = true
                                },
                                backdrop = backdrop,
                                tint = accentColor,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("register_payment_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = Color.White,
                                )
                                Text(
                                    text = if (isReceivable) "Registrar Cobro" else "Registrar Abono",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                )
                            }
                        } else {
                            Button(
                                onClick = {
                                    editingPayment = null
                                    preselectedInstallment = null
                                    showPaymentSheet = true
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("register_payment_button"),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accentColor,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                ),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                )
                                Spacer(modifier = Modifier.size(8.dp))
                                Text(
                                    text = if (isReceivable) "Registrar Cobro" else "Registrar Abono",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }
                        }
                    }
                }

                // 3. Installments Tracker (MSI / Parcialidades)
                if (debtWithPayments.hasInstallments) {
                    val totalInstallments = debt.totalInstallments ?: 0
                    val paidSet = debtWithPayments.paidInstallmentNumbers
                    val paymentsByInstallment = debtWithPayments.payments
                        .filter { it.installmentNumber != null }
                        .associateBy { it.installmentNumber!! }

                    item(key = "installments_card") {
                        LiquidGlassSurface(
                            shape = RoundedCornerShape(22.dp),
                            elevation = 5.dp,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column {
                                        Text(
                                            text = "Control de mensualidades",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = if (debtWithPayments.remainingInstallmentsCount == 0) {
                                                "Todas las mensualidades cubiertas"
                                            } else if (debtWithPayments.remainingInstallmentsCount == 1) {
                                                "Falta 1 mensualidad · ~${Formatters.formatMxn(debtWithPayments.suggestedInstallmentAmount)}"
                                            } else {
                                                "Faltan ${debtWithPayments.remainingInstallmentsCount} mensualidades · ~${Formatters.formatMxn(debtWithPayments.suggestedInstallmentAmount)}/mes"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = accentContainer,
                                    ) {
                                        Text(
                                            text = "Pago ${debtWithPayments.paidInstallmentsCount} de $totalInstallments",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = onAccentContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        )
                                    }
                                }

                                Text(
                                    text = "Toca una mensualidad para marcarla pagada o editar su abono:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )

                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    (1..totalInstallments).chunked(3).forEach { rowMonths ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            rowMonths.forEach { month ->
                                                val isPaid = month in paidSet || debtWithPayments.isSettled
                                                val existing = paymentsByInstallment[month]

                                                Surface(
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = if (isPaid) semantic.settledContainer else MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                                                    border = BorderStroke(
                                                        1.dp,
                                                        if (isPaid) semantic.settled.copy(alpha = 0.4f) else semantic.cardBorder,
                                                    ),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .clickable {
                                                            if (existing != null) {
                                                                editingPayment = existing
                                                                preselectedInstallment = null
                                                                showPaymentSheet = true
                                                            } else if (!debtWithPayments.isSettled) {
                                                                editingPayment = null
                                                                preselectedInstallment = month
                                                                showPaymentSheet = true
                                                            }
                                                        }
                                                        .testTag("installment_chip_$month"),
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.Center,
                                                    ) {
                                                        Icon(
                                                            imageVector = if (isPaid) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                                            contentDescription = null,
                                                            tint = if (isPaid) semantic.settled else MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.size(15.dp),
                                                        )
                                                        Spacer(modifier = Modifier.size(5.dp))
                                                        Text(
                                                            text = "Mes $month",
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = if (isPaid) FontWeight.SemiBold else FontWeight.Normal,
                                                            color = if (isPaid) semantic.onSettledContainer else MaterialTheme.colorScheme.onSurface,
                                                            maxLines = 1,
                                                        )
                                                    }
                                                }
                                            }
                                            repeat(3 - rowMonths.size) {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. Debt Metadata Details Card
                item(key = "details_card") {
                    LiquidGlassSurface(
                        shape = RoundedCornerShape(22.dp),
                        elevation = 5.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "Información de la deuda",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )

                            DetailInfoRow(
                                label = "Fecha",
                                value = Formatters.formatDateMedium(debt.startDateMillis),
                            )

                            debt.dueDateMillis?.let { due ->
                                DetailInfoRow(
                                    label = "Fecha límite acordada",
                                    value = Formatters.formatDateMedium(due),
                                )
                            }

                            if (debt.category == DebtCategory.INSTITUCION) {
                                debt.interestRate?.let { rate ->
                                    DetailInfoRow(
                                        label = "Tasa de interés anual",
                                        value = if (rate == 0.0) "0% (Sin intereses)" else "$rate%",
                                    )
                                }
                                debt.cutOffDay?.let { day ->
                                    DetailInfoRow(
                                        label = "Día de corte mensual",
                                        value = "Día $day de cada mes",
                                    )
                                }
                                debt.paymentDueDay?.let { day ->
                                    DetailInfoRow(
                                        label = "Día límite de pago",
                                        value = "Día $day de cada mes",
                                    )
                                }
                            }

                            if (debt.notes.isNotBlank()) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "Notas",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = debt.notes,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }

                // 5. Payment History Section
                item(key = "history_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Historial de movimientos",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "${debtWithPayments.payments.size} abonos",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (debtWithPayments.sortedPayments.isEmpty()) {
                    item(key = "history_empty") {
                        LiquidGlassSurface(
                            shape = RoundedCornerShape(18.dp),
                            elevation = 4.dp,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "Aún no has registrado abonos para esta deuda. Toca \"Registrar Abono\" cuando realices tu primer pago.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp),
                            )
                        }
                    }
                } else {
                    val paymentsList = debtWithPayments.sortedPayments
                    item(key = "history_stack") {
                        StackedPaymentsCarousel(
                            payments = paymentsList,
                            onSelectPayment = { payment ->
                                editingPayment = payment
                                preselectedInstallment = null
                                showPaymentSheet = true
                            },
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }
    }

    if (showPaymentSheet && debtWithPayments != null) {
        PaymentBottomSheet(
            debtWithPayments = debtWithPayments,
            editingPayment = editingPayment,
            preselectedInstallment = preselectedInstallment,
            onDismiss = {
                showPaymentSheet = false
                editingPayment = null
                preselectedInstallment = null
            },
            onSave = { payment ->
                val isNew = editingPayment == null
                val willSettle = (debtWithPayments.remainingBalance - payment.amount) <= 0.01
                onSavePayment(payment)
                showPaymentSheet = false
                editingPayment = null
                preselectedInstallment = null
                if (isNew) {
                    celebratedSettled = willSettle
                    celebratedAmount = payment.amount
                }
            },
            onDelete = editingPayment?.let { payment ->
                {
                    showPaymentSheet = false
                    editingPayment = null
                    preselectedInstallment = null
                    paymentToDelete = payment
                }
            },
        )
    }

    PaymentSuccessOverlay(
        amount = celebratedAmount,
        isSettled = celebratedSettled,
        onFinished = { celebratedAmount = null },
    )

    if (showDeleteDebtDialog && debtWithPayments != null) {
        LiquidAlertDialog(
            title = "¿Eliminar deuda?",
            onDismiss = { showDeleteDebtDialog = false },
            confirmLabel = "Eliminar",
            confirmTint = MaterialTheme.colorScheme.error,
            onConfirm = {
                showDeleteDebtDialog = false
                onDeleteDebt(debtWithPayments.debt.id)
            },
        ) {
            Text(
                text = "Se eliminará \"${debtWithPayments.debt.creditorName}\" y todo su historial de abonos de forma permanente.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    paymentToDelete?.let { payment ->
        LiquidAlertDialog(
            title = "¿Eliminar abono?",
            onDismiss = { paymentToDelete = null },
            confirmLabel = "Eliminar",
            confirmTint = MaterialTheme.colorScheme.error,
            onConfirm = {
                onDeletePayment(payment.id)
                paymentToDelete = null
            },
        ) {
            Text(
                text = "Se eliminará el abono de ${Formatters.formatMxn(payment.amount)} y el saldo restante se recalculará automáticamente.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DetailInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun StackedPaymentsCarousel(
    payments: List<PaymentEntity>,
    onSelectPayment: (PaymentEntity) -> Unit,
) {
    if (payments.size == 1) {
        val single = payments.first()
        PaymentHistoryRow(
            payment = single,
            shape = RoundedCornerShape(22.dp),
            showShadow = false,
            onClick = { onSelectPayment(single) },
        )
        return
    }

    val pagerState = rememberPagerState(pageCount = { payments.size })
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
    val cardHeight = 84.dp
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
        val payment = payments[page]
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
                    val stepVisiblePx = 52.dp.toPx()

                    // Apple-style physical deck clearance arc:
                    // At rest (0, ±1, ±2) sin = 0 -> tightly stacked.
                    // At midpoint (±0.5) sin = 1 -> cards arc apart by half the overlap so Z-swap has 0px pop!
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
            PaymentHistoryRow(
                payment = payment,
                shape = RoundedCornerShape(22.dp),
                showShadow = false,
                chevronAlphaProvider = {
                    val pageOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                    (1f - abs(pageOffset) * 1.6f).coerceIn(0f, 1f)
                },
                onClick = if (isFrontCard) {
                    { onSelectPayment(payment) }
                } else {
                    { scope.launch { pagerState.animateScrollToPage(page) } }
                },
            )
        }
    }
}

@Composable
private fun PaymentHistoryRow(
    payment: PaymentEntity,
    shape: RoundedCornerShape = RoundedCornerShape(18.dp),
    showShadow: Boolean = true,
    chevronAlphaProvider: () -> Float = { 1f },
    onClick: () -> Unit,
) {
    val semantic = MaterialTheme.debtColors
    val isDark = MaterialTheme.colorScheme.background.red < 0.2f
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.975f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "payment_row_press_${payment.id}",
    )

    LiquidGlassSurface(
        shape = shape,
        elevation = 4.dp,
        showShadow = showShadow,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = if (isDark) 0.24f else 0.78f),
                shape = shape,
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .testTag("payment_row_${payment.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(semantic.settledContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = paymentMethodIcon(payment.paymentMethod),
                    contentDescription = payment.paymentMethod.displayName,
                    tint = semantic.settled,
                    modifier = Modifier.size(20.dp),
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "+${Formatters.formatMxn(payment.amount)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = semantic.settled,
                    )
                    payment.installmentNumber?.let { num ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                        ) {
                            Text(
                                text = "Mes $num",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                Text(
                    text = "${Formatters.formatDateShort(payment.paymentDateMillis)} · ${payment.paymentMethod.displayName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (payment.note.isNotBlank()) {
                    Text(
                        text = payment.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier
                    .size(20.dp)
                    .graphicsLayer { alpha = chevronAlphaProvider() },
            )
        }
    }
}
