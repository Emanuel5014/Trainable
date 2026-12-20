package com.emanuel5014.trainable.ui.screens.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.ai.AiModelStatus
import com.emanuel5014.trainable.data.ai.AiModelVariant
import com.emanuel5014.trainable.data.ai.backend.ScanReadiness
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.ai_device_unsupported
import com.emanuel5014.trainable.sharedui.resources.ai_disclaimer_beta
import com.emanuel5014.trainable.sharedui.resources.ai_download_cancel
import com.emanuel5014.trainable.sharedui.resources.ai_model_delete
import com.emanuel5014.trainable.sharedui.resources.ai_model_delete_confirm_desc
import com.emanuel5014.trainable.sharedui.resources.ai_model_delete_confirm_title
import com.emanuel5014.trainable.sharedui.resources.ai_model_download
import com.emanuel5014.trainable.sharedui.resources.ai_model_download_retry
import com.emanuel5014.trainable.sharedui.resources.ai_model_downloading
import com.emanuel5014.trainable.sharedui.resources.ai_model_import
import com.emanuel5014.trainable.sharedui.resources.ai_model_importing
import com.emanuel5014.trainable.sharedui.resources.ai_model_ready
import com.emanuel5014.trainable.sharedui.resources.ai_model_requirements
import com.emanuel5014.trainable.sharedui.resources.ai_model_variant
import com.emanuel5014.trainable.sharedui.resources.ai_scan_desc
import com.emanuel5014.trainable.sharedui.resources.ai_scan_toggle
import com.emanuel5014.trainable.sharedui.resources.ai_section_title
import com.emanuel5014.trainable.sharedui.resources.delete
import com.emanuel5014.trainable.ui.redesign.RedesignConfirm
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Settings › AI on both platforms: the scan switch, where the AI runs (the phone or a provider) and the beta note.
 * [localModelSection] holds the rows of the on-device model, right under the providers.
 */
@Composable
fun AiSettingsContent(
    onNavigateBack: () -> Unit,
    scanEnabled: Boolean,
    onScanEnabledChange: (Boolean) -> Unit,
    providers: AiProvidersModel,
    deviceSupported: Boolean,
    /** Why the phone can't run the model, under "On this phone" when [deviceSupported] is false. */
    localUnavailableText: StringResource = Res.string.ai_device_unsupported,
    localModelSection: @Composable (activeIsLocal: Boolean) -> Unit = {}
) = SettingsPage(stringResource(Res.string.ai_section_title), onNavigateBack) {
    val providerRows by providers.rows.collectAsState()
    val activeId by providers.activeId.collectAsState()
    // A profile that no longer exists leaves the phone as the place the scan runs
    val activeIsLocal = ScanReadiness.resolveActive(activeId, providerRows.map { it.profile }) == null
    SettingsCard {
        SettingsToggleRow(
            stringResource(Res.string.ai_scan_toggle), scanEnabled, onScanEnabledChange,
            icon = Icons.Rounded.DocumentScanner, description = stringResource(Res.string.ai_scan_desc)
        )
        SettingsReveal(scanEnabled) {
            AiProvidersSection(
                rows = providerRows, activeId = activeId, activeIsLocal = activeIsLocal, deviceSupported = deviceSupported,
                localUnavailableText = localUnavailableText, viewModel = providers
            )
            localModelSection(activeIsLocal)
        }
        BetaNote()
    }
}

@Composable
internal fun BetaNote() {
    val colors = settingsColors()
    Row(
        Modifier.fillMaxWidth().padding(12.dp).background(colors.track, RoundedCornerShape(20.dp)).padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            "BETA", fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.6.sp, color = colors.onPick,
            modifier = Modifier.background(colors.pick, CircleShape).padding(horizontal = 8.dp, vertical = 4.dp)
        )
        Text(stringResource(Res.string.ai_disclaimer_beta), fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium, color = colors.onVariant)
    }
}

/**
 * Which model runs on the phone, and getting it onto the phone (download or import), then deleting it. Both platforms
 * hand in their own state; [onCancel] is null for what cannot be stopped, [onDelete] where the model only gets onto the phone.
 */
@Composable
fun LocalModelRow(
    variants: List<AiModelVariant>,
    selected: AiModelVariant,
    onSelect: (AiModelVariant) -> Unit,
    requiredRamGb: Int,
    status: AiModelStatus,
    onDownload: () -> Unit,
    onCancel: (() -> Unit)?,
    onDelete: (() -> Unit)?,
    onImport: () -> Unit,
    importNote: String,
    importError: String?
) {
    val colors = settingsColors()
    var confirmDelete by remember { mutableStateOf(false) }
    SettingsRow(stringResource(Res.string.ai_model_variant), trailing = {
        if (variants.size > 1) SettingsMiniSwitch(variants.map { it to it.displayName }, selected, onSelect) else RowValue(selected.displayName)
    }) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            QuietText(stringResource(Res.string.ai_model_requirements, selected.sizeLabel, requiredRamGb))
            when (status) {
                is AiModelStatus.Downloading -> ModelProgress(status, onCancel)
                AiModelStatus.Ready -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
                    Text(
                        stringResource(Res.string.ai_model_ready), fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on,
                        modifier = Modifier.weight(1f)
                    )
                    if (onDelete != null) SettingsTextAction(stringResource(Res.string.ai_model_delete), danger = true) { confirmDelete = true }
                }
                else -> {
                    val failed = status as? AiModelStatus.Error
                    if (failed != null) SheetResult(failed.message, ok = false, colors)
                    SheetButton(
                        if (failed != null) stringResource(Res.string.ai_model_download_retry) else stringResource(Res.string.ai_model_download, selected.displayName),
                        colors, Modifier.fillMaxWidth(), icon = Icons.Rounded.CloudDownload, main = true, onClick = onDownload
                    )
                    SheetButton(stringResource(Res.string.ai_model_import), colors, icon = Icons.Rounded.FileOpen, onClick = onImport)
                    QuietText(importNote)
                    if (importError != null) SheetResult(importError, ok = false, colors)
                }
            }
        }
    }
    if (confirmDelete && onDelete != null) RedesignConfirm(
        stringResource(Res.string.ai_model_delete_confirm_title), stringResource(Res.string.ai_model_delete_confirm_desc), stringResource(Res.string.delete),
        rememberRedesignColors(), onDismiss = { confirmDelete = false }, danger = true
    ) {
        confirmDelete = false
        onDelete()
    }
}

@Composable
private fun QuietText(text: String) =
    Text(text, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium, color = settingsColors().onVariant)

@Composable
private fun ModelProgress(status: AiModelStatus.Downloading, onCancel: (() -> Unit)?) {
    val colors = settingsColors()
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(if (status.importing) Res.string.ai_model_importing else Res.string.ai_model_downloading, (status.progress * 100).toInt()).replace("%%", "%"),
            fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on, modifier = Modifier.weight(1f)
        )
        if (onCancel != null) SettingsTextAction(stringResource(Res.string.ai_download_cancel), danger = true, onClick = onCancel)
    }
    Canvas(
        Modifier.fillMaxWidth().height(8.dp).semantics { progressBarRangeInfo = ProgressBarRangeInfo(status.progress, 0f..1f) }
    ) {
        val radius = CornerRadius(size.height / 2)
        drawRoundRect(colors.track, cornerRadius = radius)
        val done = Size(size.width * status.progress.coerceIn(0f, 1f), size.height)
        if (done.width > 0f) drawRoundRect(colors.gradient, size = done, cornerRadius = radius)
    }
}
