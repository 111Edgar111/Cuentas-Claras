package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(
    tableName = "payments",
    foreignKeys = [
        ForeignKey(
            entity = DebtEntity::class,
            parentColumns = ["id"],
            childColumns = ["debtId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [
        Index(value = ["debtId"]),
        Index(value = ["remoteId"], unique = true),
        Index(value = ["syncStatus"]),
        Index(value = ["deletedAtMillis"]),
    ],
)
data class PaymentEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val remoteId: String = UUID.randomUUID().toString(),
    val debtId: Long,
    val amount: Double,
    val paymentDateMillis: Long,
    val paymentMethod: PaymentMethod,
    val installmentNumber: Int? = null,
    val note: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val deletedAtMillis: Long? = null,
    val syncStatus: SyncStatus = SyncStatus.PENDING_UPSERT,
)
