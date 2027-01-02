package com.emanuel5014.trainable.ui.screens.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.ai.remote.AiProfileList
import com.emanuel5014.trainable.data.ai.remote.HostKind
import com.emanuel5014.trainable.data.ai.remote.KeyState
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.ai_backend_local
import com.emanuel5014.trainable.sharedui.resources.ai_provider_add
import com.emanuel5014.trainable.sharedui.resources.ai_provider_cloud_subtitle
import com.emanuel5014.trainable.sharedui.resources.ai_provider_delete
import com.emanuel5014.trainable.sharedui.resources.ai_provider_delete_body
import com.emanuel5014.trainable.sharedui.resources.ai_provider_delete_title
import com.emanuel5014.trainable.sharedui.resources.ai_provider_edit
import com.emanuel5014.trainable.sharedui.resources.ai_provider_hint_weak
import com.emanuel5014.trainable.sharedui.resources.ai_provider_key_reenter
import com.emanuel5014.trainable.sharedui.resources.ai_provider_pc_subtitle
import com.emanuel5014.trainable.sharedui.resources.ai_where_title
import com.emanuel5014.trainable.sharedui.resources.delete
import com.emanuel5014.trainable.ui.redesign.RedesignConfirm
import com.emanuel5014.trainable.ui.redesign.RedesignMenuAction
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.screens.settings.search.SettingKey
import com.emanuel5014.trainable.ui.screens.settings.search.settingsTarget
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private class EditorTarget(val row: ProviderRow?)

/** "Where the AI runs": the phone or one of the saved providers, plus adding, editing and deleting them. */
@Composable
internal fun AiProvidersSection(
    rows: List<ProviderRow>,
    activeId: String,
    activeIsLocal: Boolean,
    deviceSupported: Boolean,
    localUnavailableText: StringResource,
    viewModel: AiProvidersModel,
    /** False leaves only the providers (the onboarding on a phone that can't run the on-device model). */
    showLocal: Boolean = true
) {
    val colors = settingsColors()
    var editor by remember { mutableStateOf<EditorTarget?>(null) }
    var deleteTarget by remember { mutableStateOf<ProviderRow?>(null) }
    Column(Modifier.settingsTarget(SettingKey.AiProviders).fillMaxWidth().padding(bottom = 12.dp).selectableGroup()) {
        Text(
            stringResource(Res.string.ai_where_title), fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 2.dp).semantics { heading() }
        )
        if (showLocal) SettingsChoiceRow(
            stringResource(Res.string.ai_backend_local), activeIsLocal, icon = Icons.Rounded.PhoneAndroid,
            description = if (deviceSupported) null else stringResource(localUnavailableText), enabled = deviceSupported
        ) { viewModel.select(AiProfileList.LOCAL) }
        rows.forEach { row ->
            val lostKey = row.keyState == KeyState.UNREADABLE
            val ownPc = row.kind == HostKind.PRIVATE
            SettingsChoiceRow(
                row.profile.name, selected = row.profile.id == activeId, icon = if (ownPc) Icons.Rounded.Computer else Icons.Rounded.Cloud,
                description = if (lostKey) stringResource(Res.string.ai_provider_key_reenter) else stringResource(
                    if (ownPc) Res.string.ai_provider_pc_subtitle else Res.string.ai_provider_cloud_subtitle, row.host.orEmpty()
                ),
                warning = lostKey,
                trailing = {
                    RowMenu(
                        row.profile.name,
                        listOf(
                            RedesignMenuAction(stringResource(Res.string.ai_provider_edit), Icons.Rounded.Edit) { editor = EditorTarget(row) },
                            RedesignMenuAction(stringResource(Res.string.ai_provider_delete), Icons.Rounded.Delete, danger = true) { deleteTarget = row }
                        )
                    )
                }
            ) { viewModel.select(row.profile.id) }
        }
        if (!deviceSupported && activeIsLocal) Text(
            stringResource(Res.string.ai_provider_hint_weak), fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium, color = colors.onVariant,
            modifier = Modifier.padding(start = RowTextInset, end = 16.dp, top = 4.dp, bottom = 4.dp)
        )
        SheetButton(
            stringResource(Res.string.ai_provider_add), colors, Modifier.padding(start = RowTextInset, end = 16.dp, top = 6.dp), icon = Icons.Rounded.Add
        ) { editor = EditorTarget(null) }
    }
    editor?.let { target -> ProviderEditorSheet(editing = target.row, viewModel = viewModel, onDismiss = { editor = null }) }
    deleteTarget?.let { row ->
        RedesignConfirm(
            stringResource(Res.string.ai_provider_delete_title), stringResource(Res.string.ai_provider_delete_body, row.profile.name),
            stringResource(Res.string.delete), rememberRedesignColors(), onDismiss = { deleteTarget = null }, danger = true
        ) {
            deleteTarget = null
            viewModel.delete(row.profile.id)
        }
    }
}
