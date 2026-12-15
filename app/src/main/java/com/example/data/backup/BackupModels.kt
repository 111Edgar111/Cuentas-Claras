package com.example.data.backup

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class DebtBackupPayload(
    val schemaVersion: Int = 1,
    val appName: String = "Cuentas Claras",
    val currency: String = "MXN",
    val exportedAtMillis: Long,
    val debts: List<DebtBackupDto>,
    val payments: List<PaymentBackupDto>,
)

@JsonClass(generateAdapter = true)
data class DebtBackupDto(
    val id: Long,
    val direction: String = "YO_DEBO",
    val category: String,
    val creditorName: String,
    val title: String,
    val institutionType: String? = null,
    val totalAmount: Double,
    val interestRate: Double? = null,
    val totalInstallments: Int? = null,
    val cutOffDay: Int? = null,
    val paymentDueDay: Int? = null,
    val startDateMillis: Long,
    val dueDateMillis: Long? = null,
    val notes: String = "",
    val createdAtMillis: Long,
)

@JsonClass(generateAdapter = true)
data class PaymentBackupDto(
    val id: Long,
    val debtId: Long,
    val amount: Double,
    val paymentDateMillis: Long,
    val paymentMethod: String,
    val installmentNumber: Int? = null,
    val note: String = "",
    val createdAtMillis: Long,
)

data class ParsedBackup(
    val payload: DebtBackupPayload,
    val mappedData: List<Pair<com.example.data.local.DebtEntity, List<com.example.data.local.PaymentEntity>>>,
) {
    val debtCount: Int get() = mappedData.size
    val paymentCount: Int get() = mappedData.sumOf { it.second.size }
}
