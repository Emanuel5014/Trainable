package com.emanuel5014.trainable.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.zIndex
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.redesignButton
import kotlin.math.roundToInt

/** A round button beside the main one, [size] wide. */
class HubSide(val size: Dp, val content: @Composable () -> Unit)

/**
 * The main button of the hub, which is always the same one: when what it does changes ("Set done", "Skip") it becomes
 * the next, and the round buttons at its sides are born from it.
 */
class HubAction(
    val label: String,
    val icon: ImageVector,
    /** Its size on the strip, where it is round. */
    val strip: Dp = 56.dp,
    val start: HubSide? = null,
    val end: HubSide? = null,
    val modifier: Modifier = Modifier,
    val onClick: () -> Unit
) {
    internal val compact: Dp get() = listOfNotNull(start, end).fold(strip) { width, side -> width + side.size + SideGap }
}

private val SideGap = 8.dp
private val MainGap = 10.dp
/** How far from its place a round button is when the main one lets it go. */
private val BornFrom = 34.dp
private const val BornScale = 0.4f

/** How long the hub takes to become another one, and what changes in it: the button a little sooner. */
private const val SwapMillis = RedesignMotion.PAGE
private const val ActionMillis = 500

/** What leaves goes away faster and faster. */
private val Vanish = CubicBezierEasing(0.45f, 0f, 0.8f, 0.45f)

/** What the hub shows: the old content shrinks and blurs away, the new one comes out of the same blur in its place. */
@Composable
fun <T> HubSwap(target: T, modifier: Modifier = Modifier, content: @Composable AnimatedContentScope.(T) -> Unit) = AnimatedContent(
    targetState = target,
    modifier = modifier,
    transitionSpec = {
        ContentTransform(
            fadeIn(tween(SwapMillis, 120, RedesignMotion.Smooth)) + scaleIn(tween(SwapMillis, 120, RedesignMotion.Smooth), initialScale = 0.8f),
            fadeOut(tween(260, easing = Vanish)) + scaleOut(tween(260, easing = Vanish), targetScale = 0.8f),
            sizeTransform = SizeTransform(clip = false) { _, _ -> tween(SwapMillis, easing = RedesignMotion.Smooth) }
        )
    },
    contentAlignment = Alignment.BottomCenter,
    label = "hubSwap"
) { state ->
    val blur = transition.animateFloat(
        { if (targetState == EnterExitState.Visible) tween(SwapMillis, 120, RedesignMotion.Smooth) else tween(260, easing = Vanish) }, label = "hubBlur"
    ) { if (it == EnterExitState.Visible) 0f else 8f }
    Box(
        Modifier.graphicsLayer {
            val radius = blur.value * density
            renderEffect = if (radius > 0.5f) BlurEffect(radius, radius) else null
        }
    ) { content(state) }
}

/**
 * What the hub shows ([main]) and what it asks to press ([action], null when it asks for nothing): the button is as wide
 * as the hub under the rest while it is open. As the hub shrinks it closes to a circle, glides to the right and goes up
 * beside the rest, one thing after the other.
 */
@Composable
fun HubMorph(expansion: () -> Float, action: HubAction?, colors: RedesignColors, modifier: Modifier = Modifier, main: @Composable () -> Unit) {
    val last = remember { arrayOfNulls<HubAction>(1) }
    if (action != null) last[0] = action
    val shown = action ?: last[0]
    val presence by animateFloatAsState(if (action != null) 1f else 0f, tween(SwapMillis, easing = RedesignMotion.Smooth), label = "hubAction")
    val compact by animateDpAsState(shown?.compact ?: 0.dp, tween(ActionMillis, easing = RedesignMotion.Smooth), label = "hubCompact")
    Layout(
        content = {
            Box { main() }
            if (shown != null && presence > 0f) Box(propagateMinConstraints = true) { ActionRow(shown, colors, expansion) }
        },
        modifier = modifier.fillMaxWidth()
    ) { measurables, constraints ->
        val e = expansion()
        val up = HubMotion.eased(e, 0f, 0.35f)
        val middle = HubMotion.eased(e, 0.3f, 0.65f)
        val wide = HubMotion.eased(e, 0.6f, 1f)
        val width = constraints.maxWidth
        val narrow = compact.roundToPx()
        val beside = ((narrow + SideGap.roundToPx()) * presence).roundToInt()
        val top = measurables[0].measure(Constraints.fixedWidth((width - beside * (1f - middle)).roundToInt()))
        val button = measurables.getOrNull(1)?.measure(Constraints.fixedWidth(lerp(narrow, width, wide)))
        val height = button?.height ?: 0
        val row = maxOf(top.height, (height * presence).roundToInt())
        val under = top.height + ((MainGap.roundToPx() + height) * presence).roundToInt()
        val whole = lerp(row, under, up)
        layout(width, whole) {
            top.place(0, lerp((row - top.height) / 2, 0, up))
            button?.placeWithLayer(
                lerp(width - button.width, (width - button.width) / 2, middle), lerp((row - height) / 2, whole - height, up)
            ) {
                alpha = presence
                scaleX = lerp(0.8f, 1f, presence)
                scaleY = scaleX
            }
        }
    }
}

@Composable
private fun ActionRow(action: HubAction, colors: RedesignColors, expansion: () -> Float) = Row(verticalAlignment = Alignment.CenterVertically) {
    BornSide(action.start, atEnd = false)
    MainButton(action, colors, expansion, Modifier.weight(1f).zIndex(1f))
    BornSide(action.end, atEnd = true)
}

/** The room of a round button opens as the main one narrows; the button itself comes out from under it, and goes back there. */
@Composable
private fun BornSide(side: HubSide?, atEnd: Boolean) {
    val last = remember { arrayOfNulls<HubSide>(1) }
    if (side != null) last[0] = side
    val room by animateFloatAsState(if (side != null) 1f else 0f, tween(ActionMillis, easing = RedesignMotion.Smooth), label = "sideRoom")
    val born = remember { Animatable(if (side != null && room == 1f) 1f else 0f) }
    LaunchedEffect(side != null) {
        if (side != null) born.animateTo(1f, tween(ActionMillis, 60, RedesignMotion.Smooth))
        else born.animateTo(0f, tween(200, easing = RedesignMotion.Close))
    }
    if (side == null && room == 0f) return
    val shown = last[0] ?: return
    Box(
        Modifier.layout { measurable, _ ->
            val size = shown.size.roundToPx()
            val placeable = measurable.measure(Constraints.fixed(size, size))
            val width = ((size + SideGap.roundToPx()) * room).roundToInt()
            layout(width, size) {
                placeable.placeWithLayer(if (atEnd) width - size else 0, 0) {
                    alpha = born.value
                    scaleX = lerp(BornScale, 1f, born.value)
                    scaleY = scaleX
                    translationX = BornFrom.toPx() * (1f - born.value) * if (atEnd) -1f else 1f
                }
            }
        },
        contentAlignment = Alignment.Center
    ) { shown.content() }
}

/** Round with only its icon on the strip, as wide as it can be with its label when the hub is open. */
@Composable
private fun MainButton(action: HubAction, colors: RedesignColors, expansion: () -> Float, modifier: Modifier) {
    val e = expansion()
    val strip by animateDpAsState(action.strip, tween(ActionMillis, easing = RedesignMotion.Smooth), label = "hubStrip")
    Box(
        modifier
            .then(action.modifier)
            .heightIn(min = lerp(strip, if (inRoomyColumn) 60.dp else 48.dp, HubMotion.eased(e, 0f, 0.5f)))
            .redesignButton(CircleShape, colors.action, onClick = action.onClick)
            .clipToBounds(),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = action,
            contentKey = { it.label },
            // One face gives way to the other at the middle: never two words over each other
            transitionSpec = {
                (fadeIn(tween(SwapFace, SwapFace / 2, EaseInOut)) + scaleIn(tween(SwapFace, SwapFace / 2, EaseInOut), initialScale = 0.7f)) togetherWith
                    (fadeOut(tween(SwapFace / 2)) + scaleOut(tween(SwapFace / 2), targetScale = 0.7f)) using SizeTransform(clip = false) { _, _ -> tween(0) }
            },
            contentAlignment = Alignment.Center,
            label = "hubFace"
        ) { face -> ButtonFace(face.label, face.icon, colors, expansion) }
    }
}

private const val SwapFace = 200

@Composable
private fun ButtonFace(label: String, icon: ImageVector, colors: RedesignColors, expansion: () -> Float) {
    val e = expansion()
    val open = HubMotion.eased(e, 0.72f, 1f)
    val told = HubMotion.window(e, 0.82f, 1f)
    Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = if (open <= 0f) label else null, tint = colors.onAction, modifier = Modifier.size(lerp(26.dp, 20.dp, open)))
        if (open > 0f) Text(
            label, fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight(650), color = colors.onAction, maxLines = 1, softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.layout { measurable, constraints ->
                val text = measurable.measure(constraints.copy(minWidth = 0))
                // It opens out of the icon, which so glides instead of jumping aside
                layout(((text.width + 8.dp.roundToPx()) * open).roundToInt(), text.height) { text.placeWithLayer(8.dp.roundToPx(), 0) { alpha = told } }
            }
        )
    }
}
