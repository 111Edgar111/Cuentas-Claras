package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.DebtDirection
import com.example.data.local.DebtWithPayments
import com.example.data.local.PaymentEntity
import com.example.data.local.PaymentMethod
import com.example.ui.components.DatePickerField
import com.example.ui.components.GlassPillChip
import com.example.ui.components.GlassTextField
import com.example.ui.components.LiquidBottomSheetOverlay
import com.example.ui.components.LocalLiquidBackdrop
import com.example.ui.components.MxDatePickerDialog
import com.example.ui.components.liquid.LiquidButton
import com.example.ui.components.paymentMethodIcon
import com.example.ui.theme.debtColors
import com.example.util.Formatters
import java.util.Locale

private val PAYMENT_DECIMAL_REGEX = Regex("^\\d*\\.?\\d{0,2}$")

@Composable
fun PaymentBottomSheet(
    debtWithPayments: DebtWithPayments,
    editingPayment: PaymentEntity?,
    preselectedInstallment: Int?,
    onDismiss: () -> Unit,
    onSave: (PaymentEntity) -> Unit,
    onDelete: (() -> Unit)? = null,
    selectableDebts: List<DebtWithPayments> = emptyList(),
) {
    val semantic = MaterialTheme.debtColors
    val backdrop = LocalLiquidBackdrop.current
    val isEditing = editingPayment != null

    val hasDebtSelector = !isEditing && selectableDebts.size > 1
    var selectedDebtId by remember(debtWithPayments.debt.id, selectableDebts) {
        mutableLongStateOf(debtWithPayments.debt.id)
    }
    val activeDebt = if (hasDebtSelector) {
        selectableDebts.firstOrNull { it.debt.id == selectedDebtId } ?: debtWithPayments
    } else {
        debtWithPayments
    }
    val isReceivable = activeDebt.debt.direction == DebtDirection.ME_DEBEN

    val initialAmount = when {
        editingPayment != null -> formatPlainDecimal(editingPayment.amount)
        preselectedInstallment != null -> formatPlainDecimal(activeDebt.suggestedInstallmentAmount)
        activeDebt.hasInstallments && activeDebt.suggestedInstallmentAmount > 0 ->
            formatPlainDecimal(activeDebt.suggestedInstallmentAmount)
        else -> ""
    }

    var amountText by remember(activeDebt.debt.id, editingPayment, preselectedInstallment) { mutableStateOf(initialAmount) }
    var paymentDateMillis by remember(editingPayment) {
        mutableLongStateOf(editingPayment?.paymentDateMillis ?: System.currentTimeMillis())
    }
    var selectedMethod by remember(editingPayment) {
        mutableStateOf(editingPayment?.paymentMethod ?: PaymentMethod.TRANSFERENCIA)
    }
    var selectedInstallment by remember(activeDebt.debt.id, editingPayment, preselectedInstallment) {
        mutableStateOf(
            editingPayment?.installmentNumber
                ?: preselectedInstallment
                ?: if (activeDebt.hasInstallments) activeDebt.nextUnpaidInstallment else null
        )
    }
    var noteText by remember(activeDebt.debt.id, editingPayment, preselectedInstallment) {
        mutableStateOf(
            editingPayment?.note ?: if (preselectedInstallment != null && activeDebt.debt.totalInstallments != null) {
                "Mensualidad $preselectedInstallment de ${activeDebt.debt.totalInstallments}"
            } else ""
        )
    }
    var amountError by remember(activeDebt.debt.id) { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }

    val effectiveRemaining = if (editingPayment != null) {
        activeDebt.remainingBalance + editingPayment.amount
    } else {
        activeDebt.remainingBalance
    }

    LiquidBottomSheetOverlay(onDismiss = onDismiss) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = when {
                    isEditing && isReceivable -> "Editar cobro"
                    isEditing -> "Editar abono"
                    isReceivable -> "Registrar cobro"
                    else -> "Registrar abono"
                },
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (isEditing && onDelete != null) {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_payment_in_sheet"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = "Eliminar abono",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }

        // Manual debt selector when paying from a person with multiple active debts
        if (hasDebtSelector) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                selectableDebts.forEach { option ->
                    val optionLabel = option.debt.title.ifBlank {
                        option.debt.institutionType?.displayName ?: "Préstamo"
                    }
                    val isSelected = option.debt.id == activeDebt.debt.id
                    GlassPillChip(
                        label = optionLabel,
                        selected = isSelected,
                        onClick = { selectedDebtId = option.debt.id },
                        icon = if (isSelected) Icons.Rounded.Check else null,
                        selectedColor = if (isReceivable) semantic.settled else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("select_debt_chip_${option.debt.id}"),
                    )
                }
            }
        }

        // Amount input
        GlassTextField(
            value = amountText,
            onValueChange = { raw ->
                val cleaned = raw.replace(",", ".")
                if (cleaned.isEmpty() || cleaned.matches(PAYMENT_DECIMAL_REGEX)) {
                    amountText = cleaned
                    amountError = null
                }
            },
            label = "Monto",
            placeholder = "0.00",
            prefixText = "$",
            suffixText = "MXN",
            isError = amountError != null,
            errorText = amountError,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            fieldModifier = Modifier.testTag("payment_amount_input"),
        )

        // Quick amount preset pills
        if (effectiveRemaining > 0.0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (activeDebt.hasInstallments && activeDebt.suggestedInstallmentAmount > 0.0) {
                    val monthly = activeDebt.suggestedInstallmentAmount
                    GlassPillChip(
                        label = "Mensualidad",
                        selected = amountText == formatPlainDecimal(monthly),
                        onClick = {
                            amountText = formatPlainDecimal(monthly)
                            amountError = null
                        },
                        selectedColor = semantic.settled,
                    )
                }
                GlassPillChip(
                    label = "Liquidar",
                    selected = amountText == formatPlainDecimal(effectiveRemaining),
                    onClick = {
                        amountText = formatPlainDecimal(effectiveRemaining)
                        amountError = null
                    },
                    selectedColor = semantic.settled,
                )
                if (effectiveRemaining >= 200.0) {
                    val half = kotlin.math.round((effectiveRemaining / 2.0) * 100.0) / 100.0
                    GlassPillChip(
                        label = "50%",
                        selected = amountText == formatPlainDecimal(half),
                        onClick = {
                            amountText = formatPlainDecimal(half)
                            amountError = null
                        },
                        selectedColor = semantic.settled,
                    )
                }
            }
        }

        // Payment date
        DatePickerField(
            label = "Fecha",
            selectedMillis = paymentDateMillis,
            onOpenPicker = { showDatePicker = true },
            testTagName = "payment_date_field",
        )

        // Payment method selector
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Método",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PaymentMethod.entries.forEach { method ->
                    val selected = selectedMethod == method
                    GlassPillChip(
                        label = method.displayName,
                        selected = selected,
                        onClick = { selectedMethod = method },
                        icon = paymentMethodIcon(method),
                        selectedColor = semantic.settled,
                        modifier = Modifier.testTag("payment_method_${method.name.lowercase()}"),
                    )
                }
            }
        }

        // Optional installment selector for MSI / parcialidades
        if (activeDebt.hasInstallments) {
            val totalMonths = activeDebt.debt.totalInstallments ?: 0
            val alreadyPaid = activeDebt.paidInstallmentNumbers - setOfNotNull(editingPayment?.installmentNumber)
            val selectableMonths = (1..totalMonths).filter { it !in alreadyPaid }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Asociar a mensualidad (opcional)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    GlassPillChip(
                        label = "Abono libre",
                        selected = selectedInstallment == null,
                        onClick = { selectedInstallment = null },
                        selectedColor = MaterialTheme.colorScheme.primary,
                    )
                    selectableMonths.take(12).forEach { monthNum ->
                        val isSelected = selectedInstallment == monthNum
                        GlassPillChip(
                            label = "Mes $monthNum",
                            selected = isSelected,
                            onClick = {
                                selectedInstallment = monthNum
                                if (noteText.isBlank() || noteText.startsWith("Mensualidad ")) {
                                    noteText = "Mensualidad $monthNum de $totalMonths"
                                }
                            },
                            icon = if (isSelected) Icons.Rounded.Check else null,
                            selectedColor = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }

        // Optional Note
        GlassTextField(
            value = noteText,
            onValueChange = { noteText = it },
            label = "Nota",
            placeholder = "",
            singleLine = false,
            minLines = 1,
            maxLines = 2,
            fieldModifier = Modifier.testTag("payment_note_input"),
        )

        Spacer(modifier = Modifier.height(2.dp))

        val saveAction: () -> Unit = {
            val parsed = amountText.toDoubleOrNull()
            if (parsed == null || parsed <= 0.0) {
                amountError = "Ingresa un monto válido mayor a $0.00"
            } else {
                val payment = PaymentEntity(
                    id = editingPayment?.id ?: 0L,
                    remoteId = editingPayment?.remoteId ?: java.util.UUID.randomUUID().toString(),
                    debtId = activeDebt.debt.id,
                    amount = parsed,
                    paymentDateMillis = paymentDateMillis,
                    paymentMethod = selectedMethod,
                    installmentNumber = selectedInstallment,
                    note = noteText.trim(),
                    createdAtMillis = editingPayment?.createdAtMillis ?: System.currentTimeMillis(),
                )
                onSave(payment)
            }
        }

        val saveLabel = if (isEditing) "Actualizar" else "Guardar"
        val saveTint = if (isReceivable) semantic.settled else MaterialTheme.colorScheme.primary

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (backdrop != null) {
                LiquidButton(
                    onClick = onDismiss,
                    backdrop = backdrop,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                ) {
                    Text(
                        text = "Cancelar",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                LiquidButton(
                    onClick = saveAction,
                    backdrop = backdrop,
                    tint = saveTint,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("save_payment_button"),
                ) {
                    Text(
                        text = saveLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                }
            } else {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                ) {
                    Text("Cancelar", fontWeight = FontWeight.Medium)
                }
                Button(
                    onClick = saveAction,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("save_payment_button"),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = saveTint,
                        contentColor = Color.White,
                    ),
                ) {
                    Text(text = saveLabel, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showDatePicker) {
        MxDatePickerDialog(
            initialMillis = paymentDateMillis,
            onDateSelected = { paymentDateMillis = it },
            onDismiss = { showDatePicker = false },
        )
    }
}

private fun formatPlainDecimal(value: Double): String {
    return if (kotlin.math.abs(value - value.toLong()) < 0.005) {
        value.toLong().toString()
    } else {
        String.format(Locale.US, "%.2f", value)
    }
}
