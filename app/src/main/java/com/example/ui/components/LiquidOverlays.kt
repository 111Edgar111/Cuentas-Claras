/*
 * Overlays built directly on BitChord's verbatim AlertScaffold, menuFrost & IosMenuPanel (GPL-3.0):
 * https://github.com/kushagrasinghx/BitChord
 */
package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.haptics.Haptic
import com.example.ui.haptics.rememberHaptics
import com.example.ui.theme.debtColors
import com.example.util.Formatters
import dev.chrisbanes.haze.ExperimentalHazeApi
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Exact BitChord UIAlertController-style alert dialog built directly over verbatim
 * [AlertScaffold], [AlertRule], and [AlertAction] with live Haze blur over [LocalAppHazeState].
 */
@Composable
fun LiquidAlertDialog(
    title: String,
    onDismiss: () -> Unit,
    confirmLabel: String,
    onConfirm: () -> Unit,
    dismissLabel: String? = "Cancelar",
    confirmTint: Color = MaterialTheme.colorScheme.primary,
    confirmEnabled: Boolean = true,
    dismissEnabled: Boolean = true,
    secondaryActionLabel: String? = null,
    secondaryActionTint: Color = MaterialTheme.colorScheme.primary,
    onSecondaryAction: (() -> Unit)? = null,
    hazeState: HazeState? = LocalAppHazeState.current,
    content: @Composable ColumnScope.() -> Unit,
) {
    BackHandler(enabled = dismissEnabled) {
        onDismiss()
    }

    AlertScaffold(
        hazeState = hazeState,
        onDismiss = { if (dismissEnabled) onDismiss() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 19.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 17.sp,
                    fontWeight = FontWeight.W600,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                content = content,
            )
        }

        if (secondaryActionLabel != null && onSecondaryAction != null) {
            AlertRule()
            AlertAction(
                label = secondaryActionLabel,
                emphasised = false,
                destructive = secondaryActionTint == MaterialTheme.colorScheme.error,
                enabled = confirmEnabled,
                onClick = onSecondaryAction,
            )
        }

        AlertRule()
        AlertAction(
            label = confirmLabel,
            emphasised = true,
            destructive = confirmTint == MaterialTheme.colorScheme.error,
            enabled = confirmEnabled,
            onClick = onConfirm,
        )

        if (dismissLabel != null && dismissEnabled) {
            AlertRule()
            AlertAction(
                label = dismissLabel,
                emphasised = false,
                enabled = true,
                onClick = onDismiss,
            )
        }
    }
}

/**
 * In-window frosted sheet styled with BitChord's exact [menuFrost] / [iosMenuColors]
 * continuous-corner material (24dp blur over [LocalAppHazeState], 30dp continuous top corners,
 * 0.5dp hairline rim, zero legacy slate colors).
 */
@OptIn(ExperimentalHazeApi::class)
@Composable
fun LiquidBottomSheetOverlay(
    onDismiss: () -> Unit,
    hazeState: HazeState? = LocalAppHazeState.current,
    content: @Composable ColumnScope.() -> Unit,
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val menuColors = iosMenuColors()
    val sheetShape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp).continuous()
    val frostAlpha = if (isDark) MENU_FROST_ALPHA else 0.84f

    BackHandler {
        onDismiss()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = if (isDark) 0.46f else 0.28f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            )
            .statusBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .clip(sheetShape)
                .then(
                    if (hazeState != null) {
                        val style = remember(menuColors.fill, frostAlpha) {
                            menuFrost(menuColors.fill, alpha = frostAlpha)
                        }
                        Modifier.optimizedHazeEffect(state = hazeState, style = style) {
                            canDrawArea = { true }
                        }
                    } else {
                        Modifier.background(menuColors.fill, sheetShape)
                    },
                )
                .border(0.5.dp, menuColors.rim, sheetShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                )
                .navigationBarsPadding(),
        ) {
            // Drag handle pill
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                content = content,
            )
        }
    }
}

/**
 * Non-blocking celebration overlay when a payment or new debt is saved, rendered on
 * BitChord's frosted [iosMenuPanel] with hardware [Haptic.Success].
 */
@Composable
fun PaymentSuccessOverlay(
    amount: Double?,
    isSettled: Boolean,
    accentColor: Color? = null,
    hazeState: HazeState? = LocalAppHazeState.current,
    onFinished: () -> Unit,
) {
    val visible = amount != null
    val semantic = MaterialTheme.debtColors
    val haptics = rememberHaptics()

    val checkProgress = remember { Animatable(0f) }
    val burstProgress = remember { Animatable(0f) }

    LaunchedEffect(amount) {
        if (amount != null) {
            haptics.play(Haptic.Expand)
            checkProgress.snapTo(0f)
            burstProgress.snapTo(0f)
            launch {
                checkProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
                )
            }
            launch {
                burstProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = if (isSettled) 1600 else 1300, easing = FastOutSlowInEasing),
                )
            }
            delay(if (isSettled) 2600L else 2200L)
            onFinished()
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(220)) + scaleIn(
            initialScale = 0.78f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow,
            ),
        ),
        exit = fadeOut(tween(400)) + scaleOut(targetScale = 0.92f, animationSpec = tween(400)),
    ) {
        val displayAmount = amount ?: 0.0
        val accent = accentColor ?: semantic.settled
        val particleColors = listOf(
            accent,
            Color(0xFF34C759),
            Color(0xFF0A84FF),
            Color(0xFF30D158),
            Color(0xFFBF5AF2),
        )

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val p = burstProgress.value
                val ringAlpha = (1f - p).coerceIn(0f, 1f) * 0.45f
                val maxRadius = if (isSettled) 180.dp.toPx() else 125.dp.toPx()

                drawCircle(
                    color = accent.copy(alpha = ringAlpha),
                    radius = 44.dp.toPx() + maxRadius * p,
                    center = center,
                    style = Stroke(width = (3.dp.toPx() * (1f - p * 0.6f)).coerceAtLeast(1f)),
                )

                val particleCount = if (isSettled) 18 else 10
                val particleAlpha = (1f - p * 0.95f).coerceIn(0f, 1f)
                for (i in 0 until particleCount) {
                    val angle = (2.0 * PI * i / particleCount) - PI / 2.0
                    val dist = 54.dp.toPx() + (maxRadius * (0.65f + (i % 3) * 0.16f)) * p
                    val px = center.x + (cos(angle) * dist).toFloat()
                    val py = center.y + (sin(angle) * dist).toFloat()
                    val dotRadius = ((if (isSettled) 5.dp else 3.5.dp).toPx()) * (1f - p * 0.5f)
                    drawCircle(
                        color = particleColors[i % particleColors.size].copy(alpha = particleAlpha),
                        radius = dotRadius,
                        center = Offset(px, py),
                    )
                }
            }

            Column(
                modifier = Modifier
                    .iosMenuPanel(
                        translucent = true,
                        hazeState = hazeState,
                    )
                    .padding(horizontal = 32.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.size(32.dp)) {
                        val t = checkProgress.value
                        val p1 = Offset(size.width * 0.18f, size.height * 0.52f)
                        val p2 = Offset(size.width * 0.42f, size.height * 0.76f)
                        val p3 = Offset(size.width * 0.84f, size.height * 0.26f)
                        val strokeWidth = 3.5.dp.toPx()

                        val firstSeg = (t / 0.45f).coerceIn(0f, 1f)
                        if (firstSeg > 0f) {
                            val mid = Offset(
                                p1.x + (p2.x - p1.x) * firstSeg,
                                p1.y + (p2.y - p1.y) * firstSeg,
                            )
                            drawLine(
                                color = accent,
                                start = p1,
                                end = mid,
                                strokeWidth = strokeWidth,
                                cap = StrokeCap.Round,
                            )
                        }
                        if (t > 0.45f) {
                            val secondSeg = ((t - 0.45f) / 0.55f).coerceIn(0f, 1f)
                            val end = Offset(
                                p2.x + (p3.x - p2.x) * secondSeg,
                                p2.y + (p3.y - p2.y) * secondSeg,
                            )
                            drawLine(
                                color = accent,
                                start = p2,
                                end = end,
                                strokeWidth = strokeWidth,
                                cap = StrokeCap.Round,
                            )
                        }
                    }
                }

                Text(
                    text = Formatters.formatMxn(displayAmount),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                )
            }
        }
    }
}
