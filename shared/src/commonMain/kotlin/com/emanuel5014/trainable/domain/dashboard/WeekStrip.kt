package com.emanuel5014.trainable.domain.dashboard

import com.emanuel5014.trainable.data.local.entity.WorkoutSessionEntity
import com.emanuel5014.trainable.domain.session.DeloadRules
import com.emanuel5014.trainable.domain.weekStartDate
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** A day of the Dashboard's week: trained when a finished workout that counts for the goal started on it. */
data class WeekDay(val date: LocalDate, val trained: Boolean, val isToday: Boolean)

object WeekStrip {
    /** The seven days of [today]'s week from [firstDay], each marked trained or not with the weekly-goal rules. */
    fun days(
        today: LocalDate,
        firstDay: DayOfWeek,
        sessions: List<WorkoutSessionEntity>,
        zone: TimeZone,
        deloadCounts: Boolean
    ): List<WeekDay> {
        val start = weekStartDate(today, firstDay)
        val trained = sessions
            .filter { it.isFinished && DeloadRules.countsAsTrained(it, deloadCounts) }
            .mapTo(HashSet()) { Instant.fromEpochMilliseconds(it.timestamp).toLocalDateTime(zone).date }
        return (0 until 7).map { offset ->
            val date = start.plus(offset, DateTimeUnit.DAY)
            WeekDay(date, date in trained, date == today)
        }
    }
}
