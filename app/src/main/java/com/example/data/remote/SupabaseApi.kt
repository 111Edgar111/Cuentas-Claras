package com.example.data.remote

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

interface SupabaseAuthApi {
    @POST("auth/v1/signup")
    suspend fun signUp(
        @Header("apikey") apiKey: String,
        @Body body: AuthCredentialsRequest,
    ): Response<SupabaseAuthResponse>

    @POST("auth/v1/token?grant_type=password")
    suspend fun signInWithPassword(
        @Header("apikey") apiKey: String,
        @Body body: AuthCredentialsRequest,
    ): Response<SupabaseAuthResponse>

    @POST("auth/v1/token?grant_type=refresh_token")
    suspend fun refreshToken(
        @Header("apikey") apiKey: String,
        @Body body: RefreshTokenRequest,
    ): Response<SupabaseAuthResponse>

    @POST("auth/v1/logout")
    suspend fun logout(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearerToken: String,
    ): Response<Unit>
}

interface SupabaseRestApi {
    /**
     * Bulk idempotent upsert (PostgREST Prefer: resolution=merge-duplicates,return=minimal).
     * Pushes N local changes in ONE single HTTP request without echoing the payload back.
     */
    @POST("rest/v1/debts?on_conflict=id")
    suspend fun upsertDebts(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearerToken: String,
        @Header("Prefer") prefer: String = "resolution=merge-duplicates,return=minimal",
        @Body debts: List<RemoteDebtDto>,
    ): Response<Unit>

    @POST("rest/v1/payments?on_conflict=id")
    suspend fun upsertPayments(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearerToken: String,
        @Header("Prefer") prefer: String = "resolution=merge-duplicates,return=minimal",
        @Body payments: List<RemotePaymentDto>,
    ): Response<Unit>

    /**
     * Delta pull using indexed (user_id, updated_at) cursor & pagination.
     * Passing updatedAfterFilter = "gt.<ISO>" fetches ONLY rows changed since last sync.
     */
    @GET("rest/v1/debts")
    suspend fun pullDebtsDelta(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearerToken: String,
        @Query("select") select: String = "*",
        @Query("updated_at") updatedAfterFilter: String? = null,
        @Query("order") order: String = "updated_at.asc",
        @Query("limit") limit: Int = 500,
        @Query("offset") offset: Int = 0,
    ): Response<List<RemoteDebtDto>>

    @GET("rest/v1/payments")
    suspend fun pullPaymentsDelta(
        @Header("apikey") apiKey: String,
        @Header("Authorization") bearerToken: String,
        @Query("select") select: String = "*",
        @Query("updated_at") updatedAfterFilter: String? = null,
        @Query("order") order: String = "updated_at.asc",
        @Query("limit") limit: Int = 500,
        @Query("offset") offset: Int = 0,
    ): Response<List<RemotePaymentDto>>
}

class SupabaseClientProvider {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .retryOnConnectionFailure(false) // Managed explicitly via exponential backoff in SyncEngine
        .build()

    val errorAdapter = moshi.adapter(SupabaseErrorResponse::class.java)

    private val retrofit: Retrofit? by lazy {
        if (!SupabaseConfig.isConfigured) return@lazy null
        Retrofit.Builder()
            .baseUrl(SupabaseConfig.normalizedBaseUrl())
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
    }

    val authApi: SupabaseAuthApi?
        get() = retrofit?.create(SupabaseAuthApi::class.java)

    val restApi: SupabaseRestApi?
        get() = retrofit?.create(SupabaseRestApi::class.java)
}
