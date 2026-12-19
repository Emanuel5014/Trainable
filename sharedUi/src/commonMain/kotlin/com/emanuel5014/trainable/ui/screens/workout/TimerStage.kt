package com.emanuel5014.trainable.ui.screens.workout

import com.emanuel5014.trainable.ui.util.uppercaseUi
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.domain.exercise.DurationDigits
import com.emanuel5014.trainable.ui.components.motion.RollingText
import com.emanuel5014.trainable.ui.redesign.RedesignColors

/** Between the ring of a timer and what stands above and under it, at least. */
private val StageGap = 14.dp

/**
 * The page of an exercise that is a timer: its name and sets [above], the [ring], and what goes [under] it. The ring
 * takes the room the rest leaves in [viewport], within [ringSizes]; a page that still does not fit can be scrolled.
 */
@Composable
internal fun TimerStage(
    viewport: Dp,
    ringSizes: ClosedRange<Dp>,
    above: @Composable () -> Unit,
    ring: @Composable (Dp) -> Unit,
    under: @Composable () -> Unit
) = SubcomposeLayout(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) { constraints ->
    val loose = constraints.copy(minWidth = 0, minHeight = 0)
    fun place(slot: String, content: @Composable () -> Unit) = subcompose(slot) { Box(Modifier.fillMaxWidth(), Alignment.TopCenter) { content() } }.first().measure(loose)
    val top = place("above", above)
    val bottom = place("under") { Box(Modifier.turning(2)) { under() } }
    val gap = StageGap.roundToPx()
    val gaps = gap * if (bottom.height > 0) 3 else 2
    val room = viewport.roundToPx() - top.height - bottom.height - gaps
    val side = room.coerceIn(ringSizes.start.roundToPx(), ringSizes.endInclusive.roundToPx())
    val circle = place("ring") { Box(Modifier.turning(2)) { ring(side.toDp()) } }
    val spare = (room - side).coerceAtLeast(0)
    layout(constraints.maxWidth, top.height + bottom.height + gaps + side + spare) {
        top.place(0, 0)
        val from = top.height + gap + spare / 2
        circle.place(0, from)
        bottom.place(0, from + side + gap)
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
