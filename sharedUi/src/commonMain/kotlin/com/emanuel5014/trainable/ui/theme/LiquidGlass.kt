package com.emanuel5014.trainable.ui.theme

import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.FloatingActionButtonElevation
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceAtMost
import androidx.compose.ui.util.lerp
import com.emanuel5014.trainable.data.model.GlassPart
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCanvasBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.Capsule
import com.kyant.shapes.RoundedRectangle
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tanh

/**
 * The app-wide copy of the screens, recorded behind the navigation (see MainActivity). Only what is
 * drawn outside the screens may bend it, such as the expressive navbar's action button; null when nothing uses it.
 */
val LocalAppGlassBackdrop = staticCompositionLocalOf<LayerBackdrop?> { null }

/** Below Android 12 there is no blur, so glass needs a fuller body to keep its content readable. */
val GlassCanBlur = glassCanBlur

/**
 * The swell and the lean after the finger of a touched piece of glass, as on iOS 26.
 *
 * Every part has a ceiling in dp, whatever the size of the glass and however far the finger goes: the swell
 * grows the glass by at most [GlassSwellMax] on its long side, the stretch by [GlassStretchMax] on each axis
 * and the lean moves it by at most [GlassLeanMax]. Together they stay within the margin around a control
 * (about 10dp a side at worst), so the lists and panels that clip their content no longer cut the glass.
 */
private fun GraphicsLayerScope.followTouch(touch: GlassTouch) {
    val width = size.width
    val height = size.height
    if (width <= 0f || height <= 0f) return
    // One scale for both axes keeps the icon and the label undistorted; on a wide pill the long side sets it
    val swell = minOf(GlassSwellMax.toPx() / width, GlassSwellMax.toPx() * 2f / 3f / height)
    val scale = lerp(1f, 1f + swell, touch.press)

    val offset = touch.offset
    val maxLean = GlassLeanMax.toPx()
    translationX = maxLean * tanh(0.05f * offset.x / maxLean)
    translationY = maxLean * tanh(0.05f * offset.y / maxLean)

    // Longer toward the finger, with the same give as before near the start, and a soft stop
    val maxStretch = GlassStretchMax.toPx()
    val angle = atan2(offset.y, offset.x)
    val pullX = tanh(abs(cos(angle) * offset.x) / size.maxDimension)
    val pullY = tanh(abs(sin(angle) * offset.y) / size.maxDimension)
    scaleX = scale + maxStretch * pullX * (width / height).fastCoerceAtMost(1f) / width
    scaleY = scale + maxStretch * pullY * (height / width).fastCoerceAtMost(1f) / height
}

/** How much longer a touched piece of glass grows on its long side (half of it on each side). */
private val GlassSwellMax = 6.dp

/** How much longer the glass stretches toward a dragging finger, on each axis. */
private val GlassStretchMax = 4.dp

/** How far the glass leans after a dragging finger. */
private val GlassLeanMax = 4.dp

/**
 * Liquid Glass on a neutral round header button: a lit rim, a soft lift and a translucent body that
 * swells and lights up under the finger. Headers scroll with their screen, so there is only the screen
 * background beneath to show through. Returns the receiver unchanged when the user has this part off.
 */
@Composable
fun Modifier.headerGlass(): Modifier = surfaceGlass(GlassPart.HeaderButtons)

/**
 * The neutral glass of a control that scrolls with its screen (header buttons, search bar, tab track): a lit
 * rim, a soft lift and a translucent body over the screen background, that swells and lights up under the
 * finger. Returns the receiver unchanged when the user has [part] off.
 */
@Composable
fun Modifier.surfaceGlass(part: GlassPart): Modifier {
    val glass = LocalGlassSettings.current
    if (!glass.isOn(part)) return this
    val amount = glass.intensity
    // Read as state while drawing: the glass over a plain colour draws itself again only when a state it read changes
    val background by rememberUpdatedState(MaterialTheme.colorScheme.surface)
    val dark = background.luminance() < 0.5f
    val body by rememberUpdatedState(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = lerp(0.9f, 0.35f, amount)))
    val backdrop = rememberCanvasBackdrop { drawRect(background) }
    val scope = rememberCoroutineScope()
    val touch = remember(scope) { GlassTouch(scope) }
    return this
        .drawBackdrop(
            backdrop = backdrop,
            shape = { Capsule() },
            effects = { vibrancy() },
            highlight = { Highlight.Default.copy(alpha = lerp(0.6f, 1f, amount)) },
            shadow = { Shadow(radius = 10.dp, color = Color.Black.copy(alpha = if (dark) 0.25f else 0.08f)) },
            layerBlock = if (glass.stretch) {{ followTouch(touch) }} else null,
            onDrawSurface = { drawRect(body) }
        )
        .then(touch.light)
        .then(touch.gestures)
}

/** True when header buttons are glass: the places that group buttons then draw one capsule for the group. */
@Composable
fun headerGlassOn(): Boolean = LocalGlassSettings.current.isOn(GlassPart.HeaderButtons)

/**
 * The container of header buttons that belong together: one capsule of glass around them, as iOS 26 groups its
 * toolbar buttons, instead of one glass circle each. Put the buttons inside with no fill of their own.
 */
@Composable
fun Modifier.headerGroupGlass(): Modifier = surfaceGlass(GlassPart.HeaderButtons).clip(CircleShape)

/**
 * What a screen's floating buttons bend: a copy of the screen's own content, recorded by
 * [actionGlassSource] on the list beneath them. Null when the user has action glass off.
 *
 * The buttons cannot use the app-wide copy behind the navigation bar, because they are part of it:
 * glass drawing a copy of itself would loop.
 */
@Composable
fun rememberActionGlassSource(): LayerBackdrop? {
    if (!LocalGlassSettings.current.isOn(GlassPart.ActionButtons)) return null
    val background = MaterialTheme.colorScheme.surface
    return rememberLayerBackdrop {
        drawRect(background)
        drawContent()
    }
}

/** Records this content for the screen's floating buttons; put it on the list under them, never on the buttons. */
fun Modifier.actionGlassSource(source: LayerBackdrop?): Modifier =
    if (source == null) this else layerBackdrop(source)

/**
 * Tinted Liquid Glass for a floating action button, like the primary actions of iOS: [tint] stays the
 * button's colour, now translucent over the content it bends, and the glass swells and lights up under
 * the finger. Use together with [actionGlassContainer] and [actionGlassElevation] so the button's own fill
 * and shadow give way to the glass. [cornerRadius] null means a pill or a circle.
 */
@Composable
fun Modifier.actionGlass(source: Backdrop?, tint: Color, cornerRadius: Dp? = null): Modifier {
    if (source == null) return this
    val amount = LocalGlassSettings.current.intensity
    val blurScale = LocalGlassSettings.current.blurScale
    val stretch = LocalGlassSettings.current.stretch
    // The label colours are the button's own (on-primary, on-container), picked against its solid tint: the veil
    // stays dense enough that the glass never drifts far from it, whatever slides underneath
    val veil = tint.copy(alpha = if (GlassCanBlur) lerp(0.97f, 0.86f, amount) else 0.97f)
    val background = MaterialTheme.colorScheme.surface
    val scope = rememberCoroutineScope()
    val touch = remember(scope) { GlassTouch(scope) }
    return this
        .drawBackdrop(
            backdrop = source,
            shape = { if (cornerRadius == null) Capsule() else RoundedRectangle(cornerRadius) },
            effects = {
                vibrancy()
                blur(lerp(2f, 6f, amount).dp.toPx() * blurScale)
                lens(lerp(6f, 16f, amount).dp.toPx(), lerp(8f, 26f, amount).dp.toPx())
            },
            shadow = { Shadow(radius = 16.dp, color = Color.Black.copy(alpha = 0.18f)) },
            layerBlock = if (stretch) {{ followTouch(touch) }} else null,
            // A button that sticks out of the recorded list would otherwise show a hole there
            onDrawBehind = { drawRect(background) },
            onDrawSurface = {
                // The tint colours what is beneath (hue), then a veil of it keeps the label readable
                drawRect(tint, blendMode = BlendMode.Hue)
                drawRect(veil)
            }
        )
        .then(touch.light)
        .then(touch.gestures)
}

/** The button's own fill: clear when the glass draws the body instead. */
fun actionGlassContainer(source: Backdrop?, color: Color): Color =
    if (source == null) color else Color.Transparent

/** The button's own shadow: none when the glass casts its own. */
@Composable
fun actionGlassElevation(
    source: Backdrop?,
    default: FloatingActionButtonElevation = FloatingActionButtonDefaults.elevation()
): FloatingActionButtonElevation =
    if (source == null) default else FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp)

/**
 * A copy of a screen's background for the glass cards that scroll over it ([cardGlass]); null when the user has
 * this part off. Record only the background with [actionGlassSource]: a card must never bend itself.
 */
@Composable
fun rememberCardGlassBackdrop(): LayerBackdrop? {
    if (!LocalGlassSettings.current.isOn(GlassPart.Cards)) return null
    val background = MaterialTheme.colorScheme.surface
    return rememberLayerBackdrop {
        drawRect(background)
        drawContent()
    }
}

/**
 * The Liquid Glass of the redesign's cards: the background blurred and lifted in colour behind a see-through
 * [body], bent by a lens along the rim like every glass of the app, a thin rim of light and a soft shadow. The lens
 * is always there; the blur follows the user's level. With little or no blur (Android before 12, or the level at 0)
 * the body grows denser so the background's sharp edges never run through the numbers.
 */
@Composable
fun Modifier.cardGlass(source: Backdrop, shape: () -> Shape, body: Color): Modifier {
    val glass = LocalGlassSettings.current
    val amount = glass.intensity
    val dark = body.luminance() < 0.5f
    val blurred = if (GlassCanBlur) glass.blurScale.coerceIn(0f, 1f) else 0f
    val fill = body.copy(alpha = body.alpha * lerp(0.84f, lerp(0.86f, 0.58f, amount), blurred))
    return drawBackdrop(
        backdrop = source,
        shape = shape,
        effects = {
            vibrancy()
            // At the default strength the blur is the design's, 24
            blur(lerp(18f, 28f, amount).dp.toPx() * glass.blurScale)
            // A big card bends a wider band of its rim than a button does
            lens(lerp(14f, 28f, amount).dp.toPx(), lerp(20f, 44f, amount).dp.toPx())
        },
        highlight = { Highlight.Default.copy(alpha = if (dark) lerp(0.35f, 0.6f, amount) else lerp(0.7f, 1f, amount)) },
        shadow = { Shadow(radius = 24.dp, color = Color.Black.copy(alpha = if (dark) 0.25f else 0.08f)) },
        onDrawSurface = { drawRect(fill) }
    )
}

/**
 * The redesign's frost: what is behind, blurred and livened up, under the see-through [body]. Where the system cannot
 * blur (Android before 12) the body turns almost solid instead. At the edge of the screen there is nothing to blur
 * further out: with [toEdges] the blur stops there too, or it would fade and leave what is under it sharp.
 */
@Composable
fun Modifier.plainFrost(source: Backdrop, shape: () -> Shape, body: Color, toEdges: Boolean = false): Modifier {
    val fill = if (GlassCanBlur) body else body.copy(alpha = maxOf(body.alpha, 0.94f))
    return drawBackdrop(
        backdrop = source,
        shape = shape,
        effects = {
            // The first effect is clamped at the edges, the next ones reach out of them
            if (toEdges) blur(24.dp.toPx())
            vibrancy()
            if (!toEdges) blur(24.dp.toPx())
        },
        highlight = null,
        shadow = null,
        onDrawSurface = { drawRect(fill) }
    )
}

/** Whether the workout's bottom panel shows what is behind it: as glass, or under the plain frost. */
@Composable
private fun panelSeesThrough(): Boolean =
    LocalGlassSettings.current.isOn(GlassPart.WorkoutPanel) || com.emanuel5014.trainable.ui.redesign.LocalFrost.current

/** A copy of a whole page for the workout's bottom panel over it; null when the user has neither this part nor the frost on. */
@Composable
fun rememberPanelGlassSource(): LayerBackdrop? {
    if (!panelSeesThrough()) return null
    val background = MaterialTheme.colorScheme.surface
    return rememberLayerBackdrop {
        drawRect(background)
        drawContent()
    }
}

/**
 * Frosted Liquid Glass for a large panel, as iOS and Telegram do for their big surfaces: a strong blur
 * with vibrancy and a lit rim, no lens, so the numbers on it stay calm and readable. Make the panel's own
 * fill and shadow clear when [source] is not null. It goes [bleed] past the sides and the bottom of the screen: what is
 * behind is stretched that little to be there too.
 */
@Composable
fun Modifier.panelGlass(source: Backdrop?, shape: Shape, tint: Color, bleed: Dp = 0.dp): Modifier {
    if (source == null) return this
    val amount = LocalGlassSettings.current.intensity
    val blurScale = LocalGlassSettings.current.blurScale
    // With little or no blur the sets behind would be read through the numbers: the body turns almost solid instead
    val blurred = if (GlassCanBlur) blurScale.coerceIn(0f, 1f) else 0f
    val body = tint.copy(alpha = lerp(0.96f, lerp(0.96f, 0.7f, amount), blurred))
    val background = MaterialTheme.colorScheme.surface
    return drawBackdrop(
        backdrop = source,
        shape = { shape },
        effects = {
            // At the default strength the blur is the design's, 24. It comes first to stop at the edges of the screen
            blur(lerp(18f, 28f, amount).dp.toPx() * blurScale)
            vibrancy()
            // The rim bends the sets sliding under it, like the bar's lens; the middle stays flat and readable
            lens(lerp(10f, 24f, amount).dp.toPx(), lerp(16f, 40f, amount).dp.toPx())
        },
        highlight = { Highlight.Default.copy(alpha = 0.8f) },
        shadow = { Shadow(radius = 24.dp, color = Color.Black.copy(alpha = 0.25f)) },
        onDrawBehind = { drawRect(background) },
        onDrawBackdrop = { draw ->
            val past = bleed.toPx()
            if (past == 0f) draw()
            else scale(size.width / (size.width - 2 * past), size.height / (size.height - past), Offset(size.width / 2, 0f)) { draw() }
        },
        onDrawSurface = { drawRect(body) }
    )
}

/** The shared workout panel's glass: [panelGlass] over [source]. */
class KyantPanelGlass(private val source: Backdrop) : com.emanuel5014.trainable.ui.glass.PanelGlass {
    @Composable
    override fun frost(modifier: Modifier, shape: Shape, tint: Color, bleed: Dp): Modifier = modifier.panelGlass(source, shape, tint, bleed)
}

/** What is behind the workout's bottom panel: the page's background and the exercise on it, one over the other in [source]. */
class KyantWorkoutPanel(private val page: LayerBackdrop, private val content: LayerBackdrop, val source: Backdrop) :
    com.emanuel5014.trainable.ui.screens.workout.WorkoutPanel {
    override fun recordPage(modifier: Modifier): Modifier = modifier.actionGlassSource(page)
    override fun record(modifier: Modifier): Modifier = modifier.actionGlassSource(content)
}

/** Null when the user has neither the glass of the panel nor the frost on. */
@Composable
fun rememberKyantWorkoutPanel(): com.emanuel5014.trainable.ui.screens.workout.WorkoutPanel? {
    if (!panelSeesThrough()) return null
    val page = rememberLayerBackdrop()
    val content = rememberLayerBackdrop()
    val source = rememberCombinedBackdrop(page, content)
    return remember(page, content, source) { KyantWorkoutPanel(page, content, source) }
}

/** Hands the workout panel's recording to the panel, as glass (LocalPanelGlass) or as plain frost (LocalPanelFrost). */
@Composable
fun KyantPanelProvider(panel: com.emanuel5014.trainable.ui.screens.workout.WorkoutPanel?, content: @Composable () -> Unit) {
    val recorded = (panel as? KyantWorkoutPanel)?.source
    val source = recorded.takeIf { LocalGlassSettings.current.isOn(GlassPart.WorkoutPanel) }
    androidx.compose.runtime.CompositionLocalProvider(
        com.emanuel5014.trainable.ui.glass.LocalPanelGlass provides remember(source) { source?.let { KyantPanelGlass(it) } },
        com.emanuel5014.trainable.ui.glass.LocalPanelFrost provides remember(recorded, source) { recorded?.takeIf { source == null }?.let { BackdropFrostSource(it, toEdges = true) } }
    ) { content() }
}
