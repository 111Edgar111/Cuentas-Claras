package com.example.data.local

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.util.UUID

data class PaymentWithDebtRemoteId(
    @Embedded val payment: PaymentEntity,
    val debtRemoteId: String,
)

data class RemotePaymentMergeItem(
    val debtRemoteId: String,
    val payment: PaymentEntity,
)

@Dao
interface DebtDao {

    // --- UI Reactive Queries (exclude soft-deleted tombstones) ---

    @Transaction
    @Query("SELECT * FROM debts WHERE deletedAtMillis IS NULL ORDER BY createdAtMillis DESC")
    fun observeAllDebtsWithPayments(): Flow<List<DebtWithPayments>>

    @Transaction
    @Query("SELECT * FROM debts WHERE id = :debtId AND deletedAtMillis IS NULL")
    fun observeDebtWithPayments(debtId: Long): Flow<DebtWithPayments?>

    @Transaction
    @Query("SELECT * FROM debts WHERE deletedAtMillis IS NULL ORDER BY id ASC")
    suspend fun getAllDebtsWithPaymentsOnce(): List<DebtWithPayments>

    @Query("SELECT COUNT(*) FROM debts WHERE deletedAtMillis IS NULL")
    suspend fun getActiveDebtCount(): Int

    // --- Dirty Sync Queries (O(dirty) — never scans synced rows) ---

    @Query(
        """
        SELECT (
            (SELECT COUNT(*) FROM debts WHERE syncStatus != 'SYNCED') +
            (SELECT COUNT(*) FROM payments WHERE syncStatus != 'SYNCED')
        )
        """
    )
    fun observePendingSyncCount(): Flow<Int>

    @Query("SELECT * FROM debts WHERE syncStatus != 'SYNCED' ORDER BY updatedAtMillis ASC")
    suspend fun getPendingDebts(): List<DebtEntity>

    @Query(
        """
        SELECT p.*, d.remoteId AS debtRemoteId
        FROM payments p
        INNER JOIN debts d ON d.id = p.debtId
        WHERE p.syncStatus != 'SYNCED'
        ORDER BY p.updatedAtMillis ASC
        """
    )
    suspend fun getPendingPaymentsWithDebtRemoteId(): List<PaymentWithDebtRemoteId>

    @Query("SELECT * FROM debts WHERE remoteId = :remoteId LIMIT 1")
    suspend fun getDebtByRemoteId(remoteId: String): DebtEntity?

    @Query("SELECT * FROM payments WHERE remoteId = :remoteId LIMIT 1")
    suspend fun getPaymentByRemoteId(remoteId: String): PaymentEntity?

    @Query(
        """
        UPDATE debts
        SET syncStatus = 'SYNCED'
        WHERE remoteId IN (:remoteIds) AND updatedAtMillis <= :snapshotMillis
        """
    )
    suspend fun markDebtsSyncedIfUnmodified(remoteIds: List<String>, snapshotMillis: Long)

    @Query(
        """
        UPDATE payments
        SET syncStatus = 'SYNCED'
        WHERE remoteId IN (:remoteIds) AND updatedAtMillis <= :snapshotMillis
        """
    )
    suspend fun markPaymentsSyncedIfUnmodified(remoteIds: List<String>, snapshotMillis: Long)

    @Query(
        """
        UPDATE debts
        SET syncStatus = 'PENDING_UPSERT'
        WHERE syncStatus = 'SYNCED' AND deletedAtMillis IS NULL
        """
    )
    suspend fun markAllActiveDebtsPendingForInitialPush()

    @Query(
        """
        UPDATE payments
        SET syncStatus = 'PENDING_UPSERT'
        WHERE syncStatus = 'SYNCED' AND deletedAtMillis IS NULL
        """
    )
    suspend fun markAllActivePaymentsPendingForInitialPush()

    @Query(
        """
        DELETE FROM payments
        WHERE deletedAtMillis IS NOT NULL AND syncStatus = 'SYNCED' AND deletedAtMillis < :cutoffMillis
        """
    )
    suspend fun pruneSyncedPaymentTombstones(cutoffMillis: Long)

    @Query(
        """
        DELETE FROM debts
        WHERE deletedAtMillis IS NOT NULL AND syncStatus = 'SYNCED' AND deletedAtMillis < :cutoffMillis
        """
    )
    suspend fun pruneSyncedDebtTombstones(cutoffMillis: Long)

    // --- Local CRUD with automatic dirty marking & tombstones ---

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDebt(debt: DebtEntity): Long

    @Update
    suspend fun updateDebt(debt: DebtEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayment(payment: PaymentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayments(payments: List<PaymentEntity>)

    @Update
    suspend fun updatePayment(payment: PaymentEntity)

    @Query(
        """
        UPDATE debts
        SET deletedAtMillis = :nowMillis, updatedAtMillis = :nowMillis, syncStatus = 'PENDING_DELETE'
        WHERE id = :debtId AND deletedAtMillis IS NULL
        """
    )
    suspend fun markDebtSoftDeleted(debtId: Long, nowMillis: Long)

    @Query(
        """
        UPDATE payments
        SET deletedAtMillis = :nowMillis, updatedAtMillis = :nowMillis, syncStatus = 'PENDING_DELETE'
        WHERE debtId = :debtId AND deletedAtMillis IS NULL
        """
    )
    suspend fun markPaymentsOfDebtSoftDeleted(debtId: Long, nowMillis: Long)

    @Query(
        """
        UPDATE payments
        SET deletedAtMillis = :nowMillis, updatedAtMillis = :nowMillis, syncStatus = 'PENDING_DELETE'
        WHERE id = :paymentId AND deletedAtMillis IS NULL
        """
    )
    suspend fun markPaymentSoftDeleted(paymentId: Long, nowMillis: Long)

    @Query(
        """
        UPDATE debts
        SET deletedAtMillis = :nowMillis, updatedAtMillis = :nowMillis, syncStatus = 'PENDING_DELETE'
        WHERE deletedAtMillis IS NULL
        """
    )
    suspend fun markAllDebtsSoftDeleted(nowMillis: Long)

    @Query(
        """
        UPDATE payments
        SET deletedAtMillis = :nowMillis, updatedAtMillis = :nowMillis, syncStatus = 'PENDING_DELETE'
        WHERE deletedAtMillis IS NULL
        """
    )
    suspend fun markAllPaymentsSoftDeleted(nowMillis: Long)

    @Transaction
    suspend fun softDeleteDebtCascade(debtId: Long, nowMillis: Long = System.currentTimeMillis()) {
        markPaymentsOfDebtSoftDeleted(debtId, nowMillis)
        markDebtSoftDeleted(debtId, nowMillis)
    }

    @Transaction
    suspend fun softDeleteAllData(nowMillis: Long = System.currentTimeMillis()) {
        markAllPaymentsSoftDeleted(nowMillis)
        markAllDebtsSoftDeleted(nowMillis)
    }

    @Query("DELETE FROM payments")
    suspend fun hardDeleteAllPaymentsLocally()

    @Query("DELETE FROM debts")
    suspend fun hardDeleteAllDebtsLocally()

    @Transaction
    suspend fun clearLocalCacheOnly() {
        hardDeleteAllPaymentsLocally()
        hardDeleteAllDebtsLocally()
    }

    // --- Transactional LWW Remote Delta Merge ---

    @Transaction
    suspend fun applyRemoteDelta(
        remoteDebts: List<DebtEntity>,
        remotePayments: List<RemotePaymentMergeItem>,
    ) {
        val remoteIdToLocalDebtId = mutableMapOf<String, Long>()

        for (remoteDebt in remoteDebts) {
            val local = getDebtByRemoteId(remoteDebt.remoteId)
            if (local == null) {
                // Skip inserting remote tombstone if we never had the record locally
                if (remoteDebt.deletedAtMillis != null) continue
                val newLocalId = insertDebt(
                    remoteDebt.copy(
                        id = 0L,
                        syncStatus = SyncStatus.SYNCED,
                    )
                )
                remoteIdToLocalDebtId[remoteDebt.remoteId] = newLocalId
            } else {
                remoteIdToLocalDebtId[remoteDebt.remoteId] = local.id
                // Last-Write-Wins (LWW): apply remote if local is clean OR remote is newer/equal
                val remoteWins = local.syncStatus == SyncStatus.SYNCED ||
                    remoteDebt.updatedAtMillis >= local.updatedAtMillis
                if (remoteWins) {
                    updateDebt(
                        remoteDebt.copy(
                            id = local.id,
                            syncStatus = SyncStatus.SYNCED,
                        )
                    )
                }
            }
        }

        for (item in remotePayments) {
            val parentLocalId = remoteIdToLocalDebtId[item.debtRemoteId]
                ?: getDebtByRemoteId(item.debtRemoteId)?.id
                ?: continue

            val remotePayment = item.payment
            val local = getPaymentByRemoteId(remotePayment.remoteId)
            if (local == null) {
                if (remotePayment.deletedAtMillis != null) continue
                insertPayment(
                    remotePayment.copy(
                        id = 0L,
                        debtId = parentLocalId,
                        syncStatus = SyncStatus.SYNCED,
                    )
                )
            } else {
                val remoteWins = local.syncStatus == SyncStatus.SYNCED ||
                    remotePayment.updatedAtMillis >= local.updatedAtMillis
                if (remoteWins) {
                    updatePayment(
                        remotePayment.copy(
                            id = local.id,
                            debtId = parentLocalId,
                            syncStatus = SyncStatus.SYNCED,
                        )
                    )
                }
            }
        }
    }

    // --- JSON Backup Restore Operations (also sync-safe!) ---

    @Transaction
    suspend fun replaceAllData(
        debtsWithPayments: List<Pair<DebtEntity, List<PaymentEntity>>>,
        nowMillis: Long = System.currentTimeMillis(),
    ) {
        // Soft-delete existing records so cloud sync propagates removal cleanly
        softDeleteAllData(nowMillis)
        appendData(debtsWithPayments, nowMillis)
    }

    @Transaction
    suspend fun appendData(
        debtsWithPayments: List<Pair<DebtEntity, List<PaymentEntity>>>,
        nowMillis: Long = System.currentTimeMillis(),
    ) {
        debtsWithPayments.forEach { (debt, payments) ->
            val newDebtId = insertDebt(
                debt.copy(
                    id = 0L,
                    remoteId = UUID.randomUUID().toString(),
                    updatedAtMillis = nowMillis,
                    deletedAtMillis = null,
                    syncStatus = SyncStatus.PENDING_UPSERT,
                )
            )
            if (payments.isNotEmpty()) {
                insertPayments(
                    payments.map {
                        it.copy(
                            id = 0L,
                            remoteId = UUID.randomUUID().toString(),
                            debtId = newDebtId,
                            updatedAtMillis = nowMillis,
                            deletedAtMillis = null,
                            syncStatus = SyncStatus.PENDING_UPSERT,
                        )
                    }
                )
            }
        }
    }
}
