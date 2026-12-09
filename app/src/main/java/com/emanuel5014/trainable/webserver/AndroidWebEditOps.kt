package com.emanuel5014.trainable.webserver

import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.data.local.entity.isArchived
import com.emanuel5014.trainable.data.repository.PlanRepository
import com.emanuel5014.trainable.data.repository.RoutineEditResult
import com.emanuel5014.trainable.data.repository.RoutineEditor
import com.emanuel5014.trainable.data.repository.RoutineSnapshot
import com.emanuel5014.trainable.data.repository.UserPreferencesRepository
import com.emanuel5014.trainable.data.repository.WorkoutRepository
import com.emanuel5014.trainable.di.AndroidReportText
import com.emanuel5014.trainable.domain.exercise.ExerciseTraits
import com.emanuel5014.trainable.domain.prescription.PrescriptionFormatter
import com.emanuel5014.trainable.domain.routine.DraftBlock
import com.emanuel5014.trainable.domain.routine.DraftExercise
import com.emanuel5014.trainable.domain.routine.RoutineDraft
import com.emanuel5014.trainable.domain.routine.RoutineFingerprint
import com.emanuel5014.trainable.util.AppLocaleManager
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

/** The routine editor of the web dashboard with the app's [RoutineEditor]. */
@Singleton
class AndroidWebEditOps @Inject constructor(
    private val editor: RoutineEditor,
    private val workoutRepository: WorkoutRepository,
    private val planRepository: PlanRepository,
    private val prefs: UserPreferencesRepository,
    private val locale: AppLocaleManager
) : WebEditOps {

    /** The last save from the web of each routine, to take back while the server runs. */
    private val undos = mutableMapOf<Int, RoutineSnapshot>()

    private suspend fun running(planId: Int): Boolean =
        workoutRepository.getUnfinishedSessions().first().any { it.planId == planId }

    override suspend fun routine(id: Int): WebRoutineEdit? {
        val details = editor.read(id) ?: return null
        val lang = locale.getResolvedLanguage()
        val unit = prefs.weightUnit.first()
        val labels = AndroidReportText(locale.localizedContext()).labels(unit)
        val fingerprint = RoutineFingerprint.of(details)
        val plan = details.plan
        val group = plan.groupId?.let { gid -> planRepository.getRoutineGroups().first().firstOrNull { it.id == gid } }
        return WebRoutineEdit(
            id = plan.id,
            fingerprint = fingerprint,
            name = plan.nome,
            note = plan.note,
            weeksCount = plan.weeksCount.coerceAtLeast(1),
            currentWeek = plan.currentWeek,
            archived = plan.isArchived,
            group = group?.let { WebGroup(it.id, it.name, it.colorRole, it.customColor) },
            workoutRunning = running(id),
            undoAvailable = synchronized(undos) { undos[id] }?.fingerprintAfter == fingerprint,
            startingWeights = prefs.startingWeightEnabled.first(),
            exercises = details.exercises.sortedBy { it.planExercise.ordine }.map { ex ->
                val e = ex.planExercise
                WebEditExercise(
                    planExerciseId = e.id,
                    exerciseId = ex.exercise.id,
                    name = ExerciseTranslations.translate(ex.exercise.nome, lang),
                    category = ExerciseTranslations.translateCategory(ex.exercise.categoria, lang),
                    equipment = ExerciseTraits.of(ex.exercise).equipment?.key,
                    type = e.exerciseType,
                    sets = e.serieTarget,
                    reps = e.repsDisplay,
                    restSeconds = e.recuperoTarget,
                    weightPresetKg = e.weightPreset,
                    durationSeconds = e.durataTargetSecondi,
                    distanceKm = e.distanzaTargetKm,
                    supersetId = e.supersetId,
                    excludedWeeks = ex.excludedWeeks.sorted(),
                    blocks = ex.blocksByWeek.mapValues { (_, list) ->
                        list.map { b ->
                            WebEditBlock(
                                sets = b.sets,
                                reps = b.reps,
                                totalReps = b.totalReps,
                                intensityType = b.intensityType.code,
                                intensityValue = b.intensityValue,
                                restSeconds = b.restSeconds,
                                repMode = b.repMode.code,
                                text = PrescriptionFormatter.summary(listOf(b), labels)
                            )
                        }
                    }
                )
            }
        )
    }

    override suspend fun save(id: Int, save: WebRoutineSave): WebSaveResult {
        // The open workout read the routine when it opened: the change is for the next one, said before saving
        if (!save.confirmRunning && running(id)) return WebSaveResult("running")
        val draft = RoutineDraft(
            name = save.name,
            note = save.note,
            currentWeek = save.currentWeek,
            exercises = save.exercises.map { d ->
                DraftExercise(
                    planExerciseId = d.planExerciseId,
                    exerciseId = d.exerciseId,
                    type = d.type,
                    sets = d.sets,
                    reps = d.reps,
                    restSeconds = d.restSeconds,
                    weightPresetKg = d.weightPresetKg,
                    durationSeconds = d.durationSeconds,
                    distanceKm = d.distanceKm,
                    supersetKey = d.supersetKey,
                    blocks = d.blocks?.mapValues { (_, list) -> list.map { DraftBlock(it.sets, it.reps, it.totalReps, it.intensityValue, it.restSeconds) } }
                )
            }
        )
        return when (val result = editor.save(id, save.fingerprint, draft)) {
            is RoutineEditResult.Saved -> {
                result.undo?.let { synchronized(undos) { undos[id] = it } }
                WebSaveResult("saved", result.fingerprint)
            }
            is RoutineEditResult.Conflict -> WebSaveResult("conflict", result.fingerprint)
            is RoutineEditResult.Invalid -> WebSaveResult("invalid", problems = result.problems.map { WebProblem(it.index, it.field, it.code) })
            RoutineEditResult.NotFound -> WebSaveResult("not_found")
        }
    }

    override suspend fun undo(id: Int): WebSaveResult {
        val snapshot = synchronized(undos) { undos[id] } ?: return WebSaveResult("not_found")
        return when (val result = editor.undo(snapshot)) {
            is RoutineEditResult.Saved -> {
                synchronized(undos) { undos.remove(id) }
                WebSaveResult("saved", result.fingerprint)
            }
            is RoutineEditResult.Conflict -> WebSaveResult("conflict", result.fingerprint)
            is RoutineEditResult.Invalid -> WebSaveResult("invalid")
            RoutineEditResult.NotFound -> WebSaveResult("not_found")
        }
    }

    override suspend fun create(name: String): Int = editor.create(name)

    override suspend fun setArchived(id: Int, archived: Boolean): Boolean = editor.setArchived(id, archived)
}
