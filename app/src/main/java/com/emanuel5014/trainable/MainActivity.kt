package com.emanuel5014.trainable

import androidx.compose.foundation.layout.padding
import com.emanuel5014.trainable.ui.redesign.barSides
import com.emanuel5014.trainable.ui.theme.GlassCanBlur
import com.emanuel5014.trainable.ui.redesign.LocalFrost
import com.emanuel5014.trainable.data.model.ScreenBackground
import com.emanuel5014.trainable.data.model.ScreenBackgroundStyle
import com.emanuel5014.trainable.ui.screens.settings.LocalScreenBackground
import com.emanuel5014.trainable.ui.screens.settings.NewLookNotice
import com.emanuel5014.trainable.ui.guide.guideCover
import com.emanuel5014.trainable.ui.guide.LocalGuide
import com.emanuel5014.trainable.ui.guide.GuideLayer
import com.emanuel5014.trainable.ui.guide.GuideController
import android.os.Bundle
import android.widget.Toast
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.emanuel5014.trainable.data.model.GlassPart
import com.emanuel5014.trainable.data.model.GlassSettings
import com.emanuel5014.trainable.data.model.NavBarStyle
import com.emanuel5014.trainable.ui.theme.LocalAppGlassBackdrop
import com.emanuel5014.trainable.ui.theme.LocalGlassSettings
import com.emanuel5014.trainable.ui.redesign.pageBlur
import com.emanuel5014.trainable.ui.theme.overlayGlassBlur
import com.emanuel5014.trainable.data.remote.dto.TrainablePlanParser
import com.emanuel5014.trainable.data.remote.dto.WorkoutPlanExportDto
import com.emanuel5014.trainable.data.repository.UserPreferencesRepository
import com.emanuel5014.trainable.data.repository.WorkoutRepository
import com.emanuel5014.trainable.ui.components.BottomBarManager
import com.emanuel5014.trainable.ui.components.BottomNavBar
import com.emanuel5014.trainable.ui.components.BottomNavBarExpressive
import com.emanuel5014.trainable.ui.components.BottomNavBarFlo
import com.emanuel5014.trainable.ui.components.ImportConfirmationDialog
import com.emanuel5014.trainable.ui.components.UpdateSheet
import com.emanuel5014.trainable.domain.rpe.RpeScale
import com.emanuel5014.trainable.domain.rpe.RpeSettings
import com.emanuel5014.trainable.ui.components.LocalAdvancedProgramming
import com.emanuel5014.trainable.ui.components.LocalRpeSettings
import com.emanuel5014.trainable.ui.components.LocalExerciseMediaEnabled
import com.emanuel5014.trainable.ui.components.LocalNavBarStyle
import com.emanuel5014.trainable.ui.navigation.MainNavGraph
import com.emanuel5014.trainable.ui.navigation.MainTabs
import com.emanuel5014.trainable.ui.navigation.WorkoutExecution
import com.emanuel5014.trainable.ui.navigation.openWorkout
import com.emanuel5014.trainable.ui.screens.onboarding.OnboardingScreen
import com.emanuel5014.trainable.ui.theme.GymTrackingTheme
import androidx.compose.runtime.derivedStateOf
import com.emanuel5014.trainable.ui.splash.SplashExit
import com.emanuel5014.trainable.ui.splash.SplashLanding
import com.emanuel5014.trainable.ui.splash.SplashStart
import com.emanuel5014.trainable.ui.splash.keepSplashTheme
import com.emanuel5014.trainable.ui.splash.loadSplashStart
import com.emanuel5014.trainable.util.AppLocaleManager
import com.emanuel5014.trainable.util.UpdateManager
import com.emanuel5014.trainable.util.UpdateNotifications
import com.emanuel5014.trainable.util.notification.TimerNotificationHelper
import dagger.hilt.android.AndroidEntryPoint
import com.emanuel5014.trainable.ui.components.BottomNavBarGlass
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.util.Locale
import javax.inject.Inject
import com.emanuel5014.trainable.ui.components.LocalHapticsSetting
import com.emanuel5014.trainable.ui.components.AndroidPlanImage
import com.emanuel5014.trainable.ui.components.LocalPlanImage
import com.emanuel5014.trainable.ui.components.AndroidPrescriptionText
import com.emanuel5014.trainable.ui.components.LocalPrescriptionText
import com.emanuel5014.trainable.ui.components.AndroidExercisePlatformUi
import com.emanuel5014.trainable.ui.components.LocalExercisePlatformUi
import com.emanuel5014.trainable.ui.components.AndroidPrescriptionEnvironment
import com.emanuel5014.trainable.ui.components.LocalPrescriptionEnvironment
import com.emanuel5014.trainable.ui.components.journal.AndroidJournalData
import com.emanuel5014.trainable.ui.components.journal.LocalJournalData
import com.emanuel5014.trainable.ui.components.LocalRoutineImagePicker
import com.emanuel5014.trainable.data.model.ThemeSettings
import com.emanuel5014.trainable.ui.components.LocalShowMessage
import com.emanuel5014.trainable.ui.components.AndroidRoutineImagePicker
import com.emanuel5014.trainable.ui.glass.LocalPlatformGlass
import com.emanuel5014.trainable.ui.theme.AndroidPlatformGlass
import com.emanuel5014.trainable.music.AndroidMusicControls
import com.emanuel5014.trainable.ui.music.LocalMusicControls

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    private var workoutIntentState by mutableStateOf<android.content.Intent?>(null)

    @Inject
    lateinit var userPreferencesRepository: UserPreferencesRepository

    @Inject
    lateinit var updateManager: UpdateManager

    @Inject
    lateinit var workoutRepository: WorkoutRepository

    @Inject
    lateinit var localeManager: AppLocaleManager

    @Inject
    lateinit var timerNotificationHelper: TimerNotificationHelper

    @Inject
    lateinit var webRestoreCoordinator: com.emanuel5014.trainable.webserver.WebRestoreCoordinator

    override fun onCreate(savedInstanceState: Bundle?) {
        // The system draws the launch screen before any of the app runs. The colours of the app are read off the main
        // thread meanwhile: the logo takes them as it flies to its place, and the system from the next launch on
        lifecycleScope.launch(Dispatchers.Default) {
            splashStart = runCatching { loadSplashStart(applicationContext) }.getOrNull()
        }
        installSplashScreen().setOnExitAnimationListener(SplashExit(this) { splashStart })
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            lifecycleScope.launch { keepSplashTheme(this@MainActivity) }
        }
        super.onCreate(savedInstanceState)
        // A restore asked from the web dashboard just ran: the browser hears how it went
        webRestoreCoordinator.resumeAfterRestart()
        workoutIntentState = intent
        if (intent?.action == UpdateNotifications.ACTION_SHOW_UPDATE) updateManager.openDialog()

        // For Android < 13, apply the stored language before setContent
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.TIRAMISU) {
            runBlocking {
                localeManager.applyStoredLanguage()
            }
        }

        enableEdgeToEdge()
        setContent {
            val userLanguage by userPreferencesRepository.userLanguage.collectAsState(initial = "system")
            val themeSettings by userPreferencesRepository.themeSettings.collectAsState(initial = ThemeSettings(appStyle = com.emanuel5014.trainable.data.model.AppStyle.Default))
            val themeMode by userPreferencesRepository.themeMode.collectAsState(initial = null)
            val advancedProgramming by userPreferencesRepository.advancedProgrammingEnabled.collectAsState(initial = false)
            val exerciseMediaEnabled by userPreferencesRepository.exerciseMediaEnabled.collectAsState(initial = false)
            val distanceUnit by userPreferencesRepository.distanceUnit.collectAsState(initial = "km")
            val rpeEnabled by userPreferencesRepository.rpeEnabled.collectAsState(initial = false)
            val rpeScale by userPreferencesRepository.rpeScale.collectAsState(initial = RpeScale.BASIC)
            val rpeSettings = remember(rpeEnabled, rpeScale) { RpeSettings(rpeEnabled, rpeScale) }

            val context = androidx.compose.ui.platform.LocalContext.current
            val configuration = androidx.compose.ui.platform.LocalConfiguration.current

            val locale = remember(userLanguage) {
                if (userLanguage == null || userLanguage == "system") {
                    Locale.getDefault()
                } else {
                    Locale.forLanguageTag(userLanguage!!)
                }
            }

            LaunchedEffect(locale) {
                if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.TIRAMISU) {
                    configuration.setLocale(locale)
                    @Suppress("DEPRECATION")
                    context.resources.updateConfiguration(configuration, context.resources.displayMetrics)
                }
            }

            // One update dialog for the whole app: the check at start and the one from Settings both open it
            val updateUi by updateManager.state.collectAsState()
            val updateNotes by updateManager.notes.collectAsState()
            val scope = rememberCoroutineScope()

            var plansToImport by remember { mutableStateOf<List<WorkoutPlanExportDto>?>(null) }
            var jsonDataToImport by remember { mutableStateOf<String?>(null) }

            LaunchedEffect(Unit) {
                updateManager.checkOnLaunch()
            }

            // Handle Import Intent (also triggered again via onNewIntent)
            val pendingImportIntent = workoutIntentState
            LaunchedEffect(pendingImportIntent?.data) {
                pendingImportIntent?.data?.let { uri ->
                    if (uri.scheme == "content" || uri.scheme == "file") {
                        scope.launch {
                            try {
                                contentResolver.openInputStream(uri)?.use { inputStream ->
                                    val jsonData = inputStream.bufferedReader().use { it.readText() }
                                    val plans = TrainablePlanParser.decode(jsonData)
                                    if (plans.isEmpty()) {
                                        Toast.makeText(this@MainActivity, getString(R.string.import_failed), Toast.LENGTH_LONG).show()
                                        workoutIntentState = null
                                    } else {
                                        plansToImport = plans
                                        jsonDataToImport = jsonData
                                    }
                                } ?: run {
                                    Toast.makeText(this@MainActivity, getString(R.string.import_failed), Toast.LENGTH_LONG).show()
                                    workoutIntentState = null
                                }
                            } catch (e: Exception) {
                                Toast.makeText(this@MainActivity, getString(R.string.import_failed), Toast.LENGTH_LONG).show()
                                workoutIntentState = null
                                e.printStackTrace()
                            }
                        }
                    }
                }
            }

            val isDark = when (themeMode) {
                null -> true
                1 -> false
                2 -> true
                else -> androidx.compose.foundation.isSystemInDarkTheme()
            }

            val screenBackground by userPreferencesRepository.screenBackground.collectAsState(initial = ScreenBackground(ScreenBackgroundStyle.None))
            // Null until read, so the first frame never shows the wrong navbar
            val navBarStyle by userPreferencesRepository.navBarStyle.collectAsState(initial = null)
            val glassSettings by userPreferencesRepository.glassSettings.collectAsState(initial = GlassSettings())
            // The floating bar turns to glass when the user wants glass on the navigation
            val glassNavBar = navBarStyle == NavBarStyle.Floating && glassSettings.isOn(GlassPart.NavBar)
            // The action button over or beside the navbar bends the same copy of the screens
            val glassNavAction = glassSettings.isOn(GlassPart.ActionButtons)
            val recordScreens = glassNavBar || glassNavAction

            // The newcomer's guide: one for the whole app, alive as long as the activity
            val guide = remember {
                GuideController(userPreferencesRepository, workoutRepository.guideFacts, lifecycleScope)
            }

            GymTrackingTheme(theme = themeSettings, darkTheme = isDark) { com.emanuel5014.trainable.ui.redesign.WithFold {
              CompositionLocalProvider(
                  LocalGuide provides guide,
                  LocalScreenBackground provides screenBackground,
                  LocalAdvancedProgramming provides advancedProgramming,
                  LocalRpeSettings provides rpeSettings,
                  LocalExerciseMediaEnabled provides exerciseMediaEnabled,
                  com.emanuel5014.trainable.ui.components.LocalDistanceUnit provides distanceUnit,
                  LocalNavBarStyle provides (navBarStyle ?: NavBarStyle.Floating),
                  LocalGlassSettings provides glassSettings,
                  LocalFrost provides (glassSettings.frost && GlassCanBlur),
                  LocalPlatformGlass provides AndroidPlatformGlass,
                  LocalHapticsSetting provides userPreferencesRepository.hapticEnabled,
                  LocalMusicControls provides LocalContext.current.let { context -> remember(context) { AndroidMusicControls(context) } },
                  LocalPlanImage provides AndroidPlanImage,
                  LocalPrescriptionText provides LocalContext.current.let { remember(it) { AndroidPrescriptionText(it) } },
                  LocalExercisePlatformUi provides AndroidExercisePlatformUi,
                  com.emanuel5014.trainable.ui.components.LocalExerciseAddMemory provides com.emanuel5014.trainable.ui.components.AndroidExerciseAddMemory,
                  LocalPrescriptionEnvironment provides AndroidPrescriptionEnvironment,
                  LocalJournalData provides AndroidJournalData,
                  LocalRoutineImagePicker provides AndroidRoutineImagePicker,
                  LocalShowMessage provides LocalContext.current.let { context ->
                      remember(context) { { text: String -> Toast.makeText(context, text, Toast.LENGTH_SHORT).show() } }
                  }
              ) {
                val hasCompletedOnboarding by userPreferencesRepository.hasCompletedOnboarding.collectAsState(initial = null)
                val onboardingCompletedOverride = remember { mutableStateOf<Boolean?>(null) }
                // Once the setup is on screen it stays until it calls onFinished. A restore from the setup closes the
                // database and marks the setup done before restarting the app: following the flag there would open
                // the Dashboard on the closed database ("Database is closed") before the restart.
                LaunchedEffect(hasCompletedOnboarding) {
                    if (hasCompletedOnboarding == false && onboardingCompletedOverride.value == null) {
                        onboardingCompletedOverride.value = false
                    }
                }
                val navController = rememberNavController()

                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentWorkoutIntent = workoutIntentState
                LaunchedEffect(currentWorkoutIntent, navBackStackEntry) {
                    if (currentWorkoutIntent != null && navBackStackEntry != null) {
                        val intent = currentWorkoutIntent
                        if (intent.hasExtra("workout_plan_id") || intent.hasExtra("workout_session_id") || intent.getBooleanExtra("quick_start", false)) {
                            val planId = intent.getIntExtra("workout_plan_id", -1).takeIf { id -> id != -1 }
                            val sessionId = intent.getIntExtra("workout_session_id", -1).takeIf { id -> id != -1 }
                            val quickStart = intent.getBooleanExtra("quick_start", false)
                            val workoutName = intent.getStringExtra("workout_name")

                            // Clear intent extras to prevent multiple navigation triggers
                            intent.removeExtra("workout_plan_id")
                            intent.removeExtra("workout_session_id")
                            intent.removeExtra("quick_start")
                            intent.removeExtra("workout_name")
                            workoutIntentState = null

                            navController.openWorkout(WorkoutExecution(
                                planId = planId,
                                sessionId = sessionId,
                                quickStart = quickStart,
                                workoutName = workoutName
                            ))
                        }
                    }
                }

                val currentDestination = navBackStackEntry?.destination

                val resolvedOnboardingState = onboardingCompletedOverride.value ?: hasCompletedOnboarding

                if (resolvedOnboardingState == null || navBarStyle == null) {
                    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
                    return@CompositionLocalProvider
                }

                val pagerState = rememberPagerState(pageCount = { com.emanuel5014.trainable.ui.components.NavBarPage.Count })

                val hazeState = rememberHazeState()
                // What the Liquid Glass bar bends: the screens over the window background
                val backgroundColor = MaterialTheme.colorScheme.background
                val glassBackdrop = rememberLayerBackdrop {
                    drawRect(backgroundColor)
                    drawContent()
                }

                // What opens by itself at the start waits for the launch screen's logo to be in its place
                val launching by remember { derivedStateOf { SplashLanding.busy } }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .overlayGlassBlur()
                        .pageBlur()
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    if (resolvedOnboardingState == true) {
                        MainNavGraph(
                            navController = navController,
                            pagerState = pagerState,
                            startDestination = MainTabs,
                            modifier = Modifier
                                .fillMaxSize()
                                .hazeSource(state = hazeState)
                                .then(if (recordScreens) Modifier.layerBackdrop(glassBackdrop) else Modifier)
                        )

                        val showBottomBar = (currentDestination?.hasRoute(MainTabs::class) == true || 
                            currentDestination?.route?.startsWith("MainTabs") == true) && 
                            currentDestination.hasRoute(WorkoutExecution::class) == false &&
                            BottomBarManager.isVisibleOverride && !BottomBarManager.nativeViewShown

                        AnimatedVisibility(
                            visible = showBottomBar,
                            modifier = Modifier.align(Alignment.BottomCenter),
                            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
                        ) {
                            CompositionLocalProvider(LocalAppGlassBackdrop provides (if (glassNavAction) glassBackdrop else null)) {
                                if (navBarStyle == NavBarStyle.Expressive) {
                                    com.emanuel5014.trainable.ui.components.LivePillOverBar(pagerState = pagerState, hazeState = hazeState)
                                } else {
                                    com.emanuel5014.trainable.ui.components.FloatingNavActions(pagerState = pagerState, hazeState = hazeState)
                                }
                            }
                        }
                        AnimatedVisibility(
                            visible = showBottomBar,
                            // The others see to it themselves: the classic bar goes from side to side, the expressive one has a menu over the page
                            modifier = Modifier.align(Alignment.BottomCenter).guideCover("navbar")
                                .then(if (navBarStyle == NavBarStyle.Floating) Modifier.padding(barSides()) else Modifier),
                            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
                        ) {
                            when (navBarStyle) {
                                NavBarStyle.Floating -> if (glassNavBar) {
                                    BottomNavBarGlass(
                                        navController = navController,
                                        pagerState = pagerState,
                                        backdrop = glassBackdrop,
                                        isDark = isDark,
                                        intensity = glassSettings.intensity
                                    )
                                } else {
                                    BottomNavBarFlo(
                                        navController = navController,
                                        pagerState = pagerState,
                                        hazeState = hazeState,
                                        isDark = isDark
                                    )
                                }
                                NavBarStyle.Expressive -> CompositionLocalProvider(
                                    LocalAppGlassBackdrop provides (if (glassNavAction) glassBackdrop else null)
                                ) {
                                    BottomNavBarExpressive(
                                        navController = navController,
                                        pagerState = pagerState,
                                        hazeState = hazeState
                                    )
                                }
                                else -> BottomNavBar(
                                    navController = navController,
                                    pagerState = pagerState
                                )
                            }
                        }

                        // Over the screens and the bar, under sheets and dialogs
                        GuideLayer(
                            guide = guide,
                            pagerState = pagerState
                        )

                        // Over the Dashboard only, and one window at a time
                        if (showBottomBar && !launching && !updateUi.dialogOpen && plansToImport == null) NewLookNotice(userPreferencesRepository) {
                            navController.navigate(com.emanuel5014.trainable.ui.navigation.PersonalizationSettings)
                        }
                    } else {
                        OnboardingScreen(
                            onFinished = {
                                onboardingCompletedOverride.value = true
                            }
                        )
                    }

                    if (updateUi.dialogOpen && !launching) {
                        UpdateSheet(
                            phase = updateUi.phase,
                            notes = updateNotes?.takeIf { it.first == updateUi.release?.tagName }?.second,
                            onDownload = updateManager::startDownload,
                            onInstall = updateManager::installNow,
                            onCancelDownload = updateManager::cancelDownload,
                            onSkip = updateManager::skipVersion,
                            onOpenUrl = { url ->
                                runCatching { startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))) }
                            },
                            onDismiss = updateManager::dismissDialog
                        )
                    }

                    // A browser asked to restore a backup: the yes or no is given here, over any screen
                    com.emanuel5014.trainable.webserver.WebRestoreDialog(webRestoreCoordinator)

                    if (plansToImport != null) {
                        ImportConfirmationDialog(
                            plans = plansToImport!!,
                            onConfirm = {
                                scope.launch {
                                    try {
                                        val imported = jsonDataToImport?.let {
                                            workoutRepository.importPlans(it)
                                        } ?: 0
                                        if (imported > 0) {
                                            Toast.makeText(this@MainActivity, getString(R.string.import_successful), Toast.LENGTH_LONG).show()
                                        } else {
                                            Toast.makeText(this@MainActivity, getString(R.string.import_failed), Toast.LENGTH_LONG).show()
                                        }
                                    } catch (e: Exception) {
                                        Toast.makeText(this@MainActivity, getString(R.string.import_failed), Toast.LENGTH_LONG).show()
                                    } finally {
                                        plansToImport = null
                                        jsonDataToImport = null
                                        intent?.data = null
                                        workoutIntentState = null
                                    }
                                }
                            },
                            onDismiss = {
                                plansToImport = null
                                jsonDataToImport = null
                                intent?.data = null
                                workoutIntentState = null
                            }
                        )
                    }
                }
              }
            } }
        }
    }

    private companion object {
        /** What the launch screen takes from the settings; null until read (or if that failed). */
        @Volatile
        var splashStart: SplashStart? = null
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        workoutIntentState = intent
        if (intent.action == UpdateNotifications.ACTION_SHOW_UPDATE) updateManager.openDialog()
    }

    override fun onResume() {
        super.onResume()
        if (::timerNotificationHelper.isInitialized) {
            timerNotificationHelper.cancelCustomVibration()
        }
        com.emanuel5014.trainable.widget.WidgetUpdater.updateAll(this)
    }
}
