package com.emanuel5014.trainable.ui.redesign

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.util.lerp
import com.emanuel5014.trainable.ui.screens.onboarding.rememberReduceMotion

/**
 * How the floating buttons of a page come in with it, as the one of the bar comes back on a section: each grows from a
 * small circle, and the one with words [opens][opened] on them once its circle is there.
 */
@Stable
class ButtonsEntrance internal constructor(there: Boolean) {
    private val time = Animatable(if (there) END else 0f)

    /** The circle is all there: its words can come out of it. */
    val opened: Boolean by derivedStateOf { time.value >= WAIT + CIRCLE * 0.6f }

    internal fun presence(after: Int): Float = RedesignMotion.Enter.transform(PivotMath.part(time.value, WAIT + after, CIRCLE))

    internal suspend fun play() {
        time.snapTo(0f)
        time.animateTo(END, tween(END.toInt(), easing = LinearEasing))
    }

    private companion object {
        /** The page slides in first. */
        const val WAIT = 160f
        const val CIRCLE = 320f
        const val END = 700f
    }
}

/** Plays once, the first time the buttons are [there]: not again when the page is come back to. */
@Composable
fun rememberButtonsEntrance(there: Boolean): ButtonsEntrance {
    val still = rememberReduceMotion()
    var played by rememberSaveable { mutableStateOf(false) }
    val entrance = remember { ButtonsEntrance(played || still) }
    LaunchedEffect(there) {
        if (!there || played) return@LaunchedEffect
        if (!still) entrance.play()
        played = true
    }
    return entrance
}

/** A button of the page that comes in with [entrance], [after] so many ms from the first one. */
fun Modifier.arrives(entrance: ButtonsEntrance, after: Int = 0): Modifier = graphicsLayer {
    val there = entrance.presence(after)
    alpha = (there * 2.5f).coerceAtMost(1f)
    scaleX = lerp(0.4f, 1f, there)
    scaleY = scaleX
    // From the middle of the circle it starts as, at the end of the button: the words open away from there
    if (size.width > size.height) transformOrigin = TransformOrigin(1f - size.height / 2f / size.width, 0.5f)
}
