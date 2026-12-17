package com.emanuel5014.trainable.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BubbleChart
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.ImportExport
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.SpaceDashboard
import androidx.compose.material.icons.rounded.SportsGymnastics
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.WavingHand
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.remote.ReleaseNoteItem
import com.emanuel5014.trainable.data.remote.localized
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.update_beta_chip
import com.emanuel5014.trainable.sharedui.resources.update_fixes_count
import com.emanuel5014.trainable.sharedui.resources.update_section_improved
import com.emanuel5014.trainable.sharedui.resources.update_section_new
import com.emanuel5014.trainable.sharedui.resources.update_sheet_title
import com.emanuel5014.trainable.sharedui.resources.update_show_details
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.SheetLabel
import com.emanuel5014.trainable.ui.redesign.SheetTitle
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.screens.settings.RowTextInset
import com.emanuel5014.trainable.ui.screens.settings.SettingsReveal
import com.emanuel5014.trainable.ui.screens.settings.SettingsRow
import com.emanuel5014.trainable.ui.screens.settings.SettingsSheetRows
import com.emanuel5014.trainable.util.releaseDisplayVersion
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Where a release's issue numbers open. */
const val RELEASE_ISSUES_URL = "https://github.com/Emanuel5014/Trainable/issues/"

/**
 * The notes of a release, shared by the Android update sheet and the "What's new" sheet: New and Improved as named
 * cards of rows, the fixes behind one row that names their count (open from the start when there is nothing else).
 * A row with details or issues opens on tap; an issue opens on GitHub.
 */
@Composable
fun ReleaseNotesSections(items: List<ReleaseNoteItem>, language: String, onOpenUrl: (String) -> Unit) {
    val (fixes, rest) = items.partition { it.type == ReleaseNoteItem.TYPE_FIXED }
    val (improved, new) = rest.partition { it.type == ReleaseNoteItem.TYPE_IMPROVED }
    listOf(Res.string.update_section_new to new, Res.string.update_section_improved to improved).forEach { (label, notes) ->
        if (notes.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SheetLabel("${stringResource(label)} · ${notes.size}", rememberRedesignColors())
            SettingsSheetRows(inset = RowTextInset) { notes.forEach { NoteRow(it, language, onOpenUrl) } }
        }
    }
    if (fixes.isNotEmpty()) {
        var open by rememberSaveable { mutableStateOf(rest.isEmpty()) }
        SettingsSheetRows(inset = RowTextInset) {
            OpeningRow(Icons.Rounded.Build, pluralStringResource(Res.plurals.update_fixes_count, fixes.size, fixes.size), null, open, { open = !open })
            SettingsReveal(open) { fixes.forEach { NoteRow(it, language, onOpenUrl) } }
        }
    }
}

@Composable
private fun NoteRow(item: ReleaseNoteItem, language: String, onOpenUrl: (String) -> Unit) {
    val colors = rememberRedesignColors()
    val details = item.details.localized(language)
    var open by rememberSaveable { mutableStateOf(false) }
    val opens = details.isNotEmpty() || item.issues.isNotEmpty()
    OpeningRow(areaIcon(item.area), item.title.localized(language), item.summary.localized(language).ifEmpty { null }, open, if (opens) ({ open = !open }) else null) {
        if (details.isNotEmpty()) Text(details, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium, color = colors.on)
        if (item.issues.isNotEmpty()) FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 10.dp)
        ) { item.issues.forEach { issue -> SheetButton("#$issue", colors, height = 36.dp) { onOpenUrl(RELEASE_ISSUES_URL + issue) } } }
    }
}

/** A row that opens on tap to show [details] under its text. */
@Composable
private fun OpeningRow(
    icon: ImageVector,
    title: String,
    summary: String?,
    open: Boolean,
    onToggle: (() -> Unit)?,
    details: (@Composable ColumnScope.() -> Unit)? = null
) {
    val turn by animateFloatAsState(if (open) 180f else 0f, tween(RedesignMotion.OPEN, easing = RedesignMotion.Smooth), label = "chevron")
    Column {
        SettingsRow(
            title, icon = icon, description = summary, onClick = onToggle,
            trailing = if (onToggle == null) null else ({
                Icon(
                    Icons.Rounded.ExpandMore, contentDescription = stringResource(Res.string.update_show_details), tint = rememberRedesignColors().onVariant,
                    modifier = Modifier.size(24.dp).graphicsLayer { rotationZ = turn }
                )
            })
        )
        if (details != null) SettingsReveal(open) { Column(Modifier.padding(start = RowTextInset, end = 16.dp, bottom = 14.dp), content = details) }
    }
}

/** The name of a release at the top of its sheet, after what says when it came out or what the sheet is for. */
@Composable
fun ReleaseTitle(version: String, beta: Boolean, eyebrow: String, colors: RedesignColors) = SheetTitle(
    listOfNotNull(if (beta) stringResource(Res.string.update_beta_chip) else null, eyebrow.ifEmpty { null }).joinToString(" · "),
    stringResource(Res.string.update_sheet_title, releaseDisplayVersion(version)), colors
)

/** What the release is about, in a sentence. */
@Composable
fun ReleaseHeadline(text: String, colors: RedesignColors) {
    if (text.isNotEmpty()) Text(
        text, fontSize = 15.sp, lineHeight = 21.sp, fontWeight = FontWeight.Medium, color = colors.onVariant, modifier = Modifier.padding(horizontal = 6.dp)
    )
}

/** The icon of a part of the app named in the notes (see tools/release_notes.py for the list). */
fun areaIcon(area: String): ImageVector = when (area) {
    "updates" -> Icons.Rounded.SystemUpdate
    "dashboard" -> Icons.Rounded.SpaceDashboard
    "routines" -> Icons.Rounded.ViewAgenda
    "history" -> Icons.Rounded.CalendarMonth
    "analytics" -> Icons.Rounded.Insights
    "workouts" -> Icons.Rounded.FitnessCenter
    "exercises" -> Icons.Rounded.SportsGymnastics
    "timers" -> Icons.Rounded.Timer
    "onboarding" -> Icons.Rounded.WavingHand
    "notifications" -> Icons.Rounded.Notifications
    "appearance" -> Icons.Rounded.Palette
    "liquid_glass" -> Icons.Rounded.BubbleChart
    "backup" -> Icons.Rounded.CloudSync
    "import_export" -> Icons.Rounded.ImportExport
    "ai" -> Icons.Rounded.AutoAwesome
    "widgets" -> Icons.Rounded.Widgets
    "journal" -> Icons.Rounded.EditNote
    "settings" -> Icons.Rounded.Tune
    "physical_check" -> Icons.Rounded.MonitorWeight
    "report" -> Icons.Rounded.Description
    else -> Icons.Rounded.NewReleases
}
