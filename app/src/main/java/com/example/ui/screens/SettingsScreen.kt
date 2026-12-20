package com.example.ui.screens
import com.example.ui.icons.SfIcons

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.overscroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.backup.ParsedBackup
import com.example.data.local.AppThemeMode
import com.example.data.remote.AuthResult
import com.example.data.sync.CloudSyncStatus
import com.example.data.sync.CloudSyncSummary
import com.example.data.sync.SyncReport
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.update.AppUpdateChecker
import com.example.ui.components.BitChordAccountCard
import com.example.ui.components.BitChordFloatingTopChrome
import com.example.ui.components.BitChordFullWidthDivider
import com.example.ui.components.BitChordPageTitle
import com.example.ui.components.BitChordRowDivider
import com.example.ui.components.BitChordSettingsGroup
import com.example.ui.components.BitChordSettingsRow
import com.example.ui.components.BitChordTopCircleButton
import com.example.ui.components.IosSwitch
import com.example.ui.components.PillSegmentedControl
import com.example.ui.components.TopBarContentGap
import com.example.ui.components.topBarTotalHeight
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import com.example.ui.components.backdrop.backdrops.layerBackdrop
import com.example.ui.components.backdrop.backdrops.rememberLayerBackdrop
import com.example.ui.components.LiquidGlassBackdrop
import com.example.ui.components.LiquidAlertDialog
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.LocalLiquidBackdrop
import com.example.ui.theme.debtColors
import com.example.util.Formatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun SettingsScreen(
    themeMode: AppThemeMode,
    userDisplayName: String?,
    userEmail: String?,
    userAvatarUrl: String? = null,
    totalDebts: Int,
    totalPayments: Int,
    cloudSync: CloudSyncSummary,
    onBack: () -> Unit,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onToggleAutoSync: (Boolean) -> Unit,
    onSignInSupabase: (String, String, (AuthResult) -> Unit) -> Unit,
    onSignUpSupabase: (String, String, (AuthResult) -> Unit) -> Unit,
    onSignOutSupabase: (() -> Unit) -> Unit,
    onSyncNow: ((Result<SyncReport>) -> Unit) -> Unit,
    onExportJson: suspend () -> String,
    onParseJson: (String) -> Result<ParsedBackup>,
    onRestoreBackup: (ParsedBackup, Boolean, () -> Unit) -> Unit,
    onLoadSamples: (() -> Unit) -> Unit,
    onClearAllData: (() -> Unit) -> Unit,
    onOpenUpdateDialog: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val semantic = MaterialTheme.debtColors

    var pendingImport by remember { mutableStateOf<ParsedBackup?>(null) }
    var showClearAllDialog by remember { mutableStateOf(false) }
    var showAuthDialog by remember { mutableStateOf(false) }
    var isCheckingUpdate by remember { mutableStateOf(false) }
    val availableUpdate by AppUpdateChecker.available.collectAsStateWithLifecycle()
    val downloadState by AppUpdateChecker.download.collectAsStateWithLifecycle()

    // SAF JSON Export Launcher (Zero storage permissions required)
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val json = onExportJson()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                        out.flush()
                    } ?: error("No se pudo abrir el archivo de destino.")
                }
            }.onSuccess {
                snackbarHostState.showSnackbar("Respaldo JSON exportado correctamente.")
            }.onFailure { err ->
                snackbarHostState.showSnackbar(
                    "Error al exportar: ${err.localizedMessage ?: "intenta de nuevo"}"
                )
            }
        }
    }

    // SAF JSON Import Launcher (Zero storage permissions required)
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val rawJson = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)
                        ?.use { it.readText() }
                        ?: error("No se pudo leer el archivo seleccionado.")
                }
                onParseJson(rawJson).getOrThrow()
            }.onSuccess { parsed ->
                pendingImport = parsed
            }.onFailure { err ->
                snackbarHostState.showSnackbar(
                    "Archivo inválido: ${err.localizedMessage ?: "verifica que sea un respaldo JSON de Cuentas Claras"}"
                )
            }
        }
    }

    val hazeState = remember { HazeState() }
    val screenBackdrop = rememberLayerBackdrop()
    val topInset = topBarTotalHeight() + TopBarContentGap
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .layerBackdrop(screenBackdrop)
                .hazeSource(hazeState),
        ) {
            val minScrollHeight = maxHeight + 1.dp
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
                    .align(Alignment.TopCenter)
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = minScrollHeight)
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = topInset,
                        bottom = navBottom + 24.dp,
                    ),
            ) {
                BitChordPageTitle(text = "Ajustes")

                // Section 0: Verbatim BitChord Account card (52dp Google circular avatar + sign out row)
                if (!userEmail.isNullOrBlank()) {
                    BitChordSettingsGroup(topSpacing = 0.dp) {
                        BitChordAccountCard(
                            displayName = userDisplayName,
                            email = userEmail,
                            avatarUrl = userAvatarUrl,
                        )
                        BitChordFullWidthDivider()
                        BitChordSettingsRow(
                            icon = SfIcons.Logout,
                            iconTint = MaterialTheme.colorScheme.error,
                            title = "Cerrar sesión",
                            titleColor = MaterialTheme.colorScheme.error,
                            onClick = { onSignOutSupabase {} },
                            modifier = Modifier.testTag("sign_out_button"),
                        )
                    }
                }

                // Section 1: Appearance
                BitChordSettingsGroup(header = "Apariencia") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = SfIcons.Theme,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(21.dp),
                            )
                            Text(
                                text = "Tema",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                        PillSegmentedControl(
                            options = AppThemeMode.entries.map { it.displayName },
                            selectedIndex = AppThemeMode.entries.indexOf(themeMode).coerceAtLeast(0),
                            onSelect = { idx ->
                                AppThemeMode.entries.getOrNull(idx)?.let(onSelectThemeMode)
                            },
                            testTagForIndex = { idx ->
                                "theme_mode_${AppThemeMode.entries[idx].name.lowercase()}"
                            },
                        )
                    }
                }

                // Section 2: JSON Backup & Restore
                BitChordSettingsGroup(
                    header = "Respaldo manual",
                    footer = "Guarda o restaura una copia JSON completa de tus cuentas y abonos en tu dispositivo.",
                ) {
                    BitChordSettingsRow(
                        icon = SfIcons.Export,
                        title = "Exportar respaldo JSON",
                        modifier = Modifier.testTag("export_json_button"),
                        onClick = {
                            val fileName = "respaldo_cuentas_claras_${Formatters.formatBackupFilenameDate()}.json"
                            exportLauncher.launch(fileName)
                        },
                    )
                    BitChordRowDivider()
                    BitChordSettingsRow(
                        icon = SfIcons.Import,
                        title = "Importar respaldo JSON",
                        modifier = Modifier.testTag("import_json_button"),
                        onClick = {
                            importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        },
                    )
                }

                // Section 3: In-App Update Checker (verbatim BitChord AppUpdateChecker)
                if (BuildConfig.ENABLE_GITHUB_UPDATER) {
                    val downloading = downloadState as? AppUpdateChecker.DownloadState.Downloading
                    val updateValue = when {
                        downloading != null -> "${(downloading.fraction * 100).toInt()}%"
                        downloadState is AppUpdateChecker.DownloadState.Ready -> "Lista para instalar"
                        availableUpdate != null -> "v${availableUpdate!!.version} disponible"
                        else -> "v${BuildConfig.VERSION_NAME}"
                    }
                    BitChordSettingsGroup(header = "Actualizaciones") {
                        BitChordSettingsRow(
                            icon = if (isCheckingUpdate || downloading != null) null else SfIcons.Upgrade,
                            iconTint = if (availableUpdate != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
                            iconContent = when {
                                isCheckingUpdate -> {
                                    {
                                        CircularProgressIndicator(
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                                downloading != null -> {
                                    {
                                        CircularProgressIndicator(
                                            progress = { downloading.fraction },
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.primary,
                                            trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                                else -> null
                            },
                            title = when {
                                isCheckingUpdate -> "Buscando actualizaciones..."
                                downloading != null -> "Descargando actualización"
                                availableUpdate != null -> "Actualización disponible"
                                else -> "Buscar actualizaciones"
                            },
                            value = updateValue,
                            enabled = !isCheckingUpdate,
                            modifier = Modifier.testTag("check_updates_button"),
                            onClick = {
                                if (availableUpdate != null) {
                                    onOpenUpdateDialog()
                                    return@BitChordSettingsRow
                                }
                                isCheckingUpdate = true
                                scope.launch {
                                    val update = AppUpdateChecker.check()
                                    isCheckingUpdate = false
                                    if (update != null) {
                                        onOpenUpdateDialog()
                                    } else {
                                        snackbarHostState.showSnackbar(
                                            "Ya tienes la última versión (v${BuildConfig.VERSION_NAME})."
                                        )
                                    }
                                }
                            },
                        )
                    }
                }

                // Authorship Footer
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 18.dp, bottom = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "Cuentas Claras · v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "Desarrollado por Edgar Rubio",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                    )
                }
            }
        }

        BitChordFloatingTopChrome(
            hazeState = hazeState,
            backdrop = screenBackdrop,
            modifier = Modifier.align(Alignment.TopCenter),
            navigationIcon = {
                BitChordTopCircleButton(
                    icon = SfIcons.ArrowBack,
                    contentDescription = "Regresar",
                    onClick = onBack,
                    modifier = Modifier.testTag("settings_back_button"),
                )
            },
        )

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = navBottom + 12.dp),
        )
    }

    if (showAuthDialog) {
        SupabaseAuthDialog(
            onDismiss = { showAuthDialog = false },
            onSignIn = { email, pass, onDone ->
                onSignInSupabase(email, pass) { result ->
                    onDone(result)
                    if (result is AuthResult.Authenticated) {
                        showAuthDialog = false
                        scope.launch {
                            snackbarHostState.showSnackbar("Sesión iniciada. Sincronizando cambios en lotes...")
                        }
                    }
                }
            },
            onSignUp = { email, pass, onDone ->
                onSignUpSupabase(email, pass) { result ->
                    onDone(result)
                    if (result is AuthResult.Authenticated) {
                        showAuthDialog = false
                        scope.launch {
                            snackbarHostState.showSnackbar("Cuenta creada y conectada a Supabase.")
                        }
                    } else if (result is AuthResult.EmailConfirmationPending) {
                        showAuthDialog = false
                        scope.launch {
                            snackbarHostState.showSnackbar("Revisa ${result.email} para confirmar tu cuenta.")
                        }
                    }
                }
            },
        )
    }

    // Confirm Backup Import Dialog
    pendingImport?.let { backup ->
        LiquidAlertDialog(
            title = "Importar respaldo JSON",
            onDismiss = { pendingImport = null },
            hazeState = hazeState,
            secondaryActionLabel = "Combinar",
            secondaryActionTint = MaterialTheme.colorScheme.primary,
            onSecondaryAction = {
                onRestoreBackup(backup, false) {
                    pendingImport = null
                    scope.launch {
                        snackbarHostState.showSnackbar("Respaldo combinado correctamente.")
                    }
                }
            },
            confirmLabel = "Reemplazar",
            confirmTint = MaterialTheme.colorScheme.error,
            onConfirm = {
                onRestoreBackup(backup, true) {
                    pendingImport = null
                    scope.launch {
                        snackbarHostState.showSnackbar("Base de datos restaurada con éxito.")
                    }
                }
            },
        ) {
            Text(
                text = "Se encontraron ${backup.debtCount} deudas y ${backup.paymentCount} abonos en el archivo seleccionado.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "Fecha de respaldo: ${Formatters.formatDateMedium(backup.payload.exportedAtMillis)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "¿Cómo deseas importar estos datos?",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }

    if (showClearAllDialog) {
        LiquidAlertDialog(
            title = "¿Borrar todos los datos?",
            onDismiss = { showClearAllDialog = false },
            hazeState = hazeState,
            confirmLabel = "Borrar todo",
            confirmTint = MaterialTheme.colorScheme.error,
            onConfirm = {
                showClearAllDialog = false
                onClearAllData {
                    scope.launch {
                        snackbarHostState.showSnackbar("Todos los datos han sido eliminados.")
                    }
                }
            },
        ) {
            Text(
                text = "Esta acción eliminará todas las deudas y el historial de abonos (y propagará la eliminación a la nube si tienes sesión activa).",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SupabaseSyncCard(
    cloudSync: CloudSyncSummary,
    onOpenAuth: () -> Unit,
    onToggleAutoSync: (Boolean) -> Unit,
    onSyncNow: () -> Unit,
    onSignOut: () -> Unit,
) {
    val semantic = MaterialTheme.debtColors

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, semantic.cardBorder),
        modifier = Modifier.testTag("supabase_sync_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val (icon, iconBg, iconTint) = when (cloudSync.status) {
                    CloudSyncStatus.Idle -> Triple(
                        SfIcons.CloudDone,
                        semantic.settledContainer,
                        semantic.settled,
                    )
                    CloudSyncStatus.Syncing -> Triple(
                        SfIcons.Cloud,
                        semantic.institutionContainer,
                        semantic.institution,
                    )
                    is CloudSyncStatus.Error -> Triple(
                        SfIcons.Warning,
                        semantic.overdueContainer,
                        semantic.overdue,
                    )
                    CloudSyncStatus.Offline -> Triple(
                        SfIcons.CloudOff,
                        semantic.upcomingContainer,
                        semantic.upcoming,
                    )
                    CloudSyncStatus.NotConfigured, CloudSyncStatus.SignedOut -> Triple(
                        SfIcons.Cloud,
                        semantic.institutionContainer,
                        semantic.institution,
                    )
                }

                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(iconBg),
                    contentAlignment = Alignment.Center,
                ) {
                    if (cloudSync.status == CloudSyncStatus.Syncing) {
                        CircularProgressIndicator(
                            strokeWidth = 2.2.dp,
                            color = iconTint,
                            modifier = Modifier.size(20.dp),
                        )
                    } else {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            !cloudSync.isConfigured -> "Supabase pendiente de configuración"
                            cloudSync.isSignedIn -> cloudSync.userEmail.orEmpty()
                            else -> "Conectar cuenta de Supabase"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = when (val st = cloudSync.status) {
                            CloudSyncStatus.NotConfigured ->
                                "Agrega SUPABASE_URL y SUPABASE_ANON_KEY en el panel Secrets de AI Studio y ejecuta supabase/schema.sql."
                            CloudSyncStatus.SignedOut ->
                                "Inicia sesión para respaldar y sincronizar cambios diferenciales entre dispositivos."
                            CloudSyncStatus.Syncing ->
                                "Sincronizando cambios en lotes (Delta Sync)..."
                            CloudSyncStatus.Offline ->
                                "Sin conexión. ${cloudSync.pendingCount} cambios guardados localmente en espera."
                            is CloudSyncStatus.Error -> st.message
                            CloudSyncStatus.Idle -> {
                                val lastText = cloudSync.lastSyncLocalMillis?.let {
                                    "Última sync: ${Formatters.formatDateTimeShort(it)}"
                                } ?: "Listo para sincronizar"
                                if (cloudSync.pendingCount > 0) {
                                    "$lastText · ${cloudSync.pendingCount} cambios pendientes"
                                } else {
                                    "$lastText · Al día"
                                }
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (cloudSync.status is CloudSyncStatus.Error) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }

            // Optimization architecture badge row
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            ) {
                Text(
                    text = "Supabase SDK · Tiempo real · Guardado automático · Respaldo offline Room",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }

            if (cloudSync.isConfigured) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Sincronización automática",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Guarda cada cambio al instante en la nube y recibe actualizaciones en tiempo real.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IosSwitch(
                        checked = cloudSync.autoSyncEnabled,
                        onCheckedChange = onToggleAutoSync,
                        modifier = Modifier.testTag("auto_sync_switch"),
                    )
                }

                Button(
                    onClick = onSyncNow,
                    enabled = cloudSync.status != CloudSyncStatus.Syncing &&
                        cloudSync.status != CloudSyncStatus.Offline,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("sync_now_button"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(
                        imageVector = SfIcons.Sync,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Sincronizar ahora")
                }
            }
        }
    }
}

@Composable
private fun SupabaseAuthDialog(
    onDismiss: () -> Unit,
    onSignIn: (String, String, (AuthResult) -> Unit) -> Unit,
    onSignUp: (String, String, (AuthResult) -> Unit) -> Unit,
) {
    var isCreateAccount by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        title = {
            Text(
                text = if (isCreateAccount) "Crear cuenta en Supabase" else "Iniciar sesión en Supabase",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Tu cuenta protege tus datos con Row Level Security (RLS) y cifra el token localmente con Android Keystore.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                OutlinedTextField(
                    value = email,
                    onValueChange = {
                        email = it
                        errorMessage = null
                    },
                    label = { Text("Correo electrónico") },
                    singleLine = true,
                    enabled = !isLoading,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("supabase_email_input"),
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        errorMessage = null
                    },
                    label = { Text("Contraseña") },
                    singleLine = true,
                    enabled = !isLoading,
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                imageVector = if (showPassword) SfIcons.VisibilityOff else SfIcons.Visibility,
                                contentDescription = "Mostrar u ocultar contraseña",
                            )
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("supabase_password_input"),
                )

                errorMessage?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                TextButton(
                    onClick = {
                        isCreateAccount = !isCreateAccount
                        errorMessage = null
                    },
                    enabled = !isLoading,
                ) {
                    Text(
                        if (isCreateAccount) "¿Ya tienes cuenta? Inicia sesión"
                        else "¿Nuevo aquí? Crear una cuenta"
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isLoading,
                onClick = {
                    val trimmedEmail = email.trim()
                    if (!trimmedEmail.contains("@") || trimmedEmail.length < 5) {
                        errorMessage = "Ingresa un correo electrónico válido."
                        return@Button
                    }
                    if (password.length < 6) {
                        errorMessage = "La contraseña debe tener al menos 6 caracteres."
                        return@Button
                    }
                    isLoading = true
                    errorMessage = null
                    val callback: (AuthResult) -> Unit = { result ->
                        isLoading = false
                        if (result is AuthResult.Failure) {
                            errorMessage = result.message
                        }
                    }
                    if (isCreateAccount) {
                        onSignUp(trimmedEmail, password, callback)
                    } else {
                        onSignIn(trimmedEmail, password, callback)
                    }
                },
                modifier = Modifier.testTag("supabase_auth_submit_button"),
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Text(if (isCreateAccount) "Crear cuenta" else "Entrar")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isLoading,
            ) {
                Text("Cancelar")
            }
        },
    )
}

@Composable
private fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 4.dp),
    )
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    subtitle: String,
    testTagName: String,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(16.dp)
            .testTag(testTagName),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(iconBg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = titleColor,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
