package com.emanuel5014.trainable.ui.guide

import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import com.emanuel5014.trainable.domain.guide.FirstStep
import androidx.compose.runtime.getValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import com.emanuel5014.trainable.ui.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned

/**
 * Marks the element a tip talks about. While the tip is still to read the element reports where it is, and only
 * while nearly all of it shows: a page of the tabs off to the side or a row scrolled away has no tip.
 * Costs nothing once the tip is read or the guide is off.
 */
@Composable
fun Modifier.guideAnchor(tip: GuideTip, enabled: Boolean = true, onCover: Boolean = false): Modifier {
    val guide = LocalGuide.current ?: return this
    val on by guide.tipsEnabled.collectAsState()
    val seen by guide.seenTips.collectAsState()
    if (!on || !enabled || tip.id in seen) return this
    DisposableEffect(tip) { onDispose { guide.remove(tip) } }
    return onGloballyPositioned { coordinates ->
        val shown = coordinates.boundsInRoot()
        val whole = coordinates.size.width.toFloat() * coordinates.size.height
        if (coordinates.isAttached && whole > 0f && shown.width * shown.height >= whole * VISIBLE_SHARE) {
            guide.place(tip, shown, onCover)
        } else {
            guide.remove(tip)
        }
    }.then(OnDetachElement(tip) { guide.remove(tip) }).pointerInput(tip) {
        // Using the element is as good as "got it"; only watched here, the touch goes on to the element
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            if (waitForUpOrCancellation(PointerEventPass.Initial) != null) guide.used(tip)
        }
    }
}

/**
 * Marks something that lies over the screens, like the navigation bar: what is under it has no tip until it is
 * scrolled out. An element that belongs to the cover itself says so with `onCover` in [guideAnchor].
 */
@Composable
fun Modifier.guideCover(key: String): Modifier {
    val guide = LocalGuide.current ?: return this
    DisposableEffect(key) { onDispose { guide.covers.remove(key) } }
    return onGloballyPositioned { coordinates ->
        val bounds = coordinates.boundsInRoot()
        if (coordinates.isAttached && bounds.width > 0f && bounds.height > 0f) {
            if (guide.covers[key] != bounds) guide.covers[key] = bounds
        } else {
            guide.covers.remove(key)
        }
    }.then(OnDetachElement(key) { guide.covers.remove(key) })
}

/**
 * Tells when the element leaves the screen for good. The composable that wrote the modifier can outlive the
 * element (a bar inside an AnimatedVisibility that closed), and then nothing else would report it gone.
 */
private class OnDetachElement(private val key: Any, private val gone: () -> Unit) : ModifierNodeElement<OnDetachNode>() {
    override fun create() = OnDetachNode(gone)
    override fun update(node: OnDetachNode) { node.gone = gone }
    override fun equals(other: Any?) = other is OnDetachElement && other.key == key
    override fun hashCode() = key.hashCode()
}

private class OnDetachNode(var gone: () -> Unit) : Modifier.Node() {
    override fun onDetach() = gone()
}

/** Whether a first step is done; false where there is no guide. For tips that only make sense later on. */
@Composable
fun guideStepDone(step: FirstStep): Boolean {
    val guide = LocalGuide.current ?: return false
    val done by guide.stepsDone.collectAsState()
    return done?.contains(step) == true
}

/** Whether the first-steps card is on the Dashboard right now: a tip whose bubble would land on it waits. */
@Composable
fun guideFirstStepsShown(): Boolean {
    val guide = LocalGuide.current ?: return false
    val enabled by guide.firstStepsEnabled.collectAsState()
    val done by guide.stepsDone.collectAsState()
    return enabled && done != null
}

private const val VISIBLE_SHARE = 0.9f
