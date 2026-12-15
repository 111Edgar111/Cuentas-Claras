package com.example.data.local

import androidx.room.Embedded
import androidx.room.Relation
import kotlin.math.max
import kotlin.math.roundToLong

data class DebtWithPayments(
    @Embedded val debt: DebtEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "debtId",
    )
    val payments: List<PaymentEntity>,
) {
    /** Only active (non-soft-deleted) payments are counted in balances and UI. */
    val activePayments: List<PaymentEntity>
        get() = payments.filter { it.deletedAtMillis == null }

    val sortedPayments: List<PaymentEntity>
        get() = activePayments.sortedWith(
            compareByDescending<PaymentEntity> { it.paymentDateMillis }
                .thenByDescending { it.createdAtMillis }
        )

    val totalPaid: Double
        get() = (activePayments.sumOf { it.amount } * 100.0).roundToLong() / 100.0

    val remainingBalance: Double
        get() {
            val raw = ((debt.totalAmount - totalPaid) * 100.0).roundToLong() / 100.0
            return if (raw <= 0.009) 0.0 else raw
        }

    val isSettled: Boolean
        get() = remainingBalance <= 0.009

    val progress: Float
        get() = if (debt.totalAmount <= 0.0) {
            1f
        } else {
            (totalPaid / debt.totalAmount).toFloat().coerceIn(0f, 1f)
        }

    val hasInstallments: Boolean
        get() = (debt.totalInstallments ?: 0) > 1

    val paidInstallmentNumbers: Set<Int>
        get() = activePayments.mapNotNull { it.installmentNumber }.toSet()

    val paidInstallmentsCount: Int
        get() {
            val total = debt.totalInstallments ?: return 0
            if (isSettled) return total
            val explicitCount = paidInstallmentNumbers.size
            if (explicitCount > 0) return explicitCount.coerceAtMost(total)
            val perMonth = debt.totalAmount / total
            return if (perMonth > 0.0) {
                (totalPaid / perMonth).toInt().coerceIn(0, total)
            } else 0
        }

    val remainingInstallmentsCount: Int
        get() {
            val total = debt.totalInstallments ?: return 0
            return max(0, total - paidInstallmentsCount)
        }

    val nextUnpaidInstallment: Int?
        get() {
            val total = debt.totalInstallments ?: return null
            if (isSettled) return null
            return (1..total).firstOrNull { it !in paidInstallmentNumbers }
        }

    val suggestedInstallmentAmount: Double
        get() {
            val total = debt.totalInstallments
            if (total == null || total <= 1) return remainingBalance
            val standard = ((debt.totalAmount / total) * 100.0).roundToLong() / 100.0
            return if (remainingBalance <= standard + 0.05 || remainingInstallmentsCount <= 1) {
                remainingBalance
            } else {
                standard
            }
        }
}
