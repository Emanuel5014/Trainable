package com.emanuel5014.trainable.ui.screens.settings

import androidx.compose.ui.Modifier
import com.emanuel5014.trainable.ui.components.shared.message
import com.emanuel5014.trainable.ui.components.shared.rememberModelPicker
import com.emanuel5014.trainable.R
import androidx.compose.ui.res.stringResource
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.emanuel5014.trainable.data.ai.AiModelVariant
import com.emanuel5014.trainable.ui.screens.settings.search.SettingKey
import com.emanuel5014.trainable.ui.screens.settings.search.settingsTarget

/** Settings › AI with Android's on-device model (Gemma E2B or E4B) and the phone's metrics while it runs. */
@Composable
fun AiSettingsScreen(
    onNavigateBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
    providersViewModel: AiProvidersViewModel = hiltViewModel()
) {
    val scanEnabled by viewModel.aiScanEnabled.collectAsState()
    val analytics by viewModel.aiResourceAnalyticsEnabled.collectAsState()
    val variant by viewModel.aiModelVariant.collectAsState()
    val status by viewModel.aiModelStatus.collectAsState()
    val importError by viewModel.aiModelImportError.collectAsState()
    val supported = viewModel.aiDeviceSupported
    val pickModel = rememberModelPicker { viewModel.importAiModel(it) }

    // An error left by an earlier visit is no news now
    LaunchedEffect(Unit) { viewModel.clearAiModelImportError() }

    AiSettingsContent(
        onNavigateBack = onNavigateBack,
        scanEnabled = scanEnabled,
        onScanEnabledChange = { viewModel.setAiScanEnabled(it) },
        providers = providersViewModel.model,
        deviceSupported = supported,
        localModelSection = { activeIsLocal ->
            if (activeIsLocal && supported) {
                val selected = AiModelVariant.fromId(variant)
                LocalModelRow(
                    variants = AiModelVariant.entries,
                    selected = selected,
                    onSelect = { viewModel.setAiModelVariant(it.id) },
                    requiredRamGb = selected.requiredRamGb,
                    status = status,
                    onDownload = { viewModel.downloadAiModel() },
                    onCancel = { viewModel.cancelAiModelDownload() },
                    onDelete = { viewModel.deleteAiModel() },
                    onImport = {
                        viewModel.clearAiModelImportError()
                        pickModel()
                    },
                    importNote = stringResource(R.string.ai_model_import_note),
                    importError = importError?.message()
                )
                // The phone's metrics only mean something where the on-device model can run
                SettingsToggleRow(
                    stringResource(R.string.ai_resource_analytics_toggle), analytics, { viewModel.setAiResourceAnalyticsEnabled(it) },
                    icon = Icons.Rounded.Analytics, description = stringResource(R.string.ai_resource_analytics_desc),
                    modifier = Modifier.settingsTarget(SettingKey.AiAnalytics)
                )
            }
        }
    )
}
