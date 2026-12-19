package com.emanuel5014.trainable.ui.screens.dashboard

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.emanuel5014.trainable.util.WeightUnitConverter
import kotlin.time.Clock
import kotlinx.coroutines.delay

private fun nowMillis(): Long = Clock.System.now().toEpochMilliseconds()

/**
 * The clock of a workout in progress: every second while something counts and it is on screen, every half
 * minute otherwise (the elapsed minutes), never while off screen.
 */
@Composable
internal fun rememberLiveNow(isActive: Boolean, counting: Boolean): Long {
    var now by remember { mutableLongStateOf(nowMillis()) }
    LaunchedEffect(isActive, counting) {
        now = nowMillis()
        while (isActive) {
            val step = if (counting) 1000L - now % 1000L else 30_000L
            delay(step)
            now = nowMillis()
        }
    }
    return now
}

/** "50 kg × 8", or the whole value of a timed or cardio set. */
fun LiveNextSet.loadText(): String = text ?: run {
    val weightText = WeightUnitConverter.formatWithUnit(WeightUnitConverter.convertDisplay(weight, weightUnit), weightUnit)
    "$weightText × ${repsLabel ?: reps}"
}
