package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.update.AppUpdateInfo
import com.example.data.update.GitHubUpdateChecker
import com.example.util.AppNotificationCenter
import kotlinx.coroutines.launch

@Composable
fun UpdateAvailableDialog(
    update: AppUpdateInfo,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isDownloading by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }

    LiquidAlertDialog(
        title = "Nueva versión v${update.versionName}",
        onDismiss = { if (!isDownloading) onDismiss() },
        confirmLabel = if (isDownloading) "Descargando..." else "Actualizar",
        confirmEnabled = !isDownloading,
        dismissLabel = if (isDownloading) null else "Más tarde",
        dismissEnabled = !isDownloading,
        confirmTint = MaterialTheme.colorScheme.primary,
        onConfirm = {
            isDownloading = true
            progress = 0f
            scope.launch {
                GitHubUpdateChecker.downloadApk(
                    context = context,
                    update = update,
                    onProgress = { pct -> progress = pct },
                ).onSuccess { apkFile ->
                    isDownloading = false
                    onDismiss()
                    runCatching {
                        GitHubUpdateChecker.launchApkInstaller(context, apkFile)
                    }.onFailure { err ->
                        AppNotificationCenter.notifyError(
                            title = "No se pudo abrir el instalador",
                            message = err.localizedMessage ?: "Intenta descargar el APK manualmente.",
                        )
                    }
                }.onFailure { err ->
                    isDownloading = false
                    AppNotificationCenter.notifyError(
                        title = "Error al descargar actualización",
                        message = err.localizedMessage ?: "Verifica tu conexión a internet.",
                    )
                }
            }
        },
    ) {
        Text(
            text = update.releaseNotes,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (isDownloading) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = "Descargando actualización (${(progress * 100).toInt()}%)...",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
