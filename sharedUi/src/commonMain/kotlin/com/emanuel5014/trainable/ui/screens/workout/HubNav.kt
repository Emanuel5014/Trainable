package com.emanuel5014.trainable.ui.screens.workout

import com.emanuel5014.trainable.ui.guide.guideAnchor
import com.emanuel5014.trainable.ui.guide.GuideTip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.finish
import com.emanuel5014.trainable.sharedui.resources.finish_workout
import com.emanuel5014.trainable.sharedui.resources.next_exercise_btn
import com.emanuel5014.trainable.data.model.GlassPart
import com.emanuel5014.trainable.ui.theme.LocalGlassSettings
import com.emanuel5014.trainable.ui.glass.surfaceGlass
import androidx.compose.ui.graphics.Color
import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.ui.components.GymButton
import com.emanuel5014.trainable.ui.theme.OnPrimary
import com.emanuel5014.trainable.ui.theme.OnSurface
import com.emanuel5014.trainable.ui.theme.OnSurfaceVariant
import com.emanuel5014.trainable.ui.theme.Primary
import com.emanuel5014.trainable.ui.theme.SurfaceContainerHigh
import com.emanuel5014.trainable.ui.util.uppercaseUi

/** How loud the way to the next exercise is: quiet while sets are left to do, the main action once the exercise is done. */
enum class HubNavEmphasis { Tonal, Filled }

/**
 * The way to the previous and next exercise (or to finishing the workout after the last one) in the bottom hub: the
 * one component behind both the quiet row under the logging card and the main row of an exercise that is done.
 * [previousName] and [nextName] are the exercises' own names, translated here.
 */
@Composable
fun HubNav(
    emphasis: HubNavEmphasis,
    previousName: String?,
    nextName: String?,
    isLast: Boolean,
    languageCode: String,
    expansion: () -> Float,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    // On the strip the exercise buttons are a little lower
    val navHeight = hubNavHeight(expansion())
    // The quiet buttons as capsules of glass, like the toolbar buttons of iOS
    val glass = LocalGlassSettings.current.isOn(GlassPart.WorkoutNav)
    val quietShape = if (glass) CircleShape else RoundedCornerShape(16.dp)
    val quietColor = if (glass) Color.Transparent else SurfaceContainerHigh
    val quietGlass = if (glass) Modifier.surfaceGlass(GlassPart.WorkoutNav) else Modifier
    // Held, the right button fills towards its end until the exercise list opens: lighter on the filled blue one
    val fill = rememberHoldFill(
        towardsEnd = true,
        color = if (emphasis == HubNavEmphasis.Filled) OnPrimary.copy(alpha = 0.28f) else quietHoldFillColor(glass)
    )
    val drawFill: (DrawScope.() -> Unit)? = fill?.let { f -> { f.draw(this) } }
    Row(
        modifier = modifier.fillMaxWidth().holdForExerciseOverview().guideAnchor(GuideTip.WorkoutNav, enabled = previousName != null || nextName != null),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (previousName != null) {
            HubPreviousButton(
                previousName = ExerciseTranslations.translate(previousName, languageCode),
                expansion = expansion,
                onClick = onPrevious,
                nameStyle = MaterialTheme.typography.bodyMedium,
                nameWeight = FontWeight.Black,
                height = navHeight
            )
        } else if (emphasis == HubNavEmphasis.Tonal) {
            // Next stays on the right even with nothing on the left
            Spacer(modifier = Modifier.weight(1f))
        }
        when {
            !isLast && nextName != null -> {
                val translatedNext = ExerciseTranslations.translate(nextName, languageCode)
                if (emphasis == HubNavEmphasis.Filled) {
                    GymButton(
                        onClick = onNext,
                        modifier = Modifier.weight(1f).then(fill?.modifier ?: Modifier),
                        height = navHeight,
                        pressMorph = true,
                        drawUnderContent = drawFill
                    ) {
                        NextLabel(translatedNext, labelColor = OnPrimary.copy(alpha = 0.75f), nameColor = OnPrimary, modifier = Modifier.weight(1f))
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
                    }
                } else {
                    Surface(
                        onClick = onNext,
                        shape = quietShape,
                        color = quietColor,
                        modifier = Modifier.weight(1f).height(navHeight.dp).then(quietGlass)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize().holdFill(fill).padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            NextLabel(translatedNext, labelColor = OnSurfaceVariant, nameColor = OnSurface, modifier = Modifier.weight(1f))
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = stringResource(Res.string.next_exercise_btn),
                                tint = OnSurface
                            )
                        }
                    }
                }
            }
            isLast && emphasis == HubNavEmphasis.Tonal -> {
                // Sets are left on the last exercise: finishing stays one tap away, quietly
                Surface(
                    onClick = onFinish,
                    shape = quietShape,
                    color = quietColor,
                    modifier = Modifier.weight(1f).height(navHeight.dp).then(quietGlass)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().holdFill(fill).padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = Primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(Res.string.finish).uppercaseUi(),
                            style = MaterialTheme.typography.labelLarge,
                            color = Primary,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            isLast && emphasis == HubNavEmphasis.Filled -> {
                GymButton(
                    onClick = onFinish,
                    modifier = Modifier.weight(1f).then(fill?.modifier ?: Modifier),
                    height = navHeight,
                    pressMorph = true,
                    drawUnderContent = drawFill
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(Res.string.finish_workout).uppercaseUi(),
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
private fun NextLabel(name: String, labelColor: androidx.compose.ui.graphics.Color, nameColor: androidx.compose.ui.graphics.Color, modifier: Modifier) {
    Column(horizontalAlignment = Alignment.End, modifier = modifier) {
        Text(
            text = stringResource(Res.string.next_exercise_btn).uppercaseUi(),
            style = MaterialTheme.typography.labelSmall,
            color = labelColor,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = name,
            style = MaterialTheme.typography.bodyMedium,
            color = nameColor,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
