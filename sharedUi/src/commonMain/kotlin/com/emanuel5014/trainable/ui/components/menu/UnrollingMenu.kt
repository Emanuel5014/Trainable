package com.emanuel5014.trainable.ui.components.menu

import com.emanuel5014.trainable.ui.redesign.rememberFrostLayer
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.unit.round
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.Stable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.screens.onboarding.rememberReduceMotion

/** The room around the block, where its shadow falls. */
internal val MenuMargin = 8.dp

/** How much of the edge that comes down is faded, so the rows surface instead of being cut by a straight line. */
private val SoftEdge = 56.dp

private const val FROST_AHEAD = 3f

/** The control a menu comes out of, for a menu that shows it again, sharp, over the blurred page. */
@Stable
class MenuKey {
    internal var place by mutableStateOf(IntRect.Zero)
}

@Composable
fun rememberMenuKey(): MenuKey = remember { MenuKey() }

/** On the control itself. */
fun Modifier.menuKey(key: MenuKey): Modifier = onGloballyPositioned { key.place = IntRect(it.positionInWindow().round(), it.size) }

/**
 * A menu that unrolls from the control it was opened with: it is as wide as it will be from the start and its content
 * stays still, only its far edge moves and uncovers it. It rolls back the same way. Under the control, or above it when
 * there is more room there. With a [key] the control itself ([keyContent]) stays sharp over the veil, and a touch on it
 * closes the menu; the menu starts [indent] before it.
 */
@Composable
internal fun UnrollingMenu(
    expanded: Boolean, onDismissRequest: () -> Unit, offset: DpOffset, modifier: Modifier = Modifier,
    key: MenuKey? = null, keyContent: @Composable () -> Unit = {}, indent: Dp = 0.dp, content: @Composable () -> Unit
) {
    val rolled = remember { Animatable(0f) }
    var present by remember { mutableStateOf(false) }
    val still = rememberReduceMotion()
    LaunchedEffect(expanded) {
        if (expanded) {
            present = true
            // Its window takes a moment to be there: unrolling before it is, the first of it would be lost
            if (!still && rolled.value == 0f) repeat(2) { withFrameNanos {} }
            if (still) rolled.snapTo(1f) else rolled.animateTo(1f, tween(RedesignMotion.OPEN, easing = RedesignMotion.Open))
        } else {
            if (still) rolled.snapTo(0f) else rolled.animateTo(0f, tween(RedesignMotion.CLOSE, easing = RedesignMotion.Close))
            present = false
        }
    }
    if (!present) return

    val density = LocalDensity.current
    val place: MenuPlace = remember(density, offset, key) {
        with(density) {
            val edge = 4.dp.roundToPx()
            if (key == null) UnderAnchor(IntOffset(offset.x.roundToPx(), offset.y.roundToPx()), edge)
            else AroundKey(key, (indent + MenuMargin).roundToPx(), edge)
        }
    }
    @Composable
    fun Block(modifier: Modifier) = Box(
        modifier
            .graphicsLayer { compositingStrategy = if (rolled.value < 1f) CompositingStrategy.Offscreen else CompositingStrategy.Auto }
            .drawWithContent {
                val part = rolled.value
                if (part <= 0f) return@drawWithContent
                drawContent()
                if (part >= 1f) return@drawWithContent
                // The edge starts above the block and ends below it: at both ends nothing is left half faded
                val soft = SoftEdge.toPx()
                val line = (size.height + soft) * part
                val brush = if (place.above) Brush.verticalGradient(listOf(Color.Transparent, Color.Black), startY = size.height - line, endY = size.height - line + soft)
                else Brush.verticalGradient(listOf(Color.Black, Color.Transparent), startY = line - soft, endY = line)
                drawRect(brush, Offset.Zero, Size(size.width, size.height), blendMode = BlendMode.DstIn)
            }
            .verticalScroll(rememberScrollState())
            .padding(MenuMargin)
    ) { content() }
    // A menu on its way out lets the touches through to the page at once
    @Composable
    fun Window() = Popup(popupPositionProvider = place, onDismissRequest = onDismissRequest, properties = PopupProperties(focusable = expanded)) {
        // Ahead of the block, which is see-through: the page is never read through its rows
        rememberFrostLayer(veil = true) { (rolled.value * FROST_AHEAD).coerceAtMost(1f) }
        if (place !is AroundKey) Block(modifier)
        else Layout(
            content = {
                Box(Modifier.clearAndSetSemantics {}, propagateMinConstraints = true) { keyContent() }
                Block(modifier)
            },
            // The control closes what it opened, and so does the room beside it
            modifier = Modifier.pointerInput(onDismissRequest) { detectTapGestures { onDismissRequest() } }
        ) { (control, block), constraints ->
            val at = place.control
            val room = maxOf(constraints.maxHeight - at.bottom, at.top) - place.edge
            val menu = block.measure(Constraints(maxWidth = constraints.maxWidth, maxHeight = room.coerceAtLeast(0)))
            val shown = control.measure(Constraints.fixed(at.width, at.height))
            val width = maxOf(menu.width, at.width + place.before)
            layout(width, menu.height + at.height) {
                menu.place(if (place.atEnd) width - menu.width else 0, if (place.above) 0 else at.height)
                shown.place(if (place.atEnd) width - at.width - place.before else place.before, if (place.above) menu.height else 0)
            }
        }
    }
    if (place is AroundKey) Box(Modifier.onGloballyPositioned { place.anchor = it.positionInWindow().round() }) { Window() } else Window()
}

private abstract class MenuPlace : PopupPositionProvider {
    var above by mutableStateOf(false)
        protected set
}

/** Over the control and the menu together, so that the control is drawn exactly where it is on the page. */
private class AroundKey(val key: MenuKey, private val indent: Int, val edge: Int) : MenuPlace() {
    /** In line with the control's end, where the window ends too soon for its start. */
    var atEnd by mutableStateOf(false)
        private set

    /** How far the menu starts before the control; less at the edge of the window. */
    var before by mutableIntStateOf(indent)
        private set

    /** Where the anchor is in the app's window. */
    var anchor = IntOffset.Zero

    /** From the app's window to the popup's own room, which on iOS starts under the status bar. */
    private var shift by mutableStateOf(IntOffset.Zero)

    val control: IntRect get() = key.place.translate(shift)

    override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset {
        shift = anchorBounds.topLeft - anchor
        val at = control
        val fits = at.left - indent + popupContentSize.width <= windowSize.width - edge
        atEnd = !fits
        before = minOf(indent, if (fits) at.left else windowSize.width - at.right).coerceAtLeast(0)
        val menu = popupContentSize.height - at.height
        above = at.bottom + menu > windowSize.height - edge && at.top > windowSize.height - at.bottom
        return IntOffset(
            if (fits) at.left - before else at.right + before - popupContentSize.width,
            if (above) at.top - menu else at.top
        )
    }
}

/** Under the control and in line with its start, or its end when the window ends there. */
private class UnderAnchor(private val offset: IntOffset, private val edge: Int) : MenuPlace() {
    override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset {
        val fromStart = layoutDirection == LayoutDirection.Ltr
        val atLeft = anchorBounds.left + offset.x
        val atRight = anchorBounds.right - popupContentSize.width - offset.x
        val (first, second) = if (fromStart) atLeft to atRight else atRight to atLeft
        val last = (windowSize.width - popupContentSize.width - edge).coerceAtLeast(edge)
        val x = listOf(first, second).firstOrNull { it in edge..last } ?: first.coerceIn(edge, last)
        val below = anchorBounds.bottom + offset.y
        val over = anchorBounds.top - popupContentSize.height - offset.y
        above = below + popupContentSize.height > windowSize.height - edge && over >= edge
        val y = if (above) over else below.coerceIn(edge, (windowSize.height - popupContentSize.height - edge).coerceAtLeast(edge))
        return IntOffset(x, y)
    }
}
