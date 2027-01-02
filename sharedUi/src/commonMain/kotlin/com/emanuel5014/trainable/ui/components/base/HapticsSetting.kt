package com.emanuel5014.trainable.ui.components

import androidx.compose.runtime.Composable
import com.emanuel5014.trainable.ui.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** The user's haptic feedback switch, provided once at the root of the app; buttons vibrate only while it is on. */
val LocalHapticsSetting = staticCompositionLocalOf<Flow<Boolean>> { flowOf(true) }

/**
 * What a number wheel plays for each value that passes: a full tick on Android and a light tap on iOS. The ticks meant
 * for segments are fainter, and on iOS the same one for all of them.
 */
internal val WheelTick: HapticFeedbackType get() = HapticFeedbackType.GestureThresholdActivate

/** [onClick] with the vibration of the app's buttons before it, unless the user has turned that off. */
@Composable
internal fun withButtonHaptic(onClick: () -> Unit): () -> Unit {
    val haptic = LocalHapticFeedback.current
    val enabled by LocalHapticsSetting.current.collectAsState(initial = true)
    return {
        if (enabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        onClick()
    }
}
