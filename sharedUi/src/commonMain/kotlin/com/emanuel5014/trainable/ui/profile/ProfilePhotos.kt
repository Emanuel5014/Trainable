package com.emanuel5014.trainable.ui.profile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import com.emanuel5014.trainable.ui.components.shared.ImageEditorDialog
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.screens.physicalcheck.decodePhotoBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.time.Clock

/**
 * The user's own photos: the avatar, the membership card's background and the background of the screens. Each is
 * one file in the app's own folder, replaced when a new one is picked; they are not in the backup.
 */
enum class ProfilePhoto(val fileName: String) {
    Avatar("profile_avatar.jpg"),
    Card("membership_card.jpg"),
    Background("screen_background.jpg")
}

/** Reads and writes the files of [ProfilePhoto]. Blocking: call it off the main thread. */
interface ProfilePhotoFiles {
    fun read(photo: ProfilePhoto): ByteArray?
    fun write(photo: ProfilePhoto, bytes: ByteArray): Boolean
}

@Composable
expect fun rememberProfilePhotoFiles(): ProfilePhotoFiles

/** Opens the system photo library for one photo; [onPicked] gets it as an upright JPEG, longest side about 2048. */
@Composable
expect fun rememberProfilePhotoPicker(onPicked: (ByteArray) -> Unit): () -> Unit

/** The decoded photos by file and stamp, so going back to a screen does not decode them again (main thread only). */
private object PhotoCache {
    private val bitmaps = HashMap<ProfilePhoto, Pair<Long, ImageBitmap>>()
    operator fun get(photo: ProfilePhoto, stamp: Long): ImageBitmap? = bitmaps[photo]?.takeIf { it.first == stamp }?.second
    operator fun set(photo: ProfilePhoto, stamp: Long, bitmap: ImageBitmap) { bitmaps[photo] = stamp to bitmap }
}

/**
 * The photo [photo] as it is now, read again whenever [stamp] changes. Null while there is none ([stamp] 0) or the
 * file is missing, as after a backup restored on another phone: the caller then draws its fallback.
 */
@Composable
fun rememberProfilePhoto(photo: ProfilePhoto, stamp: Long): ImageBitmap? {
    val files = rememberProfilePhotoFiles()
    val bitmap by produceState(if (stamp == 0L) null else PhotoCache[photo, stamp], photo, stamp) {
        if (stamp == 0L) {
            value = null
            return@produceState
        }
        PhotoCache[photo, stamp]?.let { value = it; return@produceState }
        val decoded = withContext(Dispatchers.Default) { files.read(photo)?.let { decodePhotoBitmap(it) } }
        if (decoded != null) PhotoCache[photo, stamp] = decoded
        value = decoded
    }
    return bitmap
}

/**
 * Picks a photo from the library, lets the user crop and turn it, saves it as [photo] and gives [onSaved] the new
 * stamp to store. Returns what opens the library. The editor is drawn where this is called.
 */
@Composable
fun rememberProfilePhotoChooser(photo: ProfilePhoto, onSaved: (stamp: Long) -> Unit): () -> Unit {
    val files = rememberProfilePhotoFiles()
    val scope = rememberCoroutineScope()
    val saved by rememberUpdatedState(onSaved)
    var picked by remember { mutableStateOf<ByteArray?>(null) }
    val pick = rememberProfilePhotoPicker { picked = it }
    picked?.let { bytes ->
        ImageEditorDialog(
            imageBytes = bytes,
            lockedRatio = photo.shape(),
            round = photo == ProfilePhoto.Avatar,
            onDismiss = { picked = null },
            onConfirm = { edited ->
                picked = null
                scope.launch {
                    val written = withContext(Dispatchers.Default) { files.write(photo, edited) }
                    if (written) saved(Clock.System.now().toEpochMilliseconds())
                }
            }
        )
    }
    return pick
}

/** Width over height of the place this photo is drawn in, the only shape it can be cut to; both on the phone held upright. */
@Composable
private fun ProfilePhoto.shape(): Float {
    val window = LocalWindowInfo.current.containerSize
    val short = minOf(window.width, window.height).coerceAtLeast(1)
    val long = maxOf(window.width, window.height).coerceAtLeast(1)
    return when (this) {
        ProfilePhoto.Avatar -> 1f
        // As wide as the page and MembershipCardHeight tall
        ProfilePhoto.Card -> with(LocalDensity.current) { (short.toDp() - Redesign.Margin * 2) / MembershipCardHeight }.coerceIn(16f / 9f, 3f)
        ProfilePhoto.Background -> short.toFloat() / long
    }
}
