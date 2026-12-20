/*
 * Visual layout adapted 1:1 from BitChord's OnboardingScreen / Connect Account screen (GPL-3.0):
 * https://github.com/kushagrasinghx/BitChord
 */
package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.data.remote.GoogleCredentialHelper
import com.example.ui.icons.SfIcons
import com.example.util.AppNotificationCenter
import kotlinx.coroutines.launch

@Composable
fun WelcomeAuthScreen(
    onSignInWithGoogleToken: (idToken: String, rawNonce: String?, onDone: (Result<Unit>) -> Unit) -> Unit,
    onEnterDevMode: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isLoading by remember { mutableStateOf(false) }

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

    // Exact BitChord Onboarding warm-plum to deep-indigo gradient backdrop
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFB55D3C),
                        Color(0xFF7A2866),
                        Color(0xFF391663),
                        Color(0xFF1A0E33),
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(900f, 2200f),
                ),
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 20.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 460.dp)
                .align(Alignment.Center),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 36.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Icon(
                    imageVector = SfIcons.Wallet,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(44.dp),
                )
                Text(
                    text = "Conecta tu cuenta\nde ${stringResource(R.string.app_name)}",
                    fontSize = 36.sp,
                    lineHeight = 42.sp,
                    letterSpacing = (-0.6).sp,
                    fontWeight = FontWeight.W800,
                    color = Color.White,
                )
                Text(
                    text = "Lleva el control de lo que debes y lo que te deben. Tus cuentas se guardan de forma privada y sincronizada en tu cuenta de Google.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White.copy(alpha = 0.78f),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Exact BitChord full-width white capsule Sign in with Google button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .clip(CircleShape)
                        .background(Color.White, CircleShape)
                        .clickable(enabled = !isLoading, onClick = handleGoogleClick)
                        .testTag("google_signin_button"),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            strokeWidth = 2.2.dp,
                            color = Color.Black,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = "Conectando...",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.W700,
                            color = Color.Black,
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.ic_google_g),
                            contentDescription = null,
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            text = "Continuar con Google",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.W700,
                            color = Color.Black,
                        )
                    }
                }

                if (BuildConfig.DEBUG && onEnterDevMode != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f), CircleShape)
                            .clickable(onClick = onEnterDevMode)
                            .testTag("dev_bypass_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Entrar en modo desarrollo",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.W600,
                            color = Color.White,
                        )
                    }
                }
            }
        }
    }
}
