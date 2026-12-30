package com.emanuel5014.trainable.ui.redesign

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.animation.togetherWith
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.core.tween
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/** The widest a page gets, its margins included: as wide as a sheet. On a wider window it stays in the middle. */
val PageWidth = 640.dp

/** What a window [window] wide keeps free on its left and on its right. */
internal data class Sides(val left: Float, val right: Float) {
    companion object {
        /**
         * For a page: what the system takes there ([left], [right]: the strip of the iPhone Duo is on one side only), and
         * what is left over [widest], shared between the two sides.
         */
        fun ofPage(window: Float, left: Float, right: Float, widest: Float): Sides {
            val over = ((window - left - right - widest) / 2).coerceAtLeast(0f)
            return Sides(left + over, right + over)
        }

        /** For a sheet, which lies in the middle of the whole window: only what the system takes of the sheet itself. */
        fun ofSheet(window: Float, left: Float, right: Float, widest: Float): Sides {
            val outside = ((window - widest) / 2).coerceAtLeast(0f)
            return Sides((left - outside).coerceAtLeast(0f), (right - outside).coerceAtLeast(0f))
        }
    }
}

/** From how wide, once the system took its sides, a window has room for two columns; the widest both get together; what is between them. */
private val TwoColumns = 840.dp
/** The same for a phone held as a book, whose halves are two pages anyway: each as wide as a small phone. */
private val TwoPages = 640.dp
private val ColumnsWidth = 1080.dp
internal val ColumnsGap = 24.dp

/**
 * The two columns of a wide window: what each leaves free at the sides of the window, on top of the margins of what is in
 * it. They meet in the middle of the window, where a phone that folds has its fold.
 */
internal data class ColumnSides(val left: Sides, val right: Sides) {
    companion object {
        /**
         * Null when the window has no room for two: less than [narrowest] once the system took [left] and [right]. They
         * meet at [middle], [gap] apart.
         */
        fun of(
            window: Float, left: Float, right: Float, narrowest: Float, widest: Float, gap: Float, margin: Float, middle: Float = window / 2
        ): ColumnSides? {
            val free = window - left - right
            if (free < narrowest) return null
            val over = ((free - widest) / 2).coerceAtLeast(0f)
            val inner = gap / 2 - margin
            return ColumnSides(Sides(left + over, window - middle + inner), Sides(middle + inner, right + over))
        }
    }
}

/** [ColumnSides] as paddings of the whole window. */
@Immutable
class PageColumns(val left: PaddingValues, val right: PaddingValues)

/** The two columns of this window, null when it has room for one. */
@Composable
fun rememberPageColumns(): PageColumns? {
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    val safe = WindowInsets.safeDrawing
    val window = LocalWindowInfo.current.containerSize.width.toFloat()
    val fold = bookFold
    val columns = with(density) {
        ColumnSides.of(
            window, safe.getLeft(density, direction).toFloat(), safe.getRight(density, direction).toFloat(),
            (if (fold != null) TwoPages else TwoColumns).toPx(), ColumnsWidth.toPx(), ColumnsGap.toPx() + (fold?.thickness ?: 0f), Redesign.Margin.toPx(),
            fold?.middle ?: (window / 2)
        )
    }
    return remember(columns, density, direction) { columns?.let { PageColumns(it.left.toPadding(density, direction), it.right.toPadding(density, direction)) } }
}

/** The sides of the column [content] is in, when it is not in the whole window: see [pageSides]. */
private val LocalPageSides = staticCompositionLocalOf<PaddingValues?> { null }

/** What is in [content] takes [sides] as those of its page; null leaves it as it is. */
@Composable
fun WithPageSides(sides: PaddingValues?, content: @Composable () -> Unit) =
    CompositionLocalProvider(LocalPageSides provides (sides ?: LocalPageSides.current), content = content)

/**
 * The column of a wide window the content is in: how far the half of the window it stands on goes past it, and whether
 * what runs out of it has to fade before its end.
 */
@Immutable
internal class WindowColumn(val pastStart: Dp, val pastEnd: Dp, val fadesStart: Boolean, val fadesEnd: Boolean)

internal val LocalColumn = staticCompositionLocalOf<WindowColumn?> { null }

/** [content] in the left column of [columns], which is all the window it knows of; where it was when they are null. */
@Composable
fun InLeftColumn(columns: PageColumns?, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    if (columns == null) return content()
    val outer = columns.left.calculateStartPadding(LocalLayoutDirection.current)
    InColumn(columns.left, remember(outer) { WindowColumn(outer, PastTheMiddle, fadesStart = outer > 0.dp, fadesEnd = true) }, modifier) { content() }
}

/** [content] in the right column of [columns], which is all the window it knows of. */
@Composable
fun InRightColumn(columns: PageColumns, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val outer = columns.right.calculateEndPadding(LocalLayoutDirection.current)
    InColumn(columns.right, remember(outer) { WindowColumn(PastTheMiddle, outer, fadesStart = true, fadesEnd = outer > 0.dp) }, modifier, content)
}

/** The margins of a column go over the middle of the window. */
private val PastTheMiddle = ColumnsGap / 2 - Redesign.Margin

@Composable
private fun InColumn(sides: PaddingValues, column: WindowColumn, modifier: Modifier, content: @Composable BoxScope.() -> Unit) = Box(Modifier.padding(sides).then(modifier)) {
    CompositionLocalProvider(LocalColumn provides column, LocalPageSides provides NoSides) { content() }
}

private val NoSides = PaddingValues(0.dp)

/** What is open beside a list, [chosen] in it: one fades into the next. Nothing when the list has nothing. */
@Composable
fun <T : Any> BesideTheList(chosen: T?, content: @Composable (T) -> Unit) = AnimatedContent(
    targetState = chosen,
    transitionSpec = { fadeIn(tween(RedesignMotion.OPEN)) togetherWith fadeOut(tween(RedesignMotion.CLOSE)) using null },
    label = "beside",
    modifier = Modifier.fillMaxSize()
) { shown -> Box(Modifier.fillMaxSize()) { if (shown != null) content(shown) } }

/** What opens over the whole window from inside a column. */
@Composable
fun OutOfColumn(content: @Composable () -> Unit) = CompositionLocalProvider(LocalColumn provides null, LocalPageSides provides null, content = content)

/** As wide as the half of the window its column stands on. */
@Composable
internal fun Modifier.fillsHalf(): Modifier {
    val column = LocalColumn.current ?: return this
    return layout { measurable, constraints ->
        val before = column.pastStart.roundToPx()
        val width = (constraints.maxWidth + before + column.pastEnd.roundToPx()).coerceAtLeast(0)
        val half = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
        layout(constraints.maxWidth, half.height) { half.place(-before, 0) }
    }
}

/** What the bar and the buttons over it leave free at their sides: in a wide window they stay in the left column, off the fold. */
@Composable
fun barSides(): PaddingValues = rememberPageColumns()?.left ?: pageSides()

@Composable
private fun sides(of: (window: Float, left: Float, right: Float, widest: Float) -> Sides): PaddingValues {
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    val safe = WindowInsets.safeDrawing
    val window = LocalWindowInfo.current.containerSize.width.toFloat()
    val sides = with(density) { of(window, safe.getLeft(density, direction).toFloat(), safe.getRight(density, direction).toFloat(), PageWidth.toPx()) }
    return sides.toPadding(density, direction)
}

private fun Sides.toPadding(density: Density, direction: LayoutDirection): PaddingValues = with(density) {
    if (direction == LayoutDirection.Ltr) PaddingValues(start = left.toDp(), end = right.toDp()) else PaddingValues(start = right.toDp(), end = left.toDp())
}

/**
 * What a page of the whole window leaves free at its sides, on top of its own [Redesign.Margin]: nothing on a phone held
 * upright. Backgrounds go on to the edges; what is read and touched stays between these. In a phone held as a book it is
 * the left page, off the fold.
 */
@Composable
fun pageSides(): PaddingValues = LocalPageSides.current ?: (if (bookFold != null) rememberPageColumns()?.left else null) ?: sides(Sides::ofPage)

/** Only what the system takes at the sides, for what is as wide as the window lets it be. */
@Composable
fun windowSides(): PaddingValues = if (LocalColumn.current != null) NoSides else sides { _, left, right, _ -> Sides(left, right) }

/** What the content of a sheet leaves free at its sides, on top of its own margins; see [offTheFold] for where the sheet is. */
@Composable
internal fun sheetSides(): PaddingValues = if (bookFold != null) sides { _, _, right, _ -> Sides(0f, right) } else sides(Sides::ofSheet)

/** The padding of a list as wide as the window, so that a finger scrolls it from anywhere: see [pageSides]. */
@Composable
fun pagePadding(top: Dp, bottom: Dp, margin: Dp = Redesign.Margin): PaddingValues {
    val sides = pageSides()
    val direction = LocalLayoutDirection.current
    return PaddingValues(
        start = sides.calculateStartPadding(direction) + margin, top = top,
        end = sides.calculateEndPadding(direction) + margin, bottom = bottom
    )
}
