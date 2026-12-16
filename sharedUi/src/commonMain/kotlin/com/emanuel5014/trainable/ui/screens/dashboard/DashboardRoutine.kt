package com.emanuel5014.trainable.ui.screens.dashboard

import androidx.compose.runtime.derivedStateOf
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ListAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.emanuel5014.trainable.data.local.relation.PlanExerciseWithDetails
import com.emanuel5014.trainable.data.local.relation.PlanWithDetails
import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.data.local.entity.TIME_AND_REPS
import com.emanuel5014.trainable.domain.prescription.TimeAndReps
import com.emanuel5014.trainable.domain.prescription.PrescriptionFormatter
import com.emanuel5014.trainable.domain.prescription.PrescriptionLabels
import com.emanuel5014.trainable.domain.prescription.ResolvedPrescription
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.cardio_free_form
import com.emanuel5014.trainable.sharedui.resources.cardio_min_format
import com.emanuel5014.trainable.sharedui.resources.home_preview
import com.emanuel5014.trainable.sharedui.resources.home_rest
import com.emanuel5014.trainable.sharedui.resources.home_start_workout
import com.emanuel5014.trainable.sharedui.resources.open_routine
import com.emanuel5014.trainable.sharedui.resources.routine_exercises_count
import com.emanuel5014.trainable.sharedui.resources.routine_sets_count
import com.emanuel5014.trainable.sharedui.resources.share
import com.emanuel5014.trainable.sharedui.resources.time_reps_value
import com.emanuel5014.trainable.ui.components.BottomBarManager
import com.emanuel5014.trainable.ui.components.distanceTargetText
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.redesignPress
import com.emanuel5014.trainable.ui.redesign.sheet
import com.emanuel5014.trainable.ui.redesign.sheetRim
import com.emanuel5014.trainable.ui.util.PlatformBackHandler
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** What a routine holds in the week it is at: its exercises, without the ones that week skips, and its sets. */
internal class RoutineContents(val exercises: List<Pair<PlanExerciseWithDetails, ResolvedPrescription>>) {
    val sets: Int = exercises.sumOf { (exercise, plan) ->
        if (plan is ResolvedPrescription.Blocks) plan.blocks.sumOf { it.effectiveSets } else exercise.planExercise.serieTarget
    }

    companion object {
        /** [advanced] as in the routine's page: without advanced programming the weeks and their blocks do not count. */
        fun of(routine: PlanWithDetails, advanced: Boolean): RoutineContents = RoutineContents(
            routine.exercises.sortedBy { it.planExercise.ordine }
                .map { it to if (advanced) it.resolve(routine.plan.currentWeek) else ResolvedPrescription.Legacy }
                .filter { it.second !is ResolvedPrescription.Excluded }
        )
    }
}

/** "4 exercises · 13 sets". */
@Composable
internal fun RoutineContents.summary(): String =
    pluralStringResource(Res.plurals.routine_exercises_count, exercises.size, exercises.size) + " · " +
        pluralStringResource(Res.plurals.routine_sets_count, sets, sets)

/** "4 × 8 · Rest 90 s", or what the exercise's type counts instead of the reps. */
@Composable
private fun exerciseLine(item: PlanExerciseWithDetails, plan: ResolvedPrescription, labels: PrescriptionLabels): String {
    val exercise = item.planExercise
    val rest = stringResource(Res.string.home_rest, exercise.recuperoTarget)
    if (plan is ResolvedPrescription.Blocks) {
        return PrescriptionFormatter.summary(plan.blocks, labels) + " · " + rest
    }
    val sets = "${exercise.serieTarget} × "
    return when (exercise.exerciseType) {
        "cardio" -> {
            val minutes = exercise.durataTargetSecondi?.let { it / 60 }?.takeIf { it > 0 }
            val distance = exercise.distanzaTargetKm?.takeIf { it > 0f }
            val target = listOfNotNull(
                minutes?.let { stringResource(Res.string.cardio_min_format, it) },
                distance?.let { distanceTargetText(it) }
            ).joinToString(" · ").ifEmpty { stringResource(Res.string.cardio_free_form) }
            if (exercise.serieTarget > 1) sets + target else target
        }
        "time_and_weight" -> {
            val seconds = exercise.durataTargetSecondi ?: exercise.repsTarget.filter { it.isDigit() }.toIntOrNull() ?: 45
            "$sets$seconds s · $rest"
        }
        TIME_AND_REPS -> sets + stringResource(
            Res.string.time_reps_value,
            exercise.durataTargetSecondi ?: TimeAndReps.DEFAULT_SECONDS,
            TimeAndReps.goalOf(exercise.repsTarget)
        ) + " · " + rest
        else -> "$sets${exercise.repsDisplay} · $rest"
    }
}

private val WindowRadius = 32.dp
private val WindowTop = 132.dp

/** How far the window's start reaches around the row it grows from. */
private val GhostPadding = 12.dp
private val OpenEasing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)
private val CloseEasing = CubicBezierEasing(0.4f, 0f, 1f, 1f)

/** The veil behind [RoutinePreview]: the page is also blurred, by as much as [progress] says. */
internal val PreviewBlur = 6.dp

/**
 * A long press on the suggested routine: its row grows into a window with the exercises and what can be done with
 * it. One shape all the way: position, width and height go from [from] to the window's place and back, while the
 * row ([line]) gives way to the content. What is chosen happens once the window is a row again.
 */
@Composable
internal fun RoutinePreview(
    contents: RoutineContents,
    progress: Animatable<Float, AnimationVector1D>,
    /** The row's place inside the area this fills, read again when closing. */
    from: () -> Rect?,
    languageCode: String,
    labels: PrescriptionLabels,
    colors: RedesignColors,
    line: @Composable () -> Unit,
    onStart: () -> Unit,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onClosed: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val ghost = remember { Animatable(1f) }
    val body = remember { Animatable(0f) }
    var start by remember { mutableStateOf(from() ?: Rect.Zero) }
    val ghostShown by remember { derivedStateOf { ghost.value > 0f } }
    var closing by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        progress.snapTo(0f)
        launch { progress.animateTo(1f, tween(RedesignMotion.OPEN, easing = OpenEasing)) }
        launch { ghost.animateTo(0f, tween(70, easing = LinearEasing)) }
        body.animateTo(1f, tween(110, delayMillis = 70, easing = LinearEasing))
    }
    fun close(then: () -> Unit = {}) {
        if (closing) return
        closing = true
        from()?.let { start = it }
        scope.launch {
            coroutineScope {
                launch { progress.animateTo(0f, tween(RedesignMotion.CLOSE, easing = CloseEasing)) }
                launch { body.animateTo(0f, tween(70, easing = LinearEasing)) }
                launch { ghost.animateTo(1f, tween(90, delayMillis = 70, easing = LinearEasing)) }
            }
            onClosed()
            then()
        }
    }
    PlatformBackHandler { close() }
    // Nothing else moves while the window is up: the bar steps aside and the tabs do not slide
    DisposableEffect(Unit) {
        BottomBarManager.isVisibleOverride = false
        BottomBarManager.swipeLocked = true
        onDispose {
            BottomBarManager.isVisibleOverride = true
            BottomBarManager.swipeLocked = false
        }
    }

    val insets = WindowInsets.systemBars.asPaddingValues()
    val insetTop = insets.calculateTopPadding() + 16.dp
    val insetBottom = insets.calculateBottomPadding() + 16.dp
    val shape = RoundedCornerShape(WindowRadius)
    val full = remember { arrayOf(IntSize.Zero) }
    val pad = with(density) { GhostPadding.toPx() }
    val title = stringResource(Res.string.home_preview)

    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = progress.value.coerceIn(0f, 1f) }
            .background(if (colors.dark) Color.Black.copy(alpha = 0.40f) else Color.White.copy(alpha = 0.45f))
            .pointerInput(Unit) { detectTapGestures { close() } }
    )
    Box(
        Modifier
            .layout { measurable, constraints ->
                val margin = Redesign.Margin.roundToPx()
                val width = (constraints.maxWidth - 2 * margin).coerceAtMost(440.dp.roundToPx())
                val top = insetTop.roundToPx()
                val bottom = constraints.maxHeight - insetBottom.roundToPx()
                val window = measurable.measure(Constraints(maxWidth = width, maxHeight = (bottom - top).coerceAtLeast(0)))
                layout(constraints.maxWidth, constraints.maxHeight) {
                    val t = progress.value
                    val restX = (constraints.maxWidth - width) / 2f
                    val restY = minOf(WindowTop.toPx(), bottom - full[0].height.toFloat()).coerceAtLeast(top.toFloat())
                    window.place(lerp(start.left - pad, restX, t).toInt(), lerp(start.top - pad, restY, t).toInt())
                }
            }
            .then(if (colors.dark) Modifier else Modifier.shadow(16.dp, shape))
            .background(colors.sheet, shape)
            .border(0.5.dp, colors.sheetRim, shape)
            .clip(shape)
            .layout { measurable, constraints ->
                // The content is laid out once, at its full size: the window only uncovers it
                val content = measurable.measure(constraints.copy(minWidth = constraints.maxWidth))
                full[0] = IntSize(content.width, content.height)
                val t = progress.value
                layout(
                    lerp(start.width + 2 * pad, content.width.toFloat(), t).toInt().coerceIn(0, constraints.maxWidth),
                    lerp(start.height + 2 * pad, content.height.toFloat(), t).toInt().coerceIn(0, constraints.maxHeight)
                ) { content.place(0, 0) }
            }
            .semantics { paneTitle = title }
    ) {
        Column(Modifier.fillMaxWidth().graphicsLayer { alpha = body.value }) {
            Box(Modifier.padding(16.dp)) { line() }
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp)
                    .padding(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                contents.exercises.forEachIndexed { index, (exercise, plan) ->
                    Staggered(delay = 30 + index.coerceAtMost(10) * 30, from = 10f) {
                        ExerciseLine(
                            number = index + 1,
                            name = ExerciseTranslations.translate(exercise.exercise.nome, languageCode),
                            meta = exerciseLine(exercise, plan, labels),
                            colors = colors
                        )
                    }
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(colors.separator))
            PreviewAction(Icons.Rounded.PlayArrow, stringResource(Res.string.home_start_workout), colors, strong = true) { close(onStart) }
            PreviewAction(Icons.AutoMirrored.Rounded.ListAlt, stringResource(Res.string.open_routine), colors) { close(onOpen) }
            PreviewAction(Icons.Rounded.Share, stringResource(Res.string.share), colors) { close(onShare) }
            Spacer(Modifier.height(6.dp))
        }
        if (ghostShown) {
            Box(
                Modifier
                    .graphicsLayer { alpha = ghost.value }
                    .wrapContentSize(Alignment.TopStart, unbounded = true)
                    .padding(GhostPadding)
                    .width(with(density) { start.width.toDp() })
            ) { line() }
        }
    }
}

/** Comes in [delay] ms later than the window, sliding up by [from] dp. */
@Composable
private fun Staggered(delay: Int, from: Float, content: @Composable () -> Unit) {
    val shown = remember { Animatable(0f) }
    LaunchedEffect(Unit) { shown.animateTo(1f, tween(300, delayMillis = delay, easing = RedesignMotion.Smooth)) }
    Box(Modifier.graphicsLayer { alpha = shown.value; translationY = (1f - shown.value) * from * density }) { content() }
}

@Composable
private fun ExerciseLine(number: Int, name: String, meta: String, colors: RedesignColors) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .background(colors.rowBackground, RoundedCornerShape(27.dp))
            .padding(start = 9.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(36.dp).background(colors.tile, CircleShape), contentAlignment = Alignment.Center) {
            Text("$number", fontSize = 14.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, color = colors.onTile)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                name, fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Text(
                meta, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium, color = colors.onVariant,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PreviewAction(icon: ImageVector, label: String, colors: RedesignColors, strong: Boolean = false, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .redesignPress(role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val ink = if (strong) colors.accent else colors.on
        Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Text(label, fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight(650), color = ink)
    }
}
