package com.example.util

import com.example.data.local.DebtCategory
import com.example.data.local.DebtWithPayments
import java.util.Calendar
import java.util.concurrent.TimeUnit

enum class PaymentUrgency {
    OVERDUE,
    DUE_TODAY,
    UPCOMING_7_DAYS,
    UPCOMING_15_DAYS,
    ON_TRACK,
    SETTLED,
}

data class DebtScheduleInfo(
    val urgency: PaymentUrgency,
    val nextDueDateMillis: Long?,
    val daysUntilDue: Int?,
    val statusLabel: String,
    val suggestedDueAmount: Double,
)

object DebtScheduleCalculator {

    fun calculate(
        item: DebtWithPayments,
        nowMillis: Long = System.currentTimeMillis(),
    ): DebtScheduleInfo {
        if (item.isSettled) {
            return DebtScheduleInfo(
                urgency = PaymentUrgency.SETTLED,
                nextDueDateMillis = null,
                daysUntilDue = null,
                statusLabel = "Liquidada",
                suggestedDueAmount = 0.0,
            )
        }

        val todayStart = Formatters.startOfDayMillis(nowMillis)
        val debt = item.debt
        val suggestedAmount = item.suggestedInstallmentAmount

        return when (debt.category) {
            DebtCategory.PERSONA -> {
                val dueMillis = debt.dueDateMillis
                if (dueMillis == null) {
                    DebtScheduleInfo(
                        urgency = PaymentUrgency.ON_TRACK,
                        nextDueDateMillis = null,
                        daysUntilDue = null,
                        statusLabel = "Sin fecha límite",
                        suggestedDueAmount = suggestedAmount,
                    )
                } else {
                    val dueStart = Formatters.startOfDayMillis(dueMillis)
                    val daysDiff = TimeUnit.MILLISECONDS.toDays(dueStart - todayStart).toInt()
                    buildInfoForDaysDiff(
                        daysDiff = daysDiff,
                        dueMillis = dueStart,
                        suggestedAmount = suggestedAmount,
                        isMonthly = false,
                    )
                }
            }

            DebtCategory.INSTITUCION -> {
                val dueDay = debt.paymentDueDay
                if (dueDay != null && dueDay in 1..31) {
                    val todayCal = Calendar.getInstance().apply { timeInMillis = todayStart }
                    val currentYear = todayCal.get(Calendar.YEAR)
                    val currentMonth = todayCal.get(Calendar.MONTH)

                    val thisMonthDueCal = createClampedDate(currentYear, currentMonth, dueDay)
                    val thisMonthDueStart = thisMonthDueCal.timeInMillis

                    val paidThisCycle = hasPaymentInCurrentCycle(
                        item = item,
                        year = currentYear,
                        month = currentMonth,
                        cutOffDay = debt.cutOffDay,
                        dueDay = dueDay,
                    )

                    val startDayStart = Formatters.startOfDayMillis(debt.startDateMillis)
                    val targetDueCal = when {
                        paidThisCycle -> {
                            // Already paid for this month's cycle -> next month
                            val next = Calendar.getInstance().apply {
                                timeInMillis = thisMonthDueStart
                                add(Calendar.MONTH, 1)
                            }
                            createClampedDate(
                                next.get(Calendar.YEAR),
                                next.get(Calendar.MONTH),
                                dueDay,
                            )
                        }
                        thisMonthDueStart < startDayStart -> {
                            // Debt started after this month's due day -> first payment is next month
                            val next = Calendar.getInstance().apply {
                                timeInMillis = thisMonthDueStart
                                add(Calendar.MONTH, 1)
                            }
                            createClampedDate(
                                next.get(Calendar.YEAR),
                                next.get(Calendar.MONTH),
                                dueDay,
                            )
                        }
                        else -> thisMonthDueCal
                    }

                    val targetStart = targetDueCal.timeInMillis
                    val daysDiff = TimeUnit.MILLISECONDS.toDays(targetStart - todayStart).toInt()
                    buildInfoForDaysDiff(
                        daysDiff = daysDiff,
                        dueMillis = targetStart,
                        suggestedAmount = suggestedAmount,
                        isMonthly = true,
                    )
                } else if (debt.dueDateMillis != null) {
                    val dueStart = Formatters.startOfDayMillis(debt.dueDateMillis)
                    val daysDiff = TimeUnit.MILLISECONDS.toDays(dueStart - todayStart).toInt()
                    buildInfoForDaysDiff(
                        daysDiff = daysDiff,
                        dueMillis = dueStart,
                        suggestedAmount = suggestedAmount,
                        isMonthly = false,
                    )
                } else {
                    DebtScheduleInfo(
                        urgency = PaymentUrgency.ON_TRACK,
                        nextDueDateMillis = null,
                        daysUntilDue = null,
                        statusLabel = "Activa",
                        suggestedDueAmount = suggestedAmount,
                    )
                }
            }
        }
    }

    private fun hasPaymentInCurrentCycle(
        item: DebtWithPayments,
        year: Int,
        month: Int,
        cutOffDay: Int?,
        dueDay: Int,
    ): Boolean {
        val cycleStart = if (cutOffDay != null && cutOffDay in 1..31) {
            if (cutOffDay < dueDay) {
                createClampedDate(year, month, cutOffDay).timeInMillis
            } else {
                val prev = createClampedDate(year, month, 1).apply { add(Calendar.MONTH, -1) }
                createClampedDate(prev.get(Calendar.YEAR), prev.get(Calendar.MONTH), cutOffDay).timeInMillis
            }
        } else {
            createClampedDate(year, month, 1).timeInMillis
        }

        val cycleEnd = createClampedDate(year, month, dueDay).apply {
            add(Calendar.DAY_OF_MONTH, 7)
        }.timeInMillis

        return item.payments.any { payment ->
            val pDay = Formatters.startOfDayMillis(payment.paymentDateMillis)
            pDay in cycleStart..cycleEnd
        }
    }

    private fun createClampedDate(year: Int, month: Int, desiredDay: Int): Calendar {
        return Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, 1)
            val maxDay = getActualMaximum(Calendar.DAY_OF_MONTH)
            set(Calendar.DAY_OF_MONTH, desiredDay.coerceIn(1, maxDay))
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }

    private fun buildInfoForDaysDiff(
        daysDiff: Int,
        dueMillis: Long,
        suggestedAmount: Double,
        isMonthly: Boolean,
    ): DebtScheduleInfo {
        return when {
            daysDiff < 0 -> {
                val overdueDays = -daysDiff
                val label = if (overdueDays == 1) "Vencido hace 1 día" else "Vencido hace $overdueDays días"
                DebtScheduleInfo(
                    urgency = PaymentUrgency.OVERDUE,
                    nextDueDateMillis = dueMillis,
                    daysUntilDue = daysDiff,
                    statusLabel = label,
                    suggestedDueAmount = suggestedAmount,
                )
            }
            daysDiff == 0 -> DebtScheduleInfo(
                urgency = PaymentUrgency.DUE_TODAY,
                nextDueDateMillis = dueMillis,
                daysUntilDue = 0,
                statusLabel = "Vence hoy",
                suggestedDueAmount = suggestedAmount,
            )
            daysDiff in 1..7 -> {
                val label = if (daysDiff == 1) "Vence mañana" else "Vence en $daysDiff días"
                DebtScheduleInfo(
                    urgency = PaymentUrgency.UPCOMING_7_DAYS,
                    nextDueDateMillis = dueMillis,
                    daysUntilDue = daysDiff,
                    statusLabel = label,
                    suggestedDueAmount = suggestedAmount,
                )
            }
            daysDiff in 8..15 -> DebtScheduleInfo(
                urgency = PaymentUrgency.UPCOMING_15_DAYS,
                nextDueDateMillis = dueMillis,
                daysUntilDue = daysDiff,
                statusLabel = "Vence en $daysDiff días",
                suggestedDueAmount = suggestedAmount,
            )
            else -> {
                val dateLabel = Formatters.formatDayMonth(dueMillis)
                val prefix = if (isMonthly) "Próximo pago" else "Vence"
                DebtScheduleInfo(
                    urgency = PaymentUrgency.ON_TRACK,
                    nextDueDateMillis = dueMillis,
                    daysUntilDue = daysDiff,
                    statusLabel = "$prefix $dateLabel",
                    suggestedDueAmount = suggestedAmount,
                )
            }
        }
    }
}
