package com.emanuel5014.trainable.ui.screens.onboarding

import androidx.compose.runtime.Composable
import com.emanuel5014.trainable.ui.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import com.emanuel5014.trainable.data.model.AppStyle
import com.emanuel5014.trainable.data.model.GlassSettings
import com.emanuel5014.trainable.data.model.OriginalLook
import com.emanuel5014.trainable.data.model.ScreenBackground
import com.emanuel5014.trainable.data.model.WorkoutGlow
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.onboarding_colors_more
import com.emanuel5014.trainable.sharedui.resources.onboarding_look_title
import com.emanuel5014.trainable.sharedui.resources.personalization_title
import com.emanuel5014.trainable.ui.screens.settings.MaterialPanels
import com.emanuel5014.trainable.ui.screens.settings.ModePanel
import com.emanuel5014.trainable.ui.screens.settings.OriginalLookCard
import com.emanuel5014.trainable.ui.screens.settings.PreviewScene
import com.emanuel5014.trainable.ui.screens.settings.RitmoColorPanel
import com.emanuel5014.trainable.ui.screens.settings.SettingsNote
import com.emanuel5014.trainable.ui.screens.settings.StylePanel
import org.jetbrains.compose.resources.stringResource

/**
 * "Il tuo stile": first a word on the look the app was designed with, which can all be changed and comes back from the same
 * card, then Ritmo or Material 3, the colours of the one chosen and light or dark, with the panels of Settings ›
 * Appearance. What is behind the screens, the bar and the glass come in the next step ([LookStep]); accents, background
 * tint and saved themes stay in Settings, and a line says so.
 */
@Composable
internal fun ColorsStep(model: OnboardingModel, systemAvailable: Boolean, wallpaperColors: List<Int>, hero: @Composable () -> Unit) = OnboardingPage(
    stringResource(Res.string.personalization_title), stringResource(Res.string.onboarding_look_title), hero, tightVeil = true
) { scroll ->
    val stored by model.themeSettings.collectAsState(initial = null)
    val themeMode by model.themeMode.collectAsState(initial = OriginalLook.MODE)
    val background by model.screenBackground.collectAsState(initial = ScreenBackground())
    val navBar by model.navBarStyle.collectAsState(initial = OriginalLook.navBar)
    val glass by model.glassSettings.collectAsState(initial = GlassSettings())
    val glow by model.workoutGlowShown.collectAsState(initial = WorkoutGlow.DEFAULT_INTENSITY)
    val loaded = stored ?: return@OnboardingPage
    // A theme from before the Themes section is shown (and first written) in its terms, as in Settings
    val theme = remember(loaded, systemAvailable, wallpaperColors) { loaded.migrated(systemAvailable, wallpaperColors) }

    OriginalLookCard(OriginalLook.isInUse(theme, themeMode, background, navBar, glass, glow), model::restoreOriginalLook, prominent = true)
    LivePreview(model, PreviewScene.Home, scroll)
    StylePanel(theme, model::setThemeSettings)
    if (theme.appStyle == AppStyle.Ritmo) RitmoColorPanel(theme, model::setThemeSettings, advanced = false)
    else MaterialPanels(theme, systemAvailable, wallpaperColors, model::setThemeSettings, advanced = false)
    ModePanel(theme, themeMode, model::setThemeMode, model::setThemeSettings)
    if (theme.appStyle == AppStyle.Material) SettingsNote(stringResource(Res.string.onboarding_colors_more))
}
