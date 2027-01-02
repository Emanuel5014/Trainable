package com.emanuel5014.trainable.ui.screens.routines

import androidx.compose.foundation.BorderStroke
import com.emanuel5014.trainable.ui.redesign.redesignButton
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.local.entity.RoutineGroupEntity
import com.emanuel5014.trainable.domain.journal.TagContrast
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.cancel
import com.emanuel5014.trainable.sharedui.resources.custom_color
import com.emanuel5014.trainable.sharedui.resources.routine_group_archive
import com.emanuel5014.trainable.sharedui.resources.routine_group_archive_hint
import com.emanuel5014.trainable.sharedui.resources.routine_group_archived
import com.emanuel5014.trainable.sharedui.resources.routine_group_change_color
import com.emanuel5014.trainable.sharedui.resources.routine_group_collapse
import com.emanuel5014.trainable.sharedui.resources.routine_group_color
import com.emanuel5014.trainable.sharedui.resources.routine_group_color_hint
import com.emanuel5014.trainable.sharedui.resources.routine_group_create
import com.emanuel5014.trainable.sharedui.resources.routine_group_dissolve
import com.emanuel5014.trainable.sharedui.resources.routine_group_dissolve_hint
import com.emanuel5014.trainable.sharedui.resources.routine_group_expand
import com.emanuel5014.trainable.sharedui.resources.routine_group_move_down
import com.emanuel5014.trainable.sharedui.resources.routine_group_move_to
import com.emanuel5014.trainable.sharedui.resources.routine_group_move_up
import com.emanuel5014.trainable.sharedui.resources.routine_group_name
import com.emanuel5014.trainable.sharedui.resources.routine_group_new
import com.emanuel5014.trainable.sharedui.resources.routine_group_none
import com.emanuel5014.trainable.sharedui.resources.routine_group_options
import com.emanuel5014.trainable.sharedui.resources.routine_group_rename
import com.emanuel5014.trainable.sharedui.resources.routine_group_restore
import com.emanuel5014.trainable.sharedui.resources.routine_group_restore_hint
import com.emanuel5014.trainable.sharedui.resources.routine_group_routines
import com.emanuel5014.trainable.sharedui.resources.save
import com.emanuel5014.trainable.ui.components.journal.TagColorPickerDialog
import com.emanuel5014.trainable.ui.redesign.DialogButtons
import com.emanuel5014.trainable.ui.redesign.FieldLabel
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignCard
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignDialog
import com.emanuel5014.trainable.ui.redesign.RedesignField
import com.emanuel5014.trainable.ui.redesign.RedesignSheet
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.SheetRow
import com.emanuel5014.trainable.ui.redesign.SheetRowSeparator
import com.emanuel5014.trainable.ui.redesign.SheetRows
import com.emanuel5014.trainable.ui.redesign.SheetTitle
import com.emanuel5014.trainable.ui.redesign.redesignPress
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private val DarkInk = Color(0xFF1A1A1A)

/** Cover colour and its content colour for a group: its own colour when it has one, else its theme role. */
@Composable
internal fun routineGroupColors(group: RoutineGroupEntity): Pair<Color, Color> =
    routineGroupColors(group.colorRole, group.customColor)

@Composable
internal fun routineGroupColors(colorRole: Int, customColor: Int?): Pair<Color, Color> {
    if (customColor != null) {
        val ink = if (TagContrast.ratio(Color.White.toArgb(), customColor) >= TagContrast.ratio(DarkInk.toArgb(), customColor)) {
            Color.White
        } else DarkInk
        return Color(customColor) to ink
    }
    return rememberRedesignColors().cover(colorRole)
}

/** Covers of the routines in no group while other routines are grouped: quiet, so the groups' colours stand out. */
internal fun RedesignColors.quietCover(): Pair<Color, Color> =
    track.compositeOver(if (dark) cardHigh.copy(alpha = 1f) else cardMid.copy(alpha = 1f)) to onVariant

/** The small square (or the empty outline for "no group") that stands for a group next to its name. */
@Composable
internal fun GroupSwatch(color: Color?, size: Int = 14) {
    val shape = RoundedCornerShape((size * 0.36f).dp)
    val outline = rememberRedesignColors().onVariant
    Box(
        Modifier
            .size(size.dp)
            .then(if (color != null) Modifier.background(color, shape) else Modifier.border(2.dp, outline.copy(alpha = 0.6f), shape))
    )
}

/** Head of an open group in the list: its colour, name and a line under it; tapping folds it. */
@Composable
internal fun RoutineGroupHeader(
    title: String,
    subtitle: String,
    swatch: Color?,
    colors: RedesignColors,
    note: Color,
    onToggle: () -> Unit,
    onMenu: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .redesignPress(role = Role.Button, onClickLabel = stringResource(Res.string.routine_group_collapse), onClick = onToggle)
                .padding(start = 8.dp, top = 2.dp, bottom = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GroupSwatch(swatch)
            Column(Modifier.weight(1f)) {
                Text(
                    title, fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold,
                    color = if (swatch != null) colors.on else note, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    subtitle, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium, color = note,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (onMenu != null) GroupButton(Icons.Rounded.MoreVert, stringResource(Res.string.routine_group_options), colors, onMenu)
        GroupButton(Icons.Rounded.KeyboardArrowUp, stringResource(Res.string.routine_group_collapse), colors, onToggle)
    }
}

@Composable
private fun GroupButton(icon: ImageVector, description: String, colors: RedesignColors, onClick: () -> Unit) {
    Box(
        Modifier
            .size(Redesign.TopControl)
            .redesignButton(CircleShape, colors.cardHigh, frosted = true, onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Icon(icon, contentDescription = description, tint = colors.on, modifier = Modifier.size(22.dp)) }
}

/**
 * A folded group: one card with its covers stacked (up to three), the name, a line (period or count) and the names of
 * its routines. Tapping opens it; its ⋮ lives on the open group's head, so the text keeps the room.
 */
@Composable
internal fun RoutineGroupFoldedCard(
    title: String,
    subtitle: String,
    names: String,
    count: Int,
    cover: Pair<Color, Color>,
    named: Boolean,
    colors: RedesignColors,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier
) {
    val expandLabel = stringResource(Res.string.routine_group_expand)
    RedesignCard(
        colors.cardMid, modifier = modifier.fillMaxWidth().semantics { contentDescription = "$title, $expandLabel" },
        contentPadding = PaddingValues(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 8.dp),
        onClick = onExpand
    ) {
        Row(Modifier.heightIn(min = 72.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            val shown = count.coerceIn(1, 3)
            val shape = RoundedCornerShape(18.dp)
            Box(Modifier.width((52 + (shown - 1) * 16).dp).height(72.dp)) {
                for (i in shown - 1 downTo 0) Box(
                    modifier = Modifier
                        .offset(x = (i * 16).dp, y = (12 - i * 4).dp)
                        .size(width = 52.dp, height = 56.dp)
                        .alpha(1f - i * 0.18f)
                        .background(cover.first, shape)
                        .border(2.dp, colors.cardMid.copy(alpha = 1f), shape),
                    contentAlignment = Alignment.BottomStart
                ) {
                    // Only the front cover carries a number: the others peek out behind it
                    if (i == 0) Text(
                        "1", fontSize = 22.sp, lineHeight = 26.sp, fontWeight = FontWeight.ExtraBold, color = cover.second,
                        modifier = Modifier.padding(start = 10.dp, bottom = 4.dp)
                    )
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    title, fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold, color = if (named) colors.on else colors.onVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Text(
                    subtitle, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, color = colors.on,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Text(
                    names, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium, color = colors.onVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
            Box(Modifier.size(Redesign.TopControl).background(colors.track, CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = colors.on, modifier = Modifier.size(22.dp))
            }
        }
    }
}

private val Rainbow = listOf(
    Color(0xFFFF4D4D), Color(0xFFFFC233), Color(0xFF5BD66B), Color(0xFF33B5FF), Color(0xFFB35CFF), Color(0xFFFF4D4D)
)

/** The three theme colours and a free one; [onPick] gets the role and the free colour (null for a theme one). */
@Composable
internal fun GroupColorPicker(
    colorRole: Int,
    customColor: Int?,
    colors: RedesignColors,
    modifier: Modifier = Modifier,
    onPick: (colorRole: Int, customColor: Int?) -> Unit
) {
    var picking by remember { mutableStateOf(false) }
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        for (role in 0 until RoutineGroupColor.THEME_ROLES) {
            val (fill, ink) = routineGroupColors(role, null)
            val chosen = customColor == null && role == colorRole
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .redesignButton(CircleShape, fill, border = BorderStroke(1.dp, colors.separator), role = Role.RadioButton) { onPick(role, null) }
                    .semantics { selected = chosen },
                contentAlignment = Alignment.Center
            ) { if (chosen) Icon(Icons.Rounded.Check, contentDescription = null, tint = ink, modifier = Modifier.size(22.dp)) }
        }
        Box(Modifier.size(width = 1.dp, height = 28.dp).background(colors.separator))
        val customLabel = stringResource(Res.string.custom_color)
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .then(if (customColor != null) Modifier.background(Color(customColor)) else Modifier.background(Brush.sweepGradient(Rainbow)))
                .redesignPress(role = Role.Button) { picking = true }
                .semantics { contentDescription = customLabel },
            contentAlignment = Alignment.Center
        ) {
            if (customColor != null) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = routineGroupColors(0, customColor).second, modifier = Modifier.size(22.dp))
            } else {
                Icon(Icons.Rounded.Palette, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
            }
        }
    }
    if (picking) {
        TagColorPickerDialog(
            initialColor = routineGroupColors(colorRole, customColor).first,
            onDismiss = { picking = false },
            onApply = { argb ->
                picking = false
                onPick(colorRole, argb)
            }
        )
    }
}

@Composable
private fun ColorHint(colors: RedesignColors, modifier: Modifier = Modifier, align: TextAlign = TextAlign.Start) = Text(
    stringResource(Res.string.routine_group_color_hint), fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium,
    color = colors.onVariant, textAlign = align, modifier = modifier
)

/** A group the selected routines can move to, with what the sheet says about it. */
internal data class GroupChoice(val group: RoutineGroupEntity, val count: Int, val archived: Boolean)

/**
 * "Group": a new group from the selected routines (name and colour), or moving them into a group that exists, or out
 * of their groups.
 */
@Composable
internal fun RoutineGroupSheet(
    selectedNames: List<String>,
    choices: List<GroupChoice>,
    canUngroup: Boolean,
    defaultColorRole: Int,
    colors: RedesignColors,
    onCreate: (name: String, colorRole: Int, customColor: Int?) -> Unit,
    onMoveTo: (groupId: Int?) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var colorRole by remember { mutableIntStateOf(defaultColorRole) }
    var customColor by remember { mutableStateOf<Int?>(null) }
    RedesignSheet(stringResource(Res.string.routine_group_new), colors, onDismiss) {
        SheetNames(selectedNames.joinToString(" · "), colors)
        FieldLabel(stringResource(Res.string.routine_group_name), colors)
        RedesignField(name, { name = it }, stringResource(Res.string.routine_group_name), colors)
        FieldLabel(stringResource(Res.string.routine_group_color), colors)
        GroupColorPicker(colorRole, customColor, colors, Modifier.padding(start = 6.dp)) { role, custom ->
            colorRole = role
            customColor = custom
        }
        ColorHint(colors, Modifier.padding(horizontal = 6.dp))
        SheetButton(
            stringResource(Res.string.routine_group_create), colors, Modifier.fillMaxWidth().padding(top = 8.dp),
            icon = Icons.Rounded.CreateNewFolder, main = true, enabled = name.isNotBlank()
        ) { onCreate(name, colorRole, customColor) }
        if (choices.isNotEmpty() || canUngroup) {
            FieldLabel(stringResource(Res.string.routine_group_move_to), colors)
            SheetRows(colors) {
                choices.forEachIndexed { index, choice ->
                    if (index > 0) SheetRowSeparator(colors, inset = 44.dp)
                    ChoiceRow(
                        swatch = routineGroupColors(choice.group).first,
                        title = choice.group.name,
                        trailing = if (choice.archived) stringResource(Res.string.routine_group_archived)
                        else pluralStringResource(Res.plurals.routine_group_routines, choice.count, choice.count),
                        colors = colors
                    ) { onMoveTo(choice.group.id) }
                }
                if (canUngroup) {
                    if (choices.isNotEmpty()) SheetRowSeparator(colors, inset = 44.dp)
                    ChoiceRow(null, stringResource(Res.string.routine_group_none), "", colors) { onMoveTo(null) }
                }
            }
        }
    }
}

/** The routines a sheet is about, under its title. */
@Composable
private fun SheetNames(names: String, colors: RedesignColors) = Text(
    names, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium, color = colors.onVariant,
    maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 8.dp)
)

@Composable
private fun ChoiceRow(swatch: Color?, title: String, trailing: String, colors: RedesignColors, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .redesignPress(role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        GroupSwatch(swatch)
        Text(
            title, fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)
        )
        if (trailing.isNotEmpty()) Text(trailing, fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium, color = colors.onVariant)
    }
}

/** What can be done to a group from its ⋮ button. */
@Composable
internal fun RoutineGroupMenuSheet(
    group: RoutineGroupEntity,
    names: String,
    archivedTab: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    colors: RedesignColors,
    onRename: () -> Unit,
    onChangeColor: () -> Unit,
    onMove: (up: Boolean) -> Unit,
    onArchive: () -> Unit,
    onDissolve: () -> Unit,
    onDismiss: () -> Unit
) {
    RedesignSheet(
        colors = colors,
        onDismiss = onDismiss,
        header = {
            GroupSwatch(routineGroupColors(group).first, size = 40)
            SheetTitle(group.name, colors, Modifier.padding(start = 12.dp))
        }
    ) {
        SheetNames(names, colors)
        SheetRows(colors) {
            SheetRow(Icons.Rounded.Edit, stringResource(Res.string.routine_group_rename), colors, filled = true, onClick = onRename)
            SheetRowSeparator(colors)
            SheetRow(Icons.Rounded.Palette, stringResource(Res.string.routine_group_change_color), colors, filled = true, onClick = onChangeColor)
            if (canMoveUp) {
                SheetRowSeparator(colors)
                SheetRow(Icons.Rounded.KeyboardArrowUp, stringResource(Res.string.routine_group_move_up), colors, filled = true) { onMove(true) }
            }
            if (canMoveDown) {
                SheetRowSeparator(colors)
                SheetRow(Icons.Rounded.KeyboardArrowDown, stringResource(Res.string.routine_group_move_down), colors, filled = true) { onMove(false) }
            }
        }
        SheetRows(colors) {
            SheetRow(
                icon = if (archivedTab) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                label = stringResource(if (archivedTab) Res.string.routine_group_restore else Res.string.routine_group_archive),
                hint = stringResource(if (archivedTab) Res.string.routine_group_restore_hint else Res.string.routine_group_archive_hint),
                colors = colors, filled = true, onClick = onArchive
            )
            SheetRowSeparator(colors)
            SheetRow(
                icon = Icons.Rounded.FolderOff, label = stringResource(Res.string.routine_group_dissolve),
                hint = stringResource(Res.string.routine_group_dissolve_hint), colors = colors, filled = true, danger = true, onClick = onDissolve
            )
        }
    }
}

@Composable
internal fun RoutineGroupRenameDialog(initialName: String, colors: RedesignColors, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var name by remember { mutableStateOf(initialName) }
    RedesignDialog(
        title = stringResource(Res.string.routine_group_rename), colors = colors, onDismiss = onDismiss,
        body = { RedesignField(name, { name = it }, stringResource(Res.string.routine_group_name), colors) }
    ) {
        DialogButtons(stringResource(Res.string.save), colors, onDismiss = onDismiss, onConfirm = { onSave(name) }, enabled = name.isNotBlank())
    }
}

@Composable
internal fun RoutineGroupColorDialog(group: RoutineGroupEntity, colors: RedesignColors, onDismiss: () -> Unit, onPick: (Int, Int?) -> Unit) {
    RedesignDialog(
        title = stringResource(Res.string.routine_group_change_color), colors = colors, onDismiss = onDismiss,
        body = {
            GroupColorPicker(group.colorRole, group.customColor, colors, Modifier.align(Alignment.CenterHorizontally), onPick)
            ColorHint(colors, Modifier.fillMaxWidth().padding(top = 18.dp), TextAlign.Center)
        }
    ) { SheetButton(stringResource(Res.string.cancel), colors, Modifier.fillMaxWidth(), height = 48.dp, onClick = onDismiss) }
}
