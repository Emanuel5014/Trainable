package com.emanuel5014.trainable.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.data.local.entity.ExerciseEntity
import com.emanuel5014.trainable.data.local.entity.SetLogEntity
import com.emanuel5014.trainable.data.local.entity.TIME_AND_REPS
import com.emanuel5014.trainable.data.local.entity.finalBlocks
import com.emanuel5014.trainable.data.local.relation.PlanExerciseWithDetails
import com.emanuel5014.trainable.data.local.relation.SessionWithDetails
import com.emanuel5014.trainable.domain.exercise.CardioNames
import com.emanuel5014.trainable.domain.prescription.TimeAndReps
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.set_number
import com.emanuel5014.trainable.sharedui.resources.share_duration
import com.emanuel5014.trainable.sharedui.resources.share_exercises
import com.emanuel5014.trainable.sharedui.resources.share_footer_message
import com.emanuel5014.trainable.sharedui.resources.share_sets
import com.emanuel5014.trainable.sharedui.resources.share_volume
import com.emanuel5014.trainable.sharedui.resources.superset
import com.emanuel5014.trainable.sharedui.resources.time_reps_value
import com.emanuel5014.trainable.ui.components.heart.ShareHeart
import com.emanuel5014.trainable.ui.components.heart.ShareHeartSection
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignText
import com.emanuel5014.trainable.ui.redesign.SmallBadge
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.screens.history.HistoryWorkoutItems
import com.emanuel5014.trainable.ui.screens.history.UnifiedHistoryItem
import com.emanuel5014.trainable.ui.screens.history.formatSessionDuration
import com.emanuel5014.trainable.ui.screens.history.formatVolume
import com.emanuel5014.trainable.ui.screens.history.historyWorkoutItems
import com.emanuel5014.trainable.ui.util.fullDate
import com.emanuel5014.trainable.ui.util.uppercaseUi
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.stringResource

/**
 * The picture of a workout, in the theme of the app: the name with its numbers on the theme's colour, the heart rate, the
 * muscles and every exercise with its sets.
 */
@Composable
fun WorkoutShareCardContent(
    sessionDetails: SessionWithDetails,
    planName: String,
    languageCode: String,
    weightUnit: String,
    planExercises: List<PlanExerciseWithDetails>? = null,
    /** Show %1RM blocks and set badges (advanced programming on). Passed in because the card is rendered in its own ComposeView. */
    showPrescription: Boolean = false,
    modifier: Modifier = Modifier,
    logo: Painter,
    appName: String,
    setDetailsText: (SetLogEntity, Boolean) -> String?,
    /** Every exercise by id: a cardio row is named after the exercise it is linked to. */
    exercisesById: Map<Int, ExerciseEntity> = emptyMap(),
    /** The workout's heart rate from the watch or band, under the statistics; null leaves it out. */
    heart: ShareHeart? = null,
    colors: RedesignColors = rememberRedesignColors()
) = RedesignText {
    val planned = planExercises?.associateBy { it.planExercise.exerciseId }
    val labels = rememberPrescriptionLabels(weightUnit)
    val workout = remember(sessionDetails) { historyWorkoutItems(sessionDetails) }
    val muscles = remember(sessionDetails) { sessionDetails.sets.map { it.exercise.categoria }.distinct().sorted() }

    Column(
        modifier.fillMaxWidth().widthIn(max = 420.dp).wrapContentHeight().background(colors.page).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ShareHeader(sessionDetails, workout, planName, weightUnit, logo, appName, colors)
        if (heart != null) ShareHeartSection(heart, colors)
        if (muscles.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            muscles.forEach { SmallBadge(ExerciseTranslations.translateCategory(it, languageCode), colors) }
        }
        workout.items.forEach { item ->
            when (item) {
                is UnifiedHistoryItem.Strength -> ShareBlock(item.block.exercises.size > 1, colors) {
                    item.block.exercises.forEach { run ->
                        ShareExercise(colors) {
                            ShareExerciseHeader(
                                name = ExerciseTranslations.translate(run.exercise.nome, languageCode),
                                target = planned?.get(run.exercise.id)?.let { shareTargetText(it, run.exercise.id, sessionDetails, showPrescription, labels) },
                                nameColor = colors.accent,
                                targetColor = colors.onVariant
                            )
                            run.sets.map { it.setLog }.sortedBy { it.numeroSerie }.forEach { set ->
                                ShareSet(set.numeroSerie, setValueText(set, weightUnit), setDetailsText(set, showPrescription), set.note, colors)
                            }
                        }
                    }
                }
                is UnifiedHistoryItem.Cardio -> ShareExercise(colors) {
                    ShareExerciseHeader(CardioNames.of(item.cardio.first, exercisesById, languageCode), null, colors.accent, colors.onVariant)
                    item.cardio.sets.forEachIndexed { index, set -> ShareSet(index + 1, cardioSetValueText(set), null, set.note, colors) }
                }
            }
        }
        Text(
            stringResource(Res.string.share_footer_message).uppercaseUi(), fontSize = 11.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp, color = colors.onVariant, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
        )
    }
}

/** The name of the workout, its day and its numbers, on the colour of the theme. */
@Composable
private fun ShareHeader(
    details: SessionWithDetails, workout: HistoryWorkoutItems, name: String, weightUnit: String, logo: Painter, appName: String, colors: RedesignColors
) = Column(
    Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(colors.action).padding(start = 18.dp, end = 18.dp, top = 20.dp, bottom = 18.dp),
    horizontalAlignment = Alignment.CenterHorizontally
) {
    val ink = colors.onAction
    Row(
        Modifier.background(ink.copy(alpha = 0.16f), CircleShape).padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(logo, contentDescription = null, tint = ink, modifier = Modifier.size(18.dp))
        Text(appName.uppercaseUi(), fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.5.sp, color = ink)
    }
    Text(
        name, fontSize = 34.sp, lineHeight = 39.sp, fontWeight = FontWeight.ExtraBold, fontStyle = FontStyle.Italic, color = ink,
        textAlign = TextAlign.Center, modifier = Modifier.padding(top = 18.dp)
    )
    Text(
        fullDate(details.session.timestamp).uppercaseUi(), fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp, color = ink, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp)
    )
    val exercises = workout.items.sumOf { if (it is UnifiedHistoryItem.Strength) it.block.exercises.size else 1 }
    val volume = details.sets.sumOf { (it.setLog.pesoSollevato * it.setLog.repsEffettive).toDouble() }.toFloat()
    Row(Modifier.fillMaxWidth().padding(top = 20.dp), verticalAlignment = Alignment.Bottom) {
        ShareStat("$exercises", stringResource(Res.string.share_exercises), ink, ink.copy(alpha = 0.86f))
        ShareStat("${details.sets.size}", stringResource(Res.string.share_sets), ink, ink.copy(alpha = 0.86f))
        details.session.durationMs?.let { ShareStat(formatSessionDuration(it), stringResource(Res.string.share_duration), ink, ink.copy(alpha = 0.86f)) }
        ShareStat(formatVolume(volume, weightUnit), stringResource(Res.string.share_volume), ink, ink.copy(alpha = 0.86f))
    }
}

/** The exercises of a superset inside one outline; a single exercise stands on its own. */
@Composable
private fun ShareBlock(superset: Boolean, colors: RedesignColors, exercises: @Composable () -> Unit) {
    if (!superset) return exercises()
    Column(
        Modifier.fillMaxWidth().border(2.dp, colors.accent.copy(alpha = 0.45f), RoundedCornerShape(26.dp)).padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 2.dp), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Link, contentDescription = null, tint = colors.accent, modifier = Modifier.size(16.dp))
            Text(stringResource(Res.string.superset), fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.ExtraBold, color = colors.accent)
        }
        exercises()
    }
}

@Composable
private fun ShareExercise(colors: RedesignColors, content: @Composable ColumnScope.() -> Unit) = Column(
    Modifier.fillMaxWidth().background(colors.shareBlock, RoundedCornerShape(22.dp)).padding(horizontal = 16.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp), content = content
)

/** The body of the blocks: one tone over the page in both looks. */
internal val RedesignColors.shareBlock: Color get() = on.copy(alpha = if (dark) 0.11f else 0.08f).compositeOver(page)

@Composable
private fun ShareSet(number: Int, value: String, details: String?, note: String?, colors: RedesignColors) = Column {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        ShareSetPill(stringResource(Res.string.set_number, number), colors)
        Text(value, fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold, color = colors.on)
        if (details != null) Text(
            details, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, color = colors.onVariant, maxLines = 1,
            overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)
        )
    }
    if (!note.isNullOrBlank()) Text(
        note, fontSize = 14.sp, lineHeight = 19.sp, fontStyle = FontStyle.Italic, color = colors.onVariant,
        modifier = Modifier.padding(start = ShareSetPillWidth + 10.dp, top = 2.dp)
    )
}

/** The most of the row a target may take beside the exercise name; a longer one goes on its own line. */
private const val TARGET_BESIDE_NAME_MAX_SHARE = 0.45f

/**
 * An exercise's name with its target on the right ("Panca piana      3×8"). A target too wide to sit beside the name,
 * like a week of %1RM or bodyweight blocks, goes on its own line under it: beside the name it used to take the whole
 * row and leave the name a letter per line.
 */
@Composable
fun ShareExerciseHeader(
    name: String,
    target: String?,
    nameColor: Color,
    targetColor: Color,
    modifier: Modifier = Modifier
) {
    Layout(
        modifier = modifier,
        content = {
            Text(
                text = name,
                fontSize = 18.sp, lineHeight = 23.sp,
                fontWeight = FontWeight.Bold,
                color = nameColor
            )
            if (target != null) {
                Text(
                    text = target,
                    fontSize = 14.sp, lineHeight = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = targetColor
                )
            }
        }
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val nameMeasurable = measurables[0]
        val targetMeasurable = measurables.getOrNull(1)
        if (targetMeasurable == null) {
            val name = nameMeasurable.measure(loose)
            return@Layout layout(width, name.height) { name.placeRelative(0, 0) }
        }

        val gap = 8.dp.roundToPx()
        val targetWidth = targetMeasurable.maxIntrinsicWidth(Constraints.Infinity)
        if (targetWidth + gap <= width * TARGET_BESIDE_NAME_MAX_SHARE) {
            val target = targetMeasurable.measure(loose.copy(maxWidth = targetWidth))
            val name = nameMeasurable.measure(loose.copy(maxWidth = width - target.width - gap))
            val height = maxOf(name.height, target.height)
            layout(width, height) {
                name.placeRelative(0, (height - name.height) / 2)
                target.placeRelative(width - target.width, (height - target.height) / 2)
            }
        } else {
            val name = nameMeasurable.measure(loose)
            val target = targetMeasurable.measure(loose)
            val spacing = 2.dp.roundToPx()
            layout(width, name.height + spacing + target.height) {
                name.placeRelative(0, 0)
                target.placeRelative(0, name.height + spacing)
            }
        }
    }
}

/** What the routine asked of an exercise: that week's blocks (as changed during the workout, if they were) or "3×8". */
@Composable
private fun shareTargetText(
    planExercise: PlanExerciseWithDetails,
    exerciseId: Int,
    sessionDetails: SessionWithDetails,
    showPrescription: Boolean,
    labels: com.emanuel5014.trainable.domain.prescription.PrescriptionLabels
): String {
    val isTime = planExercise.planExercise.exerciseType == "time_and_weight"
    // A prescription changed during the workout is what the exercise was done against
    val editedBlocks = if (showPrescription) sessionDetails.prescriptionEdits.finalBlocks(exerciseId) else null
    val resolved = if (showPrescription) planExercise.resolve(sessionDetails.session.programWeek ?: 1) else com.emanuel5014.trainable.domain.prescription.ResolvedPrescription.Legacy
    return if (editedBlocks != null) {
        editedBlocks.joinToString(" · ") { com.emanuel5014.trainable.domain.prescription.PrescriptionFormatter.headline(it, labels) } + " ✎"
    } else if (resolved is com.emanuel5014.trainable.domain.prescription.ResolvedPrescription.Blocks) {
        resolved.blocks.joinToString(" · ") { com.emanuel5014.trainable.domain.prescription.PrescriptionFormatter.headline(it, labels) }
    } else {
        val targetDisplay = if (planExercise.planExercise.exerciseType == TIME_AND_REPS) {
            stringResource(
                Res.string.time_reps_value,
                planExercise.planExercise.durataTargetSecondi ?: TimeAndReps.DEFAULT_SECONDS,
                TimeAndReps.goalOf(planExercise.planExercise.repsTarget)
            )
        } else if (isTime) {
            planExercise.planExercise.durataTargetSecondi?.let { "${it}s" } ?: planExercise.planExercise.repsTarget
        } else planExercise.planExercise.repsDisplay
        "${planExercise.planExercise.serieTarget}×$targetDisplay"
    }
}

/**
 * One figure of the header. With the duration there are four columns, and a value like "22,070 kg" or the label
 * "Tonnellaggio" shrinks to fit its column instead of wrapping.
 */
@Composable
fun RowScope.ShareStat(value: String, label: String, valueColor: Color, labelColor: Color) {
    Column(Modifier.weight(1f).padding(horizontal = 3.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value, fontWeight = FontWeight.ExtraBold, color = valueColor, textAlign = TextAlign.Center, maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = 25.sp), lineHeight = 30.sp
        )
        Text(
            text = label, fontWeight = FontWeight.SemiBold, color = labelColor, textAlign = TextAlign.Center, maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 6.sp, maxFontSize = 13.sp), lineHeight = 17.sp
        )
    }
}

private val ShareSetPillWidth = 64.dp

/** The "Set 3" tag in front of a set. Its fixed width keeps the values in a column, so "Set 10" shrinks to fit it. */
@Composable
fun ShareSetPill(text: String, colors: RedesignColors) = Box(
    Modifier.width(ShareSetPillWidth).background(colors.on.copy(alpha = 0.08f), CircleShape).padding(horizontal = 8.dp, vertical = 4.dp),
    contentAlignment = Alignment.Center
) {
    Text(
        text = text, color = colors.on, fontWeight = FontWeight.Bold, maxLines = 1, lineHeight = 17.sp,
        autoSize = TextAutoSize.StepBased(minFontSize = 6.sp, maxFontSize = 13.sp)
    )
}
