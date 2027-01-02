package com.emanuel5014.trainable.ui.screens.onboarding

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.Morph
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.back
import com.emanuel5014.trainable.sharedui.resources.continue_text
import com.emanuel5014.trainable.sharedui.resources.onboarding_start_training
import com.emanuel5014.trainable.ui.components.motion.rememberAnimatedShape
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.TopCircleButton
import com.emanuel5014.trainable.ui.redesign.redesignButton
import com.emanuel5014.trainable.ui.redesign.themedControl
import org.jetbrains.compose.resources.stringResource

/** The way back and how far the setup is, over every step except Welcome. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun OnboardingTopRow(progress: Float, colors: RedesignColors, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val reduceMotion = rememberReduceMotion()
    val shown by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = if (reduceMotion) tween(0) else MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "onboardingProgress"
    )
    Row(
        modifier = modifier.fillMaxWidth().height(Redesign.TopBarHeight),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        TopCircleButton(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(Res.string.back), colors, onClick = onBack)
        LinearWavyProgressIndicator(
            progress = { shown },
            modifier = Modifier.weight(1f),
            color = colors.action,
            trackColor = colors.track,
            amplitude = { if (reduceMotion) 0f else 1f }
        )
    }
}

/**
 * The number of a step. Material: one of Google's shapes ([heroShapeFor]), which morphs from the previous step's as the step
 * comes in ([active]); Ritmo: a circle in the theme's colour. On the last step it fills and draws a check.
 */
@Composable
internal fun OnboardingHeroShape(stepIndex: Int, active: Boolean, done: Boolean, colors: RedesignColors) {
    val reduceMotion = rememberReduceMotion()
    val progress = remember { Animatable(1f) }
    val spec = MaterialTheme.motionScheme.slowSpatialSpec<Float>()
    LaunchedEffect(active) {
        if (active && !reduceMotion && stepIndex > 0) {
            progress.snapTo(0f)
            progress.animateTo(1f, spec)
        } else {
            progress.snapTo(1f)
        }
    }
    val morph = remember(stepIndex) { Morph(heroShapeFor(stepIndex - 1), heroShapeFor(stepIndex)) }
    val shape = if (colors.material) rememberAnimatedShape(morph, progress.value) else CircleShape
    val full = done || !colors.material
    val ink = if (full) colors.onAction else colors.onPick
    Box(
        modifier = Modifier.size(56.dp).clip(shape).background(if (full) colors.action else colors.pick),
        contentAlignment = Alignment.Center
    ) {
        if (done) DrawnCheck(animate = active && !reduceMotion, ink)
        else Text(stepIndex.toString(), fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.Medium, color = ink)
    }
}

/** The check of the Ready step, drawn stroke by stroke in about 600 ms. */
@Composable
private fun DrawnCheck(animate: Boolean, color: Color) {
    val drawn = remember { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(animate) { if (animate) { drawn.snapTo(0f); drawn.animateTo(1f, tween(600, delayMillis = 200)) } else drawn.snapTo(1f) }
    Canvas(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        val path = Path().apply {
            moveTo(size.width * 0.12f, size.height * 0.52f)
            lineTo(size.width * 0.40f, size.height * 0.78f)
            lineTo(size.width * 0.88f, size.height * 0.24f)
        }
        val measure = PathMeasure().apply { setPath(path, false) }
        val part = Path()
        measure.getSegment(0f, measure.length * drawn.value, part, true)
        drawPath(part, color, style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round))
    }
}

/** A button that floats at the bottom of the setup: the [main] one in the theme's colour, the other with only its line. */
@Composable
internal fun SetupButton(
    label: String,
    colors: RedesignColors,
    modifier: Modifier = Modifier,
    main: Boolean = true,
    enabled: Boolean = true,
    leading: ImageVector? = null,
    trailing: ImageVector? = null,
    onClick: () -> Unit
) {
    val control = colors.themedControl()
    val quiet = if (colors.material) colors.on else control.ink
    val ink = if (main) colors.onAction else quiet
    Row(
        modifier = modifier
            .redesignButton(
                CircleShape, if (main) colors.action else if (colors.material) Color.Transparent else control.body,
                border = if (main) null else BorderStroke(1.dp, if (colors.material) MaterialTheme.colorScheme.outline else control.line),
                enabled = enabled, onClick = onClick
            )
            .heightIn(min = 56.dp)
            .padding(horizontal = 22.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leading != null) Icon(leading, contentDescription = null, tint = ink, modifier = Modifier.size(20.dp))
        Text(
            label, fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight(650), color = ink, textAlign = TextAlign.Center,
            maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false)
        )
        if (trailing != null) Icon(trailing, contentDescription = null, tint = ink, modifier = Modifier.size(20.dp))
    }
}

/** "Continue" with an arrow, or "Start training" on the last step. */
@Composable
internal fun OnboardingNextButton(isLast: Boolean, enabled: Boolean, colors: RedesignColors, onClick: () -> Unit, modifier: Modifier = Modifier) = SetupButton(
    stringResource(if (isLast) Res.string.onboarding_start_training else Res.string.continue_text), colors, modifier, enabled = enabled,
    leading = if (isLast) Icons.Rounded.Bolt else null, trailing = if (isLast) null else Icons.AutoMirrored.Rounded.ArrowForward, onClick = onClick
)
