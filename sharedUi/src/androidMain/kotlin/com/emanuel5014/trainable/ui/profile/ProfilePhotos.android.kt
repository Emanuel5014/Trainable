package com.emanuel5014.trainable.ui.profile

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File

/** Longest side of a picked photo before the editor: plenty for a phone screen, small enough to edit quickly. */
private const val MAX_SIDE = 2048

@Composable
actual fun rememberProfilePhotoFiles(): ProfilePhotoFiles {
    val context = LocalContext.current.applicationContext
    return remember(context) { AndroidProfilePhotoFiles(File(context.filesDir, "profile")) }
}

/** The photos in files/profile: private to the app, never in the gallery. */
private class AndroidProfilePhotoFiles(private val folder: File) : ProfilePhotoFiles {
    override fun read(photo: ProfilePhoto): ByteArray? =
        runCatching { File(folder, photo.fileName).takeIf { it.isFile }?.readBytes() }.getOrNull()

    override fun write(photo: ProfilePhoto, bytes: ByteArray): Boolean = runCatching {
        folder.mkdirs()
        // Written aside and then moved over the old one, so a failed write never leaves half a photo
        val temp = File(folder, "${photo.fileName}.tmp")
        temp.writeBytes(bytes)
        temp.renameTo(File(folder, photo.fileName))
    }.getOrDefault(false)
}

/** The system photo picker: no permission needed. */
@Composable
actual fun rememberProfilePhotoPicker(onPicked: (ByteArray) -> Unit): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val picked by rememberUpdatedState(onPicked)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val bytes = withContext(Dispatchers.IO) { runCatching { readUpright(context, uri) }.getOrNull() }
            bytes?.let { picked(it) }
        }
    }
    return remember(launcher) {
        { launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
    }
}

/** The photo turned the right way up (ImageDecoder follows its EXIF orientation), scaled down, as a JPEG. */
private fun readUpright(context: Context, uri: Uri): ByteArray {
    val source = ImageDecoder.createSource(context.contentResolver, uri)
    val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
        val longest = maxOf(info.size.width, info.size.height)
        if (longest > MAX_SIDE) decoder.setTargetSampleSize(longest / MAX_SIDE)
        // A software bitmap, so it can be compressed and edited
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
    }
    return ByteArrayOutputStream().use { out ->
        bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
        bitmap.recycle()
        out.toByteArray()
    }
}
