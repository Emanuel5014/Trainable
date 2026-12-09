package com.emanuel5014.trainable.domain.guide

/** What the app already holds, as far as the newcomer's first steps care. */
data class GuideFacts(
    val hasRoutine: Boolean = false,
    /** A workout was begun, finished or not. */
    val hasWorkout: Boolean = false,
    val hasLoggedSet: Boolean = false,
    val hasFinishedWorkout: Boolean = false
)

/** The six things the "first steps" card walks a newcomer through, in the order it offers them. */
enum class FirstStep(val id: String) {
    Setup("setup"),
    Routine("routine"),
    Workout("workout"),
    Set("set"),
    History("history"),
    Backup("backup")
}

object FirstSteps {
    /**
     * The steps already done. Routine, workout and set are read from the data, so a routine scanned from a photo or
     * imported counts like one typed by hand; looking at the History and making a backup leave no trace in the data
     * and are [marked] when they happen. [backupOn] is an automatic backup, local or cloud.
     */
    fun done(facts: GuideFacts, marked: Set<String>, backupOn: Boolean): Set<FirstStep> = buildSet {
        add(FirstStep.Setup)
        if (facts.hasRoutine) add(FirstStep.Routine)
        if (facts.hasWorkout) add(FirstStep.Workout)
        if (facts.hasLoggedSet) add(FirstStep.Set)
        if (FirstStep.History.id in marked) add(FirstStep.History)
        if (backupOn || FirstStep.Backup.id in marked) add(FirstStep.Backup)
    }

    /** The step the card offers: the first one still to do, null once all are done. */
    fun next(done: Set<FirstStep>): FirstStep? = FirstStep.entries.firstOrNull { it !in done }
}
