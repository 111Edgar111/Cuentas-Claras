package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.DebtCategory
import com.example.data.local.DebtDirection
import com.example.data.local.DebtEntity
import com.example.data.local.InstitutionDebtType
import com.example.ui.components.DatePickerField
import com.example.ui.components.LiquidGlassBackdrop
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.LocalLiquidBackdrop
import com.example.ui.components.MxDatePickerDialog
import com.example.ui.components.liquid.LiquidButton
import com.example.ui.theme.debtColors
import java.util.Locale

private val INSTITUTION_SUGGESTIONS = listOf(
    "BBVA",
    "Banamex",
    "Nu",
    "Santander",
    "Liverpool",
    "Banorte",
    "Mercado Crédito",
)

private val INSTALLMENT_PRESETS = listOf(3, 6, 9, 12, 18, 24)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DebtFormScreen(
    existingDebt: DebtEntity?,
    initialDirection: DebtDirection = DebtDirection.YO_DEBO,
    onBack: () -> Unit,
    onSave: (DebtEntity) -> Unit,
) {
    val isEditing = existingDebt != null
    val semantic = MaterialTheme.debtColors

    var direction by remember(existingDebt, initialDirection) {
        mutableStateOf(existingDebt?.direction ?: initialDirection)
    }
    val isReceivable = direction == DebtDirection.ME_DEBEN

    var category by remember(existingDebt) {
        mutableStateOf(existingDebt?.category ?: DebtCategory.PERSONA)
    }
    var creditorName by remember(existingDebt) {
        mutableStateOf(existingDebt?.creditorName ?: "")
    }
    var title by remember(existingDebt) {
        mutableStateOf(existingDebt?.title ?: "")
    }
    var institutionType by remember(existingDebt) {
        mutableStateOf(existingDebt?.institutionType ?: InstitutionDebtType.MSI)
    }
    var totalAmountText by remember(existingDebt) {
        mutableStateOf(
            existingDebt?.totalAmount?.let {
                if (kotlin.math.abs(it - it.toLong()) < 0.005) it.toLong().toString()
                else String.format(Locale.US, "%.2f", it)
            } ?: ""
        )
    }
    var interestRateText by remember(existingDebt) {
        mutableStateOf(existingDebt?.interestRate?.toString() ?: "")
    }
    var totalInstallmentsText by remember(existingDebt) {
        mutableStateOf(existingDebt?.totalInstallments?.toString() ?: "")
    }
    var cutOffDayText by remember(existingDebt) {
        mutableStateOf(existingDebt?.cutOffDay?.toString() ?: "")
    }
    var paymentDueDayText by remember(existingDebt) {
        mutableStateOf(existingDebt?.paymentDueDay?.toString() ?: "")
    }
    var startDateMillis by remember(existingDebt) {
        mutableLongStateOf(existingDebt?.startDateMillis ?: System.currentTimeMillis())
    }
    var dueDateMillis by remember(existingDebt) {
        mutableStateOf(existingDebt?.dueDateMillis)
    }
    var notes by remember(existingDebt) {
        mutableStateOf(existingDebt?.notes ?: "")
    }

    var creditorError by remember { mutableStateOf<String?>(null) }
    var amountError by remember { mutableStateOf<String?>(null) }
    var dayError by remember { mutableStateOf<String?>(null) }

    var showStartDatePicker by remember { mutableStateOf(false) }
    var showDueDatePicker by remember { mutableStateOf(false) }

    val backdrop = LocalLiquidBackdrop.current
    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                ),
                navigationIcon = {
                    if (backdrop != null) {
                        LiquidButton(
                            onClick = onBack,
                            backdrop = backdrop,
                            modifier = Modifier
                                .padding(start = 12.dp, end = 8.dp)
                                .testTag("form_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Regresar",
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    } else {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("form_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Regresar",
                            )
                        }
                    }
                },
                title = {
                    Text(
                        text = when {
                            isEditing && isReceivable -> "Editar cuenta por cobrar"
                            isEditing -> "Editar deuda"
                            isReceivable -> "Nuevo préstamo (Me deben)"
                            else -> "Nueva deuda"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Direction selector: Yo debo vs Me deben
                Text(
                    text = "¿Qué tipo de cuenta es?",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    DebtDirection.entries.forEachIndexed { index, option ->
                        val selected = direction == option
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = DebtDirection.entries.size,
                            ),
                            selected = selected,
                            onClick = { direction = option },
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = if (option == DebtDirection.ME_DEBEN) {
                                    semantic.settledContainer
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer
                                },
                                activeContentColor = if (option == DebtDirection.ME_DEBEN) {
                                    semantic.onSettledContainer
                                } else {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                },
                            ),
                            modifier = Modifier.testTag("form_direction_${option.name.lowercase()}"),
                            label = { Text(option.displayName) },
                        )
                    }
                }

                // Category Tab Selector: Persona vs Institución
                Text(
                    text = if (isReceivable) "¿Quién te debe?" else "Tipo de acreedor",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    DebtCategory.entries.forEachIndexed { index, option ->
                        val selected = category == option
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = DebtCategory.entries.size,
                            ),
                            selected = selected,
                            onClick = { category = option },
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = if (option == DebtCategory.PERSONA) {
                                    semantic.personContainer
                                } else {
                                    semantic.institutionContainer
                                },
                                activeContentColor = if (option == DebtCategory.PERSONA) {
                                    semantic.onPersonContainer
                                } else {
                                    semantic.onInstitutionContainer
                                },
                            ),
                            icon = {
                                Icon(
                                    imageVector = if (option == DebtCategory.PERSONA) {
                                        Icons.Rounded.Person
                                    } else {
                                        Icons.Rounded.AccountBalance
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            modifier = Modifier.testTag("category_tab_${option.name.lowercase()}"),
                            label = { Text(option.displayName) },
                        )
                    }
                }

                // Creditor name
                OutlinedTextField(
                    value = creditorName,
                    onValueChange = {
                        creditorName = it
                        creditorError = null
                    },
                    label = {
                        Text(
                            when {
                                isReceivable && category == DebtCategory.PERSONA -> "Nombre de quien te debe *"
                                isReceivable -> "Empresa o institución que te debe *"
                                category == DebtCategory.PERSONA -> "Nombre de la persona *"
                                else -> "Nombre de la institución *"
                            }
                        )
                    },
                    placeholder = {
                        Text(
                            if (category == DebtCategory.PERSONA) "Ej. Carlos Mendoza, Mamá, Ana..."
                            else "Ej. BBVA, Liverpool, Nu, Santander..."
                        )
                    },
                    isError = creditorError != null,
                    supportingText = creditorError?.let { msg -> { Text(msg) } },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("creditor_name_input"),
                )

                // Quick suggestions for Mexican institutions
                if (category == DebtCategory.INSTITUCION && creditorName.isBlank()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        INSTITUTION_SUGGESTIONS.forEach { bank ->
                            AssistChip(
                                onClick = {
                                    creditorName = bank
                                    creditorError = null
                                },
                                label = { Text(bank) },
                            )
                        }
                    }
                }

                // Institution debt type selector
                if (category == DebtCategory.INSTITUCION) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Tipo de deuda institucional",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            InstitutionDebtType.entries.forEach { type ->
                                val selected = institutionType == type
                                FilterChip(
                                    selected = selected,
                                    onClick = { institutionType = type },
                                    leadingIcon = if (selected) {
                                        {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    } else null,
                                    label = { Text(type.displayName) },
                                )
                            }
                        }
                    }
                }

                // Concept / Motivo
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = {
                        Text(
                            if (category == DebtCategory.PERSONA) "Motivo o concepto"
                            else "Descripción o compra"
                        )
                    },
                    placeholder = {
                        Text(
                            if (category == DebtCategory.PERSONA) "Ej. Préstamo mudanza, reparación coche..."
                            else "Ej. Laptop 12 MSI, saldo tarjeta oro..."
                        )
                    },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("debt_title_input"),
                )

                // Total amount (MXN)
                OutlinedTextField(
                    value = totalAmountText,
                    onValueChange = { raw ->
                        val cleaned = raw.replace(",", ".")
                        if (cleaned.isEmpty() || cleaned.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                            totalAmountText = cleaned
                            amountError = null
                        }
                    },
                    label = { Text("Monto total (MXN) *") },
                    prefix = { Text("$ ") },
                    suffix = { Text("MXN") },
                    isError = amountError != null,
                    supportingText = amountError?.let { msg -> { Text(msg) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("debt_amount_input"),
                )

                // Institution-specific fields: Installments, Interest Rate, Cut-off & Due Days
                if (category == DebtCategory.INSTITUCION) {
                    // Parcialidades / MSI
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Parcialidades / Meses (opcional)",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            FilterChip(
                                selected = totalInstallmentsText.isBlank(),
                                onClick = { totalInstallmentsText = "" },
                                label = { Text("Sin meses") },
                            )
                            INSTALLMENT_PRESETS.forEach { months ->
                                FilterChip(
                                    selected = totalInstallmentsText == months.toString(),
                                    onClick = { totalInstallmentsText = months.toString() },
                                    label = { Text("$months meses") },
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedTextField(
                                value = totalInstallmentsText,
                                onValueChange = { raw ->
                                    if (raw.isEmpty() || raw.matches(Regex("^\\d{1,3}$"))) {
                                        totalInstallmentsText = raw
                                    }
                                },
                                label = { Text("Núm. parcialidades") },
                                placeholder = { Text("Ej. 12") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = interestRateText,
                                onValueChange = { raw ->
                                    val cleaned = raw.replace(",", ".")
                                    if (cleaned.isEmpty() || cleaned.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                                        interestRateText = cleaned
                                    }
                                },
                                label = { Text("Tasa anual %") },
                                placeholder = { Text("Opcional") },
                                suffix = { Text("%") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    // Cut-off day & Monthly payment due day
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedTextField(
                            value = cutOffDayText,
                            onValueChange = { raw ->
                                if (raw.isEmpty() || raw.matches(Regex("^\\d{1,2}$"))) {
                                    cutOffDayText = raw
                                    dayError = null
                                }
                            },
                            label = { Text("Día de corte") },
                            placeholder = { Text("1 - 31") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("cutoff_day_input"),
                        )
                        OutlinedTextField(
                            value = paymentDueDayText,
                            onValueChange = { raw ->
                                if (raw.isEmpty() || raw.matches(Regex("^\\d{1,2}$"))) {
                                    paymentDueDayText = raw
                                    dayError = null
                                }
                            },
                            label = { Text("Día límite pago") },
                            placeholder = { Text("1 - 31") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("payment_due_day_input"),
                        )
                    }
                    if (dayError != null) {
                        Text(
                            text = dayError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }

                // Loan / Start Date
                DatePickerField(
                    label = if (category == DebtCategory.PERSONA) "Fecha del préstamo" else "Fecha de inicio / compra",
                    selectedMillis = startDateMillis,
                    onOpenPicker = { showStartDatePicker = true },
                    testTagName = "start_date_field",
                )

                // Agreed Due Date (especially for Personas, optional for Institutions too)
                if (category == DebtCategory.PERSONA) {
                    DatePickerField(
                        label = "Fecha límite acordada (opcional)",
                        selectedMillis = dueDateMillis,
                        onOpenPicker = { showDueDatePicker = true },
                        onClear = { dueDateMillis = null },
                        placeholder = "Sin fecha límite definida",
                        testTagName = "due_date_field",
                    )
                }

                // Notes
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notas adicionales (opcional)") },
                    placeholder = { Text("Ej. Cuenta CLABE, condiciones acordadas, folio...") },
                    minLines = 2,
                    maxLines = 4,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("debt_notes_input"),
                )

                Spacer(modifier = Modifier.height(6.dp))

                Button(
                    onClick = {
                        val trimmedName = creditorName.trim()
                        val amount = totalAmountText.toDoubleOrNull()
                        val cutDay = cutOffDayText.toIntOrNull()
                        val dueDay = paymentDueDayText.toIntOrNull()

                        var valid = true
                        if (trimmedName.isBlank()) {
                            creditorError = if (isReceivable) "Ingresa el nombre de quien te debe" else "Ingresa el nombre del acreedor"
                            valid = false
                        }
                        if (amount == null || amount <= 0.0) {
                            amountError = "Ingresa un monto válido mayor a $0.00"
                            valid = false
                        }
                        if (category == DebtCategory.INSTITUCION) {
                            if ((cutDay != null && cutDay !in 1..31) || (dueDay != null && dueDay !in 1..31)) {
                                dayError = "Los días de corte y límite de pago deben estar entre 1 y 31"
                                valid = false
                            }
                        }
                        if (!valid) return@Button

                        val entity = DebtEntity(
                            id = existingDebt?.id ?: 0L,
                            remoteId = existingDebt?.remoteId ?: java.util.UUID.randomUUID().toString(),
                            direction = direction,
                            category = category,
                            creditorName = trimmedName,
                            title = title.trim(),
                            institutionType = if (category == DebtCategory.INSTITUCION) institutionType else null,
                            totalAmount = amount!!,
                            interestRate = if (category == DebtCategory.INSTITUCION) interestRateText.toDoubleOrNull() else null,
                            totalInstallments = if (category == DebtCategory.INSTITUCION) {
                                totalInstallmentsText.toIntOrNull()?.takeIf { it > 1 }
                            } else null,
                            cutOffDay = if (category == DebtCategory.INSTITUCION) cutDay else null,
                            paymentDueDay = if (category == DebtCategory.INSTITUCION) dueDay else null,
                            startDateMillis = startDateMillis,
                            dueDateMillis = if (category == DebtCategory.PERSONA) dueDateMillis else null,
                            notes = notes.trim(),
                            createdAtMillis = existingDebt?.createdAtMillis ?: System.currentTimeMillis(),
                        )
                        onSave(entity)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("save_debt_button"),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Text(
                        text = when {
                            isEditing -> "Guardar cambios"
                            isReceivable -> "Guardar cuenta por cobrar"
                            else -> "Guardar deuda"
                        },
                        style = MaterialTheme.typography.titleMedium,
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showStartDatePicker) {
        MxDatePickerDialog(
            initialMillis = startDateMillis,
            onDateSelected = { startDateMillis = it },
            onDismiss = { showStartDatePicker = false },
        )
    }

    if (showDueDatePicker) {
        MxDatePickerDialog(
            initialMillis = dueDateMillis ?: System.currentTimeMillis(),
            onDateSelected = { dueDateMillis = it },
            onDismiss = { showDueDatePicker = false },
        )
    }
}
