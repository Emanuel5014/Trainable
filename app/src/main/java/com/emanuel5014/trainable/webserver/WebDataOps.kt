package com.emanuel5014.trainable.webserver

import kotlinx.serialization.Serializable
import java.io.File

// The Dati page: backup, CSV export and import, the HTML report, routines to share. What the server asks of the app
// is in [WebDataOps], so the routes are tested without Android.

/** What the page shows before anything is chosen. */
@Serializable
data class WebDataSummary(
    val workouts: Int,
    val routines: Int,
    val checkPhotos: Int,
    val autoBackup: Boolean,
    /** The phone's automatic backups go to a folder the user chose (the copy made before a restore goes there too). */
    val backupFolder: Boolean,
    /** Routines with their group, for the report and the routines export. */
    val routineList: List<WebRoutineOption>,
    val groups: List<WebGroup>
)

/** The CSV export choice, the same the app's export sheet makes. */
data class WebCsvSelection(
    val planIds: Set<Int> = emptySet(),
    val groupIds: Set<Int> = emptySet(),
    val noRoutine: Boolean = false,
    val from: Long? = null,
    val to: Long? = null,
    /** ALL, STRENGTH or CARDIO. */
    val kinds: String = "ALL",
    val exerciseIds: Set<Int> = emptySet(),
    val includeWarmup: Boolean = true,
    val includeDeload: Boolean = true
)

@Serializable
data class WebCsvExercise(val id: Int, val name: String, val category: String, val workouts: Int)

@Serializable
data class WebCsvPreview(
    val workouts: Int,
    val rows: Int,
    val deloadWorkouts: Int,
    val warmupSets: Int,
    val fileName: String,
    val routineBlocks: List<WebRoutineBlock>,
    /** Workouts of no routine within the rest of the choice; null when the history has none. */
    val noRoutineWorkouts: Int? = null,
    val anyRoutineWorkouts: Int,
    val exercises: List<WebCsvExercise>
)

/** A file to download. */
class WebDownload(val fileName: String, val contentType: String, val bytes: ByteArray)

// region CSV import

@Serializable
data class WebImportOptions(
    val weightUnit: String = "kg",
    val skipDuplicates: Boolean = true,
    val fillNewRoutines: Boolean = true,
    val declinedRoutines: Set<String> = emptySet()
)

@Serializable
data class WebImportExercise(
    /** As the file wrote it. */
    val fileName: String,
    /** The exercise of the app it was matched to, or the new one the import creates. */
    val name: String,
    val isNew: Boolean,
    val viaTranslation: Boolean = false,
    val isCardio: Boolean = false,
    val sets: Int,
    val workouts: Int
)

@Serializable
data class WebImportRoutine(
    val key: String,
    val name: String,
    /** EXISTING, NEW or DECLINED. */
    val status: String,
    val workouts: Int,
    val firstDate: String,
    val lastDate: String
)

@Serializable
data class WebImportWorkout(val date: String, val label: String, val sets: Int, val duplicate: Boolean)

@Serializable
data class WebImportIssue(val line: Int, val error: Boolean, val code: String, val column: String? = null, val value: String = "")

@Serializable
data class WebImportResult(
    val workouts: Int,
    val sets: Int,
    val newExercises: Int,
    val newRoutines: Int,
    val skippedDuplicates: Int,
    val skippedRows: Int,
    val undone: Boolean = false,
    val undoError: String? = null
)

/** The import of one browser: what the file would do, or what it did. */
@Serializable
data class WebCsvImport(
    /** idle, failed, preview, done. */
    val state: String,
    /** For failed: empty, no_rows, not_a_history, unreadable, too_large. */
    val failure: String? = null,
    val missingColumns: List<String> = emptyList(),
    val fileName: String? = null,
    val records: Int = 0,
    val options: WebImportOptions? = null,
    val unitFromFile: Boolean = false,
    val toImport: Int = 0,
    val duplicates: Int = 0,
    val sets: Int = 0,
    val volumeKg: Float = 0f,
    val firstDate: String? = null,
    val lastDate: String? = null,
    val skippedRows: Int = 0,
    val errors: Int = 0,
    val warnings: Int = 0,
    val exercises: List<WebImportExercise> = emptyList(),
    val routines: List<WebImportRoutine> = emptyList(),
    /** The first workouts that are imported, oldest first. */
    val sample: List<WebImportWorkout> = emptyList(),
    val issues: List<WebImportIssue> = emptyList(),
    val importError: String? = null,
    val result: WebImportResult? = null
)

// endregion

/** Where a restore asked from a browser is. */
@Serializable
data class WebRestoreStatus(
    /** none, waiting (for the phone's yes), declined, restoring, failed, done. */
    val state: String,
    val at: Long? = null,
    /** The name of the copy of the data made before restoring. */
    val safetyCopy: String? = null,
    /** Where it went: "folder" (the automatic backups' one) or "downloads". */
    val safetyPlace: String? = null
)

interface WebDataOps {
    suspend fun summary(): WebDataSummary

    /** A new backup ZIP in a temporary file the caller deletes; null when it could not be made. */
    suspend fun backup(includeImages: Boolean): File?

    /** The name the backup is downloaded with. */
    fun backupName(): String

    suspend fun csvPreview(selection: WebCsvSelection): WebCsvPreview
    suspend fun csv(selection: WebCsvSelection): WebDownload

    /** The app's HTML report of [planIds], in its theme; null when none of them is a routine. */
    suspend fun report(planIds: List<Int>): String?

    suspend fun exportRoutines(planIds: List<Int>, includeImages: Boolean, includeMaximums: Boolean): WebDownload?

    /** The routines of a `.trainableplan` file, imported; their names. Throws IllegalArgumentException on a bad file. */
    suspend fun importRoutines(text: String): List<String>

    suspend fun csvImport(browserId: String): WebCsvImport
    suspend fun csvImportLoad(browserId: String, fileName: String, bytes: ByteArray): WebCsvImport
    suspend fun csvImportOptions(browserId: String, options: WebImportOptions): WebCsvImport
    suspend fun csvImportApply(browserId: String): WebCsvImport
    suspend fun csvImportUndo(browserId: String): WebCsvImport
    fun csvImportReset(browserId: String)

    /**
     * A backup ZIP uploaded by [browser], at [file] (the ops own it from now on): it waits for the yes on the phone.
     * Throws IllegalArgumentException when it is not a Trainable backup.
     */
    suspend fun restoreRequest(browser: WebBrowser, file: File): WebRestoreStatus
    fun restoreStatus(): WebRestoreStatus

    /** The browser takes its request back while the phone has not answered. */
    fun restoreCancel()

    /** Where an upload is written while it arrives. */
    fun uploadFile(): File
}
