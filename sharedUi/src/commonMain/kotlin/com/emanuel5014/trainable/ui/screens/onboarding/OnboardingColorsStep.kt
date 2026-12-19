package com.emanuel5014.trainable.ui.screens.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import com.emanuel5014.trainable.data.model.AppStyle
import com.emanuel5014.trainable.data.model.OriginalLook
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.appearance_intro
import com.emanuel5014.trainable.sharedui.resources.onboarding_colors_more
import com.emanuel5014.trainable.sharedui.resources.onboarding_look_title
import com.emanuel5014.trainable.ui.redesign.RedesignText
import com.emanuel5014.trainable.ui.screens.settings.MaterialPanels
import com.emanuel5014.trainable.ui.screens.settings.ModePanel
import com.emanuel5014.trainable.ui.screens.settings.PreviewScene
import com.emanuel5014.trainable.ui.screens.settings.RitmoColorPanel
import com.emanuel5014.trainable.ui.screens.settings.SettingsNote
import com.emanuel5014.trainable.ui.screens.settings.StylePanel
import org.jetbrains.compose.resources.stringResource

/**
 * "Il tuo stile": Ritmo or Material 3, the colours of the one chosen and light or dark, with the panels of Settings ›
 * Appearance. What is behind the screens, the bar and the glass come in the next step ([LookStep]); accents, background
 * tint and saved themes stay in Settings, and a line says so.
 */
@Composable
fun ColorsStep(model: OnboardingModel, systemAvailable: Boolean, wallpaperColors: List<Int>, hero: @Composable () -> Unit) {
    val stored by model.themeSettings.collectAsState(initial = null)
    val themeMode by model.themeMode.collectAsState(initial = OriginalLook.MODE)

    OnboardingPage(underTopRow = true) {
        hero()
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OnboardingTitle(stringResource(Res.string.onboarding_look_title))
            Text(stringResource(Res.string.appearance_intro), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        val loaded = stored ?: return@OnboardingPage
        // A theme from before the Themes section is shown (and first written) in its terms, as in Settings
        val theme = remember(loaded, systemAvailable, wallpaperColors) { loaded.migrated(systemAvailable, wallpaperColors) }

        LivePreview(model, PreviewScene.Home)
        RedesignText {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                StylePanel(theme, model::setThemeSettings)
                if (theme.appStyle == AppStyle.Ritmo) RitmoColorPanel(theme, model::setThemeSettings)
                else MaterialPanels(theme, systemAvailable, wallpaperColors, model::setThemeSettings, advanced = false)
                ModePanel(theme, themeMode, model::setThemeMode, model::setThemeSettings)
                if (theme.appStyle == AppStyle.Material) SettingsNote(stringResource(Res.string.onboarding_colors_more))
            }
        }
    }
}
