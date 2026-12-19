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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.liquid.LiquidButton
import com.example.ui.theme.debtColors
import com.example.util.Formatters
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * In-window Liquid Glass Alert Dialog that shares the root LayerBackdrop
 * so AGSL lens refraction works seamlessly over the live screen.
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
    content: @Composable ColumnScope.() -> Unit,
) {
    val backdrop = LocalLiquidBackdrop.current
    val isDark = MaterialTheme.colorScheme.background.red < 0.2f

    BackHandler(enabled = dismissEnabled) {
        onDismiss()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = if (isDark) 0.56f else 0.34f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { if (dismissEnabled) onDismiss() },
            )
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        LiquidGlassSurface(
            shape = RoundedCornerShape(28.dp),
            elevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 380.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
        ) {
            // Subtle frosted veil inside the glass so dialog text stays crisp over any background
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        if (isDark) Color(0xFF0F172A).copy(alpha = 0.62f)
                        else Color(0xFFF8FAFC).copy(alpha = 0.68f)
                    )
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    content = content,
                )

                Spacer(modifier = Modifier.height(4.dp))

                if (secondaryActionLabel != null && onSecondaryAction != null) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            DialogActionButton(
                                label = secondaryActionLabel,
                                tint = secondaryActionTint,
                                isPrimary = true,
                                enabled = confirmEnabled,
                                onClick = onSecondaryAction,
                                modifier = Modifier.weight(1f),
                            )
                            DialogActionButton(
                                label = confirmLabel,
                                tint = confirmTint,
                                isPrimary = true,
                                enabled = confirmEnabled,
                                onClick = onConfirm,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (dismissLabel != null && dismissEnabled) {
                            DialogActionButton(
                                label = dismissLabel,
                                tint = Color.Unspecified,
                                isPrimary = false,
                                enabled = true,
                                onClick = onDismiss,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (dismissLabel != null && dismissEnabled) {
                            DialogActionButton(
                                label = dismissLabel,
                                tint = Color.Unspecified,
                                isPrimary = false,
                                enabled = true,
                                onClick = onDismiss,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        DialogActionButton(
                            label = confirmLabel,
                            tint = confirmTint,
                            isPrimary = true,
                            enabled = confirmEnabled,
                            onClick = onConfirm,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DialogActionButton(
    label: String,
    tint: Color,
    isPrimary: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val backdrop = LocalLiquidBackdrop.current
    if (backdrop != null && enabled) {
        LiquidButton(
            onClick = onClick,
            backdrop = backdrop,
            tint = if (isPrimary) tint else Color.Unspecified,
            modifier = modifier.height(46.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (isPrimary) FontWeight.Bold else FontWeight.SemiBold,
                color = if (isPrimary) Color.White else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    } else if (isPrimary) {
        Button(
            onClick = onClick,
            enabled = enabled,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = tint,
                contentColor = Color.White,
            ),
            modifier = modifier.height(46.dp),
        ) {
            Text(text = label, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            enabled = enabled,
            shape = CircleShape,
            modifier = modifier.height(46.dp),
        ) {
            Text(text = label, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

/**
 * In-window Liquid Glass Bottom Sheet Overlay with real AGSL refraction.
 */
@Composable
fun LiquidBottomSheetOverlay(
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val isDark = MaterialTheme.colorScheme.background.red < 0.2f

    BackHandler {
        onDismiss()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = if (isDark) 0.56f else 0.34f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            )
            .statusBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        LiquidGlassSurface(
            shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
            elevation = 14.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        if (isDark) Color(0xFF0F172A).copy(alpha = 0.60f)
                        else Color(0xFFF8FAFC).copy(alpha = 0.62f)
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
                            .width(40.dp)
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
}

/**
 * Brief, non-blocking Liquid Glass celebration overlay when a payment is saved:
 * - Animated SVG-like checkmark stroke drawn in Canvas
 * - Expanding translucent ripple ring + subtle geometric confetti burst
 * - Haptic feedback, auto-dismisses smoothly after ~1.15s
 */
@Composable
fun PaymentSuccessOverlay(
    amount: Double?,
    isSettled: Boolean,
    accentColor: Color? = null,
    onFinished: () -> Unit,
) {
    val visible = amount != null
    val semantic = MaterialTheme.debtColors
    val haptic = LocalHapticFeedback.current
    val isDark = MaterialTheme.colorScheme.background.red < 0.2f

    val checkProgress = remember { Animatable(0f) }
    val burstProgress = remember { Animatable(0f) }

    LaunchedEffect(amount) {
        if (amount != null) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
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
            Color(0xFF38BDF8),
            Color(0xFF3B82F6),
            Color(0xFF2DD4BF),
            Color(0xFFA78BFA),
        )

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            // Expanding ripple ring & subtle radial particles behind the glass badge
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

            // Central Liquid Glass badge with animated checkmark stroke + amount
            LiquidGlassSurface(
                shape = RoundedCornerShape(30.dp),
                tintColor = accent,
                elevation = 12.dp,
            ) {
                Column(
                    modifier = Modifier
                        .background(
                            if (isDark) Color(0xFF0F172A).copy(alpha = 0.62f)
                            else Color(0xFFF8FAFC).copy(alpha = 0.72f)
                        )
                        .padding(horizontal = 32.dp, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(62.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.18f)),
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
}
