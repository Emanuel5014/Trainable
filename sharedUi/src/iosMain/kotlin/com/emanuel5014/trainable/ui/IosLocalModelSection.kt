package com.emanuel5014.trainable.ui

import com.emanuel5014.trainable.ui.screens.settings.LocalModelRow
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.interop.LocalUIViewController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.emanuel5014.trainable.data.ai.AiModelStatus
import com.emanuel5014.trainable.data.ai.IosLocalAiDevice
import com.emanuel5014.trainable.data.ai.IosModelStore
import com.emanuel5014.trainable.data.ai.ModelImportError
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.ai_import_error_busy
import com.emanuel5014.trainable.sharedui.resources.ai_import_error_format
import com.emanuel5014.trainable.sharedui.resources.ai_import_error_read
import com.emanuel5014.trainable.sharedui.resources.ai_import_error_space
import com.emanuel5014.trainable.sharedui.resources.ai_import_error_unsupported_ios
import com.emanuel5014.trainable.sharedui.resources.ai_model_import
import com.emanuel5014.trainable.sharedui.resources.ai_model_import_note_ios
import com.emanuel5014.trainable.sharedui.resources.delete
import com.emanuel5014.trainable.ui.theme.Error
import com.emanuel5014.trainable.ui.theme.OnSurfaceVariant
import com.emanuel5014.trainable.ui.theme.Primary
import org.jetbrains.compose.resources.stringResource
import platform.Foundation.NSByteCountFormatter
import platform.Foundation.NSByteCountFormatterCountStyleFile
import platform.Foundation.NSURL
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerViewController
import platform.UIKit.UIViewController
import platform.UniformTypeIdentifiers.UTTypeData
import platform.darwin.NSObject

/**
 * The on-device model in the iOS AI settings (A5-4), the same row as Android's with one model only: Gemma 4 E2B (E4B
 * does not fit an iPhone's memory, checks/a5-local-gemma). Download in the background, import a file from Files (opened
 * in place, then copied and checked), delete. Shown only under "On this phone" on an iPhone with 8 GB of RAM.
 */
@Composable
internal fun IosLocalModelSection(activeIsLocal: Boolean, store: IosModelStore = IosAppGraph.localModels) {
    if (!activeIsLocal || !IosLocalAiDevice.isSupported) return
    val status by store.status.collectAsState()
    val importError by store.importError.collectAsState()
    val pick = rememberIosModelPicker(store)

    // An error left by an earlier visit is no news now
    LaunchedEffect(Unit) { store.clearImportError() }

    val current = status
    LocalModelRow(
        variants = listOf(store.variant), selected = store.variant, onSelect = {},
        // An iPhone needs 8 GB for it (IosLocalAiDevice), not Android's 6
        requiredRamGb = 8,
        status = current,
        onDownload = { store.startDownload() },
        // An import is a local copy that finishes on its own; only a download can be stopped
        onCancel = if (current is AiModelStatus.Downloading && current.importing) null else { { store.cancelDownload() } },
        onDelete = { store.delete() },
        onImport = pick,
        importNote = stringResource(Res.string.ai_model_import_note_ios),
        importError = importError?.message()
    )
}

/**
 * Opens Files for a model. The picker opens the file in place (not as a copy, which would take 2.6 GB more in the app's
 * inbox); [IosModelStore.import] reads it inside its security scope and copies it.
 */
@Composable
internal fun rememberIosModelPicker(store: IosModelStore): () -> Unit {
    val presenter = LocalUIViewController.current
    val delegate = remember(store) {
        object : NSObject(), UIDocumentPickerDelegateProtocol {
            override fun documentPicker(controller: UIDocumentPickerViewController, didPickDocumentsAtURLs: List<*>) {
                (didPickDocumentsAtURLs.firstOrNull() as? NSURL)?.absoluteString?.let(store::import)
            }
        }
    }
    return {
        store.clearImportError()
        // A .litertlm file has no type of its own, so every file is offered and checked afterwards
        val picker = UIDocumentPickerViewController(forOpeningContentTypes = listOf(UTTypeData), asCopy = false)
        picker.delegate = delegate
        picker.allowsMultipleSelection = false
        topController(presenter).presentViewController(picker, true, null)
    }
}

/** "Import a model you already have" of the onboarding, with what it takes and why the last one was refused. */
@Composable
internal fun ImportOption(error: ModelImportError?, store: IosModelStore) {
    val pick = rememberIosModelPicker(store)
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        TextButton(onClick = pick) {
            Icon(Icons.Rounded.FileOpen, contentDescription = null, tint = Primary, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(Res.string.ai_model_import), color = Primary, fontWeight = FontWeight.ExtraBold)
        }
        Text(
            stringResource(Res.string.ai_model_import_note_ios),
            style = MaterialTheme.typography.bodySmall,
            color = OnSurfaceVariant,
            modifier = Modifier.fillMaxWidth()
        )
        if (error != null) {
            Text(error.message(), style = MaterialTheme.typography.bodySmall, color = Error, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun ModelImportError.message(): String = when (this) {
    ModelImportError.NotLiteRtLm -> stringResource(Res.string.ai_import_error_format)
    ModelImportError.UnsupportedModel -> stringResource(Res.string.ai_import_error_unsupported_ios)
    is ModelImportError.NotEnoughSpace -> stringResource(
        Res.string.ai_import_error_space,
        NSByteCountFormatter.stringFromByteCount(neededBytes, NSByteCountFormatterCountStyleFile)
    )
    ModelImportError.CannotRead -> stringResource(Res.string.ai_import_error_read)
    ModelImportError.Busy -> stringResource(Res.string.ai_import_error_busy)
}

private fun topController(root: UIViewController): UIViewController {
    var top = root
    while (top.presentedViewController != null) top = top.presentedViewController!!
    return top
}
