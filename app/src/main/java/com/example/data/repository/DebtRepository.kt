package com.example.data.repository

import com.example.data.backup.BackupSerializer
import com.example.data.backup.ParsedBackup
import com.example.data.local.DebtCategory
import com.example.data.local.DebtDao
import com.example.data.local.DebtEntity
import com.example.data.local.DebtWithPayments
import com.example.data.local.InstitutionDebtType
import com.example.data.local.PaymentEntity
import com.example.data.local.PaymentMethod
import com.example.data.local.SyncStatus
import com.example.data.preferences.UserPreferencesRepository
import com.example.util.Formatters
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import java.util.Calendar
import java.util.UUID

class DebtRepository(
    private val debtDao: DebtDao,
    private val preferencesRepository: UserPreferencesRepository,
    private val backupSerializer: BackupSerializer = BackupSerializer(),
    private val onLocalMutation: () -> Unit = {},
) {
    val allDebtsWithPayments: Flow<List<DebtWithPayments>> =
        debtDao.observeAllDebtsWithPayments().distinctUntilChanged()

    val pendingSyncCount: Flow<Int> =
        debtDao.observePendingSyncCount().distinctUntilChanged()

    fun observeDebt(debtId: Long): Flow<DebtWithPayments?> =
        debtDao.observeDebtWithPayments(debtId).distinctUntilChanged()

    suspend fun saveDebt(debt: DebtEntity): Long {
        val now = System.currentTimeMillis()
        val prepared = debt.copy(
            remoteId = debt.remoteId.ifBlank { UUID.randomUUID().toString() },
            updatedAtMillis = now,
            deletedAtMillis = null,
            syncStatus = SyncStatus.PENDING_UPSERT,
        )
        val savedId = if (prepared.id == 0L) {
            debtDao.insertDebt(prepared)
        } else {
            debtDao.updateDebt(prepared)
            prepared.id
        }
        onLocalMutation()
        return savedId
    }

    suspend fun deleteDebt(debtId: Long) {
        debtDao.softDeleteDebtCascade(debtId, System.currentTimeMillis())
        onLocalMutation()
    }

    suspend fun savePayment(payment: PaymentEntity): Long {
        val now = System.currentTimeMillis()
        val prepared = payment.copy(
            remoteId = payment.remoteId.ifBlank { UUID.randomUUID().toString() },
            updatedAtMillis = now,
            deletedAtMillis = null,
            syncStatus = SyncStatus.PENDING_UPSERT,
        )
        val savedId = if (prepared.id == 0L) {
            debtDao.insertPayment(prepared)
        } else {
            debtDao.updatePayment(prepared)
            prepared.id
        }
        onLocalMutation()
        return savedId
    }

    suspend fun deletePayment(paymentId: Long) {
        debtDao.markPaymentSoftDeleted(paymentId, System.currentTimeMillis())
        onLocalMutation()
    }

    suspend fun exportBackupJson(): String {
        val snapshot = debtDao.getAllDebtsWithPaymentsOnce()
        // Export only active payments (excluding soft-deleted tombstones)
        val cleaned = snapshot.map { it.copy(payments = it.activePayments) }
        return backupSerializer.exportToJson(cleaned)
    }

    fun parseBackupJson(json: String): Result<ParsedBackup> {
        return backupSerializer.parseJson(json)
    }

    suspend fun restoreBackup(parsed: ParsedBackup, replaceExisting: Boolean) {
        if (replaceExisting) {
            debtDao.replaceAllData(parsed.mappedData)
        } else {
            debtDao.appendData(parsed.mappedData)
        }
        onLocalMutation()
    }

    suspend fun clearAllData() {
        debtDao.softDeleteAllData(System.currentTimeMillis())
        onLocalMutation()
    }

    suspend fun seedInitialSamplesIfNeeded() {
        if (preferencesRepository.hasSeededSamples()) return
        if (debtDao.getActiveDebtCount() == 0) {
            insertSampleDebts(triggerSync = false)
        }
        preferencesRepository.markSamplesSeeded()
    }

    suspend fun insertSampleDebts(triggerSync: Boolean = true) {
        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance()
        val todayDay = cal.get(Calendar.DAY_OF_MONTH)
        val maxDayThisMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)

        val upcomingDueDay1 = ((todayDay + 9 - 1) % maxDayThisMonth) + 1
        val upcomingCutOff1 = ((upcomingDueDay1 - 18 + maxDayThisMonth - 1) % maxDayThisMonth) + 1

        val upcomingDueDay2 = ((todayDay + 5 - 1) % maxDayThisMonth) + 1
        val upcomingCutOff2 = ((upcomingDueDay2 - 15 + maxDayThisMonth - 1) % maxDayThisMonth) + 1

        val bbvaDebt = DebtEntity(
            category = DebtCategory.INSTITUCION,
            creditorName = "BBVA México",
            title = "Laptop de trabajo (12 MSI)",
            institutionType = InstitutionDebtType.MSI,
            totalAmount = 18000.0,
            interestRate = 0.0,
            totalInstallments = 12,
            cutOffDay = upcomingCutOff1,
            paymentDueDay = upcomingDueDay1,
            startDateMillis = Formatters.daysOffsetFromToday(-135),
            notes = "Compra en tienda oficial a 12 meses sin intereses. Mensualidad fija de $1,500.00.",
            createdAtMillis = now - 3000L,
            updatedAtMillis = now - 3000L,
        )
        val bbvaPayments = listOf(
            PaymentEntity(
                debtId = 0L,
                amount = 1500.0,
                paymentDateMillis = Formatters.daysOffsetFromToday(-120),
                paymentMethod = PaymentMethod.TRANSFERENCIA,
                installmentNumber = 1,
                note = "Mensualidad 1 de 12",
                createdAtMillis = now - 2900L,
                updatedAtMillis = now - 2900L,
            ),
            PaymentEntity(
                debtId = 0L,
                amount = 1500.0,
                paymentDateMillis = Formatters.daysOffsetFromToday(-90),
                paymentMethod = PaymentMethod.TRANSFERENCIA,
                installmentNumber = 2,
                note = "Mensualidad 2 de 12",
                createdAtMillis = now - 2800L,
                updatedAtMillis = now - 2800L,
            ),
            PaymentEntity(
                debtId = 0L,
                amount = 1500.0,
                paymentDateMillis = Formatters.daysOffsetFromToday(-60),
                paymentMethod = PaymentMethod.TARJETA,
                installmentNumber = 3,
                note = "Mensualidad 3 de 12",
                createdAtMillis = now - 2700L,
                updatedAtMillis = now - 2700L,
            ),
            PaymentEntity(
                debtId = 0L,
                amount = 1500.0,
                paymentDateMillis = Formatters.daysOffsetFromToday(-32),
                paymentMethod = PaymentMethod.TRANSFERENCIA,
                installmentNumber = 4,
                note = "Mensualidad 4 de 12",
                createdAtMillis = now - 2600L,
                updatedAtMillis = now - 2600L,
            ),
        )

        val personDebt = DebtEntity(
            category = DebtCategory.PERSONA,
            creditorName = "Carlos Mendoza",
            title = "Préstamo depósito departamento",
            institutionType = null,
            totalAmount = 5500.0,
            startDateMillis = Formatters.daysOffsetFromToday(-45),
            dueDateMillis = Formatters.daysOffsetFromToday(-3),
            notes = "Acordamos liquidarlo con la quincena. Transferir a su cuenta CLABE.",
            createdAtMillis = now - 2000L,
            updatedAtMillis = now - 2000L,
        )
        val personPayments = listOf(
            PaymentEntity(
                debtId = 0L,
                amount = 2000.0,
                paymentDateMillis = Formatters.daysOffsetFromToday(-18),
                paymentMethod = PaymentMethod.TRANSFERENCIA,
                note = "Primer abono quincena pasada",
                createdAtMillis = now - 1900L,
                updatedAtMillis = now - 1900L,
            )
        )

        val storeCardDebt = DebtEntity(
            category = DebtCategory.INSTITUCION,
            creditorName = "Liverpool Visa",
            title = "Saldo tarjeta departamental",
            institutionType = InstitutionDebtType.TARJETA_CREDITO,
            totalAmount = 4200.0,
            interestRate = 38.5,
            totalInstallments = null,
            cutOffDay = upcomingCutOff2,
            paymentDueDay = upcomingDueDay2,
            startDateMillis = Formatters.daysOffsetFromToday(-38),
            notes = "Cubrir pago para no generar intereses antes de la fecha límite.",
            createdAtMillis = now - 1000L,
            updatedAtMillis = now - 1000L,
        )
        val storeCardPayments = listOf(
            PaymentEntity(
                debtId = 0L,
                amount = 1200.0,
                paymentDateMillis = Formatters.daysOffsetFromToday(-22),
                paymentMethod = PaymentMethod.EFECTIVO,
                note = "Abono en caja",
                createdAtMillis = now - 900L,
                updatedAtMillis = now - 900L,
            )
        )

        debtDao.appendData(
            listOf(
                bbvaDebt to bbvaPayments,
                personDebt to personPayments,
                storeCardDebt to storeCardPayments,
            ),
            nowMillis = now,
        )
        if (triggerSync) {
            onLocalMutation()
        }
    }
}
