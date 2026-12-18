package com.emanuel5014.trainable.ui.components

import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.local.entity.SetLogKind
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.set_mark_done
import com.emanuel5014.trainable.sharedui.resources.set_mark_to_do
import com.emanuel5014.trainable.sharedui.resources.set_note_edit_cd
import com.emanuel5014.trainable.sharedui.resources.set_note_placeholder
import com.emanuel5014.trainable.sharedui.resources.set_state_next
import com.emanuel5014.trainable.sharedui.resources.set_state_now
import com.emanuel5014.trainable.sharedui.resources.set_state_running
import com.emanuel5014.trainable.sharedui.resources.set_timer_collapse
import com.emanuel5014.trainable.sharedui.resources.set_timer_expand
import com.emanuel5014.trainable.sharedui.resources.warmup_label
import com.emanuel5014.trainable.ui.components.motion.WorkoutMotion
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignField
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.RedesignText
import com.emanuel5014.trainable.ui.redesign.SmallBadge
import com.emanuel5014.trainable.ui.redesign.pressShrink
import com.emanuel5014.trainable.ui.redesign.redesignButton
import com.emanuel5014.trainable.ui.redesign.redesignClick
import com.emanuel5014.trainable.ui.redesign.redesignPress
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.redesign.rememberRedesignPress
import com.emanuel5014.trainable.ui.screens.onboarding.rememberReduceMotion
import com.emanuel5014.trainable.ui.util.uppercaseUi
import org.jetbrains.compose.resources.stringResource

/** What the set to do now is waiting for; null leaves it unmarked. */
enum class SetMoment { NOW, NEXT, RUNNING }

private val RowRadius = 28.dp
private val CircleSize = 36.dp
/** From the edge of the card to the numbers, and to the text beside them. */
private val CircleStart = 14.dp
private val TextStart = 62.dp
private val RowHeight = 52.dp

/**
 * One set in the card of its block: its number, on the line that joins them all, what it asks or what was done, and
 * the round check at the right. The set to do now stands out in a capsule of its own.
 */
@Composable
fun SetLogRow(
    setNumber: Int,
    weight: Float,
    reps: Int,
    note: String?,
    isWarmup: Boolean,
    isCompleted: Boolean,
    onToggleComplete: () -> Unit,
    onNoteChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    onEditValues: (() -> Unit)? = null,
    /** Opens a set that is not the active one for editing, done or still to do. Without it a tap on the row checks it. */
    onEdit: (() -> Unit)? = null,
    /** This set is the one being edited. */
    isEditing: Boolean = false,
    isActive: Boolean = false,
    /** The word beside the active set. */
    moment: SetMoment? = null,
    weightUnit: String = "kg",
    /** Under the value: last time's, or the goal that was missed. */
    detail: String? = null,
    previousNote: String? = null,
    timeSeconds: Int? = null,
    isExpanded: Boolean = false,
    onToggleExpanded: (() -> Unit)? = null,
    expandedContent: (@Composable () -> Unit)? = null,
    /** Replaces the reps number while the set is pending (e.g. "MAX" for AMRAP). */
    repsLabel: String? = null,
    /** Highlighted prescription badge, e.g. "75%". */
    intensityBadge: String? = null,
    /** Secondary badges: techniques, RPE, EXTRA. */
    badges: List<String> = emptyList(),
    /** A Time & Reps set: written "45s · 20 reps", without a weight. */
    isTimeAndReps: Boolean = false,
    /** The value as written, in place of weight and reps (a cardio set), and the unit it ends with. */
    valueText: String? = null,
    valueUnit: String = weightUnit,
    /** Where the set stands in the card of its block. */
    position: GroupPosition = GroupPosition(0, 1)
) {
    val colors = rememberRedesignColors()
    val first = position.index == 0
    val last = position.index >= position.count - 1
    // Once done, the set gives its place to the next one: the capsule fades here and lights up there
    val lit by animateFloatAsState(if (isActive || isEditing) 1f else 0f, tween(RedesignMotion.PAGE), label = "setLit")
    val ink by animateColorAsState(if (isCompleted || isActive || isEditing) colors.on else colors.onVariant, tween(RedesignMotion.PAGE), label = "setInk")
    var noteOpen by remember { mutableStateOf(false) }
    val top = if (first) RowRadius else 0.dp
    val bottom = if (last) RowRadius else 0.dp
    val press = rememberRedesignPress()
    RedesignText {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .testTag("set_row")
                .clip(RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom))
                .background(colors.cardMid)
                .redesignClick(press, onLongClick = onLongClick) {
                    when {
                        isActive && onEditValues != null -> onEditValues()
                        onEdit != null -> onEdit()
                        else -> onToggleComplete()
                    }
                }
                .drawBehind {
                    // The line between the numbers, and the one between two sets that are both at rest
                    val x = (CircleStart + CircleSize / 2).toPx()
                    val circleTop = (RowHeight - CircleSize).toPx() / 2
                    if (!first) drawLine(colors.separator, Offset(x, 0f), Offset(x, circleTop), 2.dp.toPx())
                    if (!last) drawLine(colors.separator, Offset(x, circleTop + CircleSize.toPx()), Offset(x, size.height), 2.dp.toPx())
                    if (!last && lit < 1f) drawLine(
                        colors.separator.copy(alpha = colors.separator.alpha * (1f - lit)), Offset(TextStart.toPx(), size.height),
                        Offset(size.width - 12.dp.toPx(), size.height), 0.5.dp.toPx()
                    )
                }
                .pressShrink(press)
        ) {
            if (lit > 0f) Box(
                Modifier
                    .matchParentSize()
                    .padding(horizontal = 6.dp, vertical = 2.dp)
                    .graphicsLayer { alpha = lit }
                    .background(colors.cardHigh, RoundedCornerShape(26.dp))
                    .border(1.dp, colors.accent.copy(alpha = 0.7f), RoundedCornerShape(26.dp))
            )
            Column(Modifier.fillMaxWidth().animateContentSize(WorkoutMotion.spatial())) {
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = RowHeight).padding(start = CircleStart, end = 10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    SetNumberBadge(
                        number = setNumber,
                        shape = if (isActive) BadgeShape.Active else if (isCompleted) BadgeShape.Done else BadgeShape.Pending,
                        containerColor = animateColorAsState(
                            if (isActive) colors.pick else colors.track.compositeOver(colors.cardMid), tween(RedesignMotion.PAGE), label = "setNumber"
                        ).value,
                        contentColor = if (isActive) colors.onPick else if (isCompleted) colors.on else colors.onVariant,
                        modifier = Modifier.padding(top = (RowHeight - CircleSize) / 2)
                    )
                    Column(
                        modifier = Modifier.weight(1f).heightIn(min = RowHeight).padding(start = TextStart - CircleStart - CircleSize, top = 5.dp, bottom = 5.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            itemVerticalAlignment = Alignment.CenterVertically
                        ) {
                            val value = valueText ?: setValueText(
                                kind = when {
                                    isTimeAndReps -> SetLogKind.TIME_AND_REPS
                                    timeSeconds != null -> SetLogKind.TIME_AND_WEIGHT
                                    else -> SetLogKind.STRENGTH
                                },
                                weightKg = weight,
                                reps = reps,
                                seconds = timeSeconds,
                                weightUnit = weightUnit,
                                repsText = repsLabel?.takeIf { !isCompleted }
                            )
                            Text(withSmallUnit(value, valueUnit, colors), fontSize = 19.sp, lineHeight = 23.sp, fontWeight = FontWeight.ExtraBold, color = ink)
                            if (isWarmup) SmallBadge(stringResource(Res.string.warmup_label), colors)
                            if (moment != null && isActive) SmallBadge(
                                stringResource(
                                    when (moment) {
                                        SetMoment.NOW -> Res.string.set_state_now
                                        SetMoment.NEXT -> Res.string.set_state_next
                                        SetMoment.RUNNING -> Res.string.set_state_running
                                    }
                                ).let { if (colors.material) it else it.uppercaseUi() },
                                colors
                            )
                        }
                        if (detail != null) Text(detail, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, color = colors.onVariant)
                    }
                    if (onToggleExpanded != null) RowIcon(
                        if (isExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                        stringResource(if (isExpanded) Res.string.set_timer_collapse else Res.string.set_timer_expand), colors.onVariant, onToggleExpanded
                    )
                    val hasNote = !note.isNullOrBlank()
                    RowIcon(
                        if (hasNote) Icons.AutoMirrored.Rounded.Notes else Icons.Rounded.EditNote, stringResource(Res.string.set_note_edit_cd),
                        if (hasNote) colors.on else colors.onVariant.copy(alpha = if (previousNote.isNullOrBlank() || isCompleted) 0.7f else 0.4f)
                    ) { noteOpen = !noteOpen }
                    SetCheck(setNumber, isCompleted, isActive, colors, onToggleComplete)
                }

                // What the set asks on top of its weight and reps, under the whole row
                if (intensityBadge != null || badges.isNotEmpty()) FlowRow(
                    modifier = Modifier.padding(start = TextStart, end = 16.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    intensityBadge?.let { SmallBadge(it, colors, strong = true) }
                    badges.forEach { SmallBadge(it, colors) }
                }

                if (isExpanded && expandedContent != null) Box(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 12.dp)) { expandedContent() }

                SetNote(note, previousNote.takeIf { !isCompleted }, noteOpen, { noteOpen = true }, onNoteChange, colors)
            }
        }
    }
}

/** "72,5 kg × 8" with its unit small and quiet, so the numbers read first. */
internal fun withSmallUnit(value: String, unit: String, colors: RedesignColors): AnnotatedString = buildAnnotatedString {
    append(value)
    val at = value.indexOf(" $unit", ignoreCase = true)
    if (at >= 0) addStyle(SpanStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colors.onVariant), at, at + unit.length + 1)
}

@Composable
private fun RowIcon(icon: ImageVector, description: String, tint: Color, onClick: () -> Unit) = Box(
    Modifier.size(width = 36.dp, height = RowHeight).redesignPress(role = Role.Button, onClick = onClick), contentAlignment = Alignment.Center
) { Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(20.dp)) }

/** The note of the set; while it has none, the one of last time is a faint hint that a tap copies. */
@Composable
private fun SetNote(note: String?, previousNote: String?, open: Boolean, onOpen: () -> Unit, onChange: (String) -> Unit, colors: RedesignColors) {
    val hint = previousNote?.takeIf { note.isNullOrBlank() && it.isNotBlank() }
    if (!open && note.isNullOrBlank() && hint == null) return
    Box(Modifier.fillMaxWidth().padding(start = if (open) 14.dp else TextStart, end = 14.dp, bottom = 12.dp)) {
        when {
            open -> RedesignField(note.orEmpty(), onChange, stringResource(Res.string.set_note_edit_cd), colors, placeholder = stringResource(Res.string.set_note_placeholder), singleLine = false, labelInside = true)
            !note.isNullOrBlank() -> Text(
                note, fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium, color = colors.on,
                modifier = Modifier.fillMaxWidth().redesignPress(role = Role.Button, onClick = onOpen)
            )
            hint != null -> Text(
                hint, fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium, color = colors.onVariant.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth().redesignPress(role = Role.Button) {
                    onChange(hint)
                    onOpen()
                }
            )
        }
    }
}

/** The circle at the right that checks and unchecks the set: an outline to do, filled with a check popping in once done. */
@Composable
private fun SetCheck(number: Int, isCompleted: Boolean, isActive: Boolean, colors: RedesignColors, onClick: () -> Unit) {
    val fill by animateColorAsState(if (isCompleted) colors.done else colors.done.copy(alpha = 0f), tween(RedesignMotion.OPEN), label = "setCheckFill")
    val outline by animateColorAsState(
        if (isCompleted) Color.Transparent else colors.onVariant.copy(alpha = if (isActive) 1f else 0.5f), tween(RedesignMotion.OPEN), label = "setCheckOutline"
    )
    // The check pops in when the set is logged, not when a done set first appears
    val pop = remember { Animatable(1f) }
    var fresh by remember { mutableStateOf(true) }
    val still = rememberReduceMotion()
    LaunchedEffect(isCompleted) {
        if (isCompleted && !fresh && !still) {
            pop.snapTo(0.6f)
            pop.animateTo(1f, WorkoutMotion.spatial())
        }
        fresh = false
    }
    val description = stringResource(if (isCompleted) Res.string.set_mark_to_do else Res.string.set_mark_done, number)
    Box(
        modifier = Modifier
            .padding(start = 2.dp, top = (RowHeight - 44.dp) / 2)
            .size(44.dp)
            .testTag("set_check")
            .semantics {
                contentDescription = description
                toggleableState = ToggleableState(isCompleted)
            }
            .redesignButton(CircleShape, fill, border = BorderStroke(1.5.dp, outline), role = Role.Checkbox, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (isCompleted) Icon(
            Icons.Rounded.Check, contentDescription = null, tint = colors.onDone,
            modifier = Modifier.size(22.dp).graphicsLayer {
                scaleX = pop.value
                scaleY = pop.value
            }
        )
    }
}
