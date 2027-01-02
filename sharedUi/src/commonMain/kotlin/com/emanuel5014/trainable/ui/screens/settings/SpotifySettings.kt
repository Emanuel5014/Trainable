package com.emanuel5014.trainable.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ArrowOutward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.music_controls
import com.emanuel5014.trainable.sharedui.resources.music_spotify
import com.emanuel5014.trainable.sharedui.resources.music_spotify_bundle
import com.emanuel5014.trainable.sharedui.resources.music_spotify_client_id
import com.emanuel5014.trainable.sharedui.resources.music_spotify_client_id_wrong
import com.emanuel5014.trainable.sharedui.resources.music_spotify_copy
import com.emanuel5014.trainable.sharedui.resources.music_spotify_desc
import com.emanuel5014.trainable.sharedui.resources.music_spotify_intro
import com.emanuel5014.trainable.sharedui.resources.music_spotify_on
import com.emanuel5014.trainable.sharedui.resources.music_spotify_redirect
import com.emanuel5014.trainable.sharedui.resources.music_spotify_active
import com.emanuel5014.trainable.sharedui.resources.music_spotify_set_up
import com.emanuel5014.trainable.sharedui.resources.music_spotify_site
import com.emanuel5014.trainable.sharedui.resources.music_spotify_step1
import com.emanuel5014.trainable.sharedui.resources.music_spotify_step2
import com.emanuel5014.trainable.sharedui.resources.music_spotify_step3
import com.emanuel5014.trainable.sharedui.resources.music_spotify_tip
import com.emanuel5014.trainable.sharedui.resources.remove
import com.emanuel5014.trainable.sharedui.resources.save
import com.emanuel5014.trainable.ui.music.SpotifySetup
import com.emanuel5014.trainable.ui.redesign.FieldLabel
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignSheet
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.SheetTitle
import com.emanuel5014.trainable.ui.redesign.redesignPress
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.screens.settings.search.SettingKey
import com.emanuel5014.trainable.ui.screens.settings.search.settingsTarget
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

private const val SPOTIFY_DASHBOARD = "https://developer.spotify.com/dashboard"

/** What Spotify gives out as a Client ID. */
private val ClientId = Regex("[0-9a-fA-F]{32}")

/** Under the music switch, where Spotify takes a code of the user's own ([SpotifySetup]): it opens how to get one. */
@Composable
internal fun SpotifyRow(setup: SpotifySetup) {
    val saved by setup.clientId.collectAsState(initial = null)
    var open by remember { mutableStateOf(false) }
    SettingsRow(
        stringResource(Res.string.music_spotify), Modifier.settingsTarget(SettingKey.Spotify), nested = true,
        description = stringResource(if (saved.isNullOrEmpty()) Res.string.music_spotify_desc else Res.string.music_spotify_on),
        onClick = { open = true },
        // Says that the row opens something, and whether there is still something to do in it
        trailing = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RowValue(stringResource(if (saved.isNullOrEmpty()) Res.string.music_spotify_set_up else Res.string.music_spotify_active))
                Icon(
                    Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = rememberRedesignColors().accent,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    )
    if (open) SpotifySheet(setup, saved.orEmpty()) { open = false }
}

@Composable
private fun SpotifySheet(setup: SpotifySetup, saved: String, onDismiss: () -> Unit) {
    val colors = rememberRedesignColors()
    val links = LocalUriHandler.current
    var id by remember { mutableStateOf(saved) }
    val valid = ClientId.matches(id)
    RedesignSheet(
        colors = colors, onDismiss = onDismiss,
        header = { SheetTitle(stringResource(Res.string.music_controls), stringResource(Res.string.music_spotify), colors) },
        footer = { close ->
            SheetButton(stringResource(Res.string.save), colors, Modifier.weight(1f), icon = Icons.Rounded.Check, main = true, enabled = valid && id != saved) {
                setup.setClientId(id)
                close()
            }
        },
        spacing = 6.dp
    ) { close ->
        SpotifyText(stringResource(Res.string.music_spotify_intro), colors)
        SpotifyText(stringResource(Res.string.music_spotify_step1), colors, Modifier.padding(top = 10.dp))
        SheetButton(stringResource(Res.string.music_spotify_site), colors, Modifier.padding(top = 4.dp), icon = Icons.Rounded.ArrowOutward) {
            links.openUri(SPOTIFY_DASHBOARD)
        }
        SpotifyText(stringResource(Res.string.music_spotify_step2), colors, Modifier.padding(top = 10.dp))
        CopyValue(stringResource(Res.string.music_spotify_redirect), setup.redirectUri, colors, setup::copy)
        CopyValue(stringResource(Res.string.music_spotify_bundle), setup.bundleId, colors, setup::copy)
        SpotifyText(stringResource(Res.string.music_spotify_step3), colors, Modifier.padding(top = 10.dp))
        SheetField(
            stringResource(Res.string.music_spotify_client_id), id, { typed -> id = typed.trim() }, colors,
            hint = if (id.isNotEmpty() && !valid) stringResource(Res.string.music_spotify_client_id_wrong) else null, wrong = true
        )
        SheetTip(stringResource(Res.string.music_spotify_tip), colors, Modifier.padding(top = 10.dp))
        if (saved.isNotEmpty()) SheetButton(stringResource(Res.string.remove), colors, Modifier.padding(top = 6.dp), danger = true) {
            setup.setClientId("")
            close()
        }
    }
}

@Composable
private fun SpotifyText(text: String, colors: RedesignColors, modifier: Modifier = Modifier) = Text(
    text, fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium, color = colors.onVariant, modifier = modifier.padding(horizontal = 6.dp)
)

/** A value Spotify's form asks for, under its name there: a tap copies it. */
@Composable
private fun CopyValue(label: String, value: String, colors: RedesignColors, onCopy: (String) -> Unit) {
    var copied by remember { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (copied) {
            delay(1500)
            copied = false
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FieldLabel(label, colors)
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(colors.rowBackground)
                .redesignPress(role = Role.Button, onClickLabel = stringResource(Res.string.music_spotify_copy, label)) {
                    onCopy(value)
                    copied = true
                }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(value, Modifier.weight(1f), fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, color = colors.on)
            Icon(
                if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy, contentDescription = null,
                tint = if (copied) colors.accent else colors.onVariant, modifier = Modifier.size(20.dp)
            )
        }
    }
}
