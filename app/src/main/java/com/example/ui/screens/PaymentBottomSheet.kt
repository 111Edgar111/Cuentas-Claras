package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.DebtDirection
import com.example.data.local.DebtWithPayments
import com.example.data.local.PaymentEntity
import com.example.data.local.PaymentMethod
import com.example.ui.components.DatePickerField
import com.example.ui.components.MxDatePickerDialog
import com.example.ui.components.paymentMethodIcon
import com.example.util.Formatters
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PaymentBottomSheet(
    debtWithPayments: DebtWithPayments,
    editingPayment: PaymentEntity?,
    preselectedInstallment: Int?,
    onDismiss: () -> Unit,
    onSave: (PaymentEntity) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isEditing = editingPayment != null
    val isReceivable = debtWithPayments.debt.direction == DebtDirection.ME_DEBEN

    val initialAmount = when {
        editingPayment != null -> formatPlainDecimal(editingPayment.amount)
        preselectedInstallment != null -> formatPlainDecimal(debtWithPayments.suggestedInstallmentAmount)
        debtWithPayments.hasInstallments && debtWithPayments.suggestedInstallmentAmount > 0 ->
            formatPlainDecimal(debtWithPayments.suggestedInstallmentAmount)
        else -> ""
    }

    var amountText by remember(editingPayment, preselectedInstallment) { mutableStateOf(initialAmount) }
    var paymentDateMillis by remember(editingPayment) {
        mutableLongStateOf(editingPayment?.paymentDateMillis ?: System.currentTimeMillis())
    }
    var selectedMethod by remember(editingPayment) {
        mutableStateOf(editingPayment?.paymentMethod ?: PaymentMethod.TRANSFERENCIA)
    }
    var selectedInstallment by remember(editingPayment, preselectedInstallment) {
        mutableStateOf(
            editingPayment?.installmentNumber
                ?: preselectedInstallment
                ?: if (debtWithPayments.hasInstallments) debtWithPayments.nextUnpaidInstallment else null
        )
    }
    var noteText by remember(editingPayment, preselectedInstallment) {
        mutableStateOf(
            editingPayment?.note ?: if (preselectedInstallment != null && debtWithPayments.debt.totalInstallments != null) {
                "Mensualidad $preselectedInstallment de ${debtWithPayments.debt.totalInstallments}"
            } else ""
        )
    }
    var amountError by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }

    // Available balance ceiling for preset suggestions
    val effectiveRemaining = if (editingPayment != null) {
        debtWithPayments.remainingBalance + editingPayment.amount
    } else {
        debtWithPayments.remainingBalance
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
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

            Text(
                text = "${debtWithPayments.debt.creditorName} · ${if (isReceivable) "Por cobrar" else "Saldo pendiente"}: ${Formatters.formatMxn(debtWithPayments.remainingBalance)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            // Amount input
            OutlinedTextField(
                value = amountText,
                onValueChange = { raw ->
                    val cleaned = raw.replace(",", ".")
                    if (cleaned.isEmpty() || cleaned.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                        amountText = cleaned
                        amountError = null
                    }
                },
                label = { Text(if (isReceivable) "Monto cobrado (MXN)" else "Monto abonado (MXN)") },
                prefix = { Text("$ ") },
                isError = amountError != null,
                supportingText = amountError?.let { msg -> { Text(msg) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("payment_amount_input"),
            )

            // Quick amount preset chips
            if (effectiveRemaining > 0.0) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (debtWithPayments.hasInstallments && debtWithPayments.suggestedInstallmentAmount > 0.0) {
                        val monthly = debtWithPayments.suggestedInstallmentAmount
                        AssistChip(
                            onClick = {
                                amountText = formatPlainDecimal(monthly)
                                amountError = null
                            },
                            label = { Text("Mensualidad (${Formatters.formatMxnCompact(monthly)})") },
                        )
                    }
                    AssistChip(
                        onClick = {
                            amountText = formatPlainDecimal(effectiveRemaining)
                            amountError = null
                        },
                        label = { Text("Liquidar (${Formatters.formatMxnCompact(effectiveRemaining)})") },
                    )
                    if (effectiveRemaining >= 200.0) {
                        val half = kotlin.math.round((effectiveRemaining / 2.0) * 100.0) / 100.0
                        AssistChip(
                            onClick = {
                                amountText = formatPlainDecimal(half)
                                amountError = null
                            },
                            label = { Text("50% (${Formatters.formatMxnCompact(half)})") },
                        )
                    }
                }
            }

            // Payment date
            DatePickerField(
                label = "Fecha del pago",
                selectedMillis = paymentDateMillis,
                onOpenPicker = { showDatePicker = true },
                testTagName = "payment_date_field",
            )

            // Payment method selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Método de pago",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PaymentMethod.entries.forEach { method ->
                        val selected = selectedMethod == method
                        FilterChip(
                            selected = selected,
                            onClick = { selectedMethod = method },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("payment_method_${method.name.lowercase()}"),
                            leadingIcon = {
                                Icon(
                                    imageVector = paymentMethodIcon(method),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            label = {
                                Text(
                                    text = method.displayName,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                )
                            },
                        )
                    }
                }
            }

            // Optional installment selector for MSI / parcialidades
            if (debtWithPayments.hasInstallments) {
                val totalMonths = debtWithPayments.debt.totalInstallments ?: 0
                val alreadyPaid = debtWithPayments.paidInstallmentNumbers - setOfNotNull(editingPayment?.installmentNumber)
                val selectableMonths = (1..totalMonths).filter { it !in alreadyPaid }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Asociar a mensualidad (opcional)",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FilterChip(
                            selected = selectedInstallment == null,
                            onClick = { selectedInstallment = null },
                            label = { Text("Abono libre") },
                        )
                        selectableMonths.take(12).forEach { monthNum ->
                            val isSelected = selectedInstallment == monthNum
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedInstallment = monthNum
                                    if (noteText.isBlank() || noteText.startsWith("Mensualidad ")) {
                                        noteText = "Mensualidad $monthNum de $totalMonths"
                                    }
                                },
                                leadingIcon = if (isSelected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp),
                                        )
                                    }
                                } else null,
                                label = { Text("Mes $monthNum") },
                            )
                        }
                    }
                }
            }

            // Optional Note
            OutlinedTextField(
                value = noteText,
                onValueChange = { noteText = it },
                label = { Text("Nota opcional") },
                placeholder = { Text("Ej. Transferencia SPEI, pago quincenal...") },
                maxLines = 2,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("payment_note_input"),
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text("Cancelar")
                }
                Button(
                    onClick = {
                        val parsed = amountText.toDoubleOrNull()
                        if (parsed == null || parsed <= 0.0) {
                            amountError = "Ingresa un monto válido mayor a $0.00"
                            return@Button
                        }
                        val payment = PaymentEntity(
                            id = editingPayment?.id ?: 0L,
                            remoteId = editingPayment?.remoteId ?: java.util.UUID.randomUUID().toString(),
                            debtId = debtWithPayments.debt.id,
                            amount = parsed,
                            paymentDateMillis = paymentDateMillis,
                            paymentMethod = selectedMethod,
                            installmentNumber = selectedInstallment,
                            note = noteText.trim(),
                            createdAtMillis = editingPayment?.createdAtMillis ?: System.currentTimeMillis(),
                        )
                        onSave(payment)
                    },
                    modifier = Modifier
                        .weight(1.4f)
                        .height(50.dp)
                        .testTag("save_payment_button"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text(if (isEditing) "Actualizar abono" else "Guardar abono")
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
