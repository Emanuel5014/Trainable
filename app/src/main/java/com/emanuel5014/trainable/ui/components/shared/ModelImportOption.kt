package com.emanuel5014.trainable.ui.components.shared

import android.net.Uri
import android.text.format.Formatter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.emanuel5014.trainable.R
import com.emanuel5014.trainable.data.ai.ModelImportError

/** Opens the files for a model. They cannot be filtered on the .litertlm extension: every one is offered, and checked afterwards. */
@Composable
fun rememberModelPicker(onPicked: (Uri) -> Unit): () -> Unit {
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) onPicked(uri) }
    return { picker.launch(arrayOf("*/*")) }
}

/** Why the last import was refused. */
@Composable
fun ModelImportError.message(): String = when (this) {
    ModelImportError.NotLiteRtLm -> stringResource(R.string.ai_import_error_format)
    ModelImportError.UnsupportedModel -> stringResource(R.string.ai_import_error_unsupported)
    is ModelImportError.NotEnoughSpace ->
        stringResource(R.string.ai_import_error_space, Formatter.formatFileSize(LocalContext.current, neededBytes))
    ModelImportError.CannotRead -> stringResource(R.string.ai_import_error_read)
    ModelImportError.Busy -> stringResource(R.string.ai_import_error_busy)
}
