package com.emanuel5014.trainable.ui.screens.history

import androidx.compose.runtime.Composable
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.confirm
import com.emanuel5014.trainable.sharedui.resources.select_date_range
import com.emanuel5014.trainable.ui.redesign.RangeCalendarDialog
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import org.jetbrains.compose.resources.stringResource

/**
 * The calendar that picks a range of days, for the history filters and the CSV export: [onPicked] gets the first and the
 * last millisecond of the range in the phone's time zone (see [pickedDaysRange]).
 */
@Composable
fun HistoryDateRangeDialog(onDismiss: () -> Unit, onPicked: (from: Long, to: Long) -> Unit) = RangeCalendarDialog(
    stringResource(Res.string.select_date_range), stringResource(Res.string.confirm), rememberRedesignColors(), onDismiss
) { first, last ->
    fun utc(day: LocalDate) = day.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()
    val (from, to) = pickedDaysRange(utc(first), utc(last))
    onPicked(from, to)
    onDismiss()
}
