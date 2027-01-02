package com.emanuel5014.trainable.ui.screens.workout

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.emom_action_pause
import com.emanuel5014.trainable.sharedui.resources.start
import com.emanuel5014.trainable.ui.components.motion.rememberAnimatedShape
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.pressShrink
import com.emanuel5014.trainable.ui.redesign.redesignClick
import com.emanuel5014.trainable.ui.redesign.rememberRedesignPress
import com.emanuel5014.trainable.ui.screens.onboarding.rememberReduceMotion
import kotlin.math.ceil
import org.jetbrains.compose.resources.stringResource

enum class HubMode { Logging, Editing, EditingSet, Resting, MiniSet, Completed, Cardio, Emom }

/**
 * The round button in the middle of a timer's ring: starts it and pauses it. In Material it is a cookie that spins up
 * as the time starts, turns slowly while it runs and comes to rest; in Ritmo a disc that gives a beat.
 */
@Composable
fun TimerToggle(
    isRunning: Boolean, onToggle: () -> Unit, colors: RedesignColors, modifier: Modifier = Modifier, size: Dp = 80.dp
) {
    val label = stringResource(if (isRunning) Res.string.emom_action_pause else Res.string.start)
    val press = rememberRedesignPress()
    TimerDisc(
        isRunning, size, colors,
        modifier.pressShrink(press).redesignClick(press, Role.Button, onClickLabel = label, onClick = onToggle).semantics { contentDescription = label }
    ) { PlayPauseIcon(isRunning, size * 0.42f, colors.onAction) }
}

/** What a tap does now, play or pause: one turns into the other. */
@Composable
internal fun PlayPauseIcon(isRunning: Boolean, size: Dp, tint: Color) {
    val swap by animateFloatAsState(
        if (isRunning) 1f else 0f, if (rememberReduceMotion()) snap() else tween(RedesignMotion.BACK, easing = RedesignMotion.Open), label = "timerToggleIcon"
    )
    Box(contentAlignment = Alignment.Center) {
        ToggleIcon(Icons.Rounded.PlayArrow, size, tint) { 1f - swap }
        ToggleIcon(Icons.Rounded.Pause, size, tint) { swap }
    }
}

@Composable
private fun ToggleIcon(icon: ImageVector, size: Dp, tint: Color, seen: () -> Float) = Icon(
    icon, contentDescription = null, tint = tint,
    modifier = Modifier.size(size).graphicsLayer {
        val at = seen()
        alpha = at
        scaleX = 0.5f + 0.5f * at
        scaleY = scaleX
        rotationZ = (1f - at) * -90f
    }
)

private const val SPIN_MS = 1500
private const val TURN_MS = 15_000
/** Its last speed is the one the disc goes on turning at. */
private val SpinUp = CubicBezierEasing(0.4f, 0f, 0.2f, 0.96f)

/** The disc in the middle of a timer's ring, alive while [turning]. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun TimerDisc(turning: Boolean, size: Dp, colors: RedesignColors, modifier: Modifier = Modifier, body: Color = colors.action, content: @Composable () -> Unit) {
    val still = rememberReduceMotion()
    val turn = remember { Animatable(0f) }
    val beat = remember { Animatable(1f) }
    var was by remember { mutableStateOf(turning) }
    LaunchedEffect(turning, still) {
        val changed = was != turning
        was = turning
        if (still) {
            turn.snapTo(0f)
            beat.snapTo(1f)
        } else if (!colors.material) {
            if (changed) {
                beat.snapTo(0.84f)
                beat.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow))
            }
        } else if (turning) {
            turn.snapTo(turn.value % 360f)
            if (changed) turn.animateTo(turn.value + 720f, tween(SPIN_MS, easing = SpinUp))
            while (true) turn.animateTo(turn.value + 360f, tween(TURN_MS, easing = LinearEasing))
        } else turn.animateTo(ceil(turn.value / 360f) * 360f, tween(SPIN_MS, easing = FastOutSlowInEasing))
    }
    val morph = remember { Morph(MaterialShapes.Cookie4Sided, MaterialShapes.Cookie9Sided) }
    val shape = if (!colors.material) CircleShape else rememberAnimatedShape(
        morph, animateFloatAsState(if (turning) 1f else 0f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow), label = "timerDisc").value.coerceIn(0f, 1f)
    )
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxSize().graphicsLayer {
            rotationZ = turn.value
            scaleX = beat.value
            scaleY = beat.value
        }.background(body, shape))
        content()
    }
}
