package com.emanuel5014.trainable.data.repository

import com.emanuel5014.trainable.domain.exercise.SetupNote
import com.emanuel5014.trainable.data.local.entity.ExerciseEquipmentEntity
import com.emanuel5014.trainable.data.local.entity.RecentCardio
import com.emanuel5014.trainable.data.local.entity.RoutineGroupEntity
import com.emanuel5014.trainable.data.local.entity.parts
import com.emanuel5014.trainable.data.local.entity.pauses
import com.emanuel5014.trainable.data.local.entity.performed
import com.emanuel5014.trainable.data.local.entity.SetLogKind
import com.emanuel5014.trainable.data.local.entity.TIME_AND_REPS
import com.emanuel5014.trainable.data.local.entity.TIME_AND_WEIGHT
import com.emanuel5014.trainable.data.local.entity.kind
import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.data.local.dao.ExerciseDao
import com.emanuel5014.trainable.data.local.dao.OneRepMaxDao
import com.emanuel5014.trainable.data.local.dao.RunMove
import com.emanuel5014.trainable.data.local.dao.UserDao
import com.emanuel5014.trainable.data.local.dao.WorkoutDao
import com.emanuel5014.trainable.data.local.entity.CardioLogEntity
import com.emanuel5014.trainable.data.local.entity.OneRepMaxEntity
import com.emanuel5014.trainable.data.local.entity.ExerciseEntity
import com.emanuel5014.trainable.domain.exercise.CardioNames
import com.emanuel5014.trainable.data.local.entity.PlanExerciseBlockEntity
import com.emanuel5014.trainable.data.local.entity.PlanExerciseEntity
import com.emanuel5014.trainable.data.local.entity.byWeek
import com.emanuel5014.trainable.data.local.entity.withRepsRange
import com.emanuel5014.trainable.data.local.entity.SessionExerciseSwapEntity
import com.emanuel5014.trainable.data.local.entity.SessionPrescriptionEditEntity
import com.emanuel5014.trainable.data.local.entity.SessionSetCountEntity
import com.emanuel5014.trainable.data.local.entity.forExercise
import com.emanuel5014.trainable.data.local.entity.SetLogEntity
import com.emanuel5014.trainable.data.local.entity.WorkoutPlanEntity
import com.emanuel5014.trainable.data.local.entity.isSystemPlan
import com.emanuel5014.trainable.data.local.entity.WorkoutPlanImageEntity
import com.emanuel5014.trainable.data.local.entity.WorkoutSessionEntity
import com.emanuel5014.trainable.data.local.relation.CardioSetWithSession
import com.emanuel5014.trainable.data.local.relation.ExerciseSetWithSession
import com.emanuel5014.trainable.data.local.relation.PlanWithDetails
import com.emanuel5014.trainable.data.local.relation.SessionWithDetails
import com.emanuel5014.trainable.data.local.relation.ExerciseLastDone
import com.emanuel5014.trainable.data.local.relation.SessionWithPlanName
import com.emanuel5014.trainable.data.local.relation.SessionWithSets
import com.emanuel5014.trainable.data.remote.dto.PlanExerciseExportDto
import com.emanuel5014.trainable.data.remote.dto.TrainablePlanParser
import com.emanuel5014.trainable.domain.csvimport.HistoryCsvHeaders
import com.emanuel5014.trainable.domain.csvimport.HistoryCsvRow
import com.emanuel5014.trainable.domain.csvimport.HistoryCsvRowOrder
import com.emanuel5014.trainable.domain.csvimport.JournalCsv
import com.emanuel5014.trainable.domain.csvimport.SessionDuration
import com.emanuel5014.trainable.domain.csvimport.SupersetCsv
import com.emanuel5014.trainable.domain.session.RoutineExerciseDraft
import com.emanuel5014.trainable.domain.session.RoutineFromWorkout
import com.emanuel5014.trainable.domain.session.RoutineFromWorkoutResult
import com.emanuel5014.trainable.domain.exercise.ExerciseTraits
import com.emanuel5014.trainable.util.WeightUnitConverter
import com.emanuel5014.trainable.domain.prescription.LegacyReps
import com.emanuel5014.trainable.domain.prescription.PrescriptionBlock
import com.emanuel5014.trainable.domain.prescription.PrescriptionExpander
import com.emanuel5014.trainable.domain.prescription.PrescriptionResolver
import com.emanuel5014.trainable.domain.prescription.RepRange
import com.emanuel5014.trainable.domain.prescription.ResolvedPrescription
import com.emanuel5014.trainable.domain.prescription.RoutineHistory
import com.emanuel5014.trainable.domain.prescription.StartingWeight
import com.emanuel5014.trainable.domain.prescription.WeekSetCodec
import com.emanuel5014.trainable.data.remote.dto.WorkoutPlanExportDto
import com.emanuel5014.trainable.util.sortedByKeys
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import com.emanuel5014.trainable.domain.exercise.ExerciseMerges
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

@OptIn(ExperimentalUuidApi::class)
class WorkoutRepository(
    private val workoutDao: WorkoutDao,
    private val userDao: UserDao,
    private val exerciseDao: ExerciseDao,
    private val oneRepMaxDao: OneRepMaxDao,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val platform: WorkoutPlatform
) {
    /** The routine-list operations, shared with the iOS app. */
    private val planRepository = PlanRepository(workoutDao, userDao, oneRepMaxDao)

    /** What the newcomer's guide follows to tick its first steps. */
    val guideFacts: Flow<com.emanuel5014.trainable.domain.guide.GuideFacts> = kotlinx.coroutines.flow.combine(
        workoutDao.hasAnyPlan(), workoutDao.hasAnySession(), workoutDao.hasAnyLoggedSet(), workoutDao.hasAnyFinishedSession()
    ) { routine, workout, set, finished ->
        com.emanuel5014.trainable.domain.guide.GuideFacts(routine, workout, set, finished)
    }

    private val _deletedSessions = MutableSharedFlow<Int>(extraBufferCapacity = 16)

    /**
     * The ids of sessions just deleted, from any screen: whoever still runs a rest countdown, a notification or a
     * Live Activity for one of them stops it.
     */
    val deletedSessions: SharedFlow<Int> = _deletedSessions.asSharedFlow()

    fun getAllPlans(): Flow<List<WorkoutPlanEntity>> = workoutDao.getAllPlans()

    fun getActivePlans(): Flow<List<WorkoutPlanEntity>> = workoutDao.getActivePlans()

    fun getExpiredPlans(): Flow<List<WorkoutPlanEntity>> = workoutDao.getExpiredPlans()
    
    fun getAllPlansSorted(): Flow<List<WorkoutPlanEntity>> = workoutDao.getAllPlansSorted()

    fun getAllPlansWithDetails(): Flow<List<PlanWithDetails>> = workoutDao.getAllPlansWithDetails()

    /** The groups of routines, for the history's routine filter. */
    fun getRoutineGroups(): Flow<List<RoutineGroupEntity>> = workoutDao.getRoutineGroups()
    
    fun getPlanWithDetails(planId: Int): Flow<PlanWithDetails?> = workoutDao.getPlanWithDetails(planId)

    suspend fun getPlanOnce(planId: Int): WorkoutPlanEntity? = workoutDao.getPlanOnce(planId)

    /** The routine with its exercises and blocks as it is now, read once (in one transaction). */
    suspend fun getPlanWithDetailsOnce(planId: Int): PlanWithDetails? = workoutDao.getPlansWithDetails(listOf(planId)).firstOrNull()
    
    suspend fun savePlan(plan: WorkoutPlanEntity): Long {
        return workoutDao.insertPlan(plan)
    }

    suspend fun savePlans(plans: List<WorkoutPlanEntity>) = workoutDao.updatePlans(plans)

    suspend fun updatePlan(plan: WorkoutPlanEntity) = workoutDao.updatePlan(plan)

    suspend fun setPlanActive(planId: Int, active: Boolean) = workoutDao.setPlanActive(planId, active)

    suspend fun savePlanExercise(exercise: PlanExerciseEntity): Long = workoutDao.insertPlanExercise(exercise)
    
    suspend fun savePlanExercises(exercises: List<PlanExerciseEntity>) {
        workoutDao.insertPlanExercises(exercises)
    }

    suspend fun updatePlanExercise(exercise: PlanExerciseEntity) = workoutDao.updatePlanExercise(exercise)

    /**
     * Replaces the advanced prescription of a plan exercise. An empty map turns it back into a
     * plain exercise. Legacy `serieTarget`/`repsTarget` are kept in sync by the caller.
     */
    suspend fun savePlanExerciseBlocks(planExerciseId: Int, blocksByWeek: Map<Int, List<PrescriptionBlock>>) {
        val entities = blocksByWeek.sortedByKeys().flatMap { (week, blocks) ->
            blocks.mapIndexed { index, block -> PlanExerciseBlockEntity.fromDomain(block, planExerciseId, week, index) }
        }
        workoutDao.replaceAllBlocks(planExerciseId, entities)
    }

    /**
     * Gives one week of a plan exercise a new prescription, leaving the other weeks alone. The sets and reps the plan
     * exercise carries for older consumers follow the week the routine is on, as when the routine itself is edited.
     */
    suspend fun replacePlanWeekBlocks(planExerciseId: Int, week: Int, blocks: List<PrescriptionBlock>) {
        workoutDao.replaceWeekBlocks(
            planExerciseId, week,
            blocks.mapIndexed { index, block -> PlanExerciseBlockEntity.fromDomain(block, planExerciseId, week, index) }
        )
        val planExercise = workoutDao.getPlanExerciseOnce(planExerciseId) ?: return
        val currentWeek = workoutDao.getPlanCurrentWeek(planExercise.planId) ?: return
        val byWeek = workoutDao.getBlocksForPlanExercise(planExerciseId).byWeek()
        val summary = (PrescriptionResolver.resolve(byWeek, emptySet(), currentWeek) as? ResolvedPrescription.Blocks)?.blocks ?: return
        val (sets, reps) = PrescriptionExpander.legacyTargets(summary)
        if (sets != planExercise.serieTarget || reps != planExercise.repsTarget) {
            workoutDao.updatePlanExercise(planExercise.copy(serieTarget = sets, repsTarget = reps))
        }
    }

    /** Remembers how many sets an exercise of the routine is left with in a running workout (see [SessionSetCountEntity]). */
    suspend fun keepSetCount(count: SessionSetCountEntity) = workoutDao.upsertSetCount(count)

    suspend fun getSetCountsForSession(sessionId: Int): List<SessionSetCountEntity> = workoutDao.getSetCountsForSession(sessionId)

    /** Forgets the counts of an exercise of the routine whose sets were rebuilt (new prescription, swapped out). */
    suspend fun clearSetCounts(sessionId: Int, planExerciseId: Int) = workoutDao.clearSetCounts(sessionId, planExerciseId)

    suspend fun recordPrescriptionEdit(edit: SessionPrescriptionEditEntity): Long = workoutDao.insertPrescriptionEdit(edit)

    suspend fun getPrescriptionEditsForSession(sessionId: Int): List<SessionPrescriptionEditEntity> =
        workoutDao.getPrescriptionEditsForSession(sessionId)

    suspend fun getPrescriptionEditsForSessions(sessionIds: List<Int>): List<SessionPrescriptionEditEntity> =
        if (sessionIds.isEmpty()) emptyList() else workoutDao.getPrescriptionEditsForSessions(sessionIds)

    suspend fun setExcludedWeeks(planExerciseId: Int, weeks: Set<Int>) =
        workoutDao.setExcludedWeeks(planExerciseId, WeekSetCodec.encode(weeks))

    suspend fun setPlanCurrentWeek(planId: Int, week: Int) = workoutDao.setPlanCurrentWeek(planId, week)

    suspend fun getPlanCurrentWeek(planId: Int): Int? = workoutDao.getPlanCurrentWeek(planId)

    /** Removes a week from every exercise of the plan; later weeks shift down by one. */
    suspend fun deletePlanWeek(plan: WorkoutPlanEntity, week: Int) = workoutDao.deletePlanWeek(plan, week)

    /** Rewrites the rows of one session exercise after its prescription changed (see [PrescriptionSetSync]). */
    suspend fun applySetSync(result: SetSyncResult) =
        workoutDao.applySetChanges(result.toDelete, result.toUpdate, result.toInsert)

    /** Drops blocks of weeks beyond [weeksCount] after the plan has been shortened. */
    suspend fun trimPlanWeeks(planId: Int, weeksCount: Int) = workoutDao.deleteBlocksBeyondWeek(planId, weeksCount)

    suspend fun setSessionProgramWeek(sessionId: Int, week: Int?) = workoutDao.setSessionProgramWeek(sessionId, week)

    suspend fun deletePlanExercise(exercise: PlanExerciseEntity) = workoutDao.deletePlanExercise(exercise)

    suspend fun savePlanImage(image: WorkoutPlanImageEntity) = workoutDao.insertPlanImage(image)

    suspend fun deletePlanImage(image: WorkoutPlanImageEntity) = workoutDao.deletePlanImage(image)

    suspend fun deleteImagesForPlan(planId: Int) = workoutDao.deleteImagesForPlan(planId)

    suspend fun deleteExercisesForPlan(planId: Int) = workoutDao.deleteExercisesForPlan(planId)

    suspend fun resetPlanContent(planId: Int) {
        workoutDao.deleteExercisesForPlan(planId)
        workoutDao.deleteImagesForPlan(planId)
        // Also clear the cover/legacy image URI on the plan itself, otherwise
        // the auto-migration in RoutineDetailViewModel would re-add it as a plan image.
        workoutDao.clearPlanCoverImage(planId)
    }
    
    /** What a share of [planIds] could carry beyond the plain routine, so the user can be asked about it. */
    suspend fun exportOptionsFor(planIds: List<Int>): PlanRepository.ExportOptions = planRepository.exportOptionsFor(planIds)

    /**
     * @param includeMaximums also writes the sender's current 1RM of every advanced exercise, so %1RM
     * prescriptions resolve to kg on the receiving device (which only uses them where it has no 1RM yet).
     */
    suspend fun exportPlans(planIds: List<Int>, includeImages: Boolean = true, includeMaximums: Boolean = false): String {
        val plans = workoutDao.getPlansWithDetails(planIds)
        val exportDtos = plans.map { planWithDetails ->
            WorkoutPlanExportDto(
                nome = planWithDetails.plan.nome,
                note = planWithDetails.plan.note,
                sessioniTargetSettimana = planWithDetails.plan.sessioniTargetSettimana,
                giorniSettimana = planWithDetails.plan.giorniSettimana,
                dataInizio = planWithDetails.plan.dataInizio,
                dataFine = planWithDetails.plan.dataFine,
                weeksCount = planWithDetails.plan.weeksCount,
                currentWeek = planWithDetails.plan.currentWeek,
                autoAdvanceWeek = planWithDetails.plan.autoAdvanceWeek,
                // Only keep raw URIs when blobs are not included (legacy fallback);
                // otherwise the receiver restores images from blobs with fresh local URIs.
                imageUri = if (includeImages) null else planWithDetails.plan.imageUri,
                images = if (includeImages) emptyList() else planWithDetails.images.map { it.imageUri },
                imageBlobs = if (includeImages) {
                    buildList {
                        // Collect all unique URIs to encode
                        val uris = (listOfNotNull(planWithDetails.plan.imageUri) + planWithDetails.images.map { it.imageUri }).distinct()
                        uris.forEach { uri ->
                            platform.encodeImage(uri)?.let { add(it) }
                        }
                    }
                } else emptyList(),
                exercises = planWithDetails.exercises.map { exerciseWithDetails ->
                    // Only a custom exercise carries its muscles and equipment in the file: a preset has them in the catalog
                    val traits = exerciseWithDetails.exercise.takeIf { it.id >= ExerciseEntity.FIRST_CUSTOM_ID }
                        ?.let { ExerciseTraits.of(it) } ?: ExerciseTraits.EMPTY
                    PlanExerciseExportDto(
                        exerciseId = exerciseWithDetails.exercise.id,
                        exerciseName = exerciseWithDetails.exercise.nome,
                        exerciseCategory = exerciseWithDetails.exercise.categoria,
                        exerciseMuscles = traits.muscles.map { it.key }.ifEmpty { null },
                        exerciseEquipment = traits.equipment?.key,
                        serieTarget = exerciseWithDetails.planExercise.serieTarget,
                        repsTarget = exerciseWithDetails.planExercise.repsTarget,
                        repsMax = exerciseWithDetails.planExercise.repsMax,
                        recuperoTarget = exerciseWithDetails.planExercise.recuperoTarget,
                        ordine = exerciseWithDetails.planExercise.ordine,
                        supersetId = exerciseWithDetails.planExercise.supersetId,
                        exerciseType = exerciseWithDetails.planExercise.exerciseType,
                        durataTargetSecondi = exerciseWithDetails.planExercise.durataTargetSecondi,
                        distanzaTargetKm = exerciseWithDetails.planExercise.distanzaTargetKm,
                        cardioCategoria = exerciseWithDetails.planExercise.cardioCategoria,
                        excludedWeeks = exerciseWithDetails.planExercise.excludedWeeks,
                        oneRepMaxKg = if (includeMaximums && exerciseWithDetails.isAdvanced) {
                            oneRepMaxDao.getCurrentOnce(exerciseWithDetails.exercise.id)?.weightKg
                        } else null,
                        blocks = exerciseWithDetails.blocks.sortedWith(compareBy({ it.week }, { it.ordine })).map { block ->
                            com.emanuel5014.trainable.data.remote.dto.PrescriptionBlockExportDto(
                                week = block.week,
                                ordine = block.ordine,
                                sets = block.sets,
                                reps = block.reps,
                                repMode = block.repMode,
                                totalReps = block.totalReps,
                                intensityType = block.intensityType,
                                intensityValue = block.intensityValue,
                                techniques = block.techniques,
                                restSeconds = block.restSeconds,
                                note = block.note
                            )
                        }
                    )
                }
            )
        }
        return TrainablePlanParser.encode(exportDtos)
    }

    /**
     * Imports plans from a .trainableplan payload (v2 envelope, v1 list or v1 single object).
     * @return number of plans actually imported.
     */
    suspend fun importPlans(jsonData: String): Int {
        val user = userDao.getUser().first() ?: return 0
        val importDtos = TrainablePlanParser.decode(jsonData)
        if (importDtos.isEmpty()) return 0

        val currentPlans = workoutDao.getAllPlans().first()
        // Also the exercises deleted from the library: an imported routine that uses one brings it back instead of duplicating it
        val knownExercises = exerciseDao.getAllExercisesIncludingDeleted().first().toMutableList()
        // Exercises merged into another are looked up under their old name and id, and land on the one they were merged into
        val merges = exerciseDao.getExerciseMerges()
        var nextOrder = (currentPlans.maxOfOrNull { it.ordine } ?: -1) + 1
        var imported = 0

        importDtos.forEach { dto ->
            var insertedPlan: WorkoutPlanEntity? = null
            try {
                // Remap superset ids per imported plan so they never collide
                // with existing plans nor across imported plans.
                val supersetRemap = mutableMapOf<String, String>()
                fun remapSuperset(raw: String?): String? {
                    if (raw == null) return null
                    return supersetRemap.getOrPut(raw) { Uuid.random().toString() }
                }

                val newPlan = WorkoutPlanEntity(
                    userId = user.id,
                    nome = dto.nome,
                    dataInizio = dto.dataInizio ?: Clock.System.now().toEpochMilliseconds(),
                    dataFine = dto.dataFine,
                    note = dto.note,
                    isActive = true,
                    sessioniTargetSettimana = dto.sessioniTargetSettimana,
                    imageUri = null,
                    ordine = nextOrder++,
                    giorniSettimana = dto.giorniSettimana,
                    weeksCount = dto.weeksCount.coerceIn(1, 52),
                    // An imported program always starts from its first week
                    currentWeek = 1,
                    autoAdvanceWeek = dto.autoAdvanceWeek
                )
                val planId = workoutDao.insertPlan(newPlan).toInt()
                insertedPlan = newPlan.copy(id = planId)

                val imagesToInsert = mutableListOf<WorkoutPlanImageEntity>()

                // 1. From encoded blobs (restored to fresh local files)
                if (dto.imageBlobs.isNotEmpty()) {
                    dto.imageBlobs.forEachIndexed { index, blob ->
                        platform.saveImage(blob)?.let { newUri ->
                            imagesToInsert.add(WorkoutPlanImageEntity(planId = planId, imageUri = newUri, ordine = index))
                        }
                    }
                } else {
                    // 2. Legacy: raw URIs from the sender device (kept for backward
                    // compatibility, but they may not resolve on this device).
                    dto.images.forEachIndexed { index, uri ->
                        imagesToInsert.add(WorkoutPlanImageEntity(planId = planId, imageUri = uri, ordine = index))
                    }

                    // 3. Fallback for old single 'imageUri' if 'images' is empty
                    if (imagesToInsert.isEmpty() && dto.imageUri != null) {
                        imagesToInsert.add(WorkoutPlanImageEntity(planId = planId, imageUri = dto.imageUri, ordine = 0))
                    }
                }

                if (imagesToInsert.isNotEmpty()) {
                    workoutDao.insertPlanImages(imagesToInsert)
                    // Point the cover only at an image that actually resolves locally:
                    // prefer a blob-restored image, otherwise leave the cover empty
                    // instead of referencing a foreign URI.
                    val cover = if (dto.imageBlobs.isNotEmpty()) {
                        imagesToInsert.firstOrNull()
                    } else {
                        null
                    }
                    cover?.let { firstImage ->
                        workoutDao.updatePlan(newPlan.copy(id = planId, imageUri = firstImage.imageUri))
                    }
                }

                val exercisesToInsert = mutableListOf<Triple<PlanExerciseEntity, List<com.emanuel5014.trainable.data.remote.dto.PrescriptionBlockExportDto>, Float?>>()

                dto.exercises.forEach { exerciseDto ->
                    val finalExerciseId: Int? = when (
                        val match = ImportedExerciseMatcher.match(
                            ExerciseMerges.aliasView(knownExercises, merges),
                            ExerciseMerges.winnerOf(exerciseDto.exerciseId, merges),
                            exerciseDto.exerciseName
                        )
                    ) {
                        is ImportedExerciseMatcher.Match.Existing -> {
                            if (match.exercise.isDeleted) {
                                exerciseDao.setExerciseDeleted(match.exercise.id, false)
                                val index = knownExercises.indexOfFirst { it.id == match.exercise.id }
                                // The real row, not the match: it can be a winner under the name of an exercise merged into it
                                if (index >= 0) knownExercises[index] = knownExercises[index].copy(isDeleted = false)
                            }
                            match.exercise.id
                        }
                        ImportedExerciseMatcher.Match.Unresolvable -> null
                        ImportedExerciseMatcher.Match.CreateCustom -> try {
                            val maxId = knownExercises.maxOfOrNull { it.id } ?: exerciseDao.getMaxId()
                            val newId = if (maxId < ImportedExerciseMatcher.FIRST_CUSTOM_ID) ImportedExerciseMatcher.FIRST_CUSTOM_ID else maxId + 1
                            // Unknown keys of a file from another version are dropped, never an error
                            val traits = ExerciseTraits.forStorage(
                                newId, ExerciseTraits.fromKeys(exerciseDto.exerciseMuscles.orEmpty(), exerciseDto.exerciseEquipment)
                            )
                            val newExercise = ExerciseEntity(
                                id = newId,
                                nome = exerciseDto.exerciseName!!.trim(),
                                categoria = exerciseDto.exerciseCategory ?: "Custom",
                                muscles = traits.muscles,
                                equipment = traits.equipment
                            )
                            exerciseDao.insertExercise(newExercise)
                            knownExercises.add(newExercise)
                            newId
                        } catch (e: Exception) {
                            e.printStackTrace()
                            null
                        }
                    }

                    if (finalExerciseId != null) {
                        exercisesToInsert.add(
                            Triple(
                                PlanExerciseEntity(
                                    planId = planId,
                                    exerciseId = finalExerciseId,
                                    serieTarget = exerciseDto.serieTarget,
                                    repsTarget = exerciseDto.repsTarget,
                                    // A range only counts next to a plain bottom number, never next to a per-set list
                                    repsMax = exerciseDto.repsMax?.takeIf { RepRange.of(exerciseDto.repsTarget.trim().toIntOrNull(), it) != null },
                                    recuperoTarget = exerciseDto.recuperoTarget,
                                    ordine = exerciseDto.ordine,
                                    supersetId = remapSuperset(exerciseDto.supersetId),
                                    exerciseType = exerciseDto.exerciseType,
                                    durataTargetSecondi = exerciseDto.durataTargetSecondi,
                                    distanzaTargetKm = exerciseDto.distanzaTargetKm,
                                    cardioCategoria = exerciseDto.cardioCategoria,
                                    excludedWeeks = exerciseDto.excludedWeeks
                                ),
                                exerciseDto.blocks,
                                exerciseDto.oneRepMaxKg
                            )
                        )
                    }
                }

                exercisesToInsert.forEach { (entity, blocks, sharedMaximumKg) ->
                    val planExerciseId = workoutDao.insertPlanExercise(entity).toInt()
                    // Someone else's 1RM only fills a gap: it never replaces one the user already has
                    if (sharedMaximumKg != null && sharedMaximumKg > 0f && oneRepMaxDao.getCurrentOnce(entity.exerciseId) == null) {
                        oneRepMaxDao.insert(
                            OneRepMaxEntity(
                                exerciseId = entity.exerciseId,
                                weightKg = sharedMaximumKg,
                                date = Clock.System.now().toEpochMilliseconds(),
                                source = OneRepMaxEntity.SOURCE_IMPORTED
                            )
                        )
                    }
                    if (blocks.isNotEmpty()) {
                        workoutDao.insertBlocks(blocks.map { b ->
                            PlanExerciseBlockEntity(
                                planExerciseId = planExerciseId,
                                week = b.week.coerceAtLeast(1),
                                ordine = b.ordine,
                                sets = b.sets,
                                reps = b.reps,
                                repMode = b.repMode,
                                totalReps = b.totalReps,
                                intensityType = b.intensityType,
                                intensityValue = b.intensityValue,
                                techniques = b.techniques,
                                restSeconds = b.restSeconds,
                                note = b.note
                            )
                        })
                    }
                }
                imported++
            } catch (e: Exception) {
                e.printStackTrace()
                // Skip the broken plan and continue with the rest, without leaving a half-imported one behind
                insertedPlan?.let { runCatching { workoutDao.deletePlan(it) } }
            }
        }
        return imported
    }

    suspend fun deletePlan(plan: WorkoutPlanEntity) = planRepository.deletePlan(plan)
    
    private fun triggerWidgetUpdate() = platform.onWorkoutsChanged()

    suspend fun startSession(planId: Int, timestamp: Long, isFinished: Boolean = false, note: String? = null): Long {
        val sessionId = workoutDao.insertSession(WorkoutSessionEntity(planId = planId, timestamp = timestamp, isFinished = isFinished, noteSessione = note))
        triggerWidgetUpdate()
        return sessionId
    }

    suspend fun startQuickWorkoutSession(timestamp: Long, name: String? = null): Long {
        val user = userDao.getUser().first() ?: return -1
        val allPlans = workoutDao.getAllPlans().first()
        val quickWorkoutPlan = allPlans.find { it.nome == "Quick Workout" && it.note == "SYSTEM_PLAN" }
            ?: allPlans.find { it.nome == "Allenamento Veloce" && it.note == "SYSTEM_PLAN" }
            ?: run {
                val newId = workoutDao.insertPlan(
                    WorkoutPlanEntity(
                        userId = user.id,
                        nome = "Quick Workout",
                        note = "SYSTEM_PLAN",
                        dataInizio = Clock.System.now().toEpochMilliseconds(),
                        isActive = false
                    )
                )
                workoutDao.getAllPlans().first().find { it.id == newId.toInt() }!!
            }
        
        return startSession(
            planId = quickWorkoutPlan.id,
            timestamp = timestamp,
            note = name
        )
    }
    
    /** What the routine made from workout [sessionId] would hold, for the sheet that shows it before it is created. */
    suspend fun routineDraftsOf(sessionId: Int): List<RoutineExerciseDraft> {
        val sets = workoutDao.getSessionWithSets(sessionId).first()?.sets ?: return emptyList()
        return RoutineFromWorkout.drafts(sets, workoutDao.getCardioLogsForSession(sessionId).first())
    }

    /**
     * Creates a routine named [name] from workout [sessionId] (see [RoutineFromWorkout]) and moves the workout into it,
     * so the routine starts with it as its last time. The routine starts on the day of the workout, so the start-date
     * cutoff keeps it. A workout of a real routine stays where it is: only quick and custom ones move.
     * Null when there is nothing to make a routine of.
     */
    suspend fun createRoutineFromWorkout(sessionId: Int, name: String): RoutineFromWorkoutResult? {
        val user = userDao.getUser().first() ?: return null
        val session = workoutDao.getSessionWithSets(sessionId).first()?.session ?: return null
        val drafts = routineDraftsOf(sessionId)
        if (drafts.isEmpty() || name.isBlank()) return null
        val previousPlan = workoutDao.getPlanOnce(session.planId)
        val moves = previousPlan?.isSystemPlan == true
        val supersetIds = drafts.mapNotNull { it.supersetKey }.distinct().associateWith { Uuid.random().toString() }
        val exercises = drafts.mapIndexed { index, draft ->
            PlanExerciseEntity(
                planId = 0,
                exerciseId = draft.exerciseId,
                serieTarget = draft.sets,
                repsTarget = draft.repsTarget,
                repsMax = draft.repsMax,
                recuperoTarget = draft.restSeconds,
                ordine = index,
                supersetId = draft.supersetKey?.let { supersetIds[it] },
                exerciseType = draft.exerciseType,
                durataTargetSecondi = draft.durationSeconds,
                distanzaTargetKm = draft.distanceKm,
                cardioCategoria = if (draft.isCardio) "Cardio" else null
            ) to draft.blocks.mapIndexed { order, block -> PlanExerciseBlockEntity.fromDomain(block, 0, 1, order) }
        }
        val routineName = name.trim()
        // The workout's own name became the routine's: it now goes by the routine
        val sessionName = session.noteSessione?.takeUnless { it.trim().equals(routineName, ignoreCase = true) }
        val nextOrder = (workoutDao.getAllPlans().first().maxOfOrNull { it.ordine } ?: -1) + 1
        val plan = WorkoutPlanEntity(
            userId = user.id,
            nome = routineName,
            dataInizio = session.timestamp,
            isActive = true,
            ordine = nextOrder
        )
        val planId = workoutDao.createPlanFromSession(plan, exercises, sessionId.takeIf { moves }, sessionName)
        triggerWidgetUpdate()
        return RoutineFromWorkoutResult(
            planId = planId,
            sessionId = sessionId,
            previousPlanId = session.planId,
            previousName = session.noteSessione,
            movedWorkout = moves
        )
    }

    /** Takes back [createRoutineFromWorkout]: the workout goes back to where it was and the routine is deleted. */
    suspend fun undoRoutineFromWorkout(result: RoutineFromWorkoutResult) {
        val plan = workoutDao.getPlanOnce(result.planId) ?: return
        if (result.movedWorkout) {
            workoutDao.undoPlanFromSession(plan, result.sessionId, result.previousPlanId, result.previousName)
        } else {
            workoutDao.deletePlan(plan)
        }
        triggerWidgetUpdate()
    }

    fun getSessionWithSets(sessionId: Int): Flow<SessionWithSets?> = workoutDao.getSessionWithSets(sessionId)

    fun getSessionWithDetails(sessionId: Int): Flow<SessionWithDetails?> = workoutDao.getSessionWithDetails(sessionId)

    fun getAllSessionsWithDetails(): Flow<List<SessionWithDetails>> = workoutDao.getAllSessionsWithDetails()

    fun getAllSessions(): Flow<List<WorkoutSessionEntity>> = workoutDao.getAllSessions()

    suspend fun recentCardioExercises(limit: Int = 12): List<RecentCardio> = workoutDao.recentCardioExercises(limit)

    fun getCardioSessionCountSince(sinceTimestamp: Long): Flow<Int> = workoutDao.getCardioSessionCountSince(sinceTimestamp)
    
    fun getRecentSessions(limit: Int = 10): Flow<List<WorkoutSessionEntity>> = workoutDao.getRecentSessions(limit)

    /** The last [limit] finished workouts with their sets and cardio, newest first. */
    fun getRecentSessionsWithDetails(limit: Int): Flow<List<SessionWithDetails>> = workoutDao.getRecentSessionsWithDetails(limit)

    /** When each exercise was last done, strength and cardio alike (see [WorkoutDao.getExerciseLastDone]). */
    suspend fun getExerciseLastDone(): List<ExerciseLastDone> = workoutDao.getExerciseLastDone()

    /** The sets of the exercise in its last finished workout of any routine, quick ones included (not a deload). */
    suspend fun getLastWorkoutSetsForExercise(exerciseId: Int): List<SetLogEntity> =
        workoutDao.getLastFinishedSetsForExercise(exerciseId).first()

    fun getUnfinishedSessions(): Flow<List<WorkoutSessionEntity>> = workoutDao.getUnfinishedSessions()

    fun getUnfinishedSessionsWithPlanName(): Flow<List<SessionWithPlanName>> = workoutDao.getUnfinishedSessionsWithPlanName()

    fun countPlanExercises(planId: Int): Flow<Int> = workoutDao.countPlanExercises(planId)

    suspend fun setSessionFinished(sessionId: Int, durationMs: Long? = null) {
        workoutDao.setSessionFinished(sessionId)
        if (durationMs != null) {
            workoutDao.setSessionDuration(sessionId, durationMs)
        }
        triggerWidgetUpdate()
    }

    suspend fun updateRestTimer(sessionId: Int, endTime: Long?, totalSeconds: Int?) = workoutDao.updateRestTimer(sessionId, endTime, totalSeconds)

    suspend fun updateWarmupTimer(sessionId: Int, endTime: Long?, totalSeconds: Int?) = workoutDao.updateWarmupTimer(sessionId, endTime, totalSeconds)

    /** Writes the rest only if it still ends at [expectedEnd] (a button pressed outside the workout must not undo a newer one). */
    suspend fun compareAndSetRestTimer(sessionId: Int, startedAt: Long, expectedEnd: Long, endTime: Long?, totalSeconds: Int?): Boolean =
        workoutDao.compareAndSetRestTimer(sessionId, startedAt, expectedEnd, endTime, totalSeconds) == 1

    /** As [compareAndSetRestTimer], for the warm-up. */
    suspend fun compareAndSetWarmupTimer(sessionId: Int, startedAt: Long, expectedEnd: Long, endTime: Long?, totalSeconds: Int?): Boolean =
        workoutDao.compareAndSetWarmupTimer(sessionId, startedAt, expectedEnd, endTime, totalSeconds) == 1

    suspend fun updateCardioTimer(sessionId: Int, seconds: Int, running: Boolean, paused: Boolean, startedAt: Long?) = workoutDao.updateCardioTimer(sessionId, seconds, running, paused, startedAt)

    suspend fun updateSetTimer(sessionId: Int, seconds: Int, running: Boolean, paused: Boolean, startedAt: Long?) = workoutDao.updateSetTimer(sessionId, seconds, running, paused, startedAt)
    
    /**
     * Writes a new row. Without an equipment of its own it takes the one the other rows of the same exercise of the
     * session were moved to ([setInstanceEquipment]), so a row built without it never splits an exercise in two.
     */
    suspend fun logSet(set: SetLogEntity): Long = workoutDao.insertSet(
        if (set.equipmentId != null) set
        else set.copy(equipmentId = workoutDao.getEquipmentOfInstance(set.sessionId, set.exerciseId, set.ordineEsercizio))
    )
    
    suspend fun saveCardioLog(cardio: CardioLogEntity): Long = workoutDao.insertCardioLog(cardio)

    suspend fun updateCardioLog(cardio: CardioLogEntity) = workoutDao.updateCardioLog(cardio)

    fun getCardioLogsForSession(sessionId: Int): Flow<List<CardioLogEntity>> = workoutDao.getCardioLogsForSession(sessionId)

    suspend fun updateCardioSetValues(id: Int, seconds: Int, km: Float, note: String?, rpe: Float?) =
        workoutDao.updateCardioSetValues(id, seconds, km, note, rpe)

    suspend fun updateCardioRpe(id: Int, rpe: Float?) = workoutDao.updateCardioRpe(id, rpe)

    suspend fun updateCardioNote(id: Int, note: String?) = workoutDao.updateCardioNote(id, note)

    suspend fun updateCardioSetNumber(id: Int, number: Int) = workoutDao.updateCardioSetNumber(id, number)

    /** Moves one cardio row to [order] in its session, writing nothing else of it. */
    suspend fun updateCardioOrder(id: Int, order: Int) = workoutDao.updateCardioOrder(id, order)

    /** A cardio workout on its own (quick cardio): one set of [exerciseId], under the system "Cardio" routine. */
    suspend fun saveCardioSession(
        exerciseId: Int,
        exerciseName: String,
        distanceKm: Float,
        seconds: Int,
        timestamp: Long,
        note: String? = null
    ) {
        val user = userDao.getUser().first() ?: return

        // Find or create "Cardio" plan with system tag
        val plans = workoutDao.getAllPlans().first()
        var cardioPlan = plans.find { it.nome == "Cardio" && it.note == "SYSTEM_PLAN" }
            ?: plans.find { it.nome == "Cardio" && it.note == null && !it.isActive } // Legacy check

        if (cardioPlan == null) {
            val newPlan = WorkoutPlanEntity(
                userId = user.id,
                nome = "Cardio",
                note = "SYSTEM_PLAN",
                dataInizio = Clock.System.now().toEpochMilliseconds(),
                isActive = false, // Not a regular training plan
                ordine = (plans.maxOfOrNull { it.ordine } ?: -1) + 1
            )
            val planId = workoutDao.insertPlan(newPlan).toInt()
            cardioPlan = newPlan.copy(id = planId)
        } else if (cardioPlan.note == null) {
            // Tag legacy plan
            cardioPlan = cardioPlan.copy(note = "SYSTEM_PLAN")
            workoutDao.updatePlan(cardioPlan)
        }

        val sessionId = workoutDao.insertSession(
            WorkoutSessionEntity(
                planId = cardioPlan.id,
                timestamp = timestamp,
                isFinished = true
            )
        ).toInt()

        workoutDao.insertCardioLog(
            CardioLogEntity(
                sessionId = sessionId,
                categoria = exerciseName,
                distanza = distanceKm,
                durataSecondi = seconds,
                timestamp = timestamp,
                note = note,
                exerciseId = exerciseId
            )
        )
    }

    suspend fun createEmptyManualSession(timestamp: Long): Long {
        val user = userDao.getUser().first() ?: return -1
        val allPlans = workoutDao.getAllPlans().first()
        val customPlan = allPlans.find { it.nome == "Custom Workout" && it.note == "SYSTEM_PLAN" }
            ?: allPlans.find { it.nome == "Custom Workout" && it.note == null && !it.isActive } // Legacy
            ?: run {
                val newId = workoutDao.insertPlan(
                    WorkoutPlanEntity(
                        userId = user.id,
                        nome = "Custom Workout",
                        note = "SYSTEM_PLAN",
                        dataInizio = Clock.System.now().toEpochMilliseconds(),
                        isActive = false
                    )
                )
                // Retrieve the inserted plan
                workoutDao.getAllPlans().first().find { it.id == newId.toInt() }!!
            }
        
        if (customPlan.note == null) {
            workoutDao.updatePlan(customPlan.copy(note = "SYSTEM_PLAN"))
        }

        return workoutDao.insertSession(
            WorkoutSessionEntity(
                planId = customPlan.id,
                timestamp = timestamp,
                isFinished = true
            )
        )
    }

    suspend fun createManualSessionFromPlan(planId: Int, timestamp: Long): Long {
        val planDetails = workoutDao.getPlanWithDetails(planId).first() ?: return -1
        
        // Find last session for this plan to autocomplete values
        val lastSession = workoutDao.getLastFinishedSessionForPlan(planId, historySince(planId)).first()
        val lastSessionSets = lastSession?.let { workoutDao.getSessionWithSets(it.id).first()?.sets }
        
        val advanced = userPreferencesRepository.advancedProgrammingEnabled.first()
        val repsFromLast = userPreferencesRepository.repsFromLastWorkout.first()
        val week = if (advanced) planDetails.plan.currentWeek.coerceIn(1, planDetails.plan.weeksCount.coerceAtLeast(1)) else 1
        val sessionId = workoutDao.insertSession(
            WorkoutSessionEntity(
                planId = planId,
                timestamp = timestamp,
                isFinished = true,
                programWeek = if (advanced && planDetails.plan.weeksCount > 1) week else null
            )
        )
        
        planDetails.exercises.forEach { exerciseWithDetails ->
            val planEx = exerciseWithDetails.planExercise
            val exerciseId = planEx.exerciseId
            val resolved = if (advanced) exerciseWithDetails.resolve(week) else ResolvedPrescription.Legacy
            if (resolved is ResolvedPrescription.Excluded) return@forEach
            if (resolved is ResolvedPrescription.Blocks) {
                // Advanced exercise: one row per planned set, carrying the prescription snapshot
                val prevByBlock = lastSessionSets?.filter { it.exerciseId == exerciseId && it.blockIndex != null }
                    ?.sortedBy { it.numeroSerie }?.groupBy { it.blockIndex!! }.orEmpty()
                PrescriptionExpander.expand(resolved.blocks).forEachIndexed { index, planned ->
                    val prevSet = prevByBlock[planned.blockIndex]?.getOrNull(planned.indexInBlock)
                    workoutDao.insertSet(
                        SetLogEntity(
                            sessionId = sessionId.toInt(),
                            exerciseId = exerciseId,
                            pesoSollevato = planned.fixedWeightKg ?: prevSet?.pesoSollevato ?: 0f,
                            repsEffettive = planned.targetReps ?: prevSet?.repsEffettive ?: 0,
                            numeroSerie = index + 1,
                            ordineEsercizio = planEx.ordine,
                            supersetId = planEx.supersetId,
                            targetPercent = planned.percent,
                            targetRpe = planned.targetRpe,
                            targetReps = planned.targetReps?.toString() ?: if (planned.repMode == com.emanuel5014.trainable.domain.prescription.RepMode.AMRAP) "MAX" else null,
                            repMode = planned.repMode.code,
                            blockIndex = planned.blockIndex,
                            techniques = com.emanuel5014.trainable.domain.prescription.TechniqueCodec.encode(planned.techniques),
                            targetTotalReps = planned.totalReps
                        )
                    )
                }
                return@forEach
            }
            
            // Try to find sets for this exercise in the last session
            val prevSets = lastSessionSets?.filter { it.exerciseId == exerciseId }?.sortedBy { it.numeroSerie }
            
            val numSets = if (prevSets != null && prevSets.isNotEmpty()) {
                prevSets.size
            } else if (planEx.serieTarget > 0) {
                planEx.serieTarget
            } else {
                3
            }
            
            // A routine's first workout has nothing to copy: start from the exercise's starting weight (if on)
            val startWeight = if (prevSets.isNullOrEmpty()) startingWeightFor(planEx, exerciseId) else 0f
            // Planned reps per set: a single number for every set, a range starts at its bottom, "8-6-4-2" goes set by set
            val plannedReps = if (planEx.repsTarget.split("-").any { it.trim().toIntOrNull() != null }) {
                LegacyReps.parse(planEx.repsTarget, numSets)
            } else emptyList()
            // Timed exercises keep their kind: the hold or interval of the routine (a hold copies last time's)
            val kind = SetLogKind.ofExerciseType(planEx.exerciseType)
            // The routine's reps win over last time's, unless the setting says last time's or the reps are what
            // progresses (see LegacyReps.startingReps)
            val repsProgress = repsFromLast || kind != SetLogKind.STRENGTH || planEx.repsRange != null
            val planSeconds = planEx.durataTargetSecondi ?: 45
            for (i in 1..numSets) {
                val prevSet = prevSets?.getOrNull(i - 1)
                val seconds = when (kind) {
                    SetLogKind.TIME_AND_WEIGHT -> prevSet?.durataSecondi ?: planSeconds
                    SetLogKind.TIME_AND_REPS -> planSeconds
                    SetLogKind.STRENGTH -> null
                }
                workoutDao.insertSet(
                    SetLogEntity(
                        sessionId = sessionId.toInt(),
                        exerciseId = exerciseId,
                        pesoSollevato = if (kind == SetLogKind.TIME_AND_REPS) 0f else prevSet?.pesoSollevato ?: startWeight,
                        repsEffettive = when {
                            kind == SetLogKind.TIME_AND_WEIGHT -> 0
                            repsProgress -> prevSet?.repsEffettive ?: plannedReps.getOrNull(i - 1) ?: 10
                            else -> plannedReps.getOrNull(i - 1) ?: prevSet?.repsEffettive ?: 10
                        },
                        numeroSerie = i,
                        ordineEsercizio = planEx.ordine,
                        supersetId = planEx.supersetId,
                        durataSecondi = seconds,
                        exerciseType = kind.rowType
                    ).withRepsRange(planEx.repsRange.takeIf { planEx.exerciseType == "strength" })
                )
            }
        }
        triggerWidgetUpdate()
        return sessionId
    }

    /** Rewrites a row; without an equipment it keeps the one the row has (the callers rebuild rows without it). */
    suspend fun updateSet(set: SetLogEntity) = workoutDao.updateSet(
        if (set.equipmentId != null || set.id == 0) set else set.copy(equipmentId = workoutDao.getEquipmentOfSet(set.id))
    )

    // ---- Equipment: the specific cable or machine an exercise is done on ----

    /** Every piece of equipment of every exercise, oldest first. */
    fun getAllEquipment(): Flow<List<ExerciseEquipmentEntity>> = exerciseDao.getAllEquipment()

    fun getEquipmentFor(exerciseId: Int): Flow<List<ExerciseEquipmentEntity>> = exerciseDao.getEquipmentFor(exerciseId)

    /** Adds a piece of equipment to the exercise; a name it already has (ignoring case) gives that one back. */
    suspend fun addEquipment(exerciseId: Int, name: String): Int {
        val clean = name.trim().take(EQUIPMENT_NAME_MAX)
        exerciseDao.getEquipmentFor(exerciseId).first().firstOrNull { it.name.equals(clean, ignoreCase = true) }?.let { return it.id }
        return exerciseDao.insertEquipment(
            ExerciseEquipmentEntity(exerciseId = exerciseId, name = clean, createdAt = Clock.System.now().toEpochMilliseconds())
        ).toInt()
    }

    suspend fun renameEquipment(id: Int, name: String) = exerciseDao.renameEquipment(id, name.trim().take(EQUIPMENT_NAME_MAX))

    /** Saves the machine setup of one piece of equipment as typed (cleaned by [SetupNote.clean]); blank clears it. */
    suspend fun setEquipmentSetupNote(id: Int, text: String?) = exerciseDao.setEquipmentSetupNote(id, SetupNote.clean(text))

    /** Deletes a piece of equipment: the sets done on it are kept, as done on no equipment. */
    suspend fun deleteEquipment(id: Int) {
        workoutDao.clearEquipmentFromSets(id)
        exerciseDao.deleteEquipment(id)
    }

    /** The equipment the exercise was last done on (null: none, or never done). */
    suspend fun getLastEquipmentForExercise(exerciseId: Int): Int? = workoutDao.getLastEquipmentForExercise(exerciseId)

    /** Moves every row of one exercise of the session to [equipmentId] (null: none). */
    suspend fun setInstanceEquipment(sessionId: Int, exerciseId: Int, order: Int, equipmentId: Int?) =
        workoutDao.setInstanceEquipment(sessionId, exerciseId, order, equipmentId)

    /** The sets of the exercise in the routine's last finished workout on [equipmentId] since its start date. */
    suspend fun getLastSessionSetsOnEquipment(planId: Int, exerciseId: Int, equipmentId: Int, limitSets: Int): List<SetLogEntity> =
        workoutDao.getLastSessionSetsOnEquipment(planId, exerciseId, equipmentId, limitSets, historySince(planId))

    /** The sets of the exercise in its last finished workout on [equipmentId], in any routine or quick workout. */
    suspend fun getLastWorkoutSetsOnEquipment(exerciseId: Int, equipmentId: Int): List<SetLogEntity> =
        workoutDao.getLastFinishedSetsOnEquipment(exerciseId, equipmentId)

    /** The last working set of the exercise done on anything but [equipmentId]: a start to offer the first time on it. */
    suspend fun getLastWorkingSetOffEquipment(exerciseId: Int, equipmentId: Int): SetLogEntity? =
        workoutDao.getLastWorkingSetOffEquipment(exerciseId, equipmentId)

    suspend fun deleteSet(set: SetLogEntity) = workoutDao.deleteSet(set)

    suspend fun deleteCardioLog(cardio: CardioLogEntity) = workoutDao.deleteCardioLog(cardio)
    
    fun getPreviousSetsForExercise(exerciseId: Int): Flow<List<SetLogEntity>> = workoutDao.getPreviousSetsForExercise(exerciseId)

    fun getLastFinishedSetsForExercise(exerciseId: Int): Flow<List<SetLogEntity>> = workoutDao.getLastFinishedSetsForExercise(exerciseId)

    /** Every completed set of the exercise in a finished workout, newest first (see [WorkoutDao.getSetHistoryForExercise]). */
    fun getSetHistoryForExercise(exerciseId: Int): Flow<List<ExerciseSetWithSession>> = workoutDao.getSetHistoryForExercise(exerciseId)

    /** Every exercise by id, hidden ones included: a cardio log shows the name of the exercise it is linked to, even a removed one. */
    fun getExercisesById(): Flow<Map<Int, ExerciseEntity>> =
        exerciseDao.getAllExercisesIncludingDeleted().map { list -> list.associateBy { it.id } }

    /** Every completed cardio set linked to the exercise in a finished workout, newest first (see [WorkoutDao.getCardioHistoryForExercise]). */
    fun getCardioHistoryForExercise(exerciseId: Int): Flow<List<CardioSetWithSession>> = workoutDao.getCardioHistoryForExercise(exerciseId)

    /** Weight in kg the exercise was last lifted with in any routine, null if never. */
    suspend fun getLastWorkingWeightForExercise(exerciseId: Int): Float? = workoutDao.getLastWorkingWeightForExercise(exerciseId)

    /**
     * The weight (kg) the sets of an exercise start from when its routine has no workout to copy them from:
     * the one set on the exercise, else the last one used for it in any routine. 0 with starting weights off.
     */
    suspend fun startingWeightFor(planExercise: PlanExerciseEntity?, exerciseId: Int, onEquipment: Boolean = false): Float {
        if (!userPreferencesRepository.startingWeightEnabled.first()) return 0f
        val preset = planExercise?.weightPreset
        // On a specific piece of equipment the weight used on another one is no start: the lifter chooses it
        val lastUsed = if ((preset != null && preset > 0f) || onEquipment) null else workoutDao.getLastWorkingWeightForExercise(exerciseId)
        return StartingWeight.resolve(enabled = true, presetKg = preset, lastUsedKg = lastUsed)
    }

    /** The sets of the exercise in the routine's last finished workout since its start date (see [RoutineHistory]). */
    suspend fun getLastSessionSetsForExercise(planId: Int, exerciseId: Int, limitSets: Int): List<SetLogEntity> =
        workoutDao.getLastSessionSetsForExercise(planId, exerciseId, limitSets, historySince(planId)).first()

    private suspend fun historySince(planId: Int): Long =
        workoutDao.getPlanOnce(planId)?.let { RoutineHistory.since(it.dataInizio, it.isSystemPlan) } ?: 0L

    suspend fun deleteSession(sessionId: Int) {
        workoutDao.deleteSession(sessionId)
        _deletedSessions.emit(sessionId)
        triggerWidgetUpdate()
    }

    suspend fun updateSession(session: WorkoutSessionEntity) = workoutDao.updateSession(session)

    suspend fun updateSessionName(sessionId: Int, name: String?) = workoutDao.updateSessionName(sessionId, name)

    /** A deload workout leaves statistics, records and the next workout's values; the widgets may count it (setting). */
    suspend fun setSessionDeload(sessionId: Int, deload: Boolean) {
        workoutDao.updateSessionDeload(sessionId, deload)
        triggerWidgetUpdate()
    }

    suspend fun updateSessionDetails(sessionId: Int, name: String?, timestamp: Long, durationMs: Long?) =
        workoutDao.updateSessionDetails(sessionId, name, timestamp, durationMs)

    suspend fun deleteExerciseFromSession(sessionId: Int, exerciseId: Int) = 
        workoutDao.deleteExerciseFromSession(sessionId, exerciseId)

    /** Rewrites the rows with their new order; rows built without an equipment keep the one they have. */
    suspend fun updateSetOrders(sets: List<SetLogEntity>) = workoutDao.updateSetOrders(
        sets.map { if (it.equipmentId != null || it.id == 0) it else it.copy(equipmentId = workoutDao.getEquipmentOfSet(it.id)) }
    )

    suspend fun updateExerciseOrderInSession(sessionId: Int, exerciseId: Int, order: Int) = workoutDao.updateExerciseOrderInSession(sessionId, exerciseId, order)

    /** Moves the rows of one exercise of the session to a new order, with the program edits made to it. */
    suspend fun moveExerciseRows(sessionId: Int, exerciseId: Int, from: Int, to: Int) {
        workoutDao.moveExerciseRows(sessionId, exerciseId, from, to)
        workoutDao.moveEditRows(sessionId, exerciseId, from, to)
    }

    /** Follows runs that got a new order with the program edits made to them. */
    suspend fun moveRunEdits(sessionId: Int, moves: List<RunMove>) = workoutDao.moveRunEdits(sessionId, moves)

    suspend fun moveCardioRows(sessionId: Int, exerciseId: Int, from: Int, to: Int) =
        workoutDao.moveCardioRows(sessionId, exerciseId, from, to)

    /** Links (or unlinks, with null) the rows of one exercise of the session to a superset. */
    suspend fun setExerciseSuperset(sessionId: Int, exerciseId: Int, order: Int, supersetId: String?) =
        workoutDao.setExerciseSuperset(sessionId, exerciseId, order, supersetId)

    suspend fun deleteExerciseRows(sessionId: Int, exerciseId: Int, order: Int) =
        workoutDao.deleteExerciseRows(sessionId, exerciseId, order)

    suspend fun deleteCardioRows(sessionId: Int, exerciseId: Int, order: Int) =
        workoutDao.deleteCardioRows(sessionId, exerciseId, order)

    suspend fun deleteUncompletedSetsForSession(sessionId: Int) = workoutDao.deleteUncompletedSetsForSession(sessionId)

    suspend fun deleteUncompletedCardioLogsForSession(sessionId: Int) = workoutDao.deleteUncompletedCardioLogsForSession(sessionId)

    suspend fun saveExerciseSwap(swap: SessionExerciseSwapEntity) = workoutDao.insertExerciseSwap(swap)

    fun getSwapsForSession(sessionId: Int): Flow<List<SessionExerciseSwapEntity>> = workoutDao.getSwapsForSession(sessionId)

    suspend fun removeExerciseSwap(sessionId: Int, originalExerciseId: Int) = workoutDao.removeSwapForExercise(sessionId, originalExerciseId)

    suspend fun getFinishedSessionsWithDetailsForPlans(planIds: List<Int>) =
        workoutDao.getFinishedSessionsWithDetailsForPlans(planIds)

    suspend fun getSwapsForSessions(sessionIds: List<Int>) =
        workoutDao.getSwapsForSessions(sessionIds)

    suspend fun exportAllWorkoutsToCsv(weightUnit: String = "kg", languageCode: String = "en"): String =
        exportWorkoutsToCsv(workoutDao.getAllSessionsWithDetails().first(), weightUnit, languageCode)

    /**
     * The history CSV of [sessions] only (newest first, as the history lists them), in the same format as the whole
     * history: the columns that only show when needed (RPE, Superset, Deload) follow what these workouts hold.
     */
    suspend fun exportWorkoutsToCsv(sessions: List<SessionWithDetails>, weightUnit: String = "kg", languageCode: String = "en"): String {
        // With advanced programming off the file keeps the classic columns
        val advanced = userPreferencesRepository.advancedProgrammingEnabled.first()
        // The workout journal adds its three columns only while it is on
        val journalEnabled = userPreferencesRepository.journalEnabled.first()
        // Without advanced programming the file only gets an RPE column when there is an RPE to write
        val rpeColumn = !advanced && sessions.any { s -> s.sets.any { it.setLog.rpe != null } || s.cardio.any { it.rpe != null } }

        // A column for supersets only when the history has one, like the RPE column: nobody else gets an empty column
        val supersetColumn = sessions.any { s -> SupersetCsv.numbering(s.sets.map { it.setLog }).isNotEmpty() }
        // And a Deload column only when the history has a deload workout
        val deloadColumn = sessions.any { it.session.isDeload }
        // And an Equipment column only when a set was done on a specific cable or machine
        val equipmentNames = exerciseDao.getAllEquipment().first().associate { it.id to it.name }
        val equipmentColumn = sessions.any { s -> s.sets.any { it.setLog.equipmentId in equipmentNames } }

        val sb = StringBuilder()
        val exercisesById = getExercisesById().first()
        sb.appendLine(HistoryCsvHeaders.full(languageCode, weightUnit, advanced, journalEnabled, rpeColumn, supersetColumn, deloadColumn, equipmentColumn))

        fun escapeCsv(value: String): String {
            var v = value.replace("\r", " ").replace("\n", " ")
            if (v.contains(",") || v.contains("\"")) {
                v = "\"" + v.replace("\"", "\"\"") + "\""
            }
            return v
        }

        sessions.forEach { session ->
            val date = Instant.fromEpochMilliseconds(session.session.timestamp).toLocalDateTime(TimeZone.currentSystemDefault()).date.toString()
            val planName = escapeCsv(session.plan.nome)
            // How long the whole workout took, repeated on each of its rows (empty when it was never recorded)
            val sessionMinutes = SessionDuration.format(session.session.durationMs)
            // Its rating, tags and note, repeated on each row like the duration (nothing at all with the journal off)
            val journalCells = if (journalEnabled) {
                JournalCsv.cells(session.session.rating, session.tags.map { it.name }.sorted(), session.session.journalNote)
            } else ""
            // The number of each superset of this workout, repeated on the rows of its exercises
            val supersetNumbers = SupersetCsv.numbering(session.sets.map { it.setLog })
            val deloadCell = if (deloadColumn) "," + (if (session.session.isDeload) "1" else "") else ""

            // In the order the history shows the workout, not the order its rows were saved in
            HistoryCsvRowOrder.of(session.sets, session.cardio).forEach { row -> when (row) {
            is HistoryCsvRow.Strength -> {
                val setWithExercise = row.set
                val setLog = setWithExercise.setLog
                val exercise = setWithExercise.exercise
                // Whether the prescription of the exercise was changed in this workout (and whether the routine was updated
                // by any of the changes), and what it was at the start
                val edits = session.prescriptionEdits.forExercise(exercise.id)
                val programEditColumns = if (edits.isEmpty()) ",," else
                    ",${(if (edits.any { it.editScope == com.emanuel5014.trainable.domain.prescription.ProgramEditScope.PLAN }) com.emanuel5014.trainable.domain.prescription.ProgramEditScope.PLAN else com.emanuel5014.trainable.domain.prescription.ProgramEditScope.WORKOUT).code},${escapeCsv(com.emanuel5014.trainable.domain.prescription.PrescriptionFormatter.notation(edits.first().before))}"
                val exerciseName = escapeCsv(ExerciseTranslations.translate(exercise.nome, languageCode))
                val category = escapeCsv(ExerciseTranslations.translateCategory(exercise.categoria, languageCode))
                val note = escapeCsv(setLog.note ?: "")
                val weight = WeightUnitConverter.convertDisplay(setLog.pesoSollevato, weightUnit)

                val kind = setLog.kind
                val type = when (kind) {
                    SetLogKind.STRENGTH -> "strength"
                    SetLogKind.TIME_AND_WEIGHT -> TIME_AND_WEIGHT
                    SetLogKind.TIME_AND_REPS -> TIME_AND_REPS
                }
                val reps = if (kind == SetLogKind.TIME_AND_WEIGHT) "" else setLog.repsEffettive.toString()
                val duration = setLog.durataSecondi?.toString() ?: ""

                val week = session.session.programWeek?.toString() ?: ""
                val targetPercent = setLog.targetPercent?.let { com.emanuel5014.trainable.domain.prescription.PrescriptionFormatter.number(it) } ?: ""
                val targetReps = when (setLog.repMode) {
                    "total" -> setLog.targetTotalReps?.let { "$it ALSAP" } ?: ""
                    else -> setLog.targetReps ?: ""
                }
                val techniques = escapeCsv(
                    com.emanuel5014.trainable.domain.prescription.TechniqueCodec.decode(setLog.techniques)
                        .joinToString(" | ") { platform.techniqueLabel(it) }
                )
                val rpe = setLog.rpe?.let { com.emanuel5014.trainable.domain.prescription.PrescriptionFormatter.number(it) } ?: ""
                val extra = if (setLog.isExtra) "1" else "0"
                val warmup = if (setLog.isWarmup) "1" else "0"

                val prescriptionColumns = when {
                    advanced -> ",$week,$targetPercent,$targetReps,$techniques,$rpe,$extra,$warmup"
                    rpeColumn -> ",$rpe"
                    else -> ""
                }
                // How the set really went: its parts and pauses, help, partials, the technique as done
                val performed = setLog.performed?.let { list ->
                    if (list.isEmpty()) platform.noTechniqueLabel
                    else list.joinToString(" | ") { platform.techniqueLabel(it) }
                }.orEmpty()
                val performanceColumns = ",${setLog.parts.joinToString("+")},${setLog.pauses.joinToString("/")},${setLog.assistedReps},${setLog.partialReps},${escapeCsv(performed)}"
                val supersetCell = if (supersetColumn) "," + SupersetCsv.cell(setLog.supersetId?.let { supersetNumbers[it] }) else ""
                val equipmentCell = if (equipmentColumn) "," + escapeCsv(setLog.equipmentId?.let { equipmentNames[it] }.orEmpty()) else ""
                sb.appendLine("$date,${session.session.id},$planName,$exerciseName,$category,$type,${setLog.numeroSerie},$weight,$reps,$duration,,$note$prescriptionColumns$performanceColumns$programEditColumns,$sessionMinutes$journalCells$supersetCell$deloadCell$equipmentCell")
            }

            is HistoryCsvRow.Cardio -> {
                val cardio = row.log
                val exerciseName = escapeCsv(CardioNames.of(cardio, exercisesById, languageCode))
                val cardioCategory = escapeCsv(ExerciseTranslations.translateCategory("Cardio", languageCode))
                val week = session.session.programWeek?.toString() ?: ""
                val cardioRpe = cardio.rpe?.let { com.emanuel5014.trainable.domain.prescription.PrescriptionFormatter.number(it) } ?: ""
                val prescriptionColumns = when {
                    advanced -> ",$week,,,,$cardioRpe,0,0"
                    rpeColumn -> ",$cardioRpe"
                    else -> ""
                }
                val note = escapeCsv(cardio.note ?: "")
                sb.appendLine("$date,${session.session.id},$planName,$exerciseName,$cardioCategory,cardio,${cardio.numeroSerie},,,${cardio.durataSecondi},${cardio.distanza},$note$prescriptionColumns,,,0,0,,,,$sessionMinutes$journalCells${if (supersetColumn) "," else ""}$deloadCell${if (equipmentColumn) "," else ""}")
            }
            } }
        }

        return sb.toString()
    }
}

/** Longest name kept for a piece of equipment. */
const val EQUIPMENT_NAME_MAX = 40
