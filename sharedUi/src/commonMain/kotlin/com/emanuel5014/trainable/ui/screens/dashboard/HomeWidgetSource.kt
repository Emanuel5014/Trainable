package com.emanuel5014.trainable.ui.screens.dashboard

import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.data.local.entity.WorkoutSessionEntity
import com.emanuel5014.trainable.data.repository.AnalyticsRepository
import com.emanuel5014.trainable.data.repository.UserPreferencesRepository
import com.emanuel5014.trainable.domain.dashboard.HomeWidgetCalculator
import com.emanuel5014.trainable.domain.dashboard.HomeWidgetStats
import com.emanuel5014.trainable.data.model.HomeWidget
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus

/**
 * The figures of the statistics widgets, read from the history. The Dashboard shows the ones the user put there,
 * Statistics the others: both read them from here so they always agree.
 */
class HomeWidgetSource(
    private val analytics: AnalyticsRepository,
    private val prefs: UserPreferencesRepository,
    private val sessions: Flow<List<WorkoutSessionEntity>>,
    private val today: Flow<LocalDate>,
    /** The app's language: the Record widget names its exercise as the rest of the app does. */
    private val languageCodes: Flow<String> = flowOf("en")
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    fun stats(): Flow<HomeWidgetStats> =
        combine(today, prefs.weekStartDay, prefs.deloadCountsForGoal) { day, setting, deloadCounts ->
            Triple(day, setting, deloadCounts)
        }.distinctUntilChanged().flatMapLatest { (day, setting, deloadCounts) ->
            val zone = TimeZone.currentSystemDefault()
            val weeks = HomeWidgetCalculator.weekStarts(day, firstDayOfWeek(setting))
            val since = weeks.first().atStartOfDayIn(zone).toEpochMilliseconds()
            // The exercise trained most in the last three months keeps the Record widget steady week to week
            val recordSince = day.minus(RECORD_WINDOW_DAYS, DateTimeUnit.DAY).atStartOfDayIn(zone).toEpochMilliseconds()
            val record = analytics.getMostTrainedWeightedExercise(recordSince).distinctUntilChanged().flatMapLatest { exercise ->
                if (exercise == null) flowOf(HomeWidgetCalculator.record(null, emptyList(), null))
                else combine(
                    analytics.getRecentBestWeights(exercise.exerciseId, HomeWidgetCalculator.BARS),
                    analytics.getPersonalBestForExercise(exercise.exerciseId)
                ) { best, personalBest -> HomeWidgetCalculator.record(exercise, best, personalBest) }
            }
            combine(analytics.getVolumeHistory(since), sessions, record, languageCodes) { daily, all, recordSeries, language ->
                HomeWidgetStats(
                    mapOf(
                        HomeWidget.Volume to HomeWidgetCalculator.volume(daily, weeks, zone),
                        HomeWidget.Record to recordSeries.copy(
                            exerciseName = recordSeries.exerciseName?.let { ExerciseTranslations.translate(it, language) }
                        ),
                        HomeWidget.Duration to HomeWidgetCalculator.duration(all),
                        HomeWidget.Frequency to HomeWidgetCalculator.frequency(all, weeks, zone, deloadCounts)
                    )
                )
            }
        }

    private companion object {
        const val RECORD_WINDOW_DAYS = 90
    }
}
