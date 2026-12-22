package com.emanuel5014.trainable.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.model.ColorSource
import com.emanuel5014.trainable.data.model.SavedTheme
import com.emanuel5014.trainable.data.model.ThemeSettings
import com.emanuel5014.trainable.data.model.ThemeSource
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.brightness
import com.emanuel5014.trainable.sharedui.resources.color_custom_material_desc
import com.emanuel5014.trainable.sharedui.resources.color_monochrome_material_desc
import com.emanuel5014.trainable.sharedui.resources.color_phone
import com.emanuel5014.trainable.sharedui.resources.color_photo_desc
import com.emanuel5014.trainable.sharedui.resources.hue
import com.emanuel5014.trainable.sharedui.resources.palette_blue
import com.emanuel5014.trainable.sharedui.resources.palette_default
import com.emanuel5014.trainable.sharedui.resources.palette_green
import com.emanuel5014.trainable.sharedui.resources.palette_orange
import com.emanuel5014.trainable.sharedui.resources.palette_pink
import com.emanuel5014.trainable.sharedui.resources.palette_purple
import com.emanuel5014.trainable.sharedui.resources.palette_red
import com.emanuel5014.trainable.sharedui.resources.palette_teal
import com.emanuel5014.trainable.sharedui.resources.reset
import com.emanuel5014.trainable.sharedui.resources.ritmo_custom
import com.emanuel5014.trainable.sharedui.resources.ritmo_monochrome
import com.emanuel5014.trainable.sharedui.resources.saturation
import com.emanuel5014.trainable.sharedui.resources.style_content
import com.emanuel5014.trainable.sharedui.resources.style_expressive
import com.emanuel5014.trainable.sharedui.resources.style_fidelity
import com.emanuel5014.trainable.sharedui.resources.style_fruit_salad
import com.emanuel5014.trainable.sharedui.resources.style_monochrome
import com.emanuel5014.trainable.sharedui.resources.style_neutral
import com.emanuel5014.trainable.sharedui.resources.style_rainbow
import com.emanuel5014.trainable.sharedui.resources.style_tonal_spot
import com.emanuel5014.trainable.sharedui.resources.style_vibrant
import com.emanuel5014.trainable.sharedui.resources.theme_accents
import com.emanuel5014.trainable.sharedui.resources.theme_accents_auto
import com.emanuel5014.trainable.sharedui.resources.theme_accents_manual
import com.emanuel5014.trainable.sharedui.resources.theme_advanced
import com.emanuel5014.trainable.sharedui.resources.theme_advanced_desc
import com.emanuel5014.trainable.sharedui.resources.theme_save
import com.emanuel5014.trainable.sharedui.resources.theme_saved
import com.emanuel5014.trainable.sharedui.resources.theme_saved_name
import com.emanuel5014.trainable.sharedui.resources.theme_saved_remove
import com.emanuel5014.trainable.sharedui.resources.theme_secondary
import com.emanuel5014.trainable.sharedui.resources.theme_source_photo
import com.emanuel5014.trainable.sharedui.resources.theme_style_fixed
import com.emanuel5014.trainable.sharedui.resources.theme_style_hint
import com.emanuel5014.trainable.sharedui.resources.theme_system_auto
import com.emanuel5014.trainable.sharedui.resources.theme_system_desc
import com.emanuel5014.trainable.sharedui.resources.theme_tertiary
import com.emanuel5014.trainable.sharedui.resources.theme_tint
import com.emanuel5014.trainable.sharedui.resources.theme_tint_auto
import com.emanuel5014.trainable.sharedui.resources.theme_tint_colorful
import com.emanuel5014.trainable.sharedui.resources.theme_tint_neutral
import com.emanuel5014.trainable.ui.redesign.ColorSlider
import com.emanuel5014.trainable.ui.redesign.RedesignChip
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.RedesignSwitch
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.pressShrink
import com.emanuel5014.trainable.ui.redesign.redesignButton
import com.emanuel5014.trainable.ui.redesign.redesignPress
import com.emanuel5014.trainable.ui.redesign.rememberRedesignPress
import com.emanuel5014.trainable.ui.screens.settings.search.SettingKey
import com.emanuel5014.trainable.ui.screens.settings.search.SettingsTarget
import com.emanuel5014.trainable.ui.screens.settings.search.settingsTarget
import com.emanuel5014.trainable.ui.theme.AppColorSchemes
import com.emanuel5014.trainable.ui.theme.MonolithicPrimary
import com.emanuel5014.trainable.ui.theme.fromHSV
import com.emanuel5014.trainable.ui.theme.toHSV
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.stringResource

private val SchemeNames = listOf(
    Res.string.style_tonal_spot, Res.string.style_vibrant, Res.string.style_expressive, Res.string.style_neutral,
    Res.string.style_fruit_salad, Res.string.style_content, Res.string.style_fidelity, Res.string.style_rainbow,
    Res.string.style_monochrome
)

private val PresetNames = listOf(
    Res.string.palette_default, Res.string.palette_blue, Res.string.palette_green, Res.string.palette_red,
    Res.string.palette_purple, Res.string.palette_orange, Res.string.palette_pink, Res.string.palette_teal
)

/** Background tint the slider shows while the style's own one is in use (Tonal Spot's is 4). */
private const val DEFAULT_TINT = 4

/** The name of the colour in use: the preset's own, or where it comes from. */
@Composable
internal fun ThemeSettings.colorName(): String = stringResource(
    when (source ?: ThemeSource.Preset) {
        ThemeSource.System -> Res.string.color_phone
        ThemeSource.Photo -> Res.string.theme_source_photo
        ThemeSource.Custom -> Res.string.ritmo_custom
        ThemeSource.Preset -> PresetNames.getOrNull(palette) ?: Res.string.ritmo_monochrome
    }
)

/** Where a custom colour starts: the colour on screen, or the brand blue when the screen is grey. */
@Composable
internal fun customColorStart(): Int {
    val currentPrimary = MaterialTheme.colorScheme.primary.toArgb()
    return if (Color(currentPrimary).toHSV()[1] < 0.15f) MonolithicPrimary.toArgb() else currentPrimary
}

/**
 * Where Material takes its colour from: a preset, no colour at all, the wallpaper (Android 12+), one of the user's own
 * or a photo, each with what it offers under it. [advanced] adds accents, background tint and saved themes to the
 * user's own colour (the setup leaves them out).
 */
@Composable
internal fun MaterialColorPicker(
    theme: ThemeSettings,
    systemAvailable: Boolean,
    wallpaperColors: List<Int>,
    onThemeChange: (ThemeSettings) -> Unit,
    advanced: Boolean = true
) {
    val current by rememberUpdatedState(theme)
    val dark = settingsColors().dark
    val customStart = customColorStart()
    val source = theme.source ?: ThemeSource.Preset
    val pickPhoto = rememberPhotoColorsPicker { found ->
        onThemeChange(current.copy(source = ThemeSource.Photo, photoColors = found, photoSeed = found.first()))
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PresetNames.indices.chunked(4).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    row.forEach { index ->
                        ColorDot(
                            AppColorSchemes.palettePreview(index, dark).first(), stringResource(PresetNames[index]),
                            selected = source == ThemeSource.Preset && theme.palette == index
                        ) { onThemeChange(theme.copy(source = ThemeSource.Preset, palette = index)) }
                    }
                }
            }
            ColorSourceRow(
                stringResource(Res.string.ritmo_monochrome), stringResource(Res.string.color_monochrome_material_desc),
                source == ThemeSource.Preset && theme.palette == ThemeSettings.MONOCHROME_PALETTE, mark = { ColorSourceMark(HalfAndHalf) }
            ) { onThemeChange(theme.copy(source = ThemeSource.Preset, palette = ThemeSettings.MONOCHROME_PALETTE)) }
            if (systemAvailable) ColorSourceRow(
                stringResource(Res.string.color_phone), stringResource(Res.string.theme_system_desc), source == ThemeSource.System,
                mark = { PhotoMark(wallpaperColors) }
            ) { onThemeChange(theme.copy(source = ThemeSource.System)) }
            ColorSourceRow(
                stringResource(Res.string.ritmo_custom), stringResource(Res.string.color_custom_material_desc), source == ThemeSource.Custom,
                mark = { ToneCircle(AppColorSchemes.previews(theme.customSeed ?: customStart, theme.style, dark), Modifier.fillMaxSize()) }
            ) { onThemeChange(theme.copy(source = ThemeSource.Custom, customSeed = theme.customSeed ?: customStart)) }
            ColorSourceRow(
                stringResource(Res.string.theme_source_photo), stringResource(Res.string.color_photo_desc), source == ThemeSource.Photo,
                mark = { PhotoMark(theme.photoColors) }
            ) { if (theme.photoColors.isEmpty()) pickPhoto() else onThemeChange(theme.copy(source = ThemeSource.Photo)) }
        }
        when (source) {
            ThemeSource.Preset -> Unit
            ThemeSource.System -> WallpaperColors(theme, wallpaperColors, onThemeChange)
            ThemeSource.Photo -> PhotoColors(theme.photoColors, pickPhoto) { color ->
                ToneDot(AppColorSchemes.previews(color, theme.style, dark), theme.photoSeed == color) { onThemeChange(theme.copy(photoSeed = color)) }
            }
            ThemeSource.Custom -> CustomColor(theme, customStart, onThemeChange, advanced)
        }
    }
}

/** The wallpaper's colours: the one the system chose, or any of the others. */
@Composable
private fun WallpaperColors(theme: ThemeSettings, wallpaperColors: List<Int>, onThemeChange: (ThemeSettings) -> Unit) {
    val colors = settingsColors()
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).selectableGroup(), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val auto = theme.dynamicColorSeed == null
        RedesignChip(stringResource(Res.string.theme_system_auto), auto, colors, icon = if (auto) Icons.Rounded.Check else null) {
            onThemeChange(theme.copy(dynamicColorSeed = null))
        }
        wallpaperColors.forEach { color ->
            ToneDot(AppColorSchemes.previews(color, theme.style, colors.dark), theme.dynamicColorSeed == color) { onThemeChange(theme.copy(dynamicColorSeed = color)) }
        }
    }
}

@Composable
private fun CustomColor(theme: ThemeSettings, start: Int, onThemeChange: (ThemeSettings) -> Unit, advanced: Boolean) {
    val colors = settingsColors()
    val current by rememberUpdatedState(theme)
    val seed = theme.customSeed ?: start
    // The sliders move a local colour; the theme is written when a finger lifts, not at every frame
    var hue by remember { mutableFloatStateOf(Color(seed).toHSV()[0]) }
    var saturation by remember { mutableFloatStateOf(Color(seed).toHSV()[1]) }
    var brightness by remember { mutableFloatStateOf(Color(seed).toHSV()[2].coerceAtLeast(0.15f)) }
    val color = Color.fromHSV(hue, saturation, brightness)
    LaunchedEffect(seed) {
        if (color.toArgb() != seed) {
            val hsv = Color(seed).toHSV()
            hue = hsv[0]; saturation = hsv[1]; brightness = hsv[2].coerceAtLeast(0.15f)
        }
    }
    fun commit() { onThemeChange(current.copy(customSeed = Color.fromHSV(hue, saturation, brightness).toArgb())) }

    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(Modifier.size(64.dp).background(color, CircleShape))
        HexField(color.toArgb(), onHex = { argb -> onThemeChange(current.copy(customSeed = argb)) }, modifier = Modifier.weight(1f))
    }
    HueSlider(stringResource(Res.string.hue), hue, color, onChange = { hue = it }, onFinished = ::commit)
    ColorSlider(
        stringResource(Res.string.saturation), "${(saturation * 100).toInt()}%", saturation, { saturation = it }, 0f..1f,
        listOf(Color.fromHSV(hue, 0f, brightness), Color.fromHSV(hue, 1f, brightness)), color, colors, onFinished = ::commit
    )
    ColorSlider(
        stringResource(Res.string.brightness), "${(brightness * 100).toInt()}%", brightness, { brightness = it }, 0.15f..1f,
        listOf(Color(0xFF111111), Color.fromHSV(hue, saturation, 1f)), color, colors, onFinished = ::commit
    )
    // The setup keeps to the colour itself; accents, tint and saved themes live in Settings
    if (advanced) {
        AdvancedColors(theme, onThemeChange)
        SavedThemes(theme, seed, onThemeChange)
    }
}

/** The other colours of a custom theme, folded away until they are wanted. */
@Composable
private fun AdvancedColors(theme: ThemeSettings, onThemeChange: (ThemeSettings) -> Unit) {
    val colors = settingsColors()
    val current by rememberUpdatedState(theme)
    val manual = theme.secondaryHue != null || theme.tertiaryHue != null
    var open by remember { mutableStateOf(manual || theme.neutralTint != null || SettingsTarget.wanted == SettingKey.AdvancedColors) }
    val turn by animateFloatAsState(if (open) 180f else 0f, tween(RedesignMotion.OPEN, easing = RedesignMotion.Smooth), label = "chevron")
    val primaryHue = Color(theme.customSeed ?: 0).toHSV()[0]
    Row(
        Modifier.settingsTarget(SettingKey.AdvancedColors, corner = 26.dp, inset = 0.dp).fillMaxWidth()
            .redesignButton(RoundedCornerShape(26.dp), colors.track) { open = !open }.heightIn(min = 52.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(Res.string.theme_advanced), fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on)
            PickerHint(Res.string.theme_advanced_desc)
        }
        Icon(Icons.Rounded.ExpandMore, contentDescription = null, tint = colors.onVariant, modifier = Modifier.graphicsLayer { rotationZ = turn })
    }
    AnimatedVisibility(open) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(Res.string.theme_accents), fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on)
            RedesignSwitch(
                listOf(false to stringResource(Res.string.theme_accents_auto), true to stringResource(Res.string.theme_accents_manual)), manual,
                onSelect = { own ->
                    onThemeChange(
                        if (!own) theme.copy(secondaryHue = null, tertiaryHue = null)
                        else theme.copy(secondaryHue = (primaryHue.toInt() + 60) % 360, tertiaryHue = (primaryHue.toInt() + 150) % 360)
                    )
                },
                colors = colors
            )
            if (manual) {
                var secondary by remember { mutableFloatStateOf((theme.secondaryHue ?: 0).toFloat()) }
                var tertiary by remember { mutableFloatStateOf((theme.tertiaryHue ?: 0).toFloat()) }
                HueSlider(stringResource(Res.string.theme_secondary), secondary, MaterialTheme.colorScheme.secondary, { secondary = it }) {
                    onThemeChange(current.copy(secondaryHue = secondary.toInt() % 360))
                }
                HueSlider(stringResource(Res.string.theme_tertiary), tertiary, MaterialTheme.colorScheme.tertiary, { tertiary = it }) {
                    onThemeChange(current.copy(tertiaryHue = tertiary.toInt() % 360))
                }
            }
            var tint by remember(theme.neutralTint) { mutableFloatStateOf((theme.neutralTint ?: DEFAULT_TINT).toFloat()) }
            Column {
                ColorSlider(
                    stringResource(Res.string.theme_tint), if (theme.neutralTint == null) stringResource(Res.string.theme_tint_auto) else "${tint.toInt()}",
                    // Whole steps under the finger too: what is written is a whole number, and the knob would jump to it
                    tint, { tint = it.roundToInt().toFloat() }, 0f..24f,
                    listOf(Color.fromHSV(primaryHue, 0f, 0.35f), Color.fromHSV(primaryHue, 0.6f, 0.45f)),
                    MaterialTheme.colorScheme.surfaceContainerHighest, colors
                ) { onThemeChange(current.copy(neutralTint = tint.toInt())) }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    PickerHint(Res.string.theme_tint_neutral)
                    PickerHint(Res.string.theme_tint_colorful)
                }
                if (theme.neutralTint != null) SettingsTextAction(stringResource(Res.string.reset)) { onThemeChange(theme.copy(neutralTint = null)) }
            }
        }
    }
}

@Composable
private fun SavedThemes(theme: ThemeSettings, seed: Int, onThemeChange: (ThemeSettings) -> Unit) {
    val colors = settingsColors()
    val nextName = stringResource(Res.string.theme_saved_name, theme.saved.size + 1)
    Column(Modifier.settingsTarget(SettingKey.SavedThemes, corner = 16.dp, inset = (-8).dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PickerLabel(stringResource(Res.string.theme_saved))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            theme.saved.forEachIndexed { index, saved ->
                val remove = stringResource(Res.string.theme_saved_remove, saved.name)
                Row(
                    Modifier.redesignButton(CircleShape, colors.track) { onThemeChange(theme.applying(saved)) }.padding(start = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(24.dp).background(Color(saved.seed), CircleShape))
                    Text(saved.name, fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = colors.on, modifier = Modifier.padding(start = 8.dp))
                    Box(
                        Modifier.size(40.dp).redesignPress(role = Role.Button) { onThemeChange(theme.copy(saved = theme.saved.filterIndexed { i, _ -> i != index })) },
                        contentAlignment = Alignment.Center
                    ) { Icon(Icons.Rounded.Close, contentDescription = remove, tint = colors.onVariant, modifier = Modifier.size(16.dp)) }
                }
            }
            SheetButton(stringResource(Res.string.theme_save), colors, icon = Icons.Rounded.Add, height = 40.dp) {
                val saved = SavedTheme(nextName, seed, theme.style, theme.secondaryHue, theme.tertiaryHue, theme.neutralTint)
                onThemeChange(theme.copy(saved = theme.saved + saved))
            }
        }
    }
}

/** The name of the scheme in use, or null on the fixed palettes, where it changes nothing. */
@Composable
internal fun ThemeSettings.schemeName(systemAvailable: Boolean): String? =
    if (hasScheme(systemAvailable)) SchemeNames.getOrNull(style)?.let { stringResource(it) } else null

private fun ThemeSettings.hasScheme(systemAvailable: Boolean) =
    materialSource(systemAvailable).let { it is ColorSource.Seed || it is ColorSource.SystemDynamic }

/** The nine schemes on the colour in use, greyed out for the fixed palettes, with a line about them. */
@Composable
internal fun SchemeGrid(theme: ThemeSettings, systemAvailable: Boolean, wallpaperColors: List<Int>, onThemeChange: (ThemeSettings) -> Unit) {
    val colors = settingsColors()
    val currentPrimary = MaterialTheme.colorScheme.primary.toArgb()
    val seed = when (val resolved = theme.materialSource(systemAvailable)) {
        is ColorSource.Seed -> resolved.seed
        is ColorSource.SystemDynamic -> theme.dynamicColorSeed ?: wallpaperColors.firstOrNull() ?: currentPrimary
        else -> null
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SchemeNames.indices.chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).alpha(if (seed == null) 0.4f else 1f).selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { index ->
                    val on = seed != null && theme.style == index
                    val press = rememberRedesignPress()
                    val shape = RoundedCornerShape(18.dp)
                    Column(
                        Modifier.weight(1f).fillMaxHeight().pressShrink(press)
                            .background(if (on) colors.track else Color.Transparent, shape)
                            .border(if (on) 1.5.dp else 1.dp, if (on) colors.accent else colors.separator, shape)
                            .selectable(on, press.interaction, null, enabled = seed != null, role = Role.RadioButton) { onThemeChange(theme.copy(style = index)) }
                            .padding(horizontal = 4.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ToneCircle(AppColorSchemes.previews(seed ?: currentPrimary, index, colors.dark), Modifier.size(36.dp))
                        Text(
                            stringResource(SchemeNames[index]), fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Bold,
                            color = if (on) colors.on else colors.onVariant, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
        PickerHint(if (seed == null) Res.string.theme_style_fixed else Res.string.theme_style_hint)
    }
}
