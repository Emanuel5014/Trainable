package com.emanuel5014.trainable.ui.screens.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.remote.ReleaseNotes
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.about
import com.emanuel5014.trainable.sharedui.resources.buy_me_a_coffee
import com.emanuel5014.trainable.sharedui.resources.donors_desc
import com.emanuel5014.trainable.sharedui.resources.donors_title
import com.emanuel5014.trainable.sharedui.resources.ic_github
import com.emanuel5014.trainable.sharedui.resources.star_on_github
import com.emanuel5014.trainable.sharedui.resources.whats_new_settings
import com.emanuel5014.trainable.ui.components.WhatsNewSheet
import com.emanuel5014.trainable.ui.components.bundledReleaseNotes
import com.emanuel5014.trainable.ui.screens.settings.search.SettingKey
import com.emanuel5014.trainable.ui.screens.settings.search.settingsTarget
import com.emanuel5014.trainable.util.releaseCoreVersion
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** About the app, the same on both; the Android updater's rows are supplied only by the Android shell ([updateRows]). */
@Composable
fun AboutSettingsSection(
    versionName: String,
    /** Which app this is, for the notes meant only for one of the two. */
    platform: String,
    language: String,
    onOpenUrl: (String) -> Unit,
    onNavigateToDonors: () -> Unit,
    authorHeart: InlineTextContent? = null,
    updateRows: @Composable () -> Unit = {}
) {
    val colors = settingsColors()
    var easterEggClicks by remember { mutableIntStateOf(0) }
    SettingsGroup(stringResource(Res.string.about)) {
        SettingsCard {
            Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    if (versionName.isBlank()) "Trainable" else "Trainable v$versionName",
                    fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold, color = colors.on
                )
                Text(
                    text = remember {
                        buildAnnotatedString {
                            append("Made with ")
                            appendInlineContent("authorHeart", "❤️")
                            append(" by Emanuel5014")
                        }
                    },
                    inlineContent = authorHeart?.let { mapOf("authorHeart" to it) } ?: emptyMap(),
                    fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium, color = colors.onVariant,
                    modifier = Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                        easterEggClicks++
                        if (easterEggClicks >= 3) {
                            onOpenUrl("https://www.youtube.com/watch?v=5jc_R9_im9w")
                            easterEggClicks = 0
                        }
                    }
                )
            }
            updateRows()
            WhatsNewRow(versionName, platform, language, onOpenUrl)
            SettingsRow(
                stringResource(Res.string.star_on_github), painter = painterResource(Res.drawable.ic_github), external = true,
                onClick = { onOpenUrl("https://github.com/Emanuel5014/Trainable") }, modifier = Modifier.settingsTarget(SettingKey.GitHub)
            )
            SettingsRow(
                stringResource(Res.string.buy_me_a_coffee), icon = Icons.Rounded.LocalCafe, external = true,
                onClick = { onOpenUrl("https://ko-fi.com/emanuel5014") }, modifier = Modifier.settingsTarget(SettingKey.Coffee)
            )
            SettingsRow(
                stringResource(Res.string.donors_title), icon = Icons.Rounded.VolunteerActivism,
                description = stringResource(Res.string.donors_desc), onClick = onNavigateToDonors, modifier = Modifier.settingsTarget(SettingKey.Donors)
            )
        }
    }
}

/** Opens the notes of the installed version; nothing when the build carries none of its own. */
@Composable
private fun WhatsNewRow(versionName: String, platform: String, language: String, onOpenUrl: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val notes by produceState<ReleaseNotes?>(null, versionName, platform) {
        value = bundledReleaseNotes(platform)?.takeIf { releaseCoreVersion(it.version) == releaseCoreVersion(versionName) }
    }
    val shown = notes ?: return
    SettingsRow(
        stringResource(Res.string.whats_new_settings), icon = Icons.Rounded.AutoAwesome, onClick = { open = true },
        modifier = Modifier.settingsTarget(SettingKey.WhatsNew)
    )
    if (open) WhatsNewSheet(shown, language, onOpenUrl, onDismiss = { open = false })
}
