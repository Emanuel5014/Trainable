package com.emanuel5014.trainable.ui.screens.settings

import com.emanuel5014.trainable.R
import android.text.format.DateUtils
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.ui.redesign.RedesignChip
import com.emanuel5014.trainable.ui.redesign.RedesignConfirm
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.screens.settings.search.SettingKey
import com.emanuel5014.trainable.ui.screens.settings.search.settingsTarget
import com.emanuel5014.trainable.webserver.WebBrowser
import com.emanuel5014.trainable.webserver.WebPin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.drop

/** Settings › Local server, Android only: the web dashboard, the code it asks for and the browsers that have it. */
@Composable
fun WebDashboardSettings(
    running: Boolean,
    url: String,
    browsers: List<WebBrowser>,
    currentPin: () -> WebPin?,
    onToggle: () -> Unit,
    onPermissions: (id: String, canEdit: Boolean, canSeeBody: Boolean) -> Unit,
    onRevoke: (String) -> Unit,
    onRevokeAll: () -> Unit
) {
    var confirmAll by remember { mutableStateOf(false) }
    SettingsGroup(stringResource(R.string.web_server_section_title)) {
        SettingsCard {
            SettingsToggleRow(
                stringResource(R.string.web_dashboard), running, onCheckedChange = { onToggle() }, icon = Icons.Rounded.Wifi,
                description = stringResource(if (running) R.string.web_server_active else R.string.web_server_inactive),
                modifier = Modifier.settingsTarget(SettingKey.WebDashboard)
            )
            SettingsReveal(running) {
                WebAddress(url)
                WebPairingCode(currentPin)
            }
            if (running || browsers.isNotEmpty()) WebPairedBrowsers(browsers, onPermissions, onRevoke, onRevokeAll = { confirmAll = true })
        }
        if (running || browsers.isNotEmpty()) SettingsNote(stringResource(R.string.web_http_note))
    }
    if (confirmAll) RedesignConfirm(
        title = stringResource(R.string.web_revoke_all_title), text = stringResource(R.string.web_revoke_all_text),
        confirmLabel = stringResource(R.string.web_revoke_all), colors = rememberRedesignColors(), onDismiss = { confirmAll = false }, danger = true
    ) {
        confirmAll = false
        onRevokeAll()
    }
}

@Composable
private fun WebAddress(url: String) {
    val colors = settingsColors()
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        QuietLine(stringResource(R.string.web_server_open_browser))
        SelectionContainer {
            Text(url, fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold, color = colors.accent)
        }
        QuietLine(stringResource(R.string.web_server_instructions))
    }
}

@Composable
private fun QuietLine(text: String, modifier: Modifier = Modifier) =
    Text(text, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium, color = settingsColors().onVariant, modifier = modifier)

/** The pairing code the browser asks for, with the time left before it changes. */
@Composable
private fun WebPairingCode(currentPin: () -> WebPin?) {
    val colors = settingsColors()
    var pin by remember { mutableStateOf(currentPin()) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            pin = currentPin()
            now = System.currentTimeMillis()
            delay(1000)
        }
    }
    val shown = pin ?: return
    val secondsLeft = ((shown.expiresAt - now) / 1000).coerceAtLeast(0)
    val countdown = "%d:%02d".format(secondsLeft / 60, secondsLeft % 60)
    val spaced = shown.code.take(3) + " " + shown.code.drop(3)
    Column(Modifier.fillMaxWidth().padding(12.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth().background(colors.pick, RoundedCornerShape(24.dp)).padding(vertical = 18.dp, horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(stringResource(R.string.web_pin_title), fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Bold, color = colors.onPick)
            Text(
                spaced,
                modifier = Modifier.semantics {
                    contentDescription = shown.code.toCharArray().joinToString(" ")
                    liveRegion = LiveRegionMode.Polite
                },
                fontSize = 40.sp, lineHeight = 48.sp, fontWeight = FontWeight.Bold, letterSpacing = 4.sp, color = colors.onPick
            )
            Text(
                stringResource(R.string.web_pin_changes_in, countdown), fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium,
                color = colors.onPick, textAlign = TextAlign.Center
            )
        }
    }
}

/** Browsers paired with the dashboard: what each may do, when it was last used, and how to cut it off. */
@Composable
private fun WebPairedBrowsers(
    browsers: List<WebBrowser>,
    onPermissions: (id: String, canEdit: Boolean, canSeeBody: Boolean) -> Unit,
    onRevoke: (String) -> Unit,
    onRevokeAll: () -> Unit
) {
    val colors = settingsColors()
    SeparatedRows(inset = 16.dp) {
        Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 10.dp)) {
            Row(Modifier.heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.web_browsers_title), fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on,
                    modifier = Modifier.weight(1f)
                )
                if (browsers.size > 1) SettingsTextAction(stringResource(R.string.web_revoke_all), danger = true, onClick = onRevokeAll)
            }
            if (browsers.isEmpty()) QuietLine(stringResource(R.string.web_browsers_empty), Modifier.padding(end = 10.dp))
        }
        browsers.sortedByDescending { it.lastSeenAt }.forEach { browser ->
            Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(browser.name, fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on)
                        val now = System.currentTimeMillis()
                        QuietLine(
                            if (now - browser.lastSeenAt < DateUtils.MINUTE_IN_MILLIS) stringResource(R.string.web_last_seen_now)
                            else stringResource(
                                R.string.web_last_seen, DateUtils.getRelativeTimeSpanString(browser.lastSeenAt, now, DateUtils.MINUTE_IN_MILLIS)
                            )
                        )
                    }
                    SettingsTextAction(stringResource(R.string.web_revoke), danger = true) { onRevoke(browser.id) }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    RedesignChip(stringResource(R.string.web_perm_edit), browser.canEdit, colors) {
                        onPermissions(browser.id, !browser.canEdit, browser.canSeeBody)
                    }
                    RedesignChip(stringResource(R.string.web_perm_body), browser.canSeeBody, colors) {
                        onPermissions(browser.id, browser.canEdit, !browser.canSeeBody)
                    }
                }
            }
        }
    }
}
