package com.emanuel5014.trainable.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.domain.exercise.SetupNote
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.exercise_setup_add_cd
import com.emanuel5014.trainable.sharedui.resources.exercise_setup_clear
import com.emanuel5014.trainable.sharedui.resources.exercise_setup_edit_cd
import com.emanuel5014.trainable.sharedui.resources.exercise_setup_field
import com.emanuel5014.trainable.sharedui.resources.exercise_setup_hint
import com.emanuel5014.trainable.sharedui.resources.exercise_setup_preview
import com.emanuel5014.trainable.sharedui.resources.exercise_setup_subtitle
import com.emanuel5014.trainable.sharedui.resources.exercise_setup_title
import com.emanuel5014.trainable.sharedui.resources.save
import com.emanuel5014.trainable.ui.redesign.RedesignField
import com.emanuel5014.trainable.ui.redesign.RedesignSheet
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.SheetLabel
import com.emanuel5014.trainable.ui.redesign.SheetTitle
import com.emanuel5014.trainable.ui.redesign.TraitPill
import com.emanuel5014.trainable.ui.redesign.redesignPress
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.screens.workout.AddPill
import org.jetbrains.compose.resources.stringResource

/*
 * The machine setup of an exercise (issue #67): how the lifter sets the seat, the backrest or the pins, typed once and
 * shown above the sets in every workout with the exercise.
 */

/** The setup as pills beside the tune icon; tapping it edits the setup (no [onClick]: a preview that does nothing). */
@Composable
fun ExerciseSetupCard(note: String, onClick: (() -> Unit)?, modifier: Modifier = Modifier) {
    val colors = rememberRedesignColors()
    val chips = SetupNote.chips(note)
    val description = stringResource(Res.string.exercise_setup_edit_cd, chips.joinToString(", "))
    Row(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { contentDescription = description }
            .then(if (onClick != null) Modifier.redesignPress(role = Role.Button, onClick = onClick) else Modifier),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(Modifier.size(32.dp).background(colors.tile, CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Tune, contentDescription = null, tint = colors.onTile, modifier = Modifier.size(18.dp))
        }
        FlowRow(
            modifier = Modifier.weight(1f).clearAndSetSemantics {},
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) { chips.forEach { TraitPill(it, colors, body = colors.cardHigh) } }
    }
}

/** The "+ Setup" pill of an exercise that has none yet. */
@Composable
fun ExerciseSetupAddChip(onClick: () -> Unit, modifier: Modifier = Modifier) = AddPill(
    stringResource(Res.string.exercise_setup_title), stringResource(Res.string.exercise_setup_add_cd), rememberRedesignColors(), modifier, onClick
)

/** The setup on one line, under the name of the collapsed workout header. */
@Composable
fun ExerciseSetupLine(note: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = rememberRedesignColors()
    val description = stringResource(Res.string.exercise_setup_edit_cd, SetupNote.chips(note).joinToString(", "))
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(36.dp)
            .redesignPress(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(Icons.Rounded.Tune, contentDescription = null, tint = colors.onVariant, modifier = Modifier.size(18.dp))
        Text(
            SetupNote.oneLine(note), fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Bold, color = colors.on, maxLines = 1,
            overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).clearAndSetSemantics {}
        )
    }
}

/**
 * Edits the setup of [exerciseName]: a text field with a live preview of the chips. Saving hands back what was typed
 * (the repository cleans it), Remove hands back null; dismissing discards the edit.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExerciseSetupSheet(
    exerciseName: String,
    initial: String?,
    onSave: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = rememberRedesignColors()
    var text by rememberSaveable { mutableStateOf(initial.orEmpty()) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    RedesignSheet(
        colors, onDismiss,
        header = { SheetTitle(stringResource(Res.string.exercise_setup_title), colors) },
        footer = { close ->
            if (!initial.isNullOrBlank()) SheetButton(
                stringResource(Res.string.exercise_setup_clear), colors, danger = true, height = 56.dp
            ) { onSave(null); close() }
            SheetButton(stringResource(Res.string.save), colors, Modifier.weight(1f), icon = Icons.Rounded.Check, main = true, height = 56.dp) { onSave(text); close() }
        }
    ) {
        Text(
            stringResource(Res.string.exercise_setup_subtitle, exerciseName), fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium,
            color = colors.onVariant, modifier = Modifier.padding(horizontal = 8.dp)
        )
        RedesignField(
            text, { text = it.take(SetupNote.MAX_LENGTH) }, stringResource(Res.string.exercise_setup_field), colors, Modifier.focusRequester(focus),
            labelInside = true, singleLine = false, minLines = 3, keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
        )
        Text(
            stringResource(Res.string.exercise_setup_hint), fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium, color = colors.onVariant,
            modifier = Modifier.padding(horizontal = 8.dp)
        )
        val chips = SetupNote.chips(text)
        if (chips.isNotEmpty()) {
            SheetLabel(stringResource(Res.string.exercise_setup_preview), colors)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { chips.forEach { TraitPill(it, colors) } }
        }
    }
}
