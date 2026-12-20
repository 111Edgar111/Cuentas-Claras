/*
 * Exact BitChord / Apple iOS 26 3-tier Liquid Glass & Surface system (GPL-3.0):
 * https://github.com/kushagrasinghx/BitChord
 * Powered by Kyant0/backdrop (Apache-2.0).
 */
package com.example.ui.components

import android.os.Build
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.haptics.Haptic
import com.example.ui.haptics.rememberHaptics
import com.example.ui.components.backdrop.backdrops.LayerBackdrop
import com.example.ui.components.backdrop.backdrops.layerBackdrop
import com.example.ui.components.backdrop.backdrops.rememberLayerBackdrop
import com.example.ui.components.backdrop.drawBackdrop
import com.example.ui.components.backdrop.effects.blur
import com.example.ui.components.backdrop.effects.colorControls
import com.example.ui.components.backdrop.effects.lens
import com.example.ui.components.backdrop.highlight.Highlight
import com.example.ui.components.backdrop.highlight.HighlightElement
import com.example.ui.components.backdrop.internal.ShapeProvider
import com.example.ui.components.backdrop.shadow.Shadow

val LocalLiquidBackdrop = compositionLocalOf<LayerBackdrop?> { null }
internal val LocalGlassExport = compositionLocalOf<LayerBackdrop?> { null }

internal val GlassSpring = spring<Float>(dampingRatio = 0.72f, stiffness = 320f)

internal val GLASS_EDGE_WIDTH = 0.5.dp
internal val GLASS_EDGE_COLOR = Color.White.copy(alpha = 0.10f)
internal val TOP_CONTROL_SIZE = 44.dp

fun isGlassSupported(sdkInt: Int = Build.VERSION.SDK_INT): Boolean = sdkInt >= Build.VERSION_CODES.S

@Composable
fun glassIndicatorColor(): Color =
    if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) {
        Color.White.copy(alpha = 0.5f)
    } else {
        Color.White.copy(alpha = 0.14f)
    }

private const val VIBRANCY = 1f
private const val BLUR_RADIUS_DP = 8f
private const val LENS_HEIGHT = 0.5f
private const val LENS_AMOUNT = 0.5f
private const val LENS_MAX_DP = 48f
private const val SURFACE_OPACITY = 0.4f
private const val GLASS_RESOLUTION_SCALE = 0.33f

/**
 * Verbatim BitChord Modifier.lightweightLiquidGlass:
 * Lightweight visual match for liquid glass over a stable background — keeps the
 * translucent tint, directional Highlight rim and hairline without backdrop capture.
 */
@Composable
fun Modifier.lightweightLiquidGlass(
    shape: CornerBasedShape,
    fallbackColor: Color,
): Modifier {
    val useGlass = isGlassSupported()
    val glassTint = if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) {
        Color(0xFFFAFAFA)
    } else {
        Color(0xFF121212)
    }
    val shapeProvider = ShapeProvider { shape }

    return clip(shape)
        .background(
            color = if (useGlass) glassTint.copy(alpha = SURFACE_OPACITY) else fallbackColor,
            shape = shape,
        )
        .then(
            if (useGlass) {
                HighlightElement(
                    shapeProvider = shapeProvider,
                    highlight = { Highlight.Default },
                )
            } else {
                Modifier
            },
        )
        .border(GLASS_EDGE_WIDTH, GLASS_EDGE_COLOR, shape)
}

/**
 * Verbatim BitChord Modifier.liquidGlassRim:
 * Just the directional Highlight rim for a control that keeps its own solid fill.
 */
@Composable
fun Modifier.liquidGlassRim(shape: CornerBasedShape): Modifier {
    if (!isGlassSupported()) return this
    val shapeProvider = remember(shape) { ShapeProvider { shape } }
    return then(
        HighlightElement(
            shapeProvider = shapeProvider,
            highlight = { Highlight.Default },
        ),
    )
}

/**
 * Verbatim BitChord Modifier.liquidGlass(shape):
 * Samples LocalLiquidBackdrop with colorControls, blur, and AGSL 7-band rainbow dispersion lens +
 * Highlight.Default + Shadow.Default, and exports ONLY its rendered glass surface into
 * LocalGlassExport when composed inside FloatingTabBar (via drawBackdrop's exportedBackdrop).
 */
@Composable
fun Modifier.liquidGlass(
    shape: CornerBasedShape,
    surfaceTint: Color? = null,
): Modifier {
    val exported = LocalGlassExport.current
    return this.appleFloatingGlass(
        shape = shape,
        surfaceTint = surfaceTint,
        showShadow = true,
        exportedBackdrop = exported,
    )
}

@Composable
internal fun glassEdgeColor(): Color =
    if (MaterialTheme.colorScheme.background.luminance() < 0.5f) {
        Color.White.copy(alpha = 0.12f)
    } else {
        Color.Black.copy(alpha = 0.08f)
    }

@Composable
fun glassContentColor(): Color =
    if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) Color.Black else Color.White

/**
 * Exact BitChord canvas: Pure OLED Black (#000000) in Dark mode and Pure White (#FFFFFF)
 * in Light mode, with zero muddy background gradients — capturing a live backdrop layer
 * for floating Liquid Glass bars and controls.
 */
@Composable
fun LiquidGlassBackdrop(
    isReceivable: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val backdrop = rememberLayerBackdrop()
    val baseBg = MaterialTheme.colorScheme.background

    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(backdrop)
                .background(baseBg),
        )

        CompositionLocalProvider(LocalLiquidBackdrop provides backdrop) {
            content()
        }
    }
}

/**
 * BitChord Tier 1 Floating Liquid Glass modifier:
 * Reserved strictly for floating top-bar controls, floating bottom pill, and floating `+` button.
 */
@Composable
fun Modifier.appleFloatingGlass(
    shape: CornerBasedShape,
    surfaceTint: Color? = null,
    showShadow: Boolean = true,
    exportedBackdrop: LayerBackdrop? = null,
): Modifier {
    val backdrop = LocalLiquidBackdrop.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val edgeColor = glassEdgeColor()
    val themeTint = if (isDark) Color(0xFF121212) else Color(0xFFFAFAFA)
    val resolvedTint = surfaceTint ?: themeTint.copy(alpha = SURFACE_OPACITY)
    val density = LocalDensity.current
    val resolutionScale = GLASS_RESOLUTION_SCALE
    val blurPx = with(density) { BLUR_RADIUS_DP.dp.toPx() } * resolutionScale
    val lensHeightPx = with(density) { (LENS_HEIGHT * LENS_MAX_DP).dp.toPx() } * resolutionScale
    val lensAmountPx = with(density) { (LENS_AMOUNT * LENS_MAX_DP).dp.toPx() } * resolutionScale

    return if (backdrop != null && isGlassSupported()) {
        this.drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                colorControls(saturation = 1f + 0.5f * VIBRANCY)
                blur(blurPx)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    lens(
                        refractionHeight = lensHeightPx,
                        refractionAmount = lensAmountPx,
                        depthEffect = true,
                        chromaticAberration = true,
                    )
                }
            },
            highlight = { Highlight.Default },
            shadow = if (showShadow) {
                { Shadow.Default }
            } else {
                null
            },
            onDrawSurface = {
                drawRect(color = resolvedTint, size = size)
            },
            exportedBackdrop = exportedBackdrop,
            backdropScale = resolutionScale,
        )
    } else {
        this
            .clip(shape)
            .background(resolvedTint, shape)
            .border(GLASS_EDGE_WIDTH, edgeColor, shape)
    }
}

/**
 * Exact BitChord floating circular TopBar button (44dp circle, glass rim, crisp SF Symbol).
 */
@Composable
fun BitChordTopCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onBackground,
) {
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides TOP_CONTROL_SIZE) {
        IconButton(
            onClick = onClick,
            modifier = modifier
                .size(TOP_CONTROL_SIZE)
                .appleFloatingGlass(shape = CircleShape, showShadow = true),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/**
 * Exact BitChord shared top-right floating actions pill (44dp tall capsule grouping 2+ actions
 * with spring `animateContentSize`, matching BitChord's `ArtworkPageActions`).
 */
@Composable
fun BitChordTopActionsPill(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = modifier
            .height(TOP_CONTROL_SIZE)
            .appleFloatingGlass(shape = CircleShape, showShadow = true)
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides TOP_CONTROL_SIZE) {
            content()
        }
    }
}

/**
 * Exact BitChord Card Surface (`surfaceVariant`: #1C1C1E on OLED dark / #F2F2F7 on crisp light,
 * continuous Apple squircle corners, zero GPU blur tax).
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: CornerBasedShape = ContinuousCornerShape(22.dp),
    tintColor: Color? = null,
    selected: Boolean = false,
    elevation: Dp = 0.dp,
    showShadow: Boolean = false,
    useBlur: Boolean = false,
    useRealGlass: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val continuousShape = shape.continuous()

    val surfaceFill = when {
        selected && tintColor != null -> tintColor.copy(alpha = if (isDark) 0.24f else 0.14f)
        tintColor != null -> tintColor.copy(alpha = if (isDark) 0.14f else 0.08f)
        selected -> if (isDark) Color(0xFF28282C) else Color(0xFFE5E5EA)
        else -> MaterialTheme.colorScheme.surfaceVariant
    }

    val clickableMod = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier

    if (useRealGlass || useBlur) {
        Box(
            modifier = modifier
                .appleFloatingGlass(
                    shape = continuousShape,
                    surfaceTint = tintColor?.copy(alpha = if (selected) 0.85f else 0.55f),
                    showShadow = showShadow,
                )
                .then(clickableMod),
            content = content,
        )
    } else {
        Box(
            modifier = modifier
                .clip(continuousShape)
                .background(surfaceFill, continuousShape)
                .then(clickableMod),
            content = content,
        )
    }
}

/**
 * Exact BitChord Apple-style pill button:
 * Solid fill with BitChord's verbatim [liquidGlassRim] for primary actions, or
 * [lightweightLiquidGlass] / surfaceVariant for secondary actions, with spring press feedback
 * and hardware [Haptic.Tap]. Replaces the legacy `ui/components/liquid/LiquidButton`.
 */
@Composable
fun BitChordPillButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val haptics = rememberHaptics()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.965f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "bitchord_pill_scale",
    )

    val containerModifier = if (tint.isSpecified) {
        Modifier
            .clip(CircleShape)
            .background(if (enabled) tint else tint.copy(alpha = 0.45f), CircleShape)
            .liquidGlassRim(CircleShape)
    } else {
        Modifier.lightweightLiquidGlass(
            shape = CircleShape,
            fallbackColor = MaterialTheme.colorScheme.surfaceVariant,
        )
    }

    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(containerModifier)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = {
                    haptics.play(Haptic.Tap)
                    onClick()
                },
            )
            .height(50.dp)
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/**
 * Exact BitChord stacked carousel card: `#1C1C1E` (dark) / `#F2F2F7` (light) squircle with
 * subtle separation rim so overlapping cards in the 3D deck read distinctly at 120 FPS.
 */
@Composable
fun LazyScrollGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    tintColor: Color? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val squircle = ContinuousCornerShape(cornerRadius)
    val fill = tintColor?.copy(alpha = if (isDark) 0.16f else 0.09f)
        ?: MaterialTheme.colorScheme.surfaceVariant

    Box(
        modifier = modifier
            .clip(squircle)
            .background(fill, squircle)
            .border(0.5.dp, glassEdgeColor(), squircle),
        content = content,
    )
}
