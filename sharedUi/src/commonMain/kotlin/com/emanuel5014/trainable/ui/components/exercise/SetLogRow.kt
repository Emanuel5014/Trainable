package com.emanuel5014.trainable.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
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
import androidx.compose.material3.LocalTextStyle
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
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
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
import com.emanuel5014.trainable.sharedui.resources.set_timer_collapse
import com.emanuel5014.trainable.sharedui.resources.set_timer_expand
import com.emanuel5014.trainable.sharedui.resources.warmup_label
import com.emanuel5014.trainable.ui.components.motion.RollingText
import com.emanuel5014.trainable.ui.components.motion.WorkoutMotion
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignField
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.RedesignText
import com.emanuel5014.trainable.ui.redesign.SmallBadge
import com.emanuel5014.trainable.ui.redesign.openRing
import com.emanuel5014.trainable.ui.redesign.pressShrink
import com.emanuel5014.trainable.ui.redesign.redesignButton
import com.emanuel5014.trainable.ui.redesign.redesignClick
import com.emanuel5014.trainable.ui.redesign.redesignPress
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.redesign.rememberRedesignPress
import com.emanuel5014.trainable.ui.screens.onboarding.rememberReduceMotion
import org.jetbrains.compose.resources.stringResource

/**
 * Everything in the card runs along its corners: the capsule of the active set is [RowInset] inside the card, as round
 * as it is tall, and the number and the check are as far from its ends as from its top.
 */
private val RowInset = 6.dp
private val CapsuleRadius = 26.dp
private val RowRadius = CapsuleRadius + RowInset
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
    weightUnit: String = "kg",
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
    position: GroupPosition = GroupPosition(0, 1),
    /** The set above is done: the line that comes from it is too. */
    previousDone: Boolean = false,
    /** The set under this one stands out in its capsule, which needs no line over it. */
    nextLit: Boolean = false
) {
    val colors = rememberRedesignColors()
    val first = position.index == 0
    val last = position.index >= position.count - 1
    // Once done, the set gives its place to the next one: the capsule fades here and lights up there
    val lit by animateFloatAsState(if (isActive || isEditing) 1f else 0f, tween(RedesignMotion.PAGE, easing = RedesignMotion.Fade), label = "setLit")
    val lined by animateFloatAsState(if (isActive || isEditing || nextLit) 0f else 1f, tween(RedesignMotion.PAGE, easing = RedesignMotion.Fade), label = "setLine")
    val from by animateColorAsState(if (previousDone) colors.done else colors.track, tween(RedesignMotion.PAGE, easing = RedesignMotion.Fade), label = "lineAbove")
    val onward by animateColorAsState(if (isCompleted) colors.done else colors.track, tween(RedesignMotion.PAGE, easing = RedesignMotion.Fade), label = "lineBelow")
    val ink by animateColorAsState(if (isCompleted || isActive || isEditing) colors.on else colors.onVariant, tween(RedesignMotion.PAGE, easing = RedesignMotion.Fade), label = "setInk")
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
                .padding(top = if (first) RowInset else 0.dp, bottom = if (last) RowInset else 0.dp)
                .drawBehind {
                    // The line between the numbers, and the one between two sets that are both at rest
                    val x = (CircleStart + CircleSize / 2).toPx()
                    val circleTop = (RowHeight - CircleSize).toPx() / 2
                    if (!first) drawLine(from, Offset(x, 0f), Offset(x, circleTop), 2.dp.toPx())
                    // What opens across the whole row (its timer, the field of the note) is see-through: the line stops over it
                    val covered = noteOpen || (isExpanded && expandedContent != null)
                    if (!last && !covered) drawLine(onward, Offset(x, circleTop + CircleSize.toPx()), Offset(x, size.height), 2.dp.toPx())
                    if (!last && lined > 0f) drawLine(
                        colors.separator.copy(alpha = colors.separator.alpha * lined), Offset((TextStart - RowInset).toPx(), size.height),
                        Offset(size.width - RowInset.toPx(), size.height), 0.5.dp.toPx()
                    )
                }
                .pressShrink(press)
        ) {
            if (lit > 0f) Box(
                Modifier
                    .matchParentSize()
                    .padding(horizontal = RowInset)
                    .graphicsLayer { alpha = lit }
                    .background(colors.accent.copy(alpha = 0.15f), RoundedCornerShape(CapsuleRadius))
                    .border(1.dp, colors.accent.copy(alpha = 0.6f), RoundedCornerShape(CapsuleRadius))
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
                            if (isActive || isEditing) colors.action else if (isCompleted) colors.done else colors.track.compositeOver(colors.cardMid), tween(RedesignMotion.PAGE, easing = RedesignMotion.Fade), label = "setNumber"
                        ).value,
                        contentColor = if (isActive || isEditing) colors.onAction else if (isCompleted) colors.onDone else colors.onVariant,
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
                            SetValue(value, valueUnit, rolls = valueText == null && timeSeconds == null && !isTimeAndReps, ink, colors)
                            if (isWarmup) SmallBadge(stringResource(Res.string.warmup_label), colors)
                        }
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
                    SetCheck(setNumber, isCompleted, colors, onToggleComplete)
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

/** What the set asks or what was done: the numbers that change roll to the new ones. */
@Composable
private fun SetValue(value: String, unit: String, rolls: Boolean, ink: Color, colors: RedesignColors) {
    val style = LocalTextStyle.current.merge(TextStyle(fontSize = 19.sp, lineHeight = 23.sp, fontWeight = FontWeight.ExtraBold))
    // Plain text until it first changes: a long list has no need of so many counters
    var shown by remember { mutableStateOf(value) }
    var changed by remember { mutableStateOf(false) }
    if (rolls && value != shown) changed = true
    LaunchedEffect(value) { shown = value }
    val at = shown.indexOf(" $unit", ignoreCase = true)
    if (!changed || !rolls || at < 0) return Text(withSmallUnit(value, unit, colors), style = style, color = ink)
    val end = at + unit.length + 1
    Row(Modifier.clearAndSetSemantics { text = AnnotatedString(value) }) {
        RollingText(shown.substring(0, at), Modifier.alignByBaseline(), style, ink)
        Text(shown.substring(at, end), style = style.merge(TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold)), color = colors.onVariant, modifier = Modifier.alignByBaseline())
        RollingText(shown.substring(end), Modifier.alignByBaseline(), style, ink)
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

/** The circle at the right that checks and unchecks the set: a ring to do, filled with a check popping in once done. */
@Composable
private fun SetCheck(number: Int, isCompleted: Boolean, colors: RedesignColors, onClick: () -> Unit) {
    val (line, tint) = colors.openRing()
    val fade = tween<Color>(RedesignMotion.PAGE, easing = RedesignMotion.Fade)
    val fill by animateColorAsState(if (isCompleted) colors.action else tint, fade, label = "setCheckFill")
    val outline by animateColorAsState(if (isCompleted) line.copy(alpha = 0f) else line, fade, label = "setCheckOutline")
    val target = if (isCompleted) 1f else 0f
    val seen by animateFloatAsState(target, tween(RedesignMotion.PAGE, easing = RedesignMotion.Fade), label = "setCheckSeen")
    val still = rememberReduceMotion()
    val pop by animateFloatAsState(target, if (still) snap() else tween(RedesignMotion.PAGE, easing = RedesignMotion.bouncy(colors.material)), label = "setCheckPop")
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
            .redesignButton(CircleShape, fill, border = BorderStroke(1.dp, outline), role = Role.Checkbox, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (isCompleted || seen > 0f) Icon(
            Icons.Rounded.Check, contentDescription = null, tint = colors.onAction,
            modifier = Modifier.size(22.dp).graphicsLayer {
                alpha = seen
                scaleX = 0.6f + 0.4f * pop
                scaleY = scaleX
            }
        )
    }
}
