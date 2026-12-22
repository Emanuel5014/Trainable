package com.emanuel5014.trainable.ui.screens.settings

import com.emanuel5014.trainable.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.ui.redesign.DialogButtons
import com.emanuel5014.trainable.ui.redesign.RedesignDialog
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.screens.settings.search.SettingKey
import com.emanuel5014.trainable.ui.screens.settings.search.settingsTarget

/**
 * Android only: the beta-updates switch under "Check for updates". Turning it on first lists the risks and asks;
 * turning it off is immediate. A note in the row says what to expect in either state.
 */
@Composable
fun BetaUpdatesRow(betaOn: Boolean, installedIsBeta: Boolean, onChange: (Boolean) -> Unit) {
    var asking by remember { mutableStateOf(false) }
    SettingsToggleRow(
        stringResource(R.string.beta_updates_title), betaOn, onCheckedChange = { on -> if (on) asking = true else onChange(false) },
        icon = Icons.Rounded.Science,
        description = stringResource(
            when {
                betaOn -> R.string.beta_updates_on_note
                installedIsBeta -> R.string.beta_updates_off_note
                else -> R.string.beta_updates_desc
            }
        ),
        modifier = Modifier.settingsTarget(SettingKey.BetaUpdates)
    )
    if (asking) {
        val colors = rememberRedesignColors()
        RedesignDialog(
            title = stringResource(R.string.beta_updates_dialog_title), colors = colors, onDismiss = { asking = false },
            mark = { DialogMark(Icons.Rounded.Science, colors) },
            body = {
                Text(
                    stringResource(R.string.beta_updates_dialog_text), fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium,
                    color = colors.onVariant, modifier = Modifier.padding(horizontal = 6.dp)
                )
            }
        ) {
            DialogButtons(stringResource(R.string.beta_updates_enable), colors, onDismiss = { asking = false }, onConfirm = {
                asking = false
                onChange(true)
            })
        }
    }
}
