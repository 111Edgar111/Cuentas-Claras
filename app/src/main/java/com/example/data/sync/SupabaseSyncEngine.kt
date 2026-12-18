package com.example.data.sync

import com.example.data.local.DebtDao
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.remote.IsoTimestampUtils
import com.example.data.remote.RemoteDebtDto
import com.example.data.remote.RemotePaymentDto
import com.example.data.remote.SupabaseConfig
import com.example.data.remote.SupabaseSdkClient
import com.example.data.remote.toLocalEntity
import com.example.data.remote.toMergeItem
import com.example.data.remote.toRemoteDto
import com.example.util.AppNoticeSeverity
import com.example.util.AppNotificationCenter
import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.realtime.RealtimeChannel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException
import kotlin.random.Random

/**
 * Personal Cloud Sync Engine powered by the official Supabase Android/Kotlin SDK (supabase-kt):
 * - Zero login required (personal mode)
 * - Offline-first Room cache + immediate cloud push (800ms coalescing debounce)
 * - Supabase Realtime WebSocket subscription for instant multi-device updates
 * - Indexed Delta Pull + Last-Write-Wins (LWW) transactional merge + Tombstone soft-deletes
 * - Exponential Backoff with Jitter on transient network errors
 */
class SupabaseSyncEngine(
    private val debtDao: DebtDao,
    private val preferencesRepository: UserPreferencesRepository,
    private val sdkClient: SupabaseSdkClient,
    private val isOnlineProvider: () -> Boolean,
    private val isOnlineFlow: StateFlow<Boolean>,
    private val externalScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) {
    private val syncMutex = Mutex()
    private val realtimeMutex = Mutex()
    private var debouncePushJob: Job? = null
    private var debounceRealtimePullJob: Job? = null
    private var realtimeCollectorJob: Job? = null
    private var activeRealtimeChannel: RealtimeChannel? = null

    @Volatile
    private var lastOwnPushMillis: Long = 0L

    private val _isSyncing = MutableStateFlow(false)
    private val _lastError = MutableStateFlow<String?>(null)
    private val _lastResultMessage = MutableStateFlow<String?>(null)
    private val _isRealtimeConnected = MutableStateFlow(false)

    val syncSummary: StateFlow<CloudSyncSummary> = combine(
        debtDao.observePendingSyncCount(),
        preferencesRepository.syncMetadata,
        isOnlineFlow,
        combine(_isSyncing, _lastError, _lastResultMessage, _isRealtimeConnected) { syncing, error, msg, rt ->
            SyncRuntimeFlags(syncing, error, msg, rt)
        },
    ) { pendingCount, meta, online, flags ->
        val configured = SupabaseConfig.isConfigured
        val status = when {
            !configured -> CloudSyncStatus.NotConfigured
            flags.syncing -> CloudSyncStatus.Syncing
            !online -> CloudSyncStatus.Offline
            flags.error != null -> CloudSyncStatus.Error(flags.error)
            else -> CloudSyncStatus.Idle
        }
        CloudSyncSummary(
            isConfigured = configured,
            userEmail = if (configured) {
                if (flags.realtimeConnected) "Nube personal · Tiempo real activo" else "Nube personal (Supabase)"
            } else null,
            status = status,
            pendingCount = pendingCount,
            autoSyncEnabled = meta.autoSyncEnabled,
            lastSyncLocalMillis = meta.lastSyncLocalMillis,
            lastResultMessage = flags.lastMessage,
        )
    }.stateIn(
        scope = externalScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CloudSyncSummary(isConfigured = SupabaseConfig.isConfigured),
    )

    private data class SyncRuntimeFlags(
        val syncing: Boolean,
        val error: String?,
        val lastMessage: String?,
        val realtimeConnected: Boolean,
    )

    /**
     * Subscribes to Supabase Realtime changes on public.debts & public.payments.
     * Any remote insert/update/delete triggers an immediate delta pull into Room.
     */
    fun startRealtime() {
        if (!SupabaseConfig.isConfigured || sdkClient.currentUserId() == null) return
        externalScope.launch {
            val meta = preferencesRepository.getSyncMetadataOnce()
            if (!meta.autoSyncEnabled || !isOnlineProvider()) return@launch

            realtimeMutex.withLock {
                if (activeRealtimeChannel != null) return@withLock
                runCatching {
                    val channel = sdkClient.createRealtimeChannel() ?: return@withLock
                    val changesFlow = sdkClient.observeTableChanges(channel)
                    realtimeCollectorJob = externalScope.launch {
                        changesFlow.collect {
                            scheduleRealtimePull()
                        }
                    }
                    channel.subscribe(blockUntilSubscribed = false)
                    activeRealtimeChannel = channel
                    _isRealtimeConnected.value = true
                }.onFailure { err ->
                    _isRealtimeConnected.value = false
                    AppNotificationCenter.notifyError(
                        title = "Conexión en tiempo real interrumpida",
                        message = err.message ?: "No se pudo conectar con la base de datos en tiempo real.",
                        canRetry = true,
                        severity = AppNoticeSeverity.WARNING,
                    )
                }
            }
        }
    }

    fun stopRealtime() {
        externalScope.launch {
            realtimeMutex.withLock {
                debounceRealtimePullJob?.cancel()
                debounceRealtimePullJob = null
                realtimeCollectorJob?.cancel()
                realtimeCollectorJob = null
                val channel = activeRealtimeChannel
                activeRealtimeChannel = null
                _isRealtimeConnected.value = false
                if (channel != null) {
                    runCatching { channel.unsubscribe() }
                }
            }
        }
    }

    private fun scheduleRealtimePull() {
        // Ignore self-echo Realtime events triggered by our own recent push
        if (System.currentTimeMillis() - lastOwnPushMillis < SELF_ECHO_WINDOW_MS) return
        debounceRealtimePullJob?.cancel()
        debounceRealtimePullJob = externalScope.launch {
            delay(REALTIME_PULL_DEBOUNCE_MS)
            if (System.currentTimeMillis() - lastOwnPushMillis < SELF_ECHO_WINDOW_MS) return@launch
            if (!isOnlineProvider()) return@launch
            syncNow(forcePull = true, pushOnlyIfFresh = false)
        }
    }

    /**
     * Immediate debounced push after any local mutation (800ms coalescing window).
     */
    fun scheduleDebouncedPush() {
        if (!SupabaseConfig.isConfigured || sdkClient.currentUserId() == null) return
        debouncePushJob?.cancel()
        debouncePushJob = externalScope.launch {
            delay(DEBOUNCE_PUSH_MS)
            val meta = preferencesRepository.getSyncMetadataOnce()
            if (!meta.autoSyncEnabled) return@launch
            if (!isOnlineProvider()) return@launch
            syncNow(forcePull = false, pushOnlyIfFresh = true)
        }
    }

    /**
     * Triggered on app foreground or when network returns online.
     */
    fun syncIfStale() {
        if (!SupabaseConfig.isConfigured || sdkClient.currentUserId() == null) return
        externalScope.launch {
            val meta = preferencesRepository.getSyncMetadataOnce()
            if (!meta.autoSyncEnabled) return@launch
            if (!isOnlineProvider()) return@launch
            syncNow(forcePull = false, pushOnlyIfFresh = false)
            startRealtime()
        }
    }

    /**
     * Executes a full Delta Sync cycle (Push dirty -> Pull delta -> Prune old tombstones).
     */
    suspend fun syncNow(
        forcePull: Boolean = true,
        pushOnlyIfFresh: Boolean = false,
    ): Result<SyncReport> = withContext(Dispatchers.IO) {
        if (!SupabaseConfig.isConfigured) {
            return@withContext Result.failure(
                IllegalStateException("Configura SUPABASE_URL y SUPABASE_ANON_KEY en .env.")
            )
        }
        val userId = sdkClient.currentUserId()
            ?: return@withContext Result.success(SyncReport(skippedReason = "Sesión no iniciada"))
        if (!isOnlineProvider()) {
            return@withContext Result.success(SyncReport(skippedReason = "Sin conexión a internet"))
        }

        if (!syncMutex.tryLock()) {
            return@withContext Result.success(SyncReport(skippedReason = "Sincronización en curso"))
        }

        try {
            _isSyncing.value = true
            _lastError.value = null

            var meta = preferencesRepository.getSyncMetadataOnce()
            if (meta.syncedUserId != null && meta.syncedUserId != userId) {
                // Different Google account signed in: wipe local Room cache so accounts never mix
                debtDao.clearLocalCacheOnly()
                preferencesRepository.clearSyncCheckpoint()
                meta = preferencesRepository.getSyncMetadataOnce()
            }

            val nowMillis = System.currentTimeMillis()
            val isPullCooldownElapsed = meta.lastSyncLocalMillis == null ||
                (nowMillis - meta.lastSyncLocalMillis) >= MIN_PULL_COOLDOWN_MS

            // 1. PUSH ONLY DIRTY RECORDS
            val (pushedDebts, pushedPayments) = pushDirtyRecords(userId = userId)
            if (pushedDebts > 0 || pushedPayments > 0) {
                lastOwnPushMillis = System.currentTimeMillis()
            }

            // 2. DELTA PULL IF FORCED, FIRST SYNC, OR COOLDOWN ELAPSED
            val shouldPull = forcePull || (!pushOnlyIfFresh && isPullCooldownElapsed) || meta.lastSyncedAtIso == null
            var pulledDebts = 0
            var pulledPayments = 0
            var nextCursorIso = meta.lastSyncedAtIso

            if (shouldPull) {
                val pullResult = pullRemoteDelta(sinceIso = meta.lastSyncedAtIso)
                pulledDebts = pullResult.debtsCount
                pulledPayments = pullResult.paymentsCount
                nextCursorIso = pullResult.newCursorIso
                    ?: meta.lastSyncedAtIso
                    ?: IsoTimestampUtils.formatUtcIso(System.currentTimeMillis() - CLOCK_SKEW_OVERLAP_MS)
            }

            // 3. Persist checkpoint & prune old synced tombstones
            val completedAt = System.currentTimeMillis()
            preferencesRepository.updateSyncCheckpoint(
                userId = userId,
                serverHighWaterIso = nextCursorIso,
                localCompletedMillis = completedAt,
            )

            val pruneCutoff = completedAt - TOMBSTONE_RETENTION_MS
            debtDao.pruneSyncedPaymentTombstones(pruneCutoff)
            debtDao.pruneSyncedDebtTombstones(pruneCutoff)

            val report = SyncReport(
                pushedDebts = pushedDebts,
                pushedPayments = pushedPayments,
                pulledDebts = pulledDebts,
                pulledPayments = pulledPayments,
            )

            _lastResultMessage.value = buildFriendlyReportMessage(report)
            AppNotificationCenter.dismiss()
            Result.success(report)
        } catch (err: Exception) {
            val friendly = mapFriendlyError(err)
            _lastError.value = friendly
            AppNotificationCenter.notifyError(
                title = "Error de conexión con la base de datos",
                message = friendly,
                canRetry = true,
            )
            Result.failure(IllegalStateException(friendly, err))
        } finally {
            _isSyncing.value = false
            syncMutex.unlock()
        }
    }

    fun clearTransientStatus() {
        _lastError.value = null
        _lastResultMessage.value = null
    }

    suspend fun clearLocalCacheForSignOut() = withContext(Dispatchers.IO) {
        stopRealtime()
        debouncePushJob?.cancel()
        debounceRealtimePullJob?.cancel()
        syncMutex.withLock {
            debtDao.clearLocalCacheOnly()
            preferencesRepository.clearSyncCheckpoint()
            clearTransientStatus()
        }
    }

    private suspend fun pushDirtyRecords(userId: String): Pair<Int, Int> {
        var pushedDebts = 0
        var pushedPayments = 0

        val dirtyDebts = debtDao.getPendingDebts()
        if (dirtyDebts.isNotEmpty()) {
            val snapshotMillis = System.currentTimeMillis()
            dirtyDebts.chunked(BATCH_SIZE).forEach { chunk ->
                val payload = chunk.map { it.toRemoteDto(userId = userId) }
                executeWithBackoff {
                    sdkClient.upsertDebts(payload)
                }
                debtDao.markDebtsSyncedIfUnmodified(
                    remoteIds = chunk.map { it.remoteId },
                    snapshotMillis = snapshotMillis,
                )
                pushedDebts += chunk.size
            }
        }

        val dirtyPayments = debtDao.getPendingPaymentsWithDebtRemoteId()
        if (dirtyPayments.isNotEmpty()) {
            val snapshotMillis = System.currentTimeMillis()
            dirtyPayments.chunked(BATCH_SIZE).forEach { chunk ->
                val payload = chunk.map { row ->
                    row.payment.toRemoteDto(userId = userId, debtRemoteId = row.debtRemoteId)
                }
                executeWithBackoff {
                    sdkClient.upsertPayments(payload)
                }
                debtDao.markPaymentsSyncedIfUnmodified(
                    remoteIds = chunk.map { it.payment.remoteId },
                    snapshotMillis = snapshotMillis,
                )
                pushedPayments += chunk.size
            }
        }

        return pushedDebts to pushedPayments
    }

    private data class DeltaPullOutcome(
        val debtsCount: Int,
        val paymentsCount: Int,
        val newCursorIso: String?,
    )

    private suspend fun pullRemoteDelta(sinceIso: String?): DeltaPullOutcome {
        val allRemoteDebts = mutableListOf<RemoteDebtDto>()
        val allRemotePayments = mutableListOf<RemotePaymentDto>()

        var debtOffset = 0L
        while (true) {
            val page = executeWithBackoff {
                sdkClient.pullDebtsDelta(
                    sinceIso = sinceIso,
                    limit = PULL_PAGE_SIZE.toLong(),
                    offset = debtOffset,
                )
            }
            if (page.isEmpty()) break
            allRemoteDebts.addAll(page)
            if (page.size < PULL_PAGE_SIZE) break
            debtOffset += page.size
        }

        var paymentOffset = 0L
        while (true) {
            val page = executeWithBackoff {
                sdkClient.pullPaymentsDelta(
                    sinceIso = sinceIso,
                    limit = PULL_PAGE_SIZE.toLong(),
                    offset = paymentOffset,
                )
            }
            if (page.isEmpty()) break
            allRemotePayments.addAll(page)
            if (page.size < PULL_PAGE_SIZE) break
            paymentOffset += page.size
        }

        if (allRemoteDebts.isNotEmpty() || allRemotePayments.isNotEmpty()) {
            debtDao.applyRemoteDelta(
                remoteDebts = allRemoteDebts.map { it.toLocalEntity() },
                remotePayments = allRemotePayments.map { it.toMergeItem() },
            )
        }

        var highWater: String? = sinceIso
        allRemoteDebts.forEach { highWater = IsoTimestampUtils.maxIso(highWater, it.updatedAt) }
        allRemotePayments.forEach { highWater = IsoTimestampUtils.maxIso(highWater, it.updatedAt) }

        return DeltaPullOutcome(
            debtsCount = allRemoteDebts.size,
            paymentsCount = allRemotePayments.size,
            newCursorIso = highWater,
        )
    }

    private suspend fun <T> executeWithBackoff(
        maxAttempts: Int = MAX_RETRY_ATTEMPTS,
        block: suspend () -> T,
    ): T {
        var attempt = 0
        var delayMs = INITIAL_BACKOFF_MS
        while (true) {
            attempt++
            try {
                return block()
            } catch (rest: RestException) {
                val code = rest.statusCode
                val shouldRetry = (code == 429 || code >= 500) && attempt < maxAttempts
                if (!shouldRetry) throw rest
            } catch (io: IOException) {
                if (attempt >= maxAttempts) throw io
            }

            val jitter = Random.nextLong(0L, 400L)
            delay(delayMs + jitter)
            delayMs *= 2
        }
    }

    private fun mapFriendlyError(err: Exception): String {
        return when (err) {
            is RestException -> when (err.statusCode) {
                401, 403 -> "Permiso denegado en Supabase (HTTP ${err.statusCode}). Revisa las políticas RLS."
                404 -> "No se encontraron las tablas debts/payments en Supabase."
                else -> "Error de Supabase (HTTP ${err.statusCode}): ${err.error}"
            }
            is IOException -> "Error de red al conectar con Supabase."
            else -> err.message ?: "Error al sincronizar con Supabase."
        }
    }

    private fun buildFriendlyReportMessage(report: SyncReport): String {
        if (report.totalChanged == 0) return "Todo está actualizado."
        val parts = mutableListOf<String>()
        val pushed = report.pushedDebts + report.pushedPayments
        val pulled = report.pulledDebts + report.pulledPayments
        if (pushed > 0) parts.add("$pushed enviados")
        if (pulled > 0) parts.add("$pulled recibidos")
        return "Sincronizado (${parts.joinToString(", ")})."
    }

    companion object {
        const val PERSONAL_OWNER_KEY = "personal-cloud-mode"
        const val DEBOUNCE_PUSH_MS = 800L
        const val REALTIME_PULL_DEBOUNCE_MS = 400L
        const val SELF_ECHO_WINDOW_MS = 2_500L
        const val MIN_PULL_COOLDOWN_MS = 15_000L
        const val BATCH_SIZE = 100
        const val PULL_PAGE_SIZE = 500
        private const val MAX_RETRY_ATTEMPTS = 3
        private const val INITIAL_BACKOFF_MS = 1_500L
        private const val CLOCK_SKEW_OVERLAP_MS = 5_000L
        private const val TOMBSTONE_RETENTION_MS = 30L * 24L * 60L * 60L * 1000L
    }
}
