package com.example

import com.example.data.backup.BackupSerializer
import com.example.data.local.DebtCategory
import com.example.data.local.DebtEntity
import com.example.data.local.DebtWithPayments
import com.example.data.local.InstitutionDebtType
import com.example.data.local.PaymentEntity
import com.example.data.local.PaymentMethod
import com.example.data.local.SyncStatus
import com.example.data.remote.IsoTimestampUtils
import com.example.data.remote.toLocalEntity
import com.example.data.remote.toMergeItem
import com.example.data.remote.toRemoteDto
import com.example.util.DebtScheduleCalculator
import com.example.util.Formatters
import com.example.util.PaymentUrgency
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun debtAutoSettlesWhenPaymentsCoverTotalAndIgnoresTombstones() {
        val debt = DebtEntity(
            id = 1L,
            category = DebtCategory.INSTITUCION,
            creditorName = "BBVA",
            title = "Laptop 12 MSI",
            institutionType = InstitutionDebtType.MSI,
            totalAmount = 6000.0,
            totalInstallments = 3,
            startDateMillis = Formatters.daysOffsetFromToday(-90),
        )
        val partialWithDeletedTombstone = DebtWithPayments(
            debt = debt,
            payments = listOf(
                PaymentEntity(
                    id = 10L,
                    debtId = 1L,
                    amount = 2000.0,
                    paymentDateMillis = Formatters.daysOffsetFromToday(-60),
                    paymentMethod = PaymentMethod.TRANSFERENCIA,
                    installmentNumber = 1,
                ),
                PaymentEntity(
                    id = 11L,
                    debtId = 1L,
                    amount = 4000.0,
                    paymentDateMillis = Formatters.daysOffsetFromToday(-30),
                    paymentMethod = PaymentMethod.EFECTIVO,
                    installmentNumber = 2,
                    deletedAtMillis = System.currentTimeMillis(),
                    syncStatus = SyncStatus.PENDING_DELETE,
                ),
            ),
        )
        assertFalse(partialWithDeletedTombstone.isSettled)
        assertEquals(4000.0, partialWithDeletedTombstone.remainingBalance, 0.01)
        assertEquals(1, partialWithDeletedTombstone.paidInstallmentsCount)
        assertEquals(2, partialWithDeletedTombstone.remainingInstallmentsCount)

        val settled = partialWithDeletedTombstone.copy(
            payments = partialWithDeletedTombstone.activePayments + listOf(
                PaymentEntity(
                    id = 12L,
                    debtId = 1L,
                    amount = 2000.0,
                    paymentDateMillis = Formatters.daysOffsetFromToday(-30),
                    paymentMethod = PaymentMethod.TRANSFERENCIA,
                    installmentNumber = 2,
                ),
                PaymentEntity(
                    id = 13L,
                    debtId = 1L,
                    amount = 2000.0,
                    paymentDateMillis = Formatters.daysOffsetFromToday(-1),
                    paymentMethod = PaymentMethod.EFECTIVO,
                    installmentNumber = 3,
                ),
            )
        )
        assertTrue(settled.isSettled)
        assertEquals(0.0, settled.remainingBalance, 0.01)
        assertEquals(3, settled.paidInstallmentsCount)
        assertEquals(0, settled.remainingInstallmentsCount)
    }

    @Test
    fun scheduleDetectsOverdueAndUpcoming() {
        val overdueDebt = DebtWithPayments(
            debt = DebtEntity(
                id = 2L,
                category = DebtCategory.PERSONA,
                creditorName = "Carlos",
                title = "Mudanza",
                totalAmount = 3000.0,
                startDateMillis = Formatters.daysOffsetFromToday(-30),
                dueDateMillis = Formatters.daysOffsetFromToday(-4),
            ),
            payments = emptyList(),
        )
        val overdueInfo = DebtScheduleCalculator.calculate(overdueDebt)
        assertEquals(PaymentUrgency.OVERDUE, overdueInfo.urgency)

        val upcomingDebt = DebtWithPayments(
            debt = DebtEntity(
                id = 3L,
                category = DebtCategory.PERSONA,
                creditorName = "Ana",
                title = "Concierto",
                totalAmount = 1500.0,
                startDateMillis = Formatters.daysOffsetFromToday(-10),
                dueDateMillis = Formatters.daysOffsetFromToday(5),
            ),
            payments = emptyList(),
        )
        val upcomingInfo = DebtScheduleCalculator.calculate(upcomingDebt)
        assertEquals(PaymentUrgency.UPCOMING_7_DAYS, upcomingInfo.urgency)
    }

    @Test
    fun backupSerializerRoundTripPreservesDebtsAndPayments() {
        val serializer = BackupSerializer()
        val item = DebtWithPayments(
            debt = DebtEntity(
                id = 42L,
                category = DebtCategory.INSTITUCION,
                creditorName = "Nu México",
                title = "Compra MSI",
                institutionType = InstitutionDebtType.MSI,
                totalAmount = 9000.0,
                totalInstallments = 6,
                cutOffDay = 5,
                paymentDueDay = 25,
                startDateMillis = Formatters.daysOffsetFromToday(-40),
                notes = "Sin intereses",
            ),
            payments = listOf(
                PaymentEntity(
                    id = 99L,
                    debtId = 42L,
                    amount = 1500.0,
                    paymentDateMillis = Formatters.daysOffsetFromToday(-10),
                    paymentMethod = PaymentMethod.TRANSFERENCIA,
                    installmentNumber = 1,
                    note = "Mensualidad 1",
                )
            ),
        )

        val json = serializer.exportToJson(listOf(item))
        val parsed = serializer.parseJson(json).getOrThrow()

        assertEquals(1, parsed.debtCount)
        assertEquals(1, parsed.paymentCount)
        val (restoredDebt, restoredPayments) = parsed.mappedData.first()
        assertEquals("Nu México", restoredDebt.creditorName)
        assertEquals(9000.0, restoredDebt.totalAmount, 0.01)
        assertEquals(6, restoredDebt.totalInstallments)
        assertEquals(1500.0, restoredPayments.first().amount, 0.01)
        assertEquals(PaymentMethod.TRANSFERENCIA, restoredPayments.first().paymentMethod)
    }

    @Test
    fun isoTimestampUtilsParsesPostgresTimestamptzAndComputesMaxCursor() {
        val t1 = "2026-12-14T21:15:30.123456+00:00"
        val t2 = "2026-12-14T21:16:00.5Z"
        val m1 = IsoTimestampUtils.parseUtcIsoToMillis(t1)
        val m2 = IsoTimestampUtils.parseUtcIsoToMillis(t2)
        assertNotNull(m1)
        assertNotNull(m2)
        assertTrue(m2!! > m1!!)
        assertEquals(t2, IsoTimestampUtils.maxIso(t1, t2))
        assertEquals(t2, IsoTimestampUtils.maxIso(t2, t1))
    }

    @Test
    fun supabaseRemoteDtosRoundTripCleanly() {
        val localDebt = DebtEntity(
            id = 7L,
            remoteId = "11111111-2222-4333-8444-555555555555",
            category = DebtCategory.INSTITUCION,
            creditorName = "Santander",
            title = "Auto",
            institutionType = InstitutionDebtType.CREDITO_AUTOMOTRIZ,
            totalAmount = 150000.0,
            interestRate = 11.9,
            totalInstallments = 36,
            cutOffDay = 10,
            paymentDueDay = 28,
            startDateMillis = 1730000000000L,
            updatedAtMillis = 1734000000000L,
        )
        val dto = localDebt.toRemoteDto(userId = "user-uuid-1")
        val restored = dto.toLocalEntity()
        assertEquals(localDebt.remoteId, restored.remoteId)
        assertEquals(localDebt.creditorName, restored.creditorName)
        assertEquals(localDebt.totalAmount, restored.totalAmount, 0.01)
        assertEquals(SyncStatus.SYNCED, restored.syncStatus)

        val localPayment = PaymentEntity(
            id = 9L,
            remoteId = "aaaaaaaa-bbbb-4ccc-8ddd-eeeeeeeeeeee",
            debtId = 7L,
            amount = 4500.0,
            paymentDateMillis = 1734000000000L,
            paymentMethod = PaymentMethod.TRANSFERENCIA,
            installmentNumber = 1,
            note = "SPEI",
            updatedAtMillis = 1734000000000L,
        )
        val paymentDto = localPayment.toRemoteDto(userId = "user-uuid-1", debtRemoteId = localDebt.remoteId)
        val mergeItem = paymentDto.toMergeItem()
        assertEquals(localDebt.remoteId, mergeItem.debtRemoteId)
        assertEquals(localPayment.remoteId, mergeItem.payment.remoteId)
        assertEquals(4500.0, mergeItem.payment.amount, 0.01)
        assertEquals(SyncStatus.SYNCED, mergeItem.payment.syncStatus)
    }
}
