package com.emanuel5014.trainable.ui.redesign

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.ui.components.withButtonHaptic
import com.emanuel5014.trainable.ui.glass.GlassSource
import com.emanuel5014.trainable.ui.glass.actionGlass
import com.emanuel5014.trainable.ui.screens.onboarding.rememberReduceMotion
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import kotlin.math.roundToInt

private val ButtonHeight = 56.dp
private val IconSide = 24.dp

/** From the button's edge to its icon: the same as a circle and with its words, so the icon never moves inside it. */
private val IconInset = (ButtonHeight - IconSide) / 2
private val IconGap = 10.dp
private val WordsEnd = 22.dp
private const val OpenMillis = 420

/** The corner of the floating buttons of a page: round in Ritmo, Google's in Material. */
fun RedesignColors.pageButtonCorner(): Dp = if (material) 20.dp else ButtonHeight / 2

/**
 * The main button floating over a page. [expanded] it is as wide as its words, otherwise a circle with its icon: only
 * its width moves, uncovering words that stay still. Material's own button changes its margins at once, and jumps.
 */
@Composable
fun PageButton(
    icon: ImageVector,
    label: String,
    expanded: Boolean,
    colors: RedesignColors,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    glass: GlassSource? = null,
    corner: Dp = colors.pageButtonCorner()
) {
    val press = rememberRedesignPress()
    val density = LocalDensity.current
    val style = LocalTextStyle.current.merge(TextStyle(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.sp))
    val measurer = rememberTextMeasurer()
    val wide = remember(label, style, density) {
        with(density) { (IconInset + IconSide + IconGap + WordsEnd).toPx() } + measurer.measure(label, style, maxLines = 1, softWrap = false).size.width
    }
    val circle = with(density) { ButtonHeight.toPx() }
    val width = animateFloatAsState(
        if (expanded) wide else circle, if (rememberReduceMotion()) snap() else tween(OpenMillis, easing = RedesignMotion.Smooth), label = "pageButton"
    )
    val shape = press.deform(RoundedCornerShape(corner))
    Box(
        modifier
            .pressShrink(press)
            .layout { measurable, _ ->
                val placeable = measurable.measure(Constraints.fixed(width.value.roundToInt(), ButtonHeight.roundToPx()))
                layout(placeable.width, placeable.height) { placeable.place(0, 0) }
            }
            .then(if (glass == null) Modifier.shadow(6.dp, shape).background(colors.action, shape) else Modifier.actionGlass(glass, colors.action, cornerRadius = corner))
            .clip(shape)
            .redesignClick(press, role = Role.Button, onClick = withButtonHaptic(onClick))
            .semantics(mergeDescendants = true) { contentDescription = label },
        contentAlignment = Alignment.CenterStart
    ) {
        Icon(icon, contentDescription = null, tint = colors.onAction, modifier = Modifier.offset(x = IconInset).size(IconSide))
        Text(
            label, style = style, color = colors.onAction, maxLines = 1, softWrap = false, overflow = TextOverflow.Visible,
            modifier = Modifier
                .offset(x = IconInset + IconSide + IconGap)
                .wrapContentWidth(Alignment.Start, unbounded = true)
                .graphicsLayer { alpha = ((width.value - circle) / (wide - circle) * 1.6f - 0.4f).coerceIn(0f, 1f) }
                .clearAndSetSemantics { }
        )
    }
}

/**
 * A second button over a page, made as the controls of the workout ([themedControl]): the ring and a breath of the theme's
 * colour over a frost of what scrolls under it ([behind]), or over the glass of the buttons when that is on.
 */
@Composable
fun FrostedPageButton(
    icon: ImageVector,
    description: String,
    colors: RedesignColors,
    behind: HazeState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    glass: GlassSource? = null
) {
    val press = rememberRedesignPress()
    val control = colors.themedControl()
    val corner = colors.pageButtonCorner()
    val shape = press.deform(if (colors.material) RoundedCornerShape(corner) else CircleShape)
    val body = control.body.compositeOver(colors.cardVeil)
    val surface = when {
        glass != null -> Modifier.actionGlass(glass, body.copy(alpha = 1f), cornerRadius = corner).clip(shape)
        // The tonal body of Material hides what is behind it
        colors.material -> Modifier.shadow(6.dp, shape).background(body, shape).clip(shape)
        else -> Modifier.clip(shape).hazeEffect(behind) {
            blurRadius = 24.dp
            tints = listOf(HazeTint(body))
            noiseFactor = 0f
        }
    }
    Box(
        modifier
            .size(ButtonHeight)
            .pressShrink(press)
            .then(surface)
            .border(1.dp, control.line, shape)
            .redesignClick(press, role = Role.Button, onClick = withButtonHaptic(onClick)),
        contentAlignment = Alignment.Center
    ) { Icon(icon, contentDescription = description, tint = control.ink, modifier = Modifier.size(26.dp)) }
}

/** A day of the week a routine is trained on, or not: a small round control in the colour of the theme, as the buttons of the workout. */
@Composable
fun Modifier.dayChip(on: Boolean, colors: RedesignColors): Modifier {
    if (!on) return background(colors.track, CircleShape)
    val control = colors.themedControl()
    return background(control.body, CircleShape).border(1.dp, control.line, CircleShape)
}

/** The letter in a [dayChip]. */
fun RedesignColors.dayInk(on: Boolean) = if (on) themedControl().ink else onVariant
