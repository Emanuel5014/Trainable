package com.emanuel5014.trainable.ui.screens.workout

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp

@Composable expect fun workoutWindowWidthDp(): Int
@Composable expect fun workoutMediaThumbSize(): Dp

/** How the workout takes the room of its window. */
object WorkoutLayout {
    private const val TIGHT_HEIGHT_DP = 720f
    private const val TIGHT_SHAPE = 0.62f
    private const val LOW_HEIGHT_DP = 500f

    /**
     * Whether the window is low for how wide it is, as the closed iPhone Duo (466 × 678): the open panel and the whole
     * header would leave no room for the sets, so both start small. A small phone, narrower, keeps them open.
     */
    fun isTight(widthDp: Float, heightDp: Float): Boolean =
        heightDp > 0f && heightDp < TIGHT_HEIGHT_DP && widthDp / heightDp >= TIGHT_SHAPE

    /** Whether not even the sets in a column of their own have room under the whole header: a phone on its side. */
    fun isLow(heightDp: Float): Boolean = heightDp > 0f && heightDp < LOW_HEIGHT_DP
}

@Composable
internal fun isTightWindow(): Boolean {
    val window = LocalWindowInfo.current.containerSize
    return with(LocalDensity.current) { WorkoutLayout.isTight(window.width.toDp().value, window.height.toDp().value) }
}

@Composable
internal fun isLowWindow(): Boolean = WorkoutLayout.isLow(with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp().value })
