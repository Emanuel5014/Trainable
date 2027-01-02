package com.emanuel5014.trainable.ui.screens.onerepmax

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.emanuel5014.trainable.ui.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.data.local.entity.OneRepMaxEntity
import com.emanuel5014.trainable.domain.prescription.LoadCalculator
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.add_one_rep_max
import com.emanuel5014.trainable.sharedui.resources.delete
import com.emanuel5014.trainable.sharedui.resources.estimated_one_rep_max_short
import com.emanuel5014.trainable.sharedui.resources.one_rep_max_chart_later
import com.emanuel5014.trainable.sharedui.resources.one_rep_max_current
import com.emanuel5014.trainable.sharedui.resources.one_rep_max_delete_entry
import com.emanuel5014.trainable.sharedui.resources.one_rep_max_delete_message
import com.emanuel5014.trainable.sharedui.resources.one_rep_max_delete_title
import com.emanuel5014.trainable.sharedui.resources.one_rep_max_history
import com.emanuel5014.trainable.sharedui.resources.one_rep_max_rounded
import com.emanuel5014.trainable.sharedui.resources.one_rep_maxes
import com.emanuel5014.trainable.sharedui.resources.one_rep_maxes_empty_desc
import com.emanuel5014.trainable.sharedui.resources.one_rep_maxes_empty_title
import com.emanuel5014.trainable.sharedui.resources.percent_table
import com.emanuel5014.trainable.sharedui.resources.source_estimated
import com.emanuel5014.trainable.sharedui.resources.source_imported
import com.emanuel5014.trainable.sharedui.resources.source_manual
import com.emanuel5014.trainable.sharedui.resources.source_tested
import com.emanuel5014.trainable.sharedui.resources.workout_settings
import com.emanuel5014.trainable.ui.components.ExercisePickerBottomSheet
import com.emanuel5014.trainable.ui.components.OneRepMaxDialog
import com.emanuel5014.trainable.ui.components.analytics.BigFigure
import com.emanuel5014.trainable.ui.components.analytics.ChangeChip
import com.emanuel5014.trainable.ui.components.analytics.ChangeTone
import com.emanuel5014.trainable.ui.components.analytics.Sparkline
import com.emanuel5014.trainable.ui.components.analytics.TrendChart
import com.emanuel5014.trainable.ui.components.analytics.tenths
import com.emanuel5014.trainable.ui.components.formatWeight
import com.emanuel5014.trainable.ui.redesign.RedesignCard
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignConfirm
import com.emanuel5014.trainable.ui.redesign.RedesignSheet
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.SheetLabel
import com.emanuel5014.trainable.ui.redesign.SheetTitle
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.redesign.sheet
import com.emanuel5014.trainable.ui.screens.analytics.AnalyticsChartPoint
import com.emanuel5014.trainable.ui.screens.analytics.DeleteCircle
import com.emanuel5014.trainable.ui.screens.settings.SettingsListPage
import com.emanuel5014.trainable.ui.screens.settings.settingsColors
import com.emanuel5014.trainable.ui.util.DateFormatter
import com.emanuel5014.trainable.util.WeightUnitConverter
import kotlin.math.abs
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.stringResource

@Composable
fun OneRepMaxContent(
    onNavigateBack: () -> Unit,
    controller: OneRepMaxState
) {
    val state by controller.uiState.collectAsState()
    val languageCode by controller.languageCode.collectAsState()
    val exercises by controller.exercises.collectAsState()
    val categories by controller.categories.collectAsState()

    var showPicker by remember { mutableStateOf(false) }
    var dialogExerciseId by remember { mutableStateOf<Int?>(null) }
    var detailExerciseId by remember { mutableStateOf<Int?>(null) }

    val colors = rememberRedesignColors()
    SettingsListPage(
        title = stringResource(Res.string.one_rep_maxes),
        eyebrow = stringResource(Res.string.workout_settings),
        onBack = onNavigateBack,
        floating = { SheetButton(stringResource(Res.string.add_one_rep_max), settingsColors(), icon = Icons.Rounded.Add, main = true) { showPicker = true } }
    ) {
        if (!state.isLoading && state.rows.isEmpty()) item(key = "empty") { EmptyMaxes(Modifier.fillParentMaxHeight(0.6f)) }
        items(state.rows, key = { it.exerciseId }) { row ->
            OneRepMaxCard(row, languageCode, state.weightUnit, settingsColors(), Modifier.animateItem()) { detailExerciseId = row.exerciseId }
        }
    }

    if (showPicker) {
        ExercisePickerBottomSheet(
            exercises = exercises.filterNot { it.categoria.equals("Cardio", ignoreCase = true) },
            categories = categories.filterNot { it.equals("Cardio", ignoreCase = true) },
            onExerciseSelected = { exercise ->
                showPicker = false
                dialogExerciseId = exercise.id
            },
            onAddCustomExercise = { nome, categoria, traits, onCreated -> controller.addCustomExercise(nome, categoria, traits, onCreated) },
            onDismiss = { showPicker = false },
            languageCode = languageCode
        )
    }

    dialogExerciseId?.let { exerciseId ->
        val current = state.rows.firstOrNull { it.exerciseId == exerciseId }?.current?.weightKg
        OneRepMaxDialog(
            // A row of an exercise deleted from the exercise list is not in `exercises` any more, its name is on the row
            title = (exercises.firstOrNull { it.id == exerciseId }?.nome ?: state.rows.firstOrNull { it.exerciseId == exerciseId }?.exerciseName)
                ?.let { ExerciseTranslations.translate(it, languageCode) }
                ?: stringResource(Res.string.add_one_rep_max),
            initialKg = current,
            weightUnit = state.weightUnit,
            onDismiss = { dialogExerciseId = null },
            onConfirm = { kg, source ->
                controller.add(exerciseId, kg, source)
                dialogExerciseId = null
            }
        )
    }

    detailExerciseId?.let { exerciseId ->
        val row = state.rows.firstOrNull { it.exerciseId == exerciseId }
        if (row == null) {
            detailExerciseId = null
        } else {
            OneRepMaxDetailSheet(
                row = row,
                languageCode = languageCode,
                weightUnit = state.weightUnit,
                roundingIncrement = state.roundingIncrement,
                colors = colors,
                onDismiss = { detailExerciseId = null },
                onAdd = { dialogExerciseId = exerciseId },
                onDelete = { controller.delete(it) }
            )
        }
    }
}

/** Nothing written yet: what a 1RM is for. */
@Composable
private fun EmptyMaxes(modifier: Modifier) = Column(
    modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
) {
    val colors = settingsColors()
    Text(
        stringResource(Res.string.one_rep_maxes_empty_title), fontSize = 20.sp, lineHeight = 25.sp, fontWeight = FontWeight.ExtraBold, color = colors.on,
        textAlign = TextAlign.Center
    )
    Text(
        stringResource(Res.string.one_rep_maxes_empty_desc), fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium,
        color = colors.on.copy(alpha = 0.7f), textAlign = TextAlign.Center
    )
}

/** One exercise: its 1RM today, when and how it came, how it moved since the one before. */
@Composable
private fun OneRepMaxCard(row: OneRepMaxRow, languageCode: String, weightUnit: String, colors: RedesignColors, modifier: Modifier, onClick: () -> Unit) {
    RedesignCard(body = colors.cardHigh, radius = 28.dp, modifier = modifier.fillMaxWidth(), onClick = onClick) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    ExerciseTranslations.translate(row.exerciseName, languageCode), fontSize = 16.sp, lineHeight = 21.sp,
                    fontWeight = FontWeight.Bold, color = colors.on, maxLines = 2, overflow = TextOverflow.Ellipsis
                )
                BigFigure(WeightUnitConverter.format(WeightUnitConverter.convertDisplay(row.current.weightKg, weightUnit)), weightUnit, colors, size = 32.sp)
                Text(
                    "${sourceLabel(row.current.source)} \u00B7 ${DateFormatter.format(row.current.date)}", fontSize = 13.sp, lineHeight = 18.sp,
                    fontWeight = FontWeight.Medium, color = colors.onVariant
                )
                row.estimatedKg?.let {
                    Text(
                        stringResource(Res.string.estimated_one_rep_max_short, formatWeight(it, weightUnit)), fontSize = 13.sp, lineHeight = 18.sp,
                        fontWeight = FontWeight.Medium, color = colors.onVariant
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                row.previousKg?.let { previous ->
                    val delta = row.current.weightKg - previous
                    if (delta != 0f) ChangeChip(
                        (if (delta > 0) "+" else "\u2212") + formatWeight(kotlin.math.abs(delta), weightUnit),
                        if (delta > 0) ChangeTone.Up else ChangeTone.Down, colors
                    )
                }
                Sparkline(row.history.map { it.weightKg }, colors.accent, Modifier.size(width = 72.dp, height = 32.dp))
            }
        }
    }
}

/** An exercise's 1RM in full: how it went, the loads its percentages come to, every value with its way out. */
@Composable
private fun OneRepMaxDetailSheet(
    row: OneRepMaxRow,
    languageCode: String,
    weightUnit: String,
    roundingIncrement: Float,
    colors: RedesignColors,
    onDismiss: () -> Unit,
    onAdd: () -> Unit,
    onDelete: (OneRepMaxEntity) -> Unit
) {
    var entryToDelete by remember { mutableStateOf<OneRepMaxEntity?>(null) }
    entryToDelete?.let { entry ->
        RedesignConfirm(
            stringResource(Res.string.one_rep_max_delete_title),
            stringResource(Res.string.one_rep_max_delete_message, formatWeight(entry.weightKg, weightUnit), DateFormatter.format(entry.date)),
            stringResource(Res.string.delete), colors, onDismiss = { entryToDelete = null }, danger = true
        ) {
            entryToDelete = null
            onDelete(entry)
        }
    }
    val name = ExerciseTranslations.translate(row.exerciseName, languageCode)
    val display: (Float) -> Float = { WeightUnitConverter.convertDisplay(it, weightUnit) }
    RedesignSheet(
        colors = colors,
        onDismiss = onDismiss,
        header = { SheetTitle(name, colors) },
        footer = {
            SheetButton(stringResource(Res.string.add_one_rep_max), colors, Modifier.weight(1f), icon = Icons.Rounded.Add, main = true, onClick = onAdd)
        }
    ) {
        Column(Modifier.padding(horizontal = 8.dp)) {
            Text(
                stringResource(Res.string.one_rep_max_current), fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, color = colors.onVariant
            )
            BigFigure(WeightUnitConverter.format(display(row.current.weightKg)), weightUnit, colors, size = 52.sp, color = colors.accent)
        }
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(colors.rowBackground).padding(16.dp)
        ) {
            if (row.history.size >= 2) TrendChart(
                points = row.history.map { AnalyticsChartPoint(it.date, display(it.weightKg), it.id) },
                colors = colors, name = name, value = { WeightUnitConverter.formatWithUnit(it, weightUnit) }, axis = ::tenths,
                ground = colors.rowBackground.compositeOver(colors.sheet)
            ) else Text(
                stringResource(Res.string.one_rep_max_chart_later), fontSize = 14.sp, lineHeight = 20.sp, color = colors.onVariant,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)
            )
        }

        // Percentage table, like the one at the bottom of a powerlifter's notebook page
        SheetLabel(stringResource(Res.string.percent_table), colors, Modifier.padding(top = 10.dp))
        val table = LoadCalculator.percentTable(row.current.weightKg, weightUnit, roundingIncrement, (60..100 step 5).toList().reversed())
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(colors.rowBackground).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            table.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEach { (percent, kg) ->
                        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            val full = percent == 100
                            Box(Modifier.size(44.dp).background(if (full) colors.action else colors.track, CircleShape), contentAlignment = Alignment.Center) {
                                Text(
                                    "$percent%", fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold,
                                    color = if (full) colors.onAction else colors.on, maxLines = 1
                                )
                            }
                            Text(formatWeight(kg, weightUnit), fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold, color = colors.on)
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }

        if (roundingIncrement > 0f) Text(
            stringResource(Res.string.one_rep_max_rounded, WeightUnitConverter.formatWithUnit(roundingIncrement, weightUnit)),
            fontSize = 13.sp, lineHeight = 18.sp, color = colors.onVariant, modifier = Modifier.padding(horizontal = 8.dp)
        )

        SheetLabel(stringResource(Res.string.one_rep_max_history), colors, Modifier.padding(top = 10.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(colors.rowBackground)) {
            row.history.reversed().forEachIndexed { i, entry ->
                if (i > 0) Box(Modifier.fillMaxWidth().padding(start = 16.dp).height(1.dp).background(colors.separator))
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(formatWeight(entry.weightKg, weightUnit), fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold, color = colors.on)
                        Text(
                            "${sourceLabel(entry.source)} \u00B7 ${DateFormatter.format(entry.date)}", fontSize = 13.sp, lineHeight = 17.sp, color = colors.onVariant
                        )
                    }
                    DeleteCircle(colors, description = stringResource(Res.string.one_rep_max_delete_entry)) { entryToDelete = entry }
                }
            }
        }
    }
}

@Composable
private fun sourceLabel(source: String): String = stringResource(
    when (source) {
        OneRepMaxEntity.SOURCE_TESTED -> Res.string.source_tested
        OneRepMaxEntity.SOURCE_ESTIMATED -> Res.string.source_estimated
        OneRepMaxEntity.SOURCE_IMPORTED -> Res.string.source_imported
        else -> Res.string.source_manual
    }
)
