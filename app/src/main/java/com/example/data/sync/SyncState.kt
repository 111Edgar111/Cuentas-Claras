package com.example.data.sync

sealed interface CloudSyncStatus {
    data object NotConfigured : CloudSyncStatus
    data object SignedOut : CloudSyncStatus
    data object Offline : CloudSyncStatus
    data object Idle : CloudSyncStatus
    data object Syncing : CloudSyncStatus
    data class Error(val message: String) : CloudSyncStatus
}

data class CloudSyncSummary(
    val isConfigured: Boolean = false,
    val userEmail: String? = null,
    val status: CloudSyncStatus = CloudSyncStatus.NotConfigured,
    val pendingCount: Int = 0,
    val autoSyncEnabled: Boolean = true,
    val lastSyncLocalMillis: Long? = null,
    val lastResultMessage: String? = null,
) {
    val isSignedIn: Boolean get() = !userEmail.isNullOrBlank()
}

data class SyncReport(
    val pushedDebts: Int = 0,
    val pushedPayments: Int = 0,
    val pulledDebts: Int = 0,
    val pulledPayments: Int = 0,
    val skippedReason: String? = null,
) {
    val totalChanged: Int get() = pushedDebts + pushedPayments + pulledDebts + pulledPayments
}
