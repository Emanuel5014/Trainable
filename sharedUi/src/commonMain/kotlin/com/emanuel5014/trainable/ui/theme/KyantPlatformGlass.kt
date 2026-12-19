package com.emanuel5014.trainable.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.SliderColors
import com.emanuel5014.trainable.ui.components.LiquidGlassSlider
import com.emanuel5014.trainable.ui.components.GlassSegmentedTabs
import com.emanuel5014.trainable.data.model.GlassPart
import com.emanuel5014.trainable.ui.glass.CardGlassSource
import com.emanuel5014.trainable.ui.glass.GlassSource
import com.emanuel5014.trainable.ui.glass.PlatformGlass
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop

/** The Liquid Glass of LiquidGlass.kt (Kyant Backdrop) for the shared screens, provided at the root of each app. */
open class KyantPlatformGlass : PlatformGlass {
    @Composable
    override fun header(modifier: Modifier): Modifier = modifier.headerGlass()

    @Composable
    override fun rememberActionSource(): GlassSource? {
        val backdrop = rememberActionGlassSource() ?: return null
        return remember(backdrop) { BackdropGlassSource(backdrop) }
    }

    @Composable
    override fun rememberNavBarActionSource(): GlassSource? {
        val backdrop = if (LocalGlassSettings.current.isOn(GlassPart.ActionButtons)) LocalAppGlassBackdrop.current else null
        return remember(backdrop) { backdrop?.let { BackdropGlassSource(it) } }
    }

    @Composable
    override fun rememberCardSource(): CardGlassSource? {
        val backdrop = rememberCardGlassBackdrop() ?: return null
        return remember(backdrop) { BackdropCardSource(backdrop) }
    }

    @Composable
    override fun rememberFrostSource(): CardGlassSource? {
        val background = MaterialTheme.colorScheme.surface
        val backdrop = rememberLayerBackdrop {
            drawRect(background)
            drawContent()
        }
        return remember(backdrop) { BackdropFrostSource(backdrop) }
    }

    override val hasSegmentedTabs: Boolean get() = true

    @Composable
    override fun SegmentedTabs(
        titles: List<String>,
        selectedIndex: Int,
        progress: () -> Float,
        onSelect: (Int) -> Unit,
        modifier: Modifier,
        labelSize: TextUnit,
        onScrub: ((position: Float) -> Unit)?,
        onScrubEnd: ((index: Int) -> Unit)?,
        onTick: () -> Unit
    ) = GlassSegmentedTabs(titles, selectedIndex, progress, onSelect, modifier, labelSize, onScrub, onScrubEnd, onTick)

    override val hasSurfaceGlass: Boolean get() = true

    @Composable
    override fun surface(modifier: Modifier, part: GlassPart): Modifier = modifier.surfaceGlass(part)

    override val hasGlassSlider: Boolean get() = true

    override val hasGlassToggle: Boolean get() = true

    @Composable
    override fun GlassToggle(checked: Boolean, onCheckedChange: (Boolean) -> Unit, background: Color, enabled: Boolean) =
        com.emanuel5014.trainable.ui.components.GlassToggle(checked = checked, onCheckedChange = onCheckedChange, background = background, enabled = enabled)

    @Composable
    override fun GlassSlider(
        value: Float,
        onValueChange: (Float) -> Unit,
        modifier: Modifier,
        enabled: Boolean,
        valueRange: ClosedFloatingPointRange<Float>,
        steps: Int,
        onValueChangeFinished: (() -> Unit)?,
        colors: SliderColors,
        interactionSource: MutableInteractionSource
    ) = LiquidGlassSlider(value, onValueChange, modifier, enabled, valueRange, steps, onValueChangeFinished, colors, interactionSource)
}

private class BackdropGlassSource(private val backdrop: LayerBackdrop) : GlassSource {
    override fun record(modifier: Modifier): Modifier = modifier.actionGlassSource(backdrop)

    @Composable
    override fun bend(modifier: Modifier, tint: Color, cornerRadius: Dp?): Modifier =
        modifier.actionGlass(backdrop, tint, cornerRadius)
}

private class BackdropCardSource(private val backdrop: LayerBackdrop) : CardGlassSource {
    override fun record(modifier: Modifier): Modifier = modifier.actionGlassSource(backdrop)

    @Composable
    override fun frost(modifier: Modifier, shape: () -> androidx.compose.ui.graphics.Shape, body: Color): Modifier =
        modifier.cardGlass(backdrop, shape, body)
}

internal class BackdropFrostSource(private val backdrop: Backdrop, private val toEdges: Boolean = false) : CardGlassSource {
    override fun record(modifier: Modifier): Modifier = modifier.actionGlassSource(backdrop as? LayerBackdrop)

    @Composable
    override fun frost(modifier: Modifier, shape: () -> androidx.compose.ui.graphics.Shape, body: Color): Modifier =
        modifier.plainFrost(backdrop, shape, body, toEdges)
}
