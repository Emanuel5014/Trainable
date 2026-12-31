package com.emanuel5014.trainable.ui.screens.workout

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.workout_progress_description
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.rememberBreath
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import org.jetbrains.compose.resources.stringResource

/** Height of the strip, the same in both styles: room for the wave and for the capsule of the exercise on screen. */
private val StripHeight = 20.dp
private val BarHeight = 4.dp

/** Past this many sets the exercise on screen is one bar: cells would be too thin to count. */
private const val MostCells = 8

/**
 * How far along the workout is: one bar per exercise, full once done, or as full as its sets. The one on screen is
 * wider: in Ritmo a capsule with a cell for each of its sets ([currentSets]), in Material a wave up to the sets done.
 * On the right, the exercises done out of all. With [onSelect], a tap on a bar goes to that exercise: the whole height
 * of the strip and its side margins take the tap, since a bar alone is too thin for a finger.
 */
@Composable
fun ExerciseProgressStrip(
    /** From [ExerciseProgress.fractions]. */
    fractions: List<Float>,
    currentIndex: Int,
    completedCount: Int,
    modifier: Modifier = Modifier,
    hapticEnabled: Boolean = true,
    currentSets: List<Boolean> = emptyList(),
    onSelect: ((Int) -> Unit)? = null
) {
    if (fractions.isEmpty()) return
    val colors = rememberRedesignColors()
    val description = stringResource(Res.string.workout_progress_description, currentIndex + 1, fractions.size, completedCount)
    val haptic = LocalHapticFeedback.current
    val count = fractions.size
    val strip = remember { mutableStateOf<LayoutCoordinates?>(null) }
    val segments = remember { mutableStateOf<LayoutCoordinates?>(null) }
    // Where each segment sits: they differ in width, so a tap is matched against them one by one
    val segmentCoordinates = remember(count) { arrayOfNulls<LayoutCoordinates>(count) }
    val gap = if (count > 12) 2.dp else 6.dp
    // The tap handler lives across recompositions: it reads the newest values through these
    val shownIndex by rememberUpdatedState(currentIndex)
    val select by rememberUpdatedState(onSelect)
    val haptics by rememberUpdatedState(hapticEnabled)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onSelect == null) Modifier else Modifier
                    .onGloballyPositioned { strip.value = it }
                    .pointerInput(count) {
                        detectTapGestures { tap ->
                            val from = strip.value?.takeIf { it.isAttached } ?: return@detectTapGestures
                            val box = segments.value?.takeIf { it.isAttached } ?: return@detectTapGestures
                            val x = box.localPositionOf(from, tap).x
                            // The count on the right is not a segment
                            if (x > box.size.width + gap.toPx() * 2) return@detectTapGestures
                            val starts = FloatArray(count)
                            val ends = FloatArray(count)
                            for (i in 0 until count) {
                                val segment = segmentCoordinates[i]?.takeIf { it.isAttached } ?: return@detectTapGestures
                                starts[i] = box.localPositionOf(segment, Offset.Zero).x
                                ends[i] = starts[i] + segment.size.width
                            }
                            val index = ExerciseProgress.segmentAt(x, starts, ends)
                            val go = select ?: return@detectTapGestures
                            if (index >= 0 && index != shownIndex) {
                                if (haptics) haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                go(index)
                            }
                        }
                    }
            )
            .padding(horizontal = Redesign.Margin, vertical = 6.dp)
            .semantics(mergeDescendants = true) { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.weight(1f).height(StripHeight).onGloballyPositioned { segments.value = it },
            horizontalArrangement = Arrangement.spacedBy(gap),
            verticalAlignment = Alignment.CenterVertically
        ) {
            fractions.forEachIndexed { index, fraction ->
                val current = index == currentIndex
                val share by animateFloatAsState(if (current) 2.6f else 1f, stripMotion(colors), label = "stripShare")
                Box(
                    Modifier.weight(share.coerceAtLeast(0.2f)).fillMaxHeight().onGloballyPositioned { segmentCoordinates[index] = it },
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        current && !colors.material -> CurrentCells(fraction, currentSets, colors)
                        current && fraction < 1f -> CurrentWave(fraction, colors)
                        else -> PlainBar(fraction, if (current) 6.dp else BarHeight, colors)
                    }
                }
            }
        }
        Row(Modifier.clearAndSetSemantics {}) {
            Text("$completedCount", fontSize = 17.sp, lineHeight = 20.sp, fontWeight = FontWeight.ExtraBold, color = colors.on, modifier = Modifier.alignByBaseline())
            Text("/${fractions.size}", fontSize = 13.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.onVariant, modifier = Modifier.alignByBaseline())
        }
    }
}

private fun stripMotion(colors: RedesignColors) = tween<Float>(RedesignMotion.PAGE, easing = RedesignMotion.spatial(colors.material))

/** A thin bar, [fraction] of it full. */
@Composable
internal fun PlainBar(fraction: Float, height: Dp, colors: RedesignColors) {
    val shown = animateFloatAsState(fraction, stripMotion(colors), label = "stripFill")
    Box(
        Modifier.fillMaxWidth().height(height).clip(CircleShape).background(colors.track)
            .drawBehind { drawRect(colors.accent, size = Size(size.width * shown.value.coerceIn(0f, 1f), size.height)) }
    )
}

/**
 * The exercise on screen in Ritmo: a capsule with a cell for each set. The cell of the set to do breathes, in a layer of its
 * own so that breathing draws nothing again; the outline stands still.
 */
@Composable
private fun CurrentCells(fraction: Float, sets: List<Boolean>, colors: RedesignColors) = Row(
    modifier = Modifier.fillMaxWidth().height(16.dp).border(1.dp, colors.accent.copy(alpha = 0.7f), CircleShape).padding(4.dp),
    horizontalArrangement = Arrangement.spacedBy(3.dp)
) {
    if (sets.isEmpty() || sets.size > MostCells) PlainBar(fraction, 8.dp, colors)
    else {
        val next = sets.indexOfFirst { !it }
        val resumed by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsState()
        val breath = rememberBreath(next >= 0 && resumed.isAtLeast(Lifecycle.State.STARTED))
        sets.forEachIndexed { index, done ->
            val fill by animateColorAsState(if (done) colors.accent else colors.track, tween(RedesignMotion.PAGE), label = "stripCell")
            Box(Modifier.weight(1f).fillMaxHeight().background(fill, CircleShape)) {
                if (index == next) Box(
                    Modifier.matchParentSize().graphicsLayer { alpha = breath?.let { 0.15f + 0.75f * it.value } ?: 0.5f }
                        .background(colors.accent, CircleShape)
                )
            }
        }
    }
}

/** The exercise on screen in Material: a wave up to the sets done. It stands still: one that travels would draw the screen again on every frame. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CurrentWave(fraction: Float, colors: RedesignColors) {
    val shown = animateFloatAsState(fraction, stripMotion(colors), label = "stripFill")
    val stroke = with(LocalDensity.current) { Stroke(width = BarHeight.toPx(), cap = StrokeCap.Round) }
    LinearWavyProgressIndicator(
        progress = { shown.value.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().height(10.dp), color = colors.accent, trackColor = colors.track,
        stroke = stroke, trackStroke = stroke, amplitude = { 1f }, wavelength = 16.dp, waveSpeed = 0.dp
    )
}
