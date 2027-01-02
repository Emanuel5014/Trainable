package com.emanuel5014.trainable.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.remote.nextcloud.NextcloudBackupFile
import com.emanuel5014.trainable.data.remote.nextcloud.NextcloudConnectionResult
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.auto_backup
import com.emanuel5014.trainable.sharedui.resources.auto_backup_setup
import com.emanuel5014.trainable.sharedui.resources.backup_disabled
import com.emanuel5014.trainable.sharedui.resources.backup_enabled
import com.emanuel5014.trainable.sharedui.resources.backup_s
import com.emanuel5014.trainable.sharedui.resources.backup_type_auto
import com.emanuel5014.trainable.sharedui.resources.backup_type_manual
import com.emanuel5014.trainable.sharedui.resources.choose_folder
import com.emanuel5014.trainable.sharedui.resources.configure_backup
import com.emanuel5014.trainable.sharedui.resources.day_s
import com.emanuel5014.trainable.sharedui.resources.edit_backup
import com.emanuel5014.trainable.sharedui.resources.folder_required_desc
import com.emanuel5014.trainable.sharedui.resources.frequency
import com.emanuel5014.trainable.sharedui.resources.ic_nextcloud
import com.emanuel5014.trainable.sharedui.resources.include_images
import com.emanuel5014.trainable.sharedui.resources.keep_last
import com.emanuel5014.trainable.sharedui.resources.nextcloud_app_password_notice
import com.emanuel5014.trainable.sharedui.resources.nextcloud_auto_backup
import com.emanuel5014.trainable.sharedui.resources.nextcloud_auto_backup_desc
import com.emanuel5014.trainable.sharedui.resources.nextcloud_auto_backup_setup
import com.emanuel5014.trainable.sharedui.resources.nextcloud_auto_backup_summary
import com.emanuel5014.trainable.sharedui.resources.nextcloud_backup_desc
import com.emanuel5014.trainable.sharedui.resources.nextcloud_backup_now
import com.emanuel5014.trainable.sharedui.resources.nextcloud_backups_list_title
import com.emanuel5014.trainable.sharedui.resources.nextcloud_configured_as
import com.emanuel5014.trainable.sharedui.resources.nextcloud_connection_failed
import com.emanuel5014.trainable.sharedui.resources.nextcloud_connection_successful
import com.emanuel5014.trainable.sharedui.resources.nextcloud_disconnect
import com.emanuel5014.trainable.sharedui.resources.nextcloud_disconnect_confirm
import com.emanuel5014.trainable.sharedui.resources.nextcloud_loading_backups
import com.emanuel5014.trainable.sharedui.resources.nextcloud_no_backups_found
import com.emanuel5014.trainable.sharedui.resources.nextcloud_not_configured
import com.emanuel5014.trainable.sharedui.resources.nextcloud_password_hint
import com.emanuel5014.trainable.sharedui.resources.nextcloud_password_token
import com.emanuel5014.trainable.sharedui.resources.nextcloud_remote_folder
import com.emanuel5014.trainable.sharedui.resources.nextcloud_remote_folder_hint
import com.emanuel5014.trainable.sharedui.resources.nextcloud_restore
import com.emanuel5014.trainable.sharedui.resources.nextcloud_restore_confirm_desc
import com.emanuel5014.trainable.sharedui.resources.nextcloud_restore_confirm_title
import com.emanuel5014.trainable.sharedui.resources.nextcloud_restore_picker_desc
import com.emanuel5014.trainable.sharedui.resources.nextcloud_server_url
import com.emanuel5014.trainable.sharedui.resources.nextcloud_server_url_hint
import com.emanuel5014.trainable.sharedui.resources.nextcloud_setup_title
import com.emanuel5014.trainable.sharedui.resources.nextcloud_test_connection
import com.emanuel5014.trainable.sharedui.resources.nextcloud_testing_connection
import com.emanuel5014.trainable.sharedui.resources.nextcloud_title
import com.emanuel5014.trainable.sharedui.resources.nextcloud_username
import com.emanuel5014.trainable.sharedui.resources.nextcloud_wifi_only
import com.emanuel5014.trainable.sharedui.resources.nextcloud_wifi_only_desc
import com.emanuel5014.trainable.sharedui.resources.password_hide
import com.emanuel5014.trainable.sharedui.resources.password_show
import com.emanuel5014.trainable.sharedui.resources.refresh
import com.emanuel5014.trainable.sharedui.resources.restore_action
import com.emanuel5014.trainable.sharedui.resources.save
import com.emanuel5014.trainable.sharedui.resources.storage_location
import com.emanuel5014.trainable.sharedui.resources.with_images
import com.emanuel5014.trainable.sharedui.resources.without_images
import com.emanuel5014.trainable.ui.redesign.DialogButtons
import com.emanuel5014.trainable.ui.redesign.FieldLabel
import com.emanuel5014.trainable.ui.redesign.NumberStrip
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignConfirm
import com.emanuel5014.trainable.ui.redesign.RedesignDialog
import com.emanuel5014.trainable.ui.redesign.RedesignField
import com.emanuel5014.trainable.ui.redesign.RedesignSheet
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.SheetTitle
import com.emanuel5014.trainable.ui.redesign.StripTitle
import com.emanuel5014.trainable.ui.redesign.redesignButton
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.screens.settings.search.SettingKey
import com.emanuel5014.trainable.ui.screens.settings.search.settingsTarget
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** What the backup rows and sheets show (Settings › Data): the same values Android's Settings screen collected. */
data class BackupSettingsUiState(
    val autoBackupEnabled: Boolean,
    val autoBackupFrequency: Int,
    val autoBackupFolderUri: String?,
    val autoBackupFolderLabel: String?,
    val autoBackupMaxCount: Int,
    val autoBackupIncludeImages: Boolean,
    val nextcloudBackupEnabled: Boolean,
    val nextcloudAutoBackupEnabled: Boolean,
    val nextcloudServerUrl: String?,
    val nextcloudUsername: String?,
    /** The server's host name for "Connected as … on …" (Android: Uri.parse(url).host, the URL itself when none). */
    val nextcloudHost: String?,
    val nextcloudRemoteFolder: String,
    val nextcloudWifiOnly: Boolean,
    val nextcloudAutoBackupFrequency: Int,
    val nextcloudAutoBackupMaxCount: Int,
    val nextcloudAutoBackupIncludeImages: Boolean,
    val nextcloudTestState: NextcloudConnectionResult?,
    val isTestingConnection: Boolean,
    val isNextcloudBackingUp: Boolean,
    val isNextcloudRestoring: Boolean,
    val nextcloudBackups: List<NextcloudBackupFile>,
    val isLoadingNextcloudBackups: Boolean,
)

/** What the backup rows and sheets do; Android passes its SettingsViewModel functions of the same names. */
interface BackupSettingsActions {
    fun setAutoBackupEnabled(enabled: Boolean)
    fun setAutoBackupFrequency(frequency: Int)
    fun setAutoBackupMaxCount(count: Int)
    fun setAutoBackupIncludeImages(include: Boolean)
    fun setNextcloudBackupEnabled(enabled: Boolean)
    fun setNextcloudAutoBackupEnabled(enabled: Boolean)
    fun setNextcloudAutoBackupSettings(frequency: Int, maxCount: Int, includeImages: Boolean, wifiOnly: Boolean)
    fun clearNextcloudTestState()
    fun testNextcloudConnection(serverUrl: String, username: String, passwordOrToken: String)
    fun saveNextcloudConfig(serverUrl: String, username: String, passwordOrToken: String, remoteFolder: String)
    fun disconnectNextcloud()
    fun backupToNextcloud(includeImages: Boolean = false)
    fun loadNextcloudBackups()
    fun restoreFromNextcloud(backupFile: NextcloudBackupFile, onSuccess: () -> Unit)
}

/** The sheet or window of the backups that is open. */
private enum class BackupUi { None, LocalSetup, CloudSetup, CloudAutoSetup, CloudList, CloudImages, Disconnect }

/** A backup the app made by itself, told from its name. */
private val NextcloudBackupFile.isAuto: Boolean get() = name.startsWith("Trainable_AutoBackup_")

/**
 * The automatic-backup and Nextcloud cards of Settings › Data with all their sheets. [dateText]/[sizeText] format a
 * backup's date and size; [onRestored] runs after a successful Nextcloud restore (Android restarts the app, iOS asks
 * to reopen it).
 */
@Composable
fun BackupSettingsCards(
    state: BackupSettingsUiState,
    actions: BackupSettingsActions,
    onPickFolder: () -> Unit,
    onRestored: () -> Unit,
    dateText: (NextcloudBackupFile) -> String,
    sizeText: (Long) -> String
) {
    var ui by remember { mutableStateOf(BackupUi.None) }
    var toRestore by remember { mutableStateOf<NextcloudBackupFile?>(null) }
    val close = { ui = BackupUi.None }

    LocalBackupCard(state, actions, onSetup = { ui = BackupUi.LocalSetup })
    NextcloudCard(state, actions) { ui = it }

    when (ui) {
        BackupUi.None -> Unit
        BackupUi.LocalSetup -> LocalBackupSheet(state, actions, onPickFolder, close)
        BackupUi.CloudSetup -> NextcloudSetupSheet(state, actions, close)
        BackupUi.CloudAutoSetup -> NextcloudAutoBackupSheet(state, actions, close)
        BackupUi.CloudList -> NextcloudBackupsSheet(state.nextcloudBackups, state.isLoadingNextcloudBackups, actions::loadNextcloudBackups, dateText, sizeText, onPick = { toRestore = it }, onDismiss = close)
        BackupUi.CloudImages -> IncludeImagesDialog(close) { images ->
            close()
            actions.backupToNextcloud(includeImages = images)
        }
        BackupUi.Disconnect -> RedesignConfirm(
            title = stringResource(Res.string.nextcloud_disconnect), text = stringResource(Res.string.nextcloud_disconnect_confirm),
            confirmLabel = stringResource(Res.string.nextcloud_disconnect), colors = rememberRedesignColors(), onDismiss = close, danger = true
        ) {
            close()
            actions.disconnectNextcloud()
        }
    }
    toRestore?.let { backup ->
        RestoreDialog(backup, dateText(backup), sizeText(backup.sizeBytes), onDismiss = { toRestore = null }) {
            toRestore = null
            close()
            actions.restoreFromNextcloud(backup) { onRestored() }
        }
    }
}

@Composable
private fun LocalBackupCard(state: BackupSettingsUiState, actions: BackupSettingsActions, onSetup: () -> Unit) = SettingsCard {
    SettingsToggleRow(
        stringResource(Res.string.auto_backup), state.autoBackupEnabled,
        onCheckedChange = { on -> if (on) onSetup() else actions.setAutoBackupEnabled(false) },
        icon = Icons.Rounded.Backup,
        description = if (state.autoBackupEnabled) stringResource(Res.string.backup_enabled, state.autoBackupFrequency) else stringResource(Res.string.backup_disabled),
        modifier = Modifier.settingsTarget(SettingKey.AutoBackup)
    )
    SettingsReveal(state.autoBackupEnabled) {
        SettingsRow(
            stringResource(Res.string.storage_location), icon = Icons.Rounded.Folder, description = state.autoBackupFolderLabel.orEmpty(),
            onClick = onSetup, trailing = { EditMark() }, modifier = Modifier.settingsTarget(SettingKey.BackupFolder)
        )
    }
}

/** What says that a row opens the sheet it was set up in. */
@Composable
private fun EditMark() {
    val colors = settingsColors()
    Text(stringResource(Res.string.edit_backup), fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = colors.accent)
}

@Composable
private fun NextcloudCard(state: BackupSettingsUiState, actions: BackupSettingsActions, open: (BackupUi) -> Unit) {
    val server = state.nextcloudServerUrl
    val user = state.nextcloudUsername
    val configured = server != null && user != null
    SettingsCard {
        SettingsToggleRow(
            stringResource(Res.string.nextcloud_title), state.nextcloudBackupEnabled,
            onCheckedChange = { on -> if (on && !configured) open(BackupUi.CloudSetup) else actions.setNextcloudBackupEnabled(on) },
            painter = painterResource(Res.drawable.ic_nextcloud),
            description = if (state.nextcloudBackupEnabled && server != null && user != null) {
                stringResource(Res.string.nextcloud_configured_as, user, state.nextcloudHost ?: server)
            } else stringResource(Res.string.nextcloud_not_configured), modifier = Modifier.settingsTarget(SettingKey.Nextcloud)
        )
        SettingsReveal(state.nextcloudBackupEnabled) {
            SettingsToggleRow(
                stringResource(Res.string.nextcloud_auto_backup), state.nextcloudAutoBackupEnabled,
                onCheckedChange = { on -> if (on) open(BackupUi.CloudAutoSetup) else actions.setNextcloudAutoBackupEnabled(false) },
                icon = Icons.Rounded.CloudSync,
                description = if (!state.nextcloudAutoBackupEnabled) stringResource(Res.string.backup_disabled) else stringResource(
                    Res.string.nextcloud_auto_backup_summary, state.nextcloudAutoBackupFrequency, state.nextcloudAutoBackupMaxCount,
                    stringResource(if (state.nextcloudAutoBackupIncludeImages) Res.string.with_images else Res.string.without_images)
                ), modifier = Modifier.settingsTarget(SettingKey.NextcloudAuto)
            )
            if (state.nextcloudAutoBackupEnabled) SettingsRow(
                stringResource(Res.string.nextcloud_remote_folder), icon = if (state.nextcloudWifiOnly) Icons.Rounded.Wifi else Icons.Rounded.Folder,
                description = listOfNotNull(
                    state.nextcloudRemoteFolder, if (state.nextcloudWifiOnly) stringResource(Res.string.nextcloud_wifi_only) else null
                ).joinToString(" · "),
                onClick = { open(BackupUi.CloudAutoSetup) }, trailing = { EditMark() }, modifier = Modifier.settingsTarget(SettingKey.NextcloudFolder)
            )
            SettingsRow(
                stringResource(Res.string.nextcloud_backup_now), icon = Icons.Rounded.CloudUpload, busy = state.isNextcloudBackingUp,
                onClick = { open(BackupUi.CloudImages) }, modifier = Modifier.settingsTarget(SettingKey.NextcloudNow)
            )
            SettingsRow(
                stringResource(Res.string.nextcloud_restore), icon = Icons.Rounded.CloudDownload, busy = state.isNextcloudRestoring,
                onClick = {
                    actions.loadNextcloudBackups()
                    open(BackupUi.CloudList)
                }, modifier = Modifier.settingsTarget(SettingKey.NextcloudRestore)
            )
            Row(Modifier.fillMaxWidth().padding(start = RowTextInset - 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                SettingsTextAction(stringResource(Res.string.edit_backup)) { open(BackupUi.CloudSetup) }
                SettingsTextAction(stringResource(Res.string.nextcloud_disconnect), danger = true) { open(BackupUi.Disconnect) }
            }
        }
    }
}

/** How often and how many: the two strips both automatic backups are set with, then whether the photos go too. */
@Composable
internal fun BackupRhythmRows(
    frequency: Int, onFrequency: (Int) -> Unit,
    count: Int, onCount: (Int) -> Unit,
    images: Boolean, onImages: (Boolean) -> Unit,
    colors: RedesignColors
) {
    val everyLabel = stringResource(Res.string.frequency)
    Column {
        StripTitle(everyLabel, colors, trailing = stringResource(Res.string.day_s, frequency))
        NumberStrip(frequency, 1..7, onFrequency, everyLabel, colors, Modifier.padding(bottom = 6.dp))
    }
    val keepLabel = stringResource(Res.string.keep_last)
    Column {
        StripTitle(keepLabel, colors, trailing = stringResource(Res.string.backup_s, count))
        NumberStrip(count, 1..10, onCount, keepLabel, colors, Modifier.padding(bottom = 6.dp))
    }
    SettingsToggleRow(stringResource(Res.string.include_images), images, onImages)
}

@Composable
private fun SheetText(text: String, colors: RedesignColors) = Text(
    text, fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium, color = colors.onVariant, modifier = Modifier.padding(horizontal = 6.dp)
)

@Composable
private fun LocalBackupSheet(state: BackupSettingsUiState, actions: BackupSettingsActions, onPickFolder: () -> Unit, onDismiss: () -> Unit) {
    val colors = rememberRedesignColors()
    var frequency by remember { mutableIntStateOf(state.autoBackupFrequency) }
    var count by remember { mutableIntStateOf(state.autoBackupMaxCount) }
    var images by remember { mutableStateOf(state.autoBackupIncludeImages) }
    val hasFolder = state.autoBackupFolderUri != null
    RedesignSheet(
        colors = colors, onDismiss = onDismiss,
        header = { SheetTitle(stringResource(Res.string.auto_backup), stringResource(Res.string.auto_backup_setup), colors) },
        footer = { close ->
            SheetButton(stringResource(Res.string.save), colors, Modifier.weight(1f), icon = Icons.Rounded.Check, main = true, enabled = hasFolder) {
                actions.setAutoBackupFrequency(frequency)
                actions.setAutoBackupMaxCount(count)
                actions.setAutoBackupIncludeImages(images)
                actions.setAutoBackupEnabled(true)
                close()
            }
        }
    ) { _ ->
        SheetText(stringResource(Res.string.configure_backup), colors)
        SettingsSheetRows { BackupRhythmRows(frequency, { frequency = it }, count, { count = it }, images, { images = it }, colors) }
        FieldLabel(stringResource(Res.string.storage_location), colors)
        SheetButton(
            if (hasFolder) state.autoBackupFolderLabel.orEmpty() else stringResource(Res.string.choose_folder), colors,
            icon = Icons.Rounded.Folder, onClick = onPickFolder
        )
        if (!hasFolder) Text(
            stringResource(Res.string.folder_required_desc), fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(horizontal = 6.dp)
        )
    }
}

@Composable
private fun NextcloudAutoBackupSheet(state: BackupSettingsUiState, actions: BackupSettingsActions, onDismiss: () -> Unit) {
    val colors = rememberRedesignColors()
    var frequency by remember { mutableIntStateOf(state.nextcloudAutoBackupFrequency) }
    var count by remember { mutableIntStateOf(state.nextcloudAutoBackupMaxCount) }
    var images by remember { mutableStateOf(state.nextcloudAutoBackupIncludeImages) }
    var wifiOnly by remember { mutableStateOf(state.nextcloudWifiOnly) }
    RedesignSheet(
        colors = colors, onDismiss = onDismiss,
        header = { SheetTitle("Nextcloud", stringResource(Res.string.nextcloud_auto_backup_setup), colors) },
        footer = { close ->
            SheetButton(stringResource(Res.string.save), colors, Modifier.weight(1f), icon = Icons.Rounded.Check, main = true) {
                actions.setNextcloudAutoBackupSettings(frequency = frequency, maxCount = count, includeImages = images, wifiOnly = wifiOnly)
                close()
            }
        }
    ) { _ ->
        SheetText(stringResource(Res.string.nextcloud_auto_backup_desc), colors)
        SettingsSheetRows { BackupRhythmRows(frequency, { frequency = it }, count, { count = it }, images, { images = it }, colors) }
        SettingsSheetRows {
            SettingsToggleRow(
                stringResource(Res.string.nextcloud_wifi_only), wifiOnly, { wifiOnly = it }, description = stringResource(Res.string.nextcloud_wifi_only_desc)
            )
        }
    }
}

@Composable
private fun NextcloudSetupSheet(state: BackupSettingsUiState, actions: BackupSettingsActions, onDismiss: () -> Unit) {
    val colors = rememberRedesignColors()
    var server by remember { mutableStateOf(state.nextcloudServerUrl.orEmpty()) }
    var user by remember { mutableStateOf(state.nextcloudUsername.orEmpty()) }
    var password by remember { mutableStateOf("") }
    var folder by remember { mutableStateOf(state.nextcloudRemoteFolder) }
    val complete = server.isNotBlank() && user.isNotBlank() && password.isNotBlank()
    val dismiss = {
        actions.clearNextcloudTestState()
        onDismiss()
    }
    RedesignSheet(
        colors = colors, onDismiss = dismiss,
        header = { SheetTitle(stringResource(Res.string.nextcloud_title), stringResource(Res.string.nextcloud_setup_title), colors) },
        footer = { close ->
            SheetButton(stringResource(Res.string.save), colors, Modifier.weight(1f), icon = Icons.Rounded.Check, main = true, enabled = complete) {
                actions.saveNextcloudConfig(serverUrl = server, username = user, passwordOrToken = password, remoteFolder = folder)
                close()
            }
        },
        spacing = 6.dp
    ) { _ ->
        SheetText(stringResource(Res.string.nextcloud_backup_desc), colors)
        SheetField(stringResource(Res.string.nextcloud_server_url), server, { server = it }, colors, stringResource(Res.string.nextcloud_server_url_hint), KeyboardType.Uri)
        SheetField(stringResource(Res.string.nextcloud_username), user, { user = it }, colors)
        SheetField(
            stringResource(Res.string.nextcloud_password_token), password, { password = it }, colors, stringResource(Res.string.nextcloud_password_hint),
            secret = true
        )
        SheetField(stringResource(Res.string.nextcloud_remote_folder), folder, { folder = it }, colors, stringResource(Res.string.nextcloud_remote_folder_hint))
        SheetTip(stringResource(Res.string.nextcloud_app_password_notice), colors, Modifier.padding(top = 10.dp))
        SheetButton(
            stringResource(if (state.isTestingConnection) Res.string.nextcloud_testing_connection else Res.string.nextcloud_test_connection), colors,
            Modifier.padding(top = 6.dp), icon = Icons.Rounded.Sync, enabled = complete && !state.isTestingConnection
        ) { actions.testNextcloudConnection(server, user, password) }
        when (val result = state.nextcloudTestState) {
            is NextcloudConnectionResult.Success -> SheetResult(stringResource(Res.string.nextcloud_connection_successful), ok = true, colors)
            is NextcloudConnectionResult.Error -> SheetResult(stringResource(Res.string.nextcloud_connection_failed, result.message), ok = false, colors)
            null -> Unit
        }
    }
}

/** A field of a sheet under its name. A [secret] one is hidden until the eye is tapped. */
@Composable
internal fun SheetField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    colors: RedesignColors,
    placeholder: String = label,
    keyboard: KeyboardType = KeyboardType.Text,
    secret: Boolean = false,
    /** A line under the field, red when it says what is [wrong] in it. */
    hint: String? = null,
    wrong: Boolean = false
) {
    var shown by remember { mutableStateOf(!secret) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FieldLabel(label, colors)
        RedesignField(
            value, onValueChange, label, colors, placeholder = placeholder,
            keyboardOptions = KeyboardOptions(
                autoCorrectEnabled = false, keyboardType = if (secret) KeyboardType.Password else keyboard, imeAction = ImeAction.Next
            ),
            visualTransformation = if (shown) VisualTransformation.None else PasswordVisualTransformation(),
            trailing = if (!secret) null else { {
                Icon(
                    if (shown) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    contentDescription = stringResource(if (shown) Res.string.password_hide else Res.string.password_show), tint = colors.onVariant,
                    modifier = Modifier.clickable(remember { MutableInteractionSource() }, indication = null, role = Role.Button) { shown = !shown }.size(22.dp)
                )
            } }
        )
        if (hint != null) Text(
            hint, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium,
            color = if (wrong) MaterialTheme.colorScheme.error else colors.onVariant, modifier = Modifier.padding(horizontal = 6.dp)
        )
    }
}

/** Something worth knowing while filling a sheet in. */
@Composable
fun SheetTip(text: String, colors: RedesignColors, modifier: Modifier = Modifier) = Row(
    modifier.fillMaxWidth().background(colors.rowBackground, RoundedCornerShape(24.dp)).padding(16.dp),
    horizontalArrangement = Arrangement.spacedBy(12.dp)
) {
    Icon(Icons.Rounded.Info, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
    Text(text, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium, color = colors.on)
}

/** How a test went. */
@Composable
fun SheetResult(text: String, ok: Boolean, colors: RedesignColors) {
    val ink = if (ok) colors.accent else MaterialTheme.colorScheme.error
    Row(
        Modifier.padding(horizontal = 6.dp, vertical = 6.dp).semantics { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline, contentDescription = null, tint = ink, modifier = Modifier.size(18.dp))
        Text(text, fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Bold, color = ink)
    }
}

@Composable
internal fun NextcloudBackupsSheet(
    backups: List<NextcloudBackupFile>,
    loading: Boolean,
    /** Null where the list is read only once. */
    onRefresh: (() -> Unit)?,
    dateText: (NextcloudBackupFile) -> String,
    sizeText: (Long) -> String,
    onPick: (NextcloudBackupFile) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = rememberRedesignColors()
    RedesignSheet(
        colors = colors, onDismiss = onDismiss,
        header = { SheetTitle("Nextcloud", stringResource(Res.string.nextcloud_backups_list_title), colors) }
    ) { _ ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { SheetText(stringResource(Res.string.nextcloud_restore_picker_desc), colors) }
            if (onRefresh != null) Box(
                Modifier.size(Redesign.TopControl).redesignButton(CircleShape, colors.track, onClick = onRefresh),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Rounded.Refresh, contentDescription = stringResource(Res.string.refresh), tint = colors.on, modifier = Modifier.size(22.dp)) }
        }
        when {
            loading -> Column(
                Modifier.fillMaxWidth().padding(vertical = 56.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                CircularProgressIndicator(color = colors.accent)
                SheetText(stringResource(Res.string.nextcloud_loading_backups), colors)
            }
            backups.isEmpty() -> Column(
                Modifier.fillMaxWidth().padding(vertical = 40.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                DialogMark(Icons.Rounded.CloudOff, colors)
                Text(
                    stringResource(Res.string.nextcloud_no_backups_found), fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold,
                    color = colors.on, textAlign = TextAlign.Center
                )
            }
            else -> backups.forEach { backup ->
                val date = remember(backup.name, backup.lastModifiedMillis) { dateText(backup) }
                BackupCard(backup, date, sizeText(backup.sizeBytes), colors) { onPick(backup) }
            }
        }
    }
}

@Composable
private fun BackupCard(backup: NextcloudBackupFile, date: String, size: String, colors: RedesignColors, onClick: () -> Unit) = Row(
    modifier = Modifier
        .fillMaxWidth()
        .redesignButton(RoundedCornerShape(24.dp), colors.rowBackground, onClick = onClick)
        .padding(12.dp),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalAlignment = Alignment.CenterVertically
) {
    RowIcon(rememberVectorPainter(if (backup.isAuto) Icons.Rounded.CloudSync else Icons.Rounded.CloudUpload), body = colors.pick, ink = colors.onPick)
    Column(Modifier.weight(1f)) {
        Text(date, fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on)
        Text(
            size + " · " + stringResource(if (backup.isAuto) Res.string.backup_type_auto else Res.string.backup_type_manual),
            fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium, color = colors.onVariant
        )
    }
    Text(
        stringResource(Res.string.restore_action), fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Bold, color = colors.on,
        modifier = Modifier.background(colors.track, CircleShape).padding(horizontal = 12.dp, vertical = 8.dp)
    )
}

@Composable
internal fun RestoreDialog(backup: NextcloudBackupFile, date: String, size: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    val colors = rememberRedesignColors()
    RedesignDialog(
        title = stringResource(Res.string.nextcloud_restore_confirm_title), colors = colors, onDismiss = onDismiss,
        text = stringResource(Res.string.nextcloud_restore_confirm_desc),
        mark = { DialogMark(Icons.Rounded.CloudDownload, colors) },
        body = {
            Column(Modifier.fillMaxWidth().background(colors.rowBackground, RoundedCornerShape(20.dp)).padding(horizontal = 14.dp, vertical = 12.dp)) {
                Text(date, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on)
                Text(
                    size + " · " + stringResource(if (backup.isAuto) Res.string.backup_type_auto else Res.string.backup_type_manual),
                    fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium, color = colors.onVariant
                )
            }
        }
    ) { DialogButtons(stringResource(Res.string.restore_action), colors, onDismiss = onDismiss, onConfirm = onConfirm) }
}
