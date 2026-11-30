package com.emanuel5014.trainable.ui.screens.workout

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.quick_exercise_count
import com.emanuel5014.trainable.sharedui.resources.quick_repeat_same_weights
import com.emanuel5014.trainable.sharedui.resources.quick_set_count
import com.emanuel5014.trainable.sharedui.resources.quick_start_add
import com.emanuel5014.trainable.sharedui.resources.quick_start_repeat
import com.emanuel5014.trainable.sharedui.resources.quick_start_repeat_subtitle
import com.emanuel5014.trainable.sharedui.resources.quick_start_subtitle
import com.emanuel5014.trainable.sharedui.resources.quick_start_title
import com.emanuel5014.trainable.ui.components.CategoryAvatar
import com.emanuel5014.trainable.ui.components.ExercisePickerSectionLabel
import com.emanuel5014.trainable.ui.components.GymButton
import com.emanuel5014.trainable.ui.components.PickerRowGap
import com.emanuel5014.trainable.ui.components.pickerRowShape
import com.emanuel5014.trainable.ui.screens.history.displayText
import com.emanuel5014.trainable.ui.theme.OnSurface
import com.emanuel5014.trainable.ui.theme.OnSurfaceVariant
import com.emanuel5014.trainable.ui.theme.Primary
import com.emanuel5014.trainable.ui.theme.Surface
import com.emanuel5014.trainable.ui.theme.SurfaceContainerHigh
import com.emanuel5014.trainable.ui.theme.SurfaceContainerHighest
import com.emanuel5014.trainable.ui.util.monthName
import com.emanuel5014.trainable.ui.util.shortDayName
import com.emanuel5014.trainable.ui.util.shortMonthName
import com.emanuel5014.trainable.ui.util.uppercaseUi
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock
import kotlin.time.Instant

/** Height of the add button at the bottom, and the room the list keeps under its last row for it. */
private val AddButtonHeight = 64.dp
private val AddButtonMargin = 20.dp

/**
 * What a quick workout with no exercise yet shows: the last workouts done, by month, each opening in place on its
 * exercises and a button that repeats it (its exercises are copied with that day's sets and weights), and a button
 * fixed at the bottom to add exercises instead. [bottomInset] is the room the system keeps at the bottom when the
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

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 20.dp, end = 20.dp, top = 16.dp,
                bottom = AddButtonHeight + AddButtonMargin * 2 + bottomInset
            ),
            verticalArrangement = Arrangement.spacedBy(PickerRowGap)
        ) {
            // Nothing until the past workouts are read, so the title does not change under the lifter
            if (workouts != null) {
                item(key = "header") {
                    val hasWorkouts = workouts.isNotEmpty()
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(if (hasWorkouts) Res.string.quick_start_repeat else Res.string.quick_start_title),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Black,
                            color = OnSurface,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            text = stringResource(if (hasWorkouts) Res.string.quick_start_repeat_subtitle else Res.string.quick_start_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = OnSurfaceVariant
                        )
                    }
                }
            }
            months.forEach { (yearMonth, entries) ->
                val (year, month) = yearMonth
                item(key = "month-$year-$month") {
                    ExercisePickerSectionLabel(
                        text = monthName(month) + if (year != currentYear) " $year" else "",
                        modifier = Modifier.semantics { heading() }
                    )
                }
                itemsIndexed(entries, key = { _, (workout, _) -> "workout-${workout.sessionId}" }) { index, (workout, date) ->
                    val open = openId == workout.sessionId
                    RepeatWorkoutRow(
                        workout = workout,
                        date = date,
                        languageCode = languageCode,
                        open = open,
                        index = index,
                        count = entries.size,
                        onToggle = { openId = if (open) null else workout.sessionId },
                        onRepeat = { onRepeat(workout) }
                    )
                }
            }
        }

        // The list fades out under the add button
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(AddButtonHeight + AddButtonMargin * 2 + bottomInset)
                .background(Brush.verticalGradient(0f to Surface.copy(alpha = 0f), 0.45f to Surface))
        )
        GymButton(
            onClick = onAddExercises,
            height = AddButtonHeight.value.toInt(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(start = AddButtonMargin, end = AddButtonMargin, bottom = AddButtonMargin + bottomInset)
        ) {
            Icon(Icons.Rounded.FitnessCenter, contentDescription = null)
            Spacer(modifier = Modifier.width(10.dp))
            Text(stringResource(Res.string.quick_start_add).uppercaseUi(), fontWeight = FontWeight.ExtraBold)
        }
    }
}

/**
 * A past workout among the others of its month (row [index] of [count]): the shape of its main muscle group, its
 * name, its day, how many exercises and sets. Tapped, it [open]s in place on its exercises and the button that
 * repeats it, rounded all round and lifted out of the group like the active set of a list.
 */
@Composable
private fun RepeatWorkoutRow(
    workout: RepeatableWorkout,
    date: LocalDateTime,
    languageCode: String,
    open: Boolean,
    index: Int,
    count: Int,
    onToggle: () -> Unit,
    onRepeat: () -> Unit
) {
    val shape = if (open) RoundedCornerShape(20.dp) else pickerRowShape(index, count)
    val container by animateColorAsState(if (open) SurfaceContainerHighest else SurfaceContainerHigh)
    val chevronTurn by animateFloatAsState(if (open) 180f else 0f)
    val sets = workout.exercises.filterNot { it.isCardio }.sumOf { it.sets }
    val day = remember(date, languageCode) { "${shortDayName(date.dayOfWeek)} ${date.day} ${shortMonthName(date.month.ordinal + 1)}" }
    val category = workout.mainCategory

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = if (open) 4.dp else 0.dp)
            .clip(shape)
            .background(container)
            .then(if (open) Modifier.border(2.dp, Primary.copy(alpha = 0.45f), shape) else Modifier)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onToggle)
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            CategoryAvatar(category, ExerciseTranslations.translateCategory(category, languageCode), size = 44.dp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = workout.title.displayText(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = OnSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = buildString {
                        append(day)
                        append(" · ").append(pluralStringResource(Res.plurals.quick_exercise_count, workout.exercises.size, workout.exercises.size))
                        if (sets > 0) append(" · ").append(pluralStringResource(Res.plurals.quick_set_count, sets, sets))
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = OnSurfaceVariant,
                    // A large font takes a second line rather than cutting the sets
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = OnSurfaceVariant,
                modifier = Modifier.rotate(chevronTurn)
            )
        }

        AnimatedVisibility(visible = open, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // The exercises in the order they were done, lined up under the name
                Column(
                    modifier = Modifier.fillMaxWidth().padding(start = 58.dp, end = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    workout.exercises.forEach { exercise ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = ExerciseTranslations.translate(exercise.name, languageCode),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = OnSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = pluralStringResource(Res.plurals.quick_set_count, exercise.sets, exercise.sets),
                                style = MaterialTheme.typography.bodyMedium,
                                color = OnSurfaceVariant
                            )
                        }
                    }
                }
                GymButton(onClick = onRepeat, modifier = Modifier.fillMaxWidth(), height = 48) {
                    Icon(Icons.Rounded.Replay, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        stringResource(Res.string.quick_repeat_same_weights).uppercaseUi(),
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
