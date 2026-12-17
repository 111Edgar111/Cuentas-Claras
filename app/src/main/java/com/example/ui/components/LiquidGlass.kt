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
import androidx.compose.ui.draw.drawWithCache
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
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.RoundedRectangle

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
        // Rich iOS-26-style high-contrast fluid wallpaper cached via drawWithCache
        // inside a layerBackdrop container so Paths & Brushes are built ONCE per size/color change.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(backdrop),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val w = size.width
                        val h = size.height

                        val baseBrush = Brush.verticalGradient(colors = listOf(bgTop, bgBottom))

                        val upperCrest = Path().apply {
                            moveTo(w * 0.42f, -40f)
                            cubicTo(
                                w * 0.30f, h * 0.16f,
                                w * 0.56f, h * 0.34f,
                                w + 60f, h * 0.32f,
                            )
                            lineTo(w + 60f, -40f)
                            close()
                        }
                        val upperBrush = Brush.linearGradient(
                            colors = listOf(
                                shape1Start.copy(alpha = if (isDark) 0.78f else 0.76f),
                                shape1End.copy(alpha = if (isDark) 0.64f else 0.62f),
                            ),
                            start = Offset(w * 0.38f, 0f),
                            end = Offset(w, h * 0.36f),
                        )

                        val midRibbon = Path().apply {
                            moveTo(-60f, h * 0.34f)
                            cubicTo(
                                w * 0.32f, h * 0.28f,
                                w * 0.64f, h * 0.50f,
                                w + 60f, h * 0.42f,
                            )
                            lineTo(w + 60f, h * 0.64f)
                            cubicTo(
                                w * 0.62f, h * 0.70f,
                                w * 0.28f, h * 0.50f,
                                -60f, h * 0.58f,
                            )
                            close()
                        }
                        val midBrush = Brush.linearGradient(
                            colors = listOf(
                                shape1End.copy(alpha = if (isDark) 0.66f else 0.68f),
                                shape2Start.copy(alpha = if (isDark) 0.58f else 0.62f),
                            ),
                            start = Offset(0f, h * 0.34f),
                            end = Offset(w, h * 0.64f),
                        )

                        val lowerWave = Path().apply {
                            moveTo(-60f, h * 0.72f)
                            cubicTo(
                                w * 0.30f, h * 0.64f,
                                w * 0.58f, h * 0.84f,
                                w + 60f, h * 0.68f,
                            )
                            lineTo(w + 60f, h + 60f)
                            lineTo(-60f, h + 60f)
                            close()
                        }
                        val lowerBrush = Brush.linearGradient(
                            colors = listOf(
                                shape2End.copy(alpha = if (isDark) 0.68f else 0.66f),
                                shape1Start.copy(alpha = if (isDark) 0.80f else 0.78f),
                            ),
                            start = Offset(0f, h * 0.68f),
                            end = Offset(w, h),
                        )

                        val lowerPearlArc = Path().apply {
                            moveTo(-40f, h * 0.84f)
                            cubicTo(
                                w * 0.24f, h * 0.76f,
                                w * 0.48f, h * 0.90f,
                                w * 0.72f, h + 40f,
                            )
                            lineTo(-40f, h + 40f)
                            close()
                        }
                        val lowerPearlBrush = Brush.linearGradient(
                            colors = listOf(
                                if (isDark) shape1End.copy(alpha = 0.42f) else Color.White.copy(alpha = 0.72f),
                                if (isDark) shape2Start.copy(alpha = 0.22f) else bgTop.copy(alpha = 0.55f),
                            ),
                            start = Offset(0f, h * 0.78f),
                            end = Offset(w * 0.65f, h),
                        )

                        onDrawBehind {
                            drawRect(brush = baseBrush)
                            drawPath(path = upperCrest, brush = upperBrush)
                            drawPath(path = midRibbon, brush = midBrush)
                            drawPath(path = lowerWave, brush = lowerBrush)
                            drawPath(path = lowerPearlArc, brush = lowerPearlBrush)
                        }
                    },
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
    showShadow: Boolean = false,
    useBlur: Boolean = false,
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
        else -> Color(0xFFF1F5F9).copy(alpha = 0.22f)
    }

    val clickableMod = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier

    if (useRealLiquidGlass && backdrop != null) {
        Box(
            modifier = modifier
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { shape },
                    highlight = {
                        Highlight.Default.copy(
                            alpha = if (isDark) 0.45f else 0.32f
                        )
                    },
                    shadow = if (showShadow) {
                        { Shadow.Default }
                    } else {
                        null
                    },
                    effects = {
                        if (isDark || selected) {
                            vibrancy()
                        }
                        if (useBlur) {
                            blur(radius = 6.dp.toPx())
                        }
                        lens(
                            refractionHeight = 14.dp.toPx(),
                            refractionAmount = 22.dp.toPx(),
                            depthEffect = false,
                            chromaticAberration = false,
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

/**
 * Exact 1:1 port of Kyant0/AndroidLiquidGlass `LazyScrollContainerContent` card:
 * crystal-clear squircle (`RoundedRectangle`) with pure optical `vibrancy()` + `lens(16.dp, 32.dp)`
 * refraction and no milky blur or opaque fill.
 */
@Composable
fun LazyScrollGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    tintColor: Color? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val backdrop = LocalLiquidBackdrop.current
    val isDark = MaterialTheme.colorScheme.background.red < 0.2f
    val useRealLiquidGlass = backdrop != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    val squircle = RoundedRectangle(cornerRadius)

    if (useRealLiquidGlass && backdrop != null) {
        Box(
            modifier = modifier
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { squircle },
                    shadow = null,
                    effects = {
                        vibrancy()
                        lens(16f.dp.toPx(), 32f.dp.toPx())
                    },
                    onDrawSurface = if (tintColor != null) {
                        { drawRect(tintColor.copy(alpha = if (isDark) 0.14f else 0.10f)) }
                    } else {
                        null
                    },
                )
                .clip(squircle),
            content = content,
        )
    } else {
        val fallbackShape = RoundedCornerShape(cornerRadius)
        Box(
            modifier = modifier
                .clip(fallbackShape)
                .background(
                    tintColor?.copy(alpha = 0.12f)
                        ?: if (isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.35f)
                )
                .border(
                    width = 1.dp,
                    color = Color.White.copy(alpha = if (isDark) 0.22f else 0.65f),
                    shape = fallbackShape,
                ),
            content = content,
        )
    }
}
