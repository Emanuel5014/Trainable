package com.emanuel5014.trainable.ui.screens.workout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.data.model.GlassPart
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.finish
import com.emanuel5014.trainable.sharedui.resources.next_exercise_btn
import com.emanuel5014.trainable.sharedui.resources.previous_exercise_btn
import com.emanuel5014.trainable.sharedui.resources.workout_move_on_to
import com.emanuel5014.trainable.ui.glass.surfaceGlass
import com.emanuel5014.trainable.ui.guide.GuideTip
import com.emanuel5014.trainable.ui.guide.guideAnchor
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.danger
import com.emanuel5014.trainable.ui.redesign.redesignButton
import com.emanuel5014.trainable.ui.redesign.rememberBreath
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.theme.LocalGlassSettings
import com.emanuel5014.trainable.ui.util.uppercaseUi
import org.jetbrains.compose.resources.stringResource

/** How loud the way to the next exercise is: quiet while sets are left to do, the main action once the exercise is done. */
enum class HubNavEmphasis { Tonal, Filled }

/**
 * The way to the previous and next exercise (or to finishing the workout after the last one) in the bottom hub.
 * [previousName] and [nextName] are the exercises' own names, translated here. Held, the buttons fill towards their
 * end until the exercise list opens.
 */
@Composable
fun HubNav(
    emphasis: HubNavEmphasis,
    previousName: String?,
    nextName: String?,
    isLast: Boolean,
    languageCode: String,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = rememberRedesignColors()
    val filled = emphasis == HubNavEmphasis.Filled
    // Wider than that and a long name would push the other button off its side
    val quiet = Modifier.fillMaxWidth(0.9f)
    Row(
        modifier = modifier.fillMaxWidth().holdForExerciseOverview().guideAnchor(GuideTip.WorkoutNav, enabled = previousName != null || nextName != null),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(if (filled && previousName == null) Modifier else Modifier.weight(if (filled) 0.8f else 1f)) {
            if (previousName != null) NavPill(
                stringResource(Res.string.previous_exercise_btn), ExerciseTranslations.translate(previousName, languageCode), colors,
                if (filled) Modifier.fillMaxWidth() else quiet, forward = false, onClick = onPrevious
            )
        }
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
            val body = if (filled) Modifier.fillMaxWidth() else quiet
            if (isLast) NavPill(null, stringResource(Res.string.finish), colors, body, filled = filled, finish = true, onClick = onFinish)
            else if (nextName != null) NavPill(
                stringResource(Res.string.next_exercise_btn), ExerciseTranslations.translate(nextName, languageCode), colors, body, filled = filled, onClick = onNext
            )
        }
    }
}

/** One way out of the exercise: a small [label] with its arrow over the [name] of where it goes. */
@Composable
private fun NavPill(
    label: String?,
    name: String,
    colors: RedesignColors,
    modifier: Modifier,
    forward: Boolean = true,
    filled: Boolean = false,
    /** Ends the workout: red once there is nothing left to do, breathing to be seen. */
    finish: Boolean = false,
    onClick: () -> Unit
) {
    val glass = !filled && LocalGlassSettings.current.isOn(GlassPart.WorkoutNav)
    val (body, ink) = when {
        filled && finish -> colors.danger()
        filled -> colors.action to colors.onAction
        else -> colors.track to colors.on
    }
    val breath = rememberBreath(active = filled && finish)
    val fill = rememberHoldFill(towardsEnd = forward, color = if (filled) ink.copy(alpha = 0.28f) else quietHoldFillColor(glass))
    Row(
        modifier
            .then(if (breath != null) Modifier.graphicsLayer { alpha = 1f - 0.18f * breath.value } else Modifier)
            .heightIn(min = 48.dp)
            .then(if (glass) Modifier.surfaceGlass(GlassPart.WorkoutNav) else Modifier)
            .redesignButton(CircleShape, if (glass) Color.Transparent else body, onClick = onClick)
            .holdFill(fill)
            .padding(horizontal = 18.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (label == null) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = ink, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            NavName(name, ink, 16f)
        } else Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                val quiet = if (filled) ink.copy(alpha = 0.7f) else colors.onVariant
                if (!forward) Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null, tint = quiet, modifier = Modifier.size(16.dp))
                Text(
                    if (colors.material) label else label.uppercaseUi(), fontSize = 11.sp, lineHeight = 15.sp, fontWeight = FontWeight.Bold,
                    letterSpacing = if (colors.material) 0.1.sp else 0.8.sp, color = quiet, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                if (forward) Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = quiet, modifier = Modifier.size(16.dp))
            }
            NavName(name, ink, 14f)
        }
    }
}

@Composable
private fun NavName(name: String, ink: Color, size: Float) = Text(
    name, fontSize = size.sp, lineHeight = (size + 5f).sp, fontWeight = FontWeight.Bold, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis
)

/** Over the strip of a finished exercise that still rests: straight on to the next exercise with something left to do. */
@Composable
fun MoveOnPill(name: String, languageCode: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val colors = rememberRedesignColors()
    Row(
        modifier.heightIn(min = 48.dp).redesignButton(CircleShape, colors.action, onClick = onClick).padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            stringResource(Res.string.workout_move_on_to, ExerciseTranslations.translate(name, languageCode)), Modifier.weight(1f, fill = false),
            fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight(650), color = colors.onAction, maxLines = 1, overflow = TextOverflow.Ellipsis
        )
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.onAction, modifier = Modifier.size(20.dp))
    }
}
