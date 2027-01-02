package com.emanuel5014.trainable.ui.screens.onboarding

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Info
import androidx.compose.runtime.Composable
import com.emanuel5014.trainable.ui.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.emanuel5014.trainable.data.ai.AiModelStatus
import com.emanuel5014.trainable.data.ai.AiModelVariant
import com.emanuel5014.trainable.data.ai.backend.ScanReadiness
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.ai_device_unsupported
import com.emanuel5014.trainable.sharedui.resources.ai_section_title
import com.emanuel5014.trainable.sharedui.resources.onboarding_ai_download_note
import com.emanuel5014.trainable.sharedui.resources.onboarding_ai_local_unsupported_desc
import com.emanuel5014.trainable.sharedui.resources.onboarding_ai_local_unsupported_title
import com.emanuel5014.trainable.sharedui.resources.onboarding_ai_scan_desc
import com.emanuel5014.trainable.sharedui.resources.onboarding_ai_scan_title
import com.emanuel5014.trainable.sharedui.resources.onboarding_ai_toggle_title
import com.emanuel5014.trainable.ui.screens.settings.AiProvidersModel
import com.emanuel5014.trainable.ui.screens.settings.AiProvidersSection
import com.emanuel5014.trainable.ui.screens.settings.BetaNote
import com.emanuel5014.trainable.ui.screens.settings.LocalModelRow
import com.emanuel5014.trainable.ui.screens.settings.SettingsCard
import com.emanuel5014.trainable.ui.screens.settings.SettingsNote
import com.emanuel5014.trainable.ui.screens.settings.SettingsReveal
import com.emanuel5014.trainable.ui.screens.settings.SettingsRow
import com.emanuel5014.trainable.ui.screens.settings.SettingsToggleRow
import org.jetbrains.compose.resources.stringResource

/** The on-device model as the platform has it: Android offers E2B and E4B, iOS only E2B. */
class OnboardingLocalAi(
    val variants: List<AiModelVariant>,
    val selected: AiModelVariant,
    val onSelect: (AiModelVariant) -> Unit,
    val status: AiModelStatus,
    val onDownload: () -> Unit,
    /** Null for what cannot be stopped. */
    val onCancel: (() -> Unit)?,
    /** The platform's own picker for a model the user already has, and what to know about it. */
    val onImport: () -> Unit,
    val importNote: String,
    val importError: String?,
    /** RAM the platform asks for (Android: the variant's own, iOS: 8 GB). */
    val requiredRamGb: (AiModelVariant) -> Int = { it.requiredRamGb }
)

/** Where the scan can run: the saved providers (cloud key or PC server) and, when the phone can, the on-device model. */
class OnboardingAi(
    val providers: AiProvidersModel,
    /** Null when this phone can't run the on-device model: only providers are offered. */
    val local: OnboardingLocalAi?,
    /** RAM the on-device model needs on this platform (Android 6 GB, iOS 8 GB), told to phones without it. */
    val localRequiredRamGb: Int
)

/** "Scansiona la scheda": the rows of Settings › AI, with the model to download or import while the scan is on. */
@Composable
internal fun AiStep(choices: OnboardingChoices, ai: OnboardingAi, hero: @Composable () -> Unit) = OnboardingPage(
    stringResource(Res.string.ai_section_title), stringResource(Res.string.onboarding_ai_scan_title), hero, stringResource(Res.string.onboarding_ai_scan_desc)
) {
    var scan by choices.aiScanEnabled
    val rows by ai.providers.rows.collectAsState()
    val activeId by ai.providers.activeId.collectAsState()
    // A profile that no longer exists leaves the phone as the place the scan runs
    val activeIsLocal = ScanReadiness.resolveActive(activeId, rows.map { it.profile }) == null
    val local = ai.local

    if (local == null) SettingsCard {
        SettingsRow(
            stringResource(Res.string.onboarding_ai_local_unsupported_title), icon = Icons.Rounded.Info,
            description = stringResource(Res.string.onboarding_ai_local_unsupported_desc, ai.localRequiredRamGb)
        )
    }
    SettingsCard {
        SettingsToggleRow(stringResource(Res.string.onboarding_ai_toggle_title), scan, { scan = it }, icon = Icons.Rounded.DocumentScanner)
        SettingsReveal(scan) {
            AiProvidersSection(
                rows = rows, activeId = activeId, activeIsLocal = activeIsLocal, deviceSupported = local != null,
                localUnavailableText = Res.string.ai_device_unsupported, viewModel = ai.providers, showLocal = local != null
            )
            if (local != null && activeIsLocal) LocalModelRow(
                variants = local.variants, selected = local.selected, onSelect = local.onSelect, requiredRamGb = local.requiredRamGb(local.selected),
                status = local.status, onDownload = local.onDownload, onCancel = local.onCancel, onDelete = null, onImport = local.onImport,
                importNote = local.importNote, importError = local.importError
            )
            BetaNote()
        }
    }
    if (scan && local != null && activeIsLocal && local.status !is AiModelStatus.Ready) SettingsNote(stringResource(Res.string.onboarding_ai_download_note))
}
