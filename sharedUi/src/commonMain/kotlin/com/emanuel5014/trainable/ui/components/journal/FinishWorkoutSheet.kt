package com.emanuel5014.trainable.ui.components.journal

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.domain.journal.SessionJournal
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.cancel
import com.emanuel5014.trainable.sharedui.resources.finish_confirm
import com.emanuel5014.trainable.ui.redesign.RedesignSheet
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.SheetTitle
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import org.jetbrains.compose.resources.stringResource

/**
 * Finishing a workout with the journal on: the question of the plain dialog and, under it, "How did it go?" with
 * stars, tags and a note. Everything in it is optional: the button is always enabled and finishing with nothing touched
 * is one tap, as it always was. What is typed lives in the caller ([journal], [onJournalChange]) so cancelling keeps it.
 */
@Composable
fun FinishWorkoutSheet(
    title: String,
    message: String,
    journal: SessionJournal,
    onJournalChange: (SessionJournal) -> Unit,
    hapticEnabled: Boolean,
    onFinish: () -> Unit,
    onCancel: () -> Unit
) {
    val colors = rememberRedesignColors()
    val data = LocalJournalData.current()
    RedesignSheet(
        colors, onCancel,
        header = { SheetTitle(title, colors) },
        footer = { close ->
            SheetButton(stringResource(Res.string.cancel), colors, Modifier.weight(1f), onClick = close)
            SheetButton(stringResource(Res.string.finish_confirm), colors, Modifier.weight(1f), Icons.Rounded.Check, main = true, danger = true, onClick = onFinish)
        }
    ) {
        Text(
            message, fontSize = 15.sp, lineHeight = 21.sp, fontWeight = FontWeight.Medium, color = colors.onVariant,
            modifier = Modifier.padding(horizontal = 6.dp)
        )
        JournalEditor(
            journal = journal, onJournalChange = onJournalChange, tags = data.tags, ratingEnabled = data.ratingEnabled, onCreateTag = data::createTag,
            hapticEnabled = hapticEnabled
        )
    }
}
