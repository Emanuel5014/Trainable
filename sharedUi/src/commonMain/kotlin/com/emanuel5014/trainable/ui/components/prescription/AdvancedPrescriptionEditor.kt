package com.emanuel5014.trainable.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.emanuel5014.trainable.ui.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.local.entity.OneRepMaxEntity
import com.emanuel5014.trainable.domain.prescription.PrescriptionBlock
import com.emanuel5014.trainable.domain.prescription.PrescriptionResolver
import com.emanuel5014.trainable.domain.prescription.ResolvedPrescription
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.add_week
import com.emanuel5014.trainable.sharedui.resources.analytics_more_options
import com.emanuel5014.trainable.sharedui.resources.copy_previous_week
import com.emanuel5014.trainable.sharedui.resources.delete
import com.emanuel5014.trainable.sharedui.resources.delete_week
import com.emanuel5014.trainable.sharedui.resources.delete_week_message
import com.emanuel5014.trainable.sharedui.resources.delete_week_message_local
import com.emanuel5014.trainable.sharedui.resources.delete_week_title
import com.emanuel5014.trainable.sharedui.resources.edit_one_rep_max
import com.emanuel5014.trainable.sharedui.resources.not_in_week
import com.emanuel5014.trainable.sharedui.resources.program_weeks
import com.emanuel5014.trainable.sharedui.resources.skip_this_week
import com.emanuel5014.trainable.sharedui.resources.week_repeats
import com.emanuel5014.trainable.sharedui.resources.week_short
import com.emanuel5014.trainable.ui.redesign.FieldLabel
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignConfirm
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.SheetRowSeparator
import com.emanuel5014.trainable.ui.redesign.SheetRows
import com.emanuel5014.trainable.ui.redesign.SheetToggleRow
import com.emanuel5014.trainable.ui.redesign.redesignPress
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import org.jetbrains.compose.resources.stringResource

/** Week handling for periodized programs; pass null to [AdvancedPrescriptionEditor] for a single-week context (a session). */
data class WeekEditing(
    val weeksCount: Int,
    /** Called with the new week count (add a week, or grow to fit an imported program). */
    val onWeeksCountChange: (Int) -> Unit,
    val currentWeek: Int? = null,
    /** Weeks in which the exercise is skipped; null hides the "skip this week" switch. */
    val excludedWeeks: Set<Int>? = null,
    val onExcludedWeeksChange: (Set<Int>) -> Unit = {},
    /** Deletes a week (called after the user confirmed); null hides the delete action. */
    val onDeleteWeek: ((Int) -> Unit)? = null,
    val initialWeek: Int = 1,
    /** Weeks up to this number already exist in the routine, so deleting them affects every exercise; later ones are draft-only. */
    val persistedWeeksCount: Int = 0
)

/** Where the 1RM the percentages refer to comes from; the default reads and writes the exercise's own 1RM. */
data class OneRepMaxBinding(
    val kg: Float?,
    val estimatedKg: Float?,
    val onChange: (kg: Float, source: String) -> Unit
)

/**
 * The advanced (%1RM / blocks / techniques) prescription editor shared by every screen that can
 * create such exercises: routine builder, add/swap during a workout, session editing and the
 * AI scan review. Weeks, the 1RM card and the AI program scan are opt-in through the parameters.
 */
@Composable
fun AdvancedPrescriptionEditor(
    blocksByWeek: Map<Int, List<PrescriptionBlock>>,
    onBlocksByWeekChange: (Map<Int, List<PrescriptionBlock>>) -> Unit,
    exerciseId: Int?,
    exerciseName: String?,
    modifier: Modifier = Modifier,
    weeks: WeekEditing? = null,
    oneRepMax: OneRepMaxBinding? = null,
    showAiButton: Boolean = true,
    /** See [AiProgramScanButton]: needed when several editors are on screen at once. */
    aiScanKey: String? = null
) {
    val colors = rememberRedesignColors()
    val environment = LocalPrescriptionEnvironment.current()
    val weightUnit = environment.weightUnit
    val roundingIncrement = environment.roundingIncrement
    val storedMaxes = environment.oneRepMaxes
    val storedEstimates = environment.estimatedOneRepMaxes
    val aiAvailable = environment.aiAvailable

    val hapticEnabled by LocalHapticsSetting.current.collectAsState(initial = true)

    val binding = oneRepMax ?: OneRepMaxBinding(
        kg = exerciseId?.let { storedMaxes[it] },
        estimatedKg = exerciseId?.let { storedEstimates[it] },
        onChange = { kg, source -> exerciseId?.let { environment.saveOneRepMax(it, kg, source) } }
    )
    val canEditOneRepMax = oneRepMax != null || exerciseId != null

    val weeksCount = weeks?.weeksCount ?: 1
    var selectedWeek by remember { mutableIntStateOf((weeks?.initialWeek ?: 1).coerceIn(1, weeksCount)) }
    LaunchedEffect(weeksCount) { if (selectedWeek > weeksCount) selectedWeek = weeksCount }
    val week = if (weeks == null) 1 else selectedWeek

    var showOneRepMaxDialog by remember { mutableStateOf(false) }
    var weekToDelete by remember { mutableStateOf<Int?>(null) }
    var weekActions by remember { mutableStateOf(false) }

    val excluded = weeks?.excludedWeeks
    val isWeekExcluded = excluded != null && week in excluded
    val weekBlocks = blocksByWeek[week].orEmpty()

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (canEditOneRepMax) {
            OneRepMaxCard(
                oneRepMaxKg = binding.kg,
                estimatedKg = binding.estimatedKg,
                weightUnit = weightUnit,
                onEdit = { showOneRepMaxDialog = true },
                onUseEstimate = { kg ->
                    binding.onChange(LoadCalculatorRounding.roundEstimate(kg), OneRepMaxEntity.SOURCE_ESTIMATED)
                }
            )
        }

        if (weeks != null) {
            FieldLabel(stringResource(Res.string.program_weeks), colors)
            SheetRows(colors) {
                val canCopy = selectedWeek > 1 && !isWeekExcluded
                Row(verticalAlignment = Alignment.CenterVertically) {
                    WeekCircles(
                        weeksCount = weeksCount,
                        selected = selectedWeek,
                        current = weeks.currentWeek?.takeIf { weeksCount > 1 },
                        skipped = excluded.orEmpty(),
                        onSelect = { selectedWeek = it },
                        onAdd = if (weeksCount < MAX_WEEKS) {
                            {
                                weeks.onWeeksCountChange(weeksCount + 1)
                                selectedWeek = weeksCount + 1
                            }
                        } else null,
                        colors = colors,
                        modifier = Modifier.weight(1f)
                    )
                    // One week has nothing to copy, delete or skip
                    if (weeksCount > 1) Box(
                        Modifier.padding(end = 8.dp).size(WeekCircle).clip(CircleShape).background(if (weekActions) colors.pick else colors.track)
                            .redesignPress(role = Role.Button) { weekActions = !weekActions },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.MoreVert, contentDescription = stringResource(Res.string.analytics_more_options),
                            tint = if (weekActions) colors.onPick else colors.on, modifier = Modifier.size(22.dp)
                        )
                    }
                }
                if (weekActions && weeksCount > 1 && (canCopy || weeks.onDeleteWeek != null)) Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (canCopy) SheetButton(
                        stringResource(Res.string.copy_previous_week, selectedWeek - 1), colors, Modifier.weight(2f), icon = Icons.Rounded.ContentCopy
                    ) {
                        val source = PrescriptionResolver.resolve(blocksByWeek, emptySet(), selectedWeek - 1)
                        if (source is ResolvedPrescription.Blocks) onBlocksByWeekChange(blocksByWeek + (selectedWeek to source.blocks))
                    }
                    if (weeks.onDeleteWeek != null) SheetButton(
                        stringResource(Res.string.delete_week), colors, Modifier.weight(3f), icon = Icons.Rounded.DeleteOutline, danger = true
                    ) { weekToDelete = selectedWeek }
                }
                // A skipped week always shows why it is empty, and how to bring it back
                if ((weekActions || isWeekExcluded) && weeksCount > 1 && excluded != null) {
                    SheetRowSeparator(colors, inset = 16.dp)
                    SheetToggleRow(stringResource(Res.string.skip_this_week), null, isWeekExcluded, colors) { skip ->
                        weeks.onExcludedWeeksChange(if (skip) excluded + week else excluded - week)
                    }
                }
            }
        }

        if (isWeekExcluded) {
            Note(stringResource(Res.string.not_in_week, week), colors)
        } else {
            if (weeks != null && weekBlocks.isEmpty()) {
                val fallback = PrescriptionResolver.resolve(blocksByWeek, emptySet(), week)
                if (fallback is ResolvedPrescription.Blocks && fallback.isFallback) Note(stringResource(Res.string.week_repeats, fallback.sourceWeek), colors)
            }
            key(week) {
                PrescriptionBlocksEditor(
                    blocks = weekBlocks,
                    onBlocksChange = { onBlocksByWeekChange(blocksByWeek + (week to it)) },
                    oneRepMaxKg = binding.kg,
                    weightUnit = weightUnit,
                    roundingIncrement = roundingIncrement,
                    hapticEnabled = hapticEnabled,
                    footerActions = if (showAiButton && aiAvailable) {
                        {
                            environment.AiProgramScanButton(
                                exerciseName = exerciseName,
                                singleWeek = weeks == null,
                                currentOneRepMaxKg = binding.kg,
                                weightUnit = weightUnit,
                                modifier = Modifier.weight(1f),
                                scanKey = aiScanKey,
                                onApply = { application ->
                                    val merged = if (weeks == null) {
                                        application.weeks.getValue(1).let { blocksByWeek + (1 to it) }
                                    } else {
                                        blocksByWeek + application.weeks
                                    }
                                    val needed = application.weeks.keys.maxOrNull() ?: 1
                                    if (weeks != null && needed > weeksCount) weeks.onWeeksCountChange(needed.coerceAtMost(MAX_WEEKS))
                                    onBlocksByWeekChange(merged)
                                    application.oneRepMaxKg?.let { binding.onChange(it, OneRepMaxEntity.SOURCE_MANUAL) }
                                }
                            )
                        }
                    } else null
                )
            }
        }
    }

    if (showOneRepMaxDialog) {
        OneRepMaxDialog(
            title = stringResource(Res.string.edit_one_rep_max),
            initialKg = binding.kg,
            weightUnit = weightUnit,
            text = exerciseName,
            estimatedKg = binding.estimatedKg,
            onDismiss = { showOneRepMaxDialog = false },
            onConfirm = { kg, source ->
                binding.onChange(kg, source)
                showOneRepMaxDialog = false
            }
        )
    }

    weekToDelete?.let { target ->
        RedesignConfirm(
            title = stringResource(Res.string.delete_week_title, target),
            text = stringResource(if ((weeks?.persistedWeeksCount ?: 0) < target) Res.string.delete_week_message_local else Res.string.delete_week_message),
            confirmLabel = stringResource(Res.string.delete),
            colors = colors,
            danger = true,
            onDismiss = { weekToDelete = null }
        ) {
            weekToDelete = null
            weeks?.onDeleteWeek?.invoke(target)
        }
    }
}

/** A week in a circle each, a dot under the [current] one; the [skipped] ones are faded and the last circle adds a week. */
@Composable
private fun WeekCircles(
    weeksCount: Int,
    selected: Int,
    current: Int?,
    skipped: Set<Int>,
    onSelect: (Int) -> Unit,
    onAdd: (() -> Unit)?,
    colors: RedesignColors,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val hapticEnabled by LocalHapticsSetting.current.collectAsState(initial = true)
    val scroll = rememberScrollState()
    val density = LocalDensity.current
    BoxWithConstraints(modifier) {
        val half = maxWidth / 2
        // The chosen week stays in the middle of a long programme
        LaunchedEffect(selected, weeksCount) {
            scroll.animateScrollTo(with(density) { (WeekCircle * (selected - 0.5f) + WeekGap * (selected - 1) - half).roundToPx() }.coerceAtLeast(0))
        }
        Row(
            Modifier.horizontalScroll(scroll).padding(8.dp).selectableGroup(), horizontalArrangement = Arrangement.spacedBy(WeekGap),
            verticalAlignment = Alignment.CenterVertically
        ) {
            (1..weeksCount).forEach { week ->
                val on = week == selected
                val ink = if (on) colors.onPick else colors.on
                Box(
                    modifier = Modifier
                        .size(WeekCircle)
                        .alpha(if (week in skipped && !on) 0.45f else 1f)
                        .clip(CircleShape)
                        .background(if (on) colors.pick else colors.track)
                        .selectable(on, role = Role.Tab) {
                            if (!on && hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(week)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        stringResource(Res.string.week_short, week), fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = ink, maxLines = 1
                    )
                    if (week == current) Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 5.dp).size(4.dp).background(ink, CircleShape))
                }
            }
            if (onAdd != null) Box(
                Modifier.size(WeekCircle).clip(CircleShape).background(colors.track).redesignPress(role = Role.Button, onClick = onAdd),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Rounded.Add, contentDescription = stringResource(Res.string.add_week), tint = colors.on, modifier = Modifier.size(22.dp)) }
        }
    }
}

private val WeekCircle = 44.dp
private val WeekGap = 8.dp

@Composable
private fun Note(text: String, colors: RedesignColors) = Text(
    text, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = colors.onVariant, modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
)

private const val MAX_WEEKS = 52

private object LoadCalculatorRounding {
    /** An estimate is shown to the kg; a stored 1RM lands on a real plate increment. */
    fun roundEstimate(kg: Float): Float =
        com.emanuel5014.trainable.domain.prescription.LoadCalculator.roundTo(kg, 0.5f)
}
