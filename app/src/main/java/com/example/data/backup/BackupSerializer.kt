package com.example.data.backup

import com.example.data.local.DebtCategory
import com.example.data.local.DebtDirection
import com.example.data.local.DebtEntity
import com.example.data.local.DebtWithPayments
import com.example.data.local.InstitutionDebtType
import com.example.data.local.PaymentEntity
import com.example.data.local.PaymentMethod
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

class BackupSerializer {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val adapter = moshi.adapter(DebtBackupPayload::class.java).indent("  ")

    fun exportToJson(debtsWithPayments: List<DebtWithPayments>): String {
        val debtDtos = debtsWithPayments.map { item ->
            val d = item.debt
            DebtBackupDto(
                id = d.id,
                direction = d.direction.name,
                category = d.category.name,
                creditorName = d.creditorName,
                title = d.title,
                institutionType = d.institutionType?.name,
                totalAmount = d.totalAmount,
                interestRate = d.interestRate,
                totalInstallments = d.totalInstallments,
                cutOffDay = d.cutOffDay,
                paymentDueDay = d.paymentDueDay,
                startDateMillis = d.startDateMillis,
                dueDateMillis = d.dueDateMillis,
                notes = d.notes,
                createdAtMillis = d.createdAtMillis,
            )
        }
        val paymentDtos = debtsWithPayments.flatMap { item ->
            item.payments.map { p ->
                PaymentBackupDto(
                    id = p.id,
                    debtId = p.debtId,
                    amount = p.amount,
                    paymentDateMillis = p.paymentDateMillis,
                    paymentMethod = p.paymentMethod.name,
                    installmentNumber = p.installmentNumber,
                    note = p.note,
                    createdAtMillis = p.createdAtMillis,
                )
            }
        }
        val payload = DebtBackupPayload(
            exportedAtMillis = System.currentTimeMillis(),
            debts = debtDtos,
            payments = paymentDtos,
        )
        return adapter.toJson(payload)
    }

    fun parseJson(json: String): Result<ParsedBackup> {
        return runCatching {
            val payload = adapter.fromJson(json)
                ?: throw IllegalArgumentException("El archivo JSON está vacío o no tiene un formato válido.")

            if (payload.schemaVersion < 1) {
                throw IllegalArgumentException("Versión de respaldo no compatible.")
            }

            val paymentsByDebtId = payload.payments.groupBy { it.debtId }
            val mapped = payload.debts.map { dto ->
                require(dto.creditorName.isNotBlank()) { "Se encontró una deuda sin nombre de acreedor." }
                require(dto.totalAmount > 0.0) { "Se encontró una deuda con monto inválido." }

                val direction = runCatching { DebtDirection.valueOf(dto.direction) }
                    .getOrDefault(DebtDirection.YO_DEBO)
                val category = runCatching { DebtCategory.valueOf(dto.category) }
                    .getOrDefault(DebtCategory.PERSONA)
                val instType = dto.institutionType?.let {
                    runCatching { InstitutionDebtType.valueOf(it) }.getOrNull()
                }

                val debtEntity = DebtEntity(
                    id = 0L,
                    direction = direction,
                    category = category,
                    creditorName = dto.creditorName.trim(),
                    title = dto.title.trim(),
                    institutionType = if (category == DebtCategory.INSTITUCION) {
                        instType ?: InstitutionDebtType.OTRO
                    } else null,
                    totalAmount = dto.totalAmount,
                    interestRate = dto.interestRate?.takeIf { it >= 0.0 },
                    totalInstallments = dto.totalInstallments?.takeIf { it > 0 },
                    cutOffDay = dto.cutOffDay?.takeIf { it in 1..31 },
                    paymentDueDay = dto.paymentDueDay?.takeIf { it in 1..31 },
                    startDateMillis = dto.startDateMillis,
                    dueDateMillis = dto.dueDateMillis,
                    notes = dto.notes,
                    createdAtMillis = dto.createdAtMillis,
                )

                val mappedPayments = paymentsByDebtId[dto.id].orEmpty()
                    .filter { it.amount > 0.0 }
                    .map { pDto ->
                        PaymentEntity(
                            id = 0L,
                            debtId = 0L,
                            amount = pDto.amount,
                            paymentDateMillis = pDto.paymentDateMillis,
                            paymentMethod = runCatching { PaymentMethod.valueOf(pDto.paymentMethod) }
                                .getOrDefault(PaymentMethod.EFECTIVO),
                            installmentNumber = pDto.installmentNumber?.takeIf { it > 0 },
                            note = pDto.note,
                            createdAtMillis = pDto.createdAtMillis,
                        )
                    }

                debtEntity to mappedPayments
            }

            ParsedBackup(payload = payload, mappedData = mapped)
        }
    }
}
