package com.emanuel5014.trainable.ui.redesign

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.done
import com.emanuel5014.trainable.sharedui.resources.set_note_placeholder
import org.jetbrains.compose.resources.stringResource

private val NoteShape = RoundedCornerShape(14.dp)

/** Where a note is written, the same in both styles: a soft body to write on, without a line around it until it is in use. */
@Composable
fun NoteField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    colors: RedesignColors,
    modifier: Modifier = Modifier,
    placeholder: String = label,
    /** Without a title over it, the label goes up inside the field. */
    labelInside: Boolean = false,
    minLines: Int = 2
) = RedesignField(
    value, onValueChange, label, colors, modifier, placeholder = placeholder, labelInside = labelInside, singleLine = false, minLines = minLines,
    soft = true, keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
)

/** A note as it is read, under what it is about. [hint]: not written here, only offered (the one of last time). */
@Composable
fun NoteText(text: String, colors: RedesignColors, modifier: Modifier = Modifier, hint: Boolean = false, maxLines: Int = Int.MAX_VALUE) = Text(
    text, fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium, color = if (hint) colors.onVariant else colors.on,
    maxLines = maxLines, overflow = TextOverflow.Ellipsis,
    modifier = modifier
        .then(if (hint) Modifier.border(1.dp, colors.track, NoteShape) else Modifier.background(colors.track, NoteShape))
        .padding(horizontal = 11.dp, vertical = 7.dp)
)

/**
 * The note of a set: its icon, marked with [origin], opens into this window in the middle of the screen, which closes
 * back into it. What is typed is kept as it is typed, however the window is closed.
 */
@Composable
fun NoteWindow(
    origin: PillOrigin,
    note: String,
    onNote: (String) -> Unit,
    title: String,
    /** What the note is about. */
    subtitle: String,
    colors: RedesignColors,
    /** The note of last time: a tap copies it while this one is empty. */
    previous: String? = null,
    face: @Composable () -> Unit
) = PillWindow(origin, colors, radius = 18.dp, title = title, place = PillWindowPlace.Center, face = { Box(contentAlignment = Alignment.Center) { face() } }) { window ->
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(40.dp).background(colors.pick, CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.AutoMirrored.Rounded.Notes, contentDescription = null, tint = colors.onPick, modifier = Modifier.size(20.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(title, fontSize = 18.sp, lineHeight = 23.sp, fontWeight = FontWeight.Bold, color = colors.on, modifier = Modifier.semantics { heading() })
                Text(
                    subtitle, fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium, color = colors.onVariant, maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        NoteField(note, onNote, title, colors, Modifier.focusRequester(focus), placeholder = stringResource(Res.string.set_note_placeholder), minLines = 3)
        if (note.isBlank() && !previous.isNullOrBlank()) NoteText(
            previous, colors, Modifier.redesignPress(role = Role.Button) { onNote(previous) }, hint = true, maxLines = 3
        )
        SheetButton(stringResource(Res.string.done), colors, Modifier.fillMaxWidth(), Icons.Rounded.Check, main = true, height = 52.dp) { window.close() }
    }
}
