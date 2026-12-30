package com.emanuel5014.trainable.ui

import com.emanuel5014.trainable.data.model.ThemeSettings
import com.emanuel5014.trainable.ui.theme.AppColorSchemes

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import com.emanuel5014.trainable.ui.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.window.ComposeUIViewController
import com.emanuel5014.trainable.data.local.GymDatabaseInstance
import com.emanuel5014.trainable.data.local.entity.WorkoutPlanEntity
import com.emanuel5014.trainable.data.local.entity.WorkoutSessionEntity
import com.emanuel5014.trainable.data.local.relation.SessionWithPlanName
import com.emanuel5014.trainable.data.repository.UserDefaultsStore
import com.emanuel5014.trainable.data.repository.ExerciseMergeRepository
import com.emanuel5014.trainable.ui.redesign.pageBlur
import com.emanuel5014.trainable.ui.screens.analytics.AnalyticsState
import kotlinx.coroutines.flow.flowOf
import androidx.compose.ui.text.intl.Locale
import com.emanuel5014.trainable.data.repository.AnalyticsRepository
import com.emanuel5014.trainable.data.repository.PlanRepository
import com.emanuel5014.trainable.data.repository.ExerciseRepository
import com.emanuel5014.trainable.data.repository.IosExerciseMediaFiles
import com.emanuel5014.trainable.data.repository.IosWorkoutPlatform
import com.emanuel5014.trainable.data.repository.IosTransactionRunner
import com.emanuel5014.trainable.data.repository.JournalRepository
import com.emanuel5014.trainable.data.repository.HistoryCsvImporter
import com.emanuel5014.trainable.ui.screens.history.HistoryState
import com.emanuel5014.trainable.data.repository.OneRepMaxRepository
import com.emanuel5014.trainable.data.repository.WorkoutRepository
import com.emanuel5014.trainable.domain.prescription.LoadCalculator
import com.emanuel5014.trainable.domain.rpe.RpeScale
import com.emanuel5014.trainable.domain.rpe.RpeSettings
import com.emanuel5014.trainable.ui.components.LocalPrescriptionEnvironment
import com.emanuel5014.trainable.ui.components.LocalPrescriptionText
import com.emanuel5014.trainable.ui.components.LocalRpeSettings
import com.emanuel5014.trainable.ui.components.PrescriptionEnvironment
import com.emanuel5014.trainable.ui.components.ProgramScanApplication
import com.emanuel5014.trainable.ui.screens.routines.RoutineDetailState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import com.emanuel5014.trainable.data.repository.UserPreferencesRepository
import com.emanuel5014.trainable.data.repository.UserRepository
import com.emanuel5014.trainable.data.repository.createSettingsDataStore
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.google_sans_flex
import com.emanuel5014.trainable.ui.components.LocalAdvancedProgramming
import com.emanuel5014.trainable.ui.components.LocalHapticsSetting
import com.emanuel5014.trainable.ui.components.LocalNavBarStyle
import com.emanuel5014.trainable.ui.screens.dashboard.DashboardData
import com.emanuel5014.trainable.ui.screens.dashboard.RestButton
import com.emanuel5014.trainable.ui.screens.dashboard.SavedTimers
import com.emanuel5014.trainable.ui.screens.dashboard.DashboardState
import com.emanuel5014.trainable.ui.screens.routines.RoutinesState
import com.emanuel5014.trainable.ui.theme.Shapes
import com.emanuel5014.trainable.ui.theme.rememberResponsiveSize
import kotlinx.coroutines.flow.Flow
import androidx.compose.ui.text.platform.Font as PlatformFont
import com.emanuel5014.trainable.ui.redesign.SectionWarmUp
import com.emanuel5014.trainable.ui.splash.SplashLanding
import androidx.compose.runtime.derivedStateOf
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getFontResourceBytes
import org.jetbrains.compose.resources.rememberResourceEnvironment
import platform.UIKit.UIViewController

/** The iOS app's root, shown by the Xcode project: the app's navigation on the device's own data. */
fun MainViewController(): UIViewController {
    IosFrameProbe.startIfAsked()
    IosFrameProbe.throwBenchIfAsked()
    IosGpuPrimer.noteStore()
    IosGpuPrograms.start()
    SectionWarmUp.leavesHiddenOut = !IosFrameProbe.legacyDrawing
    // Skia keeps 2 MB of drawn glyphs by default, soon full with the app's sizes and weights: glyphs thrown away are
    // drawn again each time a text comes back
    org.jetbrains.skia.Graphics.fontCacheLimit = 16 * 1024 * 1024
    return ComposeUIViewController {
        IosWindowSizeKeeper()
        com.emanuel5014.trainable.ui.redesign.WithFold { IosBackGesture { IosSplash { IosBackupStartup { IosLanguageRoot { IosOnboardingRoot { TrainableIosApp() } } } } } }
    }
}

/** One database and one settings file for the whole process, and the repositories over them. */
internal object IosAppGraph {
    val database by lazy { GymDatabaseInstance.getDatabase() }
    val settingsStore by lazy { createSettingsDataStore() }
    val preferences by lazy { UserPreferencesRepository(settingsStore) }
    /** The newcomer's guide: one for the whole app. */
    val guide by lazy {
        com.emanuel5014.trainable.ui.guide.GuideController(preferences, workouts.guideFacts, kotlinx.coroutines.MainScope())
    }
    val users by lazy { UserRepository(database.userDao(), database.weightLogDao()) }
    /** One for every settings screen, for as long as the app: see [SettingsState] for why it is never stopped. */
    val settings by lazy {
        com.emanuel5014.trainable.ui.screens.settings.SettingsState(users, preferences, kotlinx.coroutines.MainScope(),
            kotlinx.coroutines.flow.SharingStarted.Lazily)
    }
    val oneRepMaxes by lazy { OneRepMaxRepository(database.oneRepMaxDao()) }
    val workouts by lazy {
        WorkoutRepository(
            database.workoutDao(), database.userDao(), database.exerciseDao(), database.oneRepMaxDao(), preferences,
            IosWorkoutPlatform()
        )
    }
    val exercises by lazy { ExerciseRepository(database.exerciseDao(), IosExerciseMediaFiles()) }
    val analyticsPreferences by lazy { UserDefaultsStore("analytics_prefs") }
    val merges by lazy { ExerciseMergeRepository(database.exerciseMergeDao(), database.exerciseDao(), analyticsPreferences) }
    val analytics by lazy { AnalyticsRepository(database.analyticsDao(), database.weightLogDao()) }
    val journal by lazy { JournalRepository(database.journalDao(), IosTransactionRunner(database)) }
    /** No health store on iOS yet: heart data restored from an Android backup is still shown. */
    val heartRate by lazy { com.emanuel5014.trainable.data.repository.HeartRateRepository(database.heartDataDao(), null) }
    // Remote AI (A1): the profiles with their Keychain-encrypted keys, and the HTTP client the scan and probe use
    val aiProfiles by lazy {
        com.emanuel5014.trainable.data.ai.remote.AiProfileStore(preferences, com.emanuel5014.trainable.data.ai.remote.IosAiKeyCrypto())
    }
    val aiHttp: com.emanuel5014.trainable.data.ai.remote.AiHttp by lazy { com.emanuel5014.trainable.data.ai.remote.IosAiHttp() }
    // On-device Gemma E2B (A5): the model file (download / import / delete) and the LiteRT-LM engine from Swift
    val localModels by lazy {
        com.emanuel5014.trainable.data.ai.IosModelStore(scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.Default))
    }
    val localLlm by lazy { com.emanuel5014.trainable.data.ai.IosLocalLlmEngine() }
    val historyImporter by lazy {
        HistoryCsvImporter(
            IosTransactionRunner(database), database.workoutDao(), database.exerciseDao(), database.userDao(), journal,
            IosWorkoutPlatform()
        )
    }

    val physicalChecks by lazy {
        com.emanuel5014.trainable.data.repository.PhysicalCheckRepository(
            database.physicalCheckDao(), com.emanuel5014.trainable.data.repository.IosPhysicalCheckCrypto(),
            com.emanuel5014.trainable.data.repository.IosPhysicalCheckFiles(), preferences
        )
    }

    fun routineDetail(planId: Int, scope: CoroutineScope) =
        RoutineDetailState(planId, workouts, exercises, preferences, oneRepMaxes, scope)
}

/** Read the first-launch flag before creating navigation or dashboard models. */
@Composable
private fun IosOnboardingRoot(content: @Composable () -> Unit) {
    val preferences = IosAppGraph.preferences
    val completed by preferences.hasCompletedOnboarding.collectAsState(initial = null)
    // A fresh install: its own notes are not news, only the next update's are (IosWhatsNew)
    LaunchedEffect(completed) { if (completed == false) IosWhatsNew.markSeen() }
    if (completed == true) {
        content()
        return
    }
    val theme by preferences.themeSettings.collectAsState(initial = ThemeSettings(appStyle = com.emanuel5014.trainable.data.model.AppStyle.Default))
    val mode by preferences.themeMode.collectAsState(initial = null)
    val dark = when (mode) { 1 -> false; 2 -> true; 0 -> isSystemInDarkTheme(); else -> true }
    val glassSettings by preferences.glassSettings.collectAsState(initial = com.emanuel5014.trainable.data.model.GlassSettings())
    IosTheme(theme, dark) {
        // The look is chosen here too: the setup follows it as the app will
        CompositionLocalProvider(
            com.emanuel5014.trainable.ui.components.LocalShowMessage provides rememberIosShowMessage(),
            com.emanuel5014.trainable.ui.theme.LocalGlassSettings provides glassSettings,
            com.emanuel5014.trainable.ui.redesign.LocalFrost provides (glassSettings.frost && com.emanuel5014.trainable.ui.theme.GlassCanBlur),
            com.emanuel5014.trainable.ui.glass.LocalPlatformGlass provides IosPlatformGlass
        ) {
            Box(Modifier.fillMaxSize().iosOverlayGlassBlur().pageBlur().background(MaterialTheme.colorScheme.background)) {
                if (completed == false && mode != null) {
                    IosOnboarding()
                    IosBackupDialogs()
                }
            }
        }
    }
}

/** The advanced editor's units, rounding, saved 1RMs and remote scanner on iOS. */
private val IosPrescriptionEnvironment: @Composable () -> PrescriptionEnvironment = {
    val preferences = IosAppGraph.preferences
    val maxes = IosAppGraph.oneRepMaxes
    val scope = rememberCoroutineScope()
    val weightUnit by preferences.weightUnit.collectAsState(initial = "kg")
    val rounding by preferences.loadRoundingIncrement.collectAsState(initial = LoadCalculator.DEFAULT_INCREMENT_KG)
    val current by remember { maxes.currentByExercise().map { all -> all.mapValues { it.value.weightKg } } }
        .collectAsState(initial = emptyMap())
    val estimated by remember { maxes.estimatedByExercise() }.collectAsState(initial = emptyMap())
    val aiReady by IosRemoteScan.isReady.collectAsState(initial = false)
    object : PrescriptionEnvironment {
        override val weightUnit: String get() = weightUnit
        override val roundingIncrement: Float get() = rounding
        override val oneRepMaxes: Map<Int, Float> get() = current
        override val estimatedOneRepMaxes: Map<Int, Float> get() = estimated
        override val aiAvailable: Boolean get() = aiReady

        override fun saveOneRepMax(exerciseId: Int, weightKg: Float, source: String) {
            scope.launch { maxes.add(exerciseId = exerciseId, weightKg = weightKg, source = source) }
        }

        @Composable
        override fun AiProgramScanButton(
            exerciseName: String?,
            singleWeek: Boolean,
            currentOneRepMaxKg: Float?,
            weightUnit: String,
            onApply: (ProgramScanApplication) -> Unit,
            modifier: Modifier,
            scanKey: String?
        ) = IosProgramScanButton(
            exerciseName, singleWeek, currentOneRepMaxKg, weightUnit, rounding, onApply, modifier, scanKey
        )
    }
}

@Composable
private fun TrainableIosApp() {
    val preferences = IosAppGraph.preferences
    IosNotificationEffects(preferences)
    // A workout deleted from any screen ends its rest card and alerts, even once its own screen is closed
    LaunchedEffect(Unit) {
        IosAppGraph.workouts.deletedSessions.collect { IosWorkoutSessionEnd.deleted(it) }
    }
    // The home-screen and Lock Screen widgets follow the workouts while the app runs
    LaunchedEffect(Unit) {
        com.emanuel5014.trainable.ui.widgets.IosHomeWidgets.run(IosAppGraph.workouts, preferences)
    }
    val scope = rememberCoroutineScope()
    val state = remember {
        val db = IosAppGraph.database
        DashboardState(
            data = object : DashboardData {
                override fun activePlans(): Flow<List<WorkoutPlanEntity>> = db.workoutDao().getActivePlans()
                override fun allSessions(): Flow<List<WorkoutSessionEntity>> = db.workoutDao().getAllSessions()
                override fun unfinishedSessions(): Flow<List<SessionWithPlanName>> =
                    db.workoutDao().getUnfinishedSessionsWithPlanName()
                override fun cardioSessionCountSince(sinceTimestamp: Long): Flow<Int> =
                    db.workoutDao().getCardioSessionCountSince(sinceTimestamp)
                override fun routine(planId: Int) = db.workoutDao().getPlanWithDetails(planId)
                override suspend fun deleteSession(sessionId: Int) = IosAppGraph.workouts.deleteSession(sessionId)
                // Through the Live Activity's own path when its card is up (notice and card move with it), else on the row
                override suspend fun adjustRest(sessionId: Int, button: RestButton) {
                    val action = when (button) { RestButton.ADD -> "add"; RestButton.SUBTRACT -> "subtract"; RestButton.SKIP -> "skip" }
                    val live = listOf(REST_NOTICE, WARMUP_NOTICE)
                        .firstNotNullOfOrNull { kind -> IosLiveTimerSnapshots.get(kind)?.takeIf { it.sessionId == sessionId } }
                    if (live != null && IosWorkoutTimerActions.perform(live, action)) return
                    SavedTimers.adjust(IosAppGraph.workouts, preferences, sessionId, button, nowMillis())
                }
            },
            analyticsRepository = AnalyticsRepository(db.analyticsDao(), db.weightLogDao()),
            userRepository = UserRepository(db.userDao(), db.weightLogDao()),
            userPrefsRepository = preferences,
            scope = scope,
            languageCodes = kotlinx.coroutines.flow.flowOf(com.emanuel5014.trainable.platform.IosAppLocale.language())
        )
    }
    val routines = remember {
        val db = IosAppGraph.database
        RoutinesState(PlanRepository(db.workoutDao(), db.userDao(), db.oneRepMaxDao()), preferences, scope)
    }
    val history = remember {
        HistoryState(IosAppGraph.workouts, IosAppGraph.exercises, preferences, IosAppGraph.journal, scope, IosAppGraph.heartRate)
    }
    val analyticsText = rememberIosAnalyticsText()
    val language = com.emanuel5014.trainable.platform.IosAppLocale.language()
    val analytics = remember(analyticsText, language) {
        AnalyticsState(IosAppGraph.analytics, IosAppGraph.workouts, preferences, IosAppGraph.merges,
            IosAppGraph.analyticsPreferences, analyticsText, flowOf(language), scope)
    }
    val uiState by state.uiState.collectAsState()
    val themeSettings by preferences.themeSettings.collectAsState(initial = ThemeSettings(appStyle = com.emanuel5014.trainable.data.model.AppStyle.Default))
    val themeMode by preferences.themeMode.collectAsState(initial = null)
    val exerciseMediaEnabled by preferences.exerciseMediaEnabled.collectAsState(initial = false)
    val distanceUnit by preferences.distanceUnit.collectAsState(initial = "km")
    val advancedProgramming by preferences.advancedProgrammingEnabled.collectAsState(initial = false)
    val navBarStyle by preferences.navBarStyle.collectAsState(initial = null)
    val rpeEnabled by preferences.rpeEnabled.collectAsState(initial = false)
    val rpeScale by preferences.rpeScale.collectAsState(initial = RpeScale.BASIC)
    val rpeSettings = remember(rpeEnabled, rpeScale) { RpeSettings(rpeEnabled, rpeScale) }
    val glassSettings by preferences.glassSettings.collectAsState(initial = com.emanuel5014.trainable.data.model.GlassSettings())
    // Same choice as the Android app: dark unless the user picked light or the system's
    val isDark = when (themeMode) {
        null -> true
        1 -> false
        2 -> true
        else -> isSystemInDarkTheme()
    }

    val screenBackground by preferences.screenBackground.collectAsState(
        initial = com.emanuel5014.trainable.data.model.ScreenBackground(com.emanuel5014.trainable.data.model.ScreenBackgroundStyle.None)
    )
    IosTheme(themeSettings, darkTheme = isDark) {
        // As on Android, nothing until the navbar style is read, so the bar never swaps once drawn
        val style = navBarStyle
        if (style == null) {
            Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
            return@IosTheme
        }
        CompositionLocalProvider(
            com.emanuel5014.trainable.ui.components.LocalExercisePlatformUi provides IosExercisePlatformUi,
            com.emanuel5014.trainable.ui.components.LocalExerciseAddMemory provides IosExerciseAddMemory,
            com.emanuel5014.trainable.ui.components.LocalExerciseMediaEnabled provides exerciseMediaEnabled,
            com.emanuel5014.trainable.ui.components.LocalDistanceUnit provides distanceUnit,
            com.emanuel5014.trainable.ui.components.LocalShowMessage provides rememberIosShowMessage(),
            LocalHapticsSetting provides preferences.hapticEnabled,
            com.emanuel5014.trainable.ui.music.LocalMusicControls provides IosMusicControls,
            com.emanuel5014.trainable.ui.screens.settings.LocalScreenBackground provides screenBackground,
            com.emanuel5014.trainable.ui.guide.LocalGuide provides IosAppGraph.guide,
            LocalAdvancedProgramming provides advancedProgramming,
            LocalNavBarStyle provides style,
            LocalRpeSettings provides rpeSettings,
            LocalPrescriptionText provides rememberIosPrescriptionText(),
            LocalPrescriptionEnvironment provides IosPrescriptionEnvironment,
            com.emanuel5014.trainable.ui.theme.LocalGlassSettings provides glassSettings,
            com.emanuel5014.trainable.ui.redesign.LocalFrost provides (glassSettings.frost && com.emanuel5014.trainable.ui.theme.GlassCanBlur),
            com.emanuel5014.trainable.ui.glass.LocalPlatformGlass provides IosPlatformGlass,
            com.emanuel5014.trainable.ui.components.LocalPlanImage provides IosPlanImage,
            com.emanuel5014.trainable.ui.components.LocalRoutineImagePicker provides IosRoutineImagePicker
        ) {
            // Blurred behind sheets and dialogs when the overlays glass part is on (IosOverlayGlass.kt)
            Box(modifier = Modifier.fillMaxSize().iosOverlayGlassBlur().pageBlur()) {
                val navController = androidx.navigation.compose.rememberNavController()
                IosNavGraph(dashboard = state, dashboardUi = uiState, routines = routines, history = history, analytics = analytics, navBarStyle = style, isDark = isDark, navController = navController)
                IosBackupDialogs()
                IosRoutineImportDialogs()
                // One after the other: what is new in this version, then the new style
                var newsRead by remember { mutableStateOf(!IosWhatsNew.isUnseen()) }
                val launching by remember { derivedStateOf { SplashLanding.busy } }
                if (launching) Unit
                else if (newsRead) com.emanuel5014.trainable.ui.screens.settings.NewLookNotice(preferences) {
                    navController.navigate(com.emanuel5014.trainable.ui.navigation.PersonalizationSettings)
                }
                else IosWhatsNewAfterUpdate(onDone = { newsRead = true })
            }
        }
    }
}


/** The selected fixed/custom palette on iOS; wallpaper colors remain an Android capability. */
@Composable
private fun IosTheme(theme: ThemeSettings, darkTheme: Boolean, content: @Composable () -> Unit) {
    rememberResponsiveSize()
    val colorScheme = remember(theme, darkTheme) { AppColorSchemes.scheme(theme, darkTheme) }
    // The Live Activity card is always dark, so it takes the dark scheme's primary whatever the app's mode.
    val liveAccent = remember(theme) {
        AppColorSchemes.scheme(theme, true).primary.toArgb().toLong() and 0xFFFFFFFFL
    }
    SideEffect { IosLiveActivityStyle.accentArgb = liveAccent }
    val ritmo = theme.appStyle == com.emanuel5014.trainable.data.model.AppStyle.Ritmo
    CompositionLocalProvider(com.emanuel5014.trainable.ui.theme.LocalAppLook provides theme) {
        MaterialTheme(colorScheme = colorScheme, typography = appTypography(system = ritmo), shapes = Shapes, content = content)
    }
}

private var flexFamily: FontFamily? = null

/**
 * Google Sans Flex at the weights and grade of the Android app's typography (Type.kt); the [system] font (San
 * Francisco) at the same weights for the Ritmo style.
 */
@Composable
private fun appTypography(system: Boolean = false): Typography {
    fun FontWeight.settings() = FontVariation.Settings(
        FontVariation.Setting("wght", weight.toFloat()),
        FontVariation.Setting("GRAD", 80f)
    )
    val weights = listOf(
        FontWeight.Thin, FontWeight.ExtraLight, FontWeight.Light, FontWeight.Normal, FontWeight.Medium,
        FontWeight.SemiBold, FontWeight.Bold, FontWeight.ExtraBold, FontWeight.Black
    )
    // Only where it is used, and one copy of the file for all its weights: each weight asked from the resources reads
    // the whole file (4 MB) again and keeps its own copy
    val family = if (system) FontFamily.Default else {
        val environment = rememberResourceEnvironment()
        remember {
            flexFamily ?: runBlocking { getFontResourceBytes(environment, Res.font.google_sans_flex) }.let { bytes ->
                FontFamily(weights.map { PlatformFont("google_sans_flex:${it.weight}", { bytes }, it, FontStyle.Normal, it.settings()) })
            }.also { flexFamily = it }
        }
    }
    return remember(family) {
        Typography().run {
            copy(
                displayLarge = displayLarge.copy(fontFamily = family, fontWeight = FontWeight.ExtraBold),
                displayMedium = displayMedium.copy(fontFamily = family, fontWeight = FontWeight.ExtraBold),
                displaySmall = displaySmall.copy(fontFamily = family, fontWeight = FontWeight.ExtraBold),
                headlineLarge = headlineLarge.copy(fontFamily = family, fontWeight = FontWeight.Bold),
                headlineMedium = headlineMedium.copy(fontFamily = family, fontWeight = FontWeight.Bold),
                headlineSmall = headlineSmall.copy(fontFamily = family, fontWeight = FontWeight.Bold),
                titleLarge = titleLarge.copy(fontFamily = family, fontWeight = FontWeight.SemiBold),
                titleMedium = titleMedium.copy(fontFamily = family, fontWeight = FontWeight.SemiBold),
                titleSmall = titleSmall.copy(fontFamily = family, fontWeight = FontWeight.SemiBold),
                bodyLarge = bodyLarge.copy(fontFamily = family, fontWeight = FontWeight.Medium),
                bodyMedium = bodyMedium.copy(fontFamily = family, fontWeight = FontWeight.Medium),
                bodySmall = bodySmall.copy(fontFamily = family, fontWeight = FontWeight.Medium),
                labelLarge = labelLarge.copy(fontFamily = family, fontWeight = FontWeight.SemiBold),
                labelMedium = labelMedium.copy(fontFamily = family, fontWeight = FontWeight.SemiBold),
                labelSmall = labelSmall.copy(fontFamily = family, fontWeight = FontWeight.Medium),
            )
        }
    }
}

/** The remembered rest and types on iOS, in the same settings file as Android's. */
private val IosExerciseAddMemory: @Composable () -> com.emanuel5014.trainable.ui.components.ExerciseAddMemory = {
    val preferences = IosAppGraph.preferences
    val scope = rememberCoroutineScope()
    remember(scope) {
        object : com.emanuel5014.trainable.ui.components.ExerciseAddMemory {
            override val lastRestSeconds: kotlinx.coroutines.flow.StateFlow<Int?> = preferences.lastAddedExerciseRestSeconds
                .stateIn(scope, kotlinx.coroutines.flow.SharingStarted.Eagerly, null)
            override fun rememberRest(seconds: Int) {
                scope.launch { preferences.setLastAddedExerciseRestSeconds(seconds) }
            }
            override val types: kotlinx.coroutines.flow.StateFlow<Map<Int, String>> = preferences.exerciseTypes
                .stateIn(scope, kotlinx.coroutines.flow.SharingStarted.Eagerly, emptyMap())
            override fun rememberType(exerciseId: Int, type: String) {
                scope.launch { preferences.rememberExerciseType(exerciseId, type) }
            }
        }
    }
}
