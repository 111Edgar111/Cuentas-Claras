package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(
    tableName = "debts",
    indices = [
        Index(value = ["remoteId"], unique = true),
        Index(value = ["syncStatus"]),
        Index(value = ["deletedAtMillis"]),
    ],
)
data class DebtEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val remoteId: String = UUID.randomUUID().toString(),
    val direction: DebtDirection = DebtDirection.YO_DEBO,
    val category: DebtCategory,
    val creditorName: String,
    val title: String,
    val institutionType: InstitutionDebtType? = null,
    val totalAmount: Double,
    val interestRate: Double? = null,
    val totalInstallments: Int? = null,
    val cutOffDay: Int? = null,
    val paymentDueDay: Int? = null,
    val startDateMillis: Long,
    val dueDateMillis: Long? = null,
    val notes: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val deletedAtMillis: Long? = null,
    val syncStatus: SyncStatus = SyncStatus.PENDING_UPSERT,
)
