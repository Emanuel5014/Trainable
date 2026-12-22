package com.emanuel5014.trainable.ui.screens.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.data_backup
import com.emanuel5014.trainable.sharedui.resources.export_csv
import com.emanuel5014.trainable.sharedui.resources.export_database
import com.emanuel5014.trainable.sharedui.resources.import_csv
import com.emanuel5014.trainable.sharedui.resources.import_database
import com.emanuel5014.trainable.sharedui.resources.reset_app_button
import com.emanuel5014.trainable.ui.screens.settings.search.SettingKey
import com.emanuel5014.trainable.ui.screens.settings.search.settingsTarget
import org.jetbrains.compose.resources.stringResource

/**
 * Settings › Data: the automatic backups ([backups]), then what is done by hand. The platforms only open their own
 * pickers; [extra] adds rows of one of them.
 */
@Composable
fun DataSettingsSection(
    backups: @Composable () -> Unit,
    /** A backup is being written or read. */
    busy: Boolean,
    onExport: (includeImages: Boolean) -> Unit,
    onImport: () -> Unit,
    onExportCsv: () -> Unit,
    onImportCsv: () -> Unit,
    onReset: () -> Unit,
    extra: @Composable () -> Unit = {}
) {
    var askImages by remember { mutableStateOf(false) }
    var askReset by remember { mutableStateOf(false) }
    SettingsGroup(stringResource(Res.string.data_backup)) {
        backups()
        SettingsCard {
            SettingsRow(
                stringResource(Res.string.export_database), icon = Icons.Rounded.CloudUpload, busy = busy, onClick = { askImages = true },
                modifier = Modifier.settingsTarget(SettingKey.ExportDatabase)
            )
            SettingsRow(
                stringResource(Res.string.import_database), icon = Icons.Rounded.CloudDownload, enabled = !busy, onClick = onImport,
                modifier = Modifier.settingsTarget(SettingKey.ImportDatabase)
            )
            extra()
            SettingsRow(
                stringResource(Res.string.export_csv), icon = Icons.Rounded.TableChart, onClick = onExportCsv,
                modifier = Modifier.settingsTarget(SettingKey.ExportCsv)
            )
            SettingsRow(
                stringResource(Res.string.import_csv), icon = Icons.Rounded.TableChart, onClick = onImportCsv,
                modifier = Modifier.settingsTarget(SettingKey.ImportCsv)
            )
        }
        SettingsCard {
            SettingsRow(
                stringResource(Res.string.reset_app_button), icon = Icons.Rounded.RestartAlt, danger = true, onClick = { askReset = true },
                modifier = Modifier.settingsTarget(SettingKey.ResetApp)
            )
        }
    }
    if (askImages) IncludeImagesDialog(onDismiss = { askImages = false }) { images ->
        askImages = false
        onExport(images)
    }
    if (askReset) ResetAppDialog(onDismiss = { askReset = false }) {
        askReset = false
        onReset()
    }
}
