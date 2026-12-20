/*
 * Verbatim port of BitChord's GlassNavBar.kt (GPL-3.0):
 * https://github.com/kushagrasinghx/BitChord
 * Built over BitChord's verbatim FloatingTabBar + GlassSelectionPill.
 */
@file:OptIn(ExperimentalSharedTransitionApi::class)

package com.example.ui.components

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.floatingtabbar.FloatingTabBar
import com.example.ui.components.floatingtabbar.FloatingTabBarDefaults
import com.example.ui.components.floatingtabbar.FloatingTabBarScrollConnection
import com.example.ui.haptics.Haptic
import com.example.ui.haptics.rememberHaptics

data class GlassNavTab(
    val label: String,
    val icon: ImageVector,
)

internal val PILL_INSET = 4.dp
internal val NAV_BAR_GUTTER = 19.dp
internal val NAV_BAR_LIFT = 6.dp
internal val TAB_VERTICAL_PADDING = 6.5.dp
internal val TAB_ICON_LABEL_GAP = 1.dp
internal val TAB_ICON_SIZE = 28.dp
private val INLINE_GUTTER = 28.dp
private val INLINE_SPACING = 14.dp
private val INLINE_LIFT = 7.dp

@Composable
internal fun tabLabelStyle(): TextStyle =
    MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 0.5.sp)

/**
 * Exact verbatim BitChord GlassNavBar using FloatingTabBar + GlassSelectionPill + SharedTransitionLayout.
 * Expanded: unified floating Liquid Glass pill with tabs + standalone action merged as last tab.
 * Collapsed (on scroll down): smoothly morphs via sharedElement into two centered 48dp glass circles.
 */
@Composable
fun GlassNavBar(
    tabs: List<GlassNavTab>,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    standaloneAction: GlassNavTab,
    onStandaloneActionClick: () -> Unit,
    scrollConnection: FloatingTabBarScrollConnection,
    modifier: Modifier = Modifier,
    onActiveTabTap: () -> Unit = {},
) {
    val pillShape = remember { RoundedCornerShape(percent = 50) }
    val contentColor = glassContentColor()
    val selectedColor = contentColor
    val unselectedColor = contentColor.copy(alpha = 0.65f)
    val haptics = rememberHaptics()

    val currentOnTabSelected by rememberUpdatedState(onTabSelected)
    val currentOnStandaloneClick by rememberUpdatedState(onStandaloneActionClick)
    val currentOnActiveTabTap by rememberUpdatedState(onActiveTabTap)

    val glassSurface: @Composable () -> Modifier = { Modifier.liquidGlass(shape = pillShape) }

    FloatingTabBar(
        selectedTabKey = selectedIndex,
        scrollConnection = scrollConnection,
        modifier = modifier
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = NAV_BAR_GUTTER)
            .padding(bottom = NAV_BAR_LIFT)
            .fillMaxWidth(),
        tabBarContentModifier = glassSurface,
        colors = FloatingTabBarDefaults.colors(
            backgroundColor = Color.Transparent,
            accessoryBackgroundColor = Color.Transparent,
            indicatorColor = glassIndicatorColor(),
        ),
        elevations = FloatingTabBarDefaults.elevations(
            inlineElevation = 0.dp,
            expandedElevation = 0.dp,
        ),
        sizes = FloatingTabBarDefaults.sizes(
            tabBarContentPadding = PaddingValues(PILL_INSET),
            tabExpandedContentPadding = PaddingValues(vertical = TAB_VERTICAL_PADDING),
            inlineComponentSpacing = INLINE_SPACING,
            inlineBarPadding = PaddingValues(
                start = INLINE_GUTTER - NAV_BAR_GUTTER,
                end = INLINE_GUTTER - NAV_BAR_GUTTER,
                bottom = INLINE_LIFT,
            ),
        ),
        contentKey = remember(selectedIndex, tabs, standaloneAction, contentColor) {
            listOf(selectedIndex, tabs, standaloneAction, contentColor)
        },
        mergeStandaloneWhenExpanded = true,
    ) {
        tabs.forEachIndexed { index, tab ->
            val isSelected = index == selectedIndex
            val tint = if (isSelected) selectedColor else unselectedColor
            val onClick = {
                if (isSelected) {
                    currentOnActiveTabTap()
                } else {
                    haptics.play(Haptic.Select)
                }
                currentOnTabSelected(index)
            }
            val icon = @Composable {
                Icon(
                    imageVector = tab.icon,
                    contentDescription = tab.label,
                    tint = tint,
                    modifier = Modifier.size(TAB_ICON_SIZE),
                )
            }
            val title = @Composable {
                Text(
                    text = tab.label,
                    style = tabLabelStyle(),
                    color = tint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = TAB_ICON_LABEL_GAP),
                )
            }
            tab(key = index, icon = icon, title = title, onClick = onClick)
        }

        // Standalone action (like BitChord's Search tab): merged into pill when expanded,
        // pops out as its own 48dp circle beside the active tab circle when collapsed.
        standaloneTab(
            key = tabs.size,
            icon = {
                Icon(
                    imageVector = standaloneAction.icon,
                    contentDescription = standaloneAction.label,
                    tint = contentColor,
                    modifier = Modifier.size(TAB_ICON_SIZE),
                )
            },
            title = {
                Text(
                    text = standaloneAction.label,
                    style = tabLabelStyle(),
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = TAB_ICON_LABEL_GAP),
                )
            },
            onClick = {
                haptics.play(Haptic.Tap)
                currentOnStandaloneClick()
            },
        )
    }
}
