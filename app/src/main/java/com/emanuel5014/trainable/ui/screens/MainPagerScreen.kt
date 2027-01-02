package com.emanuel5014.trainable.ui.screens

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.emanuel5014.trainable.R
import com.emanuel5014.trainable.ui.navigation.RoutineDetail
import com.emanuel5014.trainable.ui.navigation.WorkoutSettings
import com.emanuel5014.trainable.ui.navigation.Exercises
import com.emanuel5014.trainable.ui.navigation.AiSettings
import com.emanuel5014.trainable.ui.navigation.PersonalizationSettings
import com.emanuel5014.trainable.ui.navigation.NotificationSettings
import com.emanuel5014.trainable.ui.navigation.Donors
import com.emanuel5014.trainable.ui.navigation.ImportHistory
import com.emanuel5014.trainable.ui.components.NavBarPage
import com.emanuel5014.trainable.ui.redesign.SectionPager
import com.emanuel5014.trainable.ui.components.rememberSettingsReady
import com.emanuel5014.trainable.ui.screens.settings.SettingsScreen
import com.emanuel5014.trainable.ui.navigation.WorkoutExecution
import com.emanuel5014.trainable.ui.navigation.openWorkout
import com.emanuel5014.trainable.ui.navigation.PhysicalCheck
import com.emanuel5014.trainable.ui.navigation.ProfileSettings
import com.emanuel5014.trainable.ui.navigation.Report
import com.emanuel5014.trainable.ui.screens.analytics.AnalyticsScreen
import com.emanuel5014.trainable.ui.screens.dashboard.DashboardScreen
import com.emanuel5014.trainable.ui.screens.history.HistoryScreen
import com.emanuel5014.trainable.ui.screens.routines.RoutineFromWorkoutHost
import com.emanuel5014.trainable.ui.screens.routines.RoutineFromWorkoutViewModel
import com.emanuel5014.trainable.ui.screens.routines.RoutineListScreen
import com.emanuel5014.trainable.ui.screens.routines.sharePlans
import com.emanuel5014.trainable.ui.screens.routines.RoutinesViewModel
import kotlinx.coroutines.launch

@Composable
fun MainPagerScreen(
    navController: NavHostController,
    pagerState: PagerState
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val backPressTime = remember { mutableStateOf(0L) }
    val backPressMessage = stringResource(R.string.press_back_again)

    BackHandler {
        if (pagerState.currentPage != 0) {
            scope.launch { pagerState.animateScrollToPage(0) }
        } else {
            val currentTime = System.currentTimeMillis()
            if (currentTime - backPressTime.value < 2000L) {
                (context as? Activity)?.finishAffinity()
            } else {
                backPressTime.value = currentTime
                Toast.makeText(context, backPressMessage, Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    val routineFromWorkout: RoutineFromWorkoutViewModel = hiltViewModel()
    // The one the Routines tab uses: it asks about photos and maximums when a routine is shared from the Dashboard
    val routinesViewModel: RoutinesViewModel = hiltViewModel()
    val routineLanguage by routineFromWorkout.languageCode.collectAsState()

    Box(modifier = Modifier.fillMaxSize()) {
    SectionPager(pagerState) { page ->
        when (page) {
            0 -> DashboardScreen(
                isActive = pagerState.currentPage == 0,
                onNavigateToRoutine = { planId -> navController.navigate(RoutineDetail(planId)) },
                onShareRoutine = { planId -> routinesViewModel.state.sharePlans(listOf(planId), routinesViewModel.sharePlans(context)) },
                onOpenRoutines = { scope.launch { pagerState.animateScrollToPage(NavBarPage.Routines) } },
                onNavigateToWorkout = { planId, sessionId ->
                    navController.openWorkout(WorkoutExecution(planId = planId, sessionId = sessionId))
                },
                onNavigateToQuickWorkout = { cardio, name ->
                    navController.openWorkout(WorkoutExecution(quickStart = true, workoutName = name, cardio = cardio))
                },
                onNavigateToPhysicalChecks = { navController.navigate(PhysicalCheck) },
                onNavigateToProfile = { navController.navigate(ProfileSettings) },
                onLogSet = { planId, sessionId, token ->
                    navController.openWorkout(WorkoutExecution(planId = planId, sessionId = sessionId, logSet = token))
                }
            )
            1 -> RoutineListScreen(
                isVisible = pagerState.currentPage == 1,
                onNavigateToDetail = { planId ->
                    navController.navigate(RoutineDetail(planId))
                },
                onStartWorkout = { planId, sessionId -> navController.openWorkout(WorkoutExecution(planId = planId, sessionId = sessionId)) },
                onStartWeek = { planId, sessionId, week ->
                    navController.openWorkout(WorkoutExecution(planId = planId, sessionId = sessionId, programWeek = week))
                },
                onGenerateReport = { planIds ->
                    navController.navigate(Report(planIds.joinToString(",")))
                },
                onOpenHistory = { scope.launch { pagerState.animateScrollToPage(NavBarPage.History) } }
            )
            2 -> HistoryScreen(
                navController = navController,
                isVisible = pagerState.currentPage == 2,
                onOpenAnalytics = { scope.launch { pagerState.animateScrollToPage(NavBarPage.Analytics) } }
            )
            3 -> AnalyticsScreen(
                onNavigateToOneRepMaxes = { navController.navigate(com.emanuel5014.trainable.ui.navigation.OneRepMaxes) },
                onOpenSettings = { scope.launch { pagerState.animateScrollToPage(NavBarPage.Settings) } }
            )
            NavBarPage.Settings -> if (rememberSettingsReady(pagerState)) SettingsScreen(
                onNavigateToWorkoutSettings = { navController.navigate(WorkoutSettings) },
                onNavigateToExercises = { navController.navigate(Exercises) },
                onNavigateToAiSettings = { navController.navigate(AiSettings) },
                onNavigateToPersonalizationSettings = { navController.navigate(PersonalizationSettings) },
                onNavigateToProfile = { navController.navigate(ProfileSettings) },
                onNavigateToNotificationSettings = { navController.navigate(NotificationSettings) },
                onNavigateToDonors = { navController.navigate(Donors) },
                onNavigateToImportHistory = { navController.navigate(ImportHistory) },
                onOpenDashboard = { scope.launch { pagerState.animateScrollToPage(0) } }
            )
        }
    }
    // "Save as routine": the offer after a quick workout and the sheets the tabs ask for
    RoutineFromWorkoutHost(
        state = routineFromWorkout.state,
        languageCode = routineLanguage,
        onOpenRoutine = { planId -> navController.navigate(RoutineDetail(planId)) }
    )
    }
}
