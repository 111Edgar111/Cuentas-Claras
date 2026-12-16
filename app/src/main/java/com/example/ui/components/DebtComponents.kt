package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.DebtCategory
import com.example.data.local.DebtDirection
import com.example.data.local.DebtWithPayments
import com.example.data.local.InstitutionDebtType
import com.example.data.local.PaymentMethod
import com.example.ui.theme.debtColors
import com.example.ui.viewmodel.CreditorDebtGroup
import com.example.util.DebtScheduleInfo
import com.example.util.Formatters
import com.example.util.PaymentUrgency

fun categoryIcon(category: DebtCategory, instType: InstitutionDebtType?): ImageVector {
    if (category == DebtCategory.PERSONA) return Icons.Rounded.Person
    return when (instType) {
        InstitutionDebtType.TARJETA_CREDITO -> Icons.Rounded.CreditCard
        InstitutionDebtType.MSI -> Icons.Rounded.ShoppingBag
        InstitutionDebtType.CREDITO_AUTOMOTRIZ -> Icons.Rounded.DirectionsCar
        InstitutionDebtType.PRESTAMO_PERSONAL -> Icons.Rounded.AccountBalance
        InstitutionDebtType.OTRO, null -> Icons.Rounded.ReceiptLong
    }
}

fun paymentMethodIcon(method: PaymentMethod): ImageVector {
    return when (method) {
        PaymentMethod.EFECTIVO -> Icons.Rounded.Payments
        PaymentMethod.TRANSFERENCIA -> Icons.Rounded.SwapHoriz
        PaymentMethod.TARJETA -> Icons.Rounded.CreditCard
    }
}

@Composable
fun HeroSummaryCard(
    direction: DebtDirection = DebtDirection.YO_DEBO,
    totalPending: Double,
    personasPending: Double,
    institucionesPending: Double,
    totalOriginalActive: Double,
    totalPaidActive: Double,
    activeCount: Int,
    settledCount: Int,
    modifier: Modifier = Modifier,
) {
    val semantic = MaterialTheme.debtColors
    val isReceivable = direction == DebtDirection.ME_DEBEN
    val heroColors = if (isReceivable) {
        listOf(Color(0xFF064E3B), Color(0xFF047857), Color(0xFF0F766E))
    } else {
        listOf(semantic.heroStart, semantic.heroMid, semantic.heroEnd)
    }
    val personasRatio = if (totalPending > 0.0) {
        (personasPending / totalPending).toFloat().coerceIn(0f, 1f)
    } else 0f
    val institucionesRatio = if (totalPending > 0.0) {
        (institucionesPending / totalPending).toFloat().coerceIn(0f, 1f)
    } else 0f

    val overallProgress = if (totalOriginalActive > 0.0) {
        (totalPaidActive / totalOriginalActive).toFloat().coerceIn(0f, 1f)
    } else if (settledCount > 0) 1f else 0f

    val animatedPersonas by animateFloatAsState(
        targetValue = personasRatio,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "personas_ratio",
    )

    val heroTint = if (isReceivable) Color(0xFF047857) else semantic.heroMid
    LiquidGlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("hero_summary_card"),
        shape = RoundedCornerShape(28.dp),
        tintColor = heroTint,
        selected = true,
        elevation = 10.dp,
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
            ) {
                Text(
                    text = if (isReceivable) "Total por cobrar" else "Saldo total pendiente",
                    style = MaterialTheme.typography.labelLarge,
                    color = semantic.heroTextSecondary,
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = Formatters.formatMxn(totalPending),
                        style = MaterialTheme.typography.displaySmall,
                        color = semantic.heroTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "MXN",
                        style = MaterialTheme.typography.labelLarge,
                        color = semantic.heroTextSecondary,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Visual proportion bar (Personas vs Instituciones)
                if (totalPending > 0.0) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.16f)),
                    ) {
                        if (animatedPersonas > 0.005f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .weight(animatedPersonas.coerceAtLeast(0.02f))
                                    .background(Color(0xFF2DD4BF))
                            )
                        }
                        if (institucionesRatio > 0.005f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .weight(institucionesRatio.coerceAtLeast(0.02f))
                                    .background(Color(0xFFA5B4FC))
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }

                // Breakdown tiles: Personas vs Instituciones (clean, no colored dots)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    HeroBreakdownTile(
                        label = "Personas",
                        amount = personasPending,
                        icon = Icons.Rounded.Person,
                        modifier = Modifier.weight(1f),
                    )
                    HeroBreakdownTile(
                        label = "Instituciones",
                        amount = institucionesPending,
                        icon = Icons.Rounded.AccountBalance,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroBreakdownTile(
    label: String,
    amount: Double,
    icon: ImageVector,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.border(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.52f),
                    Color.White.copy(alpha = 0.12f),
                    Color.White.copy(alpha = 0.30f),
                )
            ),
            shape = RoundedCornerShape(18.dp),
        ),
        shape = RoundedCornerShape(18.dp),
        color = Color.White.copy(alpha = 0.16f),
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = Formatters.formatMxn(amount),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun OverdueAlertBanner(
    overdueCount: Int,
    firstOverdueName: String,
    firstOverdueStatus: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = MaterialTheme.debtColors
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("overdue_alert_banner"),
        shape = RoundedCornerShape(18.dp),
        color = semantic.overdueContainer,
        border = BorderStroke(1.dp, semantic.overdue.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(semantic.overdue.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = "Alerta de pago vencido",
                    tint = semantic.overdue,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (overdueCount == 1) {
                        "Tienes 1 pago vencido"
                    } else {
                        "Tienes $overdueCount pagos vencidos"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = semantic.onOverdueContainer,
                )
                Text(
                    text = "$firstOverdueName · $firstOverdueStatus",
                    style = MaterialTheme.typography.bodySmall,
                    color = semantic.onOverdueContainer.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = "Ver",
                style = MaterialTheme.typography.labelLarge,
                color = semantic.overdue,
            )
        }
    }
}

@Composable
fun UpcomingPaymentCard(
    item: DebtWithPayments,
    schedule: DebtScheduleInfo,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = MaterialTheme.debtColors
    val isUrgent = schedule.urgency == PaymentUrgency.DUE_TODAY ||
        schedule.urgency == PaymentUrgency.UPCOMING_7_DAYS
    val accentColor = if (isUrgent) semantic.upcoming else {
        if (item.debt.category == DebtCategory.PERSONA) semantic.person else semantic.institution
    }
    val badgeBg = if (isUrgent) semantic.upcomingContainer else {
        if (item.debt.category == DebtCategory.PERSONA) semantic.personContainer else semantic.institutionContainer
    }
    val badgeFg = if (isUrgent) semantic.onUpcomingContainer else {
        if (item.debt.category == DebtCategory.PERSONA) semantic.onPersonContainer else semantic.onInstitutionContainer
    }

    LiquidGlassSurface(
        modifier = modifier
            .width(204.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("upcoming_card_${item.debt.id}"),
        shape = RoundedCornerShape(20.dp),
        elevation = 4.dp,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = badgeBg,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = if (isUrgent) Icons.Rounded.WarningAmber else Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = schedule.statusLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeFg,
                            maxLines = 1,
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = item.debt.creditorName,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = item.debt.title.ifBlank {
                    item.debt.institutionType?.displayName ?: "Préstamo personal"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Column {
                    Text(
                        text = if (item.hasInstallments) "Mensualidad" else "Saldo",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = Formatters.formatMxn(schedule.suggestedDueAmount),
                        style = MaterialTheme.typography.titleMedium,
                        color = accentColor,
                    )
                }
                schedule.nextDueDateMillis?.let { due ->
                    Text(
                        text = Formatters.formatDayMonth(due),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
fun DebtItemCard(
    item: DebtWithPayments,
    schedule: DebtScheduleInfo,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = MaterialTheme.debtColors
    val debt = item.debt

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
    val onAccentContainer = when {
        item.isSettled -> semantic.onSettledContainer
        debt.category == DebtCategory.PERSONA -> semantic.onPersonContainer
        else -> semantic.onInstitutionContainer
    }

    val animatedProgress by animateFloatAsState(
        targetValue = item.progress,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "debt_progress_${debt.id}",
    )
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.975f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "debt_press_${debt.id}",
    )

    LazyScrollGlassCard(
        modifier = modifier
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
            .testTag("debt_card_${debt.id}"),
        cornerRadius = 24.dp,
        tintColor = if (schedule.urgency == PaymentUrgency.OVERDUE) semantic.overdue else null,
    ) {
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
                        contentDescription = debt.category.displayName,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp),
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
                    val subtitle = buildString {
                        val concept = debt.title.ifBlank {
                            debt.institutionType?.displayName ?: "Préstamo directo"
                        }
                        append(concept)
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
                    }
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
                                .background(accentColor)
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
}

@Composable
fun GroupedDebtCard(
    group: CreditorDebtGroup,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = MaterialTheme.debtColors

    val accentColor = when {
        group.isAllSettled -> semantic.settled
        group.category == DebtCategory.PERSONA -> semantic.person
        else -> semantic.institution
    }
    val accentContainer = when {
        group.isAllSettled -> semantic.settledContainer
        group.category == DebtCategory.PERSONA -> semantic.personContainer
        else -> semantic.institutionContainer
    }
    val animatedProgress by animateFloatAsState(
        targetValue = group.progress,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "group_progress_${group.groupKey}",
    )
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.975f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "group_press_${group.groupKey}",
    )

    LazyScrollGlassCard(
        modifier = modifier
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
            .testTag("grouped_debt_card_${group.groupKey}"),
        cornerRadius = 24.dp,
        tintColor = if (group.highestUrgency == PaymentUrgency.OVERDUE) semantic.overdue else null,
    ) {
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
                        imageVector = if (group.isAllSettled) {
                            Icons.Rounded.CheckCircle
                        } else {
                            categoryIcon(group.category, group.items.firstOrNull()?.data?.debt?.institutionType)
                        },
                        contentDescription = group.category.displayName,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp),
                    )
                }

                Text(
                    text = group.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    if (group.isAllSettled) {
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
                            text = Formatters.formatMxn(group.totalRemaining),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Ver cuentas de ${group.displayName}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            if (!group.isAllSettled) {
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
                                .background(accentColor)
                        )
                    }
                    Text(
                        text = "${(group.progress * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyDebtsState(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    val semantic = MaterialTheme.debtColors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        LiquidGlassSurface(
            shape = CircleShape,
            elevation = 8.dp,
            modifier = Modifier.size(92.dp),
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Sin pendientes",
                    tint = semantic.settled,
                    modifier = Modifier.size(44.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun DatePickerField(
    label: String,
    selectedMillis: Long?,
    onOpenPicker: () -> Unit,
    onClear: (() -> Unit)? = null,
    placeholder: String = "Seleccionar fecha",
    testTagName: String = "date_picker_field",
    modifier: Modifier = Modifier,
) {
    val isLight = MaterialTheme.colorScheme.background.red > 0.5f
    val containerColor = if (isLight) Color(0xFFF1F5F9).copy(alpha = 0.58f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.55f)
    val borderColor = if (isLight) Color.Black.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.16f)
    val displayText = selectedMillis?.let { Formatters.formatDateMedium(it) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 4.dp),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(containerColor)
                .border(1.dp, borderColor, RoundedCornerShape(14.dp))
                .clickable(onClick = onOpenPicker)
                .padding(start = 14.dp, end = if (selectedMillis != null && onClear != null) 4.dp else 14.dp)
                .testTag(testTagName),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.CalendarMonth,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = displayText ?: placeholder,
                style = if (displayText != null) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodyMedium,
                color = if (displayText != null) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (selectedMillis != null && onClear != null) {
                IconButton(
                    onClick = onClear,
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Quitar fecha",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MxDatePickerDialog(
    initialMillis: Long?,
    onDateSelected: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val state = rememberDatePickerState(
        initialSelectedDateMillis = Formatters.localMillisToUtcDatePickerMillis(
            initialMillis ?: System.currentTimeMillis()
        )
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    state.selectedDateMillis?.let { utcMillis ->
                        onDateSelected(Formatters.utcDatePickerMillisToLocalMidday(utcMillis))
                    }
                    onDismiss()
                }
            ) {
                Text("Aceptar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        },
    ) {
        DatePicker(state = state)
    }
}
