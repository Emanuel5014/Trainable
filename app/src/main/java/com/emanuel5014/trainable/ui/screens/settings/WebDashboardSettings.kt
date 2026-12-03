package com.emanuel5014.trainable.ui.screens.settings

import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.R
import com.emanuel5014.trainable.webserver.WebBrowser
import com.emanuel5014.trainable.webserver.WebPin
import kotlinx.coroutines.delay

/** The pairing code the browser asks for, with the time left before it changes. */
@Composable
fun WebPairingCode(currentPin: () -> WebPin?) {
    var pin by remember { mutableStateOf(currentPin()) }
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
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
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(24.dp))
            .padding(vertical = 18.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            stringResource(R.string.web_pin_title),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Black,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
        Text(
            spaced,
            modifier = Modifier.semantics {
                contentDescription = shown.code.toCharArray().joinToString(" ")
                liveRegion = LiveRegionMode.Polite
            },
            fontSize = 40.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 4.sp,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
        Text(
            stringResource(R.string.web_pin_changes_in, countdown),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            textAlign = TextAlign.Center
        )
    }
}

/** Browsers paired with the dashboard: what each may do, when it was last used, and how to cut it off. */
@Composable
fun WebPairedBrowsers(
    browsers: List<WebBrowser>,
    onPermissions: (id: String, canEdit: Boolean, canSeeBody: Boolean) -> Unit,
    onRevoke: (String) -> Unit,
    onRevokeAll: () -> Unit
) {
    var confirmAll by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.web_browsers_title),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (browsers.size > 1) {
                TextButton(onClick = { confirmAll = true }) {
                    Text(stringResource(R.string.web_revoke_all), color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
        if (browsers.isEmpty()) {
            Text(
                stringResource(R.string.web_browsers_empty),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        browsers.sortedByDescending { it.lastSeenAt }.forEach { browser ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest, RoundedCornerShape(20.dp))
                    .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(browser.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        val now = System.currentTimeMillis()
                        Text(
                            if (now - browser.lastSeenAt < DateUtils.MINUTE_IN_MILLIS) stringResource(R.string.web_last_seen_now)
                            else stringResource(
                                R.string.web_last_seen,
                                DateUtils.getRelativeTimeSpanString(browser.lastSeenAt, now, DateUtils.MINUTE_IN_MILLIS)
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = { onRevoke(browser.id) }) {
                        Text(stringResource(R.string.web_revoke), color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.ExtraBold)
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = browser.canEdit,
                        onClick = { onPermissions(browser.id, !browser.canEdit, browser.canSeeBody) },
                        label = { Text(stringResource(R.string.web_perm_edit)) },
                        colors = FilterChipDefaults.filterChipColors()
                    )
                    FilterChip(
                        selected = browser.canSeeBody,
                        onClick = { onPermissions(browser.id, browser.canEdit, !browser.canSeeBody) },
                        label = { Text(stringResource(R.string.web_perm_body)) }
                    )
                }
            }
        }
        Text(
            stringResource(R.string.web_http_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    if (confirmAll) {
        AlertDialog(
            onDismissRequest = { confirmAll = false },
            title = { Text(stringResource(R.string.web_revoke_all_title)) },
            text = { Text(stringResource(R.string.web_revoke_all_text)) },
            confirmButton = {
                TextButton(onClick = { confirmAll = false; onRevokeAll() }) {
                    Text(stringResource(R.string.web_revoke_all), color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.ExtraBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmAll = false }) { Text(stringResource(android.R.string.cancel)) }
            }
        )
    }
}
