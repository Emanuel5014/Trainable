package com.emanuel5014.trainable.ui.screens.settings

import com.emanuel5014.trainable.sharedui.resources.workout_glow_desc
import com.emanuel5014.trainable.sharedui.resources.workout_glow
import com.emanuel5014.trainable.sharedui.resources.screen_background_intensity
import com.emanuel5014.trainable.data.model.WorkoutGlow
import com.emanuel5014.trainable.sharedui.resources.frosted_windows_unavailable
import com.emanuel5014.trainable.sharedui.resources.frosted_windows_desc
import com.emanuel5014.trainable.sharedui.resources.frosted_windows
import com.emanuel5014.trainable.ui.screens.settings.search.SettingKey
import com.emanuel5014.trainable.ui.screens.settings.search.SettingsIndex
import com.emanuel5014.trainable.ui.screens.settings.search.SettingsTarget
import com.emanuel5014.trainable.ui.screens.settings.search.settingsPanelTarget
import com.emanuel5014.trainable.ui.screens.settings.search.settingsTarget
import com.emanuel5014.trainable.ui.theme.GlassCanBlur
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ToggleOn
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.emanuel5014.trainable.ui.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.model.AppStyle
import com.emanuel5014.trainable.data.model.GlassPart
import com.emanuel5014.trainable.data.model.GlassSettings
import com.emanuel5014.trainable.data.model.NavBarStyle
import com.emanuel5014.trainable.data.model.OriginalLook
import com.emanuel5014.trainable.data.model.ThemeSettings
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.app_style_material
import com.emanuel5014.trainable.sharedui.resources.app_style_material_desc
import com.emanuel5014.trainable.sharedui.resources.app_style_ritmo
import com.emanuel5014.trainable.sharedui.resources.app_style_ritmo_desc
import com.emanuel5014.trainable.sharedui.resources.appearance_intro
import com.emanuel5014.trainable.sharedui.resources.appearance_original
import com.emanuel5014.trainable.sharedui.resources.appearance_original_on
import com.emanuel5014.trainable.sharedui.resources.appearance_reset
import com.emanuel5014.trainable.sharedui.resources.appearance_reset_text
import com.emanuel5014.trainable.sharedui.resources.appearance_tab_bar
import com.emanuel5014.trainable.sharedui.resources.appearance_tab_glass
import com.emanuel5014.trainable.sharedui.resources.glass_blur
import com.emanuel5014.trainable.sharedui.resources.glass_blur_desc
import com.emanuel5014.trainable.sharedui.resources.glass_group_bar
import com.emanuel5014.trainable.sharedui.resources.glass_group_controls
import com.emanuel5014.trainable.sharedui.resources.glass_group_count
import com.emanuel5014.trainable.sharedui.resources.glass_group_screens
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
import com.emanuel5014.trainable.sharedui.resources.glass_part_workout_nav
import com.emanuel5014.trainable.sharedui.resources.glass_part_workout_nav_desc
import com.emanuel5014.trainable.sharedui.resources.glass_part_workout_panel
import com.emanuel5014.trainable.sharedui.resources.glass_part_workout_panel_desc
import com.emanuel5014.trainable.sharedui.resources.glass_parts
import com.emanuel5014.trainable.sharedui.resources.glass_stretch
import com.emanuel5014.trainable.sharedui.resources.glass_stretch_desc
import com.emanuel5014.trainable.sharedui.resources.ic_app_logo
import com.emanuel5014.trainable.sharedui.resources.liquid_glass
import com.emanuel5014.trainable.sharedui.resources.liquid_glass_desc
import com.emanuel5014.trainable.sharedui.resources.liquid_glass_unavailable
import com.emanuel5014.trainable.sharedui.resources.live_pill_workout
import com.emanuel5014.trainable.sharedui.resources.nav_bar_style
import com.emanuel5014.trainable.sharedui.resources.nav_bar_style_classic
import com.emanuel5014.trainable.sharedui.resources.nav_bar_style_classic_desc
import com.emanuel5014.trainable.sharedui.resources.nav_bar_style_expressive
import com.emanuel5014.trainable.sharedui.resources.nav_bar_style_expressive_desc
import com.emanuel5014.trainable.sharedui.resources.nav_bar_style_floating
import com.emanuel5014.trainable.sharedui.resources.nav_bar_style_floating_desc
import com.emanuel5014.trainable.sharedui.resources.personalization_title
import com.emanuel5014.trainable.sharedui.resources.reset
import com.emanuel5014.trainable.sharedui.resources.screen_background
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
import com.emanuel5014.trainable.ui.redesign.GradientLogo
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignConfirm
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.RedesignSwitch
import com.emanuel5014.trainable.ui.redesign.RedesignToggle
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** The parts of the page, one at a time under the preview. */
private enum class LookSection {
    Style, Background, Bar, Glass;

    companion object {
        /** The one a setting is in, which the search's index names by its tab. */
        fun of(key: SettingKey?): LookSection = SettingsIndex.entry(key)?.group.let { tab -> entries.firstOrNull { it.label == tab } } ?: Style
    }
}

/**
 * Settings › Appearance: a word on the look the app was designed with and the way back to it, then a piece of the real
 * app ([AppearancePreview]) that stays in sight while its style, background, bar and glass are changed one section at a
 * time. Every change is written at once and the whole app, this page included, repaints with it.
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
    val workoutGlow by state.workoutGlow.collectAsState()
    val glowIntensity by state.workoutGlowIntensity.collectAsState()
    val systemAvailable = dynamicColorSupported && showDynamicColor

    val scroll = rememberScrollState()
    // Opened from the search, the page starts where the setting is
    var chosen by rememberSaveable { mutableStateOf(LookSection.of(SettingsTarget.wanted)) }
    var group by rememberSaveable { mutableStateOf<GlassGroup?>(GlassGroup.of(SettingsTarget.wanted)) }
    // What is under the finger shows in the preview only, until it is kept
    var liveBackground by remember(background) { mutableStateOf(background) }
    var liveGlass by remember(glassSettings) { mutableStateOf(glassSettings) }
    var liveGlow by remember(glowIntensity) { mutableStateOf(glowIntensity) }
    // The preview of the background turns to a workout while its glow is the thing that changes
    var showGlow by remember { mutableStateOf(false) }
    val spot = remember { PreviewSpot() }
    // The preview and its tabs take over a third of a phone: on a shorter window they scroll away with the rest
    val density = LocalDensity.current
    val window = with(density) { LocalWindowInfo.current.containerSize.height.toDp() }
    val tall = window >= 680.dp
    var pinned by remember { mutableStateOf(0.dp) }
    // A short section still fills the window under the preview, so going from one to the other never moves the page
    val bars = WindowInsets.systemBars.asPaddingValues()
    val room = window - bars.calculateTopPadding() - bars.calculateBottomPadding() - Redesign.TopBarHeight - 8.dp - pinned - GroupGap - 32.dp

    SettingsPage(stringResource(Res.string.personalization_title), onNavigateBack, scroll = scroll, veilFade = if (tall) 4.dp else 28.dp) {
        themeSettings?.let { stored ->
            // A theme from before this section is shown (and first written) in its terms
            val theme = remember(stored, systemAvailable, wallpaperColors) { stored.migrated(systemAvailable, wallpaperColors) }
            val section = chosen
            val scene = when (section) {
                LookSection.Glass -> group?.scene?.takeIf { glassSettings.enabled } ?: PreviewScene.Home
                LookSection.Background -> if (showGlow) PreviewScene.Workout else PreviewScene.Home
                else -> PreviewScene.Home
            }

            OriginalLookCard(
                OriginalLook.isInUse(theme, themeMode, background, navBarStyle, glassSettings, if (workoutGlow) glowIntensity else 0f),
                state::restoreOriginalLook
            )
            Column(Modifier.staysUnderBar(scroll, tall).onSizeChanged { pinned = with(density) { it.height.toDp() } }, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AppearancePreview(
                    scene = scene,
                    background = liveBackground, bar = navBarStyle, glass = liveGlass, spot = spot, workoutGlow = if (workoutGlow) liveGlow else 0f, workoutPanel = section != LookSection.Background
                )
                RedesignSwitch(LookSection.entries.map { it to stringResource(it.label) }, section, { chosen = it }, settingsColors(), onPage = true)
            }
            Column(Modifier.heightIn(min = if (tall) room.coerceAtLeast(0.dp) else 0.dp), verticalArrangement = Arrangement.spacedBy(GroupGap)) {
                when (section) {
                    LookSection.Style -> {
                        StylePanel(theme, state::setThemeSettings)
                        if (theme.appStyle == AppStyle.Ritmo) RitmoColorPanel(theme, state::setThemeSettings)
                        else MaterialPanels(theme, systemAvailable, wallpaperColors, state::setThemeSettings)
                        ModePanel(theme, themeMode, state::setThemeMode, state::setThemeSettings)
                    }
                    LookSection.Background -> {
                        ScreenBackgroundPanel(
                            background, { showGlow = false; state.setScreenBackgroundStyle(it) }, state::setScreenBackgroundIntensity,
                            state::setScreenBackgroundBlur, onPhotoSaved = { showGlow = false; state.setScreenBackgroundPhoto(it) },
                            onLive = { showGlow = false; liveBackground = it }
                        )
                        SettingsCard {
                            WorkoutGlowRows(
                                workoutGlow, glowIntensity, { showGlow = true; state.setWorkoutGlow(it) }, state::setWorkoutGlowIntensity,
                                onSlide = { showGlow = true; liveGlow = it }
                            )
                        }
                    }
                    LookSection.Bar -> NavBarChoice(navBarStyle) {
                        state.setNavBarStyle(it)
                        spot.show(GlassPart.NavBar)
                    }
                    LookSection.Glass -> LiquidGlassGroup(
                        glassSettings, glassSupported, glassParts, overlaysDescription, navBarStyle == NavBarStyle.Floating, state,
                        open = group, onOpen = { group = it }, onLive = { liveGlass = it }, onPart = spot::show
                    )
                }
            }
        }
    }
}

private val LookSection.label: StringResource
    get() = when (this) {
        LookSection.Style -> Res.string.theme_section_style
        LookSection.Background -> Res.string.screen_background
        LookSection.Bar -> Res.string.appearance_tab_bar
        LookSection.Glass -> Res.string.appearance_tab_glass
    }

/** The glow behind a workout and, while it is on, how strong it is, by twentieths; [onSlide] is for the preview that follows the finger. */
@Composable
internal fun WorkoutGlowRows(on: Boolean, intensity: Float, onSwitch: (Boolean) -> Unit, onIntensity: (Float) -> Unit, onSlide: (Float) -> Unit) =
    SettingsNest(on, parent = {
        SettingsToggleRow(
            stringResource(Res.string.workout_glow), on, onSwitch,
            icon = Icons.Rounded.FitnessCenter, description = stringResource(Res.string.workout_glow_desc),
            modifier = Modifier.settingsTarget(SettingKey.WorkoutGlow)
        )
    }) {
        SettingsSliderRow(
            stringResource(Res.string.screen_background_intensity), intensity, onIntensity, label = { "${(it * 100).roundToInt()}%" },
            range = WorkoutGlow.MIN_INTENSITY..1f, steps = ((1f - WorkoutGlow.MIN_INTENSITY) * 20).roundToInt() - 1, nested = true, onSlide = onSlide,
            modifier = Modifier.settingsTarget(SettingKey.GlowIntensity)
        )
    }

/** The app was made around its defaults, and everything can be changed all the same; from here they come back. */
@Composable
internal fun OriginalLookCard(
    inUse: Boolean, onRestore: () -> Unit,
    /** The first time it is read, in the setup: larger, with the logo as it is on the first page. */
    prominent: Boolean = false
) {
    val colors = settingsColors()
    var asking by remember { mutableStateOf(false) }
    SettingsPanel(Modifier.settingsPanelTarget(SettingKey.OriginalLook)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (prominent) GradientLogo(colors, Modifier.size(44.dp))
            else Image(painterResource(Res.drawable.ic_app_logo), contentDescription = null, colorFilter = ColorFilter.tint(colors.on), modifier = Modifier.size(28.dp))
            Text(
                stringResource(Res.string.appearance_original), fontSize = if (prominent) 20.sp else 17.sp, lineHeight = if (prominent) 26.sp else 22.sp,
                fontWeight = FontWeight.Bold, color = colors.on,
                modifier = Modifier.weight(1f)
            )
        }
        Text(
            stringResource(Res.string.appearance_intro), fontSize = if (prominent) 16.sp else 14.sp, lineHeight = if (prominent) 22.sp else 20.sp,
            fontWeight = FontWeight.Medium, color = if (prominent) colors.on else colors.onVariant
        )
        if (inUse) Row(Modifier.heightIn(min = Redesign.TopControl), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            PickedMark()
            Text(stringResource(Res.string.appearance_original_on), fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on)
        } else SheetButton(stringResource(Res.string.appearance_reset), colors, icon = Icons.Rounded.RestartAlt) { asking = true }
    }
    if (asking) RedesignConfirm(
        stringResource(Res.string.appearance_reset), stringResource(Res.string.appearance_reset_text), stringResource(Res.string.reset),
        rememberRedesignColors(), onDismiss = { asking = false }, danger = true
    ) {
        asking = false
        onRestore()
    }
}

// --- Style and mode ---

@Composable
internal fun StylePanel(theme: ThemeSettings, onThemeChange: (ThemeSettings) -> Unit) = SettingsPanel(Modifier.settingsPanelTarget(SettingKey.Style)) {
    PickerHeader(stringResource(Res.string.theme_section_style))
    RedesignSwitch(
        listOf(AppStyle.Ritmo to stringResource(Res.string.app_style_ritmo), AppStyle.Material to stringResource(Res.string.app_style_material)),
        theme.appStyle, { onThemeChange(theme.copy(appStyle = it)) }, settingsColors()
    )
    PickerHint(if (theme.appStyle == AppStyle.Ritmo) Res.string.app_style_ritmo_desc else Res.string.app_style_material_desc)
}

@Composable
internal fun ModePanel(
    theme: ThemeSettings, themeMode: Int, onModeChange: (Int) -> Unit, onThemeChange: (ThemeSettings) -> Unit
) = SettingsPanel(Modifier.settingsPanelTarget(SettingKey.Mode)) {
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
            Modifier.settingsTarget(SettingKey.PureBlack, corner = 16.dp, inset = (-8).dp).fillMaxWidth().alpha(if (enabled) 1f else 0.4f)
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

/** Where Material's colours come from, the scheme that turns them into a theme, and its contrast. */
@Composable
internal fun MaterialPanels(
    theme: ThemeSettings, systemAvailable: Boolean, wallpaperColors: List<Int>, onThemeChange: (ThemeSettings) -> Unit,
    /** Accents, background tint and saved themes too. */
    advanced: Boolean = true
) {
    SettingsPanel(Modifier.settingsPanelTarget(SettingKey.Color)) {
        PickerHeader(stringResource(Res.string.theme_section_color), theme.colorName())
        MaterialColorPicker(theme, systemAvailable, wallpaperColors, onThemeChange, advanced)
    }
    SettingsPanel(Modifier.settingsPanelTarget(SettingKey.Scheme)) {
        PickerHeader(stringResource(Res.string.theme_section_scheme), theme.schemeName(systemAvailable))
        SchemeGrid(theme, systemAvailable, wallpaperColors, onThemeChange)
        if (theme.takesContrast(systemAvailable)) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(settingsColors().separator))
            Column(Modifier.settingsTarget(SettingKey.Contrast, corner = 16.dp, inset = (-8).dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                PickerHeader(stringResource(Res.string.theme_section_contrast))
                RedesignSwitch(
                    listOf(
                        0 to stringResource(Res.string.theme_contrast_standard), 1 to stringResource(Res.string.theme_contrast_medium),
                        2 to stringResource(Res.string.theme_contrast_high)
                    ),
                    theme.contrast, { onThemeChange(theme.copy(contrast = it)) }, settingsColors()
                )
                PickerHint(Res.string.theme_contrast_desc)
            }
        }
    }
}

// --- The bar ---

@Composable
internal fun NavBarChoice(selected: NavBarStyle, onPick: (NavBarStyle) -> Unit) = SettingsGroup(stringResource(Res.string.nav_bar_style)) {
    SettingsCard(Modifier.settingsPanelTarget(SettingKey.NavBar).selectableGroup(), inset = 16.dp) {
        // The one the app was designed with first
        listOf(NavBarStyle.Floating, NavBarStyle.Expressive, NavBarStyle.Classic).forEach { style ->
            SettingsChoiceRow(stringResource(style.title), style == selected, description = stringResource(style.description)) { onPick(style) }
        }
    }
}

internal val NavBarStyle.title: StringResource
    get() = when (this) {
        NavBarStyle.Classic -> Res.string.nav_bar_style_classic
        NavBarStyle.Floating -> Res.string.nav_bar_style_floating
        NavBarStyle.Expressive -> Res.string.nav_bar_style_expressive
    }

private val NavBarStyle.description: StringResource
    get() = when (this) {
        NavBarStyle.Classic -> Res.string.nav_bar_style_classic_desc
        NavBarStyle.Floating -> Res.string.nav_bar_style_floating_desc
        NavBarStyle.Expressive -> Res.string.nav_bar_style_expressive_desc
    }

// --- Liquid Glass ---

/** A part of the app that can be glass. */
private class GlassPartRow(val part: GlassPart, val key: SettingKey, val title: StringResource, val description: StringResource)

/**
 * The parts by where they are met, each group with the piece of the app that shows them. [GlassPart.Tabs] has no row:
 * no screen draws those tabs any more.
 */
private enum class GlassGroup(val icon: ImageVector, val title: StringResource, val scene: PreviewScene, val rows: List<GlassPartRow>) {
    Screens(
        Icons.Rounded.ViewAgenda, Res.string.glass_group_screens, PreviewScene.Screen,
        listOf(
            GlassPartRow(GlassPart.Cards, SettingKey.GlassCards, Res.string.glass_part_cards, Res.string.glass_part_cards_desc),
            GlassPartRow(GlassPart.HeaderButtons, SettingKey.GlassHeaderButtons, Res.string.glass_part_header_buttons, Res.string.glass_part_header_buttons_desc),
            GlassPartRow(GlassPart.SearchBars, SettingKey.GlassSearchBars, Res.string.glass_part_search_bars, Res.string.glass_part_search_bars_desc)
        )
    ),
    Bar(
        Icons.Rounded.Dashboard, Res.string.glass_group_bar, PreviewScene.Home,
        listOf(
            GlassPartRow(GlassPart.NavBar, SettingKey.GlassNavBar, Res.string.glass_part_nav_bar, Res.string.glass_part_nav_bar_desc),
            GlassPartRow(GlassPart.ActionButtons, SettingKey.GlassActionButtons, Res.string.glass_part_action_buttons, Res.string.glass_part_action_buttons_desc)
        )
    ),
    Workout(
        Icons.Rounded.FitnessCenter, Res.string.live_pill_workout, PreviewScene.Workout,
        listOf(
            GlassPartRow(GlassPart.WorkoutPanel, SettingKey.GlassWorkoutPanel, Res.string.glass_part_workout_panel, Res.string.glass_part_workout_panel_desc),
            GlassPartRow(GlassPart.WorkoutNav, SettingKey.GlassWorkoutNav, Res.string.glass_part_workout_nav, Res.string.glass_part_workout_nav_desc)
        )
    ),
    Controls(
        Icons.Rounded.ToggleOn, Res.string.glass_group_controls, PreviewScene.Controls,
        listOf(
            GlassPartRow(GlassPart.Switches, SettingKey.GlassSwitches, Res.string.glass_part_switches, Res.string.glass_part_switches_desc),
            GlassPartRow(GlassPart.Sliders, SettingKey.GlassSliders, Res.string.glass_part_sliders, Res.string.glass_part_sliders_desc)
        )
    ),
    Windows(
        Icons.Rounded.Layers, Res.string.glass_part_overlays, PreviewScene.Window,
        listOf(GlassPartRow(GlassPart.Overlays, SettingKey.GlassOverlays, Res.string.glass_part_overlays, Res.string.glass_part_overlays_desc))
    );

    companion object {
        /** The group to open for a setting the search asks for. */
        fun of(key: SettingKey?): GlassGroup = if (key == SettingKey.GlassJiggle) Bar else entries.firstOrNull { group -> group.rows.any { it.key == key } } ?: Screens
    }
}

/** Liquid Glass on or off, how it looks, and on which parts of the app, one group open at a time: the preview shows that one. */
@Composable
private fun LiquidGlassGroup(
    settings: GlassSettings,
    supported: Boolean,
    parts: Set<GlassPart>,
    overlaysDescription: StringResource,
    floatingNavBar: Boolean,
    state: SettingsState,
    open: GlassGroup?,
    onOpen: (GlassGroup?) -> Unit,
    /** The glass as it would be with what is under the finger. */
    onLive: (GlassSettings) -> Unit,
    /** A part was switched. */
    onPart: (GlassPart) -> Unit
) = Column(verticalArrangement = Arrangement.spacedBy(GroupGap)) {
    val on = settings.enabled && supported
    SettingsCard {
        SettingsToggleRow(
            stringResource(Res.string.frosted_windows), settings.frost && GlassCanBlur, state::setFrostedWindows, icon = Icons.Rounded.BlurOn,
            enabled = GlassCanBlur, description = stringResource(if (GlassCanBlur) Res.string.frosted_windows_desc else Res.string.frosted_windows_unavailable),
            modifier = Modifier.settingsTarget(SettingKey.FrostedPanels)
        )
    }
    SettingsCard {
        SettingsToggleRow(
            stringResource(Res.string.liquid_glass), on, state::setLiquidGlassEnabled, icon = Icons.Rounded.AutoAwesome, enabled = supported,
            description = stringResource(if (supported) Res.string.liquid_glass_desc else Res.string.liquid_glass_unavailable),
            modifier = Modifier.settingsTarget(SettingKey.LiquidGlass)
        )
        SettingsReveal(on) {
            SettingsSliderRow(
                stringResource(Res.string.glass_intensity), settings.intensity, state::setGlassIntensity, ::percent, icon = Icons.Rounded.Opacity,
                description = stringResource(Res.string.glass_intensity_desc), onSlide = { onLive(settings.copy(intensity = it)) },
                modifier = Modifier.settingsTarget(SettingKey.GlassIntensity)
            )
            SettingsSliderRow(
                stringResource(Res.string.glass_blur), settings.blur, state::setGlassBlur, ::percent, icon = Icons.Rounded.BlurOn,
                description = stringResource(Res.string.glass_blur_desc), onSlide = { onLive(settings.copy(blur = it)) },
                modifier = Modifier.settingsTarget(SettingKey.GlassBlur)
            )
            SettingsToggleRow(
                stringResource(Res.string.glass_stretch), settings.stretch, state::setGlassStretch, icon = Icons.Rounded.OpenInFull,
                description = stringResource(Res.string.glass_stretch_desc), modifier = Modifier.settingsTarget(SettingKey.GlassStretch)
            )
        }
    }
    AnimatedVisibility(
        on, enter = fadeIn(tween(RedesignMotion.OPEN)) + expandVertically(tween(RedesignMotion.OPEN, easing = RedesignMotion.Smooth)),
        exit = fadeOut(tween(RedesignMotion.CLOSE)) + shrinkVertically(tween(RedesignMotion.CLOSE, easing = RedesignMotion.Smooth))
    ) {
        SettingsGroup(stringResource(Res.string.glass_parts)) {
            SettingsCard {
                GlassGroup.entries.forEach { group ->
                    // The frost already blurs what is behind the windows
                    val rows = group.rows.filter { it.part in parts && !(it.part == GlassPart.Overlays && settings.frost && GlassCanBlur) }
                    @Composable
                    fun Part(row: GlassPartRow, icon: ImageVector? = null) = SettingsToggleRow(
                        stringResource(row.title), row.part in settings.parts,
                        {
                            onOpen(group)
                            state.setGlassPart(row.part, it)
                            onPart(row.part)
                        },
                        modifier = Modifier.settingsTarget(row.key), icon = icon, nested = icon == null,
                        description = stringResource(
                            when {
                                row.part == GlassPart.NavBar && !floatingNavBar -> Res.string.glass_part_nav_bar_needs_floating
                                row.part == GlassPart.Overlays -> overlaysDescription
                                else -> row.description
                            }
                        )
                    )
                    // A group of one is its own switch
                    if (rows.size == 1) Part(rows.single(), group.icon)
                    else if (rows.isNotEmpty()) SettingsNest(open == group, parent = {
                        GlassGroupRow(group, rows, rows.count { it.part in settings.parts }, open == group) { onOpen(if (open == group) null else group) }
                    }) {
                        rows.forEach { Part(it) }
                        if (group == GlassGroup.Bar) SettingsToggleRow(
                            stringResource(Res.string.glass_jiggle), settings.jiggle, state::setGlassJiggle, nested = true,
                            description = stringResource(Res.string.glass_jiggle_desc), enabled = floatingNavBar && GlassPart.NavBar in settings.parts,
                            modifier = Modifier.settingsTarget(SettingKey.GlassJiggle)
                        )
                    }
                }
            }
        }
    }
}

/** The head of a group: what is in it and how many of its parts are glass. */
@Composable
private fun GlassGroupRow(group: GlassGroup, rows: List<GlassPartRow>, on: Int, open: Boolean, onClick: () -> Unit) {
    val colors = settingsColors()
    val turn by animateFloatAsState(if (open) 180f else 0f, tween(RedesignMotion.OPEN, easing = RedesignMotion.Smooth), label = "chevron")
    SettingsRow(
        stringResource(group.title), Modifier.semantics { if (open) collapse { onClick(); true } else expand { onClick(); true } }, icon = group.icon,
        description = rows.map { stringResource(it.title) }.joinToString(" · "), onClick = onClick,
        trailing = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(Res.string.glass_group_count, on, rows.size), fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold,
                    color = if (on > 0) colors.accent else colors.onVariant, maxLines = 1
                )
                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = colors.onVariant, modifier = Modifier.size(22.dp).rotate(turn))
            }
        }
    )
}

private fun percent(value: Float) = "${(value * 100).roundToInt()}%"
