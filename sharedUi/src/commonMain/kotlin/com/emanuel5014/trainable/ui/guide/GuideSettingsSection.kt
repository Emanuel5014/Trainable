package com.emanuel5014.trainable.ui.guide

import com.emanuel5014.trainable.ui.util.uppercaseUi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.guide_settings_first_steps
import com.emanuel5014.trainable.sharedui.resources.guide_settings_first_steps_desc
import com.emanuel5014.trainable.sharedui.resources.guide_settings_restart
import com.emanuel5014.trainable.sharedui.resources.guide_settings_restart_desc
import com.emanuel5014.trainable.sharedui.resources.guide_settings_restarted
import com.emanuel5014.trainable.sharedui.resources.guide_settings_tips
import com.emanuel5014.trainable.sharedui.resources.guide_settings_tips_desc
import com.emanuel5014.trainable.sharedui.resources.guide_settings_title
import com.emanuel5014.trainable.ui.components.GymCard
import com.emanuel5014.trainable.ui.components.LocalShowMessage
import com.emanuel5014.trainable.ui.screens.settings.SettingsSection
import com.emanuel5014.trainable.ui.screens.settings.SettingsSwitch
import com.emanuel5014.trainable.ui.theme.OnSurface
import com.emanuel5014.trainable.ui.theme.OnSurfaceVariant
import com.emanuel5014.trainable.ui.theme.Primary
import com.emanuel5014.trainable.ui.theme.Surface
import com.emanuel5014.trainable.ui.theme.SurfaceContainerHigh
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

    SettingsSection(title = stringResource(Res.string.guide_settings_title).uppercaseUi()) {
        GymCard(containerColor = SurfaceContainerHigh) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                GuideSettingRow(
                    icon = Icons.Rounded.TipsAndUpdates,
                    title = stringResource(Res.string.guide_settings_tips),
                    description = stringResource(Res.string.guide_settings_tips_desc)
                ) {
                    SettingsSwitch(checked = tips, onCheckedChange = guide::setTipsEnabled)
                }
                HorizontalDivider(color = Surface.copy(alpha = 0.5f))
                GuideSettingRow(
                    icon = Icons.Rounded.Checklist,
                    title = stringResource(Res.string.guide_settings_first_steps),
                    description = stringResource(Res.string.guide_settings_first_steps_desc)
                ) {
                    SettingsSwitch(checked = firstSteps, onCheckedChange = guide::setFirstStepsEnabled)
                }
                HorizontalDivider(color = Surface.copy(alpha = 0.5f))
                GuideSettingRow(
                    icon = Icons.Rounded.Replay,
                    title = stringResource(Res.string.guide_settings_restart),
                    description = stringResource(Res.string.guide_settings_restart_desc),
                    modifier = Modifier.clickable(role = Role.Button) {
                        guide.restart()
                        showMessage(restarted)
                    }
                )
            }
        }
    }
}

@Composable
private fun GuideSettingRow(
    icon: ImageVector,
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit = {}
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(imageVector = icon, contentDescription = null, tint = Primary, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium, color = OnSurface, fontWeight = FontWeight.ExtraBold)
                Text(description, style = MaterialTheme.typography.bodySmall, color = OnSurfaceVariant)
            }
        }
        Spacer(modifier = Modifier.width(16.dp))
        trailing()
    }
}
