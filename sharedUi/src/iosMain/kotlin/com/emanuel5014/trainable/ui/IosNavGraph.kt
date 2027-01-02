package com.emanuel5014.trainable.ui

import androidx.compose.foundation.layout.padding
import com.emanuel5014.trainable.ui.redesign.barSides
import com.emanuel5014.trainable.data.ai.IosLocalAiDevice
import com.emanuel5014.trainable.data.remote.ReleaseNoteItem
import com.emanuel5014.trainable.ui.guide.guideCover
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import com.emanuel5014.trainable.ui.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.ui.screens.settings.search.SettingNeed
import com.emanuel5014.trainable.ui.screens.settings.search.SettingsSearchSource
import platform.Foundation.NSBundle
import com.emanuel5014.trainable.ui.screens.settings.AboutSettingsSection
import com.emanuel5014.trainable.ui.screens.settings.DonorsContent
import com.emanuel5014.trainable.ui.navigation.Donors
import com.emanuel5014.trainable.ui.navigation.ImportHistory
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import kotlinx.coroutines.flow.first
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import com.emanuel5014.trainable.ui.screens.routines.RoutineDetailContent
import com.emanuel5014.trainable.data.model.NavBarStyle
import com.emanuel5014.trainable.ui.components.BottomBarManager
import com.emanuel5014.trainable.ui.components.BottomNavBar
import com.emanuel5014.trainable.ui.components.BottomNavBarExpressive
import com.emanuel5014.trainable.ui.components.BottomNavBarFlo
import com.emanuel5014.trainable.ui.navigation.MainTabs
import com.emanuel5014.trainable.ui.navigation.PhysicalCheck
import com.emanuel5014.trainable.ui.navigation.PhysicalCheckCompare
import com.emanuel5014.trainable.ui.navigation.PhysicalCheckSettings
import com.emanuel5014.trainable.ui.navigation.Report
import com.emanuel5014.trainable.ui.navigation.EditWorkoutSession
import com.emanuel5014.trainable.ui.navigation.CompareSessions
import com.emanuel5014.trainable.ui.screens.settings.PersonalizationSettingsContent
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.ui.screens.settings.AiProvidersModel
import com.emanuel5014.trainable.ui.screens.settings.AiSettingsContent
import com.emanuel5014.trainable.sharedui.resources.glass_part_overlays_desc_ios
import com.emanuel5014.trainable.ui.screens.settings.SettingsContent
import com.emanuel5014.trainable.ui.screens.settings.SettingsState
import com.emanuel5014.trainable.ui.screens.settings.WorkoutSettingsContent
import com.emanuel5014.trainable.ui.screens.settings.JournalTagsContent
import com.emanuel5014.trainable.ui.screens.settings.JournalTagsState
import com.emanuel5014.trainable.ui.screens.onerepmax.OneRepMaxContent
import com.emanuel5014.trainable.ui.screens.onerepmax.OneRepMaxState
import com.emanuel5014.trainable.ui.navigation.WorkoutSettings
import com.emanuel5014.trainable.ui.navigation.JournalTags
import com.emanuel5014.trainable.ui.navigation.Exercises
import com.emanuel5014.trainable.ui.navigation.AiSettings
import com.emanuel5014.trainable.ui.navigation.PersonalizationSettings
import com.emanuel5014.trainable.ui.navigation.ProfileSettings
import com.emanuel5014.trainable.ui.screens.settings.ProfileSettingsContent
import com.emanuel5014.trainable.ui.navigation.NotificationSettings
import kotlinx.coroutines.flow.flowOf
import com.emanuel5014.trainable.ui.screens.analytics.AnalyticsContent
import com.emanuel5014.trainable.ui.screens.analytics.AnalyticsState
import com.emanuel5014.trainable.ui.navigation.OneRepMaxes
import com.emanuel5014.trainable.ui.screens.history.HistoryContent
import com.emanuel5014.trainable.ui.screens.history.HistoryState
import com.emanuel5014.trainable.ui.navigation.RoutineDetail
import com.emanuel5014.trainable.ui.navigation.WorkoutExecution
import com.emanuel5014.trainable.ui.navigation.openWorkout
import com.emanuel5014.trainable.ui.navigation.popOnce
import com.emanuel5014.trainable.ui.navigation.PageGrowth
import com.emanuel5014.trainable.ui.navigation.PageGrowth.GrowingPage
import com.emanuel5014.trainable.ui.screens.dashboard.DashboardContent
import com.emanuel5014.trainable.ui.screens.dashboard.DashboardState
import com.emanuel5014.trainable.ui.screens.dashboard.DashboardUiState
import com.emanuel5014.trainable.ui.screens.routines.RoutineListContent
import com.emanuel5014.trainable.ui.screens.routines.RoutinesState
import com.kyant.backdrop.backdrops.layerBackdrop
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

/**
 * The iOS app's screens, with the same routes, tabs and navbars as the Android app (MainActivity + NavGraph). The
 * screens not shared yet open a stand-in page. Liquid Glass is Android only: the glass floating bar shows as the
 * blurred one.
 */
@Composable
internal fun IosNavGraph(
    dashboard: DashboardState,
    dashboardUi: DashboardUiState,
    routines: RoutinesState,
    history: HistoryState,
    analytics: AnalyticsState,
    navBarStyle: NavBarStyle,
    isDark: Boolean,
    navController: NavHostController = rememberNavController()
) {
    val uriHandler = LocalUriHandler.current
    val pagerState = rememberPagerState(pageCount = { com.emanuel5014.trainable.ui.components.NavBarPage.Count })
    val hazeState = rememberHazeState()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    IosWidgetLinkEffect(navController)

    // As MainActivity: the floating bar turns to glass when the user wants glass on the navigation, and the
    // expressive navbar's action button bends the same copy of the screens
    val glassSettings = com.emanuel5014.trainable.ui.theme.LocalGlassSettings.current
    val glassNavBar = navBarStyle == NavBarStyle.Floating && glassSettings.isOn(com.emanuel5014.trainable.data.model.GlassPart.NavBar)
    val glassNavAction = glassSettings.isOn(com.emanuel5014.trainable.data.model.GlassPart.ActionButtons)
    val recordScreens = glassNavBar || glassNavAction
    val backgroundColor = MaterialTheme.colorScheme.background
    val glassBackdrop = com.kyant.backdrop.backdrops.rememberLayerBackdrop {
        drawRect(backgroundColor)
        drawContent()
    }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        NavHost(
            navController = navController,
            startDestination = MainTabs,
            modifier = Modifier.fillMaxSize().hazeSource(state = hazeState)
                .then(if (recordScreens) Modifier.layerBackdrop(glassBackdrop) else Modifier),
            // A routine opens out of its card (PageGrowth); every other page slides in
            enterTransition = { with(PageGrowth) { enter(fadeIn() + slideInHorizontally { it }) } },
            exitTransition = { with(PageGrowth) { exit(fadeOut() + slideOutHorizontally { -it }) } },
            popEnterTransition = { with(PageGrowth) { popEnter(fadeIn() + slideInHorizontally { -it }) } },
            popExitTransition = { with(PageGrowth) { popExit(fadeOut() + slideOutHorizontally { it }) } }
        ) {
            composable<MainTabs> {
                IosMainTabs(navController, pagerState, dashboard, dashboardUi, routines, history, analytics)
            }
            composable<OneRepMaxes> { entry ->
                val scope = rememberQuietScope()
                val language = com.emanuel5014.trainable.platform.IosAppLocale.language()
                val state = remember(language) { OneRepMaxState(IosAppGraph.oneRepMaxes, IosAppGraph.exercises,
                    IosAppGraph.preferences, flowOf(language), scope) }
                OneRepMaxContent(onNavigateBack = { navController.popOnce(entry) }, controller = state)
            }
            composable<WorkoutSettings> { entry ->
                val state = IosAppGraph.settings
                WorkoutSettingsContent(onNavigateBack = { navController.popOnce(entry) },
                    onNavigateToOneRepMaxes = { navController.navigate(OneRepMaxes) },
                    onNavigateToJournalTags = { navController.navigate(JournalTags) }, state = state)
            }
            composable<JournalTags> { entry ->
                val scope = rememberQuietScope()
                val state = remember { JournalTagsState(IosAppGraph.journal, scope) }
                JournalTagsContent(onNavigateBack = { navController.popOnce(entry) }, state = state)
            }
            composable<Donors> { entry ->
                DonorsContent(
                    onNavigateBack = { navController.popOnce(entry) },
                    onSupport = { uriHandler.openUri("https://ko-fi.com/emanuel5014") }
                )
            }
            composable<Exercises> { entry ->
                val scope = rememberQuietScope()
                val language = com.emanuel5014.trainable.platform.IosAppLocale.language()
                val controller = remember(language) {
                    com.emanuel5014.trainable.ui.screens.exercises.ExercisesState(
                        IosAppGraph.exercises, IosAppGraph.merges, IosAppGraph.preferences, flowOf(language), scope)
                }
                com.emanuel5014.trainable.ui.screens.exercises.ExercisesContent(
                    onNavigateBack = { navController.popOnce(entry) }, controller = controller)
            }
            composable<ImportHistory> { entry -> IosHistoryImportScreen(onNavigateBack = { navController.popOnce(entry) }) }
            composable<AiSettings> { entry ->
                // Remote providers, or Gemma E2B on an iPhone with 8 GB of RAM (A5-4)
                val scope = rememberQuietScope()
                val providers = remember { AiProvidersModel(IosAppGraph.aiProfiles, IosAppGraph.aiHttp, scope) }
                val scanEnabled by IosAppGraph.preferences.aiScanEnabled.collectAsState(initial = false)
                AiSettingsContent(
                    onNavigateBack = { navController.popOnce(entry) },
                    scanEnabled = scanEnabled,
                    onScanEnabledChange = { enabled -> scope.launch { IosAppGraph.preferences.setAiScanEnabled(enabled) } },
                    providers = providers,
                    deviceSupported = com.emanuel5014.trainable.data.ai.IosLocalAiDevice.isSupported,
                    localModelSection = { activeIsLocal -> IosLocalModelSection(activeIsLocal) }
                )
            }
            composable<PersonalizationSettings> { entry ->
                val state = IosAppGraph.settings
                PersonalizationSettingsContent(onNavigateBack = { navController.popOnce(entry) }, state = state,
                    showDynamicColor = false,
                    glassSupported = true,
                    // Every part, Overlays included (blur behind sheets and dialogs, IosOverlayGlass.kt)
                    glassParts = com.emanuel5014.trainable.data.model.GlassPart.entries.toSet(),
                    overlaysDescription = Res.string.glass_part_overlays_desc_ios)
            }
            composable<ProfileSettings> { entry ->
                val state = IosAppGraph.settings
                ProfileSettingsContent(onNavigateBack = { navController.popOnce(entry) }, state = state)
            }
            composable<NotificationSettings> { entry ->
                val state = IosAppGraph.settings
                IosNotificationSettings(state, onNavigateBack = { navController.popOnce(entry) })
            }
            composable<WorkoutExecution> { entry ->
                GrowingPage(entry) {
                    val route = entry.toRoute<WorkoutExecution>()
                    IosWorkoutScreen(entry, route.planId, route.sessionId, route.quickStart, route.workoutName, route.logSet,
                        onNavigateBack = { navController.popOnce(entry) },
                        onNavigateToRoutine = { id -> navController.navigate(RoutineDetail(id)) },
                        programWeek = route.programWeek, repeatSessionId = route.repeatSessionId, cardio = route.cardio)
                }
            }
            composable<PhysicalCheck> { entry ->
                IosPhysicalCheckScreen(entry) { model ->
                    com.emanuel5014.trainable.ui.screens.physicalcheck.PhysicalCheckContent(
                        onNavigateBack = { navController.popOnce(entry) },
                        onNavigateToSettings = { navController.navigate(PhysicalCheckSettings) },
                        onNavigateToCompare = { id1, id2 -> navController.navigate(PhysicalCheckCompare(id1 = id1, id2 = id2)) },
                        viewModel = model
                    )
                }
            }
            composable<PhysicalCheckSettings> { entry ->
                IosPhysicalCheckScreen(entry) { model ->
                    com.emanuel5014.trainable.ui.screens.physicalcheck.PhysicalCheckSettingsContent(
                        onNavigateBack = { navController.popOnce(entry) }, viewModel = model)
                }
            }
            composable<PhysicalCheckCompare> { entry ->
                val route = entry.toRoute<PhysicalCheckCompare>()
                IosPhysicalCheckScreen(entry) { model ->
                    com.emanuel5014.trainable.ui.screens.physicalcheck.PhysicalCheckCompareContent(
                        checkId1 = route.id1, checkId2 = route.id2,
                        onNavigateBack = { navController.popOnce(entry) }, viewModel = model)
                }
            }
            composable<RoutineDetail> { entry ->
                GrowingPage(entry) {
                    val planId = entry.toRoute<RoutineDetail>().planId
                    val scope = rememberQuietScope()
                    val detail = remember(planId) { IosAppGraph.routineDetail(planId, scope) }
                    val language = com.emanuel5014.trainable.platform.IosAppLocale.language()
                    RoutineDetailContent(
                        state = detail,
                        languageCode = language,
                        scan = rememberIosRoutineScanUi(planId, detail, language),
                        onNavigateBack = { navController.popOnce(entry) },
                        onStartWorkout = { id, sessionId, week ->
                            navController.openWorkout(WorkoutExecution(planId = id, sessionId = sessionId, programWeek = week))
                        }
                    )
                }
            }
            composable<Report> { entry ->
                IosReportScreen(entry.toRoute<Report>().planIdsString, onNavigateBack = { navController.popOnce(entry) })
            }
            composable<EditWorkoutSession> { entry ->
                val sessionId = entry.toRoute<EditWorkoutSession>().sessionId
                val scope = rememberQuietScope()
                val language = com.emanuel5014.trainable.platform.IosAppLocale.language()
                val model = remember(sessionId) {
                    com.emanuel5014.trainable.ui.screens.history.EditWorkoutModel(
                        sessionId, IosAppGraph.workouts, IosAppGraph.exercises, IosAppGraph.preferences,
                        IosAppGraph.oneRepMaxes, IosAppGraph.journal, flowOf(language), scope
                    )
                }
                com.emanuel5014.trainable.ui.screens.history.EditWorkoutContent(
                    onNavigateBack = { navController.popOnce(entry) }, model = model)
            }
            composable<CompareSessions> { entry ->
                val route = entry.toRoute<CompareSessions>()
                val scope = rememberQuietScope()
                val language = com.emanuel5014.trainable.platform.IosAppLocale.language()
                val model = remember {
                    com.emanuel5014.trainable.ui.screens.compare.CompareSessionsModel(
                        IosAppGraph.workouts, IosAppGraph.preferences, flowOf(language), scope)
                }
                com.emanuel5014.trainable.ui.screens.compare.CompareSessionsContent(
                    route.sessionId1, route.sessionId2, { navController.popOnce(entry) }, model)
            }
        }

        val showBottomBar = navBackStackEntry?.destination?.hasRoute(MainTabs::class) == true && BottomBarManager.isVisibleOverride
        AnimatedVisibility(
            visible = showBottomBar,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
        ) {
            androidx.compose.runtime.CompositionLocalProvider(
                com.emanuel5014.trainable.ui.theme.LocalAppGlassBackdrop provides (if (glassNavAction) glassBackdrop else null)
            ) {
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
                    com.emanuel5014.trainable.ui.components.BottomNavBarGlass(
                        navController = navController,
                        pagerState = pagerState,
                        backdrop = glassBackdrop,
                        isDark = isDark,
                        intensity = glassSettings.intensity
                    )
                } else {
                    BottomNavBarFlo(navController, pagerState, hazeState, isDark)
                }
                NavBarStyle.Expressive -> androidx.compose.runtime.CompositionLocalProvider(
                    com.emanuel5014.trainable.ui.theme.LocalAppGlassBackdrop provides (if (glassNavAction) glassBackdrop else null)
                ) { BottomNavBarExpressive(navController, pagerState, hazeState = hazeState) }
                else -> BottomNavBar(navController, pagerState)
            }
        }

        // Over the screens and the bar, under sheets and dialogs
        com.emanuel5014.trainable.ui.guide.GuideLayer(
            guide = IosAppGraph.guide,
            pagerState = pagerState
        )
    }
}

/** The Settings, the fifth tab. */
@Composable
private fun IosSettingsTab(navController: NavHostController, onOpenDashboard: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    // The app font has no emoji glyph on iOS; keep the original text accessible and draw its heart inline.
    val authorHeart = remember {
        InlineTextContent(Placeholder(12.sp, 12.sp, PlaceholderVerticalAlign.TextCenter)) {
            Icon(Icons.Rounded.Favorite, contentDescription = null, tint = Color(0xFFE53935),
                modifier = Modifier.fillMaxSize())
        }
    }
    val versionName = remember { NSBundle.mainBundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String ?: "" }
    val state = IosAppGraph.settings
    val language = com.emanuel5014.trainable.platform.IosAppLocale.language()
    SettingsContent(
        state = state,
        onNavigateToWorkoutSettings = { navController.navigate(WorkoutSettings) },
        onNavigateToExercises = { navController.navigate(Exercises) },
        onNavigateToAiSettings = { navController.navigate(AiSettings) },
        onNavigateToPersonalizationSettings = { navController.navigate(PersonalizationSettings) },
        onNavigateToProfile = { navController.navigate(ProfileSettings) },
        onNavigateToNotificationSettings = { navController.navigate(NotificationSettings) },
        searchSource = remember(language) {
            SettingsSearchSource(
                language = language,
                has = buildSet {
                    if (IosLocalAiDevice.isSupported) add(SettingNeed.LocalModel)
                    if (IosWorkoutKeepAwakeBridge.isSupported) add(SettingNeed.KeepAwake)
                }
            )
        },
        onOpenDashboard = onOpenDashboard,
        languageRow = { IosLanguageSetting() },
        platformSections = { IosDataSection(onNavigateToImportHistory = { navController.navigate(ImportHistory) }) },
        aboutSection = {
            AboutSettingsSection(
                versionName = versionName,
                platform = ReleaseNoteItem.PLATFORM_IOS,
                language = language,
                onOpenUrl = { uriHandler.openUri(it) },
                onNavigateToDonors = { navController.navigate(Donors) },
                authorHeart = authorHeart
            )
        }
    )
}

/** The same five shared tabs as MainPagerScreen on Android. */
@Composable
private fun IosMainTabs(
    navController: NavHostController,
    pagerState: PagerState,
    dashboard: DashboardState,
    dashboardUi: DashboardUiState,
    routines: RoutinesState,
    history: HistoryState,
    analytics: AnalyticsState
) {
    val hapticEnabled by IosAppGraph.preferences.hapticEnabled.collectAsState(initial = true)
    val routineScope = rememberQuietScope()
    // What moves the pages needs the frames' clock, which only a composition's own scope has: from the other one an
    // animation ends the app
    val pagerScope = rememberCoroutineScope()
    val shareRoutines = rememberIosRoutineSharing()
    val routineFromWorkout = remember {
        com.emanuel5014.trainable.ui.screens.routines.RoutineFromWorkoutState(IosAppGraph.workouts, routineScope)
    }
    Box(modifier = Modifier.fillMaxSize()) {
    com.emanuel5014.trainable.ui.redesign.SectionPager(pagerState) { page ->
        when (page) {
            0 -> DashboardContent(
                uiState = dashboardUi,
                actions = dashboard,
                isActive = pagerState.currentPage == 0,
                onNavigateToRoutine = { planId -> navController.navigate(RoutineDetail(planId)) },
                languageCode = com.emanuel5014.trainable.platform.IosAppLocale.language(),
                // The Routines tab, always composed beside this one, asks about photos and maximums when there are any
                onShareRoutine = { planId -> routines.sharePlans(listOf(planId), shareRoutines) },
                onOpenRoutines = { pagerScope.launch { pagerState.animateScrollToPage(com.emanuel5014.trainable.ui.components.NavBarPage.Routines) } },
                onNavigateToWorkout = { planId, sessionId ->
                    navController.openWorkout(WorkoutExecution(planId = planId, sessionId = sessionId))
                },
                onNavigateToQuickWorkout = { cardio, name ->
                    navController.openWorkout(WorkoutExecution(quickStart = true, workoutName = name, cardio = cardio))
                },
                onLogSet = { planId, sessionId, token ->
                    navController.openWorkout(WorkoutExecution(planId = planId, sessionId = sessionId, logSet = token))
                },
                // The section asks for Face ID / Touch ID itself (PhysicalCheckGate), once
                onNavigateToPhysicalChecks = { navController.navigate(PhysicalCheck) },
                onNavigateToProfile = { navController.navigate(ProfileSettings) }
            )
            1 -> RoutineListContent(
                state = routines,
                languageCode = com.emanuel5014.trainable.platform.IosAppLocale.language(),
                sharePlans = shareRoutines,
                isVisible = pagerState.currentPage == 1,
                onNavigateToDetail = { planId -> navController.navigate(RoutineDetail(planId)) },
                onStartWorkout = { planId, sessionId -> navController.openWorkout(WorkoutExecution(planId = planId, sessionId = sessionId)) },
                onGenerateReport = { planIds -> navController.navigate(Report(planIds.joinToString(","))) },
                onOpenHistory = { pagerScope.launch { pagerState.animateScrollToPage(com.emanuel5014.trainable.ui.components.NavBarPage.History) } },
                detail = { planId, pane ->
                    val scope = rememberQuietScope()
                    val detail = remember(planId) { IosAppGraph.routineDetail(planId, scope) }
                    val language = com.emanuel5014.trainable.platform.IosAppLocale.language()
                    RoutineDetailContent(
                        state = detail,
                        languageCode = language,
                        scan = rememberIosRoutineScanUi(planId, detail, language),
                        onNavigateBack = {},
                        onStartWorkout = { id, sessionId, week ->
                            navController.openWorkout(WorkoutExecution(planId = id, sessionId = sessionId, programWeek = week))
                        },
                        pane = pane
                    )
                }
            )
            2 -> HistoryContent(
                state = history,
                languageCode = com.emanuel5014.trainable.platform.IosAppLocale.language(),
                share = rememberIosHistoryShareUi(),
                onEditSession = { sessionId -> navController.navigate(EditWorkoutSession(sessionId)) },
                onCompareSessions = { first, second -> navController.navigate(CompareSessions(first, second)) },
                onOpenWorkout = { route -> navController.openWorkout(route) },
                onOpenAnalytics = { pagerScope.launch { pagerState.animateScrollToPage(com.emanuel5014.trainable.ui.components.NavBarPage.Analytics) } },
                isVisible = pagerState.currentPage == 2,
                csvExport = rememberIosHistoryCsvQuickExport()
            )
            3 -> AnalyticsContent(
                state = analytics,
                hapticEnabled = hapticEnabled,
                onOpenSettings = { pagerScope.launch { pagerState.animateScrollToPage(com.emanuel5014.trainable.ui.components.NavBarPage.Settings) } },
                oneRepMaxesEntry = { modifier ->
                    IosOneRepMaxesEntry(modifier = modifier, onClick = { navController.navigate(OneRepMaxes) })
                }
            )
            com.emanuel5014.trainable.ui.components.NavBarPage.Settings ->
                if (com.emanuel5014.trainable.ui.components.rememberSettingsReady(pagerState)) IosSettingsTab(
                    navController, onOpenDashboard = { pagerScope.launch { pagerState.animateScrollToPage(0) } }
                )
        }
    }
    // "Save as routine": the offer after a quick workout and the sheets the tabs ask for
    com.emanuel5014.trainable.ui.screens.routines.RoutineFromWorkoutHost(
        state = routineFromWorkout,
        languageCode = com.emanuel5014.trainable.platform.IosAppLocale.language(),
        onOpenRoutine = { planId -> navController.navigate(RoutineDetail(planId)) }
    )
    }
}

/**
 * A widget's Start or Resume (IosWidgetLinks): the workout opens over the tabs, like the Android widget. What is open
 * now decides, not the widget, which can be a few minutes old: an open workout is resumed rather than a second one
 * started, a finished one is not reopened, and the workout already on screen stays as it is.
 */
@Composable
private fun IosWidgetLinkEffect(navController: NavHostController) {
    val link by com.emanuel5014.trainable.ui.widgets.IosWidgetLinks.pending.collectAsState()
    androidx.compose.runtime.LaunchedEffect(link) {
        val wanted = link ?: return@LaunchedEffect
        com.emanuel5014.trainable.ui.widgets.IosWidgetLinks.consume(wanted)
        val open = IosAppGraph.workouts.getUnfinishedSessionsWithPlanName().first().map { it.session }
        val target = when {
            wanted.sessionId != null -> open.firstOrNull { it.id == wanted.sessionId } ?: return@LaunchedEffect
            else -> open.firstOrNull { it.planId == wanted.planId } ?: open.firstOrNull()
        }
        val planId = target?.planId ?: wanted.planId
        val current = navController.currentBackStackEntry
        if (current?.destination?.hasRoute<WorkoutExecution>() == true) {
            val shown = current.toRoute<WorkoutExecution>()
            if (shown.planId == planId && (shown.sessionId == null || shown.sessionId == target?.id)) return@LaunchedEffect
        }
        navController.navigate(WorkoutExecution(planId = planId, sessionId = target?.id)) {
            popUpTo<MainTabs>()
        }
    }
}
