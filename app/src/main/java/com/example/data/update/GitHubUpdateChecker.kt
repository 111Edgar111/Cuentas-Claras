package com.example.data.update

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

data class AppUpdateInfo(
    val versionName: String,
    val releaseNotes: String,
    val apkDownloadUrl: String,
    val apkSizeBytes: Long,
)

@Serializable
private data class GitHubReleaseDto(
    @SerialName("tag_name") val tagName: String = "",
    val name: String = "",
    val body: String = "",
    val draft: Boolean = false,
    val prerelease: Boolean = false,
    val assets: List<GitHubAssetDto> = emptyList(),
)

@Serializable
private data class GitHubAssetDto(
    val name: String = "",
    @SerialName("browser_download_url") val browserDownloadUrl: String = "",
    val size: Long = 0L,
)

/**
 * Silent in-app update checker backed by GitHub Releases.
 * Compares the latest release tag against BuildConfig.VERSION_NAME and downloads
 * the signed release APK for in-place Android installation via FileProvider.
 */
object GitHubUpdateChecker {
    private const val REPO_LATEST_RELEASE_URL =
        "https://api.github.com/repos/111Edgar111/Cuentas-Claras/releases/latest"

    private val json = Json { ignoreUnknownKeys = true }

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    /**
     * Checks GitHub Releases silently. Returns [AppUpdateInfo] only if a newer
     * release with an `.apk` asset is available; returns null on up-to-date or network error.
     */
    suspend fun checkForUpdate(): AppUpdateInfo? = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder()
                .url(REPO_LATEST_RELEASE_URL)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "CuentasClaras-Android/${BuildConfig.VERSION_NAME}")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@runCatching null
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) return@runCatching null

                val release = json.decodeFromString<GitHubReleaseDto>(body)
                if (release.draft || release.prerelease) return@runCatching null

                val remoteVersion = release.tagName.trim().removePrefix("v").removePrefix("V")
                if (!isRemoteNewer(remoteVersion, BuildConfig.VERSION_NAME)) {
                    return@runCatching null
                }

                val apkAsset = release.assets.firstOrNull {
                    it.name.endsWith(".apk", ignoreCase = true) && it.browserDownloadUrl.isNotBlank()
                } ?: return@runCatching null

                AppUpdateInfo(
                    versionName = remoteVersion,
                    releaseNotes = release.body.trim().ifBlank { "Mejoras de rendimiento y estabilidad." },
                    apkDownloadUrl = apkAsset.browserDownloadUrl,
                    apkSizeBytes = apkAsset.size,
                )
            }
        }.getOrNull()
    }

    /**
     * Downloads the APK into `cacheDir/updates/` and invokes [onProgress] in `0f..1f`.
     */
    suspend fun downloadApk(
        context: Context,
        update: AppUpdateInfo,
        onProgress: (Float) -> Unit,
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val apkFile = File(updatesDir, "Cuentas-Claras-${update.versionName}.apk")
            if (apkFile.exists()) apkFile.delete()

            val request = Request.Builder()
                .url(update.apkDownloadUrl)
                .header("User-Agent", "CuentasClaras-Android/${BuildConfig.VERSION_NAME}")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("No se pudo descargar la actualización (HTTP ${response.code}).")
                }
                val body = response.body ?: error("Respuesta vacía al descargar el APK.")
                val totalBytes = body.contentLength().takeIf { it > 0L } ?: update.apkSizeBytes

                body.byteStream().use { input ->
                    apkFile.outputStream().use { output ->
                        val buffer = ByteArray(8 * 1024)
                        var downloaded = 0L
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            if (totalBytes > 0L) {
                                onProgress((downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                            }
                        }
                        output.flush()
                    }
                }
            }
            onProgress(1f)
            apkFile
        }
    }

    /**
     * Launches the native Android package installer for the downloaded APK.
     */
    fun launchApkInstaller(context: Context, apkFile: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile,
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    internal fun isRemoteNewer(remote: String, current: String): Boolean {
        val rParts = remote.split(".").mapNotNull { it.takeWhile(Char::isDigit).toIntOrNull() }
        val cParts = current.split(".").mapNotNull { it.takeWhile(Char::isDigit).toIntOrNull() }
        val maxLen = maxOf(rParts.size, cParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val c = cParts.getOrElse(i) { 0 }
            if (r != c) return r > c
        }
        return false
    }
}
