/*
 * Verbatim port of BitChord's UpdateAvailableDialog.kt + UpdateDialogHost + UpdateAvailableAction (GPL-3.0):
 * https://github.com/kushagrasinghx/BitChord
 * Frosted UIAlertController card over LocalAppHazeState with Markdown release notes
 * and background-resilient download progress via AppUpdateChecker.
 */
package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.update.AppUpdateChecker
import com.example.ui.icons.SfIcons
import com.halilibo.richtext.markdown.Markdown
import com.halilibo.richtext.ui.RichTextStyle
import com.halilibo.richtext.ui.material3.RichText
import dev.chrisbanes.haze.HazeState

private val DOWNLOAD_ROW_HEIGHT = 4.dp

/** How much of the card's height the release notes are allowed to fill before scrolling. */
private val NOTES_MAX_HEIGHT = 220.dp

/**
 * Exact verbatim port of BitChord's UpdateAvailableDialog.
 *
 * The update round trip happens here rather than in a browser: Download pulls
 * the release's APK into the app cache (progress fills the 4dp hairline under
 * the message), then Install hands it to the system installer. Mid-download,
 * tapping the scrim or pressing back only closes the sheet while the download
 * continues in the background and the top bar's Upgrade button shows a live
 * progress ring.
 */
@Composable
fun UpdateAvailableDialog(
    version: String,
    notes: String?,
    hazeState: HazeState?,
    onDismiss: () -> Unit,
    onDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onInstall: () -> Unit,
    onOpenReleasePage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by AppUpdateChecker.download.collectAsStateWithLifecycle()

    AlertScaffold(
        hazeState = hazeState,
        // Tapping the scrim reads the same as Remind Me Later — mid-download it
        // only closes the sheet; the download keeps going and the top-bar icon
        // reopens this.
        onDismiss = onDismiss,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 19.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "Actualización de software",
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 17.sp,
                    fontWeight = FontWeight.W600,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = when (state) {
                    is AppUpdateChecker.DownloadState.Downloading ->
                        "Descargando v$version..."
                    is AppUpdateChecker.DownloadState.Ready ->
                        "v$version está lista para instalar."
                    is AppUpdateChecker.DownloadState.Failed ->
                        "No se pudo descargar v$version."
                    else ->
                        "La versión v$version está disponible."
                },
                modifier = Modifier.padding(top = 4.dp),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 13.sp,
                    lineHeight = 17.sp,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )

            // The download's progress, drawn as a thin fill across a hairline
            // track — same weight as AlertRule, so it reads as part of the card.
            val downloading = state as? AppUpdateChecker.DownloadState.Downloading
            if (downloading != null || state is AppUpdateChecker.DownloadState.Failed) {
                Box(
                    Modifier
                        .padding(top = 12.dp)
                        .fillMaxWidth()
                        .height(DOWNLOAD_ROW_HEIGHT)
                        .clip(RoundedCornerShape(DOWNLOAD_ROW_HEIGHT / 2))
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)),
                ) {
                    if (downloading != null && downloading.fraction > 0f) {
                        Box(
                            Modifier
                                .fillMaxWidth(downloading.fraction.coerceIn(0f, 1f))
                                .height(DOWNLOAD_ROW_HEIGHT)
                                .clip(RoundedCornerShape(DOWNLOAD_ROW_HEIGHT / 2))
                                .background(MaterialTheme.colorScheme.primary),
                        )
                    }
                }
            }
            if (state is AppUpdateChecker.DownloadState.Failed) {
                Text(
                    text = (state as AppUpdateChecker.DownloadState.Failed).message,
                    modifier = Modifier.padding(top = 6.dp),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                )
            }

            // The release's own notes, rendered as Markdown rather than raw text.
            if (!notes.isNullOrBlank()) {
                AlertRule(modifier = Modifier.padding(top = 12.dp))
                Text(
                    text = "Novedades",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.W600,
                    ),
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    textAlign = TextAlign.Start,
                )
                Box(
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .fillMaxWidth()
                        .heightIn(max = NOTES_MAX_HEIGHT)
                        .verticalScroll(rememberScrollState()),
                ) {
                    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
                        RichText(style = RichTextStyle.Default) {
                            Markdown(notes)
                        }
                    }
                }
            }
        }

        AlertRule()
        when (state) {
            is AppUpdateChecker.DownloadState.Downloading -> {
                AlertAction(label = "Cancelar", emphasised = false, onClick = onCancelDownload)
            }
            is AppUpdateChecker.DownloadState.Ready -> {
                AlertAction(label = "Instalar ahora", emphasised = true, onClick = onInstall)
                AlertRule()
                AlertAction(label = "Más tarde", emphasised = false, onClick = onDismiss)
            }
            is AppUpdateChecker.DownloadState.Failed -> {
                AlertAction(label = "Reintentar", emphasised = true, onClick = onDownload)
                AlertRule()
                AlertAction(label = "Abrir página de lanzamientos", emphasised = false, onClick = onOpenReleasePage)
            }
            else -> {
                AlertAction(label = "Descargar ahora", emphasised = true, onClick = onDownload)
                AlertRule()
                AlertAction(label = "Recordarme más tarde", emphasised = false, onClick = onDismiss)
            }
        }
    }
}

/**
 * Verbatim port of BitChord's UpdateDialogHost (from MainActivity.kt).
 */
@Composable
fun UpdateDialogHost(
    update: AppUpdateChecker.UpdateInfo,
    hazeState: HazeState? = LocalAppHazeState.current,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    UpdateAvailableDialog(
        version = update.version,
        notes = update.notes,
        hazeState = hazeState,
        // A download in progress keeps running behind the closed sheet — only
        // the sheet itself goes away. The top bar's update icon reopens it
        // onto whatever state it reached.
        onDismiss = onClose,
        onDownload = {
            if (update.apkUrl != null) {
                AppUpdateChecker.startDownload(context)
            } else {
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(update.releaseUrl)))
                }
                onClose()
            }
        },
        onCancelDownload = {
            AppUpdateChecker.cancelDownload()
        },
        onInstall = {
            val ready = AppUpdateChecker.download.value as? AppUpdateChecker.DownloadState.Ready
            ready?.let { AppUpdateChecker.installApk(context, it.file) }
        },
        onOpenReleasePage = {
            AppUpdateChecker.resetDownload()
            runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(update.releaseUrl)))
            }
            onClose()
        },
    )
}

/**
 * Verbatim port of BitChord's UpdateAvailableAction (from MainActivity.kt).
 *
 * The top bar's quiet update button. Its own composable so download progress
 * ticks only recompose this icon and not the whole screen. While the APK
 * downloads in the background, the Upgrade arrow becomes a 26dp progress ring
 * with the integer percent centered inside.
 */
@Composable
fun UpdateAvailableAction(
    version: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val download by AppUpdateChecker.download.collectAsStateWithLifecycle()
    val downloading = download as? AppUpdateChecker.DownloadState.Downloading
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides TOP_CONTROL_SIZE) {
        IconButton(
            onClick = onClick,
            modifier = modifier
                .size(TOP_CONTROL_SIZE)
                .appleFloatingGlass(shape = CircleShape, showShadow = true),
        ) {
            if (downloading != null) {
                val percent = (downloading.fraction * 100).toInt()
                Box(contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        progress = { downloading.fraction },
                        modifier = Modifier.size(26.dp),
                        strokeWidth = 2.5.dp,
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                    )
                    Text(
                        text = "$percent",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            } else {
                Icon(
                    imageVector = SfIcons.Upgrade,
                    contentDescription = "Actualización disponible v$version",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}
