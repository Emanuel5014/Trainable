package com.emanuel5014.trainable.ui.guide

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.runtime.Composable
import com.emanuel5014.trainable.ui.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.guide_settings_first_steps
import com.emanuel5014.trainable.sharedui.resources.guide_settings_first_steps_desc
import com.emanuel5014.trainable.sharedui.resources.guide_settings_restart
import com.emanuel5014.trainable.sharedui.resources.guide_settings_restart_desc
import com.emanuel5014.trainable.sharedui.resources.guide_settings_restarted
import com.emanuel5014.trainable.sharedui.resources.guide_settings_tips
import com.emanuel5014.trainable.sharedui.resources.guide_settings_tips_desc
import com.emanuel5014.trainable.sharedui.resources.guide_settings_title
import com.emanuel5014.trainable.ui.components.LocalShowMessage
import com.emanuel5014.trainable.ui.screens.settings.SettingsCard
import com.emanuel5014.trainable.ui.screens.settings.SettingsGroup
import com.emanuel5014.trainable.ui.screens.settings.SettingsRow
import com.emanuel5014.trainable.ui.screens.settings.SettingsToggleRow
import com.emanuel5014.trainable.ui.screens.settings.search.SettingKey
import com.emanuel5014.trainable.ui.screens.settings.search.settingsTarget
import org.jetbrains.compose.resources.stringResource

/**
 * Settings › Guide: the tips and the "first steps" card each have their switch, and the whole guide can start
 * again from the beginning. Here is also where who said "no" at the end of the setup turns it on later.
 */
@Composable
fun GuideSettingsSection() {
    val guide = LocalGuide.current ?: return
    val tips by guide.tipsEnabled.collectAsState()
    val firstSteps by guide.firstStepsEnabled.collectAsState()
    val showMessage = LocalShowMessage.current
    val restarted = stringResource(Res.string.guide_settings_restarted)
    SettingsGroup(stringResource(Res.string.guide_settings_title)) {
        SettingsCard {
            SettingsToggleRow(
                stringResource(Res.string.guide_settings_tips), tips, guide::setTipsEnabled,
                icon = Icons.Rounded.TipsAndUpdates, description = stringResource(Res.string.guide_settings_tips_desc),
                modifier = Modifier.settingsTarget(SettingKey.GuideTips)
            )
            SettingsToggleRow(
                stringResource(Res.string.guide_settings_first_steps), firstSteps, guide::setFirstStepsEnabled,
                icon = Icons.Rounded.Checklist, description = stringResource(Res.string.guide_settings_first_steps_desc),
                modifier = Modifier.settingsTarget(SettingKey.GuideFirstSteps)
            )
            SettingsRow(
                stringResource(Res.string.guide_settings_restart), icon = Icons.Rounded.Replay,
                description = stringResource(Res.string.guide_settings_restart_desc),
                onClick = {
                    guide.restart()
                    showMessage(restarted)
                }, modifier = Modifier.settingsTarget(SettingKey.GuideRestart)
            )
        }
    }
}
