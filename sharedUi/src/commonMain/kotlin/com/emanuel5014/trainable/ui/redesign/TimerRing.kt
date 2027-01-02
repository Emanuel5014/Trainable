package com.emanuel5014.trainable.ui.redesign

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import com.emanuel5014.trainable.ui.screens.onboarding.rememberReduceMotion

/** A slow breath from 0 to 1 and back while [active], for what asks for attention; null when it must stay still. */
@Composable
fun rememberBreath(active: Boolean = true): State<Float>? {
    if (!active || rememberReduceMotion()) return null
    return rememberInfiniteTransition(label = "breath").animateFloat(
        0f, 1f, infiniteRepeatable(tween(RedesignMotion.BREATH / 2, easing = LinearEasing), RepeatMode.Reverse), label = "breath"
    )
}

/**
 * The ring of a timer, [progress] of it full: a plain line in Ritmo, Google's wave in Material, which travels while
 * [moving]. A timer ticks once a second: the ring creeps from one tick to the next.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TimerRing(
    progress: Float,
    size: Dp,
    stroke: Dp,
    colors: RedesignColors,
    modifier: Modifier = Modifier,
    color: Color = colors.accent,
    moving: Boolean = true,
    content: @Composable () -> Unit = {}
) {
    val still = rememberReduceMotion()
    val shown by animateFloatAsState(
        progress.coerceIn(0f, 1f), if (still) snap() else tween(if (moving) 1000 else 300, easing = LinearEasing), label = "timerRing"
    )
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        if (colors.material) {
            val line = with(LocalDensity.current) { Stroke(stroke.toPx(), cap = StrokeCap.Round) }
            val wave = (size.value * 0.22f).coerceIn(10f, 32f).dp
            CircularWavyProgressIndicator(
                progress = { shown }, modifier = Modifier.size(size), color = color, trackColor = colors.track, stroke = line, trackStroke = line,
                gapSize = stroke * 0.7f, amplitude = { if (it <= 0.02f || it >= 0.98f) 0f else 1f }, wavelength = wave,
                waveSpeed = if (moving && !still) wave / 2 else 0.dp
            )
        } else Canvas(Modifier.size(size)) {
            val width = stroke.toPx()
            val inset = Offset(width / 2, width / 2)
            val arc = Size(this.size.width - width, this.size.height - width)
            drawArc(colors.track, 0f, 360f, useCenter = false, topLeft = inset, size = arc, style = Stroke(width))
            if (shown > 0.002f) drawArc(color, -90f, 360f * shown, useCenter = false, topLeft = inset, size = arc, style = Stroke(width, cap = StrokeCap.Round))
        }
        content()
    }
}
