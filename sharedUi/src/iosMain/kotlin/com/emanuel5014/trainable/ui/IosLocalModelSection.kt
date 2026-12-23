package com.emanuel5014.trainable.ui

import com.emanuel5014.trainable.ui.screens.settings.LocalModelRow
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.emanuel5014.trainable.ui.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.interop.LocalUIViewController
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
import com.emanuel5014.trainable.sharedui.resources.ai_model_import_note_ios
import com.emanuel5014.trainable.sharedui.resources.delete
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

@Composable
internal fun ModelImportError.message(): String = when (this) {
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
