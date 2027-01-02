package com.emanuel5014.trainable.ui.redesign

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.WavyProgressIndicatorDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emanuel5014.trainable.ui.screens.onboarding.rememberReduceMotion

/**
 * How far a piece of work is, as a line across: Google's wave in Material, a plain rounded bar in Ritmo. [progress] null
 * when it is not known (the line runs back and forth). The wave travels while [moving] and still moves; on a screen that
 * stays open for long, such as the workout, pass false: a travelling wave draws the screen again on every frame.
 * [height] and [fill] are for Ritmo only: the wave keeps Material's own size.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ProgressLine(
    progress: (() -> Float)?,
    colors: RedesignColors,
    modifier: Modifier = Modifier,
    color: Color = colors.accent,
    moving: Boolean = true,
    height: Dp = 8.dp,
    fill: Brush = SolidColor(color)
) {
    val still = rememberReduceMotion()
    if (colors.material) {
        if (progress != null) LinearWavyProgressIndicator(
            progress = { progress().coerceIn(0f, 1f) }, modifier = modifier.fillMaxWidth(), color = color, trackColor = colors.track,
            amplitude = if (still) { _ -> 0f } else WavyProgressIndicatorDefaults.indicatorAmplitude,
            waveSpeed = if (moving && !still) WavyProgressIndicatorDefaults.LinearDeterminateWavelength else 0.dp
        )
        else LinearWavyProgressIndicator(modifier.fillMaxWidth(), color = color, trackColor = colors.track, amplitude = if (still) 0f else 1f)
    } else if (progress != null) Canvas(
        modifier.fillMaxWidth().height(height).semantics { progressBarRangeInfo = ProgressBarRangeInfo(progress().coerceIn(0f, 1f), 0f..1f) }
    ) {
        val radius = CornerRadius(size.height / 2)
        drawRoundRect(colors.track, cornerRadius = radius)
        val done = Size(size.width * progress().coerceIn(0f, 1f), size.height)
        if (done.width > 0f) drawRoundRect(fill, size = done, cornerRadius = radius)
    } else LinearProgressIndicator(modifier.fillMaxWidth(), color = color, trackColor = colors.track)
}
