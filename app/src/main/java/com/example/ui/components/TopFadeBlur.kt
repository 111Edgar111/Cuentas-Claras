/*
 * Verbatim port of BitChord's TopFadeBlur.kt (GPL-3.0):
 * https://github.com/kushagrasinghx/BitChord
 */
package com.example.ui.components

import androidx.compose.animation.core.EaseInOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.components.backdrop.backdrops.LayerBackdrop
import com.example.ui.theme.stableStatusBarInsets
import dev.chrisbanes.haze.ExperimentalHazeApi
import dev.chrisbanes.haze.HazeInputScale
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect

@Composable
fun topBarTotalHeight(): Dp = topBarHeight()

private val FADE_RUN = 16.dp
private val BLUR_MAX = 24.dp
private const val FOOT_FADE_START = 0.6f
private const val FOOT_FADE_STOPS = 8

private val FootFade = Brush.verticalGradient(
    colorStops = Array(FOOT_FADE_STOPS + 1) { i ->
        val t = i / FOOT_FADE_STOPS.toFloat()
        val at = FOOT_FADE_START + (1f - FOOT_FADE_START) * t
        at to Color.Black.copy(alpha = 1f - EaseInOut.transform(t))
    },
)

/**
 * Verbatim BitChord Apple scroll-edge progressive blur at the top of the screen:
 * Content scrolling behind the status bar & floating top controls frosts progressively
 * at 1/3 resolution and fades seamlessly into the page via FootFade DstIn mask.
 */
@OptIn(ExperimentalHazeApi::class)
@Composable
fun TopFadeBlur(
    hazeState: HazeState,
    pageColor: Color = MaterialTheme.colorScheme.background,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(topBarHeight() + FADE_RUN)
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                drawRect(FootFade, blendMode = BlendMode.DstIn)
            }
            .hazeEffect(state = hazeState) {
                backgroundColor = pageColor
                tints = emptyList()
                blurRadius = BLUR_MAX
                noiseFactor = 0f
                inputScale = HazeInputScale.Fixed(0.33f)
                canDrawArea = { true }
                progressive = HazeProgressive.verticalGradient(
                    easing = EaseInOut,
                    startIntensity = 1f,
                    endIntensity = 0f,
                )
            },
    )
}

/**
 * Exact BitChord floating top chrome overlay (`TopFadeBlur` + 52dp floating controls row):
 * Content scrolls directly underneath and progressively frosts behind the status bar & buttons.
 */
@Composable
fun BitChordFloatingTopChrome(
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    backdrop: LayerBackdrop? = null,
    pageColor: Color = MaterialTheme.colorScheme.background,
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
) {
    val activeBackdrop = backdrop ?: LocalLiquidBackdrop.current
    Box(modifier = modifier.fillMaxWidth()) {
        TopFadeBlur(hazeState = hazeState, pageColor = pageColor)
        CompositionLocalProvider(LocalLiquidBackdrop provides activeBackdrop) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(stableStatusBarInsets())
                    .height(TopBarContentHeight)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                if (navigationIcon != null) {
                    navigationIcon()
                } else {
                    Spacer(Modifier)
                }
                if (actions != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        content = actions,
                    )
                } else {
                    Spacer(Modifier)
                }
            }
        }
    }
}
