package com.emanuel5014.trainable.ui.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.animation.EnterExitState
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.emanuel5014.trainable.ui.navigation.PageGrowth
import com.emanuel5014.trainable.ui.navigation.PageGrowth.GrowingPage
import com.emanuel5014.trainable.ui.screens.MainPagerScreen
import com.emanuel5014.trainable.ui.screens.compare.CompareSessionsScreen
import com.emanuel5014.trainable.ui.screens.history.EditWorkoutScreen
import com.emanuel5014.trainable.ui.screens.routines.RoutineDetailScreen
import com.emanuel5014.trainable.ui.screens.routines.ReportScreen
import com.emanuel5014.trainable.ui.screens.exercises.ExercisesScreen
import com.emanuel5014.trainable.ui.screens.settings.JournalTagsScreen
import com.emanuel5014.trainable.ui.screens.settings.HistoryImportScreen
import com.emanuel5014.trainable.ui.screens.settings.WorkoutSettingsScreen
import com.emanuel5014.trainable.ui.screens.settings.AiSettingsScreen
import com.emanuel5014.trainable.ui.screens.settings.ProfileSettingsScreen
import com.emanuel5014.trainable.ui.screens.settings.PersonalizationSettingsScreen
import com.emanuel5014.trainable.ui.screens.settings.NotificationSettingsScreen
import com.emanuel5014.trainable.ui.screens.settings.DonorsScreen
import com.emanuel5014.trainable.ui.screens.workout.WorkoutExecutionScreen
import com.emanuel5014.trainable.ui.screens.physicalcheck.PhysicalCheckScreen
import com.emanuel5014.trainable.ui.screens.physicalcheck.PhysicalCheckSettingsScreen
import com.emanuel5014.trainable.ui.screens.physicalcheck.PhysicalCheckCompareScreen

@Composable
fun MainNavGraph(
    navController: NavHostController,
    pagerState: PagerState,
    startDestination: Any = MainTabs,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier,
        // A routine opens out of its card (PageGrowth); every other page slides in
        enterTransition = { with(PageGrowth) { enter(fadeIn() + slideInHorizontally { it }) } },
        exitTransition = { with(PageGrowth) { exit(fadeOut() + slideOutHorizontally { -it }) } },
        popEnterTransition = { with(PageGrowth) { popEnter(fadeIn() + slideInHorizontally { -it }) } },
        popExitTransition = { with(PageGrowth) { popExit(fadeOut() + slideOutHorizontally { it }) } }
    ) {
        composable<MainTabs> {
            MainPagerScreen(
                navController = navController,
                pagerState = pagerState
            )
        }
        composable<ImportHistory> {
            HistoryImportScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable<OneRepMaxes> {
            com.emanuel5014.trainable.ui.screens.onerepmax.OneRepMaxScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable<Donors> {
            DonorsScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable<WorkoutSettings> {
            WorkoutSettingsScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToOneRepMaxes = { navController.navigate(OneRepMaxes) },
                onNavigateToJournalTags = { navController.navigate(JournalTags) }
            )
        }
        composable<JournalTags> {
            JournalTagsScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable<Exercises> {
            ExercisesScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable<AiSettings> {
            AiSettingsScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable<PersonalizationSettings> {
            PersonalizationSettingsScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable<ProfileSettings> {
            ProfileSettingsScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable<NotificationSettings> {
            NotificationSettingsScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable<WorkoutExecution> { entry ->
            GrowingPage(entry) {
                WorkoutExecutionScreen(
                    onNavigateBack = { navController.popOnce(entry) },
                    onNavigateToRoutine = { planId ->
                        navController.navigate(RoutineDetail(planId = planId))
                    }
                )
            }
        }
        composable<EditWorkoutSession> {
            EditWorkoutScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable<CompareSessions> { backStackEntry ->
            val route = backStackEntry.toRoute<CompareSessions>()
            CompareSessionsScreen(
                sessionId1 = route.sessionId1,
                sessionId2 = route.sessionId2,
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable<RoutineDetail> { backStackEntry ->
            GrowingPage(backStackEntry) {
                val detail = backStackEntry.toRoute<RoutineDetail>()
                RoutineDetailScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onStartWorkout = { planId, sessionId, week ->
                        navController.openWorkout(WorkoutExecution(planId = planId, sessionId = sessionId, programWeek = week))
                    }
                )
            }
        }
        composable<PhysicalCheck> {
            PhysicalCheckScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToSettings = { navController.navigate(PhysicalCheckSettings) },
                onNavigateToCompare = { id1, id2 ->
                    navController.navigate(PhysicalCheckCompare(id1 = id1, id2 = id2))
                }
            )
        }
        composable<PhysicalCheckSettings> {
            PhysicalCheckSettingsScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable<PhysicalCheckCompare> { backStackEntry ->
            val route = backStackEntry.toRoute<PhysicalCheckCompare>()
            PhysicalCheckCompareScreen(
                checkId1 = route.id1,
                checkId2 = route.id2,
                onNavigateBack = { navController.popBackStack() }
            )
        }
        // Slides without fading: a fade draws the page through an off-screen layer, and a WebView inside one crashes the app
        composable<Report>(
            enterTransition = { slideInHorizontally { it } },
            popExitTransition = { slideOutHorizontally { it } }
        ) {
            ReportScreen(
                // The web page comes once the slide is over, when the glass bar is gone too
                arrived = transition.currentState == EnterExitState.Visible,
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}

@Composable
fun PlaceholderScreen(name: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text = name)
    }
}
