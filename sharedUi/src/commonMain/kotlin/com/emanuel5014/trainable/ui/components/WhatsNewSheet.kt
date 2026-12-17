package com.emanuel5014.trainable.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emanuel5014.trainable.data.remote.ReleaseNotes
import com.emanuel5014.trainable.data.remote.forPlatform
import com.emanuel5014.trainable.data.remote.localized
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.whats_new_done
import com.emanuel5014.trainable.sharedui.resources.whats_new_title
import com.emanuel5014.trainable.ui.redesign.RedesignSheet
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.util.isPreReleaseVersion
import kotlinx.serialization.json.Json
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.stringResource

/** Where the app carries the `changelog.json` of its own version (copied there before a build, see HANDOFF). */
const val BUNDLED_CHANGELOG = "files/changelog.json"

private val notesJson = Json { ignoreUnknownKeys = true }

/**
 * The notes the app was built with, only the items meant for [platform]; null when the file is missing, cannot be
 * read or has nothing for this app.
 */
@OptIn(ExperimentalResourceApi::class)
suspend fun bundledReleaseNotes(platform: String): ReleaseNotes? = runCatching {
    notesJson.decodeFromString<ReleaseNotes>(Res.readBytes(BUNDLED_CHANGELOG).decodeToString()).forPlatform(platform)
}.getOrNull()?.takeIf { it.items.isNotEmpty() }

/**
 * What changed in the installed version: the same rows as the Android update sheet, under "What's new" and the
 * version, with one button that closes it. Shown once after an update and again from Settings > About.
 */
@Composable
fun WhatsNewSheet(notes: ReleaseNotes, language: String, onOpenUrl: (String) -> Unit, onDismiss: () -> Unit) {
    val colors = rememberRedesignColors()
    RedesignSheet(
        colors = colors, onDismiss = onDismiss,
        header = { ReleaseTitle(notes.version, isPreReleaseVersion(notes.version), stringResource(Res.string.whats_new_title), colors) },
        footer = { close -> SheetButton(stringResource(Res.string.whats_new_done), colors, Modifier.weight(1f), icon = Icons.Rounded.Check, main = true, onClick = close) }
    ) { _ ->
        ReleaseHeadline(notes.headline.localized(language), colors)
        ReleaseNotesSections(notes.items, language, onOpenUrl)
    }
}
