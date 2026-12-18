package com.emanuel5014.trainable.ui.screens.workout

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.quick_exercise_count
import com.emanuel5014.trainable.sharedui.resources.quick_repeat_workout
import com.emanuel5014.trainable.sharedui.resources.quick_set_count
import com.emanuel5014.trainable.sharedui.resources.quick_start_add
import com.emanuel5014.trainable.sharedui.resources.quick_start_repeat
import com.emanuel5014.trainable.sharedui.resources.quick_start_repeat_subtitle
import com.emanuel5014.trainable.sharedui.resources.quick_start_subtitle
import com.emanuel5014.trainable.sharedui.resources.quick_start_title
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.SheetLabel
import com.emanuel5014.trainable.ui.redesign.pageGroup
import com.emanuel5014.trainable.ui.redesign.redesignPress
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.screens.history.displayText
import com.emanuel5014.trainable.ui.util.monthName
import com.emanuel5014.trainable.ui.util.shortDayName
import com.emanuel5014.trainable.ui.util.shortMonthName
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** The room the list keeps under its last row for the button that floats over it. */
private val AddButtonRoom = 96.dp

/**
 * What a quick workout with no exercise yet shows: the last workouts done, by month, each opening in place on its
 * exercises and a button that repeats it (its exercises are copied with that day's sets and weights), and a button
 * floating at the bottom to add exercises instead. [bottomInset] is the room the system keeps at the bottom when the
 * body runs under it (iOS).
 */
@Composable
fun QuickWorkoutStart(
    workouts: List<RepeatableWorkout>?,
    languageCode: String,
    onAddExercises: () -> Unit,
    onRepeat: (RepeatableWorkout) -> Unit,
    modifier: Modifier = Modifier,
    bottomInset: Dp = 0.dp
) {
    val colors = rememberRedesignColors()
    var openId by rememberSaveable { mutableStateOf<Int?>(null) }
    val zone = remember { TimeZone.currentSystemDefault() }
    val currentYear = remember(zone) { Clock.System.now().toLocalDateTime(zone).year }
    // Newest first, in runs of the same month
    val months = remember(workouts, zone) {
        workouts.orEmpty()
            .map { it to Instant.fromEpochMilliseconds(it.timestamp).toLocalDateTime(zone) }
            .groupBy { (_, date) -> date.year to date.month.ordinal + 1 }
            .toList()
    }
    val listState = rememberLazyListState()
    val expanded by remember { derivedStateOf { !listState.canScrollBackward } }

    Box(modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = Redesign.Margin, end = Redesign.Margin, top = 4.dp, bottom = AddButtonRoom + bottomInset)
        ) {
            // Nothing until the past workouts are read, so the title does not change under the lifter
            if (workouts != null) item(key = "header") {
                val some = workouts.isNotEmpty()
                Column(Modifier.padding(bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        stringResource(if (some) Res.string.quick_start_repeat else Res.string.quick_start_title), fontSize = 32.sp, lineHeight = 37.sp,
                        fontWeight = FontWeight.Medium, letterSpacing = (-0.9).sp, color = colors.on, modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        stringResource(if (some) Res.string.quick_start_repeat_subtitle else Res.string.quick_start_subtitle), fontSize = 15.sp, lineHeight = 20.sp,
                        fontWeight = FontWeight.Medium, color = colors.on.copy(alpha = 0.7f)
                    )
                }
            }
            months.forEach { (yearMonth, entries) ->
                val (year, month) = yearMonth
                item(key = "month-$year-$month") {
                    SheetLabel(monthName(month) + if (year != currentYear) " $year" else "", colors, Modifier.padding(top = 14.dp, bottom = 8.dp))
                }
                pageGroup(entries, { (workout, _) -> "workout-${workout.sessionId}" }, colors, inset = 60.dp) { (workout, date) ->
                    val open = openId == workout.sessionId
                    RepeatWorkoutRow(
                        workout, date, languageCode, open, colors, onToggle = { openId = if (open) null else workout.sessionId }, onRepeat = { onRepeat(workout) }
                    )
                }
            }
        }
        ExtendedFloatingActionButton(
            onClick = onAddExercises,
            expanded = expanded,
            icon = {
                Icon(Icons.Rounded.FitnessCenter, contentDescription = stringResource(Res.string.quick_start_add))
            },
            text = { Text(stringResource(Res.string.quick_start_add), fontSize = 15.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.sp) },
            containerColor = colors.action,
            contentColor = colors.onAction,
            shape = CircleShape,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 20.dp, bottom = 20.dp + bottomInset)
        )
    }
}

/**
 * A past workout among the others of its month: its name, its day, how many exercises and sets. Tapped, it [open]s in
 * place on its exercises and the button that repeats it.
 */
@Composable
private fun RepeatWorkoutRow(
    workout: RepeatableWorkout,
    date: LocalDateTime,
    languageCode: String,
    open: Boolean,
    colors: RedesignColors,
    onToggle: () -> Unit,
    onRepeat: () -> Unit
) {
    val turn by animateFloatAsState(if (open) 180f else 0f, tween(RedesignMotion.OPEN, easing = RedesignMotion.Smooth), label = "repeat_chevron")
    val body by animateColorAsState(if (open) colors.track else Color.Transparent, tween(RedesignMotion.OPEN), label = "repeat_body")
    val sets = workout.exercises.filterNot { it.isCardio }.sumOf { it.sets }
    val day = remember(date, languageCode) { "${shortDayName(date.dayOfWeek)} ${date.day} ${shortMonthName(date.month.ordinal + 1)}" }

    Column(Modifier.fillMaxWidth().drawBehind { drawRect(body) }) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .redesignPress(role = Role.Button, onClick = onToggle)
                .heightIn(min = 64.dp)
                .padding(start = 12.dp, end = 14.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(Modifier.size(36.dp).background(colors.tile, CircleShape), contentAlignment = Alignment.Center) {
                val cardio = workout.exercises.all { it.isCardio }
                Icon(
                    if (cardio) Icons.AutoMirrored.Rounded.DirectionsRun else Icons.Rounded.FitnessCenter, contentDescription = null, tint = colors.onTile,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    workout.title.displayText(), fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold, color = colors.on, maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = buildString {
                        append(day)
                        append(" · ").append(pluralStringResource(Res.plurals.quick_exercise_count, workout.exercises.size, workout.exercises.size))
                        if (sets > 0) append(" · ").append(pluralStringResource(Res.plurals.quick_set_count, sets, sets))
                    },
                    // A large font takes a second line rather than cutting the sets
                    fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold, color = colors.onVariant, maxLines = 2, overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = colors.onVariant,
                modifier = Modifier.size(22.dp).graphicsLayer { rotationZ = turn }
            )
        }
        AnimatedVisibility(
            visible = open,
            enter = fadeIn(tween(RedesignMotion.OPEN)) + expandVertically(tween(RedesignMotion.OPEN, easing = RedesignMotion.Smooth)),
            exit = fadeOut(tween(RedesignMotion.CLOSE)) + shrinkVertically(tween(RedesignMotion.CLOSE, easing = RedesignMotion.Smooth))
        ) {
            Column(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                // The exercises in the order they were done, lined up under the name
                Column(Modifier.fillMaxWidth().padding(start = 48.dp, end = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    workout.exercises.forEach { exercise ->
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                ExerciseTranslations.translate(exercise.name, languageCode), fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold,
                                color = colors.on, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)
                            )
                            Text(
                                pluralStringResource(Res.plurals.quick_set_count, exercise.sets, exercise.sets), fontSize = 14.sp, lineHeight = 19.sp,
                                fontWeight = FontWeight.Medium, color = colors.onVariant
                            )
                        }
                    }
                }
                SheetButton(
                    stringResource(Res.string.quick_repeat_workout), colors, Modifier.fillMaxWidth(), icon = Icons.Rounded.Replay, main = true, height = 48.dp,
                    onClick = onRepeat
                )
            }
        }
    }
}
