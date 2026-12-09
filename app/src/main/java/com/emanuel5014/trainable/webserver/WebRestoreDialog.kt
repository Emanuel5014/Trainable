package com.emanuel5014.trainable.webserver

import android.text.format.DateFormat
import android.text.format.Formatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.emanuel5014.trainable.R
import java.util.Date

/**
 * The phone's yes or no to a restore asked from the web dashboard, over any screen of the app. While the copy and the
 * restore run it cannot be closed: the app then starts again by itself.
 */
@Composable
fun WebRestoreDialog(coordinator: WebRestoreCoordinator) {
    val request by coordinator.request.collectAsState()
    val working by coordinator.working.collectAsState()
    val pending = request ?: return
    val context = LocalContext.current
    val size = Formatter.formatShortFileSize(context, pending.sizeBytes)
    val date = pending.backupTime?.let {
        DateFormat.getMediumDateFormat(context).format(Date(it)) + " " + DateFormat.getTimeFormat(context).format(Date(it))
    }
    AlertDialog(
        onDismissRequest = {},
        title = { Text(stringResource(R.string.web_restore_title), fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.web_restore_text, pending.browserName))
                Text(
                    listOfNotNull(
                        date?.let { stringResource(R.string.web_restore_backup_of, it) },
                        size,
                        if (pending.withPhotos) stringResource(R.string.web_restore_with_photos) else null
                    ).joinToString(" · "),
                    fontWeight = FontWeight.Bold
                )
                Text(stringResource(R.string.web_restore_copy_note), color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (working) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                        Text(stringResource(R.string.web_restore_working))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = coordinator::confirm, enabled = !working) {
                Text(stringResource(R.string.web_restore_confirm), color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.ExtraBold)
            }
        },
        dismissButton = {
            TextButton(onClick = coordinator::decline, enabled = !working) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}
