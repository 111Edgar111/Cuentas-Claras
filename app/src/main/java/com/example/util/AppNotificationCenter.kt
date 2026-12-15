package com.example.util

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicLong

enum class AppNoticeSeverity {
    ERROR,
    WARNING,
}

data class AppNotice(
    val id: Long,
    val title: String,
    val message: String,
    val severity: AppNoticeSeverity = AppNoticeSeverity.ERROR,
    val canRetry: Boolean = false,
)

/**
 * Centralized internal notification bus for surfacing silent background errors
 * (cloud sync failures, database errors, unexpected exceptions) without cluttering
 * the normal UI when everything works smoothly.
 */
object AppNotificationCenter {
    private val nextId = AtomicLong(1L)
    private val _currentNotice = MutableStateFlow<AppNotice?>(null)
    val currentNotice: StateFlow<AppNotice?> = _currentNotice.asStateFlow()

    private var lastMessage: String? = null
    private var lastEmittedAtMillis: Long = 0L

    fun notifyError(
        title: String,
        message: String,
        canRetry: Boolean = false,
        severity: AppNoticeSeverity = AppNoticeSeverity.ERROR,
    ) {
        val now = System.currentTimeMillis()
        // Deduplicate identical errors within a 6-second window to avoid spamming the user
        if (message == lastMessage && (now - lastEmittedAtMillis) < 6_000L) {
            return
        }
        lastMessage = message
        lastEmittedAtMillis = now
        _currentNotice.value = AppNotice(
            id = nextId.getAndIncrement(),
            title = title,
            message = message,
            severity = severity,
            canRetry = canRetry,
        )
    }

    fun dismiss(noticeId: Long? = null) {
        val current = _currentNotice.value ?: return
        if (noticeId == null || current.id == noticeId) {
            _currentNotice.value = null
        }
    }
}
