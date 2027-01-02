package com.emanuel5014.trainable.ui.screens.exercises

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.local.entity.CustomCategoryEntity
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.add_category
import com.emanuel5014.trainable.sharedui.resources.add_category_title
import com.emanuel5014.trainable.sharedui.resources.category_already_exists
import com.emanuel5014.trainable.sharedui.resources.category_name
import com.emanuel5014.trainable.sharedui.resources.category_name_empty
import com.emanuel5014.trainable.sharedui.resources.custom_categories
import com.emanuel5014.trainable.sharedui.resources.custom_categories_desc
import com.emanuel5014.trainable.sharedui.resources.delete
import com.emanuel5014.trainable.sharedui.resources.delete_category_message
import com.emanuel5014.trainable.sharedui.resources.delete_category_title
import com.emanuel5014.trainable.sharedui.resources.edit_category_title
import com.emanuel5014.trainable.sharedui.resources.save
import com.emanuel5014.trainable.ui.components.LocalShowMessage
import com.emanuel5014.trainable.ui.redesign.DialogButtons
import com.emanuel5014.trainable.ui.redesign.FieldLabel
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignConfirm
import com.emanuel5014.trainable.ui.redesign.RedesignDialog
import com.emanuel5014.trainable.ui.redesign.RedesignField
import com.emanuel5014.trainable.ui.redesign.RedesignSheet
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.SheetRoundButton
import com.emanuel5014.trainable.ui.redesign.SheetRowSeparator
import com.emanuel5014.trainable.ui.redesign.SheetRows
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.stringResource

/**
 * The custom categories: add, rename, delete. A blank or an already used name is refused with a message; the labels of
 * the exercises that use a category are not touched by a rename or a delete.
 */
@Composable
fun CategoriesSheet(
    categories: List<CustomCategoryEntity>,
    onAdd: (String) -> Unit,
    onEdit: (CustomCategoryEntity) -> Unit,
    onDelete: (CustomCategoryEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = rememberRedesignColors()
    var showAdd by remember { mutableStateOf(false) }
    var toEdit by remember { mutableStateOf<CustomCategoryEntity?>(null) }
    var toDelete by remember { mutableStateOf<CustomCategoryEntity?>(null) }
    val existingNames = categories.map { it.name }

    RedesignSheet(stringResource(Res.string.custom_categories), colors, onDismiss) {
        Text(
            stringResource(Res.string.custom_categories_desc), fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium, color = colors.onVariant,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        if (categories.isNotEmpty()) SheetRows(colors) {
            categories.forEachIndexed { index, category ->
                key(category.id) {
                    if (index > 0) SheetRowSeparator(colors, inset = 0.dp)
                    CategoryRow(category.name, onEdit = { toEdit = category }, onDelete = { toDelete = category })
                }
            }
        }
        SheetButton(stringResource(Res.string.add_category), colors, Modifier.fillMaxWidth(), icon = Icons.Rounded.Add, height = 48.dp) { showAdd = true }
    }

    if (showAdd) CategoryNameDialog(stringResource(Res.string.add_category_title), "", existingNames, onDismiss = { showAdd = false }) {
        onAdd(it)
        showAdd = false
    }

    toEdit?.let { category ->
        // Keeping its own name is fine
        CategoryNameDialog(stringResource(Res.string.edit_category_title), category.name, existingNames - category.name, onDismiss = { toEdit = null }) {
            onEdit(category.copy(name = it))
            toEdit = null
        }
    }

    toDelete?.let { category ->
        RedesignConfirm(
            stringResource(Res.string.delete_category_title), stringResource(Res.string.delete_category_message, category.name),
            stringResource(Res.string.delete), colors, onDismiss = { toDelete = null }, danger = true
        ) {
            onDelete(category)
            toDelete = null
        }
    }
}

/**
 * One category: the name and the edit and delete buttons. Beside the name when it keeps enough room, below it (buttons
 * on the right) on a small screen or with a large font, where the two buttons would squeeze it to a few letters a line.
 */
@Composable
fun CategoryRow(name: String, onEdit: () -> Unit, onDelete: () -> Unit, modifier: Modifier = Modifier) {
    val colors = rememberRedesignColors()
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val stacked = maxWidth - CategoryButtonsWidth - CategoryRowInsets < CategoryNameMinWidth
        val label = @Composable { room: Modifier ->
            Text(
                name, fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.SemiBold, color = colors.on, maxLines = 4, overflow = TextOverflow.Ellipsis,
                modifier = room
            )
        }
        val buttons = @Composable {
            SheetRoundButton(Icons.Rounded.Edit, stringResource(Res.string.edit_category_title), colors, size = Redesign.TopControl, onClick = onEdit)
            SheetRoundButton(Icons.Rounded.Delete, stringResource(Res.string.delete), colors, danger = true, size = Redesign.TopControl, onClick = onDelete)
        }
        if (stacked) Column(Modifier.fillMaxWidth().padding(start = 18.dp, end = 6.dp, top = 14.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            label(Modifier.padding(end = 12.dp))
            Row(Modifier.align(Alignment.End), horizontalArrangement = Arrangement.spacedBy(8.dp)) { buttons() }
        } else Row(
            Modifier.fillMaxWidth().padding(start = 18.dp, end = 6.dp, top = 12.dp, bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            label(Modifier.weight(1f))
            buttons()
        }
    }
}

private val CategoryButtonsWidth = 96.dp
private val CategoryRowInsets = 32.dp
private val CategoryNameMinWidth = 140.dp

/** Asks for a category name; a blank or already used one is refused with a message. */
@Composable
private fun CategoryNameDialog(title: String, initialName: String, takenNames: List<String>, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    val colors = rememberRedesignColors()
    var name by remember { mutableStateOf(initialName) }
    val showMessage = LocalShowMessage.current
    val alreadyExists = stringResource(Res.string.category_already_exists)
    val nameEmpty = stringResource(Res.string.category_name_empty)
    val label = stringResource(Res.string.category_name)
    RedesignDialog(title, colors, onDismiss, body = {
        FieldLabel(label, colors, Modifier.padding(bottom = 6.dp))
        RedesignField(name, { name = it }, label, colors)
    }) {
        DialogButtons(stringResource(Res.string.save), colors, onDismiss = onDismiss, onConfirm = {
            val trimmed = name.trim()
            when {
                trimmed.isEmpty() -> showMessage(nameEmpty)
                trimmed in takenNames -> showMessage(alreadyExists)
                else -> onConfirm(trimmed)
            }
        })
    }
}
