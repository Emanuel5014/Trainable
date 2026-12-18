package com.emanuel5014.trainable.ui.screens.history

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.cancel
import com.emanuel5014.trainable.sharedui.resources.edit_date
import com.emanuel5014.trainable.sharedui.resources.hours
import com.emanuel5014.trainable.sharedui.resources.minutes
import com.emanuel5014.trainable.sharedui.resources.rename_workout
import com.emanuel5014.trainable.sharedui.resources.save
import com.emanuel5014.trainable.sharedui.resources.session_details
import com.emanuel5014.trainable.sharedui.resources.workout_duration
import com.emanuel5014.trainable.ui.redesign.DayCalendarDialog
import com.emanuel5014.trainable.ui.redesign.IntStrip
import com.emanuel5014.trainable.ui.redesign.RedesignField
import com.emanuel5014.trainable.ui.redesign.RedesignPickField
import com.emanuel5014.trainable.ui.redesign.RedesignSheet
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.SheetLabel
import com.emanuel5014.trainable.ui.redesign.SheetRowSeparator
import com.emanuel5014.trainable.ui.redesign.SheetRows
import com.emanuel5014.trainable.ui.redesign.SheetTitle
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import kotlin.time.Instant
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource

private const val Minute = 60_000L
private const val Hour = 60 * Minute

/** The name, the day and the length of a workout. What is left as it was stays exactly as stored, down to the seconds. */
@Composable
internal fun SessionDetailsSheet(
    currentName: String,
    /** Shown in the empty name field: what the workout is called when it has no name of its own. */
    namePlaceholder: String,
    currentTimestamp: Long,
    currentDurationMs: Long?,
    onDismiss: () -> Unit,
    onConfirm: (newName: String, newTimestamp: Long, newDurationMs: Long?) -> Unit
) {
    val colors = rememberRedesignColors()
    val zone = remember { TimeZone.currentSystemDefault() }
    val moment = remember { Instant.fromEpochMilliseconds(currentTimestamp).toLocalDateTime(zone) }
    val startHours = ((currentDurationMs ?: 0L) / Hour).toInt()
    val startMinutes = ((currentDurationMs ?: 0L) % Hour / Minute).toInt()
    var name by remember { mutableStateOf(currentName) }
    var day by remember { mutableStateOf(moment.date) }
    var hours by remember { mutableIntStateOf(startHours) }
    var minutes by remember { mutableIntStateOf(startMinutes) }
    var pickingDay by remember { mutableStateOf(false) }
    // Another day, the same time of day
    val timestamp = if (day == moment.date) currentTimestamp else LocalDateTime(day, moment.time).toInstant(zone).toEpochMilliseconds()

    RedesignSheet(
        colors, onDismiss,
        header = { SheetTitle(stringResource(Res.string.session_details), colors) },
        footer = { close ->
            SheetButton(stringResource(Res.string.cancel), colors, Modifier.weight(1f), height = 52.dp, onClick = close)
            SheetButton(stringResource(Res.string.save), colors, Modifier.weight(1f), main = true) {
                val length = if (hours == startHours && minutes == startMinutes) currentDurationMs else (hours * Hour + minutes * Minute).takeIf { it > 0 }
                onConfirm(name, timestamp, length)
            }
        }
    ) { _ ->
        RedesignField(
            name, { name = it }, stringResource(Res.string.rename_workout), colors, placeholder = namePlaceholder, labelInside = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
        )
        RedesignPickField(
            stringResource(Res.string.edit_date), remember(timestamp) { formatSessionDate(timestamp, longMonth = true) }, colors, Modifier.fillMaxWidth()
        ) { pickingDay = true }
        SheetLabel(stringResource(Res.string.workout_duration), colors, Modifier.padding(top = 4.dp))
        SheetRows(colors) {
            IntStrip(stringResource(Res.string.hours), hours, 0..23, colors) { hours = it }
            SheetRowSeparator(colors, inset = 16.dp)
            IntStrip(stringResource(Res.string.minutes), minutes, 0..59, colors) { minutes = it }
        }
    }
    if (pickingDay) DayCalendarDialog(stringResource(Res.string.edit_date), day, colors, onDismiss = { pickingDay = false }) {
        day = it
        pickingDay = false
    }
}
