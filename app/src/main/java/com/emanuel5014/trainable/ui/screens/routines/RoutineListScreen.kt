package com.emanuel5014.trainable.ui.screens.routines

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.emanuel5014.trainable.util.ShareUtils

/** The shared routines list (RoutineListContent) with Android's ViewModel and share sheet. */
@Composable
fun RoutineListScreen(
    onNavigateToDetail: (Int) -> Unit,
    onStartWorkout: (planId: Int, sessionId: Int?) -> Unit,
    onGenerateReport: (List<Int>) -> Unit = {},
    onOpenHistory: () -> Unit = {},
    isVisible: Boolean = true,
    viewModel: RoutinesViewModel = hiltViewModel()
) {
    val languageCode by viewModel.languageCode.collectAsState(initial = "en")
    val context = LocalContext.current
    RoutineListContent(
        state = viewModel.state,
        languageCode = languageCode,
        sharePlans = viewModel.sharePlans(context),
        onNavigateToDetail = onNavigateToDetail,
        onStartWorkout = onStartWorkout,
        onGenerateReport = onGenerateReport,
        onOpenHistory = onOpenHistory,
        isVisible = isVisible
    )
}

/** Exports routines to a file and hands it to Android's share sheet. */
fun RoutinesViewModel.sharePlans(context: Context): SharePlans = { ids, includeImages, includeMaximums, fileName ->
    ShareUtils.shareWorkoutPlans(context, exportPlans(ids, includeImages, includeMaximums), fileName)
}
