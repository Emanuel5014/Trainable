package com.emanuel5014.trainable.ui.screens.routines

import com.emanuel5014.trainable.ui.redesign.redesignButton
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.emanuel5014.trainable.ui.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.data.local.entity.ExerciseEntity
import com.emanuel5014.trainable.data.local.entity.TIME_AND_REPS
import com.emanuel5014.trainable.data.local.entity.TIME_AND_WEIGHT
import com.emanuel5014.trainable.data.local.entity.isSystemPlan
import com.emanuel5014.trainable.data.repository.WorkoutRepository
import com.emanuel5014.trainable.domain.prescription.RepRange
import com.emanuel5014.trainable.domain.session.RoutineExerciseDraft
import com.emanuel5014.trainable.domain.session.RoutineFromWorkout
import com.emanuel5014.trainable.domain.session.RoutineFromWorkoutResult
import com.emanuel5014.trainable.domain.session.WorkoutTitle
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.cancel
import com.emanuel5014.trainable.sharedui.resources.create_routine
import com.emanuel5014.trainable.sharedui.resources.new_routine
import com.emanuel5014.trainable.sharedui.resources.routine_from_cardio
import com.emanuel5014.trainable.sharedui.resources.routine_from_exercises
import com.emanuel5014.trainable.sharedui.resources.routine_from_moves_body
import com.emanuel5014.trainable.sharedui.resources.routine_from_moves_title
import com.emanuel5014.trainable.sharedui.resources.routine_from_option_body
import com.emanuel5014.trainable.sharedui.resources.routine_from_option_title
import com.emanuel5014.trainable.sharedui.resources.routine_from_or_scratch
import com.emanuel5014.trainable.sharedui.resources.routine_from_pick_empty
import com.emanuel5014.trainable.sharedui.resources.routine_from_pick_hint
import com.emanuel5014.trainable.sharedui.resources.routine_from_pick_title
import com.emanuel5014.trainable.sharedui.resources.routine_from_rest
import com.emanuel5014.trainable.sharedui.resources.routine_from_sets
import com.emanuel5014.trainable.sharedui.resources.routine_from_warmups
import com.emanuel5014.trainable.sharedui.resources.routine_from_workout_of
import com.emanuel5014.trainable.sharedui.resources.routine_name
import com.emanuel5014.trainable.sharedui.resources.save_as_routine
import com.emanuel5014.trainable.sharedui.resources.superset
import com.emanuel5014.trainable.sharedui.resources.workout_saved
import com.emanuel5014.trainable.ui.components.navBarBottomClearance
import com.emanuel5014.trainable.ui.redesign.FieldLabel
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignField
import com.emanuel5014.trainable.ui.redesign.RedesignSheet
import com.emanuel5014.trainable.ui.redesign.RedesignSnackbarHost
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.SheetRowSeparator
import com.emanuel5014.trainable.ui.redesign.SheetRows
import com.emanuel5014.trainable.ui.redesign.SheetTitle
import com.emanuel5014.trainable.ui.redesign.redesignPress
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.screens.history.displayText
import com.emanuel5014.trainable.ui.screens.history.title
import com.emanuel5014.trainable.ui.util.fullDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The ways into "save as routine", from anywhere in the app: the History sheet of a quick workout, the end of a quick
 * workout and "New routine". The sheets themselves live once, in [RoutineFromWorkoutHost] over the tabs.
 */
object RoutineFromWorkoutRequests {
    sealed interface Request {
        data class Save(val sessionId: Int) : Request
        data object Pick : Request
    }

    private val _requests = MutableSharedFlow<Request>(extraBufferCapacity = 4)
    val requests: SharedFlow<Request> = _requests.asSharedFlow()

    /** Opens the sheet that saves workout [sessionId] as a routine. */
    fun save(sessionId: Int) {
        _requests.tryEmit(Request.Save(sessionId))
    }

    /** Opens the list of quick workouts to make a routine from. */
    fun pick() {
        _requests.tryEmit(Request.Pick)
    }

    private val _finishedQuickWorkout = MutableStateFlow<Int?>(null)

    /** A quick workout just finished: the tabs offer to save it as a routine, once. */
    val finishedQuickWorkout: StateFlow<Int?> = _finishedQuickWorkout.asStateFlow()

    fun quickWorkoutFinished(sessionId: Int) {
        _finishedQuickWorkout.value = sessionId
    }

    fun consumeFinishedQuickWorkout() {
        _finishedQuickWorkout.value = null
    }

    private val _created = MutableStateFlow<RoutineFromWorkoutResult?>(null)

    /** The routine just made from a workout: its page offers to undo it, once. */
    val created: StateFlow<RoutineFromWorkoutResult?> = _created.asStateFlow()

    fun routineCreated(result: RoutineFromWorkoutResult) {
        _created.value = result
    }

    fun consumeCreated() {
        _created.value = null
    }
}

/** A workout that can be made into a routine, as the list of them shows it. */
data class RoutineSourceWorkout(
    val sessionId: Int,
    val timestamp: Long,
    val title: WorkoutTitle,
    val exerciseNames: List<String>,
    val exercises: Int,
    val sets: Int
)

/** The routine the sheet is about to create: from which workout, its suggested name and its exercises. */
data class RoutineFromWorkoutDraft(
    val sessionId: Int,
    val timestamp: Long,
    val suggestedName: String,
    val exercises: List<Pair<RoutineExerciseDraft, ExerciseEntity?>>
)

/** What the sheets of [RoutineFromWorkoutHost] show and do. */
class RoutineFromWorkoutState(
    private val workoutRepository: WorkoutRepository,
    private val scope: CoroutineScope
) {
    private val _draft = MutableStateFlow<RoutineFromWorkoutDraft?>(null)
    val draft: StateFlow<RoutineFromWorkoutDraft?> = _draft.asStateFlow()

    /** The quick workouts to pick from while that list is open; null when it is closed. */
    private val _sources = MutableStateFlow<List<RoutineSourceWorkout>?>(null)
    val sources: StateFlow<List<RoutineSourceWorkout>?> = _sources.asStateFlow()

    private val _creating = MutableStateFlow(false)
    val creating: StateFlow<Boolean> = _creating.asStateFlow()

    fun open(sessionId: Int) {
        scope.launch {
            val details = workoutRepository.getSessionWithDetails(sessionId).first() ?: return@launch
            val drafts = workoutRepository.routineDraftsOf(sessionId)
            if (drafts.isEmpty()) return@launch
            val exercises = workoutRepository.getExercisesById().first()
            _sources.value = null
            _draft.value = RoutineFromWorkoutDraft(
                sessionId = sessionId,
                timestamp = details.session.timestamp,
                suggestedName = details.session.noteSessione?.trim().orEmpty(),
                exercises = drafts.map { it to exercises[it.exerciseId] }
            )
        }
    }

    fun openPicker() {
        scope.launch {
            _sources.value = workoutRepository.getAllSessionsWithDetails().first()
                .filter { it.plan.isSystemPlan && it.session.isFinished && (it.sets.isNotEmpty() || it.cardio.isNotEmpty()) }
                .sortedByDescending { it.session.timestamp }
                .map { details ->
                    val strength = details.sets.map { it.exercise.nome to it.setLog.ordineEsercizio }
                    val cardio = details.cardio.map { it.categoria to it.ordineEsercizio }
                    val runs = (strength + cardio).distinct().sortedBy { it.second }
                    RoutineSourceWorkout(
                        sessionId = details.session.id,
                        timestamp = details.session.timestamp,
                        title = details.title,
                        exerciseNames = runs.map { it.first }.distinct(),
                        exercises = runs.size,
                        sets = details.sets.count { !it.setLog.isWarmup } + details.cardio.size
                    )
                }
        }
    }

    suspend fun canSave(sessionId: Int): Boolean = workoutRepository.routineDraftsOf(sessionId).isNotEmpty()

    fun dismiss() {
        _draft.value = null
        _sources.value = null
    }

    fun create(name: String, onCreated: (RoutineFromWorkoutResult) -> Unit) {
        val draft = _draft.value ?: return
        if (_creating.value || name.isBlank()) return
        _creating.value = true
        scope.launch {
            val result = runCatching { workoutRepository.createRoutineFromWorkout(draft.sessionId, name) }.getOrNull()
            _creating.value = false
            _draft.value = null
            if (result != null) onCreated(result)
        }
    }

    suspend fun undo(result: RoutineFromWorkoutResult) = workoutRepository.undoRoutineFromWorkout(result)
}

/**
 * Lives over the tabs: offers to save a quick workout just finished, and holds the list of quick workouts and the
 * "save as routine" sheet, whichever screen asked for them ([RoutineFromWorkoutRequests]).
 */
@Composable
fun RoutineFromWorkoutHost(
    state: RoutineFromWorkoutState,
    languageCode: String,
    onOpenRoutine: (planId: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val draft by state.draft.collectAsState()
    val sources by state.sources.collectAsState()
    val colors = rememberRedesignColors()
    val snackbar = remember { SnackbarHostState() }
    val savedText = stringResource(Res.string.workout_saved)
    val saveText = stringResource(Res.string.save_as_routine)

    LaunchedEffect(state) {
        RoutineFromWorkoutRequests.requests.collect { request ->
            when (request) {
                is RoutineFromWorkoutRequests.Request.Save -> state.open(request.sessionId)
                RoutineFromWorkoutRequests.Request.Pick -> state.openPicker()
            }
        }
    }
    LaunchedEffect(state) {
        // Collected, not keyed on the value: taking it back must not cancel the snackbar on screen
        RoutineFromWorkoutRequests.finishedQuickWorkout.collect { finished ->
            val sessionId = finished ?: return@collect
            RoutineFromWorkoutRequests.consumeFinishedQuickWorkout()
            // Nothing done, nothing to keep
            if (!state.canSave(sessionId)) return@collect
            val result = snackbar.showSnackbar(savedText, actionLabel = saveText, withDismissAction = true, duration = SnackbarDuration.Long)
            if (result == SnackbarResult.ActionPerformed) state.open(sessionId)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        RedesignSnackbarHost(
            state = snackbar,
            colors = colors,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = navBarBottomClearance())
        )
    }

    sources?.let { list ->
        RoutineSourcePickerSheet(
            sources = list,
            languageCode = languageCode,
            colors = colors,
            onPick = { state.open(it.sessionId) },
            onDismiss = state::dismiss
        )
    }
    draft?.let { current ->
        val creating by state.creating.collectAsState()
        SaveAsRoutineSheet(
            draft = current,
            languageCode = languageCode,
            colors = colors,
            creating = creating,
            onCreate = { name ->
                state.create(name) { result ->
                    RoutineFromWorkoutRequests.routineCreated(result)
                    onOpenRoutine(result.planId)
                }
            },
            onDismiss = state::dismiss
        )
    }
}

@Composable
private fun SaveAsRoutineSheet(
    draft: RoutineFromWorkoutDraft,
    languageCode: String,
    colors: RedesignColors,
    creating: Boolean,
    onCreate: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by rememberSaveable(draft.sessionId) { mutableStateOf(draft.suggestedName) }
    val exercises = draft.exercises.map { it.first }
    RedesignSheet(
        colors = colors,
        onDismiss = onDismiss,
        header = {
            SheetTitle(
                stringResource(Res.string.save_as_routine),
                stringResource(Res.string.routine_from_workout_of, dateInSentence(draft.timestamp, languageCode)), colors
            )
        },
        footer = { close ->
            SheetButton(stringResource(Res.string.cancel), colors, Modifier.weight(1f), height = 56.dp, onClick = close)
            SheetButton(
                stringResource(Res.string.create_routine), colors, Modifier.weight(1f), icon = Icons.Rounded.Check, main = true,
                enabled = name.isNotBlank() && !creating
            ) { onCreate(name) }
        },
        spacing = 8.dp
    ) {
        FieldLabel(stringResource(Res.string.routine_name), colors)
        RedesignField(name, { name = it }, stringResource(Res.string.routine_name), colors)
        MovesNotice(colors, Modifier.padding(top = 4.dp))
        FieldLabel(
            pluralStringResource(Res.plurals.routine_from_exercises, exercises.size, exercises.size) + " · " +
                RoutineFromWorkout.setCount(exercises).let { pluralStringResource(Res.plurals.routine_from_sets, it, it) },
            colors, Modifier.padding(top = 4.dp)
        )
        DraftList(draft.exercises, languageCode, colors)
    }
}

/** What saving the workout does to it: it becomes the first workout of the new routine. */
@Composable
private fun MovesNotice(colors: RedesignColors, modifier: Modifier) {
    Row(
        modifier = modifier.fillMaxWidth().background(colors.rowBackground, RoundedCornerShape(28.dp)).padding(horizontal = 12.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(Modifier.size(32.dp).background(colors.track, CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Link, contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                stringResource(Res.string.routine_from_moves_title), fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on
            )
            Text(
                stringResource(Res.string.routine_from_moves_body), fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium,
                color = colors.onVariant
            )
        }
    }
}

/** The exercises, a card each; those of a superset share one under its label. */
@Composable
private fun DraftList(exercises: List<Pair<RoutineExerciseDraft, ExerciseEntity?>>, languageCode: String, colors: RedesignColors) {
    val groups = remember(exercises) {
        val result = mutableListOf<List<IndexedValue<Pair<RoutineExerciseDraft, ExerciseEntity?>>>>()
        exercises.withIndex().forEach { item ->
            val key = item.value.first.supersetKey
            val last = result.lastOrNull()
            if (key != null && last != null && last.last().value.first.supersetKey == key) {
                result[result.lastIndex] = last + item
            } else {
                result.add(listOf(item))
            }
        }
        result
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        groups.forEach { group ->
            Column(
                modifier = Modifier.fillMaxWidth().background(colors.rowBackground, RoundedCornerShape(28.dp)).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (group.size > 1) Row(
                    modifier = Modifier.border(1.dp, colors.accent.copy(alpha = 0.45f), CircleShape).padding(horizontal = 10.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Link, contentDescription = null, tint = colors.accent, modifier = Modifier.size(14.dp))
                    Text(stringResource(Res.string.superset), fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Bold, color = colors.accent)
                }
                group.forEach { (position, item) -> DraftRow(position + 1, item.first, item.second, languageCode, colors) }
            }
        }
    }
}

@Composable
private fun DraftRow(number: Int, draft: RoutineExerciseDraft, exercise: ExerciseEntity?, languageCode: String, colors: RedesignColors) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(40.dp).background(colors.tile, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
            Text("$number", fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.onTile, maxLines = 1)
        }
        Column(Modifier.weight(1f)) {
            Text(
                exercise?.let { ExerciseTranslations.translate(it.nome, languageCode) }.orEmpty(),
                fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on, maxLines = 2, overflow = TextOverflow.Ellipsis
            )
            Text(draftDetail(draft), fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold, color = colors.onVariant)
            if (draft.warmupsLeftOut > 0) Text(
                pluralStringResource(Res.plurals.routine_from_warmups, draft.warmupsLeftOut, draft.warmupsLeftOut),
                fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, color = colors.onVariant
            )
        }
    }
}

/** "4 × 10-8-7-6 · rest 2:00", "3 × 45 s", "Cardio · 20 min · 2.5 km". */
@Composable
private fun draftDetail(draft: RoutineExerciseDraft): String {
    if (draft.isCardio) {
        val time = draft.durationSeconds?.let { minutesText(it) }
        val timed = if (draft.sets > 1) listOfNotNull("${draft.sets} ×", time).joinToString(" ") else time
        return listOfNotNull(stringResource(Res.string.routine_from_cardio), timed, draft.distanceKm?.let { kmText(it) })
            .joinToString(" · ")
    }
    val reps = when (draft.exerciseType) {
        TIME_AND_WEIGHT -> "${draft.durationSeconds ?: 0} s"
        TIME_AND_REPS -> "${draft.repsTarget} / ${draft.durationSeconds ?: 0} s"
        else -> RepRange.of(draft.repsTarget.toIntOrNull(), draft.repsMax)?.text ?: draft.repsTarget
    }
    return "${draft.sets} × $reps · " + stringResource(Res.string.routine_from_rest, restText(draft.restSeconds))
}

/** The full date inside a sentence: weekdays are not capitalised there in Italian, Spanish, French and Portuguese. */
private fun dateInSentence(timestamp: Long, languageCode: String): String {
    val date = fullDate(timestamp)
    return if (languageCode in setOf("it", "es", "fr", "pt")) date.replaceFirstChar { it.lowercase() } else date
}

private fun restText(seconds: Int): String = "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"

private fun kmText(km: Float): String {
    val tenths = kotlin.math.round(km * 10).toInt()
    return if (tenths % 10 == 0) "${tenths / 10} km" else "${tenths / 10}.${tenths % 10} km"
}

private fun minutesText(seconds: Int): String =
    if (seconds % 60 == 0) "${seconds / 60} min" else "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')} min"

@Composable
private fun RoutineSourcePickerSheet(
    sources: List<RoutineSourceWorkout>,
    languageCode: String,
    colors: RedesignColors,
    onPick: (RoutineSourceWorkout) -> Unit,
    onDismiss: () -> Unit
) {
    RedesignSheet(
        colors = colors,
        onDismiss = onDismiss,
        header = { SheetTitle(stringResource(Res.string.new_routine), stringResource(Res.string.routine_from_pick_title), colors) }
    ) {
        Text(
            stringResource(if (sources.isEmpty()) Res.string.routine_from_pick_empty else Res.string.routine_from_pick_hint),
            fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium, color = colors.onVariant, modifier = Modifier.padding(horizontal = 8.dp)
        )
        if (sources.isNotEmpty()) SheetRows(colors) {
            sources.forEachIndexed { index, source ->
                if (index > 0) SheetRowSeparator(colors, inset = 16.dp)
                SourceRow(source, languageCode, colors) { onPick(source) }
            }
        }
    }
}

@Composable
private fun SourceRow(source: RoutineSourceWorkout, languageCode: String, colors: RedesignColors, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().redesignPress(role = Role.Button, onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                source.title.displayText(), fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Text(fullDate(source.timestamp), fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium, color = colors.onVariant)
            Text(
                source.exerciseNames.joinToString(", ") { ExerciseTranslations.translate(it, languageCode) },
                fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium, color = colors.onVariant, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Text(
                pluralStringResource(Res.plurals.routine_from_exercises, source.exercises, source.exercises) + " · " +
                    pluralStringResource(Res.plurals.routine_from_sets, source.sets, source.sets),
                fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Bold, color = colors.accent
            )
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.onVariant, modifier = Modifier.size(22.dp))
    }
}

/** "From a quick workout" on top of the New routine sheet, then "or from scratch" above the empty form. */
@Composable
internal fun RoutineFromWorkoutOption(colors: RedesignColors, onClick: () -> Unit) {
    val shape = RoundedCornerShape(28.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .redesignButton(shape, colors.rowBackground, border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.45f)), onClick = onClick)
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(48.dp).background(colors.track, RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.History, contentDescription = null, tint = colors.accent, modifier = Modifier.size(24.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(stringResource(Res.string.routine_from_option_title), fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold, color = colors.on)
            Text(
                stringResource(Res.string.routine_from_option_body), fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium,
                color = colors.onVariant
            )
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.onVariant, modifier = Modifier.size(22.dp))
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.weight(1f).height(1.dp).background(colors.separator))
        Text(
            stringResource(Res.string.routine_from_or_scratch), fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold,
            color = colors.onVariant
        )
        Box(Modifier.weight(1f).height(1.dp).background(colors.separator))
    }
}
