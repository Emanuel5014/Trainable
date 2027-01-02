package com.emanuel5014.trainable.ui.components.motion

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.LastBaseline
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import kotlin.math.roundToInt

/** How long a character takes to give its place to the next, in ms. */
private const val Roll = 560

/**
 * A text whose characters roll when they change, like the digits of a counter: a digit that grows rolls up, one that
 * shrinks rolls down. Characters are matched from the end, so "9" turning into "10" keeps the units in place.
 *
 * Its baseline is the one of the digits at rest: a character on its way would hand its own over, and a unit aligned to
 * it would stay off its line when the roll ends.
 */
@Composable
fun RollingText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight? = null,
    /** How far a character goes, in heights of its own: big digits with something right under them take less. */
    travel: Float = 1f
) {
    // One node for the whole text: a screen reader would otherwise read it a character at a time
    val measurer = rememberTextMeasurer()
    val resting = if (fontWeight != null) style.copy(fontWeight = fontWeight) else style
    val baseline = remember(measurer, resting) { measurer.measure("0", resting).firstBaseline.roundToInt() }
    val still = Modifier.layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        layout(placeable.width, placeable.height, mapOf(FirstBaseline to baseline, LastBaseline to baseline)) { placeable.place(0, 0) }
    }
    // Empty places stay, so that what goes away is still there to roll out
    val most = remember { intArrayOf(0) }
    most[0] = maxOf(most[0], text.length)
    val slots = most[0]
    val rolling = remember { booleanArrayOf(false) }
    SideEffect { rolling[0] = true }
    Row(modifier = modifier.then(still).clearAndSetSemantics { this.text = AnnotatedString(text) }) {
        for (place in slots - 1 downTo 0) {
            key(place) {
                // A place that opens or closes as the text gets longer or shorter does it with the same roll
                val char = text.getOrNull(text.length - 1 - place)
                var arrived by remember { mutableStateOf(!rolling[0]) }
                LaunchedEffect(Unit) { arrived = true }
                AnimatedContent(
                    targetState = char.takeIf { arrived },
                    transitionSpec = {
                        val up = (targetState ?: ' ') > (initialState ?: ' ')
                        (slideInVertically(tween(Roll, easing = RedesignMotion.Smooth)) { ((if (up) it else -it) * travel).roundToInt() } +
                            fadeIn(tween(Roll, easing = RedesignMotion.Smooth))) togetherWith
                            (slideOutVertically(tween(Roll, easing = RedesignMotion.Smooth)) { ((if (up) -it else it) * travel).roundToInt() } +
                                fadeOut(tween(Roll, easing = RedesignMotion.Smooth))) using SizeTransform(clip = false) { _, _ -> tween(Roll, easing = RedesignMotion.Smooth) }
                    },
                    label = "rollingChar"
                ) { shown ->
                    // Each character on its own can sit a little higher or lower than in its word: all of them go on one line
                    if (shown != null) Text(
                        text = shown.toString(), style = style, color = color, fontWeight = fontWeight, maxLines = 1, softWrap = false,
                        modifier = Modifier.layout { measurable, constraints ->
                            val placeable = measurable.measure(constraints)
                            layout(placeable.width, placeable.height) { placeable.place(0, baseline - placeable[FirstBaseline]) }
                        }
                    )
                }
            }
        }
    }
}
