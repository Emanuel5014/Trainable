package com.emanuel5014.trainable.ui.components

import com.emanuel5014.trainable.ui.screens.workout.workoutTime
import androidx.compose.ui.unit.lerp
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
import com.emanuel5014.trainable.ui.redesign.SheetRoundButton
import com.emanuel5014.trainable.ui.redesign.TimerRing
import com.emanuel5014.trainable.ui.redesign.redesignButton
import com.emanuel5014.trainable.ui.util.uppercaseUi
import kotlin.math.abs
import kotlinx.coroutines.flow.merge
import org.jetbrains.compose.resources.stringResource

/** What the two buttons that move a countdown do (Workout settings): null for one that is not shown. */
class TimerSteps(val subtract: Int?, val add: Int?, val onAdjust: (seconds: Int) -> Unit) {
    val count: Int get() = listOfNotNull(subtract, add).size
}

/**
 * The rest in the bottom hub: a ring that empties with the time left, what comes next ([title], [detail]) and the
 * buttons that move or skip it, which go beside the ring when the hub is a thin strip.
 */
@Composable
fun RestTimerSection(
    remainingSeconds: Int,
    totalRestSeconds: Int,
    title: String?,
    detail: String?,
    steps: TimerSteps,
    onSkip: () -> Unit,
    colors: RedesignColors,
    modifier: Modifier = Modifier,
    /** How open the bottom hub is (1 open, 0 thin strip). */
    expansion: () -> Float = { 1f }
) = HubMorph(
    expansion, compact = 44.dp * (steps.count + 1) + 8.dp * steps.count, modifier = modifier, gap = 16.dp,
    main = {
        val e = expansion()
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(lerp(10.dp, 20.dp, e))) {
            TimerRing(
                progress = if (totalRestSeconds > 0) remainingSeconds.toFloat() / totalRestSeconds else 0f,
                size = lerp(56.dp, 112.dp, e), stroke = lerp(4.dp, 6.dp, e), colors = colors
            ) { RingClock(remainingSeconds, totalRestSeconds, lerp(15f, 30f, e), colors, expansion) }
            Column(Modifier.weight(1f)) {
                HubSlot(expansion, from = 0.3f, to = 0.6f) {
                    Text(
                        stringResource(Res.string.live_card_rest).let { if (colors.material) it else it.uppercaseUi() },
                        fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight(650), letterSpacing = if (colors.material) 0.1.sp else 1.2.sp,
                        color = colors.onVariant
                    )
                }
                if (title != null) Text(
                    title, fontSize = lerp(14f, 18f, e).sp, lineHeight = lerp(18f, 24f, e).sp, fontWeight = FontWeight(650), color = colors.on,
                    maxLines = 2, overflow = TextOverflow.Ellipsis
                )
                if (detail != null) HubSlot(expansion, from = 0.3f, to = 0.6f) {
                    Text(
                        detail, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold, color = colors.onVariant,
                        maxLines = 2, overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    },
    action = {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            steps.subtract?.let { StepButton(-it, steps, colors) }
            HubMainButton(stringResource(Res.string.skip_rest), Icons.Rounded.SkipNext, colors, expansion, Modifier.weight(1f), strip = 44.dp, onClick = onSkip)
            steps.add?.let { StepButton(it, steps, colors) }
        }
    }
)

/** The time left in the middle of its ring, over the whole time. */
@Composable
internal fun RingClock(seconds: Int, total: Int, size: Float, colors: RedesignColors, expansion: () -> Float = { 1f }) {
    val time = workoutTime(seconds / 60, seconds % 60)
    val spoken = stringResource(Res.string.rest_timer_remaining, time)
    // Inside a ring the text cannot grow with the text size of the phone
    val scale = LocalDensity.current.fontScale
    Column(Modifier.clearAndSetSemantics { contentDescription = spoken }, horizontalAlignment = Alignment.CenterHorizontally) {
        RollingText(
            time, color = colors.on,
            style = LocalTextStyle.current.merge(
                TextStyle(fontSize = (size / scale).sp, lineHeight = (size * 1.15f / scale).sp, fontWeight = FontWeight(650), fontFeatureSettings = "tnum")
            )
        )
        HubSlot(expansion, from = 0.4f, to = 0.7f) {
            Text(
                stringResource(Res.string.dashboard_live_of_total, workoutTime(total / 60, total % 60)).let { if (colors.material) it else it.uppercaseUi() },
                fontSize = (11f / scale).sp, lineHeight = (14f / scale).sp, fontWeight = FontWeight.Bold, color = colors.onVariant, maxLines = 1
            )
        }
    }
}

/** A round button that moves a countdown by [seconds], e.g. "+30" or "−10". */
@Composable
private fun StepButton(seconds: Int, steps: TimerSteps, colors: RedesignColors) {
    val amount = workoutTime(abs(seconds) / 60, abs(seconds) % 60)
    val spoken = stringResource(if (seconds > 0) Res.string.timer_add_time else Res.string.timer_subtract_time) + " $amount"
    Box(
        Modifier.size(44.dp).redesignButton(CircleShape, colors.track) { steps.onAdjust(seconds) }.semantics { contentDescription = spoken },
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
    TimerRing(if (totalSeconds > 0) remainingSeconds.toFloat() / totalSeconds else 0f, 48.dp, 4.dp, colors) {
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
