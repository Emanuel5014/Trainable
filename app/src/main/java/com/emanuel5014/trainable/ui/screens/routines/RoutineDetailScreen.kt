package com.emanuel5014.trainable.ui.screens.routines

import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.MutableCreationExtras
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.VIEW_MODEL_STORE_OWNER_KEY
import androidx.lifecycle.HasDefaultViewModelProviderFactory
import androidx.lifecycle.DEFAULT_ARGS_KEY
import androidx.core.os.bundleOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel

/** The shared routine screen (RoutineDetailContent) with Android's ViewModel, language and AI scan. */
@Composable
fun RoutineDetailScreen(
    onNavigateBack: () -> Unit,
    /** Routine, workout to resume, week of a multi-week routine to train (null = its current week). */
    onStartWorkout: (Int, Int?, Int?) -> Unit,
    /** Beside the list of the routines, on a wide window. */
    pane: RoutinePane? = null,
    viewModel: RoutineDetailViewModel = hiltViewModel()
) {
    val languageCode by viewModel.languageCode.collectAsState()
    RoutineDetailContent(
        state = viewModel.state,
        languageCode = languageCode,
        scan = rememberAndroidRoutineScanUi(viewModel),
        onNavigateBack = onNavigateBack,
        onStartWorkout = onStartWorkout,
        pane = pane
    )
}

/** The routine [planId] beside the list: the same screen, with a ViewModel that lives as long as it is there. */
@Composable
fun RoutineDetailPane(planId: Int, pane: RoutinePane, onStartWorkout: (Int, Int?, Int?) -> Unit) {
    val page = checkNotNull(LocalViewModelStoreOwner.current)
    val owner = remember(page, planId) { PaneOwner(page as HasDefaultViewModelProviderFactory, planId) }
    DisposableEffect(owner) { onDispose { owner.viewModelStore.clear() } }
    RoutineDetailScreen(
        onNavigateBack = {}, onStartWorkout = onStartWorkout, pane = pane,
        // Named after the routine: what the page saves of one is never read back for another
        viewModel = hiltViewModel(owner, key = "routine-pane-$planId")
    )
}

/** Gives the ViewModel of a routine its id, as the route of the page does ([RoutineDetailViewModel] reads it from there). */
private class PaneOwner(page: HasDefaultViewModelProviderFactory, planId: Int) : ViewModelStoreOwner, HasDefaultViewModelProviderFactory {
    override val viewModelStore = ViewModelStore()
    override val defaultViewModelProviderFactory = page.defaultViewModelProviderFactory
    override val defaultViewModelCreationExtras: CreationExtras = MutableCreationExtras(page.defaultViewModelCreationExtras).also {
        it[VIEW_MODEL_STORE_OWNER_KEY] = this
        it[DEFAULT_ARGS_KEY] = bundleOf("planId" to planId)
    }
}
