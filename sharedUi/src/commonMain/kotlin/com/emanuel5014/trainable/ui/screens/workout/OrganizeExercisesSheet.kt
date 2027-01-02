package com.emanuel5014.trainable.ui.screens.workout

import com.emanuel5014.trainable.ui.components.menu.rememberMenuKey
import com.emanuel5014.trainable.ui.components.menu.menuKey
import com.emanuel5014.trainable.ui.components.menu.MenuKey
import androidx.compose.foundation.layout.navigationBars
import com.emanuel5014.trainable.ui.redesign.sheet
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Lock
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
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.add_exercise
import com.emanuel5014.trainable.sharedui.resources.organize_exercises
import com.emanuel5014.trainable.sharedui.resources.organize_go_to
import com.emanuel5014.trainable.sharedui.resources.organize_hint
import com.emanuel5014.trainable.sharedui.resources.organize_link_next
import com.emanuel5014.trainable.sharedui.resources.organize_locked
import com.emanuel5014.trainable.sharedui.resources.organize_remove
import com.emanuel5014.trainable.sharedui.resources.organize_started
import com.emanuel5014.trainable.sharedui.resources.organize_to_do
import com.emanuel5014.trainable.sharedui.resources.organize_unlink
import com.emanuel5014.trainable.sharedui.resources.remove_exercise
import com.emanuel5014.trainable.sharedui.resources.remove_exercise_done_sets
import com.emanuel5014.trainable.sharedui.resources.remove_exercise_title
import com.emanuel5014.trainable.sharedui.resources.routine_exercises_count
import com.emanuel5014.trainable.sharedui.resources.routine_sets_count
import com.emanuel5014.trainable.sharedui.resources.superset
import com.emanuel5014.trainable.ui.components.formatWeight
import com.emanuel5014.trainable.ui.components.menu.ExpressiveMenu
import com.emanuel5014.trainable.ui.components.menu.ExpressiveMenuGap
import com.emanuel5014.trainable.ui.components.menu.ExpressiveMenuItem
import com.emanuel5014.trainable.ui.components.rememberLazyListReorderState
import com.emanuel5014.trainable.ui.components.reorderGestures
import com.emanuel5014.trainable.ui.components.reorderableItem
import com.emanuel5014.trainable.ui.redesign.PageEyebrow
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignConfirm
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.RedesignSheet
import com.emanuel5014.trainable.ui.redesign.SheetLabel
import com.emanuel5014.trainable.ui.redesign.SheetRoundButton
import com.emanuel5014.trainable.ui.redesign.SheetTitle
import com.emanuel5014.trainable.ui.redesign.SmallBadge
import com.emanuel5014.trainable.ui.redesign.redesignPress
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.screens.routines.RowPill
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** One exercise of the list: its place in the workout and whether it was started (then it cannot be moved). */
private class OrganizeRow(val index: Int, val exercise: WorkoutExerciseState) {
    val key: String = "ex-${exercise.exercise.id}-${exercise.executionOrder}"
    val started: Boolean get() = exercise.hasExecutionRank
}

/** Size of the number of a card; the line of a superset is centred on it, as in the routine. */
private val NumberSize = 36.dp
private val NumberStart = 14.dp
private val CardGap = 8.dp
private val CardShape = RoundedCornerShape(28.dp)

/**
 * "Organise exercises" of a workout (a quick one, or a routine with inline changes on), drawn like the exercise list of a routine. The started exercises sit on top
 * in the order they were done, in one card with a lock: they keep their place. The others are cards of their own (number,
 * ⋮⋮ handle, the numbers of a superset joined by a line) to drag into a new order, a superset moving as a block. A tap on an exercise opens its menu: go to it, make or leave a superset, take it out of the workout
 * (asking first when sets of it are done). Every change is saved at once; while a timer or a chain follows an exercise by
 * its place, only "go to" is offered and the sheet says why.
 */
@Composable
fun OrganizeExercisesSheet(
    state: WorkoutState,
    languageCode: String,
    onReorder: (List<Int>) -> Unit,
    onRemove: (Int) -> Unit,
    onLinkWithNext: (index: Int, linked: Boolean) -> Unit,
    onOpen: (Int) -> Unit,
    onAddExercise: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = rememberRedesignColors()
    val editable = state.canOrganizeExercises
    val all = state.exercises.mapIndexed { i, ex -> OrganizeRow(i, ex) }
    val started = all.filter { it.started }.sortedBy { it.exercise.executionOrder }
    val pending = all.filterNot { it.started }
    val shown = started + pending
    val listState = rememberLazyListState()
    var confirmRemove by remember { mutableStateOf<OrganizeRow?>(null) }

    val byKey = pending.associateBy { it.key }
    val reorder = rememberLazyListReorderState(
        lazyListState = listState,
        keys = { if (editable) pending.map { it.key } else emptyList() },
        groupOf = { key -> byKey[key]?.exercise?.supersetId },
        hapticEnabled = state.hapticEnabled,
        onCommit = { keys ->
            val moved = keys.mapNotNull { byKey[it as String] }
            onReorder(started.map { it.index } + moved.map { it.index })
        }
    )
    val pendingShown = reorder.ordered(pending) { it.key }

    // An exercise started out of turn is listed with the started ones: the workout takes the order shown, as it would
    // when reopened, so that "superset with the next one" joins the two exercises the list shows together
    LaunchedEffect(shown.map { it.index }, editable) {
        if (editable && shown.map { it.index } != state.exercises.indices.toList()) onReorder(shown.map { it.index })
    }

    fun askRemove(row: OrganizeRow) {
        if (row.exercise.setsDone() > 0) confirmRemove = row else onRemove(row.index)
    }

    /** The menu of an exercise: go to it; with changes allowed, its superset and taking it out. */
    @Composable
    fun RowMenu(row: OrganizeRow, open: Boolean, key: MenuKey, line: @Composable () -> Unit, onClose: () -> Unit) {
        val exercises = state.exercises
        val sid = row.exercise.supersetId
        val linkedPrev = sid != null && exercises.getOrNull(row.index - 1)?.supersetId == sid
        val linkedNext = sid != null && exercises.getOrNull(row.index + 1)?.supersetId == sid
        val hasNext = row.index < exercises.lastIndex
        val linkAction = editable && (linkedPrev || linkedNext || hasNext)
        val firstGroup = if (linkAction) 2 else 1
        ExpressiveMenu(expanded = open, onDismissRequest = onClose, width = 296.dp, key = key, keyContent = line) {
            ExpressiveMenuItem(
                text = stringResource(Res.string.organize_go_to),
                leadingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                onClick = {
                    onClose()
                    onOpen(row.index)
                }
            )
            if (linkAction) {
                val leave = linkedPrev || linkedNext
                ExpressiveMenuItem(
                    text = stringResource(if (leave) Res.string.organize_unlink else Res.string.organize_link_next),
                    leadingIcon = if (leave) Icons.Rounded.LinkOff else Icons.Rounded.Link,
                    onClick = {
                        onClose()
                        when {
                            // Out of the group on both sides (the middle of three or more)
                            linkedPrev && linkedNext -> {
                                onLinkWithNext(row.index - 1, false)
                                onLinkWithNext(row.index, false)
                            }
                            linkedNext -> onLinkWithNext(row.index, false)
                            linkedPrev -> onLinkWithNext(row.index - 1, false)
                            else -> onLinkWithNext(row.index, true)
                        }
                    }
                )
            }
            // In a routine only an exercise added during the workout can be taken out
            if (editable && state.canRemoveExercise(row.exercise)) {
                ExpressiveMenuGap()
                ExpressiveMenuItem(
                    text = stringResource(Res.string.organize_remove),
                    leadingIcon = Icons.Rounded.DeleteOutline,
                    destructive = true,
                    onClick = {
                        onClose()
                        askRemove(row)
                    }
                )
            }
        }
    }

    RedesignSheet(
        colors = colors,
        onDismiss = onDismiss,
        header = { SheetTitle(stringResource(Res.string.organize_exercises), colors) },
        scrolls = false
    ) {
        val navigation = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val totalSets = state.exercises.sumOf { it.setsTotal() }
        Column(Modifier.padding(horizontal = 28.dp).padding(bottom = 4.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SmallBadge(
                pluralStringResource(Res.plurals.routine_exercises_count, state.exercises.size, state.exercises.size) +
                    " · " + pluralStringResource(Res.plurals.routine_sets_count, totalSets, totalSets),
                colors
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (!editable) Icon(Icons.Rounded.Lock, contentDescription = null, tint = colors.on, modifier = Modifier.size(16.dp))
                Text(
                    stringResource(if (editable) Res.string.organize_hint else Res.string.organize_locked), fontSize = 14.sp, lineHeight = 19.sp,
                    fontWeight = if (editable) FontWeight.Medium else FontWeight.Bold, color = if (editable) colors.onVariant else colors.on
                )
            }
        }
        LazyColumn(state = listState, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).reorderGestures(reorder)) {
            if (started.isNotEmpty()) {
                item(key = "started-header") { SheetLabel(stringResource(Res.string.organize_started), colors, Modifier.padding(top = 12.dp, bottom = 8.dp)) }
                items(started, key = { it.key }) { row ->
                    val position = started.indexOf(row)
                    var menuOpen by remember { mutableStateOf(false) }
                    val key = rememberMenuKey()
                    @Composable
                    fun Line() = StartedRow(
                        row = row, number = position + 1, position = position, count = started.size, isCurrent = row.index == state.currentExerciseIndex,
                        weightUnit = state.weightUnit, languageCode = languageCode, colors = colors, onClick = { menuOpen = !menuOpen }
                    )
                    Box {
                        Box(Modifier.menuKey(key)) { Line() }
                        RowMenu(row, menuOpen, key, { Line() }) { menuOpen = false }
                    }
                }
            }
            if (pending.isNotEmpty()) item(key = "pending-header") {
                SheetLabel(stringResource(Res.string.organize_to_do), colors, Modifier.padding(top = 8.dp, bottom = 4.dp)) {
                    SheetRoundButton(Icons.Rounded.Add, stringResource(Res.string.add_exercise), colors, size = Redesign.TopControl, onClick = onAddExercise)
                }
            }
            items(pendingShown, key = { it.key }) { row ->
                val i = pendingShown.indexOf(row)
                val sid = row.exercise.supersetId
                val isStart = sid != null && pendingShown.getOrNull(i - 1)?.exercise?.supersetId != sid
                val isEnd = sid != null && pendingShown.getOrNull(i + 1)?.exercise?.supersetId != sid
                var menuOpen by remember { mutableStateOf(false) }
                Column(Modifier.then(reorderableItem(reorder, row.key, shape = CardShape, ghostInsetY = CardGap / 2))) {
                    JointGap(sid != null && !isStart && !reorder.isDragging, colors)
                    if (isStart) Row(
                        Modifier.padding(start = 10.dp, top = 4.dp, bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Link, contentDescription = null, tint = colors.accent, modifier = Modifier.size(14.dp))
                        PageEyebrow(stringResource(Res.string.superset), colors)
                    }
                    val key = rememberMenuKey()
                    @Composable
                    fun Line() = PendingCard(
                        row = row, number = started.size + i + 1, joinedAbove = sid != null && !isStart, joinedBelow = sid != null && !isEnd,
                        isDragging = reorder.isDragged(row.key), editable = editable, weightUnit = state.weightUnit, languageCode = languageCode,
                        colors = colors, onClick = { menuOpen = !menuOpen }
                    )
                    Box {
                        Box(Modifier.menuKey(key)) { Line() }
                        RowMenu(row, menuOpen, key, { Line() }) { menuOpen = false }
                    }
                    JointGap(sid != null && !isEnd && !reorder.isDragging, colors)
                }
            }
            item(key = "add") {
                Row(
                    modifier = Modifier
                        .padding(top = 8.dp, bottom = 16.dp + navigation)
                        .fillMaxWidth()
                        .clip(CardShape)
                        .redesignPress(role = Role.Button, onClick = onAddExercise)
                        .heightIn(min = 60.dp)
                        .padding(horizontal = NumberStart),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(NumberSize).background(colors.track, CircleShape), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.FitnessCenter, contentDescription = null, tint = colors.on, modifier = Modifier.size(18.dp))
                    }
                    Text(stringResource(Res.string.add_exercise), fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold, color = colors.on)
                }
            }
        }
    }

    confirmRemove?.let { row ->
        val done = row.exercise.setsDone()
        RedesignConfirm(
            title = stringResource(Res.string.remove_exercise_title, ExerciseTranslations.translate(row.exercise.exercise.nome, languageCode)),
            text = pluralStringResource(Res.plurals.remove_exercise_done_sets, done, done), confirmLabel = stringResource(Res.string.remove_exercise),
            colors = colors, onDismiss = { confirmRemove = null }, danger = true
        ) {
            confirmRemove = null
            onRemove(row.index)
        }
    }
}

/** What an exercise is about to do: its next set ("62.5 kg × 7", "45 s"), or the minutes of a cardio one. */
@Composable
private fun nextLoadText(exercise: WorkoutExerciseState, weightUnit: String): String {
    if (exercise.isCardio) {
        val minutes = (exercise.cardioDurataTargetSeconds ?: 0) / 60
        return if (minutes > 0) "$minutes min" else ""
    }
    val set = exercise.sets.firstOrNull { !it.isCompleted } ?: exercise.sets.lastOrNull() ?: return ""
    val seconds = set.timeSeconds
    return when {
        set.isTimeAndReps && seconds != null -> "$seconds s"
        seconds != null && set.weight > 0f -> "${formatWeight(set.weight, weightUnit)} × $seconds s"
        seconds != null -> "$seconds s"
        else -> "${formatWeight(set.weight, weightUnit)} × ${set.reps}"
    }
}

/** A started exercise: a row of one card, filled when it is the one on screen; a lock says it stays put. */
@Composable
private fun StartedRow(
    row: OrganizeRow,
    number: Int,
    position: Int,
    count: Int,
    isCurrent: Boolean,
    weightUnit: String,
    languageCode: String,
    colors: RedesignColors,
    onClick: () -> Unit
) {
    val exercise = row.exercise
    val done = exercise.setsDone()
    val total = exercise.setsTotal()
    val finished = total > 0 && done >= total
    val top = if (position == 0) 30.dp else 0.dp
    val bottom = if (position == count - 1) 30.dp else 0.dp
    Box(
        Modifier
            .clip(RoundedCornerShape(top, top, bottom, bottom))
            .background(colors.rowBackground)
            .padding(start = 4.dp, end = 4.dp, top = if (position == 0) 4.dp else 0.dp, bottom = if (position == count - 1) 4.dp else 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(if (isCurrent) colors.track else Color.Transparent)
                .redesignPress(role = Role.Button, onClick = onClick)
                .heightIn(min = 60.dp)
                .padding(start = NumberStart - 4.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            NumberDisc(number, colors, done = finished)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    ExerciseTranslations.translate(exercise.exercise.nome, languageCode), fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold,
                    color = colors.on, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                val load = nextLoadText(exercise, weightUnit)
                Text(
                    if (load.isEmpty()) "$done/$total" else "$done/$total · $load", fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold,
                    color = colors.onVariant
                )
            }
            Icon(Icons.Rounded.Lock, contentDescription = null, tint = colors.onVariant.copy(alpha = 0.7f), modifier = Modifier.size(18.dp))
        }
    }
}

/** Half of the room between two cards, where the line of a superset goes on. */
@Composable
private fun JointGap(joined: Boolean, colors: RedesignColors) = Spacer(
    Modifier.fillMaxWidth().height(CardGap / 2).drawBehind {
        val x = (NumberStart + NumberSize / 2).toPx()
        if (joined) drawLine(colors.pick, Offset(x, 0f), Offset(x, size.height), 4.dp.toPx())
    }
)

/** The place of an exercise in the workout, a check once it is done. */
@Composable
private fun NumberDisc(number: Int, colors: RedesignColors, done: Boolean = false) = Box(
    Modifier.size(NumberSize).background(if (done) colors.done else colors.pick, CircleShape), contentAlignment = Alignment.Center
) {
    if (done) Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.onDone, modifier = Modifier.size(20.dp))
    else Text("$number", fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.onPick)
}

/** An exercise still to do: its number, the name, the sets and the next load, the ⋮⋮ handle. Held, it stands out from the others. */
@Composable
private fun PendingCard(
    row: OrganizeRow,
    number: Int,
    joinedAbove: Boolean,
    joinedBelow: Boolean,
    isDragging: Boolean,
    editable: Boolean,
    weightUnit: String,
    languageCode: String,
    colors: RedesignColors,
    onClick: () -> Unit
) {
    val exercise = row.exercise
    val lift by animateFloatAsState(if (isDragging) 1f else 0f, tween(RedesignMotion.OPEN, easing = RedesignMotion.Smooth), label = "organize_lift")
    val link = colors.pick
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CardShape)
            // In the hand it covers what is under it
            .background(colors.accent.copy(alpha = 0.14f).compositeOver(colors.sheet).copy(alpha = lift))
            .background(colors.rowBackground)
            .redesignPress(role = Role.Button, onClick = onClick)
            .drawBehind {
                val x = (NumberStart + NumberSize / 2).toPx()
                if (joinedAbove) drawLine(link, Offset(x, 0f), Offset(x, size.height / 2), 4.dp.toPx())
                if (joinedBelow) drawLine(link, Offset(x, size.height / 2), Offset(x, size.height), 4.dp.toPx())
            }
            .heightIn(min = 68.dp)
            .padding(start = NumberStart, end = 16.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NumberDisc(number, colors)
        Column(Modifier.weight(1f).padding(start = 14.dp, end = 8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
                ExerciseTranslations.translate(exercise.exercise.nome, languageCode), fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold,
                color = colors.on
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                val total = exercise.setsTotal()
                RowPill(pluralStringResource(Res.plurals.routine_sets_count, total, total), colors)
                val load = nextLoadText(exercise, weightUnit)
                if (load.isNotEmpty()) Text(load, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold, color = colors.onVariant)
            }
        }
        Icon(
            Icons.Rounded.DragIndicator, contentDescription = null, tint = colors.onVariant.copy(alpha = if (editable) 0.7f else 0.3f),
            modifier = Modifier.size(22.dp)
        )
    }
}
