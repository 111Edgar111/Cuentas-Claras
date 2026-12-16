package com.example.ui.components

import androidx.activity.compose.BackHandler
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.liquid.LiquidButton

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
            ),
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
                    .navigationBarsPadding()
                    .imePadding(),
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
