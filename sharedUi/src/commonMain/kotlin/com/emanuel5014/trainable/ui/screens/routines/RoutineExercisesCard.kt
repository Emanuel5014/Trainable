package com.emanuel5014.trainable.ui.screens.routines

import com.emanuel5014.trainable.ui.redesign.redesignPress
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.data.local.relation.PlanExerciseWithDetails
import com.emanuel5014.trainable.data.local.entity.TIME_AND_REPS
import com.emanuel5014.trainable.domain.prescription.TimeAndReps
import com.emanuel5014.trainable.domain.prescription.IntensityType
import com.emanuel5014.trainable.domain.prescription.PrescriptionFormatter
import com.emanuel5014.trainable.domain.prescription.PrescriptionLabels
import com.emanuel5014.trainable.domain.prescription.ResolvedPrescription
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.cardio_cat_label
import com.emanuel5014.trainable.sharedui.resources.cardio_cat_with_name
import com.emanuel5014.trainable.sharedui.resources.cardio_free_form
import com.emanuel5014.trainable.sharedui.resources.cardio_min_format
import com.emanuel5014.trainable.sharedui.resources.exercise_add
import com.emanuel5014.trainable.sharedui.resources.exercise_deleted_badge
import com.emanuel5014.trainable.sharedui.resources.move_down
import com.emanuel5014.trainable.sharedui.resources.move_up
import com.emanuel5014.trainable.sharedui.resources.not_in_week
import com.emanuel5014.trainable.sharedui.resources.one_rep_max_value
import com.emanuel5014.trainable.sharedui.resources.rest_label
import com.emanuel5014.trainable.sharedui.resources.superset
import com.emanuel5014.trainable.sharedui.resources.exercise_type_time_and_reps
import com.emanuel5014.trainable.sharedui.resources.exercise_type_time_and_weight
import com.emanuel5014.trainable.sharedui.resources.time_reps_value
import com.emanuel5014.trainable.sharedui.resources.week_repeats
import com.emanuel5014.trainable.ui.components.LocalHapticsSetting
import com.emanuel5014.trainable.ui.components.LocalPrescriptionText
import com.emanuel5014.trainable.ui.components.distanceTargetText
import com.emanuel5014.trainable.ui.guide.GuideTip
import com.emanuel5014.trainable.ui.guide.guideAnchor
import com.emanuel5014.trainable.ui.redesign.RedesignCard
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.sheet
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/** The exercises that move together: the one at [index] with its superset, or just itself. */
internal fun supersetRange(index: Int, list: List<PlanExerciseWithDetails>): IntRange {
    val id = list.getOrNull(index)?.planExercise?.supersetId ?: return index..index
    var start = index
    while (start > 0 && list[start - 1].planExercise.supersetId == id) start--
    var end = index
    while (end < list.lastIndex && list[end + 1].planExercise.supersetId == id) end++
    return start..end
}

/** The exercises of the routine while they are dragged: the list on screen, ahead of the saved one until the drop. */
@Stable
internal class ExerciseOrder(private val scope: CoroutineScope) {
    val items = mutableStateListOf<PlanExerciseWithDetails>()

    /** The exercise under the finger, or still sliding into its place after the drop. */
    var draggedId by mutableStateOf<Int?>(null)
        private set
    var offset by mutableFloatStateOf(0f)
        private set

    /** The finger is up: the row is no longer lifted, but still on its way. */
    var settling by mutableStateOf(false)
        private set

    private val heights = mutableMapOf<Int, Int>()
    private var job: Job? = null

    val draggedRange: IntRange? get() = draggedId?.let { id -> indexOf(id).takeIf { it >= 0 }?.let { supersetRange(it, items) } }

    fun indexOf(id: Int) = items.indexOfFirst { it.planExercise.id == id }

    fun measured(id: Int, height: Int) {
        heights[id] = height
    }

    /** Takes the saved list, unless a row is in the user's hand. */
    fun sync(saved: List<PlanExerciseWithDetails>) {
        if (draggedId != null) return
        items.clear()
        items.addAll(saved)
    }

    fun lift(id: Int) {
        job?.cancel()
        settling = false
        draggedId = id
        offset = 0f
    }

    /** Follows the finger; true when the block passed another one. */
    fun drag(by: Float): Boolean {
        offset += by
        val range = draggedRange ?: return false
        val other = when {
            offset > 0 && range.last < items.lastIndex -> supersetRange(range.last + 1, items)
            offset < 0 && range.first > 0 -> supersetRange(range.first - 1, items)
            else -> return false
        }
        val pitch = other.sumOf { heights[items[it].planExercise.id] ?: 0 }.toFloat()
        if (kotlin.math.abs(offset) <= pitch / 2f) return false
        val down = offset > 0
        val block = range.map { items[it] }
        items.removeRange(range.first, range.last + 1)
        items.addAll(if (down) range.first + (other.last - other.first + 1) else other.first, block)
        offset += if (down) -pitch else pitch
        return true
    }

    fun drop() {
        settling = true
        job?.cancel()
        job = scope.launch {
            animate(offset, 0f, animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)) { at, _ -> offset = at }
            draggedId = null
            offset = 0f
            settling = false
        }
    }

    /** Moves the block of [id] past its neighbour without a drag (a screen reader's action); false at the ends. */
    fun step(id: Int, down: Boolean): Boolean {
        val range = indexOf(id).takeIf { it >= 0 }?.let { supersetRange(it, items) } ?: return false
        if (if (down) range.last >= items.lastIndex else range.first <= 0) return false
        val other = supersetRange(if (down) range.last + 1 else range.first - 1, items)
        val block = range.map { items[it] }
        items.removeRange(range.first, range.last + 1)
        items.addAll(if (down) range.first + (other.last - other.first + 1) else other.first, block)
        return true
    }
}

@Composable
internal fun rememberExerciseOrder(saved: List<PlanExerciseWithDetails>?): ExerciseOrder {
    val scope = rememberCoroutineScope()
    val order = remember { ExerciseOrder(scope) }
    LaunchedEffect(saved, order.draggedId == null) { if (saved != null) order.sync(saved) }
    return order
}

private val CircleSize = 36.dp
private val CircleStart = 21.dp
private val TextStart = CircleStart + CircleSize + 14.dp
private val RowEnd = 16.dp

/** The exercises in one card, held by the line that joins their numbers; a superset is a band with its own thicker joint. */
@Composable
internal fun RoutineExercisesCard(
    order: ExerciseOrder,
    languageCode: String,
    week: Int,
    weeksCount: Int,
    /** Null while advanced programming is off: every exercise then shows its plain sets and reps. */
    labels: PrescriptionLabels?,
    oneRepMaxes: Map<Int, Float>,
    colors: RedesignColors,
    onOpen: (PlanExerciseWithDetails) -> Unit,
    onReordered: (List<PlanExerciseWithDetails>) -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val hapticEnabled by LocalHapticsSetting.current.collectAsState(initial = true)
    val ticks by rememberUpdatedState(hapticEnabled)
    val reordered by rememberUpdatedState(onReordered)
    val up = stringResource(Res.string.move_up)
    val down = stringResource(Res.string.move_down)
    val items = order.items
    RedesignCard(colors.cardMid, modifier.fillMaxWidth(), contentPadding = PaddingValues(0.dp)) {
        items.forEachIndexed { index, item ->
            key(item.planExercise.id) {
                val id = item.planExercise.id
                val superset = item.planExercise.supersetId
                fun sameAs(other: Int) = superset != null && items.getOrNull(other)?.planExercise?.supersetId == superset
                val moving = order.draggedRange?.contains(index) == true
                val lift by animateFloatAsState(
                    if (moving && !order.settling) 1f else 0f, tween(RedesignMotion.OPEN, easing = RedesignMotion.Smooth), label = "lift"
                )
                fun step(isDown: Boolean): Boolean = order.step(id, isDown).also { if (it) reordered(items.toList()) }
                Box(
                    Modifier
                        .zIndex(if (moving) 1f else 0f)
                        .onSizeChanged { order.measured(id, it.height) }
                        // The rows around slide to their new place; the one in the hand follows the finger instead
                        .slidesToPlace(index, enabled = !moving)
                        .graphicsLayer {
                            translationY = if (moving) order.offset else 0f
                            scaleX = 1f + 0.015f * lift
                            scaleY = scaleX
                        }
                        .guideAnchor(GuideTip.DetailReorder, enabled = index == 0 && order.draggedId == null)
                        .pointerInput(id) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = {
                                    if (ticks) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    order.lift(id)
                                },
                                onDrag = { change, amount ->
                                    change.consume()
                                    if (order.drag(amount.y) && ticks) haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                },
                                onDragEnd = {
                                    reordered(items.toList())
                                    order.drop()
                                },
                                onDragCancel = { order.drop() }
                            )
                        }
                        .semantics {
                            customActions = listOf(CustomAccessibilityAction(up) { step(false) }, CustomAccessibilityAction(down) { step(true) })
                        }
                ) {
                    ExerciseRow(
                        item = item,
                        number = index + 1,
                        joint = RowJoint(
                            above = index > 0, below = index < items.lastIndex, linkedAbove = sameAs(index - 1), linkedBelow = sameAs(index + 1)
                        ),
                        superset = superset != null,
                        separator = index < items.lastIndex && (items[index + 1].planExercise.supersetId.let { it == null || it == superset }),
                        lift = lift,
                        name = ExerciseTranslations.translate(item.exercise.nome, languageCode),
                        week = week,
                        weeksCount = weeksCount,
                        labels = labels,
                        oneRepMaxKg = oneRepMaxes[item.exercise.id],
                        colors = colors,
                        onClick = { onOpen(item) }
                    )
                }
            }
        }
        SheetButton(
            stringResource(Res.string.exercise_add), colors, Modifier.padding(10.dp).fillMaxWidth(), icon = Icons.Rounded.Add, height = 48.dp, onClick = onAdd
        )
    }
}

/** How a row's number is joined to the ones over and under it; linked ones are in the same superset. */
private class RowJoint(val above: Boolean, val below: Boolean, val linkedAbove: Boolean, val linkedBelow: Boolean)

@Composable
private fun ExerciseRow(
    item: PlanExerciseWithDetails,
    number: Int,
    joint: RowJoint,
    superset: Boolean,
    separator: Boolean,
    lift: Float,
    name: String,
    week: Int,
    weeksCount: Int,
    labels: PrescriptionLabels?,
    oneRepMaxKg: Float?,
    colors: RedesignColors,
    onClick: () -> Unit
) {
    val resolved = if (labels != null) item.resolve(week) else ResolvedPrescription.Legacy
    val quiet = resolved is ResolvedPrescription.Excluded || item.exercise.isDeleted
    val band = if (superset) colors.track.copy(alpha = colors.track.alpha * 0.7f) else Color.Transparent
    // In the hand the row is a card of its own, over the others
    val lifted = RoundedCornerShape(20.dp * lift)
    val line = colors.onVariant.copy(alpha = 0.45f * (1f - lift))
    val link = colors.accent
    Column(
        Modifier
            .fillMaxWidth()
            .clip(lifted)
            .background(if (lift > 0f) colors.accent.copy(alpha = 0.14f).compositeOver(colors.sheet).copy(alpha = lift) else Color.Transparent)
            .background(band)
            .redesignPress(role = Role.Button, onClick = onClick)
    ) {
        if (superset && !joint.linkedAbove) Row(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind { if (joint.above) joint(line, 2.dp, 0f, size.height) }
                .padding(start = TextStart, end = RowEnd, top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Link, contentDescription = null, tint = colors.accent, modifier = Modifier.size(15.dp))
            Text(stringResource(Res.string.superset), fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, color = colors.accent)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    val middle = size.height / 2
                    if (joint.above) if (joint.linkedAbove) joint(link, 4.dp, 0f, middle) else joint(line, 2.dp, 0f, middle)
                    if (joint.below) if (joint.linkedBelow) joint(link, 4.dp, middle, size.height) else joint(line, 2.dp, middle, size.height)
                    if (separator && lift == 0f) drawLine(
                        colors.separator, Offset(TextStart.toPx(), size.height), Offset(size.width - RowEnd.toPx(), size.height), 1.dp.toPx()
                    )
                }
                .heightIn(min = 64.dp)
                .padding(start = CircleStart, end = RowEnd, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // A quiet row's circle stays opaque: the line must not show through it
            val fill = if (superset) colors.pick else colors.action
            val ink = if (superset) colors.onPick else colors.onAction
            Box(
                Modifier.size(CircleSize).background(if (quiet) colors.track.compositeOver(colors.sheet) else fill, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "$number", fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = if (quiet) colors.onVariant else ink, maxLines = 1
                )
            }
            Column(
                Modifier.weight(1f).padding(start = TextStart - CircleStart - CircleSize, end = 8.dp).alpha(if (quiet) 0.55f else 1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(name, fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold, color = colors.on)
                if (item.exercise.isDeleted) QuietPill(stringResource(Res.string.exercise_deleted_badge), colors)
                ExerciseTarget(item, resolved, week, weeksCount, labels, oneRepMaxKg, colors)
            }
            Icon(Icons.Rounded.DragIndicator, contentDescription = null, tint = colors.onVariant.copy(alpha = 0.7f), modifier = Modifier.size(22.dp))
        }
    }
}

/** A piece of the line that joins the numbers. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.joint(color: Color, width: Dp, from: Float, to: Float) {
    val x = (CircleStart + CircleSize / 2).toPx()
    drawLine(color, Offset(x, from), Offset(x, to), width.toPx())
}

/** What to do of the exercise: its sets and reps in a pill, the rest beside it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExerciseTarget(
    item: PlanExerciseWithDetails,
    resolved: ResolvedPrescription,
    week: Int,
    weeksCount: Int,
    labels: PrescriptionLabels?,
    oneRepMaxKg: Float?,
    colors: RedesignColors
) {
    val plan = item.planExercise
    val rest = stringResource(Res.string.rest_label, plan.recuperoTarget)
    if (resolved is ResolvedPrescription.Excluded) {
        QuietPill(stringResource(Res.string.not_in_week, week), colors)
        return
    }
    val pills: List<String>
    val note: String
    if (resolved is ResolvedPrescription.Blocks && labels != null) {
        val text = LocalPrescriptionText.current
        pills = resolved.blocks.map { PrescriptionFormatter.headline(it, labels) } +
            resolved.blocks.flatMap { it.techniques }.distinct().map { text.technique(it) }
        note = buildList {
            if (oneRepMaxKg != null && resolved.blocks.any { it.intensityType == IntensityType.PERCENT }) {
                add(stringResource(Res.string.one_rep_max_value, labels.weight(oneRepMaxKg)))
            }
            add(rest)
            if (resolved.isFallback && weeksCount > 1) add(stringResource(Res.string.week_repeats, resolved.sourceWeek))
        }.joinToString(" • ")
    } else when (plan.exerciseType) {
        "cardio" -> {
            val category = plan.cardioCategoria ?: item.exercise.categoria
            pills = listOf(
                if (category.equals("Cardio", ignoreCase = true)) stringResource(Res.string.cardio_cat_label)
                else stringResource(Res.string.cardio_cat_with_name, category)
            )
            val minutes = plan.durataTargetSecondi?.let { it / 60 } ?: 0
            val distance = plan.distanzaTargetKm ?: 0f
            val targets = buildList {
                if (minutes > 0) add(stringResource(Res.string.cardio_min_format, minutes))
                if (distance > 0) add(distanceTargetText(distance))
            }.joinToString(" • ")
            val sets = if (plan.serieTarget > 1) "${plan.serieTarget} × " else ""
            note = (sets + targets).ifEmpty { stringResource(Res.string.cardio_free_form) }
        }
        "time_and_weight" -> {
            pills = listOf(stringResource(Res.string.exercise_type_time_and_weight))
            val seconds = plan.durataTargetSecondi ?: plan.repsTarget.filter { it.isDigit() }.toIntOrNull() ?: 45
            note = "${plan.serieTarget} × ${seconds}s • $rest"
        }
        TIME_AND_REPS -> {
            pills = listOf(stringResource(Res.string.exercise_type_time_and_reps))
            val seconds = plan.durataTargetSecondi ?: TimeAndReps.DEFAULT_SECONDS
            note = "${plan.serieTarget} × " + stringResource(Res.string.time_reps_value, seconds, TimeAndReps.goalOf(plan.repsTarget)) + " • $rest"
        }
        else -> {
            pills = listOf("${plan.serieTarget} × ${plan.repsDisplay}")
            note = rest
        }
    }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(5.dp), itemVerticalAlignment = Alignment.CenterVertically
    ) {
        pills.forEach { RowPill(it, colors) }
        Text(note, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold, color = colors.onVariant)
    }
}

/** A figure in its pill. */
@Composable
internal fun RowPill(text: String, colors: RedesignColors, modifier: Modifier = Modifier) = Text(
    text, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = if (colors.material) colors.onDone else colors.on,
    modifier = modifier.background(if (colors.material) colors.done else colors.track, CircleShape).padding(horizontal = 10.dp, vertical = 3.dp)
)

/** What makes the exercise not count now: not in this week, deleted from the exercise list. */
@Composable
private fun QuietPill(text: String, colors: RedesignColors) = Text(
    text, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, color = colors.on,
    modifier = Modifier.border(1.dp, colors.onVariant.copy(alpha = 0.6f), CircleShape).padding(horizontal = 10.dp, vertical = 3.dp)
)
