package com.example.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import retrofit2.Response

sealed class AuthResult {
    data class Authenticated(val session: SupabaseSession) : AuthResult()
    data class EmailConfirmationPending(val email: String) : AuthResult()
    data class Failure(val message: String) : AuthResult()
}

class SupabaseAuthManager(
    private val clientProvider: SupabaseClientProvider,
    private val tokenStore: SecureTokenStore,
) {
    private val refreshMutex = Mutex()
    private val _session = MutableStateFlow(tokenStore.loadSession())
    val session: StateFlow<SupabaseSession?> = _session.asStateFlow()

    val currentSession: SupabaseSession?
        get() = _session.value

    val isConfigured: Boolean
        get() = SupabaseConfig.isConfigured

    suspend fun signIn(email: String, password: String): AuthResult = withContext(Dispatchers.IO) {
        val api = clientProvider.authApi
            ?: return@withContext AuthResult.Failure("Configura SUPABASE_URL y SUPABASE_ANON_KEY en Secrets de AI Studio.")

        runCatching {
            val response = api.signInWithPassword(
                apiKey = SupabaseConfig.anonKey,
                body = AuthCredentialsRequest(email = email.trim(), password = password),
            )
            handleAuthResponse(response, fallbackEmail = email.trim())
        }.getOrElse {
            AuthResult.Failure("No se pudo conectar con Supabase. Revisa tu conexión a internet.")
        }
    }

    suspend fun signUp(email: String, password: String): AuthResult = withContext(Dispatchers.IO) {
        val api = clientProvider.authApi
            ?: return@withContext AuthResult.Failure("Configura SUPABASE_URL y SUPABASE_ANON_KEY en Secrets de AI Studio.")

        runCatching {
            val response = api.signUp(
                apiKey = SupabaseConfig.anonKey,
                body = AuthCredentialsRequest(email = email.trim(), password = password),
            )
            handleAuthResponse(response, fallbackEmail = email.trim(), isSignUp = true)
        }.getOrElse {
            AuthResult.Failure("No se pudo crear la cuenta. Revisa tu conexión a internet.")
        }
    }

    /**
     * Returns a valid access token, refreshing once under a single-flight Mutex only if expiring.
     */
    suspend fun getValidSession(): Result<SupabaseSession> = withContext(Dispatchers.IO) {
        val current = _session.value
            ?: return@withContext Result.failure(IllegalStateException("Sesión no iniciada"))

        if (!current.isExpiringSoon()) {
            return@withContext Result.success(current)
        }

        refreshMutex.withLock {
            // Double-check after acquiring lock so concurrent callers reuse the freshly refreshed JWT
            val latest = _session.value
                ?: return@withContext Result.failure(IllegalStateException("Sesión cerrada"))
            if (!latest.isExpiringSoon()) {
                return@withContext Result.success(latest)
            }

            val api = clientProvider.authApi
                ?: return@withContext Result.failure(IllegalStateException("Supabase no configurado"))

            try {
                val resp = api.refreshToken(
                    apiKey = SupabaseConfig.anonKey,
                    body = RefreshTokenRequest(latest.refreshToken),
                )
                if (resp.isSuccessful) {
                    val body = resp.body()
                    val access = body?.accessToken
                    val refresh = body?.refreshToken ?: latest.refreshToken
                    val expiresIn = body?.expiresIn ?: 3600L
                    if (!access.isNullOrBlank()) {
                        val updated = SupabaseSession(
                            accessToken = access,
                            refreshToken = refresh,
                            expiresAtMillis = System.currentTimeMillis() + (expiresIn * 1000L),
                            userId = body.user?.id ?: latest.userId,
                            email = body.user?.email ?: latest.email,
                        )
                        tokenStore.saveSession(updated)
                        _session.value = updated
                        return@withLock Result.success(updated)
                    }
                }
                if (resp.code() in listOf(400, 401, 403)) {
                    tokenStore.clearSession()
                    _session.value = null
                    Result.failure(IllegalStateException("Tu sesión expiró. Vuelve a iniciar sesión."))
                } else {
                    Result.failure(IllegalStateException("Error al renovar sesión (${resp.code()})."))
                }
            } catch (err: Exception) {
                Result.failure(err)
            }
        }
    }

    suspend fun signOut() = withContext(Dispatchers.IO) {
        val current = _session.value
        val api = clientProvider.authApi
        if (current != null && api != null) {
            runCatching {
                api.logout(
                    apiKey = SupabaseConfig.anonKey,
                    bearerToken = "Bearer ${current.accessToken}",
                )
            }
        }
        tokenStore.clearSession()
        _session.value = null
    }

    private fun handleAuthResponse(
        response: Response<SupabaseAuthResponse>,
        fallbackEmail: String,
        isSignUp: Boolean = false,
    ): AuthResult {
        if (!response.isSuccessful) {
            val rawError = response.errorBody()?.string()
            val parsedError = rawError?.let {
                runCatching { clientProvider.errorAdapter.fromJson(it)?.bestMessage() }.getOrNull()
            }
            val friendly = translateAuthError(parsedError, response.code())
            return AuthResult.Failure(friendly)
        }

        val body = response.body()
        val access = body?.accessToken
        val refresh = body?.refreshToken
        val userId = body?.user?.id

        if (access.isNullOrBlank() || refresh.isNullOrBlank() || userId.isNullOrBlank()) {
            return if (isSignUp) {
                AuthResult.EmailConfirmationPending(fallbackEmail)
            } else {
                AuthResult.Failure("Respuesta de autenticación incompleta.")
            }
        }

        val expiresIn = body.expiresIn ?: 3600L
        val session = SupabaseSession(
            accessToken = access,
            refreshToken = refresh,
            expiresAtMillis = System.currentTimeMillis() + (expiresIn * 1000L),
            userId = userId,
            email = body.user.email ?: fallbackEmail,
        )
        tokenStore.saveSession(session)
        _session.value = session
        return AuthResult.Authenticated(session)
    }

    private fun translateAuthError(raw: String?, code: Int): String {
        val lower = raw?.lowercase().orEmpty()
        return when {
            "invalid login credentials" in lower -> "Correo o contraseña incorrectos."
            "email not confirmed" in lower -> "Confirma tu correo electrónico antes de iniciar sesión."
            "user already registered" in lower -> "Este correo ya está registrado. Intenta iniciar sesión."
            "password should be at least" in lower -> "La contraseña debe tener al menos 6 caracteres."
            code == 429 -> "Demasiados intentos. Espera un momento e intenta de nuevo."
            !raw.isNullOrBlank() -> raw
            else -> "Error de autenticación (código $code)."
        }
    }
}
