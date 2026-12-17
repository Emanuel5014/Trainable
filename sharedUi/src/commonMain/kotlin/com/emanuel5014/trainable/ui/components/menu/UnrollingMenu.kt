package com.emanuel5014.trainable.ui.components.menu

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

/**
 * A menu that unrolls from the control it was opened with: it is as wide as it will be from the start and its content
 * stays still, only its far edge moves and uncovers it. It rolls back the same way. Under the control, or above it when
 * there is more room there.
 */
@Composable
internal fun UnrollingMenu(expanded: Boolean, onDismissRequest: () -> Unit, offset: DpOffset, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val rolled = remember { Animatable(0f) }
    var present by remember { mutableStateOf(false) }
    val still = rememberReduceMotion()
    LaunchedEffect(expanded) {
        if (expanded) {
            present = true
            if (still) rolled.snapTo(1f) else rolled.animateTo(1f, tween(RedesignMotion.OPEN, easing = RedesignMotion.Open))
        } else {
            if (still) rolled.snapTo(0f) else rolled.animateTo(0f, tween(RedesignMotion.CLOSE, easing = RedesignMotion.Close))
            present = false
        }
    }
    if (!present) return

    val density = LocalDensity.current
    val place = remember(density, offset) {
        with(density) { UnderAnchor(IntOffset(offset.x.roundToPx(), offset.y.roundToPx()), edge = 4.dp.roundToPx()) }
    }
    // A menu on its way out lets the touches through to the page at once
    Popup(popupPositionProvider = place, onDismissRequest = onDismissRequest, properties = PopupProperties(focusable = expanded)) {
        Box(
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
    }
}

/** Under the control and in line with its start, or its end when the window ends there. */
private class UnderAnchor(private val offset: IntOffset, private val edge: Int) : PopupPositionProvider {
    var above by mutableStateOf(false)
        private set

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
