package com.emanuel5014.trainable.ui.components.journal

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.local.relation.TagWithUsage
import com.emanuel5014.trainable.domain.journal.SessionJournal
import com.emanuel5014.trainable.domain.journal.TagName
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.cancel
import com.emanuel5014.trainable.sharedui.resources.journal_add_note
import com.emanuel5014.trainable.sharedui.resources.journal_new_tag
import com.emanuel5014.trainable.sharedui.resources.journal_note
import com.emanuel5014.trainable.sharedui.resources.journal_tag_name
import com.emanuel5014.trainable.sharedui.resources.journal_tags
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignField
import com.emanuel5014.trainable.ui.redesign.SheetLabel
import com.emanuel5014.trainable.ui.redesign.redesignButton
import com.emanuel5014.trainable.ui.redesign.redesignPress
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import kotlinx.coroutines.flow.merge
import org.jetbrains.compose.resources.stringResource

/** Keeps a journal being edited across rotation and process death. */
@Suppress("UNCHECKED_CAST")
val SessionJournalSaver = listSaver<SessionJournal, Any>(
    save = { listOf(it.rating ?: 0, it.note.orEmpty(), it.tagIds.toList()) },
    restore = {
        SessionJournal(
            rating = (it[0] as Int).takeIf { rating -> rating > 0 },
            note = (it[1] as String).ifEmpty { null },
            tagIds = (it[2] as List<Int>).toSet()
        )
    }
)

/**
 * The journal of a workout: stars, tags, note. It holds no state of its own beyond what is being typed: every change
 * goes out through [onJournalChange], so the finish sheet and the later edit sheet share it.
 * [onCreateTag] makes (or finds) a tag from the typed name and calls back with its id, which is then selected.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JournalEditor(
    journal: SessionJournal,
    onJournalChange: (SessionJournal) -> Unit,
    tags: List<TagWithUsage>,
    ratingEnabled: Boolean,
    onCreateTag: (name: String, onCreated: (Int) -> Unit) -> Unit,
    hapticEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    // A tag is created asynchronously: by the time it comes back the journal may have changed again
    val currentJournal by rememberUpdatedState(journal)
    val currentOnChange by rememberUpdatedState(onJournalChange)

    val colors = rememberRedesignColors()
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        if (ratingEnabled) RatingStars(
            rating = journal.rating, onRatingChange = { onJournalChange(journal.copy(rating = it)) },
            modifier = Modifier.align(Alignment.CenterHorizontally), hapticEnabled = hapticEnabled
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SheetLabel(stringResource(Res.string.journal_tags), colors)
            FlowRow(
                modifier = Modifier.fillMaxWidth().animateContentSize(spring(stiffness = Spring.StiffnessMediumLow)),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tags.forEach { tag ->
                    TagChip(name = tag.name, colorIndex = tag.colorIndex, customColor = tag.customColor, selected = tag.id in journal.tagIds) {
                        val ids = journal.tagIds
                        onJournalChange(journal.copy(tagIds = if (tag.id in ids) ids - tag.id else ids + tag.id))
                    }
                }
                NewTagChip(colors) { name -> onCreateTag(name) { id -> currentOnChange(currentJournal.copy(tagIds = currentJournal.tagIds + id)) } }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SheetLabel(stringResource(Res.string.journal_note), colors)
            RedesignField(
                journal.note.orEmpty(), { onJournalChange(journal.copy(note = it.take(SessionJournal.MAX_NOTE))) },
                stringResource(Res.string.journal_note), colors, placeholder = stringResource(Res.string.journal_add_note), singleLine = false, minLines = 2,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
            )
        }
    }
}

/** "+ New tag": a chip that turns into a one-line field; Done (or leaving it empty) puts it away again. */
@Composable
private fun NewTagChip(colors: RedesignColors, onCreate: (String) -> Unit) {
    var adding by rememberSaveable { mutableStateOf(false) }
    if (!adding) {
        Row(
            Modifier
                .redesignButton(CircleShape, Color.Transparent) { adding = true }
                .border(1.dp, colors.onVariant.copy(alpha = 0.5f), CircleShape)
                .height(TagChipHeight)
                .padding(start = 12.dp, end = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, tint = colors.onVariant, modifier = Modifier.size(18.dp))
            Text(stringResource(Res.string.journal_new_tag), fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, color = colors.onVariant)
        }
        return
    }

    var text by rememberSaveable { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    fun finish() {
        if (text.isNotBlank()) onCreate(text)
        text = ""
        adding = false
    }
    val style = LocalTextStyle.current.merge(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, color = colors.on)
    Row(
        Modifier.height(TagChipHeight).background(colors.track, CircleShape).padding(start = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BasicTextField(
            value = text,
            onValueChange = { text = it.replace("|", "").take(TagName.MAX_LENGTH) },
            singleLine = true,
            textStyle = style,
            cursorBrush = SolidColor(colors.accent),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { finish() }),
            modifier = Modifier.widthIn(min = 110.dp, max = 220.dp).focusRequester(focus)
        ) { field ->
            Box(contentAlignment = Alignment.CenterStart) {
                if (text.isEmpty()) Text(stringResource(Res.string.journal_tag_name), style = style, color = colors.onVariant)
                field()
            }
        }
        Box(Modifier.size(TagChipHeight).redesignPress(role = Role.Button) { text = ""; adding = false }, contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.cancel), tint = colors.on, modifier = Modifier.size(18.dp))
        }
    }
}
