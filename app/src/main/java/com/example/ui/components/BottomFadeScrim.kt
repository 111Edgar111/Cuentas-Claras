/*
 * Verbatim port of BitChord's BottomFadeScrim.kt + FloatingBarsTapGuard (GPL-3.0):
 * https://github.com/kushagrasinghx/BitChord
 */
package com.example.ui.components

import androidx.compose.animation.core.EaseInCubic
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Exact BitChord BottomFadeScrim.kt constants
private val FADE_HEIGHT = 180.dp
private const val STOPS = 16
private val TAP_GUARD_MARGIN = 8.dp

@Composable
fun BottomFadeScrim(
    modifier: Modifier = Modifier,
    fadeHeight: Dp = FADE_HEIGHT,
    pageColor: Color = MaterialTheme.colorScheme.background,
) {
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val brush = remember(pageColor) {
        Brush.verticalGradient(
            colorStops = Array(STOPS) { i ->
                val t = i / (STOPS - 1f)
                t to pageColor.copy(alpha = EaseInCubic.transform(t))
            },
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(navBottom + fadeHeight)
            .background(brush),
    )
}

/**
 * Exact BitChord dead touch strip beneath the floating bottom bar so near-miss taps beside
 * or around the bar never accidentally tap cards scrolling underneath.
 */
@Composable
fun FloatingBarsTapGuard(
    barsHeight: Dp = 74.dp,
    modifier: Modifier = Modifier,
) {
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(navBottom + barsHeight + TAP_GUARD_MARGIN)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent().changes.forEach { it.consume() }
                    }
                }
            },
    )
}
