/*
 * Adapted from BitChord's SfIcons.kt (GPL-3.0):
 * https://github.com/kushagrasinghx/BitChord
 * Uses Jetpack_SF_Symbols with BitChord's Bold optical stroke thickening and shared 31f canvas.
 */
package com.example.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import com.composables.sfsymbols.SfSymbols
import com.composables.sfsymbols.monochrome.SFArchivebox
import com.composables.sfsymbols.monochrome.SFArrowDownCircle
import com.composables.sfsymbols.monochrome.SFArrowDownDocument
import com.composables.sfsymbols.monochrome.SFArrowTrianglehead2Clockwise
import com.composables.sfsymbols.monochrome.SFArrowUpArrowDown
import com.composables.sfsymbols.monochrome.SFArrowUpCircle
import com.composables.sfsymbols.monochrome.SFArrowUpDocument
import com.composables.sfsymbols.monochrome.SFBanknote
import com.composables.sfsymbols.monochrome.SFBuildingColumns
import com.composables.sfsymbols.monochrome.SFCalendar
import com.composables.sfsymbols.monochrome.SFCar
import com.composables.sfsymbols.monochrome.SFCheckmark
import com.composables.sfsymbols.monochrome.SFCheckmarkCircle
import com.composables.sfsymbols.monochrome.SFCheckmarkIcloud
import com.composables.sfsymbols.monochrome.SFChevronBackward
import com.composables.sfsymbols.monochrome.SFChevronDown
import com.composables.sfsymbols.monochrome.SFChevronRight
import com.composables.sfsymbols.monochrome.SFCircle
import com.composables.sfsymbols.monochrome.SFCircleLefthalfFilled
import com.composables.sfsymbols.monochrome.SFClock
import com.composables.sfsymbols.monochrome.SFCreditcard
import com.composables.sfsymbols.monochrome.SFDocumentOnDocument
import com.composables.sfsymbols.monochrome.SFExclamationmarkCircle
import com.composables.sfsymbols.monochrome.SFExclamationmarkTriangle
import com.composables.sfsymbols.monochrome.SFEye
import com.composables.sfsymbols.monochrome.SFEyeSlash
import com.composables.sfsymbols.monochrome.SFGearshape
import com.composables.sfsymbols.monochrome.SFIcloud
import com.composables.sfsymbols.monochrome.SFIcloudAndArrowUp
import com.composables.sfsymbols.monochrome.SFIcloudSlash
import com.composables.sfsymbols.monochrome.SFIphone
import com.composables.sfsymbols.monochrome.SFLock
import com.composables.sfsymbols.monochrome.SFMoon
import com.composables.sfsymbols.monochrome.SFPencil
import com.composables.sfsymbols.monochrome.SFPerson
import com.composables.sfsymbols.monochrome.SFPerson2
import com.composables.sfsymbols.monochrome.SFPersonCropCircleFill
import com.composables.sfsymbols.monochrome.SFPlus
import com.composables.sfsymbols.monochrome.SFRectanglePortraitAndArrowRight
import com.composables.sfsymbols.monochrome.SFSparkles
import com.composables.sfsymbols.monochrome.SFSquareGrid2x2
import com.composables.sfsymbols.monochrome.SFSunMax
import com.composables.sfsymbols.monochrome.SFTag
import com.composables.sfsymbols.monochrome.SFTrash
import com.composables.sfsymbols.monochrome.SFXmark

object SfIcons {
    val AccountBalance: ImageVector by lazy { bold(SfSymbols.Monochrome.SFBuildingColumns) }
    val AccountPlaceholder: ImageVector by lazy { bold(SfSymbols.Monochrome.SFPersonCropCircleFill) }
    val Add: ImageVector by lazy { bold(SfSymbols.Monochrome.SFPlus) }
    val ArrowBack: ImageVector by lazy { bold(SfSymbols.Monochrome.SFChevronBackward) }
    val ArrowDown: ImageVector by lazy { bold(SfSymbols.Monochrome.SFArrowDownCircle) }
    val ArrowUp: ImageVector by lazy { bold(SfSymbols.Monochrome.SFArrowUpCircle) }
    val AutoAwesome: ImageVector by lazy { bold(SfSymbols.Monochrome.SFSparkles) }
    val Bag: ImageVector by lazy { bold(SfSymbols.Monochrome.SFTag) }
    val Banknote: ImageVector by lazy { bold(SfSymbols.Monochrome.SFBanknote) }
    val Calendar: ImageVector by lazy { bold(SfSymbols.Monochrome.SFCalendar) }
    val Car: ImageVector by lazy { bold(SfSymbols.Monochrome.SFCar) }
    val Check: ImageVector by lazy { bold(SfSymbols.Monochrome.SFCheckmark) }
    val CheckCircle: ImageVector by lazy { bold(SfSymbols.Monochrome.SFCheckmarkCircle) }
    val ChevronDown: ImageVector by lazy { bold(SfSymbols.Monochrome.SFChevronDown) }
    val ChevronRight: ImageVector by lazy { bold(SfSymbols.Monochrome.SFChevronRight) }
    val Circle: ImageVector by lazy { bold(SfSymbols.Monochrome.SFCircle) }
    val Clock: ImageVector by lazy { bold(SfSymbols.Monochrome.SFClock) }
    val Close: ImageVector by lazy { bold(SfSymbols.Monochrome.SFXmark) }
    val Cloud: ImageVector by lazy { bold(SfSymbols.Monochrome.SFIcloud) }
    val CloudDone: ImageVector by lazy { bold(SfSymbols.Monochrome.SFCheckmarkIcloud) }
    val CloudOff: ImageVector by lazy { bold(SfSymbols.Monochrome.SFIcloudSlash) }
    val CloudUpload: ImageVector by lazy { bold(SfSymbols.Monochrome.SFIcloudAndArrowUp) }
    val Contacts: ImageVector by lazy { bold(SfSymbols.Monochrome.SFPerson2) }
    val CreditCard: ImageVector by lazy { bold(SfSymbols.Monochrome.SFCreditcard) }
    val DarkMode: ImageVector by lazy { bold(SfSymbols.Monochrome.SFMoon) }
    val Delete: ImageVector by lazy { bold(SfSymbols.Monochrome.SFTrash) }
    val Edit: ImageVector by lazy { bold(SfSymbols.Monochrome.SFPencil) }
    val Error: ImageVector by lazy { bold(SfSymbols.Monochrome.SFExclamationmarkCircle) }
    val Export: ImageVector by lazy { bold(SfSymbols.Monochrome.SFArrowUpDocument) }
    val Grid: ImageVector by lazy { bold(SfSymbols.Monochrome.SFSquareGrid2x2) }
    val Import: ImageVector by lazy { bold(SfSymbols.Monochrome.SFArrowDownDocument) }
    val LightMode: ImageVector by lazy { bold(SfSymbols.Monochrome.SFSunMax) }
    val Lock: ImageVector by lazy { bold(SfSymbols.Monochrome.SFLock) }
    val Logout: ImageVector by lazy { bold(SfSymbols.Monochrome.SFRectanglePortraitAndArrowRight) }
    val Person: ImageVector by lazy { bold(SfSymbols.Monochrome.SFPerson) }
    val Phone: ImageVector by lazy { bold(SfSymbols.Monochrome.SFIphone) }
    val Receipt: ImageVector by lazy { bold(SfSymbols.Monochrome.SFDocumentOnDocument) }
    val Settings: ImageVector by lazy { bold(SfSymbols.Monochrome.SFGearshape) }
    val Swap: ImageVector by lazy { bold(SfSymbols.Monochrome.SFArrowUpArrowDown) }
    val Sync: ImageVector by lazy { bold(SfSymbols.Monochrome.SFArrowTrianglehead2Clockwise) }
    val Theme: ImageVector by lazy { bold(SfSymbols.Monochrome.SFCircleLefthalfFilled) }
    val Update: ImageVector by lazy { bold(SfSymbols.Monochrome.SFArrowDownCircle) }
    /** Verbatim BitChord top-bar Upgrade icon (arrow rising out of a bar, Icons.Rounded.Upgrade). */
    val Upgrade: ImageVector by lazy {
        ImageVector.Builder(
            name = "Rounded.Upgrade",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                // Bottom bar (rounded)
                moveTo(16f, 19f)
                curveTo(16f, 19.55f, 15.55f, 20f, 15f, 20f)
                horizontalLineTo(9f)
                curveTo(8.45f, 20f, 8f, 19.55f, 8f, 19f)
                curveTo(8f, 18.45f, 8.45f, 18f, 9f, 18f)
                horizontalLineTo(15f)
                curveTo(15.55f, 18f, 16f, 18.45f, 16f, 19f)
                close()
                // Upward arrow shaft + head
                moveTo(11f, 7.99f)
                verticalLineTo(15f)
                curveTo(11f, 15.55f, 11.45f, 16f, 12f, 16f)
                curveTo(12.55f, 16f, 13f, 15.55f, 13f, 15f)
                verticalLineTo(7.99f)
                horizontalLineTo(14.79f)
                curveTo(15.24f, 7.99f, 15.46f, 7.45f, 15.14f, 7.14f)
                lineTo(12.35f, 4.35f)
                curveTo(12.15f, 4.15f, 11.84f, 4.15f, 11.64f, 4.35f)
                lineTo(8.85f, 7.14f)
                curveTo(8.54f, 7.45f, 8.76f, 7.99f, 9.21f, 7.99f)
                horizontalLineTo(11f)
                close()
            }
        }.build()
    }
    val Visibility: ImageVector by lazy { bold(SfSymbols.Monochrome.SFEye) }
    val VisibilityOff: ImageVector by lazy { bold(SfSymbols.Monochrome.SFEyeSlash) }
    val Wallet: ImageVector by lazy { bold(SfSymbols.Monochrome.SFArchivebox) }
    val Warning: ImageVector by lazy { bold(SfSymbols.Monochrome.SFExclamationmarkTriangle) }

    internal const val BOLD_STROKE = 0.9f
    internal const val CANVAS = 31f

    internal inline fun canvas(
        name: String,
        width: Float,
        height: Float,
        autoMirror: Boolean = false,
        content: ImageVector.Builder.() -> Unit,
    ): ImageVector {
        val fit = minOf(1f, CANVAS / width, CANVAS / height)
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = CANVAS,
            viewportHeight = CANVAS,
            autoMirror = autoMirror,
        ).apply {
            addGroup(
                translationX = (CANVAS - width * fit) / 2f,
                translationY = (CANVAS - height * fit) / 2f,
                scaleX = fit,
                scaleY = fit,
            )
            content()
            clearGroup()
        }.build()
    }

    private fun bold(regular: ImageVector): ImageVector {
        val pad = BOLD_STROKE / 2f
        return canvas(
            name = regular.name + ".bold",
            width = regular.viewportWidth + pad * 2f,
            height = regular.viewportHeight + pad * 2f,
            autoMirror = regular.autoMirror,
        ) {
            addGroup(translationX = pad, translationY = pad)
            copyInto(this, regular.root)
            clearGroup()
        }
    }

    internal fun copyInto(builder: ImageVector.Builder, group: VectorGroup, extraStroke: Float = BOLD_STROKE) {
        for (node in group) {
            when (node) {
                is VectorGroup -> {
                    builder.addGroup(
                        name = node.name,
                        rotate = node.rotation,
                        pivotX = node.pivotX,
                        pivotY = node.pivotY,
                        scaleX = node.scaleX,
                        scaleY = node.scaleY,
                        translationX = node.translationX,
                        translationY = node.translationY,
                        clipPathData = node.clipPathData,
                    )
                    copyInto(builder, node, extraStroke)
                    builder.clearGroup()
                }
                is VectorPath -> builder.addPath(
                    pathData = node.pathData,
                    pathFillType = node.pathFillType,
                    name = node.name,
                    fill = node.fill,
                    fillAlpha = 1f,
                    stroke = node.stroke ?: node.fill,
                    strokeAlpha = 1f,
                    strokeLineWidth = node.strokeLineWidth + extraStroke,
                    strokeLineCap = node.strokeLineCap,
                    strokeLineJoin = StrokeJoin.Round,
                    strokeLineMiter = node.strokeLineMiter,
                )
            }
        }
    }
}
