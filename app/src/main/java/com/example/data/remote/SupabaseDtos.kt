package com.example.data.remote

import com.example.data.local.DebtCategory
import com.example.data.local.DebtDirection
import com.example.data.local.DebtEntity
import com.example.data.local.InstitutionDebtType
import com.example.data.local.PaymentEntity
import com.example.data.local.PaymentMethod
import com.example.data.local.RemotePaymentMergeItem
import com.example.data.local.SyncStatus
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// --- Supabase Auth DTOs ---

@JsonClass(generateAdapter = true)
data class AuthCredentialsRequest(
    val email: String,
    val password: String,
)

@JsonClass(generateAdapter = true)
data class RefreshTokenRequest(
    @Json(name = "refresh_token") val refreshToken: String,
)

@JsonClass(generateAdapter = true)
data class SupabaseUserDto(
    val id: String,
    val email: String? = null,
)

@JsonClass(generateAdapter = true)
data class SupabaseAuthResponse(
    @Json(name = "access_token") val accessToken: String? = null,
    @Json(name = "refresh_token") val refreshToken: String? = null,
    @Json(name = "expires_in") val expiresIn: Long? = null,
    val user: SupabaseUserDto? = null,
)

@JsonClass(generateAdapter = true)
data class SupabaseErrorResponse(
    val message: String? = null,
    val msg: String? = null,
    @Json(name = "error_description") val errorDescription: String? = null,
    val error: String? = null,
) {
    fun bestMessage(): String? = errorDescription ?: msg ?: message ?: error
}

// --- PostgREST Table DTOs ---

@Serializable
@JsonClass(generateAdapter = true)
data class RemoteDebtDto(
    val id: String,
    @SerialName("user_id") @Json(name = "user_id") val userId: String? = null,
    val direction: String = DebtDirection.YO_DEBO.name,
    val category: String,
    @SerialName("creditor_name") @Json(name = "creditor_name") val creditorName: String,
    val title: String = "",
    @SerialName("institution_type") @Json(name = "institution_type") val institutionType: String? = null,
    @SerialName("total_amount") @Json(name = "total_amount") val totalAmount: Double,
    @SerialName("interest_rate") @Json(name = "interest_rate") val interestRate: Double? = null,
    @SerialName("total_installments") @Json(name = "total_installments") val totalInstallments: Int? = null,
    @SerialName("cut_off_day") @Json(name = "cut_off_day") val cutOffDay: Int? = null,
    @SerialName("payment_due_day") @Json(name = "payment_due_day") val paymentDueDay: Int? = null,
    @SerialName("start_date_millis") @Json(name = "start_date_millis") val startDateMillis: Long,
    @SerialName("due_date_millis") @Json(name = "due_date_millis") val dueDateMillis: Long? = null,
    val notes: String = "",
    @SerialName("created_at_millis") @Json(name = "created_at_millis") val createdAtMillis: Long,
    @SerialName("updated_at") @Json(name = "updated_at") val updatedAt: String,
    @SerialName("deleted_at") @Json(name = "deleted_at") val deletedAt: String? = null,
)

@Serializable
@JsonClass(generateAdapter = true)
data class RemotePaymentDto(
    val id: String,
    @SerialName("user_id") @Json(name = "user_id") val userId: String? = null,
    @SerialName("debt_id") @Json(name = "debt_id") val debtId: String,
    val amount: Double,
    @SerialName("payment_date_millis") @Json(name = "payment_date_millis") val paymentDateMillis: Long,
    @SerialName("payment_method") @Json(name = "payment_method") val paymentMethod: String,
    @SerialName("installment_number") @Json(name = "installment_number") val installmentNumber: Int? = null,
    val note: String = "",
    @SerialName("created_at_millis") @Json(name = "created_at_millis") val createdAtMillis: Long,
    @SerialName("updated_at") @Json(name = "updated_at") val updatedAt: String,
    @SerialName("deleted_at") @Json(name = "deleted_at") val deletedAt: String? = null,
)

// --- Mappers ---

fun DebtEntity.toRemoteDto(userId: String? = null): RemoteDebtDto = RemoteDebtDto(
    id = remoteId,
    userId = userId,
    direction = direction.name,
    category = category.name,
    creditorName = creditorName,
    title = title,
    institutionType = institutionType?.name,
    totalAmount = totalAmount,
    interestRate = interestRate,
    totalInstallments = totalInstallments,
    cutOffDay = cutOffDay,
    paymentDueDay = paymentDueDay,
    startDateMillis = startDateMillis,
    dueDateMillis = dueDateMillis,
    notes = notes,
    createdAtMillis = createdAtMillis,
    updatedAt = IsoTimestampUtils.formatUtcIso(updatedAtMillis),
    deletedAt = deletedAtMillis?.let { IsoTimestampUtils.formatUtcIso(it) },
)

fun RemoteDebtDto.toLocalEntity(): DebtEntity {
    val parsedDirection = runCatching { DebtDirection.valueOf(direction) }.getOrDefault(DebtDirection.YO_DEBO)
    val parsedCategory = runCatching { DebtCategory.valueOf(category) }.getOrDefault(DebtCategory.PERSONA)
    val parsedInstType = institutionType?.let {
        runCatching { InstitutionDebtType.valueOf(it) }.getOrNull()
    }
    return DebtEntity(
        id = 0L,
        remoteId = id,
        direction = parsedDirection,
        category = parsedCategory,
        creditorName = creditorName,
        title = title,
        institutionType = if (parsedCategory == DebtCategory.INSTITUCION) parsedInstType else null,
        totalAmount = totalAmount,
        interestRate = interestRate,
        totalInstallments = totalInstallments,
        cutOffDay = cutOffDay,
        paymentDueDay = paymentDueDay,
        startDateMillis = startDateMillis,
        dueDateMillis = dueDateMillis,
        notes = notes,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = IsoTimestampUtils.parseUtcIsoToMillis(updatedAt) ?: System.currentTimeMillis(),
        deletedAtMillis = IsoTimestampUtils.parseUtcIsoToMillis(deletedAt),
        syncStatus = SyncStatus.SYNCED,
    )
}

fun PaymentEntity.toRemoteDto(userId: String? = null, debtRemoteId: String): RemotePaymentDto = RemotePaymentDto(
    id = remoteId,
    userId = userId,
    debtId = debtRemoteId,
    amount = amount,
    paymentDateMillis = paymentDateMillis,
    paymentMethod = paymentMethod.name,
    installmentNumber = installmentNumber,
    note = note,
    createdAtMillis = createdAtMillis,
    updatedAt = IsoTimestampUtils.formatUtcIso(updatedAtMillis),
    deletedAt = deletedAtMillis?.let { IsoTimestampUtils.formatUtcIso(it) },
)

fun RemotePaymentDto.toMergeItem(): RemotePaymentMergeItem = RemotePaymentMergeItem(
    debtRemoteId = debtId,
    payment = PaymentEntity(
        id = 0L,
        remoteId = id,
        debtId = 0L,
        amount = amount,
        paymentDateMillis = paymentDateMillis,
        paymentMethod = runCatching { PaymentMethod.valueOf(paymentMethod) }.getOrDefault(PaymentMethod.EFECTIVO),
        installmentNumber = installmentNumber,
        note = note,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = IsoTimestampUtils.parseUtcIsoToMillis(updatedAt) ?: System.currentTimeMillis(),
        deletedAtMillis = IsoTimestampUtils.parseUtcIsoToMillis(deletedAt),
        syncStatus = SyncStatus.SYNCED,
    ),
)
