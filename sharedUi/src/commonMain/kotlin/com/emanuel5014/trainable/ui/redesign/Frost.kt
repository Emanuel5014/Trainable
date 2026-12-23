package com.emanuel5014.trainable.ui.redesign

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.window.DialogProperties
import com.emanuel5014.trainable.data.model.GlassPart
import com.emanuel5014.trainable.ui.screens.onboarding.rememberReduceMotion
import com.emanuel5014.trainable.ui.theme.LocalGlassSettings
import kotlinx.coroutines.flow.collectLatest

/*
 * The frost of the redesign: what opens over the app (sheets, windows, menus) is see-through, and what lies under it is
 * blurred. Each of them is a window of its own, which cannot blur what is behind it: it says that it is there
 * ([rememberFrostLayer]), and whatever is under it blurs itself ([frostedUnder]): the app ([pageBlur]), and a sheet with
 * another window over it.
 */

/** Whether the windows of the app are frosted: the user has it on and the system can blur. Set at the root of the app. */
val LocalFrost = staticCompositionLocalOf { false }

/** The body of what is frosted, [sheet] without the frost. */
val RedesignColors.sheetBody: Color
    get() = when {
        !frosted -> sheet
        material -> cardHigh.copy(alpha = if (dark) 0.78f else 0.80f)
        dark -> Color(0xFF0E0E10).copy(alpha = 0.72f)
        else -> Color(0xFFFCFCFE).copy(alpha = 0.72f)
    }

/** What lies over the page under something frosted. */
internal val RedesignColors.veil: Color
    get() = if (material || dark) Color.Black.copy(alpha = 0.32f) else Color.White.copy(alpha = 0.30f)

private val FrostRadius = 22.dp

/** The user's own strength where the glass of the windows is on, never so little that the page is read through them. */
@Composable
internal fun frostRadius(): Dp {
    val glass = LocalGlassSettings.current
    return if (glass.isOn(GlassPart.Overlays)) (lerp(16f, 40f, glass.intensity) * glass.blurScale).dp.coerceAtLeast(16.dp) else FrostRadius
}

/** Something open over the app: [amount] is how much of it is there, [veil] whether what is under it has to darken too. */
class FrostLayer internal constructor(internal val amount: () -> Float, internal val veil: Boolean)

/** What is open, from the bottom up. */
private object FrostLayers {
    private val open = mutableStateListOf<FrostLayer>()

    /** What a window that went away at once has left, fading for what was under its place. */
    private var left by mutableFloatStateOf(0f)
    private var leftAt by mutableIntStateOf(0)
    private var leftVeil by mutableStateOf(false)
    private var leaves by mutableIntStateOf(0)

    fun add(layer: FrostLayer) {
        open.add(layer)
    }

    fun remove(layer: FrostLayer) {
        val at = open.indexOf(layer)
        if (at < 0) return
        left = Snapshot.withoutReadObservation { layer.amount() }.coerceIn(0f, 1f)
        leftAt = at
        leftVeil = layer.veil
        open.removeAt(at)
        leaves++
    }

    /** How blurred [layer] is, the app itself when null. */
    fun over(layer: FrostLayer?): Float = most(layer) { true }

    fun veilOver(layer: FrostLayer?): Float = most(layer) { it }

    private inline fun most(layer: FrostLayer?, counts: (veil: Boolean) -> Boolean): Float {
        val from = if (layer == null) -1 else open.indexOf(layer)
        var most = if (counts(leftVeil) && from < leftAt) left else 0f
        for (i in from + 1 until open.size) if (counts(open[i].veil)) most = maxOf(most, open[i].amount())
        return most.coerceIn(0f, 1f)
    }

    /**
     * Fades what has [left]. From the start too: when the system makes the activity again with a window open, the window
     * goes with the old app, and it is the new one that finds its blur still there.
     */
    suspend fun settle() = snapshotFlow { leaves }.collectLatest {
        if (left > 0f) animate(left, 0f, animationSpec = tween(RedesignMotion.CLOSE, easing = RedesignMotion.Close)) { value, _ -> left = value }
    }
}

/** Says that a window is open for as long as this is composed; null when the app has no frost. Call it inside the window. */
@Composable
fun rememberFrostLayer(veil: Boolean = false, amount: () -> Float): FrostLayer? {
    if (!LocalFrost.current) return null
    val now by rememberUpdatedState(amount)
    val layer = remember(veil) { FrostLayer({ now() }, veil) }
    DisposableEffect(layer) {
        FrostLayers.add(layer)
        onDispose { FrostLayers.remove(layer) }
    }
    return layer
}

/** [rememberFrostLayer] for a window with no movement to follow: the frost comes in with it, and goes when not [open]. */
@Composable
fun frostBehind(veil: Boolean = false, open: Boolean = true): FrostLayer? {
    if (!LocalFrost.current) return null
    val there = remember { Animatable(0f) }
    val still = rememberReduceMotion()
    LaunchedEffect(open) {
        val to = if (open) 1f else 0f
        if (still) there.snapTo(to)
        else there.animateTo(to, if (open) tween(RedesignMotion.OPEN, easing = RedesignMotion.Open) else tween(RedesignMotion.CLOSE, easing = RedesignMotion.Close))
    }
    return rememberFrostLayer(veil) { there.value }
}

/** Blurs this, the content of [layer] or the app itself when null, as long as something is open over it. */
@Composable
fun Modifier.frostedUnder(layer: FrostLayer?, also: () -> Dp = { 0.dp }): Modifier {
    val veil = rememberRedesignColors().veil
    val full = frostRadius()
    return drawWithContent {
        drawContent()
        val dark = FrostLayers.veilOver(layer)
        if (dark > 0f) drawRect(veil, alpha = dark)
    }.graphicsLayer {
        val radius = maxOf(full.toPx() * FrostLayers.over(layer), also().toPx())
        renderEffect = if (radius > 0.5f) BlurEffect(radius, radius, TileMode.Clamp) else null
    }
}

/** On the content of a window that covers the whole screen: it hides what is under it, and blurs under what opens over it. */
@Composable
fun Modifier.frostPage(): Modifier = rememberFrostLayer { 0f }?.let { frostedUnder(it) } ?: this

/** Blurs the whole app under what is open over it, and behind a value that is being typed. Put it on the root of the app. */
@Composable
fun Modifier.pageBlur(): Modifier {
    LaunchedEffect(Unit) { FrostLayers.settle() }
    return frostedUnder(null) { PageBlurRadius * PageBlur.amount }
}

/** A window in the middle of the screen without the platform's own veil: what is under it draws it, as it blurs. */
internal expect fun veiledDialogProperties(platformWidth: Boolean): DialogProperties
