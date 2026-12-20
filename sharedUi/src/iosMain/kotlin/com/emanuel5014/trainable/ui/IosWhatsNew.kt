package com.emanuel5014.trainable.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalUriHandler
import com.emanuel5014.trainable.data.remote.ReleaseNoteItem
import com.emanuel5014.trainable.data.remote.ReleaseNotes
import com.emanuel5014.trainable.platform.IosAppLocale
import com.emanuel5014.trainable.ui.components.WhatsNewSheet
import com.emanuel5014.trainable.ui.components.bundledReleaseNotes
import com.emanuel5014.trainable.util.releaseCoreVersion
import platform.Foundation.NSBundle
import platform.Foundation.NSUserDefaults

/**
 * AltStore shows a release's notes in a small box, so the app shows them itself: once, on the first launch of a new
 * build, from the `changelog.json` it was built with. The build seen last is kept in the user defaults; a fresh
 * install marks its own build as seen during the first setup, so only updates show the sheet.
 */
internal object IosWhatsNew {
    private const val SEEN_KEY = "whatsnew.seen_build"

    val versionName: String
        get() = NSBundle.mainBundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String ?: ""

    private val build: String
        get() = "$versionName(${NSBundle.mainBundle.objectForInfoDictionaryKey("CFBundleVersion") as? String ?: ""})"

    fun isUnseen(): Boolean = NSUserDefaults.standardUserDefaults.stringForKey(SEEN_KEY) != build

    fun markSeen() = NSUserDefaults.standardUserDefaults.setObject(build, forKey = SEEN_KEY)

    /** The bundled notes when they belong to this version (a file left from an older version is never shown). */
    suspend fun notes(): ReleaseNotes? = bundledReleaseNotes(ReleaseNoteItem.PLATFORM_IOS)
        ?.takeIf { releaseCoreVersion(it.version) == releaseCoreVersion(versionName) }
}

/** The sheet on the first launch after an update; nothing when this build has no notes. [onDone] once there is nothing left to read. */
@Composable
internal fun IosWhatsNewAfterUpdate(onDone: () -> Unit) {
    var notes by remember { mutableStateOf<ReleaseNotes?>(null) }
    LaunchedEffect(Unit) {
        val bundled = IosWhatsNew.notes()
        if (bundled == null) {
            IosWhatsNew.markSeen()
            onDone()
        } else notes = bundled
    }
    notes?.let { shown ->
        IosWhatsNewSheet(shown, onDismiss = {
            IosWhatsNew.markSeen()
            notes = null
            onDone()
        })
    }
}

@Composable
private fun IosWhatsNewSheet(notes: ReleaseNotes, onDismiss: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    WhatsNewSheet(
        notes = notes,
        language = IosAppLocale.language(),
        onOpenUrl = { uriHandler.openUri(it) },
        onDismiss = onDismiss
    )
}
