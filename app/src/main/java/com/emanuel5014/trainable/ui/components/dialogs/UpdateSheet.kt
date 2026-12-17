package com.emanuel5014.trainable.ui.components

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignSheet
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.screens.settings.SheetTip
import com.emanuel5014.trainable.ui.screens.settings.SheetResult
import android.text.format.Formatter
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.emanuel5014.trainable.R
import com.emanuel5014.trainable.data.remote.GitHubRelease
import com.emanuel5014.trainable.data.remote.ReleaseNotes
import com.emanuel5014.trainable.data.remote.localized
import com.emanuel5014.trainable.util.UpdateError
import com.emanuel5014.trainable.util.UpdateFiles
import com.emanuel5014.trainable.util.UpdatePhase
import com.emanuel5014.trainable.util.isFinal
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/**
 * The update offer and everything after it, as a sheet: the release with its notes grouped as new, improved and
 * fixed (one line each, opened for the details), and at the bottom the action of the current phase (download,
 * progress, install, error). Closing it while downloading only hides it: the download goes on in its notification.
 *
 * [notes] are the release's notes in every language (null = show the release text as it is).
 */
@Composable
fun UpdateSheet(
    phase: UpdatePhase,
    notes: ReleaseNotes?,
    onDownload: () -> Unit,
    onInstall: () -> Unit,
    onCancelDownload: () -> Unit,
    onSkip: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val release = phase.releaseOrNull() ?: return
    val context = LocalContext.current
    val locale = context.resources.configuration.locales[0] ?: Locale.getDefault()
    val apkSize = UpdateFiles.apkAsset(release)?.size ?: 0L
    val sizeText = if (apkSize > 0) Formatter.formatShortFileSize(context, apkSize) else null
    val colors = rememberRedesignColors()
    // "Skip" slides the sheet away first, then tells the manager, as closing it does
    var skipping by remember { mutableStateOf(false) }

    RedesignSheet(
        colors = colors,
        onDismiss = { if (skipping) onSkip() else onDismiss() },
        header = {
            ReleaseTitle(release.tagName, release.prerelease, listOfNotNull(releaseDate(release.publishedAt, locale), sizeText).joinToString(" · "), colors)
        },
        footer = { close -> UpdateActions(phase, release, sizeText, colors, onDownload, onInstall, onCancelDownload, onOpenUrl, close) }
    ) { close ->
        ReleaseHeadline(notes?.headline?.localized(locale.language).orEmpty(), colors)
        if (release.prerelease) SheetNote(stringResource(R.string.update_is_beta), colors)
        PhaseStatus(phase, colors)
        if (phase is UpdatePhase.Available) SheetButton(stringResource(R.string.update_skip_version), colors) {
            skipping = true
            close()
        }
        if (notes == null) SheetNote(release.body, colors) else ReleaseNotesSections(notes.items, locale.language, onOpenUrl)
    }
}

private fun UpdatePhase.releaseOrNull(): GitHubRelease? = when (this) {
    UpdatePhase.Idle -> null
    is UpdatePhase.Available -> release
    is UpdatePhase.Downloading -> release
    is UpdatePhase.Verifying -> release
    is UpdatePhase.ReadyToInstall -> release
    is UpdatePhase.Installing -> release
    is UpdatePhase.Failed -> release
}

/** "2026-11-11T22:14:38Z" → "11 nov 2026" in the app's language; null when missing or unreadable. */
private fun releaseDate(iso: String, locale: Locale): String? = runCatching {
    OffsetDateTime.parse(iso).toLocalDate()
        .format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale))
}.getOrNull()

@Composable
private fun SheetNote(text: String, colors: RedesignColors) = Text(
    text, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium, color = colors.onVariant, modifier = Modifier.padding(horizontal = 6.dp)
)

/** Where the update stands: what it costs, how far it is, that it is ready, or what went wrong. */
@Composable
private fun PhaseStatus(phase: UpdatePhase, colors: RedesignColors) {
    val context = LocalContext.current
    when (phase) {
        is UpdatePhase.Failed ->
            if (phase.error == UpdateError.OTHER_SOURCE) SheetTip(updateErrorText(phase.error, phase.detail), colors)
            else SheetResult(updateErrorText(phase.error, phase.detail), ok = false, colors)
        is UpdatePhase.ReadyToInstall -> SheetResult(stringResource(R.string.update_ready_note), ok = true, colors)
        is UpdatePhase.Installing -> SheetTip(stringResource(R.string.update_installing_note), colors)
        is UpdatePhase.Available -> {
            val metered = remember {
                context.getSystemService(android.net.ConnectivityManager::class.java)?.isActiveNetworkMetered == true
            }
            val size = UpdateFiles.apkAsset(phase.release)?.size ?: 0L
            if (metered && size > 0) SheetTip(stringResource(R.string.update_metered_note, Formatter.formatShortFileSize(context, size)), colors)
        }
        is UpdatePhase.Downloading, is UpdatePhase.Verifying -> DownloadProgress(phase as? UpdatePhase.Downloading, colors)
        UpdatePhase.Idle -> Unit
    }
}

@Composable
private fun DownloadProgress(downloading: UpdatePhase.Downloading?, colors: RedesignColors) = Column(Modifier.padding(horizontal = 6.dp)) {
    val context = LocalContext.current
    val fraction = downloading?.fraction
    val bar = Modifier.fillMaxWidth().height(8.dp)
    if (fraction != null) LinearProgressIndicator({ fraction }, bar, color = colors.accent, trackColor = colors.track, gapSize = 0.dp, drawStopIndicator = {})
    else LinearProgressIndicator(bar, color = colors.accent, trackColor = colors.track)
    Text(
        text = when {
            downloading == null -> stringResource(R.string.update_verifying)
            downloading.total > 0 -> stringResource(
                R.string.update_progress_of,
                Formatter.formatShortFileSize(context, downloading.downloaded),
                Formatter.formatShortFileSize(context, downloading.total)
            )
            else -> Formatter.formatShortFileSize(context, downloading.downloaded)
        },
        fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on, modifier = Modifier.padding(top = 10.dp)
    )
    Text(stringResource(R.string.update_hide_note), fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium, color = colors.onVariant)
}

/** What can be done now, at the bottom of the sheet: the way out at the left, the next step at the right. */
@Composable
private fun RowScope.UpdateActions(
    phase: UpdatePhase,
    release: GitHubRelease,
    sizeText: String?,
    colors: RedesignColors,
    onDownload: () -> Unit,
    onInstall: () -> Unit,
    onCancelDownload: () -> Unit,
    onOpenUrl: (String) -> Unit,
    close: () -> Unit
) {
    @Composable
    fun Out(label: Int, onClick: () -> Unit = close) = SheetButton(stringResource(label), colors, Modifier.weight(1f), height = 56.dp, onClick = onClick)

    @Composable
    fun Next(label: String, onClick: () -> Unit) = SheetButton(label, colors, Modifier.weight(1f), main = true, onClick = onClick)

    when (phase) {
        is UpdatePhase.Available -> {
            Out(R.string.later)
            Next(sizeText?.let { stringResource(R.string.update_download_size, it) } ?: stringResource(R.string.update_now), onDownload)
        }
        is UpdatePhase.Downloading, is UpdatePhase.Verifying -> {
            if (phase is UpdatePhase.Downloading) Out(R.string.update_cancel_download, onCancelDownload)
            Next(stringResource(R.string.update_hide), close)
        }
        is UpdatePhase.ReadyToInstall, is UpdatePhase.Installing -> {
            Out(if (phase is UpdatePhase.Installing) R.string.close else R.string.later)
            Next(stringResource(R.string.update_install), onInstall)
        }
        is UpdatePhase.Failed -> {
            Out(R.string.close)
            if (!phase.error.isFinal) Next(stringResource(R.string.retry), onDownload)
            else if (release.htmlUrl.isNotEmpty()) Next(stringResource(R.string.update_open_release)) { onOpenUrl(release.htmlUrl) }
        }
        UpdatePhase.Idle -> Unit
    }
}

/** The message for an updater error, in the user's language. */
@Composable
fun updateErrorText(error: UpdateError, detail: String?): String = when (error) {
    UpdateError.NETWORK -> stringResource(R.string.update_error_network)
    UpdateError.RATE_LIMITED -> stringResource(R.string.update_error_rate_limited)
    UpdateError.SERVER -> stringResource(R.string.update_error_server)
    UpdateError.NO_APK -> stringResource(R.string.update_error_no_apk)
    UpdateError.STORAGE -> if (detail != null && detail.any { it.isDigit() } && detail.length < 16) {
        stringResource(R.string.update_error_storage, detail)
    } else {
        stringResource(R.string.update_error_storage_plain)
    }
    UpdateError.CORRUPT -> stringResource(R.string.update_error_corrupt)
    UpdateError.OTHER_SOURCE -> stringResource(R.string.update_error_other_source)
    UpdateError.WRONG_APP -> stringResource(R.string.update_error_wrong_app)
    UpdateError.INSTALL_CONFLICT -> stringResource(R.string.update_error_install_conflict)
    UpdateError.INSTALL_STORAGE -> stringResource(R.string.update_error_install_storage)
    UpdateError.INSTALL_FAILED -> stringResource(R.string.update_error_install, detail.orEmpty()).trim()
}
