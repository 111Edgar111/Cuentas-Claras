package com.example.data.remote

import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import java.security.MessageDigest
import java.util.UUID

data class GoogleIdTokenResult(
    val idToken: String,
    val rawNonce: String,
)

/**
 * Modern 1-Tap Google Sign-In using Android Credential Manager (androidx.credentials + googleid).
 */
object GoogleCredentialHelper {

    suspend fun requestGoogleIdToken(activityContext: Context): Result<GoogleIdTokenResult> {
        val webClientId = SupabaseConfig.googleWebClientId
        if (webClientId.isBlank()) {
            return Result.failure(
                IllegalStateException("Falta configurar GOOGLE_WEB_CLIENT_ID en .env")
            )
        }

        return try {
            val rawNonce = UUID.randomUUID().toString()
            val hashedNonce = sha256Hex(rawNonce)

            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(webClientId)
                .setAutoSelectEnabled(true)
                .setNonce(hashedNonce)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()

            val credentialManager = CredentialManager.create(activityContext)
            val response = credentialManager.getCredential(
                request = request,
                context = activityContext,
            )

            val credential = response.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
                Result.success(GoogleIdTokenResult(idToken = googleCred.idToken, rawNonce = rawNonce))
            } else {
                Result.failure(IllegalStateException("Tipo de credencial de Google no compatible."))
            }
        } catch (_: GetCredentialCancellationException) {
            Result.failure(IllegalStateException("Inicio de sesión cancelado."))
        } catch (_: NoCredentialException) {
            Result.failure(
                IllegalStateException("No se encontró ninguna cuenta de Google en este dispositivo. Agrega una cuenta en los ajustes de Android.")
            )
        } catch (err: Exception) {
            Result.failure(
                IllegalStateException(err.localizedMessage ?: "No se pudo iniciar sesión con Google.", err)
            )
        }
    }

    suspend fun clearCredentialState(context: Context) {
        runCatching {
            CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
        }
    }

    private fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
