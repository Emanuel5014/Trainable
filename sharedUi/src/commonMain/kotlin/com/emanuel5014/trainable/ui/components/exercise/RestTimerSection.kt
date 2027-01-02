package com.emanuel5014.trainable.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.dashboard_live_of_total
import com.emanuel5014.trainable.sharedui.resources.live_card_rest
import com.emanuel5014.trainable.sharedui.resources.rest_timer_remaining
import com.emanuel5014.trainable.sharedui.resources.skip_rest
import com.emanuel5014.trainable.sharedui.resources.timer_add_time
import com.emanuel5014.trainable.sharedui.resources.timer_subtract_time
import com.emanuel5014.trainable.ui.components.motion.RollingText
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.benchFold
import com.emanuel5014.trainable.ui.redesign.SheetRoundButton
import com.emanuel5014.trainable.ui.redesign.TimerRing
import com.emanuel5014.trainable.ui.redesign.openRing
import com.emanuel5014.trainable.ui.redesign.redesignButton
import com.emanuel5014.trainable.ui.screens.workout.workoutTime
import com.emanuel5014.trainable.ui.util.uppercaseUi
import kotlin.math.abs
import kotlinx.coroutines.flow.merge
import org.jetbrains.compose.resources.stringResource

/** What the two buttons that move a countdown do (Workout settings): null for one that is not shown. */
class TimerSteps(val subtract: Int?, val add: Int?, val onAdjust: (seconds: Int) -> Unit) {
    val count: Int get() = listOfNotNull(subtract, add).size
}

/** The rest in the bottom hub: a ring that fills with the time gone and what comes next ([title], [detail]). */
@Composable
fun RestTimerSection(
    remainingSeconds: Int,
    totalRestSeconds: Int,
    title: String?,
    detail: String?,
    colors: RedesignColors,
    modifier: Modifier = Modifier,
    /** How open the bottom hub is (1 open, 0 thin strip). */
    expansion: () -> Float = { 1f }
) {
    if (inRoomyColumn || benchFold != null && LocalHubColumn.current) return RestColumn(remainingSeconds, totalRestSeconds, title, detail, colors, modifier)
    val e = expansion()
    // The words grow only as the button makes room for them: they would go on two lines for a moment
    val roomy = HubMotion.eased(e, 0.3f, 0.65f)
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(lerp(10.dp, 20.dp, e))) {
        RestRing(timeGone(remainingSeconds, totalRestSeconds), lerp(56.dp, RestRingSize, e), colors) {
            if (colors.material) RingClock(remainingSeconds, totalRestSeconds, lerp(15f, 30f, e), colors, expansion = expansion)
            else RestClock(remainingSeconds, totalRestSeconds, colors, expansion)
        }
        Column(Modifier.weight(1f)) {
            HubSlot(expansion, from = 0.3f, to = 0.6f) {
                Text(
                    stringResource(Res.string.live_card_rest).let { if (colors.material) it else it.uppercaseUi() },
                    fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight(650), letterSpacing = if (colors.material) 0.1.sp else 1.2.sp,
                    color = colors.accent
                )
            }
            if (title != null) Text(
                title, fontSize = lerp(14f, 18f, roomy).sp, lineHeight = lerp(18f, 24f, roomy).sp, fontWeight = FontWeight(650), color = colors.on,
                maxLines = 2, overflow = TextOverflow.Ellipsis
            )
            if (detail != null) HubSlot(expansion, from = 0.6f, to = 0.95f) {
                Text(
                    detail, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold, color = colors.onVariant,
                    maxLines = 2, overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private val ColumnRing = 208.dp

/** The ring as large as [size], with the time in it as large as it lets it be. */
@Composable
internal fun LargeRestRing(remainingSeconds: Int, totalRestSeconds: Int, size: Dp, colors: RedesignColors, modifier: Modifier = Modifier) {
    val grow = size / ColumnRing * 1.6f
    RestRing(timeGone(remainingSeconds, totalRestSeconds), size, colors, modifier) {
        if (colors.material) RingClock(remainingSeconds, totalRestSeconds, 30f * grow, colors, grow = grow)
        else RestClock(remainingSeconds, totalRestSeconds, colors, { 1f }, grow = grow)
    }
}

/** The rest in a hub with a column of its own: the ring large in the middle, what comes next under it. */
@Composable
private fun RestColumn(remainingSeconds: Int, totalRestSeconds: Int, title: String?, detail: String?, colors: RedesignColors, modifier: Modifier) = Column(
    modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)
) {
    // On a bench it is over the fold, where it is seen from afar
    if (benchFold == null) LargeRestRing(remainingSeconds, totalRestSeconds, ColumnRing, colors, Modifier.padding(bottom = 10.dp))
    if (title != null) Text(
        title, fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight(650), color = colors.on, textAlign = TextAlign.Center,
        maxLines = 2, overflow = TextOverflow.Ellipsis
    )
    if (detail != null) Text(
        detail, fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold, color = colors.onVariant, textAlign = TextAlign.Center,
        maxLines = 2, overflow = TextOverflow.Ellipsis
    )
}

/** The button that skips the rest, between the two that move it. */
@Composable
internal fun restAction(steps: TimerSteps, colors: RedesignColors, onSkip: () -> Unit) = HubAction(
    stringResource(Res.string.skip_rest), Icons.Rounded.SkipNext, strip = StepSize,
    start = steps.subtract?.let { HubSide(StepSize) { StepButton(-it, steps, colors) } },
    end = steps.add?.let { HubSide(StepSize) { StepButton(it, steps, colors) } },
    onClick = onSkip
)

/** How much of a countdown is gone: its ring fills clockwise while the number goes down. */
internal fun timeGone(remainingSeconds: Int, totalSeconds: Int): Float =
    if (totalSeconds > 0) (1f - remainingSeconds.toFloat() / totalSeconds).coerceIn(0f, 1f) else 0f

/** The time left in the middle of its ring, over the whole time. */
@Composable
internal fun RingClock(seconds: Int, total: Int, size: Float, colors: RedesignColors, grow: Float = 1f, expansion: () -> Float = { 1f }) {
    val time = workoutTime(seconds / 60, seconds % 60)
    val spoken = stringResource(Res.string.rest_timer_remaining, time)
    // Inside a ring the text cannot grow with the text size of the phone
    val scale = LocalDensity.current.fontScale
    Column(Modifier.clearAndSetSemantics { contentDescription = spoken }, horizontalAlignment = Alignment.CenterHorizontally) {
        RollingText(
            time, color = colors.on,
            style = LocalTextStyle.current.merge(
                TextStyle(fontSize = (size / scale).sp, lineHeight = (size * 1.15f / scale).sp, fontWeight = FontWeight(650), fontFeatureSettings = "tnum")
            ),
            // A digit that went its whole height would cross the ring
            travel = 0.35f
        )
        WholeTime(total, scale / wholeGrow(grow), colors, expansion)
    }
}

/** The whole time is told in a small text: it needs less than the ring to be read. */
private fun wholeGrow(grow: Float): Float = 1f + (grow - 1f) * 0.5f

/** "of 2:00" under the time left. */
@Composable
private fun WholeTime(total: Int, scale: Float, colors: RedesignColors, expansion: () -> Float) = HubSlot(expansion, from = 0.4f, to = 0.7f) {
    Text(
        stringResource(Res.string.dashboard_live_of_total, workoutTime(total / 60, total % 60)).let { if (colors.material) it else it.uppercaseUi() },
        fontSize = (11f / scale).sp, lineHeight = (14f / scale).sp, fontWeight = FontWeight.Bold, color = colors.onVariant, maxLines = 1
    )
}

/** The time left of a rest in Ritmo: what counts is big, the minutes first and the seconds in the last one; one small text on the strip. */
@Composable
private fun RestClock(seconds: Int, total: Int, colors: RedesignColors, expansion: () -> Float, grow: Float = 1f) {
    val time = workoutTime(seconds / 60, seconds % 60)
    val spoken = stringResource(Res.string.rest_timer_remaining, time)
    val scale = LocalDensity.current.fontScale
    val open = HubMotion.window(expansion(), 0.36f, 0.46f)
    @Composable
    fun style(size: Float, weight: Int) = LocalTextStyle.current.merge(
        TextStyle(fontSize = (size / scale).sp, lineHeight = (size * 1.1f / scale).sp, fontWeight = FontWeight(weight))
    )
    Box(Modifier.clearAndSetSemantics { contentDescription = spoken }, contentAlignment = Alignment.Center) {
        if (open < 1f) RollingText(time, Modifier.graphicsLayer { alpha = 1f - open }, color = colors.on, style = style(14f, 700), travel = 0.35f)
        if (open > 0f) Column(Modifier.graphicsLayer { alpha = open }, horizontalAlignment = Alignment.CenterHorizontally) {
            val minutes = seconds >= 60
            Row {
                RollingText(
                    time.substringBeforeLast(':'), Modifier.alignByBaseline(), color = if (minutes) colors.on else colors.onVariant,
                    style = style((if (minutes) 34f else 17f) * grow, 350), travel = 0.35f
                )
                Text(":", Modifier.alignByBaseline(), color = colors.onVariant, style = style(17f * grow, 350))
                RollingText(
                    time.substringAfterLast(':'), Modifier.alignByBaseline(), color = if (minutes) colors.onVariant else colors.on,
                    style = style((if (minutes) 17f else 34f) * grow, 350), travel = 0.35f
                )
            }
            WholeTime(total, scale / wholeGrow(grow), colors, expansion)
        }
    }
}

private val StepSize = 44.dp

/** A round button that moves a countdown by [seconds], e.g. "+30" or "−10". */
@Composable
private fun StepButton(seconds: Int, steps: TimerSteps, colors: RedesignColors) {
    val (line, tint) = colors.openRing()
    val amount = workoutTime(abs(seconds) / 60, abs(seconds) % 60)
    val spoken = stringResource(if (seconds > 0) Res.string.timer_add_time else Res.string.timer_subtract_time) + " $amount"
    Box(
        Modifier.size(StepSize).redesignButton(CircleShape, tint, BorderStroke(1.dp, line)) { steps.onAdjust(seconds) }.semantics { contentDescription = spoken },
        contentAlignment = Alignment.Center
    ) {
        Text(
            (if (seconds > 0) "+" else "−") + abs(seconds), fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = colors.on,
            maxLines = 1, softWrap = false, modifier = Modifier.clearAndSetSemantics {}
        )
    }
}

/** A countdown that runs beside something else in the hub (the warm-up, the rest while a set is edited): one row. */
@Composable
fun TimerCard(
    label: String,
    remainingSeconds: Int,
    totalSeconds: Int,
    steps: TimerSteps,
    stopLabel: String,
    onStop: () -> Unit,
    colors: RedesignColors,
    modifier: Modifier = Modifier
) = Row(
    modifier.fillMaxWidth().background(colors.track, RoundedCornerShape(28.dp)).padding(8.dp),
    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
) {
    TimerRing(timeGone(remainingSeconds, totalSeconds), 48.dp, 4.dp, colors) {
        RingClock(remainingSeconds, totalSeconds, 13f, colors) { 0f }
    }
    Column(Modifier.weight(1f)) {
        Text(
            if (colors.material) label else label.uppercaseUi(), fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight(650),
            letterSpacing = if (colors.material) 0.1.sp else 0.8.sp, color = colors.on, maxLines = 1, overflow = TextOverflow.Ellipsis
        )
        Text(
            stringResource(Res.string.dashboard_live_of_total, workoutTime(totalSeconds / 60, totalSeconds % 60)),
            fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold, color = colors.onVariant, maxLines = 1
        )
    }
    steps.subtract?.let { StepButton(-it, steps, colors) }
    steps.add?.let { StepButton(it, steps, colors) }
    SheetRoundButton(Icons.Rounded.Close, stopLabel, colors, onClick = onStop)
}
