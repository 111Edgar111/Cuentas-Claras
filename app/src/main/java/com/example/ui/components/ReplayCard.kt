/*
 * Verbatim port of BitChord's ReplayCard.kt (GPL-3.0):
 * https://github.com/kushagrasinghx/BitChord
 * Apple Wallet embossed credit-card geometry (85.6 × 54mm = 1.586:1), MeshGradientBackground,
 * PolishedInk metallic gradient + EmbossShadow raised typography.
 */
package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

/**
 * Verbatim BitChord ReplayCreditCard adapted for headline debt/receivable amounts:
 * - Physical Apple Wallet proportions (1.586:1 default, or optional compact height for Dashboard)
 * - Live crossfading [MeshGradientBackground] (`blurRadius = 34.dp`) + BitChord's dark foot scrim
 * - Metallic embossed headline figure ([PolishedInk] + [EmbossShadow])
 * - Monospace [Embossed] cardholder / concept line and right-aligned stat/date footer
 * - Integrated hairline progress fill when [progress] is provided
 */
@Composable
fun BitChordWalletHeroCard(
    eyebrow: String,
    amountText: String,
    currencySuffix: String = "MXN",
    palette: MeshPalette,
    trackKey: Any?,
    modifier: Modifier = Modifier,
    topEndIcon: ImageVector? = null,
    topEndBadge: String? = null,
    subtitle: String? = null,
    holderLine: String? = null,
    holderDetail: String? = null,
    trailingCaption: String? = null,
    trailingValue: String? = null,
    progress: Float? = null,
    progressColor: Color = Color(0xFF34D399),
    animatedMesh: Boolean = true,
    compactHeight: Dp? = null,
    onClick: (() -> Unit)? = null,
) {
    val sizeModifier = if (compactHeight != null) {
        modifier
            .fillMaxWidth()
            .height(compactHeight)
    } else {
        modifier
            .fillMaxWidth()
            .aspectRatio(CARD_RATIO)
    }

    Box(
        modifier = sizeModifier
            .shadow(16.dp, CardShape, clip = false, ambientColor = Color.Black.copy(alpha = 0.28f), spotColor = Color.Black.copy(alpha = 0.34f))
            .clip(CardShape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
        MeshGradientBackground(
            palette = palette,
            trackKey = trackKey,
            blurRadius = 34.dp,
            animated = animatedMesh,
            colorFadeMillis = 900,
        )

        // Exact BitChord bottom deepening scrim so embossed white ink always reads cleanly
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = 0.16f),
                        0.55f to Color.Black.copy(alpha = 0.30f),
                        1.0f to Color.Black.copy(alpha = 0.56f),
                    ),
                )
                .border(0.5.dp, Color.White.copy(alpha = 0.16f), CardShape),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 18.dp),
        ) {
            // Top corners: eyebrow on the left, icon or badge on the right (BitChord ReplayCard anatomy)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = eyebrow.uppercase(Locale.getDefault()),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.W700,
                    letterSpacing = 1.4.sp,
                    lineHeight = 14.sp,
                    color = Color.White.copy(alpha = 0.74f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (topEndBadge != null) {
                    Spacer(Modifier.width(10.dp))
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f))
                            .border(0.5.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = topEndBadge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.W600,
                            color = Color.White.copy(alpha = 0.92f),
                            maxLines = 1,
                        )
                    }
                } else if (topEndIcon != null) {
                    Spacer(Modifier.width(10.dp))
                    Icon(
                        imageVector = topEndIcon,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.90f),
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            Spacer(Modifier.weight(1f))

            // Headline embossed amount (PolishedInk + EmbossShadow from BitChord ReplayCard.kt)
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = amountText,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 36.sp,
                        lineHeight = 40.sp,
                        fontWeight = FontWeight.W800,
                        letterSpacing = (-0.8).sp,
                        brush = PolishedInk,
                        shadow = EmbossShadow,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (currencySuffix.isNotBlank()) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = currencySuffix,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.W700,
                            letterSpacing = 1.2.sp,
                        ),
                        color = Color.White.copy(alpha = 0.62f),
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                }
            }

            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle.uppercase(Locale.getDefault()),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.W700,
                    letterSpacing = 1.6.sp,
                    color = Color.White.copy(alpha = 0.66f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }

            if (progress != null) {
                val animatedProgress by animateFloatAsState(
                    targetValue = progress.coerceIn(0f, 1f),
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                    label = "wallet_card_progress",
                )
                Spacer(Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.18f)),
                ) {
                    if (animatedProgress > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animatedProgress)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(progressColor),
                        )
                    }
                }
            }

            Spacer(Modifier.weight(0.85f))

            // Footer embossed cardholder / detail + right-aligned date/stat
            if (!holderLine.isNullOrBlank() || !trailingValue.isNullOrBlank()) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Column(Modifier.weight(1f)) {
                        if (!holderLine.isNullOrBlank()) {
                            EmbossedText(
                                text = holderLine.uppercase(Locale.getDefault()),
                                size = 12.sp,
                            )
                        }
                        if (!holderDetail.isNullOrBlank()) {
                            Text(
                                text = holderDetail,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.65f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (!trailingValue.isNullOrBlank()) {
                        Spacer(Modifier.width(10.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            if (!trailingCaption.isNullOrBlank()) {
                                Text(
                                    text = trailingCaption.uppercase(Locale.getDefault()),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 8.sp,
                                    lineHeight = 9.sp,
                                    letterSpacing = 0.9.sp,
                                    color = Color.White.copy(alpha = 0.58f),
                                    textAlign = TextAlign.End,
                                )
                            }
                            EmbossedText(text = trailingValue, size = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Verbatim BitChord Embossed text: monospace, wide tracking, PolishedInk metallic gradient
 * and dark offset shadow so the line reads as pressed into the card.
 */
@Composable
fun EmbossedText(text: String, size: TextUnit) {
    Text(
        text = text,
        style = TextStyle(
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.W600,
            fontSize = size,
            letterSpacing = 1.6.sp,
            brush = PolishedInk,
            shadow = EmbossShadow,
        ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/** The fill on every raised line: bright along the top edge, cooler below. */
private val PolishedInk = Brush.verticalGradient(
    listOf(Color(0xFFFFFFFF), Color(0xFFF3F4F8), Color(0xFFC9CCD6)),
)

/** What makes the fill above read as raised rather than merely pale. */
private val EmbossShadow = Shadow(
    color = Color(0x99000000),
    offset = Offset(0f, 2.5f),
    blurRadius = 4f,
)

private val CardShape = ContinuousCornerShape(22.dp)

/** 85.6mm × 54mm, exact credit-card aspect ratio from BitChord ReplayCard.kt. */
const val CARD_RATIO = 1.586f
