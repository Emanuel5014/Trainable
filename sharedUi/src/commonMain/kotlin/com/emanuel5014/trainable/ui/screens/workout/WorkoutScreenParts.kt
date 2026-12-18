package com.emanuel5014.trainable.ui.screens.workout

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.emom_action_pause
import com.emanuel5014.trainable.sharedui.resources.start
import com.emanuel5014.trainable.ui.components.motion.WorkoutMotion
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
 * The round button in the middle of a timer's ring: starts it and pauses it. In Material it is a cookie that turns
 * while the time runs.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TimerToggle(isRunning: Boolean, onToggle: () -> Unit, colors: RedesignColors, modifier: Modifier = Modifier, size: Dp = 80.dp) {
    val label = stringResource(if (isRunning) Res.string.emom_action_pause else Res.string.start)
    val turns = colors.material && !rememberReduceMotion()
    val turn = remember { Animatable(0f) }
    LaunchedEffect(isRunning, turns) {
        if (!turns) turn.snapTo(0f)
        else if (isRunning) while (true) turn.animateTo(turn.value + 360f, tween(15_000, easing = LinearEasing))
        else turn.animateTo(ceil(turn.value / 360f) * 360f, tween(RedesignMotion.PAGE * 2, easing = RedesignMotion.Smooth))
    }
    val morph = remember { Morph(MaterialShapes.Cookie4Sided, MaterialShapes.Cookie9Sided) }
    val shape = if (!colors.material) CircleShape else rememberAnimatedShape(
        morph, animateFloatAsState(if (isRunning) 1f else 0f, WorkoutMotion.spatial(), label = "timerToggle").value.coerceIn(0f, 1f)
    )
    val press = rememberRedesignPress()
    Box(modifier.size(size).pressShrink(press).redesignClick(press, Role.Button, onClickLabel = label, onClick = onToggle), contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxSize().graphicsLayer { rotationZ = turn.value }.background(colors.action, shape))
        Crossfade(isRunning, animationSpec = tween(RedesignMotion.OPEN), label = "timerToggleIcon") { running ->
            Icon(
                if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = label, tint = colors.onAction,
                modifier = Modifier.size(size * 0.42f)
            )
        }
    }
}
