package com.emanuel5014.trainable.domain.session

import com.emanuel5014.trainable.data.local.entity.SetLogEntity
import com.emanuel5014.trainable.data.local.entity.SetLogKind
import com.emanuel5014.trainable.data.local.entity.isSystemPlan
import com.emanuel5014.trainable.data.local.entity.kind
import com.emanuel5014.trainable.data.local.relation.SessionWithDetails
import com.emanuel5014.trainable.domain.exercise.ExerciseKind
import com.emanuel5014.trainable.domain.exercise.estimatedOneRepMaxKg

/** What the history says about a workout against the ones before it: its records and the last one of the same routine. */
object WorkoutRecords {
    /** Above this the new best is a best: below it, it is rounding. */
    private const val EPSILON = 0.01f

    /**
     * The exercises that set a record in each workout, by session id; a workout without any has no entry. A record is
     * beating the best the exercise had in all the workouts before: the estimated 1RM of a weighted exercise, the reps
     * of a set without load or in an interval, the seconds of a hold. The first time an exercise is done sets no record,
     * and neither does a deload or a workout still running.
     */
    fun bySession(sessions: List<SessionWithDetails>): Map<Int, Set<Int>> {
        val counted = sessions
            .filter { it.session.isFinished && !it.session.isDeload }
            .sortedWith(compareBy({ it.session.timestamp }, { it.session.id }))
        val kinds = counted.flatMap { details -> details.sets.map { it.setLog } }
            .groupBy { it.exerciseId }
            .mapValues { (_, sets) -> ExerciseKind.of(sets.filter { !it.isWarmup }.ifEmpty { sets }) }
        val best = HashMap<Int, Float>()
        val records = HashMap<Int, Set<Int>>()
        for (details in counted) {
            val broken = mutableSetOf<Int>()
            details.sets.map { it.setLog }.groupBy { it.exerciseId }.forEach { (exerciseId, sets) ->
                val kind = kinds.getValue(exerciseId)
                val top = sets.maxOf { figure(it, kind) }
                if (top <= 0f) return@forEach
                val before = best[exerciseId]
                if (before != null && top > before + EPSILON) broken += exerciseId
                if (before == null || top > before) best[exerciseId] = top
            }
            if (broken.isNotEmpty()) records[details.session.id] = broken
        }
        return records
    }

    /** What a set is worth for an exercise of [kind]; 0 when it says nothing about it. */
    private fun figure(set: SetLogEntity, kind: ExerciseKind): Float = when {
        set.isWarmup || !set.isCompleted -> 0f
        kind == ExerciseKind.STRENGTH -> set.estimatedOneRepMaxKg()
        kind == ExerciseKind.TIMED -> (set.durataSecondi ?: 0).toFloat()
        kind == ExerciseKind.TIME_AND_REPS -> if (set.kind == SetLogKind.TIME_AND_REPS) set.repsEffettive.toFloat() else 0f
        else -> set.repsEffettive.toFloat()
    }

    /** The best of one exercise's [sets], by the same figure as the records; null when none of them says anything. */
    fun bestSet(sets: List<SetLogEntity>): SetLogEntity? {
        val kind = ExerciseKind.of(sets.filter { !it.isWarmup }.ifEmpty { sets })
        return sets.maxByOrNull { figure(it, kind) }?.takeIf { figure(it, kind) > 0f }
    }

    /** The last finished workout of the same routine before [of]; null for the first one and for workouts of no routine. */
    fun previousOfRoutine(sessions: List<SessionWithDetails>, of: SessionWithDetails): SessionWithDetails? {
        if (of.plan.isSystemPlan) return null
        return sessions
            .filter { it.session.planId == of.session.planId && it.session.isFinished && it.session.id != of.session.id && it.session.timestamp < of.session.timestamp }
            .maxWithOrNull(compareBy({ it.session.timestamp }, { it.session.id }))
    }
}
