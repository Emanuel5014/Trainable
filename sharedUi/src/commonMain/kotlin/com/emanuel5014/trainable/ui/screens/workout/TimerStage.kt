package com.emanuel5014.trainable.ui.screens.workout

import com.emanuel5014.trainable.ui.util.uppercaseUi
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.domain.exercise.DurationDigits
import com.emanuel5014.trainable.ui.components.motion.RollingText
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.benchFold
import kotlin.math.roundToInt

/** Between the ring of a timer and what stands above and under it, at least. */
private val StageGap = 14.dp

/** From how wide the upper half of a phone on a bench has room for the time beside the name and the sets, and how much larger it is there. */
private val StageBeside = 560.dp
private const val BenchClock = 1.25f
private val BenchRing = 88.dp

/**
 * The page of an exercise that is a timer: its name and sets [above], the [ring] with its button, the time ([clock],
 * which is told how large to be) and what else can be done [under] it. The ring takes the room the rest leaves in
 * [viewport], within [ringSizes]; a page that still does not fit can be scrolled. On a bench the time is over the fold,
 * beside the name and the sets where there is room, and what is touched is under it; without a time, the ring is.
 */
@Composable
internal fun TimerStage(
    viewport: Dp,
    ringSizes: ClosedRange<Dp>,
    above: @Composable () -> Unit,
    ring: @Composable (Dp) -> Unit,
    clock: @Composable (scale: Float) -> Unit,
    under: @Composable () -> Unit
) {
    val fold = benchFold
    /** Where the page starts in the window. */
    var start by remember { mutableFloatStateOf(0f) }
    SubcomposeLayout(Modifier.fillMaxWidth().onGloballyPositioned { start = it.positionInWindow().y }.verticalScroll(rememberScrollState())) { constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        fun place(slot: String, room: Constraints, content: @Composable () -> Unit) =
            subcompose(slot) { Box(Modifier.fillMaxWidth(), Alignment.TopCenter) { content() } }.first().measure(room)
        fun circle(side: Int, room: Constraints) = place("ring", room) { Box(Modifier.turning(2)) { ring(side.toDp()) } }
        val gap = StageGap.roundToPx()
        val page = viewport.roundToPx()
        val largest = ringSizes.endInclusive.roundToPx()
        val half = fold?.let { (it.from - start).roundToInt() }?.takeIf { it > 0 }
        if (half != null) {
            val beside = constraints.maxWidth >= StageBeside.roundToPx()
            val top = place("above", if (beside) loose.copy(maxWidth = constraints.maxWidth * 11 / 20) else loose, above)
            val aside = loose.copy(maxWidth = if (beside) constraints.maxWidth - top.width else constraints.maxWidth)
            val time = place("clock", aside) { Box(Modifier.turning(2)) { clock(BenchClock) } }
            val bottom = place("under", loose) { Box(Modifier.turning(2)) { under() } }
            // What is left of the upper half for the time, or for the ring in its place
            val from = if (beside) 0 else top.height + gap
            val upper = half - gap - from
            val smallest = BenchRing.roundToPx()
            val lower = half + fold.thickness.roundToInt() + gap
            val timed = time.height > 0
            val side = (if (timed) page - lower - bottom.height - 2 * gap else minOf(upper, aside.maxWidth - 2 * gap)).coerceIn(smallest, largest)
            val disc = circle(side, if (timed) loose else aside)
            val shown = if (timed) time else disc
            val under = maxOf(lower, if (beside) top.height + gap else from + shown.height + gap)
            val touched = bottom.height + if (timed) side + gap else 0
            val spare = ((page - under - touched) / 2).coerceAtLeast(0)
            return@SubcomposeLayout layout(constraints.maxWidth, maxOf(page, under + touched)) {
                top.place(0, 0)
                shown.place(if (beside) top.width else 0, from + ((upper - shown.height) / 2).coerceAtLeast(0))
                if (timed) disc.place(0, under + spare)
                bottom.place(0, under + spare + touched - bottom.height)
            }
        }
        val top = place("above", loose, above)
        val time = place("clock", loose) { Box(Modifier.turning(2)) { clock(1f) } }
        val bottom = place("under", loose) { Box(Modifier.turning(2)) { under() } }
        val below = time.height + bottom.height
        val gaps = gap * if (below > 0) 3 else 2
        val room = page - top.height - below - gaps
        val side = room.coerceIn(ringSizes.start.roundToPx(), largest)
        val disc = circle(side, loose)
        val spare = (room - side).coerceAtLeast(0)
        layout(constraints.maxWidth, top.height + below + gaps + side + spare) {
            top.place(0, 0)
            val from = top.height + gap + spare / 2
            disc.place(0, from)
            time.place(0, from + side + gap)
            bottom.place(0, from + side + gap + time.height)
        }
    }
}

/** The large digits of a timer, each one rolling to the next. */
@Composable
internal fun StageClock(seconds: Int, size: Float, color: Color, colors: RedesignColors, modifier: Modifier = Modifier) {
    val scale = LocalDensity.current.fontScale.coerceAtLeast(1f)
    RollingText(
        if (seconds >= 3600) DurationDigits.format(seconds) else workoutTime(seconds / 60, seconds % 60), color = color, modifier = modifier, travel = 0.35f,
        style = LocalTextStyle.current.merge(
            TextStyle(
                fontSize = (size / scale).sp, lineHeight = (size * 1.12f / scale).sp, fontWeight = if (colors.material) FontWeight.Bold else FontWeight(450),
                letterSpacing = (size * -0.03f / scale).sp, fontFeatureSettings = "tnum"
            )
        )
    )
}

/** The word under the digits of a timer: what it is doing. */
@Composable
internal fun StageWord(text: String, color: Color, colors: RedesignColors) = Text(
    if (colors.material) text else text.uppercaseUi(), fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight(650), letterSpacing = if (colors.material) 0.1.sp else 1.2.sp, color = color, maxLines = 1
)
