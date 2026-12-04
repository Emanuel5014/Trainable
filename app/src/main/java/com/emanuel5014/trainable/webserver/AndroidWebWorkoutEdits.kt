package com.emanuel5014.trainable.webserver

import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.data.local.entity.SetLogKind
import com.emanuel5014.trainable.data.local.entity.groupedByExercise
import com.emanuel5014.trainable.data.local.entity.isSystemPlan
import com.emanuel5014.trainable.data.local.entity.kind
import com.emanuel5014.trainable.data.local.relation.toJournal
import com.emanuel5014.trainable.data.repository.JournalRepository
import com.emanuel5014.trainable.data.repository.UserPreferencesRepository
import com.emanuel5014.trainable.data.repository.WorkoutEditResult
import com.emanuel5014.trainable.data.repository.WorkoutEditor
import com.emanuel5014.trainable.data.repository.WorkoutRepository
import com.emanuel5014.trainable.data.repository.WorkoutSnapshot
import com.emanuel5014.trainable.di.AndroidReportText
import com.emanuel5014.trainable.domain.exercise.CardioNames
import com.emanuel5014.trainable.domain.exercise.ExerciseTraits
import com.emanuel5014.trainable.domain.journal.SessionJournal
import com.emanuel5014.trainable.domain.session.DraftCardio
import com.emanuel5014.trainable.domain.session.DraftCardioSet
import com.emanuel5014.trainable.domain.session.DraftRun
import com.emanuel5014.trainable.domain.session.DraftSet
import com.emanuel5014.trainable.domain.session.WorkoutDraft
import com.emanuel5014.trainable.domain.session.WorkoutDraftItem
import com.emanuel5014.trainable.domain.session.WorkoutEditPlanner
import com.emanuel5014.trainable.domain.session.WorkoutFingerprint
import com.emanuel5014.trainable.util.AppLocaleManager
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

/** The past-workout editor of the web dashboard with the app's [WorkoutEditor]. */
@Singleton
class AndroidWebWorkoutEdits @Inject constructor(
    private val editor: WorkoutEditor,
    private val workoutRepository: WorkoutRepository,
    private val journalRepository: JournalRepository,
    private val prefs: UserPreferencesRepository,
    private val locale: AppLocaleManager
) : WebWorkoutEdits {

    /** The last save from the web of each workout, to take back while the server runs. */
    private val undos = mutableMapOf<Int, WorkoutSnapshot>()

    override suspend fun workout(id: Int): WebWorkoutEdit? {
        val details = editor.read(id) ?: return null
        val lang = locale.getResolvedLanguage()
        val text = AndroidReportText(locale.localizedContext())
        val exercisesById = workoutRepository.getExercisesById().first()
        val pieces = workoutRepository.getAllEquipment().first().associate { it.id to it.name }
        val journalOn = prefs.journalEnabled.first()
        val fingerprint = WorkoutFingerprint.of(details)

        val runs = details.sets
            .groupBy { it.exercise.id to it.setLog.ordineEsercizio }
            .values
            .map { rows ->
                val exercise = rows.first().exercise
                val sets = rows.map { it.setLog }.sortedBy { it.numeroSerie }
                val first = sets.first()
                first.ordineEsercizio to WebEditItem(
                    kind = "run",
                    run = WebEditRun(
                        exerciseId = exercise.id,
                        order = first.ordineEsercizio,
                        name = ExerciseTranslations.translate(exercise.nome, lang),
                        category = ExerciseTranslations.translateCategory(exercise.categoria, lang),
                        equipment = ExerciseTraits.of(exercise).equipment?.key,
                        equipmentPiece = first.equipmentId?.let { pieces[it] },
                        kind = when (sets.kind) {
                            SetLogKind.TIME_AND_REPS -> "time_and_reps"
                            SetLogKind.TIME_AND_WEIGHT -> "time_and_weight"
                            SetLogKind.STRENGTH -> "strength"
                        },
                        supersetId = first.supersetId,
                        isHidden = exercise.isDeleted,
                        advanced = sets.any { it.blockIndex != null },
                        sets = sets.map { s ->
                            WebEditSet(
                                id = s.id,
                                weightKg = s.pesoSollevato,
                                reps = s.repsEffettive,
                                durationSeconds = s.durataSecondi,
                                rpe = s.rpe,
                                isWarmup = s.isWarmup,
                                note = s.note?.takeIf { it.isNotBlank() },
                                badges = text.setPrescriptionBadges(s) + text.setPerformanceBadges(s)
                            )
                        }
                    )
                )
            }
        val cardio = details.cardio.groupedByExercise().map { c ->
            c.order to WebEditItem(
                kind = "cardio",
                cardio = WebEditCardio(
                    exerciseId = c.exerciseId,
                    name = CardioNames.of(c.exerciseId, c.categoria, exercisesById, lang),
                    sets = c.sets.map { WebEditCardioSet(it.id, it.durataSecondi, it.distanza, it.rpe, it.note?.takeIf { n -> n.isNotBlank() }) }
                )
            )
        }
        val journal = details.toJournal()
        return WebWorkoutEdit(
            id = id,
            fingerprint = fingerprint,
            name = WorkoutEditPlanner.shownName(details),
            routineName = details.plan.nome.takeIf { !details.plan.isSystemPlan },
            timestamp = details.session.timestamp,
            durationMs = details.session.durationMs,
            deload = details.session.isDeload,
            programWeek = details.session.programWeek,
            journalEnabled = journalOn,
            ratingEnabled = prefs.journalRatingEnabled.first(),
            journal = WebJournalJson(journal.rating, journal.note, journal.tagIds.sorted()),
            tags = if (journalOn) journalRepository.tags.first().map { WebTagOption(it.id, it.name, it.colorIndex, it.customColor, it.uses) } else emptyList(),
            rpeEnabled = prefs.rpeEnabled.first(),
            rpeValues = prefs.rpeScale.first().values,
            undoAvailable = synchronized(undos) { undos[id] }?.fingerprintAfter == fingerprint,
            // Strength runs before cardio at the same order, as the app's workout sheet sorts them
            items = (runs + cardio).sortedWith(compareBy({ it.first }, { if (it.second.kind == "run") 0 else 1 })).map { it.second }
        )
    }

    override suspend fun save(id: Int, save: WebWorkoutSave): WebSaveResult {
        val draft = WorkoutDraft(
            name = save.name,
            timestamp = save.timestamp,
            durationMs = save.durationMs,
            deload = save.deload,
            journal = save.journal?.let { SessionJournal(it.rating, it.note, it.tagIds.toSet()) },
            items = save.items.map { item ->
                when (item.kind) {
                    "cardio" -> DraftCardio(item.exerciseId, item.cardio.map { DraftCardioSet(it.id, it.seconds, it.km, it.rpe, it.note) })
                    else -> DraftRun(
                        exerciseId = item.exerciseId ?: -1,
                        fromOrder = item.fromOrder,
                        type = item.type,
                        supersetKey = item.supersetKey,
                        sets = item.sets.map { DraftSet(it.id, it.weightKg, it.reps, it.durationSeconds, it.rpe, it.isWarmup, it.note) }
                    )
                } as WorkoutDraftItem
            }
        )
        return when (val result = editor.save(id, save.fingerprint, draft)) {
            is WorkoutEditResult.Saved -> {
                result.undo?.let { synchronized(undos) { undos[id] = it } }
                WebSaveResult("saved", result.fingerprint)
            }
            is WorkoutEditResult.Conflict -> WebSaveResult("conflict", result.fingerprint)
            is WorkoutEditResult.Invalid -> WebSaveResult("invalid", problems = result.problems.map { WebProblem(it.index, it.field, it.code) })
            WorkoutEditResult.NotFound -> WebSaveResult("not_found")
        }
    }

    override suspend fun undo(id: Int): WebSaveResult {
        val snapshot = synchronized(undos) { undos[id] } ?: return WebSaveResult("not_found")
        return when (val result = editor.undo(snapshot)) {
            is WorkoutEditResult.Saved -> {
                synchronized(undos) { undos.remove(id) }
                WebSaveResult("saved", result.fingerprint)
            }
            is WorkoutEditResult.Conflict -> WebSaveResult("conflict", result.fingerprint)
            is WorkoutEditResult.Invalid -> WebSaveResult("invalid")
            WorkoutEditResult.NotFound -> WebSaveResult("not_found")
        }
    }
}
