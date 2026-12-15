package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.remote.GoogleCredentialHelper
import com.example.ui.components.LiquidGlassBackdrop
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.LocalLiquidBackdrop
import com.example.ui.components.liquid.LiquidButton
import com.example.ui.theme.debtColors
import com.example.util.AppNotificationCenter
import kotlinx.coroutines.launch

@Composable
fun WelcomeAuthScreen(
    onSignInWithGoogleToken: (idToken: String, rawNonce: String?, onDone: (Result<Unit>) -> Unit) -> Unit,
    onEnterDevMode: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val semantic = MaterialTheme.debtColors
    var isLoading by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
    ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center,
            ) {
                LiquidGlassSurface(
                    shape = RoundedCornerShape(30.dp),
                    elevation = 14.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 420.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 30.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalanceWallet,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(44.dp),
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Lleva el control de lo que debes y lo que te deben. Tus cuentas se guardan de forma privada en tu cuenta de Google.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                val backdrop = LocalLiquidBackdrop.current
                val handleGoogleClick: () -> Unit = {
                    if (!isLoading) {
                        isLoading = true
                        scope.launch {
                            val tokenResult = GoogleCredentialHelper.requestGoogleIdToken(context)
                            tokenResult.onSuccess { googleCred ->
                                onSignInWithGoogleToken(googleCred.idToken, googleCred.rawNonce) { authRes ->
                                    isLoading = false
                                    authRes.onFailure { err ->
                                        AppNotificationCenter.notifyError(
                                            title = "No se pudo iniciar sesión",
                                            message = err.localizedMessage ?: "Intenta nuevamente con tu cuenta de Google.",
                                            canRetry = false,
                                        )
                                    }
                                }
                            }.onFailure { err ->
                                isLoading = false
                                AppNotificationCenter.notifyError(
                                    title = "Inicio de sesión con Google",
                                    message = err.localizedMessage ?: "No se pudo obtener tu cuenta de Google.",
                                    canRetry = false,
                                )
                            }
                        }
                    }
                }

                if (backdrop != null) {
                    LiquidButton(
                        onClick = handleGoogleClick,
                        backdrop = backdrop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("google_signin_button"),
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                strokeWidth = 2.2.dp,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                            Text("Conectando...", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.ic_google_g),
                                contentDescription = null,
                                modifier = Modifier.size(22.dp),
                            )
                            Text(
                                text = "Continuar con Google",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                    }
                }

                if (BuildConfig.DEBUG && onEnterDevMode != null) {
                    TextButton(
                        onClick = onEnterDevMode,
                        modifier = Modifier.testTag("dev_bypass_button"),
                    ) {
                        Text(
                            text = "Entrar en modo desarrollo (solo debug)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                    }
                }
            }
        }
}
