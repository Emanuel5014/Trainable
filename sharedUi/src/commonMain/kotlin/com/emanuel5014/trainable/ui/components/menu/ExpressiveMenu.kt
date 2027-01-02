package com.emanuel5014.trainable.ui.components.menu

import com.emanuel5014.trainable.ui.redesign.sheetBody
import com.emanuel5014.trainable.ui.redesign.sheetRim
import com.emanuel5014.trainable.ui.redesign.sheet
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.ui.glass.LocalPlatformGlass
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.RedesignText
import com.emanuel5014.trainable.ui.redesign.RedesignToggle
import com.emanuel5014.trainable.ui.redesign.deform
import com.emanuel5014.trainable.ui.redesign.pressShrink
import com.emanuel5014.trainable.ui.redesign.redesignClick
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.redesign.rememberRedesignPress
import com.emanuel5014.trainable.ui.theme.Error

/*
 * The app's menus: one round block holding its rows as pills, a small gap between runs, and the chosen or switched-on
 * row in the colour of what is picked.
 *
 * Built on the classic DropdownMenu with a transparent container, not on the Expressive menu functions: those are
 * still alpha and differ between the Compose Multiplatform material3 sharedUi compiles against and the newer androidx
 * one the Android app runs with (DropdownMenuPopup lost a parameter: NoSuchMethodError on Android).
 */

private val BlockCorner = 36.dp
private val BlockMargin = 8.dp
private val RowHeight = 56.dp

/**
 * The menu: it unrolls from the Box it sits in. [width] fixes the block's width (rows with long
 * text or a switch); without it the block takes the width of its widest row, at least 200 dp.
 */
@Composable
fun ExpressiveMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    width: Dp? = null,
    offset: DpOffset = DpOffset(0.dp, 0.dp),
    /** The control that opens it, marked with [menuKey]: [keyContent] draws it again over the blurred page. */
    key: MenuKey? = null,
    keyContent: @Composable () -> Unit = {},
    /** How far before the control the block starts. */
    indent: Dp = 0.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = rememberRedesignColors()
    UnrollingMenu(expanded, onDismissRequest, offset, modifier, key, keyContent, indent) {
        LocalPlatformGlass.current.NotAnOverlay()
        Surface(
            shape = RoundedCornerShape(BlockCorner),
            color = colors.sheetBody,
            border = BorderStroke(0.5.dp, colors.sheetRim),
            // A shadow would show through the see-through body
            shadowElevation = if (colors.frosted) 0.dp else 3.dp,
            // As wide as its widest row, when nothing else is said
            modifier = if (width != null) Modifier.width(width) else Modifier.width(IntrinsicSize.Max).widthIn(min = 200.dp, max = 320.dp)
        ) {
            RedesignText { Column(modifier = Modifier.padding(BlockMargin), verticalArrangement = Arrangement.spacedBy(4.dp), content = content) }
        }
    }
}

/** The small gap between two runs of rows, in the block's colour (nothing of the screen shows through). */
@Composable
fun ExpressiveMenuGap() = Spacer(Modifier.size(4.dp))

/**
 * One row: a leading icon (or [leading] content, a numbered tile for example), the text and an optional trailing
 * part. [selected] fills it and adds a check (a choice among several); [destructive] writes it in red.
 */
@Composable
fun ExpressiveMenuItem(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    selected: Boolean? = null,
    destructive: Boolean = false
) {
    val colors = rememberRedesignColors()
    val on = selected == true
    val fill by animateColorAsState(if (on) colors.pick else colors.track, tween(RedesignMotion.OPEN), label = "menu_item_fill")
    val ink = if (destructive) Error else if (on) colors.onPick else colors.on
    val press = rememberRedesignPress()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .pressShrink(press)
            .clip(press.deform(CircleShape))
            .background(fill)
            .then(
                if (selected != null) Modifier.selectable(on, press.interaction, null, role = Role.RadioButton, onClick = onClick)
                else Modifier.redesignClick(press, role = Role.Button, onClick = onClick)
            )
            .heightIn(min = RowHeight)
            .padding(horizontal = 18.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        when {
            leading != null -> leading()
            leadingIcon != null -> Icon(leadingIcon, contentDescription = null, tint = ink, modifier = Modifier.size(22.dp))
        }
        Text(text, fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.SemiBold, color = ink, maxLines = 2, modifier = Modifier.weight(1f))
        when {
            trailing != null -> trailing()
            on -> Icon(Icons.Rounded.Check, contentDescription = null, tint = ink, modifier = Modifier.size(20.dp))
        }
    }
}

/** A row with a switch: the whole row toggles. */
@Composable
fun ExpressiveMenuSwitchItem(
    text: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    leadingIcon: ImageVector? = null
) {
    val colors = rememberRedesignColors()
    val press = rememberRedesignPress()
    val fill by animateColorAsState(
        if (checked) colors.accent.copy(alpha = 0.16f).let { if (colors.frosted) it else it.compositeOver(colors.sheet) } else colors.track, tween(RedesignMotion.OPEN), label = "menu_switch_fill"
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .pressShrink(press)
            .clip(RoundedCornerShape(RowHeight / 2))
            .background(fill)
            .toggleable(value = checked, interactionSource = press.interaction, indication = null, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(start = 18.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (leadingIcon != null) Icon(leadingIcon, contentDescription = null, tint = colors.on, modifier = Modifier.size(22.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text, fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.SemiBold, color = colors.on)
            if (supportingText != null) Text(supportingText, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium, color = colors.onVariant)
        }
        RedesignToggle(checked, colors, press = press, onCheckedChange = null)
    }
}
