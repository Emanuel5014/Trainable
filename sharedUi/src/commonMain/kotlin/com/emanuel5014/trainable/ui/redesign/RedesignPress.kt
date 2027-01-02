package com.emanuel5014.trainable.ui.redesign

import androidx.compose.ui.geometry.center
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import com.emanuel5014.trainable.data.model.AppStyle
import com.emanuel5014.trainable.ui.components.motion.toComposePath
import com.emanuel5014.trainable.ui.components.withButtonHaptic
import com.emanuel5014.trainable.ui.screens.onboarding.rememberReduceMotion
import com.emanuel5014.trainable.ui.theme.LocalAppLook
import com.kyant.shapes.RoundedRectangle
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.time.TimeSource

/** A quick tap would be over before the eye sees it: the press lasts at least this long, in ms. */
private const val ShortestPress = 160L

/**
 * A control under the finger. Nothing lights up, in either style: the thing itself gives way, its corners closing a
 * little and its size with them, and takes its time coming back.
 */
@Stable
class RedesignPress internal constructor(internal val interaction: MutableInteractionSource, private val material: Boolean) {
    internal val amount = Animatable(0f)
    internal val value: Float get() = amount.value

    internal suspend fun follow() {
        var press: Job? = null
        coroutineScope {
            var since = TimeSource.Monotonic.markNow()
            interaction.interactions.collect {
                when (it) {
                    is PressInteraction.Press -> {
                        press?.cancel()
                        since = TimeSource.Monotonic.markNow()
                        press = launch { amount.animateTo(1f, tween(RedesignMotion.PAGE, easing = RedesignMotion.Fade)) }
                    }
                    is PressInteraction.Release, is PressInteraction.Cancel -> {
                        val own = press
                        val wait = (ShortestPress - since.elapsedNow().inWholeMilliseconds).coerceAtLeast(0)
                        press = launch {
                            delay(wait)
                            own?.cancel()
                            amount.animateTo(0f, tween(RedesignMotion.PAGE, easing = RedesignMotion.bouncy(material)))
                        }
                    }
                }
            }
        }
    }

    /** How small it gets: a round button more than a row, which has far more edge to move. */
    internal fun scale(width: Float, height: Float): Float {
        val least = when {
            width >= 300f || width * height > 40_000f -> if (material) 0.98f else 0.985f
            maxOf(width, height) < 64f -> if (material) 0.9f else 0.92f
            else -> if (material) 0.96f else 0.97f
        }
        return lerp(1f, least, value)
    }

    /** A corner of [radius] px while pressed; one too small to notice stays as it is. */
    internal fun corner(radius: Float, round: Boolean, density: Float): Float {
        if (radius < 6f * density) return radius
        val pressed = when {
            !material -> maxOf(4f * density, radius * 0.4f)
            round -> radius * 0.55f
            else -> radius * 0.75f
        }
        return lerp(radius, pressed, value)
    }
}

@Composable
fun rememberRedesignPress(): RedesignPress {
    val material = LocalAppLook.current.appStyle == AppStyle.Material
    val press = remember(material) { RedesignPress(MutableInteractionSource(), material) }
    if (!rememberReduceMotion()) LaunchedEffect(press) { press.follow() }
    return press
}

/** [base] with the corners [press] gives it at this moment. */
private class PressedShape(private val base: Shape, private val press: RedesignPress) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val outline = base.createOutline(size, layoutDirection, density)
        if (press.value == 0f || outline !is Outline.Rounded) return outline
        val round = outline.roundRect
        val half = minOf(size.width, size.height) / 2f
        fun corner(radius: CornerRadius) = press.corner(minOf(radius.x, half), radius.x >= half - 0.5f, density.density).let { CornerRadius(it, it) }
        return Outline.Rounded(
            RoundRect(
                round.left, round.top, round.right, round.bottom,
                corner(round.topLeftCornerRadius), corner(round.topRightCornerRadius),
                corner(round.bottomRightCornerRadius), corner(round.bottomLeftCornerRadius)
            )
        )
    }
}

/** One of Google's shapes, which turns into a softer one under the finger. */
private class MorphingShape(from: RoundedPolygon, to: RoundedPolygon, private val press: RedesignPress) : Shape {
    private val morph = Morph(from, to)

    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Generic(morph.toComposePath(press.value).apply {
            transform(Matrix().apply { scale(size.width, size.height) })
            translate(size.center - getBounds().center)
        })
}

/** [shape] as [press] deforms it, for what is drawn by hand. */
@Composable
fun RedesignPress.deform(shape: Shape): Shape = remember(this, shape) { PressedShape(shape, this) }

/** [from] while at rest, the rounded square of Material under the finger. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun RedesignPress.morph(from: RoundedPolygon): Shape = remember(this, from) { MorphingShape(from, MaterialShapes.Square, this) }

/** The same for glass, which only bends plain rounded shapes: a pill or a circle while it gives way. */
internal fun RedesignPress.glass(shape: Shape): Shape =
    if (value == 0f || shape != CircleShape) shape else RoundedCornerShape(percent = corner(50f, round = true, density = 1f).roundToInt())

/** A card's continuous corners under the finger. Read it where it is drawn: it is another shape at every step. */
internal fun RedesignPress.card(radius: Dp): Shape =
    if (value == 0f) RoundedRectangle(radius) else RoundedRectangle(corner(radius.value, round = false, density = 1f).dp)

/** [card] with plain round corners, to cut with. */
internal fun RedesignPress.cut(radius: Dp): Shape = RoundedCornerShape(if (value == 0f) radius else corner(radius.value, round = false, density = 1f).dp)

/** The smaller size of what is pressed; it goes before the background, to take the surface with it. */
fun Modifier.pressShrink(press: RedesignPress): Modifier = graphicsLayer {
    val scale = press.scale(size.width / density, size.height / density)
    scaleX = scale
    scaleY = scale
}

/** The touch of a control drawn with [press]. */
@Composable
fun Modifier.redesignClick(
    press: RedesignPress,
    role: Role? = null,
    onClickLabel: String? = null,
    onLongClickLabel: String? = null,
    onLongClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    onClick: () -> Unit
): Modifier = combinedClickable(
    interactionSource = press.interaction,
    indication = null,
    enabled = enabled,
    role = role,
    onClickLabel = onClickLabel,
    onLongClickLabel = onLongClickLabel,
    onLongClick = onLongClick,
    onClick = onClick
)

/** What a flat row does under the finger: it has no surface of its own, so it only gets a little smaller. */
@Composable
fun Modifier.redesignPress(
    role: Role? = null,
    onClickLabel: String? = null,
    onLongClickLabel: String? = null,
    onLongClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    onClick: () -> Unit
): Modifier {
    val press = rememberRedesignPress()
    return pressShrink(press).redesignClick(press, role, onClickLabel, onLongClickLabel, onLongClick, enabled, onClick)
}

/**
 * The surface and the touch of a button, a field or a chip: [shape] filled with [body], which gives way under the finger.
 * [frosted] for what lies on the page, like the cards. A plain button also vibrates; what is chosen (a chip, a box to tick) does not.
 */
@Composable
fun Modifier.redesignButton(
    shape: Shape,
    body: Color = Color.Unspecified,
    border: BorderStroke? = null,
    frosted: Boolean = false,
    press: RedesignPress = rememberRedesignPress(),
    role: Role? = Role.Button,
    onClickLabel: String? = null,
    enabled: Boolean = true,
    /** Google's shape the button has in Material, in place of [shape]. */
    polygon: RoundedPolygon? = null,
    onClick: () -> Unit
): Modifier {
    val google = polygon.takeIf { LocalAppLook.current.appStyle == AppStyle.Material }
    val deformed = if (google != null) press.morph(google) else press.deform(shape)
    return pressShrink(press)
        .then(
            when {
                body == Color.Unspecified -> Modifier
                frosted -> Modifier.redesignSurface(deformed, body) { press.glass(shape) }
                else -> Modifier.background(body, deformed)
            }
        )
        .then(if (border != null) Modifier.border(border, deformed) else Modifier)
        .clip(deformed)
        .redesignClick(
            press, role = role, onClickLabel = onClickLabel, enabled = enabled, onClick = if (role == Role.Button) withButtonHaptic(onClick) else onClick
        )
}
