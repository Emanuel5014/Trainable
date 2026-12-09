package com.emanuel5014.trainable.domain.exercise

import com.emanuel5014.trainable.domain.session.WorkoutTitle
import com.emanuel5014.trainable.data.local.entity.CardioLogEntity
import com.emanuel5014.trainable.data.local.relation.CardioSetWithSession

/**
 * What one workout did for one cardio activity. An activity done more than once in the workout (a treadmill warm-up
 * and cool-down around the lifting) is still one performance: [runs] tell the times apart.
 */
data class CardioPerformance(
    override val sessionId: Int,
    override val timestamp: Long,
    val sessionNote: String?,
    val planName: String,
    /** In the order done: by run, then by set. */
    val sets: List<CardioLogEntity>,
    /** What the workout is called: a cardio workout when it holds only cardio and has no routine. */
    override val title: WorkoutTitle = WorkoutTitle.Named(sessionNote?.takeIf { it.isNotBlank() } ?: planName),
    /** A deload workout: listed, but not a record. */
    override val isDeload: Boolean = false,
    override val routine: WorkoutTitle = WorkoutTitle.Named(planName)
) : ExerciseWorkout {
    override val hasNotes: Boolean = sets.any { !it.note.isNullOrBlank() }

    /** The sets of each run of the activity, in the order done. */
    val runs: List<List<CardioLogEntity>> = sets.groupBy { it.ordineEsercizio }.values.toList()

    val totalSeconds: Int = sets.sumOf { it.durataSecondi }

    val totalKm: Float = sets.sumOf { it.distanza.toDouble() }.toFloat()

    /** Null when the workout has no distance, or too little of it (or of time) to say anything. */
    val averageSpeedKmh: Float? = CardioHistory.speedKmh(totalSeconds, totalKm)
}

/** The personal records of a cardio activity; the ones its workouts give no value for are null. */
data class CardioRecords(
    val sessionCount: Int,
    val setCount: Int,
    val totalSeconds: Long,
    val totalKm: Float,
    val firstTimestamp: Long?,
    val lastTimestamp: Long?,
    /** Seconds of the longest workout. */
    val longestSession: RecordValue?,
    /** Kilometres of the longest-distance workout. */
    val farthestSession: RecordValue?,
    /** Km/h of the workout with the best average speed. */
    val bestSpeed: RecordValue?
) {
    /** The records each workout holds, by its session id: what the history marks on a workout's row. */
    val bySession: Map<Int, List<CardioRecordKind>> = buildMap<Int, MutableList<CardioRecordKind>> {
        fun mark(record: RecordValue?, kind: CardioRecordKind) {
            if (record != null && record.sessionId != RecordValue.NO_SESSION) getOrPut(record.sessionId) { mutableListOf() }.add(kind)
        }
        mark(longestSession, CardioRecordKind.LONGEST)
        mark(farthestSession, CardioRecordKind.FARTHEST)
        mark(bestSpeed, CardioRecordKind.BEST_SPEED)
    }
}

/** The records a cardio activity keeps, by name. */
enum class CardioRecordKind { LONGEST, FARTHEST, BEST_SPEED }

/** Every finished workout of one cardio activity, newest first, and its records. */
data class CardioHistory(
    val performances: List<CardioPerformance>,
    val records: CardioRecords
) {
    companion object {
        /** Below this a distance or a time says nothing about speed (40 m in five minutes, 600 m in twenty seconds). */
        private const val MIN_KM_FOR_SPEED = 0.1f
        private const val MIN_SECONDS_FOR_SPEED = 60

        fun speedKmh(seconds: Int, km: Float): Float? =
            if (km >= MIN_KM_FOR_SPEED && seconds >= MIN_SECONDS_FOR_SPEED) km / (seconds / 3600f) else null

        /** [rows] are the sets of the activity, the newest workout first. */
        fun of(rows: List<CardioSetWithSession>): CardioHistory {
            val bySession = LinkedHashMap<Int, MutableList<CardioSetWithSession>>()
            rows.forEach { bySession.getOrPut(it.cardio.sessionId) { mutableListOf() }.add(it) }
            val performances = bySession.values.map { group ->
                val first = group.first()
                CardioPerformance(
                    sessionId = first.cardio.sessionId,
                    timestamp = first.sessionTimestamp,
                    sessionNote = first.sessionNote,
                    planName = first.planName,
                    sets = group.map { it.cardio }.sortedWith(compareBy({ it.ordineEsercizio }, { it.numeroSerie }, { it.id })),
                    title = WorkoutTitle.of(first.sessionNote, first.planName, first.planIsSystem, hasStrength = first.sessionHasStrength, hasCardio = true),
                    isDeload = first.sessionIsDeload,
                    routine = WorkoutTitle.of(null, first.planName, first.planIsSystem, hasStrength = first.sessionHasStrength, hasCardio = true)
                )
            }
            return CardioHistory(performances, recordsOf(performances.filter { !it.isDeload }, performances))
        }

        private fun recordsOf(performances: List<CardioPerformance>, all: List<CardioPerformance>): CardioRecords {
            val timestamps = all.map { it.timestamp }
            return CardioRecords(
                sessionCount = performances.size,
                setCount = performances.sumOf { it.sets.size },
                totalSeconds = performances.sumOf { it.totalSeconds.toLong() },
                totalKm = performances.sumOf { it.totalKm.toDouble() }.toFloat(),
                firstTimestamp = timestamps.minOrNull(),
                lastTimestamp = timestamps.maxOrNull(),
                longestSession = performances.best { it.totalSeconds.toFloat() },
                farthestSession = performances.best { it.totalKm },
                bestSpeed = performances.best { it.averageSpeedKmh ?: 0f }
            )
        }

        /** The workout with the highest [score], when above zero; the more recent one wins a tie. */
        private fun List<CardioPerformance>.best(score: (CardioPerformance) -> Float): RecordValue? =
            filter { score(it) > 0f }
                .maxWithOrNull(compareBy({ score(it) }, { it.timestamp }))
                ?.let { RecordValue(score(it), it.timestamp, it.sessionId) }
    }
}
