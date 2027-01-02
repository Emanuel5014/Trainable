package com.emanuel5014.trainable.ui.redesign

import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

@Composable
internal actual fun rememberFold(): Fold? {
    val activity = LocalActivity.current
    val folds = remember(activity) {
        if (activity == null) flowOf(null)
        else WindowInfoTracker.getOrCreate(activity).windowLayoutInfo(activity).map { info ->
            // One that parts two screens does it when it is flat too
            info.displayFeatures.filterIsInstance<FoldingFeature>().firstOrNull { it.isSeparating || it.state == FoldingFeature.State.HALF_OPENED }?.let {
                val across = it.orientation == FoldingFeature.Orientation.HORIZONTAL
                if (across) Fold(true, it.bounds.top.toFloat(), it.bounds.bottom.toFloat()) else Fold(false, it.bounds.left.toFloat(), it.bounds.right.toFloat())
            }
        }.distinctUntilChanged()
    }
    val fold by folds.collectAsState(null)
    return fold
}
