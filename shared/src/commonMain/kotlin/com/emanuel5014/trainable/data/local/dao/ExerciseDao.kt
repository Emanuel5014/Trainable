package com.emanuel5014.trainable.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.emanuel5014.trainable.data.local.entity.CustomCategoryEntity
import com.emanuel5014.trainable.data.local.entity.ExerciseEntity
import com.emanuel5014.trainable.data.local.entity.ExerciseEquipmentEntity
import com.emanuel5014.trainable.data.local.entity.ExerciseMergeEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ExerciseDao {
    /** The exercise library: what the user can pick. Deleted exercises are not part of it, see [getAllExercisesIncludingDeleted]. */
    @Query("SELECT * FROM exercises WHERE is_deleted = 0 ORDER BY nome ASC")
    fun getAllExercises(): Flow<List<ExerciseEntity>>

    /** Every row, also the exercises deleted from the library that history and routines still use (matching imported data). */
    @Query("SELECT * FROM exercises ORDER BY nome ASC")
    fun getAllExercisesIncludingDeleted(): Flow<List<ExerciseEntity>>

    /** The cardio presets left out for good in this database because their id was taken (see SkippedPresetEntity). */
    @Query("SELECT id FROM skipped_presets")
    suspend fun getSkippedPresetIds(): List<Int>

    @Query("SELECT * FROM exercises WHERE categoria = :category AND is_deleted = 0 ORDER BY nome ASC")
    fun getExercisesByCategory(category: String): Flow<List<ExerciseEntity>>

    @Query("SELECT DISTINCT categoria FROM exercises WHERE is_deleted = 0 ORDER BY categoria ASC")
    fun getCategories(): Flow<List<String>>

    @Query("SELECT * FROM exercises WHERE id = :id")
    suspend fun getExerciseById(id: Int): ExerciseEntity?

    /** One exercise, also when hidden; null once the row is gone. */
    @Query("SELECT * FROM exercises WHERE id = :id")
    fun observeExercise(id: Int): Flow<ExerciseEntity?>

    /** A hidden exercise with this name, except those merged into another: their name belongs to the winner now. */
    @Query(
        """
        SELECT * FROM exercises
        WHERE is_deleted = 1 AND LOWER(nome) = LOWER(:nome) AND id NOT IN (SELECT loser_id FROM exercise_merges)
        LIMIT 1
        """
    )
    suspend fun findDeletedByName(nome: String): ExerciseEntity?

    /** Every merge of an exercise into another that has not been undone: imports use them to recognise old names. */
    @Query("SELECT * FROM exercise_merges ORDER BY id")
    suspend fun getExerciseMerges(): List<ExerciseMergeEntity>

    @Query("UPDATE exercises SET is_deleted = :deleted WHERE id = :id")
    suspend fun setExerciseDeleted(id: Int, deleted: Boolean)

    /** Brings a deleted exercise back to the library as the one the user is creating now. */
    @Query(
        """
        UPDATE exercises
        SET is_deleted = 0, categoria = :categoria, descrizione = :descrizione, muscles = :muscles, equipment = :equipment
        WHERE id = :id
        """
    )
    suspend fun reviveExercise(id: Int, categoria: String, descrizione: String?, muscles: String?, equipment: String?)

    /**
     * True when a workout (its strength sets or its cardio logs), a routine, a swap, a program change or a 1RM still
     * refers to the exercise, or a merge with another exercise is on record (deleting the row would cascade into the
     * merge log and make it impossible to undo). A cardio exercise with history is therefore only hidden, never deleted.
     */
    @Query(
        """
        SELECT EXISTS(SELECT 1 FROM set_logs WHERE exercise_id = :id)
            OR EXISTS(SELECT 1 FROM cardio_logs WHERE exercise_id = :id)
            OR EXISTS(SELECT 1 FROM plan_exercises WHERE exercise_id = :id)
            OR EXISTS(SELECT 1 FROM one_rep_maxes WHERE exercise_id = :id)
            OR EXISTS(SELECT 1 FROM session_exercise_swaps WHERE replacement_exercise_id = :id)
            OR EXISTS(SELECT 1 FROM session_prescription_edits WHERE exercise_id = :id)
            OR EXISTS(SELECT 1 FROM exercise_merges WHERE winner_id = :id OR loser_id = :id)
        """
    )
    suspend fun isExerciseInUse(id: Int): Boolean

    /** Whether any strength set (of any type but cardio) was logged on the exercise. */
    @Query("SELECT EXISTS(SELECT 1 FROM set_logs WHERE exercise_id = :id)")
    suspend fun hasSetLogs(id: Int): Boolean

    /**
     * The exercises the user does as cardio whatever their category: those cardio logs are linked to, and those a
     * routine has as a cardio entry. The CSV import gives them the file's cardio rows of their name.
     */
    @Query(
        """
        SELECT exercise_id FROM cardio_logs WHERE exercise_id IS NOT NULL
        UNION
        SELECT exercise_id FROM plan_exercises WHERE exercise_type = 'cardio'
        """
    )
    suspend fun getExerciseIdsUsedAsCardio(): List<Int>

    /** Whether any cardio log is linked to the exercise. */
    @Query("SELECT EXISTS(SELECT 1 FROM cardio_logs WHERE exercise_id = :id)")
    suspend fun hasCardioLogs(id: Int): Boolean

    /**
     * Takes the exercise out of the library without touching the history and the routines that use it: those keep it
     * (the row is only hidden, the foreign keys cascade on a real delete). An exercise nothing refers to is deleted for real,
     * except a preset: the library sync would insert it again at the next launch, so a preset is always only hidden.
     *
     * @return true when the row was deleted for good, false when it was only hidden.
     */
    @Transaction
    suspend fun removeFromLibrary(id: Int): Boolean {
        if (id < ExerciseEntity.FIRST_CUSTOM_ID || isExerciseInUse(id)) {
            setExerciseDeleted(id, true)
            return false
        }
        deleteExerciseById(id)
        return true
    }

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertExercises(exercises: List<ExerciseEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExercises(exercises: List<ExerciseEntity>)
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExercise(exercise: ExerciseEntity): Long

    @Update
    suspend fun updateExercise(exercise: ExerciseEntity)

    @Query("SELECT COALESCE(MAX(id), 0) FROM exercises")
    suspend fun getMaxId(): Int

    /** Deletes the row for good, and with it (foreign keys cascade) every set, routine entry and 1RM of the exercise: use [removeFromLibrary]. */
    @Query("DELETE FROM exercises WHERE id = :id")
    suspend fun deleteExerciseById(id: Int)

    @Query("DELETE FROM exercises WHERE id IN (:ids)")
    suspend fun deleteExercisesByIds(ids: List<Int>)

    @Query("DELETE FROM custom_categories WHERE id IN (:ids)")
    suspend fun deleteCustomCategoriesByIds(ids: List<Int>)

    /** An edit of the exercise form: only these fields, so a media or a hidden flag changed meanwhile is not reverted. */
    @Query(
        """
        UPDATE exercises
        SET nome = :nome, categoria = :categoria, descrizione = :descrizione, muscles = :muscles, equipment = :equipment
        WHERE id = :id
        """
    )
    suspend fun updateExerciseDetails(
        id: Int, nome: String, categoria: String, descrizione: String?, muscles: String?, equipment: String?
    )

    @Query("UPDATE exercises SET nome = :nome WHERE id = :id")
    suspend fun updateExerciseName(id: Int, nome: String)

    /** Stars or unstars an exercise: only that column, so nothing changed meanwhile is written back. */
    @Query("UPDATE exercises SET is_favorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: Int, favorite: Boolean)

    /** Saves the machine setup of an exercise (null clears it): only that column. */
    @Query("UPDATE exercises SET setup_note = :note WHERE id = :id")
    suspend fun setSetupNote(id: Int, note: String?)

    @Query("SELECT media_path FROM exercises WHERE id = :id")
    suspend fun getExerciseMedia(id: Int): String?

    @Query("UPDATE exercises SET media_path = :mediaPath WHERE id = :id")
    suspend fun updateExerciseMedia(id: Int, mediaPath: String?)

    @Query("SELECT media_path FROM exercises WHERE media_path IS NOT NULL")
    suspend fun getAllExerciseMedia(): List<String>

    @Query("UPDATE exercises SET media_path = NULL WHERE media_path IS NOT NULL")
    suspend fun clearAllExerciseMedia()

    @Query("UPDATE exercises SET plate_calc = :enabled, plate_bar_kg = :barKg WHERE id = :id")
    suspend fun updateExercisePlateCalculator(id: Int, enabled: Boolean, barKg: Float?)

    @Query("SELECT * FROM custom_categories ORDER BY name ASC")
    fun getAllCustomCategories(): Flow<List<CustomCategoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomCategory(category: CustomCategoryEntity): Long

    @Update
    suspend fun updateCustomCategory(category: CustomCategoryEntity)

    @Query("DELETE FROM custom_categories WHERE id = :id")
    suspend fun deleteCustomCategoryById(id: Int)

    /** Every piece of equipment of every exercise, oldest first (the workout and the exercise detail read them by exercise). */
    @Query("SELECT * FROM exercise_equipment ORDER BY created_at ASC, id ASC")
    fun getAllEquipment(): Flow<List<ExerciseEquipmentEntity>>

    @Query("SELECT * FROM exercise_equipment WHERE exercise_id = :exerciseId ORDER BY created_at ASC, id ASC")
    fun getEquipmentFor(exerciseId: Int): Flow<List<ExerciseEquipmentEntity>>

    @Query("SELECT * FROM exercise_equipment WHERE id = :id")
    suspend fun getEquipment(id: Int): ExerciseEquipmentEntity?

    @Insert
    suspend fun insertEquipment(equipment: ExerciseEquipmentEntity): Long

    @Query("UPDATE exercise_equipment SET name = :name WHERE id = :id")
    suspend fun renameEquipment(id: Int, name: String)

    @Query("UPDATE exercise_equipment SET setup_note = :note WHERE id = :id")
    suspend fun setEquipmentSetupNote(id: Int, note: String?)

    @Query("DELETE FROM exercise_equipment WHERE id = :id")
    suspend fun deleteEquipment(id: Int)
}
