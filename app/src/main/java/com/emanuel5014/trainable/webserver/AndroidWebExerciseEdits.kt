package com.emanuel5014.trainable.webserver

import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.data.local.entity.ExerciseEntity
import com.emanuel5014.trainable.data.repository.ExerciseMergeRepository
import com.emanuel5014.trainable.data.repository.ExerciseRepository
import com.emanuel5014.trainable.data.repository.UserPreferencesRepository
import com.emanuel5014.trainable.data.repository.WorkoutRepository
import com.emanuel5014.trainable.domain.exercise.CategoryChangeBlock
import com.emanuel5014.trainable.domain.exercise.Equipment
import com.emanuel5014.trainable.domain.exercise.ExerciseNames
import com.emanuel5014.trainable.domain.exercise.ExerciseTraits
import com.emanuel5014.trainable.domain.exercise.MuscleZone
import com.emanuel5014.trainable.ui.components.labelRes
import com.emanuel5014.trainable.ui.screens.exercise.ExerciseDetailActions
import com.emanuel5014.trainable.util.AppLocaleManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The exercise edits of the web dashboard, under the rules of the app's exercise screen: the star and the machine setup
 * for an exercise in the library that was not merged away, the form for a custom one (or a preset with editable presets
 * on), never two exercises with one name, and no category change the history does not allow.
 */
@Singleton
class AndroidWebExerciseEdits @Inject constructor(
    private val exercises: ExerciseRepository,
    private val merges: ExerciseMergeRepository,
    private val workoutRepository: WorkoutRepository,
    private val prefs: UserPreferencesRepository,
    private val locale: AppLocaleManager
) : WebExerciseEdits {

    private val lock = Mutex()

    private suspend fun actions(exercise: ExerciseEntity): ExerciseDetailActions =
        ExerciseDetailActions.of(exercise, merges.observeState(exercise.id).first(), prefs.editablePresetExercises.first())

    override suspend fun formOptions(): WebExerciseFormOptions {
        val lang = locale.getResolvedLanguage()
        val context = locale.localizedContext()
        return WebExerciseFormOptions(
            categories = exercises.getCategories().first().map { WebOption(it, ExerciseTranslations.translateCategory(it, lang)) }
                .sortedBy { it.label.lowercase() },
            muscleGroups = MuscleZone.entries.map { zone ->
                WebMuscleGroup(
                    label = ExerciseTranslations.translateCategory(zone.categoryKey, lang),
                    muscles = zone.muscles.map { WebOption(it.key, context.getString(it.labelRes())) }
                )
            },
            equipment = Equipment.entries.map { WebOption(it.key, context.getString(it.labelRes())) },
            maxMuscles = ExerciseTraits.MAX_MUSCLES
        )
    }

    private fun traits(form: WebExerciseForm) = ExerciseTraits.fromKeys(form.muscles, form.equipment)

    private fun valid(form: WebExerciseForm) =
        form.name.isNotBlank() && form.name.trim().length <= MAX_NAME && form.category.isNotBlank() && (form.description?.length ?: 0) <= MAX_DESCRIPTION

    override suspend fun create(form: WebExerciseForm): WebExerciseResult = lock.withLock {
        if (!valid(form)) return@withLock WebExerciseResult("invalid")
        val lang = locale.getResolvedLanguage()
        if (ExerciseNames.isTaken(form.name, merges.observeNamesInUse().first(), lang)) return@withLock WebExerciseResult("taken")
        // As the app's form: a hidden exercise with this name comes back with its history
        val id = exercises.addCustomExercise(form.name.trim(), form.category, form.description?.trim()?.ifEmpty { null }, traits(form))
        WebExerciseResult("saved", id)
    }

    override suspend fun update(id: Int, form: WebExerciseForm): WebExerciseResult = lock.withLock {
        val exercise = exercises.getExercise(id) ?: return@withLock WebExerciseResult("not_found")
        if (!actions(exercise).canEdit) return@withLock WebExerciseResult("not_allowed")
        if (!valid(form)) return@withLock WebExerciseResult("invalid")
        val lang = locale.getResolvedLanguage()
        if (ExerciseNames.isTaken(form.name, merges.observeNamesInUse().first(), lang, excludeId = id)) return@withLock WebExerciseResult("taken")
        val block = exercises.updateExerciseDetails(
            id,
            ExerciseNames.nameToStore(form.name, exercise, lang),
            form.category,
            form.description?.trim()?.ifEmpty { null },
            // A preset keeps NULL while its traits are the catalog's, so renaming it never freezes them
            ExerciseTraits.forStorage(id, traits(form))
        )
        when (block) {
            null -> WebExerciseResult("saved", id)
            CategoryChangeBlock.HAS_CARDIO_LOGS -> WebExerciseResult("has_cardio", id)
            CategoryChangeBlock.HAS_STRENGTH_SETS -> WebExerciseResult("has_sets", id)
        }
    }

    override suspend fun setFavorite(id: Int, favorite: Boolean): WebExerciseResult {
        val exercise = exercises.getExercise(id) ?: return WebExerciseResult("not_found")
        if (!actions(exercise).canFavorite) return WebExerciseResult("not_allowed")
        exercises.setFavorite(id, favorite)
        return WebExerciseResult("saved", id)
    }

    override suspend fun setSetup(id: Int, request: WebSetupRequest): WebExerciseResult {
        val exercise = exercises.getExercise(id) ?: return WebExerciseResult("not_found")
        if (!actions(exercise).canEditSetup) return WebExerciseResult("not_allowed")
        if ((request.text?.length ?: 0) > MAX_DESCRIPTION) return WebExerciseResult("invalid")
        val pieceId = request.equipmentId
        if (pieceId != null) {
            // Only a piece of equipment of this exercise
            if (workoutRepository.getEquipmentFor(id).first().none { it.id == pieceId }) return WebExerciseResult("not_found")
            workoutRepository.setEquipmentSetupNote(pieceId, request.text)
        } else {
            exercises.setSetupNote(id, request.text)
        }
        return WebExerciseResult("saved", id)
    }

    private companion object {
        const val MAX_NAME = 100
        const val MAX_DESCRIPTION = 2000
    }
}
