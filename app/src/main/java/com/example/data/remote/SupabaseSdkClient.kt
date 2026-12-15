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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.merge
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

/**
 * Official Supabase Android/Kotlin SDK client (io.github.jan-tennert.supabase).
 * Powered by Auth (Google IDToken via Credential Manager) + Postgrest + Realtime.
 */
class SupabaseSdkClient {

    val client: SupabaseClient? by lazy {
        if (!SupabaseConfig.isConfigured) return@lazy null
        createSupabaseClient(
            supabaseUrl = SupabaseConfig.rawUrl,
            supabaseKey = SupabaseConfig.anonKey,
        ) {
            httpEngine = OkHttp.create()
            install(Auth)
            install(Postgrest)
            install(Realtime)
        }
    }

    val sessionStatus: StateFlow<SessionStatus>
        get() = client?.auth?.sessionStatus
            ?: MutableStateFlow(SessionStatus.NotAuthenticated(isSignOut = false))

    fun currentUserId(): String? = client?.auth?.currentUserOrNull()?.id

    fun currentUserEmail(): String? = client?.auth?.currentUserOrNull()?.email

    fun currentUserDisplayName(): String? {
        val meta = client?.auth?.currentUserOrNull()?.userMetadata ?: return null
        return meta["full_name"]?.jsonPrimitive?.contentOrNull
            ?: meta["name"]?.jsonPrimitive?.contentOrNull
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
