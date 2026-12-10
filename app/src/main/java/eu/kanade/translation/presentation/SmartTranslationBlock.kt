package eu.kanade.translation.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.sp
import eu.kanade.translation.model.TranslationBlock
import kotlin.math.max

/** Smallest font size a translation is allowed to shrink to. */
const val DEFAULT_MIN_FONT_SIZE_SP = 8

private const val MAX_FONT_SIZE_SP = 96

/** How far past the bubble the text may spill when keeping it readable matters more. */
private const val OVERFLOW_ALLOWANCE = 0.15f

private const val RTL_LINE_HEIGHT_FACTOR = 1.3f
private const val LTR_LINE_HEIGHT_FACTOR = 1.1f

@Composable
fun SmartTranslationBlock(
    modifier: Modifier = Modifier,
    block: TranslationBlock,
    scaleFactor: Float,
    fontFamily: FontFamily,
    isRtl: Boolean = false,
    minFontSizeSp: Int = DEFAULT_MIN_FONT_SIZE_SP,
    allowOverflow: Boolean = true,
) {
    val padX = block.symWidth * 2
    val padY = block.symHeight
    val xPx = max((block.x - padX / 2) * scaleFactor, 0.0f)
    val yPx = max((block.y - padY / 2) * scaleFactor, 0.0f)
    val width = ((block.width + padX) * scaleFactor).pxToDp()
    val height = ((block.height + padY) * scaleFactor).pxToDp()
    val isVertical = block.angle > 85
    val density = LocalDensity.current
    // Font size search is the expensive part of drawing a block, and zooming recomposes a lot.
    val sizeCache = remember { mutableMapOf<String, Int>() }

    Box(
        modifier = modifier
            .wrapContentSize(Alignment.CenterStart, true)
            .offset(xPx.pxToDp(), yPx.pxToDp())
            .requiredSize(width, height),
    ) {
        SubcomposeLayout { _ ->
            val maxWidthPx = with(density) { width.roundToPx() }
            val maxHeightPx = with(density) { height.roundToPx() }

            fun measureAt(sizeSp: Int) = subcompose(sizeSp) {
                Text(
                    text = block.translation,
                    fontSize = sizeSp.sp,
                    fontFamily = fontFamily,
                    color = Color.Black,
                    overflow = TextOverflow.Visible,
                    maxLines = Int.MAX_VALUE,
                    softWrap = true,
                    style = TextStyle(
                        textAlign = TextAlign.Center,
                        textDirection = if (isRtl) TextDirection.Rtl else TextDirection.Ltr,
                        lineHeight = (
                            sizeSp * if (isRtl) RTL_LINE_HEIGHT_FACTOR else LTR_LINE_HEIGHT_FACTOR
                            ).sp,
                    ),
                    modifier = Modifier
                        .width(width)
                        .rotate(if (isVertical) 0f else block.angle),
                )
            }[0].measure(Constraints(maxWidth = maxWidthPx))

            val cacheKey = "${block.translation}|$maxWidthPx|$maxHeightPx|$minFontSizeSp|$allowOverflow|$isRtl"
            var bestSize = sizeCache[cacheKey]
            if (bestSize == null) {
                val allowedHeight = if (allowOverflow) {
                    (maxHeightPx * (1f + OVERFLOW_ALLOWANCE)).toInt()
                } else {
                    maxHeightPx
                }
                var low = 1
                var high = MAX_FONT_SIZE_SP
                var fits = 0
                while (low <= high) {
                    val mid = (low + high) / 2
                    val result = measureAt(mid)
                    if (result.height <= allowedHeight && result.size.width <= maxWidthPx) {
                        fits = mid
                        low = mid + 1
                    } else {
                        high = mid - 1
                    }
                }
                // Arabic words do not get shorter when the font shrinks, so a bubble that is too
                // small for the text used to end up at 1-2sp and unreadable. Keep it legible and
                // let it spill out of the bubble instead.
                bestSize = if (allowOverflow) max(fits, minFontSizeSp) else max(fits, 1)
                sizeCache[cacheKey] = bestSize
            }

            val textPlaceable = measureAt(bestSize)
            val top = ((maxHeightPx - textPlaceable.height) / 2).coerceAtLeast(0)
            val left = ((maxWidthPx - textPlaceable.width) / 2).coerceAtLeast(0)
            layout(maxWidthPx, maxHeightPx) {
                textPlaceable.place(left, top)
            }
        }
    }
}
