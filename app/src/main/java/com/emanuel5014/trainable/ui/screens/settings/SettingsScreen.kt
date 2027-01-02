package com.emanuel5014.trainable.ui.screens.settings

import android.os.Build
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.ui.Modifier
import com.emanuel5014.trainable.R
import androidx.compose.ui.res.stringResource
import android.content.Intent
import android.net.Uri
import android.text.format.Formatter
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.emanuel5014.trainable.BuildConfig
import com.emanuel5014.trainable.MainActivity
import com.emanuel5014.trainable.data.remote.ReleaseNoteItem
import com.emanuel5014.trainable.data.remote.nextcloud.NextcloudBackupFile
import com.emanuel5014.trainable.ui.redesign.RedesignSnackbarHost
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.screens.settings.search.PlatformSetting
import com.emanuel5014.trainable.ui.screens.settings.search.SettingKey
import com.emanuel5014.trainable.ui.screens.settings.search.SettingNeed
import com.emanuel5014.trainable.ui.screens.settings.search.SettingsSearchSource
import com.emanuel5014.trainable.ui.screens.settings.search.settingsTarget
import com.emanuel5014.trainable.util.AppVersion
import com.emanuel5014.trainable.util.backup.DebugTransfer
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.system.exitProcess
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    onNavigateToWorkoutSettings: () -> Unit,
    onNavigateToExercises: () -> Unit,
    onNavigateToAiSettings: () -> Unit,
    onNavigateToPersonalizationSettings: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToNotificationSettings: () -> Unit,
    onNavigateToDonors: () -> Unit,
    onNavigateToImportHistory: () -> Unit,
    /** The first section, whose name is beside the title. */
    onOpenDashboard: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val autoBackupEnabled by viewModel.autoBackupEnabled.collectAsState()
    val autoBackupFrequency by viewModel.autoBackupFrequency.collectAsState()
    val autoBackupFolderUri by viewModel.autoBackupFolderUri.collectAsState()
    val autoBackupMaxCount by viewModel.autoBackupMaxCount.collectAsState()
    val autoBackupIncludeImages by viewModel.autoBackupIncludeImages.collectAsState()
    val nextcloudBackupEnabled by viewModel.nextcloudBackupEnabled.collectAsState()
    val nextcloudAutoBackupEnabled by viewModel.nextcloudAutoBackupEnabled.collectAsState()
    val nextcloudServerUrl by viewModel.nextcloudServerUrl.collectAsState()
    val nextcloudUsername by viewModel.nextcloudUsername.collectAsState()
    val nextcloudRemoteFolder by viewModel.nextcloudRemoteFolder.collectAsState()
    val nextcloudWifiOnly by viewModel.nextcloudWifiOnly.collectAsState()
    val nextcloudAutoBackupFrequency by viewModel.nextcloudAutoBackupFrequency.collectAsState()
    val nextcloudAutoBackupMaxCount by viewModel.nextcloudAutoBackupMaxCount.collectAsState()
    val nextcloudAutoBackupIncludeImages by viewModel.nextcloudAutoBackupIncludeImages.collectAsState()
    val nextcloudTestState by viewModel.nextcloudTestState.collectAsState()
    val isTestingConnection by viewModel.isTestingConnection.collectAsState()
    val isNextcloudBackingUp by viewModel.isNextcloudBackingUp.collectAsState()
    val isNextcloudRestoring by viewModel.isNextcloudRestoring.collectAsState()
    val nextcloudBackups by viewModel.nextcloudBackups.collectAsState()
    val isLoadingNextcloudBackups by viewModel.isLoadingNextcloudBackups.collectAsState()

    val backupStatus by viewModel.backupStatus.collectAsState()
    val webServerState by viewModel.webServerState.collectAsState()

    val betaUpdates by viewModel.betaUpdates.collectAsState()

    val context = LocalContext.current
    // What replaces the database or the language starts the app over
    val restart = {
        val intent = Intent(context, MainActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        context.startActivity(intent)
        exitProcess(0)
    }
    val restartImported = {
        Toast.makeText(context, context.getString(R.string.database_imported), Toast.LENGTH_LONG).show()
        restart()
    }
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollState = rememberScrollState()
    var includeImagesChoice by remember { mutableStateOf(false) }

    val backupState = BackupSettingsUiState(
        autoBackupEnabled = autoBackupEnabled,
        autoBackupFrequency = autoBackupFrequency,
        autoBackupFolderUri = autoBackupFolderUri,
        autoBackupFolderLabel = autoBackupFolderUri?.let(viewModel::getFolderDisplayPath),
        autoBackupMaxCount = autoBackupMaxCount,
        autoBackupIncludeImages = autoBackupIncludeImages,
        nextcloudBackupEnabled = nextcloudBackupEnabled,
        nextcloudAutoBackupEnabled = nextcloudAutoBackupEnabled,
        nextcloudServerUrl = nextcloudServerUrl,
        nextcloudUsername = nextcloudUsername,
        nextcloudHost = nextcloudServerUrl?.let { url -> try { Uri.parse(url).host ?: url } catch (e: Exception) { url } },
        nextcloudRemoteFolder = nextcloudRemoteFolder,
        nextcloudWifiOnly = nextcloudWifiOnly,
        nextcloudAutoBackupFrequency = nextcloudAutoBackupFrequency,
        nextcloudAutoBackupMaxCount = nextcloudAutoBackupMaxCount,
        nextcloudAutoBackupIncludeImages = nextcloudAutoBackupIncludeImages,
        nextcloudTestState = nextcloudTestState,
        isTestingConnection = isTestingConnection,
        isNextcloudBackingUp = isNextcloudBackingUp,
        isNextcloudRestoring = isNextcloudRestoring,
        nextcloudBackups = nextcloudBackups,
        isLoadingNextcloudBackups = isLoadingNextcloudBackups
    )
    val backupActions = remember(viewModel) { viewModel.backupSettingsActions() }

    LaunchedEffect(backupStatus) {
        backupStatus?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearStatus()
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        uri?.let { viewModel.exportDatabase(it, includeImagesChoice) }
    }

    // The CSV export sheet (routines, period, exercises ...); it picks where to save the file itself
    var showCsvExport by remember { mutableStateOf(false) }
    if (showCsvExport) {
        com.emanuel5014.trainable.ui.screens.history.AndroidHistoryCsvExport(onDismiss = { showCsvExport = false })
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            viewModel.importDatabase(it) { restartImported() }
        }
    }

    // Debug app only: the stable app hands over a fresh backup (DebugTransfer), restored like an imported one
    val stableTransferLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val uri = result.data?.data
        if (result.resultCode == android.app.Activity.RESULT_OK && uri != null) {
            viewModel.importDatabase(uri) { restartImported() }
        }
    }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        uri?.let { viewModel.setAutoBackupFolder(it) }
    }

    val restartingText = stringResource(R.string.restarting_app)
    val language by viewModel.userLanguage.collectAsState()
    val webBrowsers by viewModel.webBrowsers.collectAsState()
    SettingsContent(
        state = viewModel.state,
        onNavigateToWorkoutSettings = onNavigateToWorkoutSettings,
        onNavigateToExercises = onNavigateToExercises,
        onNavigateToAiSettings = onNavigateToAiSettings,
        onNavigateToPersonalizationSettings = onNavigateToPersonalizationSettings,
        onNavigateToProfile = onNavigateToProfile,
        onNavigateToNotificationSettings = onNavigateToNotificationSettings,
        searchSource = rememberSearchSource(localModel = viewModel.aiDeviceSupported),
        onOpenDashboard = onOpenDashboard,
        scrollState = scrollState,
        snackbarHost = { RedesignSnackbarHost(snackbarHostState, rememberRedesignColors()) },
        languageRow = { LanguageSettingRow(language) { code -> viewModel.setLanguage(code) { restart() } } },
        platformSections = {
            DataSettingsSection(
                backups = {
                    BackupSettingsCards(
                        state = backupState,
                        actions = backupActions,
                        onPickFolder = { folderPickerLauncher.launch(null) },
                        onRestored = { restartImported() },
                        dateText = ::formatNextcloudBackupDate,
                        sizeText = { Formatter.formatFileSize(context, it) }
                    )
                },
                busy = false,
                onExport = { images ->
                    includeImagesChoice = images
                    exportLauncher.launch(if (images) "Trainable_Backup_Full.zip" else "Trainable_Backup.zip")
                },
                onImport = { importLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) },
                onExportCsv = { showCsvExport = true },
                onImportCsv = onNavigateToImportHistory,
                onReset = {
                    viewModel.resetApp {
                        Toast.makeText(context, restartingText, Toast.LENGTH_SHORT).show()
                        restart()
                    }
                },
                extra = {
                    if (DebugTransfer.isDebugApp(context)) SettingsRow(
                        stringResource(R.string.debug_transfer_button), icon = Icons.Rounded.CloudSync,
                        onClick = {
                            val request = DebugTransfer.requestIntent(context)
                            val launched = DebugTransfer.isStableReady(context) && runCatching { stableTransferLauncher.launch(request) }.isSuccess
                            if (!launched) Toast.makeText(context, context.getString(R.string.debug_transfer_missing), Toast.LENGTH_LONG).show()
                        }
                    )
                }
            )
            WebDashboardSettings(
                running = webServerState.isRunning,
                url = webServerState.url,
                browsers = webBrowsers,
                currentPin = viewModel::currentWebPin,
                onToggle = { viewModel.toggleWebServer() },
                onPermissions = viewModel::setWebBrowserPermissions,
                onRevoke = viewModel::revokeWebBrowser,
                onRevokeAll = viewModel::revokeAllWebBrowsers
            )
        },
        aboutSection = {
            AboutSettingsSection(
                versionName = BuildConfig.VERSION_NAME,
                platform = ReleaseNoteItem.PLATFORM_ANDROID,
                language = LocalConfiguration.current.locales[0].language,
                onOpenUrl = { url -> context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) },
                onNavigateToDonors = onNavigateToDonors,
                updateRows = {
                    SettingsRow(
                        stringResource(R.string.check_for_updates), Modifier.settingsTarget(SettingKey.CheckUpdates), icon = Icons.Rounded.SystemUpdate,
                        onClick = { viewModel.checkForUpdates() }
                    )
                    BetaUpdatesRow(
                        betaOn = betaUpdates,
                        installedIsBeta = AppVersion.isPreRelease(BuildConfig.VERSION_NAME),
                        onChange = viewModel::setBetaUpdates
                    )
                }
            )
        }
    )
}

/** What the search of the settings can't know by itself: what this phone can do, and the rows only Android has. */
@Composable
private fun rememberSearchSource(localModel: Boolean): SettingsSearchSource {
    val context = LocalContext.current
    val language = LocalConfiguration.current.locales[0].language
    return remember(context, language, localModel) {
        SettingsSearchSource(
            language = language,
            has = buildSet {
                add(SettingNeed.CustomVibration)
                if (localModel) add(SettingNeed.LocalModel)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) add(SettingNeed.SystemColors)
            },
            settings = listOf(
                PlatformSetting(
                    SettingKey.WebDashboard, context.getString(R.string.web_dashboard), null, Icons.Rounded.Wifi,
                    beside = SettingKey.ResetApp, group = context.getString(R.string.web_server_section_title)
                ),
                PlatformSetting(
                    SettingKey.CheckUpdates, context.getString(R.string.check_for_updates), null, Icons.Rounded.SystemUpdate, beside = SettingKey.WhatsNew
                ),
                PlatformSetting(
                    SettingKey.BetaUpdates, context.getString(R.string.beta_updates_title), context.getString(R.string.beta_updates_desc),
                    Icons.Rounded.Science, beside = SettingKey.WhatsNew
                ),
                PlatformSetting(
                    SettingKey.AiAnalytics, context.getString(R.string.ai_resource_analytics_toggle), context.getString(R.string.ai_resource_analytics_desc),
                    Icons.Rounded.Analytics, beside = SettingKey.AiModel, needs = setOf(SettingNeed.AiScan, SettingNeed.LocalModel)
                )
            )
        )
    }
}

private fun formatNextcloudBackupDate(backup: NextcloudBackupFile): String {
    try {
        val regex = Regex("""Trainable_(?:Auto)?Backup_(\d{4}-\d{2}-\d{2})_(\d{2})(\d{2})(\d{2})\.zip""")
        val match = regex.find(backup.name)
        if (match != null) {
            val (datePart, hour, min, sec) = match.destructured
            val sdf = SimpleDateFormat("yyyy-MM-dd_HHmmss", Locale.getDefault())
            val parsed = sdf.parse("${datePart}_${hour}${min}${sec}")
            if (parsed != null) {
                val outFormat = SimpleDateFormat("d MMM yyyy • HH:mm", Locale.getDefault())
                return outFormat.format(parsed)
            }
        }
    } catch (e: Exception) {
        // fallback
    }
    return try {
        val outFormat = SimpleDateFormat("d MMM yyyy • HH:mm", Locale.getDefault())
        outFormat.format(java.util.Date(backup.lastModifiedMillis))
    } catch (e: Exception) {
        backup.name
    }
}

/** The shared backup cards call the view model functions of the same names. */
private fun SettingsViewModel.backupSettingsActions() = object : BackupSettingsActions {
    override fun setAutoBackupEnabled(enabled: Boolean) = this@backupSettingsActions.setAutoBackupEnabled(enabled)
    override fun setAutoBackupFrequency(frequency: Int) = this@backupSettingsActions.setAutoBackupFrequency(frequency)
    override fun setAutoBackupMaxCount(count: Int) { this@backupSettingsActions.setAutoBackupMaxCount(count) }
    override fun setAutoBackupIncludeImages(include: Boolean) { this@backupSettingsActions.setAutoBackupIncludeImages(include) }
    override fun setNextcloudBackupEnabled(enabled: Boolean) = this@backupSettingsActions.setNextcloudBackupEnabled(enabled)
    override fun setNextcloudAutoBackupEnabled(enabled: Boolean) = this@backupSettingsActions.setNextcloudAutoBackupEnabled(enabled)
    override fun setNextcloudAutoBackupSettings(frequency: Int, maxCount: Int, includeImages: Boolean, wifiOnly: Boolean) =
        this@backupSettingsActions.setNextcloudAutoBackupSettings(frequency, maxCount, includeImages, wifiOnly)
    override fun clearNextcloudTestState() = this@backupSettingsActions.clearNextcloudTestState()
    override fun testNextcloudConnection(serverUrl: String, username: String, passwordOrToken: String) =
        this@backupSettingsActions.testNextcloudConnection(serverUrl, username, passwordOrToken)
    override fun saveNextcloudConfig(serverUrl: String, username: String, passwordOrToken: String, remoteFolder: String) =
        this@backupSettingsActions.saveNextcloudConfig(serverUrl, username, passwordOrToken, remoteFolder)
    override fun disconnectNextcloud() = this@backupSettingsActions.disconnectNextcloud()
    override fun backupToNextcloud(includeImages: Boolean) = this@backupSettingsActions.backupToNextcloud(includeImages)
    override fun loadNextcloudBackups() = this@backupSettingsActions.loadNextcloudBackups()
    override fun restoreFromNextcloud(backupFile: NextcloudBackupFile, onSuccess: () -> Unit) =
        this@backupSettingsActions.restoreFromNextcloud(backupFile, onSuccess)
}
