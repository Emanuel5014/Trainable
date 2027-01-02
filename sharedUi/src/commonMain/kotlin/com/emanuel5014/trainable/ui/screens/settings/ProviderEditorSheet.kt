package com.emanuel5014.trainable.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.emanuel5014.trainable.data.ai.backend.ScanBackendException
import com.emanuel5014.trainable.data.ai.remote.AiProfileList
import com.emanuel5014.trainable.data.ai.remote.AiProtocol
import com.emanuel5014.trainable.data.ai.remote.BaseUrlPolicy
import com.emanuel5014.trainable.data.ai.remote.KeyState
import com.emanuel5014.trainable.data.ai.remote.ProviderPreset
import com.emanuel5014.trainable.data.ai.remote.ProviderPresets
import com.emanuel5014.trainable.data.ai.remote.UrlCheck
import com.emanuel5014.trainable.data.ai.remote.UrlRejection
import com.emanuel5014.trainable.data.ai.remote.requiresKey
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.ai_provider_editor_add_title
import com.emanuel5014.trainable.sharedui.resources.ai_provider_editor_edit_title
import com.emanuel5014.trainable.sharedui.resources.ai_provider_key
import com.emanuel5014.trainable.sharedui.resources.ai_provider_key_host_changed
import com.emanuel5014.trainable.sharedui.resources.ai_provider_key_invalid
import com.emanuel5014.trainable.sharedui.resources.ai_provider_key_keep
import com.emanuel5014.trainable.sharedui.resources.ai_provider_key_optional
import com.emanuel5014.trainable.sharedui.resources.ai_provider_key_remove
import com.emanuel5014.trainable.sharedui.resources.ai_provider_key_required
import com.emanuel5014.trainable.sharedui.resources.ai_provider_key_will_remove
import com.emanuel5014.trainable.sharedui.resources.ai_provider_model
import com.emanuel5014.trainable.sharedui.resources.ai_provider_model_hint
import com.emanuel5014.trainable.sharedui.resources.ai_provider_models_load
import com.emanuel5014.trainable.sharedui.resources.ai_provider_models_none
import com.emanuel5014.trainable.sharedui.resources.ai_provider_name
import com.emanuel5014.trainable.sharedui.resources.ai_provider_protocol
import com.emanuel5014.trainable.sharedui.resources.ai_provider_protocol_claude
import com.emanuel5014.trainable.sharedui.resources.ai_provider_protocol_openai
import com.emanuel5014.trainable.sharedui.resources.ai_provider_save
import com.emanuel5014.trainable.sharedui.resources.ai_provider_test
import com.emanuel5014.trainable.sharedui.resources.ai_provider_test_ok
import com.emanuel5014.trainable.sharedui.resources.ai_provider_url
import com.emanuel5014.trainable.sharedui.resources.ai_provider_url_cleartext
import com.emanuel5014.trainable.sharedui.resources.ai_provider_url_example
import com.emanuel5014.trainable.sharedui.resources.ai_provider_url_invalid
import com.emanuel5014.trainable.sharedui.resources.ai_provider_url_scheme
import com.emanuel5014.trainable.sharedui.resources.ai_section_title
import com.emanuel5014.trainable.ui.redesign.FieldLabel
import com.emanuel5014.trainable.ui.redesign.RedesignChip
import com.emanuel5014.trainable.ui.redesign.RedesignSheet
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.SheetTitle
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

/** Adds a provider ([editing] null) or edits a saved one; the API key is never shown again once saved. */
@Composable
fun ProviderEditorSheet(
    editing: ProviderRow?,
    viewModel: AiProvidersModel,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val profile = editing?.profile

    var name by remember { mutableStateOf(profile?.name.orEmpty()) }
    var protocol by remember { mutableStateOf(profile?.protocol ?: AiProtocol.OPENAI_COMPAT) }
    var baseUrl by remember { mutableStateOf(profile?.baseUrl ?: "https://") }
    var model by remember { mutableStateOf(profile?.model.orEmpty()) }
    var key by remember { mutableStateOf("") }
    var clearKey by remember { mutableStateOf(false) }
    var urlHint by remember { mutableStateOf<String?>(null) }
    var models by remember { mutableStateOf<List<String>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    val urlCheck = BaseUrlPolicy.check(baseUrl)
    val urlTyped = baseUrl.trim().removePrefix("https://").removePrefix("http://").isNotEmpty()
    val savedKeyExists = profile?.encryptedKey != null
    // The saved key only follows the profile to the host it was saved for
    val hostChanged = profile != null && !AiProfileList.keepsKey(profile, profile.copy(baseUrl = baseUrl))
    val savedKeyUsable = editing?.keyState == KeyState.PRESENT && !hostChanged && !clearKey
    val typedKey = AiProfileList.cleanKey(key)
    val keyInvalid = typedKey != null && !AiProfileList.isValidKey(typedKey)
    val keyRequired = requiresKey(protocol, baseUrl)
    val keyMissing = keyRequired && !savedKeyUsable && typedKey == null
    val canSave = urlCheck is UrlCheck.Ok && model.isNotBlank() && !keyMissing && !keyInvalid

    fun draft() = ProviderDraft(
        id = profile?.id,
        name = name,
        protocol = protocol,
        baseUrl = baseUrl,
        model = model,
        // null keeps the saved key, blank removes it, anything else replaces it
        plainKey = when {
            key.isNotBlank() -> key
            clearKey -> ""
            else -> null
        }
    )

    suspend fun describe(error: Throwable): String =
        (error as? ScanBackendException)?.userMessage() ?: error.message.orEmpty()

    fun applyPreset(preset: ProviderPreset) {
        if (name.isBlank()) name = preset.name
        protocol = preset.protocol
        baseUrl = preset.baseUrl
        urlHint = preset.hint
        if (model.isBlank()) preset.model?.let { model = it }
        models = emptyList()
        status = null
    }

    val colors = rememberRedesignColors()
    RedesignSheet(
        colors = colors, onDismiss = onDismiss,
        header = {
            SheetTitle(
                stringResource(Res.string.ai_section_title),
                stringResource(if (editing == null) Res.string.ai_provider_editor_add_title else Res.string.ai_provider_editor_edit_title), colors
            )
        },
        footer = { close ->
            SheetButton(
                stringResource(Res.string.ai_provider_test), colors, Modifier.weight(1f), height = 48.dp, enabled = canSave && !busy
            ) {
                scope.launch {
                    busy = true
                    status = null
                    viewModel.test(draft()).fold(
                        onSuccess = { status = true to getString(Res.string.ai_provider_test_ok) }, onFailure = { status = false to describe(it) }
                    )
                    busy = false
                }
            }
            SheetButton(
                stringResource(Res.string.ai_provider_save), colors, Modifier.weight(1f), icon = Icons.Rounded.Check, main = true, enabled = canSave && !busy
            ) { viewModel.save(draft(), onSaved = close) }
        },
        spacing = 8.dp
    ) { _ ->
        Chips { ProviderPresets.all.forEach { preset -> RedesignChip(preset.name, false, colors) { applyPreset(preset) } } }
        SheetField(stringResource(Res.string.ai_provider_name), name, { name = it }, colors, placeholder = "")
        FieldLabel(stringResource(Res.string.ai_provider_protocol), colors)
        Chips {
            listOf(AiProtocol.OPENAI_COMPAT to Res.string.ai_provider_protocol_openai, AiProtocol.ANTHROPIC to Res.string.ai_provider_protocol_claude)
                .forEach { (value, label) ->
                    val on = protocol == value
                    RedesignChip(stringResource(label), on, colors, icon = if (on) Icons.Rounded.Check else null) { protocol = value }
                }
        }
        val rejection = (urlCheck as? UrlCheck.Rejected)?.reason?.takeIf { urlTyped }
        SheetField(
            stringResource(Res.string.ai_provider_url), baseUrl,
            {
                baseUrl = it
                models = emptyList()
                status = null
            },
            colors, keyboard = KeyboardType.Uri, wrong = rejection != null,
            hint = when (rejection) {
                UrlRejection.CLEARTEXT_TO_PUBLIC_HOST -> stringResource(Res.string.ai_provider_url_cleartext)
                UrlRejection.UNSUPPORTED_SCHEME -> stringResource(Res.string.ai_provider_url_scheme)
                UrlRejection.INVALID -> stringResource(Res.string.ai_provider_url_invalid)
                null -> urlHint?.let { stringResource(Res.string.ai_provider_url_example, it) }
            }
        )
        SheetField(
            stringResource(Res.string.ai_provider_key), key, { key = it }, colors, placeholder = if (savedKeyUsable) "••••••" else "", secret = true,
            wrong = keyInvalid,
            hint = stringResource(
                when {
                    keyInvalid -> Res.string.ai_provider_key_invalid
                    clearKey -> Res.string.ai_provider_key_will_remove
                    savedKeyExists && hostChanged -> Res.string.ai_provider_key_host_changed
                    savedKeyUsable -> Res.string.ai_provider_key_keep
                    keyRequired -> Res.string.ai_provider_key_required
                    else -> Res.string.ai_provider_key_optional
                }
            )
        )
        if (savedKeyExists && !clearKey) SettingsTextAction(stringResource(Res.string.ai_provider_key_remove), danger = true) { clearKey = true }
        SheetField(
            stringResource(Res.string.ai_provider_model), model, { model = it }, colors, placeholder = "", keyboard = KeyboardType.Uri,
            hint = stringResource(Res.string.ai_provider_model_hint)
        )
        SettingsTextAction(stringResource(Res.string.ai_provider_models_load), enabled = !busy && urlCheck is UrlCheck.Ok && !keyInvalid) {
            scope.launch {
                busy = true
                status = null
                viewModel.loadModels(draft()).fold(
                    onSuccess = { list ->
                        models = list
                        if (list.isEmpty()) status = false to getString(Res.string.ai_provider_models_none)
                    },
                    onFailure = { status = false to describe(it) }
                )
                busy = false
            }
        }
        if (models.isNotEmpty()) Chips {
            models.take(MAX_MODEL_CHIPS).forEach { id -> RedesignChip(id, id == model, colors) { model = id } }
        }
        status?.let { (ok, text) -> SheetResult(text, ok, colors) }
    }
}

@Composable
private fun Chips(content: @Composable () -> Unit) =
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }

private const val MAX_MODEL_CHIPS = 40
