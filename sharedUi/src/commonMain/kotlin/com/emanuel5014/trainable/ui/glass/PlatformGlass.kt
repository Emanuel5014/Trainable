package com.emanuel5014.trainable.ui.glass

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.SliderColors
import androidx.compose.material3.FloatingActionButtonElevation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import com.emanuel5014.trainable.ui.theme.LocalGlassSettings
import com.emanuel5014.trainable.data.model.GlassPart
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp

/**
 * Liquid Glass as the shared screens ask for it. The Android app draws it (LiquidGlass.kt, provided at its root);
 * without a provider, as on iOS for now, every effect leaves the element as it is: the Classic look.
 */
interface PlatformGlass {
    /** The glass of the round header buttons, or [modifier] unchanged. */
    @Composable
    fun header(modifier: Modifier): Modifier

    /** The recording the floating buttons of a screen bend; null while action glass is off. */
    @Composable
    fun rememberActionSource(): GlassSource?

    /** The glass of the navbar's action button, which sits outside the screens and bends a copy of all of them. */
    @Composable
    fun rememberNavBarActionSource(): GlassSource? = null

    /** Whether this platform draws [SegmentedTabs]; without it the screens draw their classic tabs. */
    val hasSegmentedTabs: Boolean get() = false

    /** Glass tabs whose capsule follows [progress] (0 = first tab) and can be dragged ([onScrub], [onScrubEnd]). */
    @Composable
    fun SegmentedTabs(
        titles: List<String>,
        selectedIndex: Int,
        progress: () -> Float,
        onSelect: (Int) -> Unit,
        modifier: Modifier,
        labelSize: TextUnit,
        onScrub: ((position: Float) -> Unit)?,
        onScrubEnd: ((index: Int) -> Unit)?,
        onTick: () -> Unit
    ) {}

    /** Whether this platform draws [surface]; without it the controls that would wear it keep their classic look. */
    val hasSurfaceGlass: Boolean get() = false

    /** The neutral glass of a control that scrolls with its screen (search bar, tab track), or [modifier] unchanged. */
    @Composable
    fun surface(modifier: Modifier, part: GlassPart): Modifier = modifier

    /** Whether this platform draws [GlassSlider]; without it sliders keep the Material thumb. */
    val hasGlassSlider: Boolean get() = false

    /** The Material slider with its thumb in glass; same parameters as the shared Slider. */
    @Composable
    fun GlassSlider(
        value: Float,
        onValueChange: (Float) -> Unit,
        modifier: Modifier,
        enabled: Boolean,
        valueRange: ClosedFloatingPointRange<Float>,
        steps: Int,
        onValueChangeFinished: (() -> Unit)?,
        colors: SliderColors,
        interactionSource: MutableInteractionSource
    ) {}

    /** The existing settings-switch glass, controlled by GlassPart.Switches. */
    val hasGlassToggle: Boolean get() = false

    @Composable
    fun GlassToggle(checked: Boolean, onCheckedChange: (Boolean) -> Unit, background: Color, enabled: Boolean) {}

    /** The recording the glass cards of a screen frost (its background); null while card glass is off. */
    @Composable
    fun rememberCardSource(): CardGlassSource? = null

    /**
     * The redesign's own frost, for the cards over a background drawing while card glass is off: blur and colour,
     * with no lens, rim or reflection. The card's body is drawn as given, so it has to be see-through already.
     */
    @Composable
    fun rememberFrostSource(): CardGlassSource? = null

    /**
     * Put inside a sheet or dialog that should open without the blur behind it. With [lingers] the blur stays off a
     * moment more once this is gone, for a window that is closing; without, it comes in as soon as this goes.
     */
    @Composable
    fun NoOverlayBlur(lingers: Boolean = true) {}

    /**
     * Put inside menus and tooltips. Android tells them apart from sheets and dialogs by their window type, so
     * this does nothing there; iOS cannot, and leaves the blur behind sheets off while one of these is open.
     */
    @Composable
    fun NotAnOverlay() {}
}

/** Content recorded for the floating buttons above it; only the platform drawing the glass knows what is inside. */
interface GlassSource {
    /** Records the content of [modifier]; put it on the list under the buttons, never on the buttons. */
    fun record(modifier: Modifier): Modifier

    /** Tinted glass on a floating button over the recorded content. [cornerRadius] null means a pill or a circle. */
    @Composable
    fun bend(modifier: Modifier, tint: Color, cornerRadius: Dp?): Modifier
}

/**
 * The background of a screen recorded for the glass cards that scroll over it: put [record] on the background only,
 * never on the cards, and [frost] on each card.
 */
interface CardGlassSource {
    fun record(modifier: Modifier): Modifier

    /** Frosted glass in [shape] over the recorded background; [body] is the card's own colour, see-through. */
    @Composable
    fun frost(modifier: Modifier, shape: () -> androidx.compose.ui.graphics.Shape, body: Color): Modifier
}

private object ClassicGlass : PlatformGlass {
    @Composable
    override fun header(modifier: Modifier): Modifier = modifier

    @Composable
    override fun rememberActionSource(): GlassSource? = null
}

val LocalPlatformGlass = staticCompositionLocalOf<PlatformGlass> { ClassicGlass }

@Composable
fun Modifier.headerGlass(): Modifier = LocalPlatformGlass.current.header(this)

@Composable
fun Modifier.surfaceGlass(part: GlassPart): Modifier = LocalPlatformGlass.current.surface(this, part)

/** Whether header buttons wear glass: the user has the part on and the platform draws it. */
@Composable
fun headerGlassOn(): Boolean = LocalGlassSettings.current.isOn(GlassPart.HeaderButtons) && LocalPlatformGlass.current.hasSurfaceGlass

/**
 * The container of header buttons that belong together: one capsule of glass around them, as iOS 26 groups its
 * toolbar buttons, instead of one glass circle each. Put the buttons inside with no fill of their own.
 */
@Composable
fun Modifier.headerGroupGlass(): Modifier = surfaceGlass(GlassPart.HeaderButtons).clip(CircleShape)

@Composable
fun rememberActionGlassSource(): GlassSource? = LocalPlatformGlass.current.rememberActionSource()

fun Modifier.actionGlassSource(source: GlassSource?): Modifier = source?.record(this) ?: this

@Composable
fun Modifier.actionGlass(source: GlassSource?, tint: Color, cornerRadius: Dp? = null): Modifier =
    source?.bend(this, tint, cornerRadius) ?: this

/** The button's own fill: clear when the glass draws the body instead. */
fun actionGlassContainer(source: GlassSource?, color: Color): Color =
    if (source == null) color else Color.Transparent

/** The button's own shadow: none when the glass casts its own. */
@Composable
fun actionGlassElevation(
    source: GlassSource?,
    default: FloatingActionButtonElevation = FloatingActionButtonDefaults.elevation()
): FloatingActionButtonElevation =
    if (source == null) default else FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp)
