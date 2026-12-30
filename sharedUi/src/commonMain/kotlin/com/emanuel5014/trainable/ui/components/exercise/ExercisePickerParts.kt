package com.emanuel5014.trainable.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors

/** Room left under a picker's list, over where its create button floats, so its last row can scroll out from under it. */
val PickerFabClearance = 72.dp

/** What covers the bottom of a picker sheet: the navigation bar, or the keyboard while it is up. */
@Composable
fun pickerBottomInset(): Dp = WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom).asPaddingValues().calculateBottomPadding()

/**
 * The button of a picker that creates a new exercise, floating over the end of the list like the one of the exercises
 * page: it shrinks to its icon once the list has scrolled, and gives way to the keyboard.
 */
@Composable
fun PickerCreateFab(
    label: String,
    visible: Boolean,
    expanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = rememberRedesignColors()
    AnimatedVisibility(visible = visible, modifier = modifier) {
        ExtendedFloatingActionButton(
            onClick = onClick,
            expanded = expanded,
            // The button never reads its own text out: the icon speaks for it
            icon = { Icon(Icons.Rounded.Add, contentDescription = label) },
            text = { Text(label, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold) },
            containerColor = colors.action,
            contentColor = colors.onAction,
            shape = CircleShape
        )
    }
}
