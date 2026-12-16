package com.emanuel5014.trainable.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.emanuel5014.trainable.data.model.AppStyle
import com.emanuel5014.trainable.data.model.ColorSource
import com.emanuel5014.trainable.data.model.RitmoCustom
import com.emanuel5014.trainable.data.model.RitmoPalette
import com.emanuel5014.trainable.data.model.ThemeSettings
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.app_style_material
import com.emanuel5014.trainable.sharedui.resources.app_style_material_desc
import com.emanuel5014.trainable.sharedui.resources.app_style_ritmo
import com.emanuel5014.trainable.sharedui.resources.app_style_ritmo_desc
import com.emanuel5014.trainable.sharedui.resources.hue
import com.emanuel5014.trainable.sharedui.resources.ritmo_coral
import com.emanuel5014.trainable.sharedui.resources.ritmo_custom
import com.emanuel5014.trainable.sharedui.resources.ritmo_custom_hint
import com.emanuel5014.trainable.sharedui.resources.ritmo_lime
import com.emanuel5014.trainable.sharedui.resources.ritmo_mint
import com.emanuel5014.trainable.sharedui.resources.ritmo_monochrome
import com.emanuel5014.trainable.sharedui.resources.ritmo_neon
import com.emanuel5014.trainable.sharedui.resources.ritmo_ocean
import com.emanuel5014.trainable.sharedui.resources.ritmo_sunset
import com.emanuel5014.trainable.sharedui.resources.ritmo_vividness
import com.emanuel5014.trainable.sharedui.resources.ritmo_well_accent
import com.emanuel5014.trainable.sharedui.resources.ritmo_well_end
import com.emanuel5014.trainable.sharedui.resources.ritmo_well_start
import com.emanuel5014.trainable.ui.theme.OnSurface
import com.emanuel5014.trainable.ui.theme.OnSurfaceVariant
import com.emanuel5014.trainable.ui.theme.Primary
import com.emanuel5014.trainable.ui.theme.Surface
import com.emanuel5014.trainable.ui.theme.fromHSV
import com.emanuel5014.trainable.ui.theme.ritmoAction
import com.emanuel5014.trainable.ui.theme.ritmoGradient
import com.emanuel5014.trainable.ui.theme.toHSV
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Ritmo or Material 3, with a line about the one in use. */
@Composable
internal fun AppStylePicker(style: AppStyle, onPick: (AppStyle) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PillSegments(
            labels = listOf(Res.string.app_style_ritmo, Res.string.app_style_material),
            selected = AppStyle.entries.indexOf(style),
            onSelect = { onPick(AppStyle.entries[it]) }
        )
        Hint(if (style == AppStyle.Ritmo) Res.string.app_style_ritmo_desc else Res.string.app_style_material_desc)
    }
}

private fun RitmoPalette.label(): StringResource = when (this) {
    RitmoPalette.Monochrome -> Res.string.ritmo_monochrome
    RitmoPalette.Ocean -> Res.string.ritmo_ocean
    RitmoPalette.Neon -> Res.string.ritmo_neon
    RitmoPalette.Sunset -> Res.string.ritmo_sunset
    RitmoPalette.Lime -> Res.string.ritmo_lime
    RitmoPalette.Coral -> Res.string.ritmo_coral
    RitmoPalette.Mint -> Res.string.ritmo_mint
    RitmoPalette.Custom -> Res.string.ritmo_custom
}

/** Ritmo's palettes, each as its action colour over its gradient, and the editor of the custom one while it is on. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RitmoPalettes(theme: ThemeSettings, onThemeChange: (ThemeSettings) -> Unit) {
    val dark = Surface.luminance() < 0.5f
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        FlowRow(
            modifier = Modifier.fillMaxWidth().selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            maxItemsInEachRow = 4
        ) {
            RitmoPalette.entries.forEach { palette ->
                val on = theme.ritmoPalette == palette
                val colors = theme.copy(ritmoPalette = palette).ritmoSource
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .selectable(selected = on, role = Role.RadioButton) {
                            onThemeChange(
                                if (palette == RitmoPalette.Custom && theme.ritmoCustom == null) theme.copy(ritmoPalette = palette, ritmoCustom = theme.customStart())
                                else theme.copy(ritmoPalette = palette)
                            )
                        }
                        .padding(vertical = 4.dp)
                ) {
                    RitmoSwatch(colors, dark, on)
                    Text(
                        stringResource(palette.label()), style = MaterialTheme.typography.labelMedium, maxLines = 1,
                        overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                        color = if (on) OnSurface else OnSurfaceVariant
                    )
                }
            }
        }
        if (theme.ritmoPalette == RitmoPalette.Custom) RitmoCustomEditor(theme, onThemeChange)
    }
}

/** The first custom palette starts from the one in use, so nothing jumps. */
private fun ThemeSettings.customStart(): RitmoCustom =
    if (ritmoPalette == RitmoPalette.Monochrome || ritmoPalette == RitmoPalette.Custom) RitmoCustom.Default
    else RitmoCustom(ritmoPalette.start, ritmoPalette.end, ritmoPalette.accent)

@Composable
private fun RitmoSwatch(source: ColorSource.Ritmo, dark: Boolean, selected: Boolean) {
    val (start, end) = ritmoGradient(source, dark)
    val action = ritmoAction(source, dark)
    Box(
        modifier = Modifier
            .size(56.dp)
            .border(2.dp, if (selected) Primary else Color.Transparent, CircleShape)
            .padding(5.dp)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(start, end))),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier.size(24.dp).clip(CircleShape).background(action),
            contentAlignment = Alignment.Center
        ) {
            if (selected) Icon(
                Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp),
                tint = if (action.luminance() > 0.5f) Color.Black else Color.White
            )
        }
    }
}

/** Three wells (start, end, accent): the chosen one takes the hue, the vividness or a hex code. */
@Composable
private fun RitmoCustomEditor(theme: ThemeSettings, onThemeChange: (ThemeSettings) -> Unit) {
    val current by rememberUpdatedState(theme)
    val colors = theme.ritmoCustom ?: RitmoCustom.Default
    var well by remember { mutableIntStateOf(2) }
    val argb = when (well) { 0 -> colors.start; 1 -> colors.end; else -> colors.accent }
    // The sliders move a local colour; the theme is written when a finger lifts, not at every frame
    var hue by remember(argb) { mutableFloatStateOf(Color(argb).toHSV()[0]) }
    var vividness by remember(argb) { mutableFloatStateOf(vividnessOf(argb)) }
    var moved by remember(argb) { mutableFloatStateOf(0f) }
    val shown = if (moved == 0f) Color(argb) else vivid(hue, vividness)

    fun write(value: Int) {
        val base = current.ritmoCustom ?: RitmoCustom.Default
        onThemeChange(
            current.copy(
                ritmoCustom = when (well) {
                    0 -> base.copy(start = value)
                    1 -> base.copy(end = value)
                    else -> base.copy(accent = value)
                }
            )
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf(
                Res.string.ritmo_well_start to colors.start, Res.string.ritmo_well_end to colors.end,
                Res.string.ritmo_well_accent to colors.accent
            ).forEachIndexed { index, (label, value) ->
                val name = stringResource(label)
                val on = well == index
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .selectable(selected = on, role = Role.RadioButton) { well = index }
                        .semantics { contentDescription = name },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .border(2.dp, if (on) Primary else Color.Transparent, RoundedCornerShape(16.dp))
                            .padding(5.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (on) shown else Color(value))
                            .padding(vertical = 22.dp)
                    )
                    Text(
                        name, style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (on) FontWeight.Bold else null, color = if (on) OnSurface else OnSurfaceVariant
                    )
                }
            }
        }
        GradientSlider(
            label = stringResource(Res.string.hue), valueText = "${hue.toInt()}°", value = hue, range = 0f..360f,
            track = Brush.horizontalGradient(RAINBOW), thumb = shown,
            onChange = { hue = it; moved = 1f }, onFinished = { write(vivid(hue, vividness).toArgb()) }
        )
        GradientSlider(
            label = stringResource(Res.string.ritmo_vividness), valueText = "${(vividness * 100).toInt()}%", value = vividness, range = 0f..1f,
            track = Brush.horizontalGradient(listOf(vivid(hue, 0f), vivid(hue, 1f))), thumb = shown,
            onChange = { vividness = it; moved = 1f }, onFinished = { write(vivid(hue, vividness).toArgb()) }
        )
        HexField(argb, onHex = ::write, modifier = Modifier.fillMaxWidth())
        Hint(Res.string.ritmo_custom_hint)
    }
}

/** From a soft grey-ish tone to the full colour; never so dark or pale that it stops being an accent. */
private fun vivid(hue: Float, vividness: Float): Color =
    Color.fromHSV(hue.coerceIn(0f, 359.9f), 0.18f + 0.82f * vividness, 0.72f + 0.28f * vividness)

private fun vividnessOf(argb: Int): Float = ((Color(argb).toHSV()[1] - 0.18f) / 0.82f).coerceIn(0f, 1f)
