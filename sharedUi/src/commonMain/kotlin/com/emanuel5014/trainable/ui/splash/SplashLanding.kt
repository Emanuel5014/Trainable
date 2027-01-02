package com.emanuel5014.trainable.ui.splash

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.platform.InspectorInfo
import com.emanuel5014.trainable.ui.redesign.LocalPivotPage
import com.emanuel5014.trainable.ui.redesign.PivotPage
import com.emanuel5014.trainable.ui.redesign.PivotRole
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

/**
 * The end of the launch screen: its logo flies to its place in the top bar of the section on screen, the page appears
 * under it and its elements come up one after the other. Whoever draws the launch screen (a view on Android, the overlay
 * on iOS) draws the flying logo from here; the page reads [time] by itself. Without a logo to land on (the setup, a workout
 * opened from outside) there is no flight and the launch screen just fades. Times in ms.
 */
object SplashLanding {
    const val FLIGHT = 600f
    /** The page starts to show while the logo is still on its way. */
    const val PAGE_AFTER = 280f
    const val PAGE_FADE = 300f
    /** The launch screen goes a little after the logo has landed: for a moment there are two in the same place, never none. */
    const val OVER = FLIGHT + 60f
    /** An element of the page: how far it comes from (dp), how long it takes, and how long after the one over it. */
    const val RISE = 30f
    const val RISE_TIME = 600f
    const val RISE_STEP = 45f
    private const val RISE_STEPS = 8
    const val TOTAL = PAGE_AFTER + RISE_STEPS * RISE_STEP + RISE_TIME
    /** A frame that took longer slows the motion down instead of skipping a part of it: the app is still starting. */
    const val MAX_STEP = 33L

    /** The logo on the glyph's centre, not on its box's: this much of the box is on its left. */
    const val GLYPH_X = 0.5034f
    /** The logo's box in the middle of the launch screen (dp), and the icon of Android it is drawn in. */
    const val BOX = 187f
    const val ICON = 288f

    /** Since the logo left; [TOTAL] when nothing is going on. */
    var time by mutableFloatStateOf(TOTAL)
        private set

    /** The launch screen is there: what opens by itself at the start waits for the page to be in its place. */
    var covering by mutableStateOf(false)
    val busy: Boolean get() = covering || time < TOTAL

    private var target by mutableStateOf<SplashTargetNode?>(null)

    /** Where the logo of the page is in the window, if there is one to be seen. */
    val place: Rect? get() = target?.bounds?.takeIf { it.width > 0f && it.height > 0f }

    fun step(frameMillis: Long): Long = frameMillis.coerceIn(0L, MAX_STEP)

    /** The logo of the page, which may still have to be built: null when it does not come in [millis]. */
    suspend fun awaitPlace(millis: Long): Rect? = withTimeoutOrNull(millis) { snapshotFlow { place }.first { it != null } }

    /** Plays it all, telling [onFrame] the time at every frame. Started where it can outlive the launch screen. */
    suspend fun play(onFrame: (Float) -> Unit) {
        target?.page?.line()
        time = 0f
        try {
            onFrame(0f)
            var previous = withFrameMillis { it }
            while (time < TOTAL) {
                val now = withFrameMillis { it }
                time = (time + step(now - previous)).coerceAtMost(TOTAL)
                previous = now
                onFrame(time)
            }
        } finally {
            time = TOTAL
        }
    }

    /** The box of the flying logo at [time], from its place in the middle of the launch screen to [place]. */
    fun flight(from: Rect, to: Rect, time: Float): Rect = lerp(from, to, RedesignMotion.Smooth.transform(part(time, 0f, FLIGHT)))

    /** How much of the launch screen's page still covers the app. */
    fun cover(time: Float): Float = 1f - RedesignMotion.Fade.transform(part(time, PAGE_AFTER, PAGE_FADE))

    /** How far an element that is the [turn]-th from the top has come, from 0 to 1. */
    fun rise(time: Float, turn: Int): Float =
        if (time >= TOTAL) 1f else RedesignMotion.Enter.transform(part(time, PAGE_AFTER + turn.coerceIn(0, RISE_STEPS) * RISE_STEP, RISE_TIME))

    /** The box that puts the glyph of the logo in the middle of [center]. */
    fun boxAround(center: Offset, box: Float) = Rect(Offset(center.x - box * GLYPH_X, center.y - box / 2f), Size(box, box))

    private fun part(time: Float, from: Float, length: Float) = ((time - from) / length).coerceIn(0f, 1f)

    internal fun seen(node: SplashTargetNode) {
        if (target !== node) target = node
    }

    internal fun gone(node: SplashTargetNode) {
        if (target === node) target = null
    }
}

/** Where the launch screen's logo lands, and hidden until it has: only the one of the section on screen counts. */
internal fun Modifier.splashTarget(): Modifier = composed {
    SplashTargetElement(LocalPivotPage.current).then(Modifier.graphicsLayer { alpha = if (SplashLanding.time < SplashLanding.FLIGHT) 0f else 1f })
}

internal class SplashTargetNode(var page: PivotPage?) : Modifier.Node(), GlobalPositionAwareModifierNode {
    var bounds by mutableStateOf<Rect?>(null)
        private set

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        if (page?.role.let { it != null && it != PivotRole.Shown }) return SplashLanding.gone(this)
        bounds = coordinates.boundsInWindow()
        SplashLanding.seen(this)
    }

    override fun onDetach() = SplashLanding.gone(this)
}

private data class SplashTargetElement(val page: PivotPage?) : ModifierNodeElement<SplashTargetNode>() {
    override fun create() = SplashTargetNode(page)
    override fun update(node: SplashTargetNode) {
        node.page = page
    }
    override fun InspectorInfo.inspectableProperties() { name = "splashTarget" }
}
