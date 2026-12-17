package com.emanuel5014.trainable.ui.screens.settings

import com.emanuel5014.trainable.ui.components.localizedNavItems
import com.emanuel5014.trainable.ui.screens.dashboard.dashboardDate
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tab
import androidx.compose.material.icons.rounded.ToggleOn
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.model.AppStyle
import com.emanuel5014.trainable.data.model.GlassPart
import com.emanuel5014.trainable.data.model.GlassSettings
import com.emanuel5014.trainable.data.model.NavBarStyle
import com.emanuel5014.trainable.data.model.ScreenBackground
import com.emanuel5014.trainable.data.model.ScreenBackgroundStyle
import com.emanuel5014.trainable.data.model.ThemeSettings
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.app_style_material
import com.emanuel5014.trainable.sharedui.resources.app_style_material_desc
import com.emanuel5014.trainable.sharedui.resources.app_style_ritmo
import com.emanuel5014.trainable.sharedui.resources.app_style_ritmo_desc
import com.emanuel5014.trainable.sharedui.resources.appearance_intro
import com.emanuel5014.trainable.sharedui.resources.appearance_preview
import com.emanuel5014.trainable.sharedui.resources.appearance_reset
import com.emanuel5014.trainable.sharedui.resources.appearance_reset_text
import com.emanuel5014.trainable.sharedui.resources.glass_blur
import com.emanuel5014.trainable.sharedui.resources.glass_blur_desc
import com.emanuel5014.trainable.sharedui.resources.glass_intensity
import com.emanuel5014.trainable.sharedui.resources.glass_intensity_desc
import com.emanuel5014.trainable.sharedui.resources.glass_jiggle
import com.emanuel5014.trainable.sharedui.resources.glass_jiggle_desc
import com.emanuel5014.trainable.sharedui.resources.glass_part_action_buttons
import com.emanuel5014.trainable.sharedui.resources.glass_part_action_buttons_desc
import com.emanuel5014.trainable.sharedui.resources.glass_part_cards
import com.emanuel5014.trainable.sharedui.resources.glass_part_cards_desc
import com.emanuel5014.trainable.sharedui.resources.glass_part_header_buttons
import com.emanuel5014.trainable.sharedui.resources.glass_part_header_buttons_desc
import com.emanuel5014.trainable.sharedui.resources.glass_part_nav_bar
import com.emanuel5014.trainable.sharedui.resources.glass_part_nav_bar_desc
import com.emanuel5014.trainable.sharedui.resources.glass_part_nav_bar_needs_floating
import com.emanuel5014.trainable.sharedui.resources.glass_part_overlays
import com.emanuel5014.trainable.sharedui.resources.glass_part_overlays_desc
import com.emanuel5014.trainable.sharedui.resources.glass_part_search_bars
import com.emanuel5014.trainable.sharedui.resources.glass_part_search_bars_desc
import com.emanuel5014.trainable.sharedui.resources.glass_part_sliders
import com.emanuel5014.trainable.sharedui.resources.glass_part_sliders_desc
import com.emanuel5014.trainable.sharedui.resources.glass_part_switches
import com.emanuel5014.trainable.sharedui.resources.glass_part_switches_desc
import com.emanuel5014.trainable.sharedui.resources.glass_part_tabs
import com.emanuel5014.trainable.sharedui.resources.glass_part_tabs_desc
import com.emanuel5014.trainable.sharedui.resources.glass_part_workout_nav
import com.emanuel5014.trainable.sharedui.resources.glass_part_workout_nav_desc
import com.emanuel5014.trainable.sharedui.resources.glass_part_workout_panel
import com.emanuel5014.trainable.sharedui.resources.glass_part_workout_panel_desc
import com.emanuel5014.trainable.sharedui.resources.glass_parts
import com.emanuel5014.trainable.sharedui.resources.glass_stretch
import com.emanuel5014.trainable.sharedui.resources.glass_stretch_desc
import com.emanuel5014.trainable.sharedui.resources.liquid_glass
import com.emanuel5014.trainable.sharedui.resources.liquid_glass_desc
import com.emanuel5014.trainable.sharedui.resources.liquid_glass_unavailable
import com.emanuel5014.trainable.sharedui.resources.membership_title
import com.emanuel5014.trainable.sharedui.resources.nav_dashboard
import com.emanuel5014.trainable.sharedui.resources.personalization_title
import com.emanuel5014.trainable.sharedui.resources.reset
import com.emanuel5014.trainable.sharedui.resources.home_suggested
import com.emanuel5014.trainable.sharedui.resources.theme_contrast_desc
import com.emanuel5014.trainable.sharedui.resources.theme_contrast_high
import com.emanuel5014.trainable.sharedui.resources.theme_contrast_medium
import com.emanuel5014.trainable.sharedui.resources.theme_contrast_standard
import com.emanuel5014.trainable.sharedui.resources.theme_mode_dark
import com.emanuel5014.trainable.sharedui.resources.theme_mode_light
import com.emanuel5014.trainable.sharedui.resources.theme_pure_black
import com.emanuel5014.trainable.sharedui.resources.theme_pure_black_desc
import com.emanuel5014.trainable.sharedui.resources.theme_section_color
import com.emanuel5014.trainable.sharedui.resources.theme_section_contrast
import com.emanuel5014.trainable.sharedui.resources.theme_section_mode
import com.emanuel5014.trainable.sharedui.resources.theme_section_scheme
import com.emanuel5014.trainable.sharedui.resources.theme_section_style
import com.emanuel5014.trainable.sharedui.resources.theme_source_system
import com.emanuel5014.trainable.sharedui.resources.weekly_goal
import com.emanuel5014.trainable.ui.redesign.RedesignCard
import com.emanuel5014.trainable.ui.redesign.RedesignConfirm
import com.emanuel5014.trainable.ui.redesign.RedesignSwitch
import com.emanuel5014.trainable.ui.redesign.RedesignToggle
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import kotlin.math.roundToInt
import kotlin.time.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Settings › Appearance: the style (Ritmo or Material 3) with a small Dashboard that shows it, then what the style in
 * use offers (its colours, Material's scheme and contrast, Ritmo's background), the mode and Liquid Glass. Every change
 * is written at once and the whole app, this page included, repaints with it.
 */
@Composable
fun PersonalizationSettingsContent(
    onNavigateBack: () -> Unit,
    state: SettingsState,
    wallpaperColors: List<Int> = emptyList(),
    dynamicColorSupported: Boolean = false,
    glassSupported: Boolean = false,
    /** The glass parts this platform draws; the others get no switch. */
    glassParts: Set<GlassPart> = GlassPart.entries.toSet(),
    /** What the overlays switch says; Android names the version it needs, iOS has no such limit. */
    overlaysDescription: StringResource = Res.string.glass_part_overlays_desc,
    /** False on iOS: the system never shares the wallpaper, so there is no wallpaper colour at all. */
    showDynamicColor: Boolean = true
) {
    val themeSettings by state.themeSettings.collectAsState()
    val themeMode by state.themeMode.collectAsState()
    val glassSettings by state.glassSettings.collectAsState()
    val navBarStyle by state.navBarStyle.collectAsState()
    val background by state.screenBackground.collectAsState()
    val systemAvailable = dynamicColorSupported && showDynamicColor

    SettingsPage(stringResource(Res.string.personalization_title), onNavigateBack) {
        val note = LocalSettingsLook.current?.note ?: settingsColors().onVariant
        Text(
            stringResource(Res.string.appearance_intro), fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium, color = note,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        themeSettings?.let { stored ->
            // A theme from before this section is shown (and first written) in its terms
            val theme = remember(stored, systemAvailable, wallpaperColors) { stored.migrated(systemAvailable, wallpaperColors) }
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                AppearancePreview()
                Text(
                    stringResource(Res.string.appearance_preview), fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, color = note,
                    textAlign = TextAlign.Center
                )
            }
            StylePanel(theme, state::setThemeSettings)
            if (theme.appStyle == AppStyle.Ritmo) {
                RitmoColorPanel(theme, state::setThemeSettings)
                // Only Ritmo draws something behind the screens: Material keeps its tonal surface
                ScreenBackgroundPanel(
                    background, state::setScreenBackgroundStyle, state::setScreenBackgroundIntensity, onPhotoSaved = state::setScreenBackgroundPhoto
                )
            } else {
                SettingsPanel {
                    PickerHeader(stringResource(Res.string.theme_section_color), theme.colorName())
                    MaterialColorPicker(theme, systemAvailable, wallpaperColors, state::setThemeSettings)
                }
                SettingsPanel {
                    PickerHeader(stringResource(Res.string.theme_section_scheme), theme.schemeName(systemAvailable))
                    SchemeGrid(theme, systemAvailable, wallpaperColors, state::setThemeSettings)
                    Box(Modifier.fillMaxWidth().height(1.dp).background(settingsColors().separator))
                    PickerHeader(stringResource(Res.string.theme_section_contrast))
                    RedesignSwitch(
                        listOf(
                            0 to stringResource(Res.string.theme_contrast_standard), 1 to stringResource(Res.string.theme_contrast_medium),
                            2 to stringResource(Res.string.theme_contrast_high)
                        ),
                        theme.contrast, { state.setThemeSettings(theme.copy(contrast = it)) }, settingsColors()
                    )
                    PickerHint(Res.string.theme_contrast_desc)
                }
            }
            ModePanel(theme, themeMode, state::setThemeMode, state::setThemeSettings)
            LiquidGlassGroup(glassSettings, glassSupported, glassParts, overlaysDescription, navBarStyle == NavBarStyle.Floating, state)
            RestoreDefaults(theme, themeMode, background, systemAvailable, state)
        }
    }
}

// --- The preview ---

/** The Dashboard in small, drawn with the colours in use. It says nothing: what it shows is made up. */
@Composable
private fun AppearancePreview() {
    val colors = settingsColors()
    val onPage = LocalSettingsLook.current?.solid ?: colors
    val today = remember { Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date }
    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp).clearAndSetSemantics { }, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                Text(
                    dashboardDate(today).replaceFirstChar { it.uppercase() }, fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    color = if (colors.material) colors.accent else onPage.on
                )
                Text(stringResource(Res.string.nav_dashboard), fontSize = 22.sp, lineHeight = 27.sp, fontWeight = FontWeight.SemiBold, color = onPage.on, maxLines = 1)
            }
            Row(
                Modifier.border(1.dp, colors.accent, CircleShape).padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(Modifier.size(28.dp).background(colors.pick, CircleShape))
                SampleText(stringResource(Res.string.membership_title), 12, onPage.on)
            }
        }
        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SampleCard {
                Row(Modifier.fillMaxHeight(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Canvas(Modifier.size(48.dp)) {
                        val stroke = Stroke(6.dp.toPx(), cap = StrokeCap.Round)
                        val inset = stroke.width / 2
                        val ring = Size(size.width - stroke.width, size.height - stroke.width)
                        drawArc(colors.track, 0f, 360f, false, Offset(inset, inset), ring, style = stroke)
                        drawArc(colors.gradient, -90f, 120f, false, Offset(inset, inset), ring, style = stroke)
                    }
                    Column(Modifier.weight(1f)) {
                        Text("1/3", fontSize = 22.sp, lineHeight = 27.sp, fontWeight = FontWeight.Bold, color = colors.on)
                        Text(
                            stringResource(Res.string.weekly_goal), fontSize = 10.sp, lineHeight = 13.sp, fontWeight = FontWeight.Bold,
                            color = colors.onVariant, maxLines = 2, overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            SampleCard {
                Box(Modifier.size(34.dp).background(colors.tile, RoundedCornerShape(11.dp)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.FitnessCenter, contentDescription = null, tint = colors.onTile, modifier = Modifier.size(18.dp))
                }
                SampleText(stringResource(Res.string.home_suggested), 10, colors.onVariant, Modifier.padding(top = 8.dp))
                SampleText("Upper day", 14, colors.on)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.background(colors.cardHigh, CircleShape).border(1.dp, colors.separator, CircleShape).padding(3.dp)) {
                localizedNavItems().forEachIndexed { index, item ->
                    Box(
                        Modifier.width(38.dp).height(28.dp).background(if (index == 0) colors.action else Color.Transparent, CircleShape),
                        contentAlignment = Alignment.Center
                    ) { Icon(item.icon, contentDescription = null, tint = if (index == 0) colors.onAction else colors.on, modifier = Modifier.size(16.dp)) }
                }
            }
            Box(Modifier.size(36.dp).background(colors.action, CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Bolt, contentDescription = null, tint = colors.onAction, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun RowScope.SampleCard(content: @Composable ColumnScope.() -> Unit) = RedesignCard(
    body = settingsColors().cardHigh, modifier = Modifier.weight(1f).fillMaxHeight(), radius = 20.dp, contentPadding = PaddingValues(12.dp), content = content
)

@Composable
private fun SampleText(text: String, size: Int, color: Color, modifier: Modifier = Modifier) = Text(
    text, fontSize = size.sp, lineHeight = (size + 4).sp, fontWeight = FontWeight.Bold, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis,
    modifier = modifier
)

// --- Style, mode, defaults ---

@Composable
private fun StylePanel(theme: ThemeSettings, onThemeChange: (ThemeSettings) -> Unit) = SettingsPanel {
    PickerHeader(stringResource(Res.string.theme_section_style))
    RedesignSwitch(
        listOf(AppStyle.Ritmo to stringResource(Res.string.app_style_ritmo), AppStyle.Material to stringResource(Res.string.app_style_material)),
        theme.appStyle, { onThemeChange(theme.copy(appStyle = it)) }, settingsColors()
    )
    PickerHint(if (theme.appStyle == AppStyle.Ritmo) Res.string.app_style_ritmo_desc else Res.string.app_style_material_desc)
}

@Composable
private fun ModePanel(theme: ThemeSettings, themeMode: Int, onModeChange: (Int) -> Unit, onThemeChange: (ThemeSettings) -> Unit) = SettingsPanel {
    val colors = settingsColors()
    PickerHeader(stringResource(Res.string.theme_section_mode))
    RedesignSwitch(
        listOf(
            0 to stringResource(Res.string.theme_source_system), 1 to stringResource(Res.string.theme_mode_light),
            2 to stringResource(Res.string.theme_mode_dark)
        ),
        themeMode.coerceIn(0, 2), onModeChange, colors
    )
    // Ritmo's dark mode is pure black already
    if (theme.appStyle == AppStyle.Material) {
        val enabled = themeMode != 1
        Row(
            Modifier.fillMaxWidth().alpha(if (enabled) 1f else 0.4f)
                .toggleable(theme.pureBlack, enabled = enabled, role = Role.Switch) { onThemeChange(theme.copy(pureBlack = it)) },
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(Res.string.theme_pure_black), fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on)
                PickerHint(Res.string.theme_pure_black_desc)
            }
            RedesignToggle(theme.pureBlack, colors, onCheckedChange = null)
        }
    }
}

/** Back to the colours, background and mode of a new app; what was kept on purpose (saved themes, photos) stays. */
@Composable
private fun RestoreDefaults(theme: ThemeSettings, themeMode: Int, background: ScreenBackground, systemAvailable: Boolean, state: SettingsState) {
    val fresh = remember(theme, systemAvailable) {
        ThemeSettings(
            appStyle = theme.appStyle, saved = theme.saved, photoSeed = theme.photoSeed, photoColors = theme.photoColors, customSeed = theme.customSeed,
            ritmoCustom = theme.ritmoCustom
        ).migrated(systemAvailable, emptyList())
    }
    val changed = theme != fresh || themeMode != 0 ||
        background.style != ScreenBackgroundStyle.Default || background.intensity != ScreenBackground.DEFAULT_INTENSITY
    var asking by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        SheetButton(stringResource(Res.string.appearance_reset), settingsColors(), icon = Icons.Rounded.RestartAlt, danger = true, enabled = changed) { asking = true }
    }
    if (asking) RedesignConfirm(
        stringResource(Res.string.appearance_reset), stringResource(Res.string.appearance_reset_text), stringResource(Res.string.reset),
        rememberRedesignColors(), onDismiss = { asking = false }, danger = true
    ) {
        asking = false
        state.setThemeSettings(fresh)
        state.setThemeMode(0)
        state.setScreenBackgroundStyle(ScreenBackgroundStyle.Default)
        state.setScreenBackgroundIntensity(ScreenBackground.DEFAULT_INTENSITY)
    }
}

// --- Liquid Glass ---

/** A part of the app that can be glass, as the list of them shows it. */
private class GlassPartRow(val part: GlassPart, val icon: ImageVector, val title: StringResource, val description: StringResource)

private val GlassPartRows = listOf(
    GlassPartRow(GlassPart.Cards, Icons.Rounded.ViewAgenda, Res.string.glass_part_cards, Res.string.glass_part_cards_desc),
    GlassPartRow(GlassPart.NavBar, Icons.Rounded.Dashboard, Res.string.glass_part_nav_bar, Res.string.glass_part_nav_bar_desc),
    GlassPartRow(GlassPart.HeaderButtons, Icons.Rounded.Settings, Res.string.glass_part_header_buttons, Res.string.glass_part_header_buttons_desc),
    GlassPartRow(GlassPart.ActionButtons, Icons.Rounded.Add, Res.string.glass_part_action_buttons, Res.string.glass_part_action_buttons_desc),
    GlassPartRow(GlassPart.WorkoutPanel, Icons.Rounded.FitnessCenter, Res.string.glass_part_workout_panel, Res.string.glass_part_workout_panel_desc),
    GlassPartRow(GlassPart.WorkoutNav, Icons.Rounded.SwapHoriz, Res.string.glass_part_workout_nav, Res.string.glass_part_workout_nav_desc),
    GlassPartRow(GlassPart.Overlays, Icons.Rounded.Layers, Res.string.glass_part_overlays, Res.string.glass_part_overlays_desc),
    GlassPartRow(GlassPart.Switches, Icons.Rounded.ToggleOn, Res.string.glass_part_switches, Res.string.glass_part_switches_desc),
    GlassPartRow(GlassPart.Tabs, Icons.Rounded.Tab, Res.string.glass_part_tabs, Res.string.glass_part_tabs_desc),
    GlassPartRow(GlassPart.SearchBars, Icons.Rounded.Search, Res.string.glass_part_search_bars, Res.string.glass_part_search_bars_desc),
    GlassPartRow(GlassPart.Sliders, Icons.Rounded.Tune, Res.string.glass_part_sliders, Res.string.glass_part_sliders_desc)
)

/** Liquid Glass on/off, how much of it, and on which parts of the app. */
@Composable
private fun LiquidGlassGroup(
    settings: GlassSettings,
    supported: Boolean,
    parts: Set<GlassPart>,
    overlaysDescription: StringResource,
    floatingNavBar: Boolean,
    state: SettingsState
) = SettingsGroup(stringResource(Res.string.liquid_glass)) {
    val on = settings.enabled && supported
    SettingsCard {
        SettingsToggleRow(
            stringResource(Res.string.liquid_glass), on, state::setLiquidGlassEnabled, icon = Icons.Rounded.AutoAwesome, enabled = supported,
            description = stringResource(if (supported) Res.string.liquid_glass_desc else Res.string.liquid_glass_unavailable)
        )
        SettingsReveal(on) {
            SettingsSliderRow(
                stringResource(Res.string.glass_intensity), settings.intensity, state::setGlassIntensity, ::percent, icon = Icons.Rounded.Opacity,
                description = stringResource(Res.string.glass_intensity_desc)
            )
            SettingsSliderRow(
                stringResource(Res.string.glass_blur), settings.blur, state::setGlassBlur, ::percent, icon = Icons.Rounded.BlurOn,
                description = stringResource(Res.string.glass_blur_desc)
            )
            SettingsToggleRow(
                stringResource(Res.string.glass_stretch), settings.stretch, state::setGlassStretch, icon = Icons.Rounded.OpenInFull,
                description = stringResource(Res.string.glass_stretch_desc)
            )
            SettingsToggleRow(
                stringResource(Res.string.glass_jiggle), settings.jiggle, state::setGlassJiggle, icon = Icons.Rounded.Waves,
                description = stringResource(Res.string.glass_jiggle_desc), enabled = floatingNavBar && GlassPart.NavBar in settings.parts
            )
        }
    }
    if (on) {
        SettingsLabel(stringResource(Res.string.glass_parts), Modifier.padding(top = 4.dp))
        SettingsCard {
            GlassPartRows.forEach { row ->
                if (row.part in parts || row.part != GlassPart.Overlays) SettingsToggleRow(
                    stringResource(row.title), row.part in settings.parts, { state.setGlassPart(row.part, it) }, icon = row.icon,
                    description = stringResource(
                        when {
                            row.part == GlassPart.NavBar && !floatingNavBar -> Res.string.glass_part_nav_bar_needs_floating
                            row.part == GlassPart.Overlays -> overlaysDescription
                            else -> row.description
                        }
                    )
                )
            }
        }
    }
}

private fun percent(value: Float) = "${(value * 100).roundToInt()}%"
