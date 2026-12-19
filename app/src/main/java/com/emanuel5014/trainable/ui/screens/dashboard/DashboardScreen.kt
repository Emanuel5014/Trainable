package com.emanuel5014.trainable.ui.screens.dashboard

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect

/** The Android Dashboard: the shared [DashboardContent] on the state of [DashboardViewModel]. */
@Composable
fun DashboardScreen(
    isActive: Boolean = true,
    onNavigateToRoutine: (planId: Int) -> Unit,
    onOpenRoutines: () -> Unit,
    onShareRoutine: (planId: Int) -> Unit,
    onNavigateToWorkout: (planId: Int?, sessionId: Int?) -> Unit,
    onNavigateToQuickWorkout: (cardio: Boolean, name: String?) -> Unit,
    onNavigateToPhysicalChecks: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onLogSet: (planId: Int, sessionId: Int, token: String) -> Unit,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val languageCode by viewModel.languageCode.collectAsState(initial = "en")
    // The app can stay in memory for days: "today" and the week must follow the calendar, not the launch
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refreshToday() }

    DashboardContent(
        uiState = uiState,
        actions = viewModel,
        isActive = isActive,
        languageCode = languageCode,
        onNavigateToRoutine = onNavigateToRoutine,
        onOpenRoutines = onOpenRoutines,
        onShareRoutine = onShareRoutine,
        onNavigateToWorkout = onNavigateToWorkout,
        onNavigateToQuickWorkout = onNavigateToQuickWorkout,
        // The section asks for the fingerprint itself (PhysicalCheckGate), once
        onNavigateToPhysicalChecks = onNavigateToPhysicalChecks,
        onNavigateToProfile = onNavigateToProfile,
        onLogSet = onLogSet
    )
}
