package com.emanuel5014.trainable.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.model.AppStyle
import com.emanuel5014.trainable.data.model.ColorSource
import com.emanuel5014.trainable.data.model.RitmoCustom
import com.emanuel5014.trainable.data.model.RitmoPalette
import com.emanuel5014.trainable.data.model.SavedRitmo
import com.emanuel5014.trainable.data.model.ThemeSettings
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.color_custom_ritmo_desc
import com.emanuel5014.trainable.sharedui.resources.color_monochrome_ritmo_desc
import com.emanuel5014.trainable.sharedui.resources.color_photo_desc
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
import com.emanuel5014.trainable.sharedui.resources.theme_section_color
import com.emanuel5014.trainable.sharedui.resources.theme_source_photo
import com.emanuel5014.trainable.ui.redesign.ColorSlider
import com.emanuel5014.trainable.ui.redesign.pressShrink
import com.emanuel5014.trainable.ui.redesign.rememberRedesignPress
import com.emanuel5014.trainable.ui.screens.settings.search.SettingKey
import com.emanuel5014.trainable.ui.screens.settings.search.settingsPanelTarget
import com.emanuel5014.trainable.ui.theme.fromHSV
import com.emanuel5014.trainable.ui.theme.ritmoGradient
import com.emanuel5014.trainable.ui.theme.toHSV
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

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

/** The palette of Ritmo is the one its photo gives. */
private val ThemeSettings.ritmoOfPhoto: Boolean
    get() = ritmoPalette == RitmoPalette.Custom && photoColors.isNotEmpty() && photoSeed?.let(::ritmoFrom) == ritmoCustom

/** The name of the colour of Ritmo in use. */
@Composable
internal fun ThemeSettings.ritmoColorName(): String =
    stringResource(if (ritmoOfPhoto) Res.string.theme_source_photo else ritmoPalette.label())

/**
 * The colour of Ritmo: its palettes, black and white, one of the user's own (a gradient and an accent) or one built
 * from a photo. The last one is a custom palette like any other, known by being what its photo gives. [advanced] adds the
 * saved colours, there whatever is picked once something is saved (the setup leaves them out).
 */
@Composable
internal fun RitmoColorPanel(theme: ThemeSettings, onThemeChange: (ThemeSettings) -> Unit, advanced: Boolean = true) {
    val current by rememberUpdatedState(theme)
    fun fromPhoto(seed: Int, found: List<Int> = current.photoColors) =
        onThemeChange(current.copy(ritmoPalette = RitmoPalette.Custom, ritmoCustom = ritmoFrom(seed), photoSeed = seed, photoColors = found))

    val pickPhoto = rememberPhotoColorsPicker { found -> fromPhoto(found.first(), found) }
    val custom = theme.ritmoPalette == RitmoPalette.Custom
    // The colours of a photo can be taken as the start of one's own: the editor then opens on them
    var editing by remember { mutableStateOf(false) }
    val ofPhoto = !editing && theme.ritmoOfPhoto
    SettingsPanel(Modifier.settingsPanelTarget(SettingKey.Color)) {
        PickerHeader(stringResource(Res.string.theme_section_color), stringResource(if (ofPhoto) Res.string.theme_source_photo else theme.ritmoPalette.label()))
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                (RitmoPalette.entries - RitmoPalette.Monochrome - RitmoPalette.Custom).forEach { palette ->
                    ColorDot(Color(palette.accent), stringResource(palette.label()), theme.ritmoPalette == palette) { onThemeChange(theme.copy(ritmoPalette = palette)) }
                }
            }
            ColorSourceRow(
                stringResource(Res.string.ritmo_monochrome), stringResource(Res.string.color_monochrome_ritmo_desc),
                theme.ritmoPalette == RitmoPalette.Monochrome, mark = { ColorSourceMark(HalfAndHalf) }
            ) { onThemeChange(theme.copy(ritmoPalette = RitmoPalette.Monochrome)) }
            val own = theme.ritmoCustom ?: RitmoCustom.Default
            ColorSourceRow(
                stringResource(Res.string.ritmo_custom), stringResource(Res.string.color_custom_ritmo_desc), custom && !ofPhoto,
                mark = { ColorSourceMark(Brush.linearGradient(listOf(Color(own.start), Color(own.end)))) }
            ) {
                editing = true
                if (!custom) onThemeChange(theme.copy(ritmoPalette = RitmoPalette.Custom, ritmoCustom = theme.ritmoCustom ?: theme.customStart()))
            }
            ColorSourceRow(
                stringResource(Res.string.theme_source_photo), stringResource(Res.string.color_photo_desc), ofPhoto, mark = { PhotoMark(theme.photoColors) }
            ) {
                editing = false
                theme.photoColors.firstOrNull()?.let { fromPhoto(theme.photoSeed ?: it) } ?: pickPhoto()
            }
        }
        val dark = settingsColors().dark
        val (start, end) = ritmoGradient(theme.ritmoSource, dark)
        Box(Modifier.fillMaxWidth().height(5.dp).background(Brush.horizontalGradient(listOf(start, end)), CircleShape))
        when {
            ofPhoto -> PhotoColors(theme.photoColors, pickPhoto) { ColorDot(Color(it), null, theme.photoSeed == it) { fromPhoto(it) } }
            custom -> RitmoCustomEditor(theme, onThemeChange)
        }
        if (advanced && (custom || theme.ritmoSaved.isNotEmpty())) SavedRitmoColors(theme, custom, onThemeChange)
    }
}

/** The user's own colours of Ritmo kept by name; the ones in use can be added while they are [custom] and not there yet. */
@Composable
private fun SavedRitmoColors(theme: ThemeSettings, custom: Boolean, onThemeChange: (ThemeSettings) -> Unit) {
    val own = theme.ritmoCustom ?: RitmoCustom.Default
    val kept = theme.ritmoSaved.any { it.colors == own }
    SavedColorsPicker(
        saved = theme.ritmoSaved.map {
            SavedColors(it.name, Brush.linearGradient(listOf(Color(it.colors.start), Color(it.colors.accent), Color(it.colors.end))), custom && it.colors == own)
        },
        onApply = { onThemeChange(theme.applying(theme.ritmoSaved[it])) },
        onRemove = { gone -> onThemeChange(theme.copy(ritmoSaved = theme.ritmoSaved.filterIndexed { i, _ -> i != gone })) },
        onSave = if (!custom || kept) null else { name -> onThemeChange(theme.copy(ritmoSaved = theme.ritmoSaved + SavedRitmo(name, own))) }
    )
}

/** The first custom palette starts from the one in use, so nothing jumps. */
private fun ThemeSettings.customStart(): RitmoCustom =
    if (ritmoPalette == RitmoPalette.Monochrome || ritmoPalette == RitmoPalette.Custom) RitmoCustom.Default
    else RitmoCustom(ritmoPalette.start, ritmoPalette.end, ritmoPalette.accent)

/** A palette from one colour of a photo: strong enough for an accent, with a gradient towards the next hue. */
internal fun ritmoFrom(seed: Int): RitmoCustom {
    val (hue, saturation, brightness) = Color(seed).toHSV().toList()
    // A grey stays one: there is no hue in it to bring out
    val strong = if (saturation < 0.12f) saturation else saturation.coerceAtLeast(0.55f)
    val accent = Color.fromHSV(hue, strong, brightness.coerceIn(0.72f, 0.95f)).toArgb()
    return RitmoCustom(accent, Color.fromHSV((hue + 36f) % 360f, strong * 0.85f, 1f).toArgb(), accent)
}

/**
 * This theme in Ritmo, with the colour it has in Material: [primary] is the one on the screen, which tells the greys from
 * the rest and stands for the colours of the phone's wallpaper.
 */
internal fun ThemeSettings.inRitmo(primary: Color): ThemeSettings {
    val ritmo = copy(appStyle = AppStyle.Ritmo)
    if (primary.toHSV().toList()[1] < 0.12f) return ritmo.copy(ritmoPalette = RitmoPalette.Monochrome)
    val seed = (materialSource(systemAvailable = true) as? ColorSource.Seed)?.seed ?: primary.toArgb()
    return ritmo.copy(ritmoPalette = RitmoPalette.Custom, ritmoCustom = ritmoFrom(seed))
}

/** Three wells (start, end, accent): the chosen one takes the hue, the vividness or a hex code. */
@Composable
private fun RitmoCustomEditor(theme: ThemeSettings, onThemeChange: (ThemeSettings) -> Unit) {
    val current by rememberUpdatedState(theme)
    val look = settingsColors()
    val colors = theme.ritmoCustom ?: RitmoCustom.Default
    var well by remember { mutableIntStateOf(2) }
    val argb = when (well) { 0 -> colors.start; 1 -> colors.end; else -> colors.accent }
    // The sliders move a local colour; the theme is written when a finger lifts, not at every frame
    var hue by remember { mutableFloatStateOf(Color(argb).toHSV()[0]) }
    var vividness by remember { mutableFloatStateOf(vividnessOf(argb)) }
    var moved by remember { mutableStateOf(false) }
    val shown = if (moved) vivid(hue, vividness) else Color(argb)
    // Another well, a hex code: the sliders go to its colour. Not the one they have just written, which read back
    // through 8 bits would move the knobs a little after the finger left them
    LaunchedEffect(argb) {
        if (!moved || vivid(hue, vividness).toArgb() != argb) {
            hue = Color(argb).toHSV()[0]
            vividness = vividnessOf(argb)
            moved = false
        }
    }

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

    Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        listOf(
            Res.string.ritmo_well_start to colors.start, Res.string.ritmo_well_end to colors.end, Res.string.ritmo_well_accent to colors.accent
        ).forEachIndexed { index, (label, value) ->
            val on = well == index
            val press = rememberRedesignPress()
            Column(
                modifier = Modifier.weight(1f).pressShrink(press).selectable(on, press.interaction, null, role = Role.RadioButton) { well = index },
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    Modifier.fillMaxWidth().height(54.dp).border(2.dp, if (on) look.accent else Color.Transparent, RoundedCornerShape(20.dp))
                        .padding(5.dp).background(if (on) shown else Color(value), RoundedCornerShape(15.dp))
                )
                Text(
                    stringResource(label), fontSize = 13.sp, lineHeight = 17.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                    color = if (on) look.on else look.onVariant
                )
            }
        }
    }
    HueSlider(stringResource(Res.string.hue), hue, shown, onChange = { hue = it; moved = true }) { write(vivid(hue, vividness).toArgb()) }
    ColorSlider(
        stringResource(Res.string.ritmo_vividness), "${(vividness * 100).toInt()}%", vividness, { vividness = it; moved = true }, 0f..1f,
        listOf(vivid(hue, 0f), vivid(hue, 1f)), shown, look
    ) { write(vivid(hue, vividness).toArgb()) }
    HexField(argb, onHex = ::write, modifier = Modifier.fillMaxWidth())
    PickerHint(Res.string.ritmo_custom_hint)
}

/** From a soft grey-ish tone to the full colour; never so dark or pale that it stops being an accent. */
private fun vivid(hue: Float, vividness: Float): Color =
    Color.fromHSV(hue.coerceIn(0f, 359.9f), 0.18f + 0.82f * vividness, 0.72f + 0.28f * vividness)

private fun vividnessOf(argb: Int): Float = ((Color(argb).toHSV()[1] - 0.18f) / 0.82f).coerceIn(0f, 1f)
