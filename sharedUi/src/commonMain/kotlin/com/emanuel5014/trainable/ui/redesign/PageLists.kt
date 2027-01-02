package com.emanuel5014.trainable.ui.redesign

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Lets a row that scrolls sideways run past the [side] margins of its page, to the edges of the screen. */
fun Modifier.bleed(side: Dp = Redesign.Margin): Modifier = layout { measurable, constraints ->
    val extra = side.roundToPx()
    val width = constraints.maxWidth + extra * 2
    val row = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
    layout(constraints.maxWidth, row.height) { row.placeRelative(-extra, 0) }
}

/** The chips of a page in one line, which scrolls to the edges of the screen when they do not fit. */
@Composable
fun PageChips(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) = Row(
    modifier.fillMaxWidth().bleed().horizontalScroll(rememberScrollState()).padding(horizontal = Redesign.Margin),
    horizontalArrangement = Arrangement.spacedBy(8.dp), content = content
)

/**
 * [items] of a page's list as one card, each its own item so a long one stays light; a line starting at [inset] between
 * two of them. The body is the solid one: over a drawing, frosting each row would show where they meet.
 */
fun <T> LazyListScope.pageGroup(
    items: List<T>,
    key: (T) -> Any,
    colors: RedesignColors,
    inset: Dp = 64.dp,
    body: Color = colors.cardMid,
    /** False where the rows change without moving (reduced motion). */
    moves: Boolean = true,
    row: @Composable (T) -> Unit
) = itemsIndexed(items, key = { _, item -> key(item) }) { index, item ->
    val top = if (index == 0) PageGroupRadius else 0.dp
    val bottom = if (index == items.lastIndex) PageGroupRadius else 0.dp
    Column((if (moves) Modifier.animateItem() else Modifier).clip(RoundedCornerShape(top, top, bottom, bottom)).background(body)) {
        row(item)
        if (index != items.lastIndex) SheetRowSeparator(colors, inset = inset)
    }
}

private val PageGroupRadius = 28.dp
