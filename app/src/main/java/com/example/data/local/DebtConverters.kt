package com.example.data.local

import androidx.room.TypeConverter

class DebtConverters {
    @TypeConverter
    fun fromDebtDirection(value: DebtDirection): String = value.name

    @TypeConverter
    fun toDebtDirection(value: String): DebtDirection =
        runCatching { DebtDirection.valueOf(value) }.getOrDefault(DebtDirection.YO_DEBO)

    @TypeConverter
    fun fromDebtCategory(value: DebtCategory): String = value.name

    @TypeConverter
    fun toDebtCategory(value: String): DebtCategory =
        runCatching { DebtCategory.valueOf(value) }.getOrDefault(DebtCategory.PERSONA)

    @TypeConverter
    fun fromInstitutionDebtType(value: InstitutionDebtType?): String? = value?.name

    @TypeConverter
    fun toInstitutionDebtType(value: String?): InstitutionDebtType? =
        value?.let { runCatching { InstitutionDebtType.valueOf(it) }.getOrNull() }

    @TypeConverter
    fun fromPaymentMethod(value: PaymentMethod): String = value.name

    @TypeConverter
    fun toPaymentMethod(value: String): PaymentMethod =
        runCatching { PaymentMethod.valueOf(value) }.getOrDefault(PaymentMethod.EFECTIVO)

    @TypeConverter
    fun fromSyncStatus(value: SyncStatus): String = value.name

    @TypeConverter
    fun toSyncStatus(value: String): SyncStatus =
        runCatching { SyncStatus.valueOf(value) }.getOrDefault(SyncStatus.PENDING_UPSERT)
}
