package com.emanuel5014.trainable.ui.components

import com.emanuel5014.trainable.sharedui.resources.`when`
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SyncAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.data.local.entity.ExerciseEntity
import com.emanuel5014.trainable.domain.exercise.CardioEntryValues
import com.emanuel5014.trainable.domain.exercise.CardioHistory
import com.emanuel5014.trainable.domain.exercise.DurationDigits
import com.emanuel5014.trainable.domain.exercise.ExerciseTraits
import com.emanuel5014.trainable.domain.exercise.SuggestedExercise
import com.emanuel5014.trainable.domain.rpe.RpeScale
import com.emanuel5014.trainable.platform.formatLocalDecimals
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.cardio_entry_label
import com.emanuel5014.trainable.sharedui.resources.cardio_missing_values
import com.emanuel5014.trainable.sharedui.resources.cardio_name_used_by_deleted_strength
import com.emanuel5014.trainable.sharedui.resources.cardio_remove_set
import com.emanuel5014.trainable.sharedui.resources.change
import com.emanuel5014.trainable.sharedui.resources.compare_pace
import com.emanuel5014.trainable.sharedui.resources.delete
import com.emanuel5014.trainable.sharedui.resources.distance
import com.emanuel5014.trainable.sharedui.resources.duration
import com.emanuel5014.trainable.sharedui.resources.edit
import com.emanuel5014.trainable.sharedui.resources.remove_set_confirm
import com.emanuel5014.trainable.sharedui.resources.routine_notes
import com.emanuel5014.trainable.sharedui.resources.save
import com.emanuel5014.trainable.sharedui.resources.set_number
import com.emanuel5014.trainable.sharedui.resources.speed
import com.emanuel5014.trainable.sharedui.resources.today
import com.emanuel5014.trainable.ui.redesign.ClockStrip
import com.emanuel5014.trainable.ui.redesign.DayCalendarDialog
import com.emanuel5014.trainable.ui.redesign.DecimalStrip
import com.emanuel5014.trainable.ui.redesign.FieldProblem
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignConfirm
import com.emanuel5014.trainable.ui.redesign.RedesignField
import com.emanuel5014.trainable.ui.redesign.RedesignSheet
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.SheetRoundButton
import com.emanuel5014.trainable.ui.redesign.SheetRow
import com.emanuel5014.trainable.ui.redesign.SheetRowSeparator
import com.emanuel5014.trainable.ui.redesign.SheetRows
import com.emanuel5014.trainable.ui.redesign.SheetTitle
import com.emanuel5014.trainable.ui.redesign.TimeWheelDialog
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.util.DateFormatter
import com.emanuel5014.trainable.ui.util.fullDate
import com.emanuel5014.trainable.util.DistanceUnitConverter
import kotlin.math.roundToInt
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.flow.filter
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource

/** Where the cardio entry sheet was opened from; it decides what the sheet shows (spec 6.2). */
enum class CardioEntryMode { ADD_FROM_HISTORY, ADD_TO_WORKOUT, EDIT_SET }

/**
 * What the sheet gives back. [timestamp] only from History (the moment chosen, never in the future), [rpe] only when
 * editing a set (the set's own value when the scale is off).
 */
data class CardioEntry(val seconds: Int, val distanceKm: Float, val timestamp: Long?, val note: String?, val rpe: Float?)

/** The furthest the distance strip slides to; a longer one is typed. */
private const val FarthestSlid = 100f
private const val FarthestTyped = 9999f

/**
 * The sheet that logs or edits one cardio set of [exercise]: duration and distance strips, pace and speed, a note, the
 * day and time from History, the RPE when a set is edited. The distance is shown in [distanceUnit] ("km" or "mi") and
 * given back in km; a value left as it was opened comes back exactly as stored.
 */
@Composable
fun CardioEntrySheet(
    exercise: ExerciseEntity,
    mode: CardioEntryMode,
    initial: CardioEntry?,
    distanceUnit: String,
    rpeScale: RpeScale?,
    languageCode: String,
    onChangeExercise: (() -> Unit)?,
    onSave: (CardioEntry) -> Unit,
    onDismiss: () -> Unit,
    /** The name shown as title; [exercise]'s translated name when null (a set passes `CardioNames.of`). */
    title: String? = null,
    /** Editing a set: removes it (null when it is the only set of its exercise). */
    onDelete: (() -> Unit)? = null,
    /** Editing a set of an exercise done in several sets: its number, shown above the title. */
    setNumber: Int? = null
) {
    val colors = rememberRedesignColors()
    // Deleting a set asks first, as it does in the open workout
    var confirmDelete by remember { mutableStateOf(false) }
    val zone = remember { TimeZone.currentSystemDefault() }
    val separator = remember { formatLocalDecimals(1.5, 1).getOrElse(1) { '.' } }

    var digits by remember { mutableStateOf(DurationDigits.digitsOf(initial?.seconds ?: 0)) }
    var distanceText by remember {
        mutableStateOf(CardioEntryValues.distanceText(DistanceUnitConverter.toDisplay(initial?.distanceKm ?: 0f, distanceUnit), separator))
    }
    var note by remember { mutableStateOf(initial?.note.orEmpty()) }
    var rpe by remember { mutableStateOf(initial?.rpe) }
    // The day picked (UTC midnight) and the time; null = now
    var pickedMoment by remember { mutableStateOf(initial?.timestamp?.let { PickedMoment.of(it, zone) }) }
    var showMissing by remember { mutableStateOf(false) }
    var pickingDay by remember { mutableStateOf(false) }
    var pendingDay by remember { mutableStateOf<LocalDate?>(null) }

    // A value left as it was opened is saved exactly as stored (the strips show 3 decimals and cap at 99:59:59);
    // the distance is compared in the unit shown, so km never go through miles and back when untouched
    val read = CardioEntryValues.read(digits, distanceText, initial?.seconds, initial?.distanceKm, separator, distanceUnit)
    val seconds = read.seconds
    val km = read.km
    val missing = CardioEntryValues.isMissing(read, editing = mode == CardioEntryMode.EDIT_SET)

    RedesignSheet(
        colors, onDismiss,
        header = { close ->
            SheetTitle(
                eyebrow = when {
                    mode != CardioEntryMode.EDIT_SET -> stringResource(Res.string.cardio_entry_label)
                    setNumber != null -> stringResource(Res.string.set_number, setNumber)
                    else -> stringResource(Res.string.edit)
                },
                title = title ?: ExerciseTranslations.translate(exercise.nome, languageCode), colors = colors
            )
        },
        footer = { close ->
            if (onDelete != null && mode == CardioEntryMode.EDIT_SET) {
                SheetRoundButton(Icons.Outlined.Delete, stringResource(Res.string.cardio_remove_set), colors, danger = true) { confirmDelete = true }
            }
            SheetButton(stringResource(Res.string.save), colors, Modifier.weight(1f), Icons.Rounded.Check, main = true) {
                if (missing) showMissing = true else {
                    val now = Clock.System.now().toEpochMilliseconds()
                    onSave(
                        CardioEntry(
                            seconds = seconds,
                            distanceKm = km,
                            timestamp = if (mode == CardioEntryMode.ADD_FROM_HISTORY) {
                                pickedMoment?.let { CardioEntryValues.timestampOf(it.dateMillis, it.hour, it.minute, zone, now) } ?: now
                            } else null,
                            note = note.trim().ifBlank { null },
                            rpe = if (mode == CardioEntryMode.EDIT_SET) rpe else null
                        )
                    )
                }
            }
        }
    ) {
        if (onChangeExercise != null && mode != CardioEntryMode.EDIT_SET) {
            SheetButton(stringResource(Res.string.change), colors, icon = Icons.Rounded.SyncAlt, height = 40.dp, onClick = onChangeExercise)
        }
        if (mode == CardioEntryMode.ADD_FROM_HISTORY) {
            val moment = pickedMoment?.timestamp(zone) ?: Clock.System.now().toEpochMilliseconds()
            SheetRows(colors) {
                SheetRow(Icons.Rounded.Schedule, stringResource(Res.string.`when`), colors, filled = true, value = momentText(moment, zone)) { pickingDay = true }
            }
        }
        SheetRows(colors) {
            ClockStrip(stringResource(Res.string.duration), DurationDigits.seconds(digits), colors) {
                digits = DurationDigits.digitsOf(it)
                showMissing = false
            }
            SheetRowSeparator(colors, inset = 16.dp)
            DecimalStrip(
                stringResource(Res.string.distance), CardioEntryValues.parseDistance(distanceText), 0f..FarthestSlid, 0.05f, colors,
                unit = distanceUnitLabel(distanceUnit), typeUpTo = FarthestTyped, near = 0.0004f, format = ::distanceOnStrip
            ) {
                distanceText = CardioEntryValues.distanceText(it, separator)
                showMissing = false
            }
        }
        if (showMissing && missing) FieldProblem(stringResource(Res.string.cardio_missing_values)) else PaceLine(seconds, km, distanceUnit, colors)
        RedesignField(
            note, { note = it }, stringResource(Res.string.routine_notes), colors, labelInside = true, singleLine = false, minLines = 2,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
        )
        if (mode == CardioEntryMode.EDIT_SET && rpeScale != null) RpeSelector(rpe, { rpe = it }, rpeScale)
    }

    if (confirmDelete) RedesignConfirm(
        stringResource(Res.string.cardio_remove_set), stringResource(Res.string.remove_set_confirm), stringResource(Res.string.delete), colors,
        onDismiss = { confirmDelete = false }, danger = true
    ) {
        confirmDelete = false
        onDelete?.invoke()
    }
    if (pickingDay) DayCalendarDialog(
        stringResource(Res.string.`when`), pickedMoment?.date ?: Clock.System.now().toLocalDateTime(zone).date, colors, onDismiss = { pickingDay = false }
    ) {
        pendingDay = it
        pickingDay = false
    }
    pendingDay?.let { day ->
        val start = pickedMoment ?: PickedMoment.of(Clock.System.now().toEpochMilliseconds(), zone)
        TimeWheelDialog(
            stringResource(Res.string.`when`), fullDate(day.atStartOfDayIn(zone).toEpochMilliseconds()), start.hour, start.minute, colors,
            onDismiss = { pendingDay = null }
        ) { hour, minute ->
            pickedMoment = PickedMoment(day.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds(), hour, minute)
            pendingDay = null
        }
    }
}

/** "5,20", or every decimal of a distance typed to the metre; a plain 0 for none. */
internal fun distanceOnStrip(value: Float): String {
    val thousandths = (value * 1000).roundToInt()
    return if (thousandths == 0) "0" else formatLocalDecimals(thousandths / 1000.0, if (thousandths % 10 == 0) 2 else 3)
}

/** "Today, 18:40", or the day in full. */
@Composable
private fun momentText(timestamp: Long, zone: TimeZone): String {
    val today = stringResource(Res.string.today).replaceFirstChar { it.uppercase() }
    return remember(timestamp, today) {
        val local = Instant.fromEpochMilliseconds(timestamp).toLocalDateTime(zone)
        val day = if (local.date == Clock.System.now().toLocalDateTime(zone).date) today else DateFormatter.formatShort(timestamp)
        "$day, ${local.hour.toString().padStart(2, '0')}:${local.minute.toString().padStart(2, '0')}"
    }
}

/** "Pace 6:12 /km · Speed 9.7 km/h", once there are both a time and a distance. */
@Composable
internal fun PaceLine(seconds: Int, km: Float, distanceUnit: String, colors: RedesignColors, modifier: Modifier = Modifier) {
    val pace = DistanceUnitConverter.paceSeconds(seconds, km, distanceUnit) ?: return
    val speed = CardioHistory.speedKmh(seconds, km) ?: return
    val value = SpanStyle(color = colors.on, fontWeight = FontWeight.Bold)
    Row(
        modifier.padding(horizontal = 12.dp).semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.Speed, contentDescription = null, tint = colors.on, modifier = Modifier.size(18.dp))
        Text(
            buildAnnotatedString {
                append(stringResource(Res.string.compare_pace) + " ")
                withStyle(value) { append(DurationDigits.format(pace) + " /" + distanceUnitLabel(distanceUnit)) }
                append(" · " + stringResource(Res.string.speed) + " ")
                withStyle(value) { append(speedValueText(speed, distanceUnit)) }
            },
            fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium, color = colors.onVariant
        )
    }
}

/** A day (UTC midnight) and a time of day. */
private data class PickedMoment(val dateMillis: Long, val hour: Int, val minute: Int) {
    val date: LocalDate get() = Instant.fromEpochMilliseconds(dateMillis).toLocalDateTime(TimeZone.UTC).date

    fun timestamp(zone: TimeZone): Long =
        CardioEntryValues.timestampOf(dateMillis, hour, minute, zone, Clock.System.now().toEpochMilliseconds())

    companion object {
        fun of(timestamp: Long, zone: TimeZone): PickedMoment {
            val local = Instant.fromEpochMilliseconds(timestamp).toLocalDateTime(zone)
            return PickedMoment(CardioEntryValues.pickerDateOf(timestamp, zone), local.hour, local.minute)
        }
    }
}

/**
 * Adding a cardio: the cardio picker (cardio only, suggestions on top), then [CardioEntrySheet]. "Change" on the sheet
 * opens the picker again over it and keeps what was typed. With [initialExercise] the sheet opens at once.
 * "Create cardio exercise" refuses a name [isNameOfHiddenNonCardio] says belongs to a hidden exercise that is not a
 * cardio: that exercise is left as it is and the form stays open with the reason.
 */
@Composable
fun CardioAddFlow(
    mode: CardioEntryMode,
    exercises: List<ExerciseEntity>,
    languageCode: String,
    loadSuggestions: suspend () -> List<SuggestedExercise>,
    onAddCustomExercise: (String, String, ExerciseTraits, (ExerciseEntity) -> Unit) -> Unit,
    isNameOfHiddenNonCardio: suspend (String) -> Boolean,
    onSave: (ExerciseEntity, CardioEntry) -> Unit,
    onDismiss: () -> Unit,
    initialExercise: ExerciseEntity? = null,
    distanceUnit: String = LocalDistanceUnit.current
) {
    var exercise by remember { mutableStateOf(initialExercise) }
    var showPicker by remember { mutableStateOf(initialExercise == null) }
    val suggestions by produceState(emptyList<SuggestedExercise>()) { value = loadSuggestions() }
    val usedByDeletedStrength = stringResource(Res.string.cardio_name_used_by_deleted_strength)
    val cardio = remember(exercises, languageCode) {
        exercises
            .filter { !it.isDeleted && it.categoria.equals(CARDIO, ignoreCase = true) }
            .sortedBy { ExerciseTranslations.translate(it.nome, languageCode).lowercase() }
    }

    exercise?.let { current ->
        CardioEntrySheet(
            exercise = current,
            mode = mode,
            initial = null,
            distanceUnit = distanceUnit,
            rpeScale = null,
            languageCode = languageCode,
            onChangeExercise = { showPicker = true },
            onSave = { entry -> onSave(current, entry) },
            onDismiss = onDismiss
        )
    }

    if (showPicker) {
        ExercisePickerBottomSheet(
            exercises = cardio,
            categories = listOf(CARDIO),
            onExerciseSelected = {
                showPicker = false
                // Never anything but a cardio: "create" refuses the name of a hidden strength exercise (refuseNewExercise)
                if (it.categoria.equals(CARDIO, ignoreCase = true)) exercise = it
                else if (exercise == null) onDismiss()
            },
            onAddCustomExercise = onAddCustomExercise,
            // After a pick the picker dismisses itself too: by then it is already closed here, so nothing runs twice
            onDismiss = {
                if (showPicker) {
                    showPicker = false
                    if (exercise == null) onDismiss()
                }
            },
            languageCode = languageCode,
            lockedCategory = CARDIO,
            suggested = suggestions,
            refuseNewExercise = { name -> usedByDeletedStrength.takeIf { isNameOfHiddenNonCardio(name) } }
        )
    }
}

private const val CARDIO = "Cardio"
