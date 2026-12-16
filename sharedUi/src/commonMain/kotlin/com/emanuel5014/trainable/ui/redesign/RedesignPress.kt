package com.emanuel5014.trainable.ui.redesign

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import com.emanuel5014.trainable.data.model.AppStyle
import com.emanuel5014.trainable.ui.theme.LocalAppLook

/**
 * What the redesign's controls do under the finger. Ritmo shrinks them slightly and draws no ripple; Material keeps
 * its ripple. Put it after the clip: the ripple follows the shape.
 */
@Composable
fun Modifier.redesignPress(
    role: Role? = null,
    onClickLabel: String? = null,
    onLongClickLabel: String? = null,
    onLongClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    onClick: () -> Unit
): Modifier {
    val material = LocalAppLook.current.appStyle == AppStyle.Material
    val interaction = remember { MutableInteractionSource() }
    return pressShrink(interaction, enabled = !material && enabled).combinedClickable(
        interactionSource = interaction,
        indication = if (material) LocalIndication.current else null,
        enabled = enabled,
        role = role,
        onClickLabel = onClickLabel,
        onLongClickLabel = onLongClickLabel,
        onLongClick = onLongClick,
        onClick = onClick
    )
}

/** The slight shrink of what is pressed; to reach the surface too it goes before the background. */
@Composable
internal fun Modifier.pressShrink(interaction: MutableInteractionSource, enabled: Boolean): Modifier {
    if (!enabled) return this
    val pressed by interaction.collectIsPressedAsState()
    val scale = animateFloatAsState(if (pressed) 0.97f else 1f, tween(RedesignMotion.OPEN, easing = RedesignMotion.Smooth), label = "press")
    return graphicsLayer { scaleX = scale.value; scaleY = scale.value }
}
