package com.emanuel5014.trainable.webserver

import android.content.Context
import com.emanuel5014.trainable.R
import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.data.backup.BackupNames
import com.emanuel5014.trainable.data.local.entity.isArchived
import com.emanuel5014.trainable.data.local.entity.isSystemPlan
import com.emanuel5014.trainable.data.remote.dto.TrainablePlanParser
import com.emanuel5014.trainable.data.report.HtmlReportFormatter
import com.emanuel5014.trainable.data.report.ReportGenerator
import com.emanuel5014.trainable.data.repository.HistoryCsvImporter
import com.emanuel5014.trainable.data.repository.PhysicalCheckRepository
import com.emanuel5014.trainable.data.repository.PlanRepository
import com.emanuel5014.trainable.data.repository.UserPreferencesRepository
import com.emanuel5014.trainable.data.repository.WorkoutRepository
import com.emanuel5014.trainable.domain.csvimport.CsvRowKinds
import com.emanuel5014.trainable.domain.csvimport.HistoryCsvRowFilter
import com.emanuel5014.trainable.domain.csvimport.HistoryImportPlanner
import com.emanuel5014.trainable.domain.csvimport.IssueSeverity
import com.emanuel5014.trainable.domain.csvimport.ResolvedExercise
import com.emanuel5014.trainable.ui.screens.history.export.HistoryCsvExportState
import com.emanuel5014.trainable.ui.screens.history.export.HistoryCsvSelection
import com.emanuel5014.trainable.ui.screens.routines.ReportLook
import com.emanuel5014.trainable.ui.screens.settings.HistoryImportFailure
import com.emanuel5014.trainable.ui.screens.settings.HistoryImportModel
import com.emanuel5014.trainable.ui.screens.settings.HistoryImportState
import com.emanuel5014.trainable.ui.screens.settings.PickedCsv
import com.emanuel5014.trainable.ui.theme.getAppColorScheme
import com.emanuel5014.trainable.util.AppLocaleManager
import com.emanuel5014.trainable.util.backup.AndroidBackupArchiver
import com.emanuel5014.trainable.util.backup.SafBackupFolder
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeout
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Clock

/** The Dati page with the app's own code: its backup, CSV export and import, report and routine files. */
@Singleton
class AndroidWebDataOps @Inject constructor(
    @ApplicationContext private val context: Context,
    private val workoutRepository: WorkoutRepository,
    private val planRepository: PlanRepository,
    private val prefs: UserPreferencesRepository,
    private val locale: AppLocaleManager,
    private val archiver: AndroidBackupArchiver,
    private val backupFolder: SafBackupFolder,
    private val physicalChecks: PhysicalCheckRepository,
    private val reportGenerator: ReportGenerator,
    private val reportFormatter: HtmlReportFormatter,
    private val importer: HistoryCsvImporter,
    private val restore: WebRestoreCoordinator
) : WebDataOps {

    private suspend fun lang() = locale.getResolvedLanguage()

    /** Runs [block] with a scope that lives only for this request. */
    private suspend fun <T> withRequestScope(block: suspend (CoroutineScope) -> T): T {
        val job = SupervisorJob()
        try {
            return withTimeout(60_000) { block(CoroutineScope(Dispatchers.Default + job)) }
        } finally {
            job.cancel()
        }
    }

    override suspend fun summary(): WebDataSummary {
        val plans = workoutRepository.getAllPlans().first().filter { !it.isSystemPlan }
        val sessions = workoutRepository.getAllSessions().first()
        val workoutsByPlan = sessions.filter { it.isFinished }.groupingBy { it.planId }.eachCount()
        return WebDataSummary(
            workouts = sessions.count { it.isFinished },
            routines = plans.size,
            checkPhotos = physicalChecks.getAllPhysicalChecks().first().sumOf { c -> c.fotoFilenames.split(",").count { it.isNotBlank() } },
            autoBackup = prefs.autoBackupEnabled.first(),
            backupFolder = backupFolder.isAvailable(),
            routineList = plans.sortedWith(compareBy({ it.isArchived }, { it.nome.lowercase() })).map {
                WebRoutineOption(it.id, it.nome, it.isArchived, workoutsByPlan[it.id] ?: 0, groupId = it.groupId)
            },
            groups = planRepository.getRoutineGroups().first().sortedWith(compareBy({ it.ordine }, { it.id }))
                .map { WebGroup(it.id, it.name, it.colorRole, it.customColor) }
        )
    }

    // region Backup

    override suspend fun backup(includeImages: Boolean): File? =
        archiver.createZip(backupName(), includeImages)?.let(::File)

    override fun backupName(): String = BackupNames.manual(Clock.System.now().toEpochMilliseconds())

    override fun uploadFile(): File = File(context.cacheDir, "web_upload_${UUID.randomUUID()}.zip")

    override suspend fun restoreRequest(browser: WebBrowser, file: File): WebRestoreStatus = restore.request(browser, file)

    override fun restoreStatus(): WebRestoreStatus {
        val status = restore.status.value
        // An outcome (done, declined, failed) is told for a while, then the page starts afresh
        val finished = status.state in setOf("done", "declined", "failed")
        val old = (status.at ?: 0L) < Clock.System.now().toEpochMilliseconds() - 10 * 60_000L
        return if (finished && old) WebRestoreStatus("none") else status
    }

    override fun restoreCancel() = restore.cancelFromBrowser()

    // endregion

    // region CSV export

    private fun WebCsvSelection.toApp() = HistoryCsvSelection(
        planIds = planIds,
        groupIds = groupIds,
        noRoutine = noRoutine,
        startDate = from,
        endDate = to,
        rows = HistoryCsvRowFilter(
            exerciseIds = exerciseIds,
            kinds = CsvRowKinds.entries.firstOrNull { it.name == kinds } ?: CsvRowKinds.ALL,
            includeWarmup = includeWarmup,
            includeDeload = includeDeload
        )
    )

    private suspend fun <T> withExport(selection: WebCsvSelection, block: suspend (HistoryCsvExportState) -> T): T = withRequestScope { scope ->
        val language = lang()
        val state = HistoryCsvExportState(
            workoutRepository, prefs, language, selection.toApp(), scope,
            noRoutineLabel = locale.localizedContext().getString(R.string.no_routine)
        )
        state.ui.first { !it.loading }
        block(state)
    }

    override suspend fun csvPreview(selection: WebCsvSelection): WebCsvPreview = withExport(selection) { state ->
        val ui = state.ui.value
        WebCsvPreview(
            workouts = ui.workouts,
            rows = ui.rows,
            deloadWorkouts = ui.deloadWorkouts,
            warmupSets = ui.warmupSets,
            fileName = ui.fileName,
            routineBlocks = ui.routineBlocks.map { block ->
                WebRoutineBlock(
                    group = block.group?.let { WebGroup(it.id, it.name, it.colorRole, it.customColor) },
                    archived = block.archived,
                    routines = block.routines.map {
                        WebRoutineOption(
                            it.plan.id, it.plan.nome, it.plan.isArchived, it.workouts,
                            from = it.period?.first?.takeIf { _ -> it.showPeriod },
                            to = it.period?.second?.takeIf { _ -> it.showPeriod }
                        )
                    }
                )
            },
            noRoutineWorkouts = ui.noRoutineWorkouts,
            anyRoutineWorkouts = ui.anyRoutineWorkouts,
            exercises = ui.exercises.map { WebCsvExercise(it.id, it.name, it.category, it.workouts) }
        )
    }

    override suspend fun csv(selection: WebCsvSelection): WebDownload = withExport(selection) { state ->
        // The same bytes the app writes (UTF-8, no BOM), so the file imports back
        WebDownload(state.ui.value.fileName, "text/csv; charset=utf-8", state.csv().toByteArray(Charsets.UTF_8))
    }

    // endregion

    // region Report and routines

    override suspend fun report(planIds: List<Int>): String? {
        val known = workoutRepository.getAllPlans().first().filter { !it.isSystemPlan }.map { it.id }.toSet()
        val ids = planIds.filter { it in known }
        if (ids.isEmpty()) return null
        val language = lang()
        val reports = reportGenerator.generateReports(ids, language)
        val settings = prefs.themeSettings.first()
        val theme = ReportLook.theme(getAppColorScheme(context, settings, false), getAppColorScheme(context, settings, true))
        return reportFormatter.format(reports, language, theme)
    }

    override suspend fun exportRoutines(planIds: List<Int>, includeImages: Boolean, includeMaximums: Boolean): WebDownload? {
        val plans = workoutRepository.getAllPlans().first().filter { !it.isSystemPlan && it.id in planIds }
        if (plans.isEmpty()) return null
        val json = workoutRepository.exportPlans(plans.map { it.id }, includeImages, includeMaximums)
        val base = if (plans.size == 1) plans.first().nome else "routines"
        val name = base.replace(Regex("[^\\p{L}\\p{N}_ -]"), "").trim().replace(' ', '_').ifEmpty { "routines" }
        return WebDownload("$name.trainableplan", "application/json; charset=utf-8", json.toByteArray(Charsets.UTF_8))
    }

    override suspend fun importRoutines(text: String): List<String> {
        val plans = try {
            TrainablePlanParser.decode(text)
        } catch (e: Exception) {
            throw IllegalArgumentException("Not a routines file", e)
        }
        if (plans.isEmpty()) throw IllegalArgumentException("No routine in the file")
        val imported = workoutRepository.importPlans(text)
        if (imported <= 0) throw IllegalArgumentException("Nothing imported")
        return plans.map { it.nome }
    }

    // endregion

    // region CSV import

    /** One import per browser, kept while the server runs (as the app's screen keeps its own). */
    private val imports = mutableMapOf<String, HistoryImportModel>()
    private val importScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private fun model(browserId: String): HistoryImportModel = synchronized(imports) {
        imports.getOrPut(browserId) { HistoryImportModel(importer, prefs, importScope) }
    }

    private suspend fun settled(model: HistoryImportModel, done: (HistoryImportState) -> Boolean): HistoryImportState =
        withTimeout(120_000) { model.state.first(done) }

    override suspend fun csvImport(browserId: String): WebCsvImport = model(browserId).state.value.web()

    override suspend fun csvImportLoad(browserId: String, fileName: String, bytes: ByteArray): WebCsvImport {
        val model = model(browserId)
        model.reset()
        model.load { PickedCsv.Read(fileName, bytes) }
        return settled(model) { it !is HistoryImportState.Reading }.web()
    }

    override suspend fun csvImportOptions(browserId: String, options: WebImportOptions): WebCsvImport {
        val model = model(browserId)
        val current = model.state.value as? HistoryImportState.Preview ?: return model.state.value.web()
        val o = current.options
        if (options.weightUnit != o.weightUnit && options.weightUnit in setOf("kg", "lb")) model.setWeightUnit(options.weightUnit)
        if (options.skipDuplicates != o.skipDuplicates) model.setSkipDuplicates(options.skipDuplicates)
        if (options.fillNewRoutines != o.fillNewRoutines) model.setFillNewRoutines(options.fillNewRoutines)
        (o.declinedRoutines - options.declinedRoutines).forEach { model.setRoutineCreated(it, true) }
        (options.declinedRoutines - o.declinedRoutines).forEach { model.setRoutineCreated(it, false) }
        // Each change plans again: wait for the plan with every option asked
        return settled(model) { s ->
            s !is HistoryImportState.Preview || s.options.let {
                it.weightUnit == (options.weightUnit.takeIf { u -> u in setOf("kg", "lb") } ?: o.weightUnit) &&
                    it.skipDuplicates == options.skipDuplicates && it.fillNewRoutines == options.fillNewRoutines &&
                    it.declinedRoutines == options.declinedRoutines
            }
        }.web()
    }

    override suspend fun csvImportApply(browserId: String): WebCsvImport {
        val model = model(browserId)
        val before = model.state.value as? HistoryImportState.Preview ?: return model.state.value.web()
        model.startImport()
        return settled(model) { it is HistoryImportState.Done || (it is HistoryImportState.Preview && it !== before) }.web()
    }

    override suspend fun csvImportUndo(browserId: String): WebCsvImport {
        val model = model(browserId)
        val done = model.state.value as? HistoryImportState.Done ?: return model.state.value.web()
        if (done.undone) return done.web()
        model.undo()
        return settled(model) { it is HistoryImportState.Done && (it.undone || it.undoError != null) }.web()
    }

    override fun csvImportReset(browserId: String) {
        synchronized(imports) { imports.remove(browserId) }?.reset()
    }

    private suspend fun HistoryImportState.web(): WebCsvImport = when (this) {
        HistoryImportState.Idle, HistoryImportState.Reading -> WebCsvImport(state = "idle")
        is HistoryImportState.Importing -> WebCsvImport(state = "idle")
        is HistoryImportState.Failed -> WebCsvImport(
            state = "failed",
            failure = when (failure) {
                HistoryImportFailure.Empty -> "empty"
                HistoryImportFailure.NoRows -> "no_rows"
                is HistoryImportFailure.NotAHistory -> "not_a_history"
                HistoryImportFailure.Unreadable -> "unreadable"
                is HistoryImportFailure.TooLarge -> "too_large"
            },
            missingColumns = (failure as? HistoryImportFailure.NotAHistory)?.missing.orEmpty().map { it.name }
        )
        is HistoryImportState.Preview -> {
            val p = plan
            val language = lang()
            WebCsvImport(
                state = "preview",
                fileName = fileName,
                records = p.recordCount,
                options = WebImportOptions(options.weightUnit, options.skipDuplicates, options.fillNewRoutines, options.declinedRoutines),
                unitFromFile = unitFromFile,
                toImport = p.toImport.size,
                duplicates = p.duplicates.size,
                sets = p.setCount,
                volumeKg = p.volumeKg,
                firstDate = p.firstDate?.toString(),
                lastDate = p.lastDate?.toString(),
                skippedRows = p.skippedRows,
                errors = p.errorCount,
                warnings = p.warningCount,
                exercises = p.exercises.map { use ->
                    val e = use.exercise
                    WebImportExercise(
                        fileName = use.fileName,
                        name = when (e) {
                            is ResolvedExercise.Existing -> ExerciseTranslations.translate(e.exercise.nome, language)
                            else -> HistoryImportPlanner.exerciseName(e)
                        },
                        isNew = e is ResolvedExercise.New,
                        viaTranslation = (e as? ResolvedExercise.Existing)?.viaTranslation == true,
                        isCardio = e.isCardio,
                        sets = use.sets,
                        workouts = use.workouts
                    )
                }.sortedWith(compareBy({ !it.isNew }, { it.name.lowercase() })),
                routines = p.routines.map { WebImportRoutine(it.key, it.name, it.status.name, it.workouts, it.firstDate.toString(), it.lastDate.toString()) },
                sample = p.toImport.take(12).map { WebImportWorkout(it.date.toString(), it.planLabel.ifBlank { it.sessionLabel }, it.setCount, it.isDuplicate) },
                issues = p.issues.sortedBy { if (it.severity == IssueSeverity.ERROR) 0 else 1 }.take(30).map {
                    WebImportIssue(it.line, it.severity == IssueSeverity.ERROR, it.code.name, it.column?.name, it.value.take(80))
                },
                importError = importError
            )
        }
        is HistoryImportState.Done -> WebCsvImport(
            state = "done",
            result = WebImportResult(
                workouts = result.workouts,
                sets = result.sets,
                newExercises = result.newExercises,
                newRoutines = result.newRoutines,
                skippedDuplicates = result.skippedDuplicates,
                skippedRows = result.skippedRows,
                undone = undone,
                undoError = undoError
            )
        )
    }

    // endregion
}
