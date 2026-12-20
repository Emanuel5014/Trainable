package com.emanuel5014.trainable.ui.screens.onboarding

import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.SpaceBar
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.sharedui.resources.*
import com.emanuel5014.trainable.ui.screens.settings.SettingsCard
import com.emanuel5014.trainable.ui.screens.settings.SettingsRow
import com.emanuel5014.trainable.ui.screens.settings.settingsColors
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** "Tutto pronto": the check and a summary; each row goes back to its step. */
@Composable
internal fun ReadyStep(
    choices: OnboardingChoices,
    colorsLabel: String,
    themeLabel: String,
    /** Null where nothing is drawn behind the screens (Material 3). */
    backgroundLabel: String?,
    barLabel: String,
    onJumpTo: (OnboardingStep) -> Unit,
    hero: @Composable () -> Unit
) {
    val name by choices.username
    val style by choices.style
    val localOn by choices.autoBackupEnabled
    val localDays by choices.autoBackupFrequency
    OnboardingPage(
        stringResource(Res.string.onboarding_eyebrow_summary),
        if (name.isBlank()) stringResource(Res.string.onboarding_ready_title_no_name) else stringResource(Res.string.onboarding_ready_title, name.trim()),
        hero, stringResource(Res.string.onboarding_ready_desc)
    ) {
        SettingsCard {
            Summary(Icons.Rounded.FitnessCenter, Res.string.onboarding_ready_style, stringResource(style.nameRes())) { onJumpTo(OnboardingStep.Style) }
            Summary(Icons.Rounded.DoneAll, Res.string.onboarding_ready_features, choices.activeFeatureCount().toString()) { onJumpTo(OnboardingStep.Tweaks) }
            Summary(Icons.Rounded.Palette, Res.string.onboarding_ready_colors, colorsLabel) { onJumpTo(OnboardingStep.Colors) }
            Summary(Icons.Rounded.Contrast, Res.string.onboarding_ready_theme, themeLabel) { onJumpTo(OnboardingStep.Colors) }
            if (backgroundLabel != null) Summary(Icons.Rounded.Wallpaper, Res.string.screen_background, backgroundLabel) { onJumpTo(OnboardingStep.Look) }
            Summary(Icons.Rounded.SpaceBar, Res.string.nav_bar_style, barLabel) { onJumpTo(OnboardingStep.Look) }
            Summary(
                Icons.Rounded.Cloud, Res.string.onboarding_ready_backup,
                if (localOn) stringResource(Res.string.backup_enabled, localDays) else stringResource(Res.string.onboarding_ready_backup_off)
            ) { onJumpTo(OnboardingStep.Data) }
        }
    }
}

@Composable
private fun Summary(icon: ImageVector, label: StringResource, value: String, onClick: () -> Unit) = SettingsRow(
    stringResource(label), icon = icon, onClick = onClick,
    trailing = {
        Text(
            value, fontSize = 15.sp, lineHeight = 19.sp, fontWeight = FontWeight.Bold, color = settingsColors().onVariant, textAlign = TextAlign.End,
            modifier = Modifier.widthIn(max = 180.dp)
        )
    }
)
