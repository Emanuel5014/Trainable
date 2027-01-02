package com.emanuel5014.trainable.ui.components.journal

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.emanuel5014.trainable.domain.journal.SessionJournal
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.journal_row_title
import com.emanuel5014.trainable.sharedui.resources.save
import com.emanuel5014.trainable.ui.redesign.RedesignSheet
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.SheetTitle
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import org.jetbrains.compose.resources.stringResource

/** Edits the journal of an existing workout. Saving hands back the cleaned journal; dismissing discards the edits. */
@Composable
fun JournalSheet(
    initial: SessionJournal,
    onSave: (SessionJournal) -> Unit,
    onDismiss: () -> Unit,
    hapticEnabled: Boolean
) {
    val data = LocalJournalData.current()
    val colors = rememberRedesignColors()
    var journal by rememberSaveable(stateSaver = SessionJournalSaver) { mutableStateOf(initial) }
    RedesignSheet(
        colors, onDismiss, spacing = 16.dp,
        header = { SheetTitle(stringResource(Res.string.journal_row_title), colors) },
        footer = {
            SheetButton(stringResource(Res.string.save), colors, Modifier.weight(1f), Icons.Rounded.Check, main = true) { onSave(journal.cleaned()) }
        }
    ) {
        JournalEditor(
            journal = journal, onJournalChange = { journal = it }, tags = data.tags, ratingEnabled = data.ratingEnabled,
            onCreateTag = data::createTag, hapticEnabled = hapticEnabled
        )
    }
}
