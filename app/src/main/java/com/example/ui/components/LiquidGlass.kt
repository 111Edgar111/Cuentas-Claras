package com.example.ui.components

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy

/**
 * Provides the live GPU-captured backdrop layer to all child Liquid Glass components.
 */
val LocalLiquidBackdrop = compositionLocalOf<LayerBackdrop?> { null }

/**
 * Captures a rich fluid ambient mesh into a live [LayerBackdrop] so every child
 * [LiquidGlassSurface] optically refracts, magnifies, and disperses real background pixels
 * via Android 13+ AGSL RuntimeShaders (Kyant0/AndroidLiquidGlass).
 */
@Composable
fun LiquidGlassBackdrop(
    isReceivable: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val backdrop = rememberLayerBackdrop()
    val isDark = MaterialTheme.colorScheme.background.red < 0.2f

    val bgTop by animateColorAsState(
        targetValue = when {
            isReceivable && isDark -> Color(0xFF042F2E)
            isReceivable -> Color(0xFFD1FAE5)
            isDark -> Color(0xFF0B1120)
            else -> Color(0xFFDBEAFE)
        },
        animationSpec = spring(stiffness = Spring.StiffnessVeryLow),
        label = "lg_bg_top",
    )
    val bgBottom by animateColorAsState(
        targetValue = when {
            isReceivable && isDark -> Color(0xFF021917)
            isReceivable -> Color(0xFFE0F2FE)
            isDark -> Color(0xFF0F172A)
            else -> Color(0xFFEDE9FE)
        },
        animationSpec = spring(stiffness = Spring.StiffnessVeryLow),
        label = "lg_bg_bottom",
    )
    val shape1Start by animateColorAsState(
        targetValue = when {
            isReceivable && isDark -> Color(0xFF059669)
            isReceivable -> Color(0xFF10B981)
            isDark -> Color(0xFF2563EB)
            else -> Color(0xFF3B82F6)
        },
        animationSpec = spring(stiffness = Spring.StiffnessVeryLow),
        label = "lg_s1_start",
    )
    val shape1End by animateColorAsState(
        targetValue = when {
            isReceivable && isDark -> Color(0xFF0D9488)
            isReceivable -> Color(0xFF2DD4BF)
            isDark -> Color(0xFF4F46E5)
            else -> Color(0xFF06B6D4)
        },
        animationSpec = spring(stiffness = Spring.StiffnessVeryLow),
        label = "lg_s1_end",
    )
    val shape2Start by animateColorAsState(
        targetValue = when {
            isReceivable && isDark -> Color(0xFF14B8A6)
            isReceivable -> Color(0xFF6EE7B7)
            isDark -> Color(0xFF0EA5E9)
            else -> Color(0xFF93C5FD)
        },
        animationSpec = spring(stiffness = Spring.StiffnessVeryLow),
        label = "lg_s2_start",
    )
    val shape2End by animateColorAsState(
        targetValue = when {
            isReceivable && isDark -> Color(0xFF047857)
            isReceivable -> Color(0xFF38BDF8)
            isDark -> Color(0xFF7C3AED)
            else -> Color(0xFFA5B4FC)
        },
        animationSpec = spring(stiffness = Spring.StiffnessVeryLow),
        label = "lg_s2_end",
    )

    Box(modifier = modifier.fillMaxSize()) {
        // High-contrast curved iOS-26-style abstract wallpaper captured by layerBackdrop
        // so Transparent Liquid Buttons clearly refract & magnify crisp edges behind them
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(backdrop),
        ) {
            // Base sky/deep gradient
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(bgTop, bgBottom)
                )
            )

            // Smooth organic crest framing top-right & right edge without cutting through title text
            val upperCrest = Path().apply {
                moveTo(size.width * 0.52f, -40f)
                cubicTo(
                    size.width * 0.42f, size.height * 0.22f,
                    size.width * 0.62f, size.height * 0.46f,
                    size.width + 60f, size.height * 0.42f,
                )
                lineTo(size.width + 60f, -40f)
                close()
            }
            drawPath(
                path = upperCrest,
                brush = Brush.linearGradient(
                    colors = listOf(
                        shape1Start.copy(alpha = if (isDark) 0.68f else 0.52f),
                        shape1End.copy(alpha = if (isDark) 0.52f else 0.42f),
                    ),
                    start = Offset(size.width * 0.45f, 0f),
                    end = Offset(size.width, size.height * 0.48f),
                ),
            )

            // Contrasting sweeping fluid wave across the middle (right behind filter buttons!)
            val midWave = Path().apply {
                moveTo(-60f, size.height * 0.36f)
                cubicTo(
                    size.width * 0.34f, size.height * 0.30f,
                    size.width * 0.66f, size.height * 0.56f,
                    size.width + 60f, size.height * 0.44f,
                )
                lineTo(size.width + 60f, size.height * 0.78f)
                cubicTo(
                    size.width * 0.58f, size.height * 0.66f,
                    size.width * 0.22f, size.height * 0.84f,
                    -60f, size.height * 0.72f,
                )
                close()
            }
            drawPath(
                path = midWave,
                brush = Brush.linearGradient(
                    colors = listOf(
                        shape2Start.copy(alpha = if (isDark) 0.58f else 0.62f),
                        shape2End.copy(alpha = if (isDark) 0.48f else 0.50f),
                    ),
                    start = Offset(0f, size.height * 0.34f),
                    end = Offset(size.width, size.height * 0.76f),
                ),
            )

            // Lower deep accent swell behind FAB
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        shape1Start.copy(alpha = if (isDark) 0.55f else 0.45f),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.82f, size.height * 0.90f),
                    radius = size.width * 0.65f,
                ),
                radius = size.width * 0.65f,
                center = Offset(size.width * 0.82f, size.height * 0.90f),
            )
        }

        CompositionLocalProvider(LocalLiquidBackdrop provides backdrop) {
            content()
        }
    }
}

/**
 * Authentic Apple-style Liquid Glass surface powered by `io.github.kyant0:backdrop` (AGSL):
 * - Real optical lens refraction (`lens`) with edge depth & RGB chromatic aberration
 * - Hardware vibrancy & crystalline blur
 * - Ultra-clean translucent glass tint (no heavy opaque gradients)
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: CornerBasedShape = RoundedCornerShape(22.dp),
    tintColor: Color? = null,
    selected: Boolean = false,
    elevation: Dp = 6.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val backdrop = LocalLiquidBackdrop.current
    val isDark = MaterialTheme.colorScheme.background.red < 0.2f
    val useRealLiquidGlass = backdrop != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    val surfaceTint = when {
        selected && tintColor != null -> tintColor.copy(alpha = if (isDark) 0.55f else 0.72f)
        tintColor != null -> tintColor.copy(alpha = if (isDark) 0.14f else 0.10f)
        isDark -> Color.White.copy(alpha = 0.08f)
        else -> Color.White.copy(alpha = 0.32f)
    }

    val clickableMod = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier

    if (useRealLiquidGlass && backdrop != null) {
        Box(
            modifier = modifier
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { shape },
                    effects = {
                        vibrancy()
                        blur(radius = if (selected) 4.dp.toPx() else 6.dp.toPx())
                        lens(
                            refractionHeight = 14.dp.toPx(),
                            refractionAmount = 28.dp.toPx(),
                            depthEffect = true,
                            chromaticAberration = true,
                        )
                    },
                    onDrawSurface = {
                        drawRect(surfaceTint)
                    },
                )
                .clip(shape)
                .then(clickableMod),
            content = content,
        )
    } else {
        // Clean translucent glass fallback for Android < 13
        Box(
            modifier = modifier
                .clip(shape)
                .background(surfaceTint)
                .border(
                    width = 1.dp,
                    color = Color.White.copy(alpha = if (isDark) 0.24f else 0.65f),
                    shape = shape,
                )
                .then(clickableMod),
            content = content,
        )
    }
}
