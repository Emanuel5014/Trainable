package com.emanuel5014.trainable.ui.screens.settings.search

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateSetOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.screens.onboarding.rememberReduceMotion
import com.emanuel5014.trainable.ui.screens.settings.settingsColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlin.math.abs
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/** The setting the search was asked to show, until its row has shown itself: see [settingsTarget]. */
object SettingsTarget {
    private class Ask(val key: SettingKey, val at: TimeMark = TimeSource.Monotonic.markNow())

    private var ask by mutableStateOf<Ask?>(null)

    /**
     * For the pages that open the right tab, or fold, before the row is there. A row that never came (its switch was turned
     * off in the meantime) is forgotten: it does not light up, or choose the tab, on a later visit.
     */
    val wanted: SettingKey? get() = ask?.takeIf { it.at.elapsedNow() < 5.seconds }?.key

    fun show(key: SettingKey) {
        ask = Ask(key)
    }

    internal fun done(key: SettingKey) {
        if (ask?.key == key) ask = null
    }
}

/** The part of a settings page a row can be seen in, and how to move the page: every page gives it to its rows. */
@Stable
class SettingsFrame(
    internal val scroll: ScrollableState,
    /** Keeps the keys of the rows that are there: only the home does. */
    collects: Boolean = false
) {
    internal var viewport: LayoutCoordinates? = null

    /** What covers the page at its two ends, in px: the bar, and the preview that stays under it. */
    internal var top = 0f
    internal var bottom = 0f
    internal var pinned = 0f

    /** The page is coming back from the search: it holds still in a moment. */
    internal var moving by mutableStateOf(false)
    internal val rows: MutableSet<SettingKey>? = if (collects) mutableStateSetOf() else null

    /** The row that was asked for has turned up. */
    internal var found = false

    /** How far the page has to go for [row] to be in sight, a little over the middle of what is free; 0 when it already is. */
    private fun distanceTo(row: LayoutCoordinates?): Float {
        val page = viewport?.takeIf { it.isAttached } ?: return 0f
        if (row == null || !row.isAttached) return 0f
        val y = page.localPositionOf(row, Offset.Zero).y
        val height = row.size.height
        val start = top + pinned
        val room = page.size.height - bottom - start
        if (y >= start && y + height <= start + room) return 0f
        return y - start - if (height < room) (room - height) * 0.4f else 0f
    }

    /** In a list a row further down is not there until the list gets near it: goes down a few steps to look for it. */
    internal suspend fun lookFurther() {
        if (SettingsTarget.wanted == null) return
        withFrameNanos { }
        repeat(4) {
            withFrameNanos { }
            val page = viewport?.takeIf { it.isAttached } ?: return
            if (found || !scroll.canScrollForward) return
            scroll.scrollBy((page.size.height - top - bottom) / 2)
        }
    }

    /** False when the row was already where it can be seen. */
    internal suspend fun bringIntoSight(row: () -> LayoutCoordinates?, jump: Boolean): Boolean {
        found = true
        snapshotFlow { moving }.first { !it }
        // The page has just been opened: its first frame says where things are
        withFrameNanos { }
        withFrameNanos { }
        // Rows that open with their switch may still push the others down: a second look puts it right
        repeat(2) { look ->
            val distance = distanceTo(row())
            if (abs(distance) < 1f) return look > 0
            if (jump) scroll.scrollBy(distance) else scroll.animateScrollBy(distance, tween(RedesignMotion.PAGE, easing = RedesignMotion.Smooth))
        }
        return true
    }
}

val LocalSettingsFrame = staticCompositionLocalOf<SettingsFrame?> { null }

private class PlaceHolder(var place: LayoutCoordinates? = null)

/**
 * Says which setting a row (or a part of a card, with its own [corner]; a negative [inset] goes round it) is. When the search asks for it, the page
 * scrolls to it and it lights up once in the colour of the theme.
 */
@Composable
fun Modifier.settingsTarget(key: SettingKey, corner: Dp = 24.dp, inset: Dp = 4.dp): Modifier {
    val frame = LocalSettingsFrame.current
    frame?.rows?.let { rows ->
        DisposableEffect(rows, key) {
            rows += key
            onDispose { rows -= key }
        }
    }
    // Derived, so a page is not composed again when some other row is asked for
    val asked by remember(key) { derivedStateOf { SettingsTarget.wanted == key } }
    return if (asked) then(litUp(key, frame, corner, inset)) else this
}

/** [settingsTarget] for a card that is one setting as a whole. */
@Composable
fun Modifier.settingsPanelTarget(key: SettingKey): Modifier = settingsTarget(key, corner = 28.dp, inset = 0.dp)

@Composable
private fun litUp(key: SettingKey, frame: SettingsFrame?, corner: Dp, inset: Dp): Modifier {
    val colour = settingsColors().accent
    val still = rememberReduceMotion()
    val row = remember { PlaceHolder() }
    val light = remember { Animatable(0f) }
    LaunchedEffect(key) {
        try {
            // While the page is still sliding in nobody looks at the row yet
            if (frame?.bringIntoSight({ row.place }, jump = still) != true) delay(RedesignMotion.OPEN.toLong())
            if (still) {
                light.snapTo(1f)
                delay(1200)
            } else {
                light.animateTo(1f, tween(RedesignMotion.OPEN, easing = RedesignMotion.Fade))
                light.animateTo(0f, tween(durationMillis = 760, delayMillis = RedesignMotion.OPEN, easing = LinearEasing))
            }
        } finally {
            SettingsTarget.done(key)
        }
    }
    return Modifier.onPlaced { row.place = it }.drawWithContent {
        drawContent()
        val side = inset.toPx()
        if (light.value > 0f) drawRoundRect(
            colour, Offset(side, side), Size(size.width - side * 2, size.height - side * 2), CornerRadius(corner.toPx()), alpha = light.value * LIGHT
        )
    }
}

/** How much of the theme's colour lies over the row at its brightest: its text stays readable. */
private const val LIGHT = 0.24f
