package com.emanuel5014.trainable.ui.profile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import com.emanuel5014.trainable.data.repository.encodeIosJpeg
import com.emanuel5014.trainable.data.repository.iosDocumentsPath
import com.emanuel5014.trainable.data.repository.toByteArray
import com.emanuel5014.trainable.data.repository.toNSData
import com.emanuel5014.trainable.ui.rememberIosPhotoCapture
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSData
import platform.Foundation.NSFileManager
import platform.Foundation.dataWithContentsOfFile
import platform.Foundation.writeToFile

@Composable
actual fun rememberProfilePhotoFiles(): ProfilePhotoFiles = IosProfilePhotoFiles

/** The photos in Documents/profile, next to the routine photos. */
private object IosProfilePhotoFiles : ProfilePhotoFiles {
    private fun folder(): String? = iosDocumentsPath()?.let { "$it/profile" }

    override fun read(photo: ProfilePhoto): ByteArray? =
        folder()?.let { NSData.dataWithContentsOfFile("$it/${photo.fileName}") }?.toByteArray()

    @OptIn(ExperimentalForeignApi::class)
    override fun write(photo: ProfilePhoto, bytes: ByteArray): Boolean {
        val folder = folder() ?: return false
        NSFileManager.defaultManager.createDirectoryAtPath(folder, withIntermediateDirectories = true, attributes = null, error = null)
        return bytes.toNSData().writeToFile("$folder/${photo.fileName}", atomically = true)
    }
}

/** The photo library for one photo, as an upright JPEG (the system picker needs no permission). */
@Composable
actual fun rememberProfilePhotoPicker(onPicked: (ByteArray) -> Unit): () -> Unit {
    val picked by rememberUpdatedState(onPicked)
    val capture = rememberIosPhotoCapture(
        selectionLimit = 1,
        deniedText = "",
        onPicked = { photos -> photos.firstOrNull()?.let { picked(it) } },
        onCameraResult = { _, _ -> },
        onCameraDenied = {},
        preparePhoto = { encodeIosJpeg(it, maxSide = 2048, quality = 90) }
    )
    return remember(capture) { capture.pickPhotos }
}
