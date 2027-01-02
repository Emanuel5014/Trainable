package com.emanuel5014.trainable.ui.redesign

import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.layout.layout
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs

/** The titles a section draws: its own, the grey one after it, and those that only a moving strip uncovers at its two ends. */
enum class StripTitle { Before, Own, Next, After }

/** How a title is drawn: [ink] from the grey of one that waits (0) to that of the section on screen (1), and its opacity. */
data class TitleInk(val ink: Float, val alpha: Float)

/**
 * The strip of the sections' titles, as on Windows Phone: all of them on one line that moves as one piece, under the finger
 * and after it. The title that leaves goes on past the edge and turns grey while the grey one takes its place and its ink.
 *
 * Two sections draw it while they change: where they both hold a title, the one that comes in draws it.
 */
object TitleStripMath {
    /** Between two titles, in dp. */
    const val GAP = 24f

    /** The strip's own time, in ms: slower than what is under it, or the eye cannot follow it. */
    const val LENGTH = 600f

    /** How far (dp) the finger has pulled when the title after the grey one is all there. */
    const val AFTER = 56f

    /** How far the strip goes: from one title to the next one, or all of a screen when the two are not neighbours. */
    fun step(way: Int, neighbours: Boolean, old: Int, oldHead: Int, new: Int, newHead: Int, gap: Float, screen: Int): Float = when {
        !neighbours -> maxOf(screen.toFloat(), (if (way > 0) oldHead else newHead) + gap)
        else -> (if (way > 0) old else new).takeIf { it > 0 }?.plus(gap) ?: (screen / 2f)
    }

    /**
     * How close the finger has brought the title that comes, from 0 in its own place to 1 in that of the section on
     * screen, [step] away.
     */
    fun near(drag: Float, step: Float): Float = if (step <= 0f) 0f else (abs(drag) / step).coerceIn(0f, 1f)

    /**
     * The section that comes in: [turn] goes from 0 to 1, [old] is how much of the old section's titles was in sight (they
     * may have been scrolled away), [heldInk] the ink its title had, [comingInk] that of the title that comes, which the
     * finger may have lit already, [after] how much of the title past the grey one the finger had uncovered.
     */
    fun entering(
        title: StripTitle, way: Int, neighbours: Boolean, turn: Float, old: Float, heldInk: Float, comingInk: Float, after: Float
    ): TitleInk = when (title) {
        StripTitle.Own -> TitleInk(mix(comingInk, 1f, turn), if (neighbours && way > 0) mix(old, 1f, turn) else 1f)
        StripTitle.Next -> when {
            !neighbours -> TitleInk(0f, 1f)
            way > 0 -> TitleInk(0f, mix(after, 1f, turn))
            else -> TitleInk(heldInk * (1f - turn), mix(old, 1f, turn))
        }
        else -> TitleInk(0f, 0f)
    }

    /** The section that goes away; [new] is how much of the new one's titles is in sight, and so draws what they share. */
    fun leaving(title: StripTitle, way: Int, neighbours: Boolean, turn: Float, new: Float, heldInk: Float): TitleInk {
        val ink = heldInk * (1f - turn)
        val shared = (1f - new) * (1f - turn)
        return when (title) {
            StripTitle.Own -> TitleInk(ink, if (neighbours && way < 0) shared else 1f)
            StripTitle.Next -> TitleInk(0f, if (!neighbours) 1f else if (way > 0) shared else 1f - turn)
            else -> TitleInk(0f, 0f)
        }
    }

    /**
     * The section on screen with the finger on it, [drag] dp away from its place: its title gives its ink to the one
     * that comes, the more the closer that is ([near]).
     */
    fun shown(title: StripTitle, drag: Float, near: Float = 0f): TitleInk = when (title) {
        StripTitle.Own -> TitleInk(1f - near, 1f)
        StripTitle.Next -> TitleInk(if (drag < 0f) near else 0f, 1f)
        StripTitle.Before -> TitleInk(if (drag > 0f) near else 0f, (drag / GAP).coerceIn(0f, 1f))
        StripTitle.After -> TitleInk(0f, uncovered(drag))
    }

    fun uncovered(drag: Float): Float = (-drag / AFTER).coerceIn(0f, 1f)

    private fun mix(from: Float, to: Float, at: Float) = from + (to - from) * at
}

/**
 * The big title of a section with the [next] one in grey beside it, cut by the edge of the screen: a tap goes there.
 * It fades by its inks, never as a layer: one that fades is cut at its bounds.
 */
@Composable
internal fun SectionTitles(title: String, next: String, onNext: () -> Unit, colors: RedesignColors, bar: TopBarProgress, modifier: Modifier = Modifier) {
    val page = LocalPivotPage.current
    val style = LocalTextStyle.current.merge(
        TextStyle(fontSize = 46.sp, lineHeight = 52.sp, fontWeight = FontWeight.Medium, letterSpacing = (-1.2).sp)
    )
    if (page != null) SideEffect {
        page.title = title
        page.titlesInSight = { bar.bigTitle }
    }
    @Composable
    fun Title(text: String, which: StripTitle, modifier: Modifier) = BasicText(
        text, style = style, maxLines = 1, softWrap = false, overflow = TextOverflow.Visible, modifier = modifier,
        color = {
            val drawn = page?.titleInk(which) ?: TitleStripMath.shown(which, 0f)
            val ink = lerp(colors.peek, colors.on, drawn.ink)
            ink.copy(alpha = ink.alpha * drawn.alpha * bar.bigTitle)
        }
    )
    Layout(
        modifier = modifier.fadesBeforeSystem().graphicsLayer { translationX = page?.titleShift() ?: 0f },
        content = {
            Title(title, StripTitle.Own, Modifier.semantics { heading() })
            Title(
                next, StripTitle.Next,
                Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button,
                    onClick = {
                        if (bar.bigTitle > 0.05f) {
                            page?.pivot?.towardsNext()
                            onNext()
                        }
                    }
                )
            )
            if (page != null) {
                Title(page.neighbour(-1).title, StripTitle.Before, Modifier.clearAndSetSemantics { })
                Title(page.neighbour(2).title, StripTitle.After, Modifier.clearAndSetSemantics { })
            }
        }
    ) { measurables, constraints ->
        val gap = TitleStripMath.GAP.dp.roundToPx()
        // As wide as they need: the strip runs past the margins and off the screen
        val titles = measurables.map { it.measure(Constraints()) }
        val own = titles[0].width
        val head = own + gap + titles[1].width
        page?.titleWidth = own
        page?.headWidth = head
        layout(constraints.maxWidth, titles[0].height) {
            titles[0].place(0, 0)
            titles[1].place(own + gap, 0)
            titles.getOrNull(2)?.let { it.place(-it.width - gap, 0) }
            titles.getOrNull(3)?.place(head + gap, 0)
        }
    }
}

/**
 * Where the system has a side of the screen (the strip of the iPhone Duo, with the clock), the titles that run off the
 * page are gone before it, and so they are before what is in the other column of a wide window. Elsewhere it is the edge of
 * the screen that cuts them, and nothing is added.
 */
@Composable
private fun Modifier.fadesBeforeSystem(): Modifier {
    val direction = LocalLayoutDirection.current
    val column = LocalColumn.current
    val taken = windowSides()
    val page = pageSides()
    // A page alone in a phone held as a book ends at the fold
    val alone = column == null && bookFold != null && rememberPageColumns() != null
    val left = taken.calculateLeftPadding(direction)
    val right = if (alone) page.calculateRightPadding(direction) else taken.calculateRightPadding(direction)
    val fadesLeft = left > 0.dp || column?.fadesStart == true
    val fadesRight = right > 0.dp || column?.fadesEnd == true
    if (!fadesLeft && !fadesRight) return this
    // Towards the other column they end halfway, over a longer way: there is something right after
    val innerLeft = left == 0.dp && column?.fadesStart == true
    val innerRight = alone || right == 0.dp && column?.fadesEnd == true
    // From one side of what is free to the other, the page's margins included
    val before = page.calculateLeftPadding(direction) - left + if (innerLeft) ColumnsGap / 2 else Redesign.Margin
    val after = page.calculateRightPadding(direction) - right + if (innerRight) ColumnsGap / 2 else Redesign.Margin
    return layout { measurable, constraints ->
        val start = before.roundToPx()
        val end = after.roundToPx()
        val strip = measurable.measure(constraints.copy(minWidth = 0, maxWidth = constraints.maxWidth + start + end))
        layout(constraints.maxWidth, strip.height) { strip.place(-start, 0) }
    }
        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            val short = Redesign.Margin.toPx()
            val toLeft = if (innerLeft) 2 * short else short
            val toRight = if (innerRight) 2 * short else short
            if (fadesLeft) drawRect(
                Brush.horizontalGradient(listOf(Color.Transparent, Color.Black), startX = 0f, endX = toLeft), size = Size(toLeft, size.height), blendMode = BlendMode.DstIn
            )
            if (fadesRight) drawRect(
                Brush.horizontalGradient(listOf(Color.Black, Color.Transparent), startX = size.width - toRight, endX = size.width),
                topLeft = Offset(size.width - toRight, 0f), size = Size(toRight, size.height), blendMode = BlendMode.DstIn
            )
        }
        .padding(start = before, end = after)
}
