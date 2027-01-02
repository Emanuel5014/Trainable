package com.emanuel5014.trainable.ui.util

import kotlinx.datetime.DayOfWeek

/** The one-letter name of [day] in the app's language ("L" for Monday in Italian). */
expect fun narrowDayName(day: DayOfWeek): String

/** The short name of [day] in the app's language, as the locale writes it ("lun", "Mon"). */
expect fun shortDayName(day: DayOfWeek): String

/** The standalone month name ([month] is 1..12), first letter uppercased ("Novembre"). */
expect fun monthName(month: Int): String

/** The short month name ([month] is 1..12) as it is written next to a day number ("nov", "Nov."). */
expect fun shortMonthName(month: Int): String

/**
 * The full date of [timestampMillis] in the device time zone, as the language writes it, first letter uppercased
 * ("Lunedì 2 novembre 2026", "Montag, 2. November 2026").
 */
expect fun fullDate(timestampMillis: Long): String

/** The time of [timestampMillis] in the device time zone, as the language writes it ("18:32", "6:32 PM"). */
expect fun clockTime(timestampMillis: Long): String
