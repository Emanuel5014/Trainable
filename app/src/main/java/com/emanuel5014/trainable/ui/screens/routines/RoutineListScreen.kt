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
    /** The same from the routine beside the list, with the week of it to train (null = its current one). */
    onStartWeek: (planId: Int, sessionId: Int?, week: Int?) -> Unit,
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
        isVisible = isVisible,
        detail = { planId, pane -> RoutineDetailPane(planId, pane, onStartWeek) }
    )
}

/** Exports routines to a file and hands it to Android's share sheet. */
fun RoutinesViewModel.sharePlans(context: Context): SharePlans = { ids, includeImages, includeMaximums, fileName ->
    ShareUtils.shareWorkoutPlans(context, exportPlans(ids, includeImages, includeMaximums), fileName)
}
