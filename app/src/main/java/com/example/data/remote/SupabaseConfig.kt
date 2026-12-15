package com.example.data.remote

import com.example.BuildConfig
import java.net.URI

object SupabaseConfig {
    private const val PLACEHOLDER_URL_MARKER = "YOUR_PROJECT_REF"
    private const val PLACEHOLDER_KEY_MARKER = "YOUR_SUPABASE_ANON_KEY"

    val rawUrl: String
        get() = BuildConfig.SUPABASE_URL.trim().trimEnd('/')

    val anonKey: String
        get() = BuildConfig.SUPABASE_ANON_KEY.trim()

    val googleWebClientId: String
        get() = BuildConfig.GOOGLE_WEB_CLIENT_ID.trim()

    val isConfigured: Boolean
        get() {
            val url = rawUrl
            val key = anonKey
            if (url.isBlank() || key.isBlank()) return false
            if (url.contains(PLACEHOLDER_URL_MARKER) || key.contains(PLACEHOLDER_KEY_MARKER)) {
                return false
            }
            val parsed = runCatching { URI(url) }.getOrNull() ?: return false
            val host = parsed.host?.lowercase() ?: return false
            if (parsed.scheme?.lowercase() != "https") return false
            if (host == "localhost" || host == "127.0.0.1" || host.startsWith("169.254.")) {
                return false
            }
            return true
        }

    fun normalizedBaseUrl(): String = "$rawUrl/"
}
