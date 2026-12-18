package com.emanuel5014.trainable.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.SentimentSatisfied
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.domain.prescription.PrescriptionFormatter
import com.emanuel5014.trainable.domain.rpe.RpeLevel
import com.emanuel5014.trainable.domain.rpe.RpeScale
import com.emanuel5014.trainable.domain.rpe.RpeSettings
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.rpe_level_easy
import com.emanuel5014.trainable.sharedui.resources.rpe_level_easy_desc
import com.emanuel5014.trainable.sharedui.resources.rpe_level_hard
import com.emanuel5014.trainable.sharedui.resources.rpe_level_hard_desc
import com.emanuel5014.trainable.sharedui.resources.rpe_level_maximum
import com.emanuel5014.trainable.sharedui.resources.rpe_level_maximum_desc
import com.emanuel5014.trainable.sharedui.resources.rpe_level_moderate
import com.emanuel5014.trainable.sharedui.resources.rpe_level_moderate_desc
import com.emanuel5014.trainable.sharedui.resources.rpe_level_warmup
import com.emanuel5014.trainable.sharedui.resources.rpe_level_warmup_desc
import com.emanuel5014.trainable.sharedui.resources.rpe_optional
import com.emanuel5014.trainable.sharedui.resources.rpe_prompt
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.SheetLabel
import com.emanuel5014.trainable.ui.redesign.SheetRows
import com.emanuel5014.trainable.ui.redesign.StripTitle
import com.emanuel5014.trainable.ui.redesign.ValueStrip
import com.emanuel5014.trainable.ui.redesign.redesignButton
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.redesign.valuesWith
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.datetime.number
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Whether RPE is asked for and on which scale, provided once at the app root like [LocalAdvancedProgramming]. */
val LocalRpeSettings = staticCompositionLocalOf { RpeSettings() }

/**
 * The scale to edit an RPE with: the chosen one while RPE is on, and also for a value that is already there (so a set
 * that has an RPE can still be corrected with the switch off). Null when there is nothing to show.
 */
@Composable
fun editableRpeScale(hasValue: Boolean): RpeScale? {
    val settings = LocalRpeSettings.current
    return if (settings.enabled || hasValue) settings.scale else null
}

/** The level's name ("Hard"), from the shared strings. */
fun RpeLevel.nameText(): StringResource = when (this) {
    RpeLevel.WARM_UP -> Res.string.rpe_level_warmup
    RpeLevel.EASY -> Res.string.rpe_level_easy
    RpeLevel.MODERATE -> Res.string.rpe_level_moderate
    RpeLevel.HARD -> Res.string.rpe_level_hard
    RpeLevel.MAXIMUM -> Res.string.rpe_level_maximum
}

fun RpeLevel.descriptionText(): StringResource = when (this) {
    RpeLevel.WARM_UP -> Res.string.rpe_level_warmup_desc
    RpeLevel.EASY -> Res.string.rpe_level_easy_desc
    RpeLevel.MODERATE -> Res.string.rpe_level_moderate_desc
    RpeLevel.HARD -> Res.string.rpe_level_hard_desc
    RpeLevel.MAXIMUM -> Res.string.rpe_level_maximum_desc
}

fun RpeLevel.icon(): ImageVector = when (this) {
    RpeLevel.WARM_UP -> Icons.Rounded.Spa
    RpeLevel.EASY -> Icons.Rounded.SentimentSatisfied
    RpeLevel.MODERATE -> Icons.Rounded.Speed
    RpeLevel.HARD -> Icons.Rounded.LocalFireDepartment
    RpeLevel.MAXIMUM -> Icons.Rounded.Bolt
}

/**
 * Asks how hard a set felt. The simplified scale is five tiles that grow in strength, with the name of the chosen level
 * under them; the others are a strip of the scale's numbers that starts from a dash (no RPE). Tapping the chosen tile
 * clears it, and a value the scale does not offer (6.5 on the whole-number scale) keeps its place on the strip.
 */
@Composable
fun RpeSelector(
    value: Float?,
    onValueChange: (Float?) -> Unit,
    scale: RpeScale,
    modifier: Modifier = Modifier,
    /** A tick when a level is picked; the workout passes the app's vibration setting. */
    hapticEnabled: Boolean = false
) {
    val colors = rememberRedesignColors()
    if (scale == RpeScale.BASIC) Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SheetLabel(stringResource(Res.string.rpe_optional), colors)
        LevelTiles(value, onValueChange, colors, hapticEnabled)
    } else SheetRows(colors, modifier) { NumberScale(value, onValueChange, scale, colors) }
}

private const val NoRpe = 0f

@Composable
private fun NumberScale(value: Float?, onValueChange: (Float?) -> Unit, scale: RpeScale, colors: RedesignColors) = Column {
    val title = stringResource(Res.string.rpe_optional)
    val steps = remember(scale) { listOf(NoRpe) + scale.values }
    StripTitle(title, colors)
    ValueStrip(
        values = valuesWith(steps, value ?: NoRpe), value = value ?: NoRpe, onValueChange = { onValueChange(it.takeIf { picked -> picked != NoRpe }) },
        description = title, colors = colors, modifier = Modifier.padding(bottom = 6.dp), wide = true,
        format = { if (it == NoRpe) "–" else PrescriptionFormatter.number(it) }
    )
}

/** Five tiles, each one stronger than the one before it, with as many bars lit as its effort; the chosen one fills. */
@Composable
private fun LevelTiles(value: Float?, onValueChange: (Float?) -> Unit, colors: RedesignColors, hapticEnabled: Boolean) {
    val picked = RpeLevel.entries.firstOrNull { it.value == value }
    val haptic = LocalHapticFeedback.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            RpeLevel.entries.forEachIndexed { index, level ->
                val chosen = level == picked
                val body by animateColorAsState(
                    if (chosen) colors.action else colors.on.copy(alpha = 0.08f + 0.05f * index), tween(RedesignMotion.OPEN), label = "rpeTile"
                )
                val ink by animateColorAsState(if (chosen) colors.onAction else colors.on, tween(RedesignMotion.OPEN), label = "rpeInk")
                val name = stringResource(level.nameText()) + " " + level.range
                Box(
                    Modifier
                        .weight(1f)
                        .redesignButton(RoundedCornerShape(22.dp), body, role = Role.RadioButton) {
                            if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                            onValueChange(if (chosen) null else level.value)
                        }
                        .semantics {
                            contentDescription = name
                            selected = chosen
                        }
                        .height(52.dp),
                    contentAlignment = Alignment.Center
                ) { EffortBars(lit = index + 1, ink) }
            }
        }
        AnimatedContent(
            picked, transitionSpec = { fadeIn(tween(RedesignMotion.OPEN)) togetherWith fadeOut(tween(90)) using SizeTransform(clip = false) },
            modifier = Modifier.fillMaxWidth(), label = "rpeCaption"
        ) { level ->
            Text(
                text = if (level == null) stringResource(Res.string.rpe_prompt)
                else level.range + " · " + stringResource(level.nameText()) + ": " + stringResource(level.descriptionText()),
                fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold, color = colors.onVariant, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/** Five rising bars, like a phone's signal: the first [lit] are full, the others faint. */
@Composable
private fun EffortBars(lit: Int, color: Color) = Canvas(Modifier.size(width = 23.dp, height = 16.dp)) {
    val width = 3.dp.toPx()
    val gap = 2.dp.toPx()
    repeat(5) { index ->
        val height = size.height * (0.28f + 0.18f * index)
        drawRoundRect(
            color.copy(alpha = if (index < lit) color.alpha else color.alpha * 0.3f),
            topLeft = Offset(index * (width + gap), size.height - height), size = Size(width, height), cornerRadius = CornerRadius(width / 2)
        )
    }
}
