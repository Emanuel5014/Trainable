package com.emanuel5014.trainable.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.local.entity.SessionPrescriptionEditEntity
import com.emanuel5014.trainable.domain.prescription.BlockChange
import com.emanuel5014.trainable.domain.prescription.LoadCalculator
import com.emanuel5014.trainable.domain.prescription.LoadShift
import com.emanuel5014.trainable.domain.prescription.PrescriptionBlock
import com.emanuel5014.trainable.domain.prescription.PrescriptionFormatter
import com.emanuel5014.trainable.domain.prescription.ProgramDiff
import com.emanuel5014.trainable.domain.prescription.ProgramEditKind
import com.emanuel5014.trainable.domain.prescription.ProgramEditScope
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.apply
import com.emanuel5014.trainable.sharedui.resources.cancel
import com.emanuel5014.trainable.sharedui.resources.change_percent_button
import com.emanuel5014.trainable.sharedui.resources.close
import com.emanuel5014.trainable.sharedui.resources.load_apply_all
import com.emanuel5014.trainable.sharedui.resources.load_apply_all_desc
import com.emanuel5014.trainable.sharedui.resources.load_apply_block
import com.emanuel5014.trainable.sharedui.resources.load_apply_block_desc
import com.emanuel5014.trainable.sharedui.resources.load_apply_to
import com.emanuel5014.trainable.sharedui.resources.load_done_stay
import com.emanuel5014.trainable.sharedui.resources.load_new_percent
import com.emanuel5014.trainable.sharedui.resources.load_one_rep_max_missing
import com.emanuel5014.trainable.sharedui.resources.load_preview_line
import com.emanuel5014.trainable.sharedui.resources.load_save_where
import com.emanuel5014.trainable.sharedui.resources.load_sheet_subtitle
import com.emanuel5014.trainable.sharedui.resources.load_sheet_title
import com.emanuel5014.trainable.sharedui.resources.load_weight_result
import com.emanuel5014.trainable.sharedui.resources.one_rep_max_value
import com.emanuel5014.trainable.sharedui.resources.program_edit_after
import com.emanuel5014.trainable.sharedui.resources.program_edit_block_added
import com.emanuel5014.trainable.sharedui.resources.program_edit_block_removed
import com.emanuel5014.trainable.sharedui.resources.program_edit_full_program
import com.emanuel5014.trainable.sharedui.resources.program_edit_history_title
import com.emanuel5014.trainable.sharedui.resources.program_edit_kind_load
import com.emanuel5014.trainable.sharedui.resources.program_edit_kind_program
import com.emanuel5014.trainable.sharedui.resources.program_edit_pill_plan
import com.emanuel5014.trainable.sharedui.resources.program_edit_pill_workout
import com.emanuel5014.trainable.sharedui.resources.program_edit_plan_updated
import com.emanuel5014.trainable.sharedui.resources.program_edit_plan_week
import com.emanuel5014.trainable.sharedui.resources.program_edit_scope_message
import com.emanuel5014.trainable.sharedui.resources.program_edit_scope_plan
import com.emanuel5014.trainable.sharedui.resources.program_edit_scope_plan_all
import com.emanuel5014.trainable.sharedui.resources.program_edit_scope_plan_week
import com.emanuel5014.trainable.sharedui.resources.program_edit_scope_title
import com.emanuel5014.trainable.sharedui.resources.program_edit_scope_workout
import com.emanuel5014.trainable.sharedui.resources.program_edit_scope_workout_desc
import com.emanuel5014.trainable.sharedui.resources.scope_short_plan
import com.emanuel5014.trainable.sharedui.resources.scope_short_workout
import com.emanuel5014.trainable.ui.redesign.DecimalStrip
import com.emanuel5014.trainable.ui.redesign.FieldLabel
import com.emanuel5014.trainable.ui.redesign.RedesignChip
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignDialog
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.RedesignSheet
import com.emanuel5014.trainable.ui.redesign.RedesignSwitch
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.SheetRowSeparator
import com.emanuel5014.trainable.ui.redesign.SheetRows
import com.emanuel5014.trainable.ui.redesign.SheetTitle
import com.emanuel5014.trainable.ui.redesign.SmallBadge
import com.emanuel5014.trainable.ui.redesign.redesignPress
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.util.fillPlaceholders
import com.emanuel5014.trainable.ui.util.formatShortTime
import kotlin.math.abs
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.datetime.number
import org.jetbrains.compose.resources.stringResource

/** The pill an exercise wears once its prescription was changed during the workout. */
@Composable
fun ProgramEditPill(edit: SessionPrescriptionEditEntity, modifier: Modifier = Modifier) {
    val updatedPlan = edit.editScope == ProgramEditScope.PLAN
    SmallBadge(
        stringResource(if (updatedPlan) Res.string.program_edit_pill_plan else Res.string.program_edit_pill_workout),
        rememberRedesignColors(), modifier, strong = true
    )
}

/** The line under the weight and reps of a set with a %1RM: how much it asks for, and the way into the load editor. */
@Composable
fun LoadPercentChip(percentText: String, onClick: () -> Unit, modifier: Modifier = Modifier) =
    HubChip(stringResource(Res.string.change_percent_button, percentText), Icons.Rounded.Tune, rememberRedesignColors(), modifier, onClick = onClick)

/**
 * Asked once the prescription of an exercise was changed in a workout: replace the week of the routine, or keep the
 * change as a variation of this workout only (the routine stays as it is).
 */
@Composable
fun ProgramEditScopeDialog(
    exerciseName: String,
    week: Int?,
    onChoose: (ProgramEditScope) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = rememberRedesignColors()
    RedesignDialog(
        title = stringResource(Res.string.program_edit_scope_title), colors = colors, onDismiss = onDismiss,
        text = stringResource(Res.string.program_edit_scope_message, exerciseName),
        body = {
            SheetRows(colors) {
                ScopeOption(
                    Icons.Rounded.EditNote, stringResource(Res.string.program_edit_scope_plan),
                    if (week != null) stringResource(Res.string.program_edit_scope_plan_week, week) else stringResource(Res.string.program_edit_scope_plan_all),
                    main = true, colors
                ) { onChoose(ProgramEditScope.PLAN) }
                SheetRowSeparator(colors, inset = 64.dp)
                ScopeOption(
                    Icons.Rounded.FitnessCenter, stringResource(Res.string.program_edit_scope_workout), stringResource(Res.string.program_edit_scope_workout_desc),
                    main = false, colors
                ) { onChoose(ProgramEditScope.WORKOUT) }
            }
        }
    ) { SheetButton(stringResource(Res.string.cancel), colors, Modifier.fillMaxWidth(), height = 48.dp, onClick = onDismiss) }
}

@Composable
private fun ScopeOption(icon: ImageVector, title: String, description: String, main: Boolean, colors: RedesignColors, onClick: () -> Unit) = Row(
    Modifier.fillMaxWidth().redesignPress(role = Role.Button, onClick = onClick).padding(12.dp),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalAlignment = Alignment.CenterVertically
) {
    Box(Modifier.size(40.dp).background(if (main) colors.action else colors.track, CircleShape), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = if (main) colors.onAction else colors.on, modifier = Modifier.size(20.dp))
    }
    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold, color = colors.on)
        Text(description, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium, color = colors.onVariant)
    }
}

/**
 * Quick editor of the percentage of the load of the blocks still to do, opened from the workout. The new percentage is
 * the one of the block the active set belongs to; the same number of points can move every block still to do.
 */
@Composable
fun LoadPercentSheet(
    exerciseName: String,
    blocks: List<PrescriptionBlock>,
    activeBlockIndex: Int?,
    blocksToDo: List<Int>,
    setsToDoByBlock: Map<Int, Int>,
    oneRepMaxKg: Float?,
    weightUnit: String,
    roundingIncrement: Float,
    programWeek: Int?,
    canUpdatePlan: Boolean,
    onApply: (blockIndices: Set<Int>, delta: Float, scope: ProgramEditScope) -> Unit,
    onDismiss: () -> Unit
) {
    val focusBlock = activeBlockIndex?.takeIf { it in blocksToDo } ?: blocksToDo.firstOrNull() ?: return
    val original = blocks.getOrNull(focusBlock)?.intensityValue ?: return
    var target by remember { mutableStateOf(original) }
    var shiftAll by remember { mutableStateOf(false) }
    var toPlan by remember { mutableStateOf(false) }

    val delta = LoadShift.clamp(target) - original
    val affected = if (shiftAll) blocksToDo.toSet() else setOf(focusBlock)
    val labels = rememberPrescriptionLabels(weightUnit)

    val colors = rememberRedesignColors()
    val max = oneRepMaxKg?.takeIf { it > 0f }
    fun signed(points: Float) = (if (points < 0) "−" else "+") + PrescriptionFormatter.number(kotlin.math.abs(points))

    RedesignSheet(
        colors = colors,
        onDismiss = onDismiss,
        header = { SheetTitle(stringResource(Res.string.load_sheet_title), exerciseName, colors) },
        footer = { close ->
            SheetButton(stringResource(Res.string.cancel), colors, Modifier.weight(1f), height = 56.dp, onClick = close)
            SheetButton(stringResource(Res.string.apply), colors, Modifier.weight(1f), main = true, enabled = delta != 0f) {
                onApply(affected, delta, if (toPlan && canUpdatePlan) ProgramEditScope.PLAN else ProgramEditScope.WORKOUT)
            }
        },
        spacing = 8.dp
    ) {
        Text(
            stringResource(Res.string.load_sheet_subtitle), fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium, color = colors.onVariant,
            modifier = Modifier.padding(horizontal = 8.dp)
        )
        // The percentage and, right under it, the bar it makes
        SheetRows(colors) {
            DecimalStrip(
                stringResource(Res.string.load_new_percent), target, LoadShift.MIN_PERCENT..LoadShift.MAX_PERCENT, LoadShift.STEP_PERCENT, colors, unit = "%"
            ) { target = it }
            Row(Modifier.padding(horizontal = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(-5f, -2.5f, 2.5f, 5f).forEach { step ->
                    RedesignChip(signed(step), kotlin.math.abs(delta - step) < 0.001f, colors, Modifier.weight(1f)) { target = LoadShift.clamp(original + step) }
                }
            }
            Text(
                text = if (max != null) stringResource(
                    Res.string.load_weight_result,
                    labels.weight(LoadCalculator.weightForPercent(max, LoadShift.clamp(target), weightUnit, roundingIncrement)),
                    stringResource(Res.string.one_rep_max_value, labels.weight(max))
                ) else stringResource(Res.string.load_one_rep_max_missing),
                fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold, color = if (max != null) colors.on else MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 14.dp)
            )
        }

        if (blocksToDo.size > 1) {
            FieldLabel(stringResource(Res.string.load_apply_to), colors)
            SheetRows(colors) {
                ChoiceRow(
                    !shiftAll, stringResource(Res.string.load_apply_block),
                    stringResource(Res.string.load_apply_block_desc, focusBlock + 1, setsToDoByBlock[focusBlock] ?: 0), colors
                ) { shiftAll = false }
                SheetRowSeparator(colors, inset = 52.dp)
                ChoiceRow(shiftAll, stringResource(Res.string.load_apply_all), stringResource(Res.string.load_apply_all_desc, signed(delta)), colors) { shiftAll = true }
            }
        }

        // What will change, block by block
        AnimatedVisibility(
            delta != 0f, enter = fadeIn(tween(RedesignMotion.OPEN)) + expandVertically(tween(RedesignMotion.OPEN, easing = RedesignMotion.Smooth)),
            exit = fadeOut(tween(RedesignMotion.CLOSE)) + shrinkVertically(tween(RedesignMotion.CLOSE, easing = RedesignMotion.Smooth))
        ) {
            SheetRows(colors) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    affected.sorted().forEach { index ->
                        val from = blocks.getOrNull(index)?.intensityValue ?: return@forEach
                        val to = LoadShift.clamp(from + delta)
                        val weights = max?.let {
                            " (" + labels.weight(LoadCalculator.weightForPercent(it, from, weightUnit, roundingIncrement)) +
                                " → " + labels.weight(LoadCalculator.weightForPercent(it, to, weightUnit, roundingIncrement)) + ")"
                        }.orEmpty()
                        Text(
                            stringResource(
                                Res.string.load_preview_line, index + 1, PrescriptionFormatter.number(from) + "%", PrescriptionFormatter.number(to) + "%"
                            ) + weights,
                            fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on
                        )
                    }
                    Text(
                        stringResource(Res.string.load_done_stay), fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium, color = colors.onVariant
                    )
                }
            }
        }

        if (canUpdatePlan) {
            FieldLabel(stringResource(Res.string.load_save_where), colors)
            SheetRows(colors) {
                RedesignSwitch(
                    options = listOf(false to stringResource(Res.string.scope_short_workout), true to stringResource(Res.string.scope_short_plan)),
                    selected = toPlan, onSelect = { toPlan = it }, colors = colors, modifier = Modifier.padding(6.dp)
                )
                Text(
                    text = when {
                        !toPlan -> stringResource(Res.string.program_edit_scope_workout_desc)
                        programWeek != null -> stringResource(Res.string.program_edit_scope_plan_week, programWeek)
                        else -> stringResource(Res.string.program_edit_scope_plan_all)
                    },
                    fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium, color = colors.onVariant,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 12.dp)
                )
            }
        }
    }
}

/** One of two choices; the disc on the left fills with the chosen one. */
@Composable
private fun ChoiceRow(selected: Boolean, title: String, description: String, colors: RedesignColors, onClick: () -> Unit) = Row(
    modifier = Modifier.fillMaxWidth().selectable(selected, role = Role.RadioButton, onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalAlignment = Alignment.CenterVertically
) {
    val fill by animateFloatAsState(if (selected) 1f else 0f, tween(RedesignMotion.OPEN, easing = RedesignMotion.Smooth), label = "choice")
    Box(Modifier.size(24.dp).border(2.dp, if (selected) colors.pick else colors.onVariant, CircleShape), contentAlignment = Alignment.Center) {
        Box(Modifier.size(12.dp).graphicsLayer { scaleX = fill; scaleY = fill }.background(colors.pick, CircleShape))
    }
    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on)
        Text(description, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium, color = colors.onVariant)
    }
}

/**
 * Everything that changed in the prescription of an exercise during its workout, oldest first: what it was, what it
 * became and whether the routine was updated as well.
 */
@Composable
fun ProgramEditHistoryDialog(
    exerciseName: String,
    edits: List<SessionPrescriptionEditEntity>,
    weightUnit: String,
    onDismiss: () -> Unit
) {
    val labels = rememberPrescriptionLabels(weightUnit)
    val changedLine = stringResource(Res.string.load_preview_line)
    val addedLine = stringResource(Res.string.program_edit_block_added)
    val removedLine = stringResource(Res.string.program_edit_block_removed)
    fun summary(blocks: List<PrescriptionBlock>) = if (blocks.isEmpty()) "-" else PrescriptionFormatter.summary(blocks, labels)
    fun text(block: PrescriptionBlock) = PrescriptionFormatter.summary(listOf(block), labels)
    // As programChangeLines in the app (also used by the report and the web page), from the shared strings
    fun changeLines(before: List<PrescriptionBlock>, after: List<PrescriptionBlock>) = ProgramDiff.changes(before, after).map { change ->
        when (change.kind) {
            BlockChange.Kind.CHANGED -> fillPlaceholders(changedLine, change.blockNumber, text(change.before!!), text(change.after!!))
            BlockChange.Kind.ADDED -> fillPlaceholders(addedLine, change.blockNumber, text(change.after!!))
            BlockChange.Kind.REMOVED -> fillPlaceholders(removedLine, change.blockNumber, text(change.before!!))
        }
    }
    val colors = rememberRedesignColors()
    RedesignDialog(
        title = stringResource(Res.string.program_edit_history_title), colors = colors, onDismiss = onDismiss, text = exerciseName,
        body = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            edits.forEach { edit ->
                Column(
                    Modifier.fillMaxWidth().background(colors.rowBackground, RoundedCornerShape(24.dp)).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SmallBadge(
                            stringResource(if (edit.editKind == ProgramEditKind.LOAD) Res.string.program_edit_kind_load else Res.string.program_edit_kind_program),
                            colors, strong = true
                        )
                        SmallBadge(
                            if (edit.editScope == ProgramEditScope.PLAN) {
                                edit.programWeek?.let { stringResource(Res.string.program_edit_plan_week, it) } ?: stringResource(Res.string.program_edit_plan_updated)
                            } else stringResource(Res.string.program_edit_scope_workout),
                            colors, quiet = true
                        )
                    }
                    Text(formatShortTime(edit.createdAt), fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, color = colors.onVariant)
                    val lines = changeLines(edit.before, edit.after)
                    if (lines.isEmpty()) EditLine(stringResource(Res.string.program_edit_after), summary(edit.after), colors)
                    else {
                        lines.forEach { Text(it, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on) }
                        // The whole program is worth showing once its shape changed, not for a moved percentage
                        if (edit.before.size != edit.after.size) EditLine(stringResource(Res.string.program_edit_full_program), summary(edit.after), colors)
                    }
                }
            }
        } }
    ) { SheetButton(stringResource(Res.string.close), colors, Modifier.fillMaxWidth(), main = true, onClick = onDismiss) }
}

@Composable
private fun EditLine(label: String, text: String, colors: RedesignColors) = Column(Modifier.padding(top = 2.dp)) {
    Text(label, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, color = colors.onVariant)
    Text(text, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on)
}
