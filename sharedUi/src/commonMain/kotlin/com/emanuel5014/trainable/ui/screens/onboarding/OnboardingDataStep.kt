package com.emanuel5014.trainable.ui.screens.onboarding

import androidx.compose.runtime.Composable
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.onboarding_backup_desc
import com.emanuel5014.trainable.sharedui.resources.onboarding_backup_title
import com.emanuel5014.trainable.sharedui.resources.onboarding_data_local
import com.emanuel5014.trainable.sharedui.resources.onboarding_ready_backup
import com.emanuel5014.trainable.ui.screens.settings.SettingsGroup
import org.jetbrains.compose.resources.stringResource

/** "Proteggi i tuoi dati": the folder on the phone, then the user's own Nextcloud. */
@Composable
internal fun DataStep(local: @Composable () -> Unit, nextcloud: @Composable () -> Unit, hero: @Composable () -> Unit) = OnboardingPage(
    stringResource(Res.string.onboarding_ready_backup), stringResource(Res.string.onboarding_backup_title), hero, stringResource(Res.string.onboarding_backup_desc)
) {
    SettingsGroup(stringResource(Res.string.onboarding_data_local)) { local() }
    SettingsGroup(null) { nextcloud() }
}
