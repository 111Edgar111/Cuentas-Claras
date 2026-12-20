package com.example.data.remote

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.IDToken
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.realtime.RealtimeChannel
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

/**
 * Official Supabase Android/Kotlin SDK client (io.github.jan-tennert.supabase).
 * Powered by Auth (Google IDToken via Credential Manager) + Postgrest + Realtime.
 * Initialized asynchronously on Dispatchers.IO so cold start never blocks the main UI thread.
 */
class SupabaseSdkClient {

    private val initScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var initializedClient: SupabaseClient? = null

    private val _sessionStatus = MutableStateFlow<SessionStatus>(
        if (SupabaseConfig.isConfigured) SessionStatus.Initializing
        else SessionStatus.NotAuthenticated(isSignOut = false)
    )
    val sessionStatus: StateFlow<SessionStatus> = _sessionStatus.asStateFlow()

    init {
        if (SupabaseConfig.isConfigured) {
            initScope.launch {
                val created = runCatching { getOrCreateClient() }.getOrNull()
                if (created != null) {
                    created.auth.sessionStatus.collect { status ->
                        _sessionStatus.value = status
                    }
                } else {
                    _sessionStatus.value = SessionStatus.NotAuthenticated(isSignOut = false)
                }
            }
        }
    }

    val client: SupabaseClient?
        get() = getOrCreateClient()

    @Synchronized
    private fun getOrCreateClient(): SupabaseClient? {
        initializedClient?.let { return it }
        if (!SupabaseConfig.isConfigured) return null
        return createSupabaseClient(
            supabaseUrl = SupabaseConfig.rawUrl,
            supabaseKey = SupabaseConfig.anonKey,
        ) {
            httpEngine = OkHttp.create()
            install(Auth)
            install(Postgrest)
            install(Realtime)
        }.also { initializedClient = it }
    }

    fun currentUserId(): String? = initializedClient?.auth?.currentUserOrNull()?.id

    fun currentUserEmail(): String? = initializedClient?.auth?.currentUserOrNull()?.email

    fun currentUserDisplayName(): String? {
        val meta = initializedClient?.auth?.currentUserOrNull()?.userMetadata ?: return null
        return meta["full_name"]?.jsonPrimitive?.contentOrNull
            ?: meta["name"]?.jsonPrimitive?.contentOrNull
    }

    fun currentUserAvatarUrl(): String? {
        val meta = initializedClient?.auth?.currentUserOrNull()?.userMetadata ?: return null
        return meta["avatar_url"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: meta["picture"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
    }

    suspend fun signInWithGoogleIdToken(idToken: String, rawNonce: String?) {
        val supabase = requireClient()
        supabase.auth.signInWith(IDToken) {
            this.idToken = idToken
            this.provider = Google
            if (!rawNonce.isNullOrBlank()) {
                this.nonce = rawNonce
            }
        }
    }

    suspend fun signOut() {
        client?.auth?.signOut()
    }

    suspend fun upsertDebts(debts: List<RemoteDebtDto>) {
        val supabase = requireClient()
        if (debts.isEmpty()) return
        supabase.from("debts").upsert(debts) {
            onConflict = "id"
        }
    }

    suspend fun upsertPayments(payments: List<RemotePaymentDto>) {
        val supabase = requireClient()
        if (payments.isEmpty()) return
        supabase.from("payments").upsert(payments) {
            onConflict = "id"
        }
    }

    suspend fun pullDebtsDelta(
        sinceIso: String?,
        limit: Long,
        offset: Long,
    ): List<RemoteDebtDto> {
        val supabase = requireClient()
        return supabase.from("debts").select {
            if (!sinceIso.isNullOrBlank()) {
                filter {
                    gt("updated_at", sinceIso)
                }
            }
            order("updated_at", Order.ASCENDING)
            range(offset until (offset + limit))
        }.decodeList<RemoteDebtDto>()
    }

    suspend fun pullPaymentsDelta(
        sinceIso: String?,
        limit: Long,
        offset: Long,
    ): List<RemotePaymentDto> {
        val supabase = requireClient()
        return supabase.from("payments").select {
            if (!sinceIso.isNullOrBlank()) {
                filter {
                    gt("updated_at", sinceIso)
                }
            }
            order("updated_at", Order.ASCENDING)
            range(offset until (offset + limit))
        }.decodeList<RemotePaymentDto>()
    }

    fun createRealtimeChannel(channelName: String = "cuentas-claras-user"): RealtimeChannel? {
        val supabase = client ?: return null
        return supabase.channel(channelName)
    }

    fun observeTableChanges(channel: RealtimeChannel): Flow<PostgresAction> {
        val debtChanges = channel.postgresChangeFlow<PostgresAction>(schema = "public") {
            table = "debts"
        }
        val paymentChanges = channel.postgresChangeFlow<PostgresAction>(schema = "public") {
            table = "payments"
        }
        return merge(debtChanges, paymentChanges)
    }

    private fun requireClient(): SupabaseClient =
        client ?: throw IllegalStateException("Supabase no está configurado en .env")
}
