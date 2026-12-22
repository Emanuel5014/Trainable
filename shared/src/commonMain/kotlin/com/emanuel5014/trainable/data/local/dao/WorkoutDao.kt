package com.emanuel5014.trainable.data.local.dao

import com.emanuel5014.trainable.data.local.entity.RecentCardio
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.Upsert
import com.emanuel5014.trainable.data.local.CardioLinking
import com.emanuel5014.trainable.data.local.entity.CardioLogEntity
import com.emanuel5014.trainable.data.local.entity.ExerciseEntity
import com.emanuel5014.trainable.data.local.entity.PlanExerciseBlockEntity
import com.emanuel5014.trainable.data.local.entity.PlanExerciseEntity
import com.emanuel5014.trainable.data.local.entity.RoutineGroupEntity
import com.emanuel5014.trainable.data.local.entity.SessionExerciseSwapEntity
import com.emanuel5014.trainable.data.local.entity.SessionPrescriptionEditEntity
import com.emanuel5014.trainable.data.local.entity.SessionSetCountEntity
import com.emanuel5014.trainable.data.local.entity.SetLogEntity
import com.emanuel5014.trainable.data.local.entity.WorkoutPlanEntity
import com.emanuel5014.trainable.data.local.entity.WorkoutPlanImageEntity
import com.emanuel5014.trainable.data.local.entity.WorkoutSessionEntity
import com.emanuel5014.trainable.data.local.relation.CardioSetWithSession
import com.emanuel5014.trainable.data.local.relation.ExerciseSetWithSession
import com.emanuel5014.trainable.data.local.relation.PlanLastSession
import com.emanuel5014.trainable.data.local.relation.PlanWithDetails
import com.emanuel5014.trainable.data.local.relation.SessionWithDetails
import com.emanuel5014.trainable.data.local.relation.ExerciseLastDone
import com.emanuel5014.trainable.data.local.relation.SessionWithPlanName
import com.emanuel5014.trainable.data.local.relation.SessionWithSets
import com.emanuel5014.trainable.domain.exercise.CardioProvenance
import kotlinx.coroutines.flow.Flow

/** One run of an exercise in a session going from the order [from] to the order [to]. */
data class RunMove(val exerciseId: Int, val from: Int, val to: Int)

data class ExcludedWeeksRow(
    val id: Int,
    @androidx.room.ColumnInfo(name = "excluded_weeks") val excludedWeeks: String?
)

@Dao
interface WorkoutDao {
    // --- Workout Plans ---
    @Query("SELECT * FROM workout_plans ORDER BY ordine ASC")
    fun getAllPlans(): Flow<List<WorkoutPlanEntity>>

    @Query("SELECT * FROM workout_plans WHERE is_active = 1 ORDER BY ordine ASC")
    fun getActivePlans(): Flow<List<WorkoutPlanEntity>>

    @Query("SELECT * FROM workout_plans WHERE is_active = 0 ORDER BY ordine ASC")
    fun getExpiredPlans(): Flow<List<WorkoutPlanEntity>>

    @Query("SELECT * FROM workout_plans ORDER BY is_active DESC, ordine ASC")
    fun getAllPlansSorted(): Flow<List<WorkoutPlanEntity>>

    @Transaction
    @Query("SELECT * FROM workout_plans WHERE id = :planId")
    fun getPlanWithDetails(planId: Int): Flow<PlanWithDetails?>

    @Query("SELECT * FROM workout_plans WHERE id = :planId")
    suspend fun getPlanOnce(planId: Int): WorkoutPlanEntity?

    /**
     * Workouts whose own name is empty or only repeats their routine's name go back to having none, so they follow the
     * routine again when it is renamed. Older versions saved the routine's name there on any edit of the details (#74).
     */
    @Query(
        """UPDATE workout_sessions SET note_sessione = NULL
        WHERE note_sessione IS NOT NULL AND (
            TRIM(note_sessione) = ''
            OR TRIM(note_sessione) = (SELECT TRIM(p.nome) FROM workout_plans p WHERE p.id = workout_sessions.plan_id)
        )"""
    )
    suspend fun clearSessionNamesThatRepeatTheRoutine(): Int

    @Transaction
    @Query("SELECT * FROM workout_plans WHERE id IN (:planIds)")
    suspend fun getPlansWithDetails(planIds: List<Int>): List<PlanWithDetails>

    @Transaction
    @Query("SELECT * FROM workout_plans ORDER BY is_active DESC, ordine ASC")
    fun getAllPlansWithDetails(): Flow<List<PlanWithDetails>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlan(plan: WorkoutPlanEntity): Long

    @Update
    suspend fun updatePlan(plan: WorkoutPlanEntity)

    @Update
    suspend fun updatePlans(plans: List<WorkoutPlanEntity>)

    @Query("UPDATE workout_plans SET is_active = :active WHERE id = :planId")
    suspend fun setPlanActive(planId: Int, active: Boolean)

    // Routine groups

    @Query("SELECT * FROM routine_groups ORDER BY ordine ASC, id ASC")
    fun getRoutineGroups(): Flow<List<RoutineGroupEntity>>

    @Insert
    suspend fun insertRoutineGroup(group: RoutineGroupEntity): Long

    @Update
    suspend fun updateRoutineGroups(groups: List<RoutineGroupEntity>)

    @Query("UPDATE workout_plans SET group_id = :groupId WHERE id IN (:planIds)")
    suspend fun setPlansGroup(planIds: List<Int>, groupId: Int?)

    @Query("UPDATE workout_plans SET group_id = NULL WHERE group_id = :groupId")
    suspend fun clearRoutineGroup(groupId: Int)

    @Query("UPDATE workout_plans SET is_active = :active WHERE group_id = :groupId")
    suspend fun setRoutineGroupActive(groupId: Int, active: Boolean)

    /** A group is only a label on its routines: once no routine points to it, it goes. */
    @Query("DELETE FROM routine_groups WHERE id NOT IN (SELECT group_id FROM workout_plans WHERE group_id IS NOT NULL)")
    suspend fun deleteEmptyRoutineGroups()

    /** The time of the last finished workout of each routine that has one. */
    @Query("SELECT plan_id AS planId, MAX(timestamp) AS lastTimestamp FROM workout_sessions WHERE is_finished = 1 GROUP BY plan_id")
    fun getLastSessionTimes(): Flow<List<PlanLastSession>>

    @Query("UPDATE workout_plans SET image_uri = NULL WHERE id = :planId")
    suspend fun clearPlanCoverImage(planId: Int)

    @Delete
    suspend fun deletePlan(plan: WorkoutPlanEntity)

    @Query("UPDATE workout_sessions SET plan_id = :newPlanId, note_sessione = COALESCE(note_sessione, :oldPlanName) WHERE plan_id = :oldPlanId")
    suspend fun reassignSessions(oldPlanId: Int, newPlanId: Int, oldPlanName: String)

    // --- Workout Plan Images ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlanImage(image: WorkoutPlanImageEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlanImages(images: List<WorkoutPlanImageEntity>)

    @Update
    suspend fun updatePlanImage(image: WorkoutPlanImageEntity)

    @Delete
    suspend fun deletePlanImage(image: WorkoutPlanImageEntity)

    @Query("DELETE FROM workout_plan_images WHERE plan_id = :planId")
    suspend fun deleteImagesForPlan(planId: Int)

    @Query("SELECT * FROM workout_plan_images WHERE plan_id = :planId ORDER BY ordine ASC")
    fun getImagesForPlan(planId: Int): Flow<List<WorkoutPlanImageEntity>>

    @Transaction
    suspend fun updatePlanImageOrders(images: List<WorkoutPlanImageEntity>) {
        images.forEach { updatePlanImage(it) }
    }

    @Query("SELECT image_uri FROM workout_plans WHERE image_uri IS NOT NULL")
    suspend fun getAllPlanImages(): List<String>

    @Query("SELECT image_uri FROM workout_plan_images")
    suspend fun getAllMultiplePlanImages(): List<String>

    // --- Plan Exercises ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlanExercise(exercise: PlanExerciseEntity): Long

    // Upsert, not REPLACE: REPLACE deletes the existing row first and would cascade-delete its blocks
    @Upsert
    suspend fun insertPlanExercises(exercises: List<PlanExerciseEntity>)

    @Update
    suspend fun updatePlanExercise(exercise: PlanExerciseEntity)

    @Delete
    suspend fun deletePlanExercise(exercise: PlanExerciseEntity)

    @Query("DELETE FROM plan_exercises WHERE plan_id = :planId")
    suspend fun deleteExercisesForPlan(planId: Int)

    @Query("UPDATE plan_exercises SET excluded_weeks = :excludedWeeks WHERE id = :planExerciseId")
    suspend fun setExcludedWeeks(planExerciseId: Int, excludedWeeks: String?)

    // --- Plan Exercise Blocks ---
    @Query("SELECT * FROM plan_exercise_blocks WHERE plan_exercise_id = :planExerciseId ORDER BY week ASC, ordine ASC")
    suspend fun getBlocksForPlanExercise(planExerciseId: Int): List<PlanExerciseBlockEntity>

    @Insert
    suspend fun insertBlocks(blocks: List<PlanExerciseBlockEntity>)

    @Query("DELETE FROM plan_exercise_blocks WHERE plan_exercise_id = :planExerciseId")
    suspend fun deleteBlocksForPlanExercise(planExerciseId: Int)

    @Query("DELETE FROM plan_exercise_blocks WHERE plan_exercise_id = :planExerciseId AND week = :week")
    suspend fun deleteBlocksForWeek(planExerciseId: Int, week: Int)

    @Query("DELETE FROM plan_exercise_blocks WHERE plan_exercise_id IN (SELECT id FROM plan_exercises WHERE plan_id = :planId) AND week > :maxWeek")
    suspend fun deleteBlocksBeyondWeek(planId: Int, maxWeek: Int)

    /** Replaces the blocks of one week of a plan exercise, leaving the other weeks alone. */
    @Transaction
    suspend fun replaceWeekBlocks(planExerciseId: Int, week: Int, blocks: List<PlanExerciseBlockEntity>) {
        deleteBlocksForWeek(planExerciseId, week)
        if (blocks.isNotEmpty()) insertBlocks(blocks.map { it.copy(id = 0, planExerciseId = planExerciseId, week = week) })
    }

    @Query("SELECT * FROM plan_exercises WHERE id = :planExerciseId")
    suspend fun getPlanExerciseOnce(planExerciseId: Int): PlanExerciseEntity?

    @Query("SELECT current_week FROM workout_plans WHERE id = :planId")
    suspend fun getPlanCurrentWeek(planId: Int): Int?

    /** Replaces every week's blocks of a plan exercise in one transaction. */
    @Transaction
    suspend fun replaceAllBlocks(planExerciseId: Int, blocks: List<PlanExerciseBlockEntity>) {
        deleteBlocksForPlanExercise(planExerciseId)
        if (blocks.isNotEmpty()) insertBlocks(blocks.map { it.copy(id = 0, planExerciseId = planExerciseId) })
    }

    @Query("DELETE FROM plan_exercise_blocks WHERE week = :week AND plan_exercise_id IN (SELECT id FROM plan_exercises WHERE plan_id = :planId)")
    suspend fun deleteBlocksOfWeek(planId: Int, week: Int)

    @Query("UPDATE plan_exercise_blocks SET week = week - 1 WHERE week > :week AND plan_exercise_id IN (SELECT id FROM plan_exercises WHERE plan_id = :planId)")
    suspend fun shiftBlocksAfterWeek(planId: Int, week: Int)

    @Query("SELECT id, excluded_weeks FROM plan_exercises WHERE plan_id = :planId AND excluded_weeks IS NOT NULL")
    suspend fun getExcludedWeeksForPlan(planId: Int): List<ExcludedWeeksRow>

    /** Deletes [week] from a periodized plan: later weeks shift down, the current-week pointer follows. */
    @Transaction
    suspend fun deletePlanWeek(plan: WorkoutPlanEntity, week: Int) {
        if (plan.weeksCount <= 1 || week !in 1..plan.weeksCount) return
        deleteBlocksOfWeek(plan.id, week)
        shiftBlocksAfterWeek(plan.id, week)
        getExcludedWeeksForPlan(plan.id).forEach { row ->
            val shifted = com.emanuel5014.trainable.domain.prescription.WeekShift.removeWeek(
                com.emanuel5014.trainable.domain.prescription.WeekSetCodec.decode(row.excludedWeeks), week
            )
            setExcludedWeeks(row.id, com.emanuel5014.trainable.domain.prescription.WeekSetCodec.encode(shifted))
        }
        updatePlan(
            plan.copy(
                weeksCount = plan.weeksCount - 1,
                currentWeek = com.emanuel5014.trainable.domain.prescription.WeekShift.currentAfterRemoval(plan.currentWeek, week, plan.weeksCount)
            )
        )
    }

    /** One transaction so observers of a session never see a half-applied prescription change. */
    @Transaction
    suspend fun applySetChanges(delete: List<SetLogEntity>, update: List<SetLogEntity>, insert: List<SetLogEntity>) {
        delete.forEach { deleteSet(it) }
        update.forEach { updateSet(it) }
        insert.forEach { insertSet(it) }
    }

    @Query("UPDATE workout_plans SET current_week = :week WHERE id = :planId")
    suspend fun setPlanCurrentWeek(planId: Int, week: Int)

    @Query("UPDATE workout_sessions SET program_week = :week WHERE id = :sessionId")
    suspend fun setSessionProgramWeek(sessionId: Int, week: Int?)

    // --- Sessions & Sets ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: WorkoutSessionEntity): Long

    @Transaction
    @Query("SELECT * FROM workout_sessions WHERE id = :sessionId")
    fun getSessionWithSets(sessionId: Int): Flow<SessionWithSets?>

    @Transaction
    @Query("SELECT * FROM workout_sessions WHERE id = :sessionId")
    fun getSessionWithDetails(sessionId: Int): Flow<SessionWithDetails?>

    @Transaction
    @Query("SELECT * FROM workout_sessions WHERE is_finished = 1 ORDER BY timestamp DESC")
    fun getAllSessionsWithDetails(): Flow<List<SessionWithDetails>>

    @Query("SELECT * FROM workout_sessions WHERE is_finished = 1 ORDER BY timestamp DESC")
    fun getAllSessions(): Flow<List<WorkoutSessionEntity>>

    // What the newcomer's guide follows: a routine, a workout begun, a set logged, a workout finished
    @Query("SELECT EXISTS(SELECT 1 FROM workout_plans)")
    fun hasAnyPlan(): Flow<Boolean>

    @Query("SELECT EXISTS(SELECT 1 FROM workout_sessions)")
    fun hasAnySession(): Flow<Boolean>

    @Query("SELECT EXISTS(SELECT 1 FROM set_logs WHERE is_completed = 1) OR EXISTS(SELECT 1 FROM cardio_logs)")
    fun hasAnyLoggedSet(): Flow<Boolean>

    @Query("SELECT EXISTS(SELECT 1 FROM workout_sessions WHERE is_finished = 1)")
    fun hasAnyFinishedSession(): Flow<Boolean>

    @Query("SELECT COUNT(DISTINCT ws.id) FROM workout_sessions ws INNER JOIN cardio_logs cl ON ws.id = cl.session_id WHERE ws.is_finished = 1 AND ws.timestamp >= :sinceTimestamp")
    fun getCardioSessionCountSince(sinceTimestamp: Long): Flow<Int>

    @Query("SELECT * FROM workout_sessions WHERE is_finished = 1 ORDER BY timestamp DESC LIMIT :limit")
    fun getRecentSessions(limit: Int): Flow<List<WorkoutSessionEntity>>

    /** The last [limit] finished workouts with their sets and cardio, newest first (a quick workout repeats one of them). */
    @Transaction
    @Query("SELECT * FROM workout_sessions WHERE is_finished = 1 ORDER BY timestamp DESC, id DESC LIMIT :limit")
    fun getRecentSessionsWithDetails(limit: Int): Flow<List<SessionWithDetails>>

    /**
     * When each exercise was last done (see [ExerciseLastDone]): its working sets and its cardio sets alike, in finished
     * workouts that were not a deload.
     */
    @Query("""
        SELECT exerciseId, MAX(doneAt) AS timestamp FROM (
            SELECT sl.exercise_id AS exerciseId, ws.timestamp AS doneAt
            FROM set_logs sl
            INNER JOIN workout_sessions ws ON ws.id = sl.session_id
            WHERE ws.is_finished = 1 AND ws.is_deload = 0 AND sl.is_completed = 1 AND sl.is_warmup = 0
            UNION ALL
            SELECT cl.exercise_id AS exerciseId, ws.timestamp AS doneAt
            FROM cardio_logs cl
            INNER JOIN workout_sessions ws ON ws.id = cl.session_id
            WHERE ws.is_finished = 1 AND ws.is_deload = 0 AND cl.is_completed = 1 AND cl.exercise_id IS NOT NULL
        )
        GROUP BY exerciseId
    """)
    suspend fun getExerciseLastDone(): List<ExerciseLastDone>

    @Query("SELECT * FROM workout_sessions WHERE is_finished = 0 ORDER BY timestamp DESC")
    fun getUnfinishedSessions(): Flow<List<WorkoutSessionEntity>>

    @Query("""
        SELECT ws.*, wp.nome as plan_nome, (wp.note IS NOT NULL AND wp.note = 'SYSTEM_PLAN') AS plan_is_system
        FROM workout_sessions ws 
        INNER JOIN workout_plans wp ON ws.plan_id = wp.id 
        WHERE ws.is_finished = 0 
        ORDER BY ws.timestamp DESC
    """)
    fun getUnfinishedSessionsWithPlanName(): Flow<List<SessionWithPlanName>>

    @Query("SELECT * FROM workout_sessions WHERE plan_id = :planId AND is_finished = 1 AND is_deload = 0 AND timestamp >= :since ORDER BY timestamp DESC LIMIT 1")
    fun getLastFinishedSessionForPlan(planId: Int, since: Long): Flow<WorkoutSessionEntity?>

    @Query("UPDATE workout_sessions SET is_finished = 1 WHERE id = :sessionId")
    suspend fun setSessionFinished(sessionId: Int)

    @Query("UPDATE workout_sessions SET rest_timer_end_time = :endTime, total_rest_seconds = :totalSeconds WHERE id = :sessionId")
    suspend fun updateRestTimer(sessionId: Int, endTime: Long?, totalSeconds: Int?)

    @Query("UPDATE workout_sessions SET warmup_timer_end_time = :endTime, total_warmup_seconds = :totalSeconds WHERE id = :sessionId")
    suspend fun updateWarmupTimer(sessionId: Int, endTime: Long?, totalSeconds: Int?)

    /** A background native control must never overwrite a newer timer or a finished/replaced session. */
    @Query("UPDATE workout_sessions SET rest_timer_end_time = :endTime, total_rest_seconds = :totalSeconds WHERE id = :sessionId AND timestamp = :startedAt AND is_finished = 0 AND rest_timer_end_time = :expectedEnd")
    suspend fun compareAndSetRestTimer(sessionId: Int, startedAt: Long, expectedEnd: Long, endTime: Long?, totalSeconds: Int?): Int

    @Query("UPDATE workout_sessions SET warmup_timer_end_time = :endTime, total_warmup_seconds = :totalSeconds WHERE id = :sessionId AND timestamp = :startedAt AND is_finished = 0 AND warmup_timer_end_time = :expectedEnd")
    suspend fun compareAndSetWarmupTimer(sessionId: Int, startedAt: Long, expectedEnd: Long, endTime: Long?, totalSeconds: Int?): Int

    @Query("UPDATE workout_sessions SET cardio_timer_seconds = :seconds, cardio_timer_running = :running, cardio_timer_paused = :paused, cardio_timer_started_at = :startedAt WHERE id = :sessionId")
    suspend fun updateCardioTimer(sessionId: Int, seconds: Int, running: Boolean, paused: Boolean, startedAt: Long?)

    @Query("UPDATE workout_sessions SET set_timer_seconds = :seconds, set_timer_running = :running, set_timer_paused = :paused, set_timer_started_at = :startedAt WHERE id = :sessionId")
    suspend fun updateSetTimer(sessionId: Int, seconds: Int, running: Boolean, paused: Boolean, startedAt: Long?)

    @Query("UPDATE workout_sessions SET duration_ms = :durationMs WHERE id = :sessionId")
    suspend fun setSessionDuration(sessionId: Int, durationMs: Long)

    /** The workout's own name (null: it goes by its routine's). */
    /** Marks a workout as a deload (or back to a normal one): see DeloadRules. */
    @Query("UPDATE workout_sessions SET is_deload = :deload WHERE id = :sessionId")
    suspend fun updateSessionDeload(sessionId: Int, deload: Boolean)

    @Query("UPDATE workout_sessions SET note_sessione = :name WHERE id = :sessionId")
    suspend fun updateSessionName(sessionId: Int, name: String?)

    /** What the details sheet of a past workout edits, and nothing else of the row. */
    @Query("UPDATE workout_sessions SET note_sessione = :name, timestamp = :timestamp, duration_ms = :durationMs WHERE id = :sessionId")
    suspend fun updateSessionDetails(sessionId: Int, name: String?, timestamp: Long, durationMs: Long?)

    /** Moves one workout to another routine, with the own name it has there (null: it goes by the routine's). */
    @Query("UPDATE workout_sessions SET plan_id = :planId, note_sessione = :name, program_week = NULL WHERE id = :sessionId")
    suspend fun moveSessionToPlan(sessionId: Int, planId: Int, name: String?)

    /**
     * Creates a routine from a workout in one go: the routine, its exercises with their blocks (week 1) and the
     * workout moved into it (none when [sessionId] is null). Returns the new routine's id.
     */
    @Transaction
    suspend fun createPlanFromSession(
        plan: WorkoutPlanEntity,
        exercises: List<Pair<PlanExerciseEntity, List<PlanExerciseBlockEntity>>>,
        sessionId: Int?,
        sessionName: String?
    ): Int {
        val planId = insertPlan(plan).toInt()
        exercises.forEach { (exercise, blocks) ->
            val planExerciseId = insertPlanExercise(exercise.copy(id = 0, planId = planId)).toInt()
            if (blocks.isNotEmpty()) insertBlocks(blocks.map { it.copy(id = 0, planExerciseId = planExerciseId) })
        }
        if (sessionId != null) moveSessionToPlan(sessionId, planId, sessionName)
        return planId
    }

    /** Takes back [createPlanFromSession]: the workout goes back where it was, then the routine is deleted. */
    @Transaction
    suspend fun undoPlanFromSession(plan: WorkoutPlanEntity, sessionId: Int, previousPlanId: Int, previousName: String?) {
        moveSessionToPlan(sessionId, previousPlanId, previousName)
        deletePlan(plan)
    }
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSet(set: SetLogEntity): Long
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCardioLog(cardio: CardioLogEntity): Long

    // --- History import (see HistoryCsvImporter) ---
    @Insert
    suspend fun insertSets(sets: List<SetLogEntity>)

    @Insert
    suspend fun insertCardioLogs(logs: List<CardioLogEntity>)

    @Query("DELETE FROM workout_sessions WHERE id IN (:ids)")
    suspend fun deleteSessionsByIds(ids: List<Int>)

    @Query("DELETE FROM workout_plans WHERE id IN (:ids)")
    suspend fun deletePlansByIds(ids: List<Int>)

    @Query("SELECT COUNT(*) FROM workout_sessions WHERE plan_id = :planId")
    suspend fun countSessionsForPlan(planId: Int): Int

    /** How many exercises a routine has (the Routine widget's "6 exercises"). */
    @Query("SELECT COUNT(*) FROM plan_exercises WHERE plan_id = :planId")
    fun countPlanExercises(planId: Int): Flow<Int>
    
    @Update
    suspend fun updateCardioLog(cardio: CardioLogEntity)

    /** Changes what a cardio set was (its time, distance, note and RPE) without touching its place in the session. */
    @Query("UPDATE cardio_logs SET durata_secondi = :seconds, distanza = :km, note = :note, rpe = :rpe WHERE id = :id")
    suspend fun updateCardioSetValues(id: Int, seconds: Int, km: Float, note: String?, rpe: Float?)

    @Query("UPDATE cardio_logs SET rpe = :rpe WHERE id = :id")
    suspend fun updateCardioRpe(id: Int, rpe: Float?)

    @Query("UPDATE cardio_logs SET note = :note WHERE id = :id")
    suspend fun updateCardioNote(id: Int, note: String?)

    @Query("UPDATE cardio_logs SET numero_serie = :number WHERE id = :id")
    suspend fun updateCardioSetNumber(id: Int, number: Int)

    /** Moves one cardio row to another place in its session; nothing else of the row is written (Edit workout reorder). */
    @Query("UPDATE cardio_logs SET ordine_esercizio = :order WHERE id = :id")
    suspend fun updateCardioOrder(id: Int, order: Int)

    /** The cardio exercises done most recently (newest log of each, finished workouts only), for the picker's suggestions. */
    @Query(
        "SELECT cl.exercise_id AS exerciseId, MAX(cl.timestamp) AS lastTimestamp FROM cardio_logs cl " +
            "INNER JOIN workout_sessions ws ON ws.id = cl.session_id " +
            "WHERE ws.is_finished = 1 AND cl.exercise_id IS NOT NULL " +
            "GROUP BY cl.exercise_id ORDER BY lastTimestamp DESC LIMIT :limit"
    )
    suspend fun recentCardioExercises(limit: Int): List<RecentCardio>

    /** The cardio logs without an exercise yet, with their name, session and routine, for the startup repair (CardioLinking). */
    @Query(
        "SELECT cl.id AS logId, cl.categoria AS name, cl.session_id AS sessionId, ws.plan_id AS planId FROM cardio_logs cl " +
            "LEFT JOIN workout_sessions ws ON ws.id = cl.session_id WHERE cl.exercise_id IS NULL ORDER BY cl.id"
    )
    suspend fun getUnlinkedCardioLogs(): List<CardioProvenance.Log>

    /** Which exercises each routine holds (owner = plan id), for the startup repair. */
    @Query("SELECT plan_id AS owner, exercise_id AS exerciseId FROM plan_exercises")
    suspend fun getPlanExerciseUses(): List<CardioProvenance.Use>

    /** The swap replacements of each session (owner = session id), for the startup repair. */
    @Query("SELECT session_id AS owner, replacement_exercise_id AS exerciseId FROM session_exercise_swaps")
    suspend fun getSwapReplacementUses(): List<CardioProvenance.Use>

    /** Links a cardio log to its exercise, only while it has none: a link already there is never overwritten. */
    @Query("UPDATE cardio_logs SET exercise_id = :exerciseId WHERE id = :logId AND exercise_id IS NULL")
    suspend fun linkCardioRow(logId: Int, exerciseId: Int)

    @Query("SELECT * FROM exercises ORDER BY id")
    suspend fun getExercisesForCardioLinking(): List<ExerciseEntity>

    @Query("SELECT id FROM skipped_presets")
    suspend fun getSkippedPresetIdsForCardioLinking(): List<Int>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertExercisesForCardioLinking(exercises: List<ExerciseEntity>)

    /** Links the cardio logs left without an exercise, in one write transaction (see CardioLinking.repair). */
    @Transaction
    suspend fun repairCardioLinks() {
        CardioLinking.repairInTransaction(this)
    }

    @Query("SELECT * FROM cardio_logs WHERE session_id = :sessionId")
    fun getCardioLogsForSession(sessionId: Int): Flow<List<CardioLogEntity>>
    
    @Update
    suspend fun updateSet(set: SetLogEntity)
    
    @Delete
    suspend fun deleteSet(set: SetLogEntity)
    
    @Delete
    suspend fun deleteCardioLog(cardio: CardioLogEntity)
    
    @Query("""
        SELECT * FROM set_logs 
        WHERE exercise_id = :exerciseId 
        AND session_id = (
            SELECT sl.session_id FROM set_logs sl
            INNER JOIN workout_sessions ws ON ws.id = sl.session_id
            WHERE sl.exercise_id = :exerciseId AND ws.is_deload = 0
            ORDER BY sl.session_id DESC LIMIT 1
        )
        ORDER BY numero_serie ASC
    """)
    fun getPreviousSetsForExercise(exerciseId: Int): Flow<List<SetLogEntity>>

    @Query("""
        SELECT sl.* FROM set_logs sl
        INNER JOIN workout_sessions ws ON sl.session_id = ws.id
        WHERE sl.exercise_id = :exerciseId
        AND ws.is_finished = 1
        AND ws.id = (
            SELECT ws2.id FROM workout_sessions ws2
            INNER JOIN set_logs sl2 ON sl2.session_id = ws2.id
            WHERE sl2.exercise_id = :exerciseId
            AND ws2.is_finished = 1
            AND ws2.is_deload = 0
            ORDER BY ws2.timestamp DESC, ws2.id DESC
            LIMIT 1
        )
        ORDER BY sl.numero_serie ASC
    """)
    fun getLastFinishedSetsForExercise(exerciseId: Int): Flow<List<SetLogEntity>>

    /**
     * Every completed set of the exercise in a finished workout, newest workout first and in set order within it.
     * Reads only: the exercise detail screen builds its records and history from this.
     */
    @Query("""
        SELECT sl.*, ws.timestamp AS session_timestamp, ws.note_sessione AS session_note, wp.nome AS plan_name,
            (wp.note IS NOT NULL AND wp.note = 'SYSTEM_PLAN') AS plan_is_system, ws.is_deload AS session_is_deload
        FROM set_logs sl
        INNER JOIN workout_sessions ws ON sl.session_id = ws.id
        INNER JOIN workout_plans wp ON ws.plan_id = wp.id
        WHERE sl.exercise_id = :exerciseId AND ws.is_finished = 1 AND sl.is_completed = 1
        ORDER BY ws.timestamp DESC, ws.id DESC, sl.numero_serie ASC
    """)
    fun getSetHistoryForExercise(exerciseId: Int): Flow<List<ExerciseSetWithSession>>

    /**
     * Every completed cardio set of the activity in a finished workout, newest workout first and in the order done within
     * it. Cardio is linked to its exercise by name ([activity] is the name the exercise is stored with), not by id.
     * Reads only: the exercise detail screen builds the history of a cardio exercise from this.
     */
    @Query("""
        SELECT cl.*, ws.timestamp AS session_timestamp, ws.note_sessione AS session_note, wp.nome AS plan_name,
            (wp.note IS NOT NULL AND wp.note = 'SYSTEM_PLAN') AS plan_is_system,
            EXISTS(SELECT 1 FROM set_logs s WHERE s.session_id = ws.id) AS session_has_strength,
            ws.is_deload AS session_is_deload
        FROM cardio_logs cl
        INNER JOIN workout_sessions ws ON cl.session_id = ws.id
        INNER JOIN workout_plans wp ON ws.plan_id = wp.id
        WHERE cl.exercise_id = :exerciseId AND ws.is_finished = 1 AND cl.is_completed = 1
        ORDER BY ws.timestamp DESC, ws.id DESC, cl.ordine_esercizio ASC, cl.numero_serie ASC, cl.id ASC
    """)
    fun getCardioHistoryForExercise(exerciseId: Int): Flow<List<CardioSetWithSession>>

    /**
     * Weight (kg) of the first working set of the exercise in its most recent finished workout, in any routine.
     * Null when it was never lifted with a weight.
     */
    @Query("""
        SELECT sl.peso_sollevato FROM set_logs sl
        INNER JOIN workout_sessions ws ON sl.session_id = ws.id
        WHERE sl.exercise_id = :exerciseId
        AND ws.is_finished = 1
        AND ws.is_deload = 0
        AND sl.is_completed = 1
        AND sl.is_warmup = 0
        AND sl.peso_sollevato > 0
        ORDER BY ws.timestamp DESC, ws.id DESC, sl.numero_serie ASC
        LIMIT 1
    """)
    suspend fun getLastWorkingWeightForExercise(exerciseId: Int): Float?

    @Query("""
        SELECT sl.* FROM set_logs sl
        INNER JOIN workout_sessions ws ON sl.session_id = ws.id
        WHERE ws.plan_id = :planId
        AND sl.exercise_id = :exerciseId
        AND ws.is_finished = 1
        AND ws.id = (
            SELECT ws2.id FROM workout_sessions ws2
            INNER JOIN set_logs sl2 ON sl2.session_id = ws2.id
            WHERE ws2.plan_id = :planId
            AND sl2.exercise_id = :exerciseId
            AND ws2.is_finished = 1
            AND ws2.is_deload = 0
            AND ws2.timestamp >= :since
            ORDER BY ws2.timestamp DESC, ws2.id DESC
            LIMIT 1
        )
        ORDER BY sl.numero_serie ASC
        LIMIT :limitSets
    """)
    fun getLastSessionSetsForExercise(planId: Int, exerciseId: Int, limitSets: Int, since: Long): Flow<List<SetLogEntity>>

    /** As [getLastSessionSetsForExercise], only the sets done on [equipmentId] (the last workout of the routine on it). */
    @Query("""
        SELECT sl.* FROM set_logs sl
        INNER JOIN workout_sessions ws ON sl.session_id = ws.id
        WHERE ws.plan_id = :planId
        AND sl.exercise_id = :exerciseId
        AND sl.equipment_id = :equipmentId
        AND ws.is_finished = 1
        AND ws.id = (
            SELECT ws2.id FROM workout_sessions ws2
            INNER JOIN set_logs sl2 ON sl2.session_id = ws2.id
            WHERE ws2.plan_id = :planId
            AND sl2.exercise_id = :exerciseId
            AND sl2.equipment_id = :equipmentId
            AND ws2.is_finished = 1
            AND ws2.is_deload = 0
            AND ws2.timestamp >= :since
            ORDER BY ws2.timestamp DESC, ws2.id DESC
            LIMIT 1
        )
        ORDER BY sl.numero_serie ASC
        LIMIT :limitSets
    """)
    suspend fun getLastSessionSetsOnEquipment(planId: Int, exerciseId: Int, equipmentId: Int, limitSets: Int, since: Long): List<SetLogEntity>

    /** As [getLastFinishedSetsForExercise], only the sets done on [equipmentId], in any routine or quick workout. */
    @Query("""
        SELECT sl.* FROM set_logs sl
        INNER JOIN workout_sessions ws ON sl.session_id = ws.id
        WHERE sl.exercise_id = :exerciseId
        AND sl.equipment_id = :equipmentId
        AND ws.is_finished = 1
        AND ws.id = (
            SELECT ws2.id FROM workout_sessions ws2
            INNER JOIN set_logs sl2 ON sl2.session_id = ws2.id
            WHERE sl2.exercise_id = :exerciseId
            AND sl2.equipment_id = :equipmentId
            AND ws2.is_finished = 1
            AND ws2.is_deload = 0
            ORDER BY ws2.timestamp DESC, ws2.id DESC
            LIMIT 1
        )
        ORDER BY sl.numero_serie ASC
    """)
    suspend fun getLastFinishedSetsOnEquipment(exerciseId: Int, equipmentId: Int): List<SetLogEntity>

    /**
     * The last completed working set with a weight of the exercise on any equipment but [equipmentId] (or on none):
     * what to offer as a start the first time it is done on [equipmentId].
     */
    @Query("""
        SELECT sl.* FROM set_logs sl
        INNER JOIN workout_sessions ws ON sl.session_id = ws.id
        WHERE sl.exercise_id = :exerciseId
        AND (sl.equipment_id IS NULL OR sl.equipment_id != :equipmentId)
        AND ws.is_finished = 1
        AND ws.is_deload = 0
        AND sl.is_completed = 1
        AND sl.is_warmup = 0
        AND sl.peso_sollevato > 0
        ORDER BY ws.timestamp DESC, ws.id DESC, sl.numero_serie ASC
        LIMIT 1
    """)
    suspend fun getLastWorkingSetOffEquipment(exerciseId: Int, equipmentId: Int): SetLogEntity?

    /** The equipment of the last set done of the exercise in a finished workout (null: none, or never done). */
    @Query("""
        SELECT sl.equipment_id FROM set_logs sl
        INNER JOIN workout_sessions ws ON sl.session_id = ws.id
        WHERE sl.exercise_id = :exerciseId AND ws.is_finished = 1 AND sl.is_completed = 1
        ORDER BY ws.timestamp DESC, ws.id DESC, sl.numero_serie DESC
        LIMIT 1
    """)
    suspend fun getLastEquipmentForExercise(exerciseId: Int): Int?

    @Query("SELECT equipment_id FROM set_logs WHERE id = :setId")
    suspend fun getEquipmentOfSet(setId: Int): Int?

    /** The equipment the rows of one exercise of the session (identified by exercise and order) were done on. */
    @Query("""
        SELECT equipment_id FROM set_logs
        WHERE session_id = :sessionId AND exercise_id = :exerciseId AND ordine_esercizio = :order AND equipment_id IS NOT NULL
        LIMIT 1
    """)
    suspend fun getEquipmentOfInstance(sessionId: Int, exerciseId: Int, order: Int): Int?

    /** Moves every row of one exercise of the session (identified by exercise and order) to [equipmentId] (null: none). */
    @Query("UPDATE set_logs SET equipment_id = :equipmentId WHERE session_id = :sessionId AND exercise_id = :exerciseId AND ordine_esercizio = :order")
    suspend fun setInstanceEquipment(sessionId: Int, exerciseId: Int, order: Int, equipmentId: Int?)

    @Query("SELECT COUNT(*) FROM set_logs WHERE equipment_id = :equipmentId")
    suspend fun countSetsOnEquipment(equipmentId: Int): Int

    /** The sets of a deleted piece of equipment go back to "no equipment". */
    @Query("UPDATE set_logs SET equipment_id = NULL WHERE equipment_id = :equipmentId")
    suspend fun clearEquipmentFromSets(equipmentId: Int)

    @Update
    suspend fun updateSession(session: WorkoutSessionEntity)

    @Query("DELETE FROM workout_sessions WHERE id = :sessionId")
    suspend fun deleteSession(sessionId: Int)

    @Query("DELETE FROM set_logs WHERE session_id = :sessionId AND exercise_id = :exerciseId")
    suspend fun deleteExerciseFromSession(sessionId: Int, exerciseId: Int)

    @Query("UPDATE set_logs SET ordine_esercizio = :order WHERE session_id = :sessionId AND exercise_id = :exerciseId")
    suspend fun updateExerciseOrderInSession(sessionId: Int, exerciseId: Int, order: Int)

    /** Links (or unlinks, with null) the rows of one exercise of the session (identified by exercise and order) to a superset. */
    @Query("UPDATE set_logs SET superset_id = :supersetId WHERE session_id = :sessionId AND exercise_id = :exerciseId AND ordine_esercizio = :order")
    suspend fun setExerciseSuperset(sessionId: Int, exerciseId: Int, order: Int, supersetId: String?)

    /** Moves the rows of one exercise of the session (identified by exercise and order) to a new order. */
    @Query("UPDATE set_logs SET ordine_esercizio = :to WHERE session_id = :sessionId AND exercise_id = :exerciseId AND ordine_esercizio = :from")
    suspend fun moveExerciseRows(sessionId: Int, exerciseId: Int, from: Int, to: Int)

    /** Moves the cardio rows of one exercise of the session (identified by exercise and order) to a new order. */
    @Query("UPDATE cardio_logs SET ordine_esercizio = :to WHERE session_id = :sessionId AND exercise_id = :exerciseId AND ordine_esercizio = :from")
    suspend fun moveCardioRows(sessionId: Int, exerciseId: Int, from: Int, to: Int)

    @Query("DELETE FROM set_logs WHERE session_id = :sessionId AND exercise_id = :exerciseId AND ordine_esercizio = :order")
    suspend fun deleteExerciseRows(sessionId: Int, exerciseId: Int, order: Int)

    @Query("DELETE FROM cardio_logs WHERE session_id = :sessionId AND exercise_id = :exerciseId AND ordine_esercizio = :order")
    suspend fun deleteCardioRows(sessionId: Int, exerciseId: Int, order: Int)

    @Query("DELETE FROM set_logs WHERE session_id = :sessionId AND is_completed = 0")
    suspend fun deleteUncompletedSetsForSession(sessionId: Int)

    @Query("DELETE FROM cardio_logs WHERE session_id = :sessionId AND is_completed = 0")
    suspend fun deleteUncompletedCardioLogsForSession(sessionId: Int)

    @Transaction
    suspend fun updateSetOrders(sets: List<SetLogEntity>) {
        sets.forEach { updateSet(it) }
    }

    // --- Sets an exercise of the routine is left with after one was removed during a workout ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSetCount(count: SessionSetCountEntity)

    @Query("SELECT * FROM session_set_counts WHERE session_id = :sessionId")
    suspend fun getSetCountsForSession(sessionId: Int): List<SessionSetCountEntity>

    /** The order kept for an exercise that is in the workout more than once stays: its place does not change. */
    @Query("DELETE FROM session_set_counts WHERE session_id = :sessionId AND plan_exercise_id = :planExerciseId AND block_index != ${SessionSetCountEntity.ORDER}")
    suspend fun clearSetCounts(sessionId: Int, planExerciseId: Int)

    // --- Prescription edits made during a workout ---
    @Insert
    suspend fun insertPrescriptionEdit(edit: SessionPrescriptionEditEntity): Long

    @Query("SELECT * FROM session_prescription_edits WHERE session_id = :sessionId ORDER BY created_at ASC, id ASC")
    suspend fun getPrescriptionEditsForSession(sessionId: Int): List<SessionPrescriptionEditEntity>

    @Query("SELECT * FROM session_prescription_edits WHERE session_id IN (:sessionIds) ORDER BY created_at ASC, id ASC")
    suspend fun getPrescriptionEditsForSessions(sessionIds: List<Int>): List<SessionPrescriptionEditEntity>

    @Query("SELECT * FROM session_prescription_edits ORDER BY created_at ASC, id ASC")
    suspend fun getAllPrescriptionEdits(): List<SessionPrescriptionEditEntity>

    /** Gives the edits made to one run of an exercise (identified by exercise and order) the new order of its rows. */
    @Query("UPDATE session_prescription_edits SET ordine_esercizio = :to WHERE session_id = :sessionId AND exercise_id = :exerciseId AND ordine_esercizio = :from")
    suspend fun moveEditRows(sessionId: Int, exerciseId: Int, from: Int, to: Int)

    /** Moves several runs at once, also two that swap places: each one goes through an order nobody has. */
    @Transaction
    suspend fun moveRunEdits(sessionId: Int, moves: List<RunMove>) {
        moves.forEachIndexed { index, move -> moveEditRows(sessionId, move.exerciseId, move.from, -(index + 1)) }
        moves.forEachIndexed { index, move -> moveEditRows(sessionId, move.exerciseId, -(index + 1), move.to) }
    }

    // --- Exercise Swaps ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExerciseSwap(swap: SessionExerciseSwapEntity)

    @Query("SELECT * FROM session_exercise_swaps WHERE session_id = :sessionId")
    fun getSwapsForSession(sessionId: Int): Flow<List<SessionExerciseSwapEntity>>

    @Query("SELECT * FROM session_exercise_swaps WHERE session_id IN (:sessionIds)")
    suspend fun getSwapsForSessions(sessionIds: List<Int>): List<SessionExerciseSwapEntity>

    @Transaction
    @Query("SELECT * FROM workout_sessions WHERE plan_id IN (:planIds) AND is_finished = 1 ORDER BY timestamp ASC")
    suspend fun getFinishedSessionsWithDetailsForPlans(planIds: List<Int>): List<SessionWithDetails>

    @Query("DELETE FROM session_exercise_swaps WHERE session_id = :sessionId AND original_exercise_id = :originalExerciseId")
    suspend fun removeSwapForExercise(sessionId: Int, originalExerciseId: Int)
}
