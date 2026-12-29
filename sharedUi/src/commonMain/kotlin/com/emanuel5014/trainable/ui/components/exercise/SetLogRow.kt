package com.emanuel5014.trainable.ui.components

import kotlin.math.roundToInt
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.animation.core.Animatable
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
import com.emanuel5014.trainable.sharedui.resources.set_number
import com.emanuel5014.trainable.sharedui.resources.set_timer_collapse
import com.emanuel5014.trainable.sharedui.resources.set_timer_expand
import com.emanuel5014.trainable.sharedui.resources.warmup_label
import com.emanuel5014.trainable.ui.components.motion.RollingText
import com.emanuel5014.trainable.ui.components.motion.WorkoutMotion
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.NoteText
import com.emanuel5014.trainable.ui.redesign.NoteWindow
import com.emanuel5014.trainable.ui.redesign.PillOrigin
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.RedesignText
import com.emanuel5014.trainable.ui.redesign.SmallBadge
import com.emanuel5014.trainable.ui.redesign.openRing
import com.emanuel5014.trainable.ui.redesign.pillOrigin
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
internal val SetCardRadius = CapsuleRadius + RowInset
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
    nextLit: Boolean = false,
    /** Whoever lists the sets draws the body of their card, whole, behind them: frosting each row would show where they meet. */
    onCard: Boolean = false,
    /** "Compare reps": the reps the set did not start from, beside its own in another colour, and what they are for a screen reader. */
    comparedReps: Int? = null,
    comparedRepsLabel: String? = null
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
    val noteOrigin = remember { PillOrigin() }
    val top = if (first) SetCardRadius else 0.dp
    val bottom = if (last) SetCardRadius else 0.dp
    // The number and the check stand in the middle of the set, however tall it is, and follow it as it grows
    var tall by remember { mutableIntStateOf(0) }
    val middle = remember { Animatable(0f) }
    LaunchedEffect(tall) {
        if (middle.value == 0f) middle.snapTo(tall / 2f) else middle.animateTo(tall / 2f, WorkoutMotion.spatial())
    }
    val centred = Modifier.offset { IntOffset(0, if (middle.value == 0f) 0 else (middle.value - tall / 2f).roundToInt()) }
    val press = rememberRedesignPress()
    RedesignText {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .testTag("set_row")
                .clip(RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom))
                .then(if (onCard) Modifier else Modifier.background(colors.cardMid))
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
                    val circleTop = (if (middle.value == 0f) RowHeight.toPx() / 2 else middle.value) - CircleSize.toPx() / 2
                    if (!first) drawLine(from, Offset(x, 0f), Offset(x, circleTop), 2.dp.toPx())
                    // The timer that opens across the whole row is see-through: the line stops over it
                    val covered = isExpanded && expandedContent != null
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
                    modifier = Modifier.fillMaxWidth().onSizeChanged { tall = it.height }.heightIn(min = RowHeight).padding(start = CircleStart, end = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SetNumberBadge(
                        number = setNumber,
                        shape = if (isActive) BadgeShape.Active else if (isCompleted) BadgeShape.Done else BadgeShape.Pending,
                        containerColor = animateColorAsState(
                            if (isActive || isEditing) colors.action else if (isCompleted) colors.done else colors.track.compositeOver(colors.cardMid), tween(RedesignMotion.PAGE, easing = RedesignMotion.Fade), label = "setNumber"
                        ).value,
                        contentColor = if (isActive || isEditing) colors.onAction else if (isCompleted) colors.onDone else colors.onVariant,
                        modifier = centred
                    )
                    Column(Modifier.weight(1f).padding(start = TextStart - CircleStart - CircleSize)) {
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
                        Row(Modifier.fillMaxWidth().heightIn(min = RowHeight), verticalAlignment = Alignment.CenterVertically) {
                            FlowRow(
                                modifier = Modifier.weight(1f).padding(vertical = 5.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                itemVerticalAlignment = Alignment.CenterVertically
                            ) {
                                if (comparedReps == null) SetValue(value, valueUnit, rolls = valueText == null && timeSeconds == null && !isTimeAndReps, ink, colors)
                                else Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                    SetValue(value, valueUnit, rolls = valueText == null && timeSeconds == null && !isTimeAndReps, ink, colors, Modifier.alignByBaseline())
                                    OtherReps(comparedReps, comparedRepsLabel, colors, Modifier.alignByBaseline())
                                }
                                if (isWarmup) SmallBadge(stringResource(Res.string.warmup_label), colors)
                            }
                            if (onToggleExpanded != null) RowIcon(
                                if (isExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                stringResource(if (isExpanded) Res.string.set_timer_collapse else Res.string.set_timer_expand), colors.onVariant, onToggleExpanded
                            )
                            val hasNote = !note.isNullOrBlank()
                            val noteIcon = if (hasNote) Icons.AutoMirrored.Rounded.Notes else Icons.Rounded.EditNote
                            val noteInk = if (hasNote) colors.on else colors.onVariant.copy(alpha = if (previousNote.isNullOrBlank() || isCompleted) 0.7f else 0.4f)
                            RowIcon(noteIcon, stringResource(Res.string.set_note_edit_cd), noteInk, noteOrigin::start, Modifier.pillOrigin(noteOrigin))
                            NoteWindow(
                                noteOrigin, note.orEmpty(), onNoteChange, stringResource(Res.string.set_note_edit_cd),
                                stringResource(Res.string.set_number, setNumber) + " · " + value, colors, previousNote.takeIf { !isCompleted }
                            ) { Icon(noteIcon, contentDescription = null, tint = noteInk, modifier = Modifier.size(20.dp)) }
                        }
                        // What the set asks on top of its weight and reps
                        if (intensityBadge != null || badges.isNotEmpty()) FlowRow(
                            modifier = Modifier.padding(end = 6.dp, bottom = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            intensityBadge?.let { SmallBadge(it, colors, strong = true) }
                            badges.forEach { SmallBadge(it, colors) }
                        }
                        SetNote(note, previousNote.takeIf { !isCompleted }, noteOrigin::start, onNoteChange, colors)
                    }
                    SetCheck(setNumber, isCompleted, colors, centred, onToggleComplete)
                }

                if (isExpanded && expandedContent != null) Box(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 12.dp)) { expandedContent() }
            }
        }
    }
}

/** What the set asks or what was done: the numbers that change roll to the new ones. */
@Composable
private fun SetValue(value: String, unit: String, rolls: Boolean, ink: Color, colors: RedesignColors, modifier: Modifier = Modifier) {
    val style = LocalTextStyle.current.merge(TextStyle(fontSize = 19.sp, lineHeight = 23.sp, fontWeight = FontWeight.ExtraBold))
    // Plain text until it first changes: a long list has no need of so many counters
    var shown by remember { mutableStateOf(value) }
    var changed by remember { mutableStateOf(false) }
    if (rolls && value != shown) changed = true
    LaunchedEffect(value) { shown = value }
    val at = shown.indexOf(" $unit", ignoreCase = true)
    if (!changed || !rolls || at < 0) return Text(withSmallUnit(value, unit, colors), modifier, style = style, color = ink)
    val end = at + unit.length + 1
    Row(modifier.clearAndSetSemantics { text = AnnotatedString(value) }) {
        RollingText(shown.substring(0, at), Modifier.alignByBaseline(), style, ink)
        Text(shown.substring(at, end), style = style.merge(TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold)), color = colors.onVariant, modifier = Modifier.alignByBaseline())
        RollingText(shown.substring(end), Modifier.alignByBaseline(), style, ink)
    }
}

/** The other reps of the set ("Compare reps"): a number in the accent colour, a little smaller than the set's own. */
@Composable
private fun OtherReps(reps: Int, label: String?, colors: RedesignColors, modifier: Modifier) = Text(
    reps.toString(),
    modifier = modifier.testTag("set_compared_reps").semantics { if (label != null) contentDescription = "$label: $reps" },
    style = LocalTextStyle.current.merge(TextStyle(fontSize = 16.sp, lineHeight = 23.sp, fontWeight = FontWeight.ExtraBold)),
    color = colors.accent
)

/** "72,5 kg × 8" with its unit small and quiet, so the numbers read first. */
internal fun withSmallUnit(value: String, unit: String, colors: RedesignColors): AnnotatedString = buildAnnotatedString {
    append(value)
    val at = value.indexOf(" $unit", ignoreCase = true)
    if (at >= 0) addStyle(SpanStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colors.onVariant), at, at + unit.length + 1)
}

@Composable
private fun RowIcon(icon: ImageVector, description: String, tint: Color, onClick: () -> Unit, modifier: Modifier = Modifier) = Box(
    Modifier.size(width = 36.dp, height = RowHeight).redesignPress(role = Role.Button, onClick = onClick), contentAlignment = Alignment.Center
) { Box(modifier.size(36.dp), contentAlignment = Alignment.Center) { Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(20.dp)) } }

/** The note of the set; while it has none, the one of last time is a faint hint that a tap copies. */
@Composable
private fun SetNote(note: String?, previousNote: String?, onOpen: () -> Unit, onChange: (String) -> Unit, colors: RedesignColors) {
    val written = note?.takeIf { it.isNotBlank() }
    val text = written ?: previousNote?.takeIf { it.isNotBlank() } ?: return
    NoteText(
        text, colors,
        Modifier.padding(end = 6.dp, bottom = 12.dp).redesignPress(role = Role.Button) {
            if (written == null) onChange(text)
            onOpen()
        },
        hint = written == null
    )
}

/** The circle at the right that checks and unchecks the set: a ring to do, filled with a check popping in once done. */
@Composable
private fun SetCheck(number: Int, isCompleted: Boolean, colors: RedesignColors, modifier: Modifier, onClick: () -> Unit) {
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
        modifier = modifier
            .padding(start = 2.dp)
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
