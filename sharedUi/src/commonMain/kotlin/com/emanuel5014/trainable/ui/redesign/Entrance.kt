package com.emanuel5014.trainable.ui.redesign

import androidx.compose.ui.geometry.center
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.util.lerp
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import com.emanuel5014.trainable.ui.components.motion.toComposePath
import com.emanuel5014.trainable.ui.screens.onboarding.rememberReduceMotion

/**
 * [target] as a bar or an arc reaches it: from nothing the first time it is shown, from where it was when it changes.
 * Scrolled away and back, it is already there.
 */
@Composable
internal fun animatedAmount(target: Float, material: Boolean, delay: Int = 0): State<Float> {
    val still = rememberReduceMotion()
    var shown by rememberSaveable { mutableStateOf(false) }
    val amount = remember { Animatable(if (shown || still) target else 0f) }
    LaunchedEffect(target, still) {
        val wait = if (shown) 0 else delay
        shown = true
        if (still) amount.snapTo(target)
        else amount.animateTo(target, tween(RedesignMotion.PAGE, wait, RedesignMotion.spatial(material)))
    }
    return amount.asState()
}

/** 0 to 1 the first time something is on screen, at 1 from then on. */
@Composable
private fun entrance(spec: () -> FiniteAnimationSpec<Float>): Animatable<Float, AnimationVector1D> {
    val still = rememberReduceMotion()
    var shown by rememberSaveable { mutableStateOf(false) }
    val part = remember { Animatable(if (shown || still) 1f else 0f) }
    LaunchedEffect(Unit) {
        shown = true
        if (part.value < 1f) part.animateTo(1f, spec())
    }
    return part
}

/** A widget that comes onto the page: it grows into its place. */
internal fun Modifier.growsIn(material: Boolean): Modifier = composed {
    val part = entrance { tween(RedesignMotion.PAGE, easing = RedesignMotion.spatial(material)) }
    graphicsLayer {
        if (part.value == 1f) return@graphicsLayer
        alpha = part.value.coerceIn(0f, 1f)
        scaleX = lerp(0.88f, 1f, part.value)
        scaleY = scaleX
    }
}

/** A circle that turns into one of Material's own shapes as it comes onto the page. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
internal fun Modifier.turnsInto(polygon: RoundedPolygon): Modifier = composed {
    val part = entrance { tween(RedesignMotion.PAGE, easing = RedesignMotion.bouncy(true)) }
    val morph = remember(polygon) { Morph(MaterialShapes.Circle, polygon) }
    val shape = remember(morph, part.value) {
        object : Shape {
            override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
                Outline.Generic(morph.toComposePath(part.value).apply {
                    transform(Matrix().apply { scale(size.width, size.height) })
                    translate(size.center - getBounds().center)
                })
        }
    }
    graphicsLayer {
        scaleX = lerp(0.72f, 1f, part.value)
        scaleY = scaleX
        rotationZ = -36f * (1f - part.value)
    }.clip(shape)
}
