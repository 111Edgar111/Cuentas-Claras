package com.example.ui.screens

import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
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
import com.example.ui.components.GlassPillChip
import com.example.ui.components.GlassTextField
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
private val FORM_DECIMAL_REGEX = Regex("^\\d*\\.?\\d{0,2}$")
private val FORM_DIGITS_3_REGEX = Regex("^\\d{1,3}$")
private val FORM_DIGITS_2_REGEX = Regex("^\\d{1,2}$")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebtFormScreen(
    existingDebt: DebtEntity?,
    initialDirection: DebtDirection = DebtDirection.YO_DEBO,
    initialCategory: DebtCategory = DebtCategory.PERSONA,
    initialCreditorName: String = "",
    knownPeopleNames: List<String> = emptyList(),
    knownInstitutionNames: List<String> = emptyList(),
    onBack: () -> Unit,
    onSave: (DebtEntity) -> Unit,
) {
    val isEditing = existingDebt != null
    val semantic = MaterialTheme.debtColors
    val context = LocalContext.current

    var direction by remember(existingDebt, initialDirection) {
        mutableStateOf(existingDebt?.direction ?: initialDirection)
    }
    val isReceivable = direction == DebtDirection.ME_DEBEN

    var category by remember(existingDebt, initialCategory) {
        mutableStateOf(existingDebt?.category ?: initialCategory)
    }
    var creditorName by remember(existingDebt, initialCreditorName) {
        mutableStateOf(existingDebt?.creditorName ?: initialCreditorName)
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

    // Privacy-friendly Android contact picker (no READ_CONTACTS permission required)
    val contactPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickContact(),
    ) { contactUri ->
        if (contactUri != null) {
            runCatching {
                context.contentResolver.query(
                    contactUri,
                    arrayOf(ContactsContract.Contacts.DISPLAY_NAME),
                    null,
                    null,
                    null,
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val pickedName = cursor.getString(0)?.trim().orEmpty()
                        if (pickedName.isNotBlank()) {
                            creditorName = pickedName
                            creditorError = null
                        }
                    }
                }
            }
        }
    }

    val backdrop = LocalLiquidBackdrop.current
    Scaffold(
        contentWindowInsets = WindowInsets.systemBars,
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
                            isReceivable -> "Nuevo cobro"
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
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Card 1: Tipo de cuenta y acreedor
                LiquidGlassSurface(
                    shape = RoundedCornerShape(24.dp),
                    elevation = 5.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "¿Qué tipo de cuenta es?",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 4.dp),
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
                                            inactiveContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                                        ),
                                        modifier = Modifier.testTag("form_direction_${option.name.lowercase()}"),
                                        label = { Text(option.displayName, maxLines = 1) },
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = if (isReceivable) "¿Quién te debe?" else "Tipo de acreedor",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 4.dp),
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
                                            inactiveContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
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
                                        label = { Text(option.displayName, maxLines = 1) },
                                    )
                                }
                            }
                        }
                    }
                }

                // Card 2: Datos principales
                LiquidGlassSurface(
                    shape = RoundedCornerShape(24.dp),
                    elevation = 5.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "Detalles de la cuenta",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )

                        // Creditor name
                        GlassTextField(
                            value = creditorName,
                            onValueChange = {
                                creditorName = it
                                creditorError = null
                            },
                            label = when {
                                isReceivable && category == DebtCategory.PERSONA -> "Nombre de quien te debe *"
                                isReceivable -> "Empresa o institución *"
                                category == DebtCategory.PERSONA -> "Nombre de la persona *"
                                else -> "Nombre de la institución *"
                            },
                            placeholder = if (category == DebtCategory.PERSONA) {
                                "Ej. Carlos Mendoza, Mamá, Ana..."
                            } else {
                                "Ej. BBVA, Liverpool, Nu, Santander..."
                            },
                            isError = creditorError != null,
                            errorText = creditorError,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                            fieldModifier = Modifier.testTag("creditor_name_input"),
                        )

                        // Quick suggestions: smart live autocomplete for existing people + Contact picker
                        if (category == DebtCategory.PERSONA) {
                            val matchingPeople = remember(knownPeopleNames, creditorName) {
                                val query = creditorName.trim().lowercase()
                                knownPeopleNames.filter { name ->
                                    val lower = name.lowercase()
                                    lower != query && (query.isBlank() || lower.contains(query))
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                GlassPillChip(
                                    label = "Contactos",
                                    selected = false,
                                    icon = Icons.Rounded.Contacts,
                                    onClick = { contactPickerLauncher.launch(null) },
                                    selectedColor = semantic.person,
                                )
                                matchingPeople.forEach { person ->
                                    GlassPillChip(
                                        label = person,
                                        selected = false,
                                        icon = Icons.Rounded.Person,
                                        onClick = {
                                            creditorName = person
                                            creditorError = null
                                        },
                                        selectedColor = semantic.person,
                                    )
                                }
                            }
                        }

                        // Quick suggestions for Mexican institutions (registered + presets)
                        if (category == DebtCategory.INSTITUCION) {
                            val institutionOptions = remember(knownInstitutionNames, creditorName) {
                                val query = creditorName.trim().lowercase()
                                (knownInstitutionNames + INSTITUTION_SUGGESTIONS)
                                    .distinctBy { it.lowercase() }
                                    .filter { name ->
                                        val lower = name.lowercase()
                                        lower != query && (query.isBlank() || lower.contains(query))
                                    }
                            }
                            if (institutionOptions.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    institutionOptions.forEach { bank ->
                                        GlassPillChip(
                                            label = bank,
                                            selected = false,
                                            onClick = {
                                                creditorName = bank
                                                creditorError = null
                                            },
                                            selectedColor = semantic.institution,
                                        )
                                    }
                                }
                            }
                        }

                        // Institution debt type selector
                        if (category == DebtCategory.INSTITUCION) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Tipo de deuda institucional",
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
                                    InstitutionDebtType.entries.forEach { type ->
                                        val selected = institutionType == type
                                        GlassPillChip(
                                            label = type.displayName,
                                            selected = selected,
                                            onClick = { institutionType = type },
                                            icon = if (selected) Icons.Rounded.Check else null,
                                            selectedColor = semantic.institution,
                                        )
                                    }
                                }
                            }
                        }

                        // Concept / Motivo
                        GlassTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = if (category == DebtCategory.PERSONA) "Motivo o concepto" else "Descripción o compra",
                            placeholder = if (category == DebtCategory.PERSONA) {
                                "Ej. Préstamo mudanza, refrigerador..."
                            } else {
                                "Ej. Laptop 12 MSI, saldo tarjeta..."
                            },
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                            fieldModifier = Modifier.testTag("debt_title_input"),
                        )

                        // Total amount (MXN)
                        GlassTextField(
                            value = totalAmountText,
                            onValueChange = { raw ->
                                val cleaned = raw.replace(",", ".")
                                if (cleaned.isEmpty() || cleaned.matches(FORM_DECIMAL_REGEX)) {
                                    totalAmountText = cleaned
                                    amountError = null
                                }
                            },
                            label = "Monto total (MXN) *",
                            placeholder = "0.00",
                            prefixText = "$",
                            suffixText = "MXN",
                            isError = amountError != null,
                            errorText = amountError,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            fieldModifier = Modifier.testTag("debt_amount_input"),
                        )

                        // Institution-specific fields
                        if (category == DebtCategory.INSTITUCION) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Parcialidades / Meses (opcional)",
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
                                        label = "Sin meses",
                                        selected = totalInstallmentsText.isBlank(),
                                        onClick = { totalInstallmentsText = "" },
                                        selectedColor = semantic.institution,
                                    )
                                    INSTALLMENT_PRESETS.forEach { months ->
                                        GlassPillChip(
                                            label = "$months meses",
                                            selected = totalInstallmentsText == months.toString(),
                                            onClick = { totalInstallmentsText = months.toString() },
                                            selectedColor = semantic.institution,
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    GlassTextField(
                                        value = totalInstallmentsText,
                                        onValueChange = { raw ->
                                            if (raw.isEmpty() || raw.matches(FORM_DIGITS_3_REGEX)) {
                                                totalInstallmentsText = raw
                                            }
                                        },
                                        label = "Parcialidades",
                                        placeholder = "Ej. 12",
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f),
                                    )
                                    GlassTextField(
                                        value = interestRateText,
                                        onValueChange = { raw ->
                                            val cleaned = raw.replace(",", ".")
                                            if (cleaned.isEmpty() || cleaned.matches(FORM_DECIMAL_REGEX)) {
                                                interestRateText = cleaned
                                            }
                                        },
                                        label = "Tasa anual",
                                        placeholder = "Opcional",
                                        suffixText = "%",
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                GlassTextField(
                                    value = cutOffDayText,
                                    onValueChange = { raw ->
                                        if (raw.isEmpty() || raw.matches(FORM_DIGITS_2_REGEX)) {
                                            cutOffDayText = raw
                                            dayError = null
                                        }
                                    },
                                    label = "Día de corte",
                                    placeholder = "1 - 31",
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f),
                                    fieldModifier = Modifier.testTag("cutoff_day_input"),
                                )
                                GlassTextField(
                                    value = paymentDueDayText,
                                    onValueChange = { raw ->
                                        if (raw.isEmpty() || raw.matches(FORM_DIGITS_2_REGEX)) {
                                            paymentDueDayText = raw
                                            dayError = null
                                        }
                                    },
                                    label = "Día límite",
                                    placeholder = "1 - 31",
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f),
                                    fieldModifier = Modifier.testTag("payment_due_day_input"),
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
                    }
                }

                // Card 3: Fechas y notas
                LiquidGlassSurface(
                    shape = RoundedCornerShape(24.dp),
                    elevation = 5.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "Fechas y notas",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )

                        DatePickerField(
                            label = if (category == DebtCategory.PERSONA) "Fecha del préstamo" else "Fecha de inicio / compra",
                            selectedMillis = startDateMillis,
                            onOpenPicker = { showStartDatePicker = true },
                            testTagName = "start_date_field",
                        )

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

                        GlassTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = "Notas adicionales (opcional)",
                            placeholder = "Ej. Cuenta CLABE, condiciones acordadas...",
                            singleLine = false,
                            minLines = 2,
                            maxLines = 4,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                            fieldModifier = Modifier.testTag("debt_notes_input"),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                val saveAction: () -> Unit = {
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
                    if (valid) {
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
                    }
                }

                val saveLabel = when {
                    isEditing -> "Guardar cambios"
                    isReceivable -> "Guardar cobro"
                    else -> "Guardar deuda"
                }

                if (backdrop != null) {
                    LiquidButton(
                        onClick = saveAction,
                        backdrop = backdrop,
                        tint = if (isReceivable) semantic.settled else MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("save_debt_button"),
                    ) {
                        Text(
                            text = saveLabel,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                    }
                } else {
                    Button(
                        onClick = saveAction,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("save_debt_button"),
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Text(
                            text = saveLabel,
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
                Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.ime))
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
