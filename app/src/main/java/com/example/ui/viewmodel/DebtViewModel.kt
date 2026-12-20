package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.backup.ParsedBackup
import com.example.data.local.AppThemeMode
import com.example.data.local.DebtCategory
import com.example.data.local.DebtDirection
import com.example.data.local.DebtEntity
import com.example.data.local.DebtWithPayments
import com.example.data.local.PaymentEntity
import com.example.data.local.PaymentMethod
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.remote.AuthResult
import com.example.data.remote.GoogleCredentialHelper
import com.example.data.remote.SupabaseAuthManager
import com.example.data.remote.SupabaseSdkClient
import com.example.data.repository.DebtRepository
import io.github.jan.supabase.auth.status.SessionStatus
import com.example.data.sync.CloudSyncSummary
import com.example.data.sync.SupabaseSyncEngine
import com.example.data.sync.SyncReport
import com.example.util.AppNotificationCenter
import com.example.util.DebtScheduleCalculator
import com.example.util.DebtScheduleInfo
import com.example.util.PaymentUrgency
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.Normalizer

enum class DebtFilter(val label: String) {
    TODAS("Todas"),
    PERSONAS("Personas"),
    INSTITUCIONES("Instituciones"),
    LIQUIDADAS("Liquidadas"),
}

data class DebtDisplayItem(
    val data: DebtWithPayments,
    val schedule: DebtScheduleInfo,
)

data class CreditorDebtGroup(
    val groupKey: String,
    val displayName: String,
    val category: DebtCategory,
    val items: List<DebtDisplayItem>,
    val totalRemaining: Double,
    val totalOriginal: Double,
    val totalPaid: Double,
    val isAllSettled: Boolean,
    val highestUrgency: PaymentUrgency,
) {
    val progress: Float
        get() = if (totalOriginal > 0.0) {
            (totalPaid / totalOriginal).toFloat().coerceIn(0f, 1f)
        } else if (isAllSettled) 1f else 0f
}

internal fun normalizeCreditorKey(raw: String): String {
    val collapsed = raw.trim().replace(Regex("\\s+"), " ").lowercase()
    val nfd = Normalizer.normalize(collapsed, Normalizer.Form.NFD)
    return nfd.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
}

data class RecentActivityItem(
    val paymentId: Long,
    val debtId: Long,
    val creditorName: String,
    val debtTitle: String,
    val amount: Double,
    val dateMillis: Long,
    val paymentMethod: PaymentMethod,
    val isReceivable: Boolean,
)

data class DashboardUiState(
    val isLoading: Boolean = true,
    val selectedDirection: DebtDirection = DebtDirection.YO_DEBO,
    val selectedFilter: DebtFilter = DebtFilter.TODAS,
    val totalToPay: Double = 0.0,
    val totalToCollect: Double = 0.0,
    val toPayActiveCount: Int = 0,
    val toCollectActiveCount: Int = 0,
    val totalPending: Double = 0.0,
    val personasPending: Double = 0.0,
    val institucionesPending: Double = 0.0,
    val totalOriginalActive: Double = 0.0,
    val totalPaidActive: Double = 0.0,
    val activeCount: Int = 0,
    val settledCount: Int = 0,
    val totalDebtCount: Int = 0,
    val totalPaymentCount: Int = 0,
    val personasActiveCount: Int = 0,
    val institucionesActiveCount: Int = 0,
    val overdueItems: List<DebtDisplayItem> = emptyList(),
    val upcomingItems: List<DebtDisplayItem> = emptyList(),
    val filteredDebts: List<DebtDisplayItem> = emptyList(),
    val groupedDebts: List<CreditorDebtGroup> = emptyList(),
    val settledItems: List<DebtDisplayItem> = emptyList(),
    val recentActivity: List<RecentActivityItem> = emptyList(),
    val knownPeopleNames: List<String> = emptyList(),
    val knownInstitutionNames: List<String> = emptyList(),
) {
    val netBalance: Double get() = totalToCollect - totalToPay
}

class DebtViewModel(
    private val repository: DebtRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val authManager: SupabaseAuthManager,
    private val sdkClient: SupabaseSdkClient,
    private val syncEngine: SupabaseSyncEngine,
) : ViewModel() {

    val authSessionStatus: StateFlow<SessionStatus> = sdkClient.sessionStatus

    private val _devBypassAuth = MutableStateFlow(BuildConfig.DEV_BYPASS_AUTH)
    val devBypassAuth: StateFlow<Boolean> = _devBypassAuth

    fun enterDevMode() {
        if (BuildConfig.DEV_BYPASS_AUTH) {
            _devBypassAuth.value = true
        }
    }

    fun currentUserEmail(): String? = sdkClient.currentUserEmail()
        ?: if (BuildConfig.DEV_BYPASS_AUTH && _devBypassAuth.value) "Modo desarrollo (local)" else null
    fun currentUserDisplayName(): String? = sdkClient.currentUserDisplayName()
        ?: if (BuildConfig.DEV_BYPASS_AUTH && _devBypassAuth.value) "Desarrollador" else null
    fun currentUserAvatarUrl(): String? = sdkClient.currentUserAvatarUrl()

    private val _selectedDirection = MutableStateFlow(DebtDirection.YO_DEBO)
    private val _selectedFilter = MutableStateFlow(DebtFilter.TODAS)

    private val appErrorHandler = CoroutineExceptionHandler { _, throwable ->
        AppNotificationCenter.notifyError(
            title = "Error interno de la aplicación",
            message = throwable.localizedMessage ?: "Ocurrió un error inesperado al procesar la operación.",
            canRetry = false,
        )
    }

    val themeMode: StateFlow<AppThemeMode> = preferencesRepository.themeMode.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppThemeMode.SYSTEM,
    )

    val cloudSyncSummary: StateFlow<CloudSyncSummary> = syncEngine.syncSummary

    val dashboardState: StateFlow<DashboardUiState> = combine(
        repository.allDebtsWithPayments,
        _selectedDirection,
        _selectedFilter,
    ) { allDebts, direction, filter ->
        val now = System.currentTimeMillis()
        val allDisplayItems = allDebts.map { item ->
            DebtDisplayItem(
                data = item,
                schedule = DebtScheduleCalculator.calculate(item, now),
            )
        }

        val toPayActive = allDisplayItems.filter { it.data.debt.direction == DebtDirection.YO_DEBO && !it.data.isSettled }
        val toCollectActive = allDisplayItems.filter { it.data.debt.direction == DebtDirection.ME_DEBEN && !it.data.isSettled }
        val totalToPay = toPayActive.sumOf { it.data.remainingBalance }
        val totalToCollect = toCollectActive.sumOf { it.data.remainingBalance }

        val displayItems = allDisplayItems.filter { it.data.debt.direction == direction }
        val activeItems = displayItems.filter { !it.data.isSettled }
        val settledItems = displayItems.filter { it.data.isSettled }

        val personasPending = activeItems
            .filter { it.data.debt.category == DebtCategory.PERSONA }
            .sumOf { it.data.remainingBalance }

        val institucionesPending = activeItems
            .filter { it.data.debt.category == DebtCategory.INSTITUCION }
            .sumOf { it.data.remainingBalance }

        val overdue = activeItems
            .filter { it.schedule.urgency == PaymentUrgency.OVERDUE }
            .sortedBy { it.schedule.daysUntilDue ?: 0 }

        val upcoming = activeItems
            .filter {
                it.schedule.urgency == PaymentUrgency.DUE_TODAY ||
                    it.schedule.urgency == PaymentUrgency.UPCOMING_7_DAYS ||
                    it.schedule.urgency == PaymentUrgency.UPCOMING_15_DAYS
            }
            .sortedBy { it.schedule.daysUntilDue ?: Int.MAX_VALUE }

        val filtered = when (filter) {
            DebtFilter.TODAS -> activeItems
            DebtFilter.PERSONAS -> activeItems.filter { it.data.debt.category == DebtCategory.PERSONA }
            DebtFilter.INSTITUCIONES -> activeItems.filter { it.data.debt.category == DebtCategory.INSTITUCION }
            DebtFilter.LIQUIDADAS -> settledItems
        }.sortedWith(
            compareBy<DebtDisplayItem> { it.data.isSettled }
                .thenBy { urgencyRank(it.schedule.urgency) }
                .thenBy { it.schedule.daysUntilDue ?: Int.MAX_VALUE }
                .thenByDescending { it.data.debt.createdAtMillis }
        )

        val sortedSettled = settledItems.sortedByDescending { it.data.debt.updatedAtMillis }

        val grouped = filtered
            .groupBy { normalizeCreditorKey(it.data.debt.creditorName) }
            .map { (key, groupItems) ->
                val first = groupItems.first()
                val totalOriginal = groupItems.sumOf { it.data.debt.totalAmount }
                val totalPaid = groupItems.sumOf { it.data.totalPaid }
                val totalRemaining = groupItems.sumOf { it.data.remainingBalance }
                val highestUrgency = groupItems.minByOrNull { urgencyRank(it.schedule.urgency) }?.schedule?.urgency
                    ?: PaymentUrgency.ON_TRACK
                CreditorDebtGroup(
                    groupKey = key,
                    displayName = first.data.debt.creditorName.trim(),
                    category = first.data.debt.category,
                    items = groupItems,
                    totalRemaining = totalRemaining,
                    totalOriginal = totalOriginal,
                    totalPaid = totalPaid,
                    isAllSettled = groupItems.all { it.data.isSettled },
                    highestUrgency = highestUrgency,
                )
            }

        val knownPeople = allDebts
            .filter { it.debt.category == DebtCategory.PERSONA }
            .map { it.debt.creditorName.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { normalizeCreditorKey(it) }
            .sortedBy { it.lowercase() }

        val knownInstitutions = allDebts
            .filter { it.debt.category == DebtCategory.INSTITUCION }
            .map { it.debt.creditorName.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { normalizeCreditorKey(it) }
            .sortedBy { it.lowercase() }

        val recentActivity = allDebts
            .asSequence()
            .filter { it.debt.direction == direction }
            .flatMap { debtWithPayments ->
                debtWithPayments.activePayments.asSequence().map { payment ->
                    RecentActivityItem(
                        paymentId = payment.id,
                        debtId = debtWithPayments.debt.id,
                        creditorName = debtWithPayments.debt.creditorName.trim(),
                        debtTitle = debtWithPayments.debt.title.trim(),
                        amount = payment.amount,
                        dateMillis = payment.paymentDateMillis,
                        paymentMethod = payment.paymentMethod,
                        isReceivable = debtWithPayments.debt.direction == DebtDirection.ME_DEBEN,
                    )
                }
            }
            .sortedWith(
                compareByDescending<RecentActivityItem> { it.dateMillis }
                    .thenByDescending { it.paymentId }
            )
            .take(5)
            .toList()

        DashboardUiState(
            isLoading = false,
            selectedDirection = direction,
            selectedFilter = filter,
            totalToPay = totalToPay,
            totalToCollect = totalToCollect,
            toPayActiveCount = toPayActive.size,
            toCollectActiveCount = toCollectActive.size,
            totalPending = personasPending + institucionesPending,
            personasPending = personasPending,
            institucionesPending = institucionesPending,
            totalOriginalActive = activeItems.sumOf { it.data.debt.totalAmount },
            totalPaidActive = activeItems.sumOf { it.data.totalPaid },
            activeCount = activeItems.size,
            settledCount = settledItems.size,
            totalDebtCount = allDebts.size,
            totalPaymentCount = allDebts.sumOf { it.activePayments.size },
            personasActiveCount = activeItems.count { it.data.debt.category == DebtCategory.PERSONA },
            institucionesActiveCount = activeItems.count { it.data.debt.category == DebtCategory.INSTITUCION },
            overdueItems = overdue,
            upcomingItems = upcoming,
            filteredDebts = filtered,
            groupedDebts = grouped,
            settledItems = sortedSettled,
            recentActivity = recentActivity,
            knownPeopleNames = knownPeople,
            knownInstitutionNames = knownInstitutions,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DashboardUiState(isLoading = true),
    )

    fun onAppForeground() {
        syncEngine.syncIfStale()
        syncEngine.startRealtime()
    }

    fun onAppBackground() {
        syncEngine.stopRealtime()
    }

    fun selectDirection(direction: DebtDirection) {
        if (_selectedDirection.value != direction) {
            _selectedDirection.value = direction
            _selectedFilter.value = DebtFilter.TODAS
        }
    }

    fun selectFilter(filter: DebtFilter) {
        _selectedFilter.value = filter
    }

    fun observeDebt(debtId: Long): Flow<DebtWithPayments?> = repository.observeDebt(debtId)

    fun saveDebt(debt: DebtEntity, onSaved: (Long) -> Unit = {}) {
        viewModelScope.launch(appErrorHandler) {
            val id = repository.saveDebt(debt)
            onSaved(id)
        }
    }

    fun deleteDebt(debtId: Long, onDeleted: () -> Unit = {}) {
        viewModelScope.launch(appErrorHandler) {
            repository.deleteDebt(debtId)
            onDeleted()
        }
    }

    fun savePayment(payment: PaymentEntity, onSaved: () -> Unit = {}) {
        viewModelScope.launch(appErrorHandler) {
            repository.savePayment(payment)
            onSaved()
        }
    }

    fun deletePayment(paymentId: Long) {
        viewModelScope.launch(appErrorHandler) {
            repository.deletePayment(paymentId)
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(mode)
        }
    }

    fun setAutoSyncEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setAutoSyncEnabled(enabled)
            if (enabled) {
                syncEngine.syncIfStale()
                syncEngine.startRealtime()
            } else {
                syncEngine.stopRealtime()
            }
        }
    }

    fun signInSupabase(email: String, password: String, onResult: (AuthResult) -> Unit) {
        viewModelScope.launch {
            val result = authManager.signIn(email, password)
            onResult(result)
            if (result is AuthResult.Authenticated) {
                syncEngine.syncNow(forcePull = true)
            }
        }
    }

    fun signUpSupabase(email: String, password: String, onResult: (AuthResult) -> Unit) {
        viewModelScope.launch {
            val result = authManager.signUp(email, password)
            onResult(result)
            if (result is AuthResult.Authenticated) {
                syncEngine.syncNow(forcePull = true)
            }
        }
    }

    fun signInWithGoogle(
        idToken: String,
        rawNonce: String?,
        onDone: (Result<Unit>) -> Unit,
    ) {
        viewModelScope.launch {
            val result = runCatching {
                sdkClient.signInWithGoogleIdToken(idToken = idToken, rawNonce = rawNonce)
            }
            onDone(result)
            if (result.isSuccess) {
                syncEngine.syncNow(forcePull = true, pushOnlyIfFresh = false)
                syncEngine.startRealtime()
            }
        }
    }

    fun signOutGoogle(context: android.content.Context, onDone: () -> Unit = {}) {
        viewModelScope.launch(appErrorHandler) {
            _devBypassAuth.value = false
            syncEngine.clearLocalCacheForSignOut()
            runCatching { sdkClient.signOut() }
            GoogleCredentialHelper.clearCredentialState(context)
            onDone()
        }
    }

    fun signOutSupabase(onDone: () -> Unit) {
        viewModelScope.launch {
            syncEngine.clearLocalCacheForSignOut()
            runCatching { sdkClient.signOut() }
            authManager.signOut()
            onDone()
        }
    }

    fun syncNow(onDone: (Result<SyncReport>) -> Unit) {
        viewModelScope.launch {
            val result = syncEngine.syncNow(forcePull = true, pushOnlyIfFresh = false)
            onDone(result)
        }
    }

    suspend fun exportBackupJson(): String = repository.exportBackupJson()

    fun parseBackupJson(json: String): Result<ParsedBackup> = repository.parseBackupJson(json)

    fun restoreBackup(parsed: ParsedBackup, replaceExisting: Boolean, onDone: () -> Unit) {
        viewModelScope.launch {
            repository.restoreBackup(parsed, replaceExisting)
            onDone()
        }
    }

    fun loadSampleDebts(onDone: () -> Unit) {
        viewModelScope.launch {
            repository.insertSampleDebts()
            onDone()
        }
    }

    fun clearAllData(onDone: () -> Unit) {
        viewModelScope.launch {
            repository.clearAllData()
            onDone()
        }
    }

    private fun urgencyRank(urgency: PaymentUrgency): Int = when (urgency) {
        PaymentUrgency.OVERDUE -> 0
        PaymentUrgency.DUE_TODAY -> 1
        PaymentUrgency.UPCOMING_7_DAYS -> 2
        PaymentUrgency.UPCOMING_15_DAYS -> 3
        PaymentUrgency.ON_TRACK -> 4
        PaymentUrgency.SETTLED -> 5
    }
}

class DebtViewModelFactory(
    private val repository: DebtRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val authManager: SupabaseAuthManager,
    private val sdkClient: SupabaseSdkClient,
    private val syncEngine: SupabaseSyncEngine,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(DebtViewModel::class.java)) {
            return DebtViewModel(repository, preferencesRepository, authManager, sdkClient, syncEngine) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
