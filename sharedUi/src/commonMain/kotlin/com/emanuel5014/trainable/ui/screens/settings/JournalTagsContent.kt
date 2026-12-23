package com.emanuel5014.trainable.ui.screens.settings


import com.emanuel5014.trainable.ui.components.journal.tagColor
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CallMerge
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import com.emanuel5014.trainable.ui.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.emanuel5014.trainable.data.local.relation.TagWithUsage
import com.emanuel5014.trainable.data.repository.RenameResult
import com.emanuel5014.trainable.domain.journal.TagName
import com.emanuel5014.trainable.domain.journal.TagPalette
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.cancel
import com.emanuel5014.trainable.sharedui.resources.custom_color
import com.emanuel5014.trainable.sharedui.resources.delete
import com.emanuel5014.trainable.sharedui.resources.journal_manage_tags
import com.emanuel5014.trainable.sharedui.resources.journal_merge_action
import com.emanuel5014.trainable.sharedui.resources.journal_new_tag
import com.emanuel5014.trainable.sharedui.resources.journal_tag_color
import com.emanuel5014.trainable.sharedui.resources.journal_tag_delete_message
import com.emanuel5014.trainable.sharedui.resources.journal_tag_delete_title
import com.emanuel5014.trainable.sharedui.resources.journal_tag_exists
import com.emanuel5014.trainable.sharedui.resources.journal_tag_merge
import com.emanuel5014.trainable.sharedui.resources.journal_tag_merge_message
import com.emanuel5014.trainable.sharedui.resources.journal_tag_merge_title
import com.emanuel5014.trainable.sharedui.resources.journal_tag_name
import com.emanuel5014.trainable.sharedui.resources.journal_tag_rename
import com.emanuel5014.trainable.sharedui.resources.journal_tag_rename_title
import com.emanuel5014.trainable.sharedui.resources.journal_tag_uses
import com.emanuel5014.trainable.sharedui.resources.journal_tags
import com.emanuel5014.trainable.sharedui.resources.journal_tags_empty
import com.emanuel5014.trainable.sharedui.resources.save
import com.emanuel5014.trainable.ui.components.journal.TagColorPickerDialog
import com.emanuel5014.trainable.ui.redesign.DialogButtons
import com.emanuel5014.trainable.ui.redesign.FieldLabel
import com.emanuel5014.trainable.ui.redesign.PageEmpty
import com.emanuel5014.trainable.ui.redesign.RedesignConfirm
import com.emanuel5014.trainable.ui.redesign.RedesignDialog
import com.emanuel5014.trainable.ui.redesign.RedesignField
import com.emanuel5014.trainable.ui.redesign.RedesignMenuAction
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.inkOn
import com.emanuel5014.trainable.ui.redesign.pressShrink
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.redesign.rememberRedesignPress
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** What the screen is asking about right now; at most one window is open. */
private sealed interface TagDialog {
    data object Create : TagDialog
    data class Rename(val tag: TagWithUsage, val invalid: Boolean = false) : TagDialog
    data class RenameConflict(val tag: TagWithUsage, val existingId: Int, val existingName: String) : TagDialog
    data class Color(val tag: TagWithUsage) : TagDialog
    data class CustomColor(val tag: TagWithUsage) : TagDialog
    data class PickMergeTarget(val tag: TagWithUsage) : TagDialog
    data class ConfirmMerge(val from: TagWithUsage, val into: TagWithUsage) : TagDialog
    data class Delete(val tag: TagWithUsage) : TagDialog
}

/**
 * Settings › Workout › Journal › Manage tags: every tag with how many workouts use it, and what can be done to it:
 * rename (a name that is already another tag's offers to merge), recolour, merge into another tag, delete.
 */
@Composable
fun JournalTagsContent(onNavigateBack: () -> Unit, state: JournalTagsState) {
    val tags by state.tags.collectAsState()
    var dialog by remember { mutableStateOf<TagDialog?>(null) }
    val newTag = @Composable {
        SheetButton(stringResource(Res.string.journal_new_tag), settingsColors(), icon = Icons.Rounded.Add, main = true) { dialog = TagDialog.Create }
    }
    SettingsPage(stringResource(Res.string.journal_manage_tags), onNavigateBack, floating = if (tags.isEmpty()) null else newTag) {
        if (tags.isEmpty()) PageEmpty(
            Icons.Rounded.Sell, stringResource(Res.string.journal_tags), stringResource(Res.string.journal_tags_empty), settingsColors(),
            Modifier.padding(top = 80.dp), action = newTag
        ) else SettingsCard {
            tags.forEach { tag -> key(tag.id) { TagRow(tag) { dialog = it } } }
        }
    }
    dialog?.let { TagDialogs(it, tags, state) { next -> dialog = next } }
}

@Composable
private fun TagRow(tag: TagWithUsage, ask: (TagDialog) -> Unit) {
    val color = tagColor(tag.colorIndex, tag.customColor)
    SettingsRow(
        tag.name, mark = { RowIcon(rememberVectorPainter(Icons.Rounded.Sell), body = color, ink = inkOn(color)) },
        description = pluralStringResource(Res.plurals.journal_tag_uses, tag.uses, tag.uses),
        trailing = {
            RowMenu(
                tag.name,
                listOf(
                    RedesignMenuAction(stringResource(Res.string.journal_tag_rename), Icons.Rounded.Edit) { ask(TagDialog.Rename(tag)) },
                    RedesignMenuAction(stringResource(Res.string.journal_tag_color), Icons.Rounded.Palette) { ask(TagDialog.Color(tag)) },
                    RedesignMenuAction(stringResource(Res.string.journal_tag_merge), Icons.Rounded.CallMerge) { ask(TagDialog.PickMergeTarget(tag)) },
                    RedesignMenuAction(stringResource(Res.string.delete), Icons.Rounded.Delete, danger = true) { ask(TagDialog.Delete(tag)) }
                )
            )
        }
    )
}

@Composable
private fun TagDialogs(open: TagDialog, tags: List<TagWithUsage>, state: JournalTagsState, show: (TagDialog?) -> Unit) {
    val colors = rememberRedesignColors()
    val scope = rememberCoroutineScope()
    val dismiss = { show(null) }
    when (open) {
        TagDialog.Create -> NameDialog(stringResource(Res.string.journal_new_tag), "", invalid = false, dismiss) { name ->
            state.create(name)
            dismiss()
        }
        is TagDialog.Rename -> NameDialog(stringResource(Res.string.journal_tag_rename_title), open.tag.name, open.invalid, dismiss) { name ->
            scope.launch {
                show(
                    when (val result = state.rename(open.tag.id, name)) {
                        RenameResult.Renamed -> null
                        RenameResult.Invalid -> open.copy(invalid = true)
                        is RenameResult.Conflict -> TagDialog.RenameConflict(open.tag, result.existing.id, result.existing.name)
                    }
                )
            }
        }
        is TagDialog.RenameConflict -> RedesignConfirm(
            stringResource(Res.string.journal_tag_merge_title), stringResource(Res.string.journal_tag_exists, open.existingName),
            stringResource(Res.string.journal_merge_action), colors, dismiss
        ) {
            state.merge(open.tag.id, open.existingId)
            dismiss()
        }
        is TagDialog.Color -> ColorDialog(open.tag, dismiss, onCustom = { show(TagDialog.CustomColor(open.tag)) }) { slot ->
            state.setColor(open.tag.id, slot)
            dismiss()
        }
        is TagDialog.CustomColor -> TagColorPickerDialog(tagColor(open.tag.colorIndex, open.tag.customColor), dismiss) { argb ->
            state.setCustomColor(open.tag.id, argb)
            dismiss()
        }
        is TagDialog.PickMergeTarget -> RedesignDialog(
            stringResource(Res.string.journal_tag_merge), colors, dismiss,
            body = {
                SettingsSheetRows(inset = RowTextInset) {
                    tags.filter { it.id != open.tag.id }.forEach { target ->
                        val color = tagColor(target.colorIndex, target.customColor)
                        SettingsRow(
                            target.name, mark = { RowIcon(rememberVectorPainter(Icons.Rounded.Sell), body = color, ink = inkOn(color)) },
                            onClick = { show(TagDialog.ConfirmMerge(open.tag, target)) }
                        )
                    }
                }
            }
        ) { SheetButton(stringResource(Res.string.cancel), colors, Modifier.fillMaxWidth(), onClick = dismiss) }
        is TagDialog.ConfirmMerge -> RedesignConfirm(
            stringResource(Res.string.journal_tag_merge_title), stringResource(Res.string.journal_tag_merge_message, open.from.name, open.into.name),
            stringResource(Res.string.journal_merge_action), colors, dismiss
        ) {
            state.merge(open.from.id, open.into.id)
            dismiss()
        }
        is TagDialog.Delete -> RedesignConfirm(
            stringResource(Res.string.journal_tag_delete_title), stringResource(Res.string.journal_tag_delete_message, open.tag.uses),
            stringResource(Res.string.delete), colors, dismiss, danger = true
        ) {
            state.delete(open.tag.id)
            dismiss()
        }
    }
}

/** The colours of the palette, then the tag's own one when it has it, or the way to pick one. */
@Composable
private fun ColorDialog(tag: TagWithUsage, onDismiss: () -> Unit, onCustom: () -> Unit, onPick: (slot: Int) -> Unit) {
    val colors = rememberRedesignColors()
    RedesignDialog(
        stringResource(Res.string.journal_tag_color), colors, onDismiss,
        body = {
            // Rows of four: seven swatches in one row do not fit in a window on a narrow screen
            FlowRow(
                Modifier.align(Alignment.CenterHorizontally).selectableGroup(), maxItemsInEachRow = 4, horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                for (slot in 0 until TagPalette.SIZE) {
                    val color = tagColor(slot)
                    Swatch(SolidColor(color), inkOn(color), selected = tag.customColor == null && slot == tag.colorIndex) { onPick(slot) }
                }
                val custom = tag.customColor?.let(::Color)
                Swatch(
                    custom?.let(::SolidColor) ?: Rainbow, custom?.let(::inkOn) ?: Color.White, selected = custom != null,
                    label = stringResource(Res.string.custom_color), icon = Icons.Rounded.Palette, onClick = onCustom
                )
            }
        }
    ) { SheetButton(stringResource(Res.string.cancel), colors, Modifier.fillMaxWidth(), onClick = onDismiss) }
}

private val Rainbow =
    Brush.sweepGradient(listOf(Color(0xFFFF4D4D), Color(0xFFFFC233), Color(0xFF5BD66B), Color(0xFF33B5FF), Color(0xFFB35CFF), Color(0xFFFF4D4D)))

@Composable
private fun Swatch(fill: Brush, ink: Color, selected: Boolean, label: String? = null, icon: ImageVector? = null, onClick: () -> Unit) {
    val press = rememberRedesignPress()
    Box(
        Modifier.size(44.dp).pressShrink(press).background(fill, CircleShape)
            .selectable(selected, press.interaction, null, role = Role.RadioButton, onClick = onClick)
            .then(if (label == null) Modifier else Modifier.semantics { contentDescription = label }),
        contentAlignment = Alignment.Center
    ) { (if (selected) Icons.Rounded.Check else icon)?.let { Icon(it, contentDescription = null, tint = ink, modifier = Modifier.size(22.dp)) } }
}

/** A name to type: for a new tag or a rename. [invalid] marks a name that is empty once cleaned. */
@Composable
private fun NameDialog(title: String, initial: String, invalid: Boolean, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    val colors = rememberRedesignColors()
    var name by remember { mutableStateOf(initial) }
    val label = stringResource(Res.string.journal_tag_name)
    RedesignDialog(title, colors, onDismiss, body = {
        FieldLabel(label, colors, Modifier.padding(bottom = 6.dp))
        RedesignField(
            name, { name = it.replace("|", "").take(TagName.MAX_LENGTH) }, label, colors,
            Modifier.then(if (invalid) Modifier.border(1.5.dp, MaterialTheme.colorScheme.error, CircleShape) else Modifier)
        )
    }) {
        DialogButtons(stringResource(Res.string.save), colors, onDismiss = onDismiss, enabled = name.isNotBlank(), onConfirm = { onConfirm(name) })
    }
}
