package com.emanuel5014.trainable.domain.routine

import com.emanuel5014.trainable.data.local.entity.PlanExerciseEntity
import com.emanuel5014.trainable.data.local.entity.WorkoutPlanEntity
import com.emanuel5014.trainable.data.local.relation.PlanWithDetails
import com.emanuel5014.trainable.domain.prescription.PrescriptionBlock
import com.emanuel5014.trainable.domain.prescription.PrescriptionExpander
import com.emanuel5014.trainable.domain.prescription.PrescriptionResolver
import com.emanuel5014.trainable.domain.prescription.RepRange
import com.emanuel5014.trainable.domain.prescription.ResolvedPrescription

/**
 * A routine as an editor outside the app (the web dashboard) wants it: the whole of it, in order. Saving it turns it
 * into the writes [RoutineEditPlanner] works out, so an editor never has to send one change at a time.
 */
data class RoutineDraft(
    val name: String,
    val note: String?,
    val currentWeek: Int,
    /** In the order they are done. */
    val exercises: List<DraftExercise>
)

/**
 * One exercise of a [RoutineDraft]. [planExerciseId] null is a new one. [blocks] is for an exercise with a program by
 * week (advanced): the numbers of the blocks it has, week by week; null leaves them as they are.
 */
data class DraftExercise(
    val planExerciseId: Int?,
    val exerciseId: Int,
    /** For a new exercise only ("strength" or "cardio"): an existing one keeps its own. */
    val type: String = "strength",
    val sets: Int,
    /** "8", "10–15" (a range), "8-6-4" (one per set), "MAX". */
    val reps: String,
    val restSeconds: Int,
    val weightPresetKg: Float? = null,
    val durationSeconds: Int? = null,
    val distanceKm: Float? = null,
    /** Exercises next to each other with the same key are a superset. */
    val supersetKey: String? = null,
    val blocks: Map<Int, List<DraftBlock>>? = null
)

/** The numbers of a block an editor may change; its kind, techniques and note stay as they are. */
data class DraftBlock(
    val sets: Int,
    val reps: String,
    val totalReps: Int? = null,
    val intensityValue: Float? = null,
    val restSeconds: Int? = null
)

/** Why a draft cannot be saved, by exercise ([index] in the draft, -1 for the routine). */
data class DraftProblem(val index: Int, val field: String, val code: String)

/** The writes a draft comes to. Nothing is written when [problems] is not empty. */
data class RoutineEditPlan(
    val plan: WorkoutPlanEntity?,
    val inserts: List<PlanExerciseEntity>,
    val updates: List<PlanExerciseEntity>,
    val deletes: List<PlanExerciseEntity>,
    /** Plan exercise id → its blocks week by week, for the advanced exercises whose numbers changed. */
    val blocks: Map<Int, Map<Int, List<PrescriptionBlock>>>,
    val problems: List<DraftProblem>
) {
    val isEmpty: Boolean get() = plan == null && inserts.isEmpty() && updates.isEmpty() && deletes.isEmpty() && blocks.isEmpty()
}

object RoutineEditPlanner {
    const val MAX_NAME = 100
    const val MAX_SETS = 50
    const val MAX_REST = 3600
    const val MAX_WEIGHT_KG = 1000f
    const val MAX_SECONDS = 24 * 3600

    private val perSet = Regex("^\\d{1,3}(-\\d{1,3})+$")
    private val single = Regex("^\\d{1,3}$")

    /**
     * Reps as the app stores them: (repsTarget, repsMax). "10–15" or "10-15" (two numbers going up) is a range, a
     * longer list or one going down ("8-6") is one number per set; null when [text] is none of these.
     */
    fun parseReps(text: String): Pair<String, Int?>? {
        val t = text.trim().replace('—', RepRange.SEPARATOR)
        if (t.equals("max", ignoreCase = true)) return "MAX" to null
        RepRange.parse(t)?.let { return it.min.toString() to it.max }
        if (single.matches(t)) return t.toInt().takeIf { it in 1..RepRange.MAX_REPS }?.let { it.toString() to null }
        if (perSet.matches(t)) {
            val parts = t.split('-').map { it.toInt() }
            if (parts.any { it !in 1..RepRange.MAX_REPS }) return null
            if (parts.size == 2) RepRange.of(parts[0], parts[1])?.let { return it.min.toString() to it.max }
            return t to null
        }
        return null
    }

    /**
     * What saving [draft] over [details] writes. Advanced exercises get their sets and reps for older consumers from
     * the week the routine is on, as the app's editor does; supersets keep their id when their members stay together.
     */
    fun plan(details: PlanWithDetails, draft: RoutineDraft, newSupersetId: () -> String): RoutineEditPlan {
        val problems = mutableListOf<DraftProblem>()
        val routine = details.plan
        val name = draft.name.trim()
        if (name.isEmpty() || name.length > MAX_NAME) problems += DraftProblem(-1, "name", "invalid")
        val week = draft.currentWeek
        if (week !in 1..routine.weeksCount.coerceAtLeast(1)) problems += DraftProblem(-1, "currentWeek", "invalid")
        val note = draft.note?.trim()?.takeIf { it.isNotEmpty() }
        val planUpdate = routine.copy(nome = name, note = note, currentWeek = week.coerceIn(1, routine.weeksCount.coerceAtLeast(1)))
            .takeIf { it != routine }

        val existing = details.exercises.associateBy { it.planExercise.id }
        val seen = mutableSetOf<Int>()

        // Supersets: runs of neighbours sharing a key; a run keeps the id its members had together
        val supersetOf = arrayOfNulls<String>(draft.exercises.size)
        val usedIds = mutableSetOf<String>()
        var i = 0
        while (i < draft.exercises.size) {
            val key = draft.exercises[i].supersetKey
            var j = i + 1
            while (key != null && j < draft.exercises.size && draft.exercises[j].supersetKey == key) j++
            if (j - i >= 2) {
                val members = (i until j).mapNotNull { draft.exercises[it].planExerciseId?.let(existing::get)?.planExercise }
                val shared = members.mapNotNull { it.supersetId }.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key
                // An id is kept by one run only: a superset split in two gets a new id for its second half
                val id = shared?.takeIf { s -> members.count { it.supersetId == s } >= 2 && s !in usedIds } ?: newSupersetId()
                usedIds += id
                for (k in i until j) supersetOf[k] = id
            }
            i = j
        }

        val inserts = mutableListOf<PlanExerciseEntity>()
        val updates = mutableListOf<PlanExerciseEntity>()
        val blocks = mutableMapOf<Int, Map<Int, List<PrescriptionBlock>>>()

        draft.exercises.forEachIndexed { index, d ->
            val old = d.planExerciseId?.let { existing[it] }
            if (d.planExerciseId != null && (old == null || !seen.add(d.planExerciseId))) {
                problems += DraftProblem(index, "id", "unknown")
                return@forEachIndexed
            }
            val type = old?.planExercise?.exerciseType ?: d.type.takeIf { it == "cardio" } ?: "strength"
            val cardio = type == "cardio"
            if (d.restSeconds !in 0..MAX_REST) problems += DraftProblem(index, "rest", "invalid")
            if (d.weightPresetKg != null && (d.weightPresetKg < 0f || d.weightPresetKg > MAX_WEIGHT_KG)) problems += DraftProblem(index, "weight", "invalid")
            if (d.durationSeconds != null && d.durationSeconds !in 0..MAX_SECONDS) problems += DraftProblem(index, "duration", "invalid")
            if (d.distanceKm != null && (d.distanceKm < 0f || d.distanceKm > 1000f)) problems += DraftProblem(index, "distance", "invalid")

            if (old != null && old.isAdvanced) {
                // Advanced: only the numbers of the blocks there are change; sets and reps follow the current week
                val byWeek = old.blocksByWeek
                val newByWeek = if (d.blocks == null) byWeek else byWeek.mapValues { (w, list) ->
                    val numbers = d.blocks[w] ?: return@mapValues list
                    if (numbers.size != list.size) {
                        problems += DraftProblem(index, "blocks", "count")
                        return@mapValues list
                    }
                    list.zip(numbers).map { (block, n) -> applyNumbers(block, n, index, problems) }
                }
                if (newByWeek != byWeek) blocks[old.planExercise.id] = newByWeek
                val summary = (PrescriptionResolver.resolve(newByWeek, emptySet(), week) as? ResolvedPrescription.Blocks)?.blocks
                    ?: newByWeek.values.firstOrNull { it.isNotEmpty() }.orEmpty()
                val (sets, reps) = if (summary.isEmpty()) old.planExercise.serieTarget to old.planExercise.repsTarget
                else PrescriptionExpander.legacyTargets(summary)
                val row = old.planExercise.copy(
                    exerciseId = d.exerciseId,
                    serieTarget = sets,
                    repsTarget = reps,
                    recuperoTarget = d.restSeconds,
                    ordine = index,
                    supersetId = supersetOf[index]
                )
                if (row != old.planExercise) updates += row
                return@forEachIndexed
            }

            if (d.sets !in 1..MAX_SETS) problems += DraftProblem(index, "sets", "invalid")
            var repsTarget = old?.planExercise?.repsTarget ?: "1"
            var repsMax: Int? = old?.planExercise?.repsMax
            // Reps are a target of strength exercises; the timed ones and cardio are measured in time (and distance)
            if (type == "strength") {
                val parsed = parseReps(d.reps)
                if (parsed == null) problems += DraftProblem(index, "reps", "invalid")
                else {
                    repsTarget = parsed.first
                    repsMax = parsed.second
                    // A list of reps per set says how many sets there are
                    if (parsed.first.contains('-') && parsed.first.split('-').size != d.sets) problems += DraftProblem(index, "reps", "count")
                }
            }
            val base = old?.planExercise ?: PlanExerciseEntity(
                planId = routine.id,
                exerciseId = d.exerciseId,
                serieTarget = d.sets,
                repsTarget = repsTarget,
                recuperoTarget = d.restSeconds,
                ordine = index,
                exerciseType = type
            )
            val row = base.copy(
                exerciseId = d.exerciseId,
                serieTarget = d.sets,
                repsTarget = if (type == "strength") repsTarget else base.repsTarget.ifEmpty { "1" },
                repsMax = if (cardio || type != "strength") null else repsMax,
                recuperoTarget = d.restSeconds,
                ordine = index,
                supersetId = supersetOf[index],
                weightPreset = if (type == "strength") d.weightPresetKg else base.weightPreset,
                durataTargetSecondi = if (type == "strength") base.durataTargetSecondi else d.durationSeconds,
                distanzaTargetKm = if (cardio) d.distanceKm else base.distanzaTargetKm
            )
            if (old == null) inserts += row else if (row != old.planExercise) updates += row
        }

        val deletes = details.exercises.map { it.planExercise }.filter { it.id !in seen }
        return RoutineEditPlan(planUpdate, inserts, updates, deletes, blocks, problems)
    }

    private fun applyNumbers(block: PrescriptionBlock, n: DraftBlock, index: Int, problems: MutableList<DraftProblem>): PrescriptionBlock {
        if (n.sets !in 1..MAX_SETS) problems += DraftProblem(index, "blocks", "sets")
        val reps = n.reps.trim()
        if (reps.isNotEmpty() && !single.matches(reps) && !perSet.matches(reps)) problems += DraftProblem(index, "blocks", "reps")
        if (n.intensityValue != null && (n.intensityValue < 0f || n.intensityValue > MAX_WEIGHT_KG)) problems += DraftProblem(index, "blocks", "intensity")
        if (n.restSeconds != null && n.restSeconds !in 0..MAX_REST) problems += DraftProblem(index, "blocks", "rest")
        return block.copy(
            sets = n.sets,
            reps = if (block.reps.isEmpty() && reps.isEmpty()) block.reps else reps,
            totalReps = n.totalReps ?: block.totalReps,
            intensityValue = if (block.intensityValue == null && n.intensityValue == null) null else n.intensityValue,
            restSeconds = n.restSeconds
        )
    }
}

/** A short text that changes whenever anything of a routine an editor shows changes: the routine as it was read. */
object RoutineFingerprint {
    fun of(details: PlanWithDetails): String {
        val p = details.plan
        val text = buildString {
            append(p.id).append('|').append(p.nome).append('|').append(p.note).append('|').append(p.currentWeek).append('|')
                .append(p.weeksCount).append('|').append(p.isActive).append('|').append(p.groupId).append('\n')
            details.exercises.sortedWith(compareBy({ it.planExercise.ordine }, { it.planExercise.id })).forEach { ex ->
                val e = ex.planExercise
                append(e.id).append(',').append(e.exerciseId).append(',').append(e.serieTarget).append(',').append(e.repsTarget)
                    .append(',').append(e.repsMax).append(',').append(e.recuperoTarget).append(',').append(e.ordine).append(',')
                    .append(e.supersetId).append(',').append(e.exerciseType).append(',').append(e.durataTargetSecondi).append(',')
                    .append(e.distanzaTargetKm).append(',').append(e.excludedWeeks).append(',').append(e.weightPreset).append('\n')
                ex.blocks.sortedWith(compareBy({ it.week }, { it.ordine })).forEach { b ->
                    append(' ').append(b.toString()).append('\n')
                }
            }
        }
        // FNV-1a, 64 bit: enough to tell two readings apart, the same on every platform
        var hash = -0x340d631b7bdddcdbL
        for (byte in text.encodeToByteArray()) {
            hash = hash xor (byte.toLong() and 0xff)
            hash *= 0x100000001b3L
        }
        return hash.toULong().toString(16).padStart(16, '0')
    }
}
