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
import androidx.compose.foundation.layout.imePadding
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

private val FORM_DECIMAL_REGEX = Regex("^\\d*\\.?\\d{0,2}$")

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

    var creditorName by remember(existingDebt, initialCreditorName) {
        mutableStateOf(existingDebt?.creditorName ?: initialCreditorName)
    }
    var title by remember(existingDebt) {
        mutableStateOf(existingDebt?.title ?: "")
    }
    var totalAmountText by remember(existingDebt) {
        mutableStateOf(
            existingDebt?.totalAmount?.let {
                if (kotlin.math.abs(it - it.toLong()) < 0.005) it.toLong().toString()
                else String.format(Locale.US, "%.2f", it)
            } ?: ""
        )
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
                .padding(innerPadding)
                .imePadding(),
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
                // Card 1: Datos principales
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

                        // Creditor name (generalized)
                        GlassTextField(
                            value = creditorName,
                            onValueChange = {
                                creditorName = it
                                creditorError = null
                            },
                            label = if (isReceivable) "¿Quién te debe? *" else "Nombre *",
                            placeholder = "Ej. Carlos, Mamá, Ana...",
                            isError = creditorError != null,
                            errorText = creditorError,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                            fieldModifier = Modifier.testTag("creditor_name_input"),
                        )

                        // Smart live autocomplete across all registered accounts + Contact picker
                        val allKnownNames = remember(knownPeopleNames, knownInstitutionNames) {
                            (knownPeopleNames + knownInstitutionNames)
                                .distinctBy { it.lowercase() }
                                .sortedBy { it.lowercase() }
                        }
                        val matchingNames = remember(allKnownNames, creditorName) {
                            val query = creditorName.trim().lowercase()
                            allKnownNames.filter { name ->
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
                            matchingNames.forEach { name ->
                                GlassPillChip(
                                    label = name,
                                    selected = false,
                                    icon = Icons.Rounded.Person,
                                    onClick = {
                                        creditorName = name
                                        creditorError = null
                                    },
                                    selectedColor = semantic.person,
                                )
                            }
                        }

                        // Concept / Motivo
                        GlassTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = "Motivo o concepto",
                            placeholder = "Ej. Préstamo, refrigerador...",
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
                            label = "Fecha",
                            selectedMillis = startDateMillis,
                            onOpenPicker = { showStartDatePicker = true },
                            testTagName = "start_date_field",
                        )

                        DatePickerField(
                            label = "Fecha límite (opcional)",
                            selectedMillis = dueDateMillis,
                            onOpenPicker = { showDueDatePicker = true },
                            onClear = { dueDateMillis = null },
                            placeholder = "Sin fecha límite definida",
                            testTagName = "due_date_field",
                        )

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

                    var valid = true
                    if (trimmedName.isBlank()) {
                        creditorError = if (isReceivable) "Ingresa el nombre de quien te debe" else "Ingresa el nombre"
                        valid = false
                    }
                    if (amount == null || amount <= 0.0) {
                        amountError = "Ingresa un monto válido mayor a $0.00"
                        valid = false
                    }
                    if (valid) {
                        val entity = DebtEntity(
                            id = existingDebt?.id ?: 0L,
                            remoteId = existingDebt?.remoteId ?: java.util.UUID.randomUUID().toString(),
                            direction = direction,
                            category = DebtCategory.PERSONA,
                            creditorName = trimmedName,
                            title = title.trim(),
                            institutionType = null,
                            totalAmount = amount!!,
                            interestRate = null,
                            totalInstallments = null,
                            cutOffDay = null,
                            paymentDueDay = null,
                            startDateMillis = startDateMillis,
                            dueDateMillis = dueDateMillis,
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
