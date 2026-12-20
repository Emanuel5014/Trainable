package com.emanuel5014.trainable.ui.screens.onboarding

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.remote.nextcloud.NextcloudBackupFile
import com.emanuel5014.trainable.data.remote.nextcloud.NextcloudConnectionResult
import com.emanuel5014.trainable.sharedui.resources.*
import com.emanuel5014.trainable.ui.redesign.FieldProblem
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignDialog
import com.emanuel5014.trainable.ui.redesign.RedesignSheet
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.SheetTitle
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.screens.settings.BackupRhythmRows
import com.emanuel5014.trainable.ui.screens.settings.NextcloudBackupsSheet
import com.emanuel5014.trainable.ui.screens.settings.RestoreDialog
import com.emanuel5014.trainable.ui.screens.settings.SeparatedRows
import com.emanuel5014.trainable.ui.screens.settings.SettingsCard
import com.emanuel5014.trainable.ui.screens.settings.SettingsNest
import com.emanuel5014.trainable.ui.screens.settings.SettingsNote
import com.emanuel5014.trainable.ui.screens.settings.SettingsRow
import com.emanuel5014.trainable.ui.screens.settings.SettingsTextAction
import com.emanuel5014.trainable.ui.screens.settings.SettingsToggleRow
import com.emanuel5014.trainable.ui.screens.settings.SheetField
import com.emanuel5014.trainable.ui.screens.settings.SheetResult
import com.emanuel5014.trainable.ui.screens.settings.SheetTip
import com.emanuel5014.trainable.ui.screens.settings.settingsColors
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

// The setup's backup pieces: the folder on the phone and Nextcloud for "I tuoi dati", and the form that connects to
// Nextcloud, which the restore sheet of Welcome uses too.

/** What the user types to reach their Nextcloud; one form serves the Data step and the restore sheet. */
@Stable
class NextcloudForm {
    val serverUrl = mutableStateOf("")
    val username = mutableStateOf("")
    val password = mutableStateOf("")
    val remoteFolder = mutableStateOf("Trainable/Backups")
}

/** The connection state the host owns (Android view model, iOS backup model). */
data class NextcloudConnection(
    val connectedAs: String?,
    val isConnecting: Boolean,
    val state: NextcloudConnectionResult?,
    val connect: () -> Unit,
    val disconnect: () -> Unit
)

/** Server, user, app password, folder and "Collega", with the error under the button; they lie in a sheet. */
@Composable
internal fun NextcloudConnectFields(form: NextcloudForm, connection: NextcloudConnection, colors: RedesignColors) {
    var serverUrl by form.serverUrl
    var username by form.username
    var password by form.password
    var remoteFolder by form.remoteFolder

    // The password is only needed to connect; don't keep it around afterwards
    LaunchedEffect(connection.state) {
        if (connection.state is NextcloudConnectionResult.Success) password = ""
    }

    SheetField(stringResource(Res.string.nextcloud_server_url), serverUrl, { serverUrl = it }, colors, stringResource(Res.string.nextcloud_server_url_hint), KeyboardType.Uri)
    SheetField(stringResource(Res.string.nextcloud_username), username, { username = it }, colors)
    SheetField(
        stringResource(Res.string.nextcloud_password_token), password, { password = it }, colors, stringResource(Res.string.nextcloud_password_hint), secret = true
    )
    SheetField(stringResource(Res.string.nextcloud_remote_folder), remoteFolder, { remoteFolder = it }, colors, stringResource(Res.string.nextcloud_remote_folder_hint))
    SheetTip(stringResource(Res.string.nextcloud_app_password_notice), colors, Modifier.padding(top = 10.dp))
    (connection.state as? NextcloudConnectionResult.Error)?.let { error ->
        SheetResult(stringResource(Res.string.nextcloud_connection_failed, error.message), ok = false, colors)
    }
    SheetButton(
        stringResource(if (connection.isConnecting) Res.string.nextcloud_testing_connection else Res.string.nextcloud_connect), colors,
        Modifier.fillMaxWidth().padding(top = 6.dp), icon = Icons.Rounded.CloudUpload, main = true,
        enabled = !connection.isConnecting && serverUrl.isNotBlank() && username.isNotBlank() && password.isNotBlank(), onClick = connection.connect
    )
}

/** The form over the Data step; it closes by itself once connected. */
@Composable
private fun NextcloudConnectSheet(form: NextcloudForm, connection: NextcloudConnection, onDismiss: () -> Unit) {
    val colors = rememberRedesignColors()
    RedesignSheet(
        colors = colors, onDismiss = onDismiss, spacing = 6.dp,
        header = { SheetTitle(stringResource(Res.string.nextcloud_title), stringResource(Res.string.nextcloud_setup_title), colors) }
    ) { close ->
        LaunchedEffect(connection.connectedAs) { if (connection.connectedAs != null) close() }
        NextcloudConnectFields(form, connection, colors)
    }
}

/** "Cartella sul telefono": automatic backup to a folder the user picks. */
@Composable
fun LocalBackupBody(
    autoBackupEnabled: Boolean,
    onAutoBackupChange: (Boolean) -> Unit,
    autoBackupFrequency: Int,
    onAutoBackupFrequencyChange: (Int) -> Unit,
    autoBackupFolderUri: String?,
    autoBackupMaxCount: Int,
    onAutoBackupMaxCountChange: (Int) -> Unit,
    autoBackupIncludeImages: Boolean,
    onAutoBackupIncludeImagesChange: (Boolean) -> Unit,
    onPickFolder: () -> Unit
) = SettingsCard(inset = 16.dp) {
    val colors = settingsColors()
    SettingsNest(autoBackupEnabled, parent = {
        SettingsToggleRow(
            stringResource(Res.string.auto_backup), autoBackupEnabled, onAutoBackupChange, icon = Icons.Rounded.Backup,
            description = if (autoBackupEnabled) stringResource(Res.string.backup_enabled, autoBackupFrequency) else stringResource(Res.string.backup_disabled)
        )
    }) {
        SeparatedRows(inset = 16.dp) {
            // Without a folder nothing is ever saved: it comes first
            SettingsRow(stringResource(Res.string.storage_location), belowWide = true) {
                val chosen = autoBackupFolderUri != null
                SheetButton(
                    stringResource(Res.string.choose_folder), colors, Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                    icon = if (chosen) Icons.Rounded.CheckCircle else Icons.Rounded.Folder, main = !chosen, height = 48.dp, onClick = onPickFolder
                )
                if (!chosen) FieldProblem(stringResource(Res.string.folder_required_desc), Modifier.padding(top = 8.dp))
            }
            BackupRhythmRows(
                autoBackupFrequency, onAutoBackupFrequencyChange, autoBackupMaxCount, onAutoBackupMaxCountChange,
                autoBackupIncludeImages, onAutoBackupIncludeImagesChange, colors
            )
        }
    }
}

/** "Nextcloud": connect, then choose how often to back up there. Restoring lives on Welcome. */
@Composable
fun NextcloudBody(
    form: NextcloudForm,
    connection: NextcloudConnection,
    autoBackupEnabled: Boolean,
    onAutoBackupChange: (Boolean) -> Unit,
    frequency: Int,
    onFrequencyChange: (Int) -> Unit,
    maxCount: Int,
    onMaxCountChange: (Int) -> Unit,
    includeImages: Boolean,
    onIncludeImagesChange: (Boolean) -> Unit,
    wifiOnly: Boolean,
    onWifiOnlyChange: (Boolean) -> Unit
) {
    var connecting by remember { mutableStateOf(false) }
    val connectedAs = connection.connectedAs
    SettingsCard {
        SettingsRow(
            stringResource(Res.string.nextcloud_title), painter = painterResource(Res.drawable.ic_nextcloud),
            description = connectedAs ?: stringResource(Res.string.nextcloud_not_configured),
            onClick = if (connectedAs == null) { { connecting = true } } else null,
            trailing = {
                if (connectedAs == null) SettingsTextAction(stringResource(Res.string.onboarding_connect)) { connecting = true }
                else SettingsTextAction(stringResource(Res.string.nextcloud_disconnect), danger = true, onClick = connection.disconnect)
            }
        )
        if (connectedAs != null) SettingsNest(autoBackupEnabled, parent = {
            SettingsToggleRow(
                stringResource(Res.string.nextcloud_auto_backup), autoBackupEnabled, onAutoBackupChange,
                icon = Icons.Rounded.CloudSync, description = stringResource(Res.string.nextcloud_auto_backup_desc)
            )
        }) {
            SeparatedRows(inset = 16.dp) {
                BackupRhythmRows(frequency, onFrequencyChange, maxCount, onMaxCountChange, includeImages, onIncludeImagesChange, settingsColors())
                SettingsToggleRow(
                    stringResource(Res.string.nextcloud_wifi_only), wifiOnly, onWifiOnlyChange, description = stringResource(Res.string.nextcloud_wifi_only_desc)
                )
            }
        }
    }
    if (connectedAs == null) SettingsNote(stringResource(Res.string.onboarding_nextcloud_desc))
    if (connecting) NextcloudConnectSheet(form, connection) { connecting = false }
}

/** Lists the backups on the server, newest first; picking one asks for confirmation before it replaces the data. */
@Composable
fun NextcloudRestoreDialog(
    backups: List<NextcloudBackupFile>,
    isLoading: Boolean,
    isRestoring: Boolean,
    selected: NextcloudBackupFile?,
    onPick: (NextcloudBackupFile) -> Unit,
    onConfirm: (NextcloudBackupFile) -> Unit,
    onBack: () -> Unit,
    onDismiss: () -> Unit,
    /** Android: DateFormat MEDIUM/SHORT; iOS: its own medium/short date. */
    dateText: (NextcloudBackupFile) -> String,
    /** Android: "%.1f MB" with the device locale. */
    sizeText: (Long) -> String
) {
    val colors = rememberRedesignColors()
    val sorted = remember(backups) { backups.sortedByDescending { it.lastModifiedMillis } }
    NextcloudBackupsSheet(sorted, isLoading, onRefresh = null, dateText, sizeText, onPick, onDismiss)
    if (selected != null && isRestoring) RedesignDialog(
        title = stringResource(Res.string.nextcloud_restoring), colors = colors, onDismiss = {},
        mark = { CircularProgressIndicator(Modifier.size(32.dp), strokeWidth = 3.dp, color = colors.accent) }
    ) {} else if (selected != null) RestoreDialog(selected, dateText(selected), sizeText(selected.sizeBytes), onDismiss = onBack) { onConfirm(selected) }
}

/** What a step of the setup's sheets says under its name. */
@Composable
internal fun SetupSheetText(text: String, colors: RedesignColors) = Column(Modifier.padding(horizontal = 6.dp)) {
    Text(text, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium, color = colors.onVariant)
}
