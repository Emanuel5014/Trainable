package com.emanuel5014.trainable.ui.components

import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.close
import com.emanuel5014.trainable.sharedui.resources.create_named_exercise
import com.emanuel5014.trainable.sharedui.resources.exercise_filters_reset
import com.emanuel5014.trainable.sharedui.resources.no_exercises_found
import com.emanuel5014.trainable.sharedui.resources.search_exercises
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.emanuel5014.trainable.data.model.GlassPart
import com.emanuel5014.trainable.ui.theme.LocalGlassSettings
import com.emanuel5014.trainable.ui.theme.OnSurface
import com.emanuel5014.trainable.ui.glass.LocalPlatformGlass
import com.emanuel5014.trainable.ui.glass.surfaceGlass
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.draw.clip
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.emanuel5014.trainable.ui.theme.OnSurfaceVariant
import com.emanuel5014.trainable.ui.theme.SurfaceContainerHigh
import com.emanuel5014.trainable.ui.theme.Primary
import com.emanuel5014.trainable.ui.util.uppercaseUi

/**
 * The search box of every exercise list: a capsule with the magnifier, the text and a cross that clears it once there is
 * some, then [trailing] (the filter button of a list that has one). Glass when the search bars are, filled otherwise.
 */
@Composable
fun ExerciseSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    val glass = LocalGlassSettings.current.isOn(GlassPart.SearchBars) && LocalPlatformGlass.current.hasSurfaceGlass
    val placeholder = stringResource(Res.string.search_exercises)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .then(
                if (glass) Modifier.surfaceGlass(GlassPart.SearchBars).clip(RoundedCornerShape(50))
                else Modifier.clip(RoundedCornerShape(50)).background(SurfaceContainerHigh)
            )
            .padding(start = 18.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.Search, contentDescription = null, tint = OnSurfaceVariant)
        Spacer(modifier = Modifier.width(12.dp))
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (query.isEmpty()) {
                Text(placeholder, style = MaterialTheme.typography.bodyLarge, color = OnSurfaceVariant, maxLines = 1)
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = OnSurface),
                cursorBrush = SolidColor(Primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { contentDescription = placeholder }
            )
        }
        if (query.isNotEmpty()) {
            IconButton(onClick = { onQueryChange("") }) {
                Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.close), tint = OnSurfaceVariant)
            }
        }
        if (trailing != null) trailing() else if (query.isEmpty()) Spacer(modifier = Modifier.width(4.dp))
    }
}

/** One button of an [ExerciseFilterBar]: it is [checked] when its filter is on, and [onClick] asks to switch it. */
class ExerciseFilterOption(val label: String, val checked: Boolean, val onClick: () -> Unit)

/**
 * The filters of an exercise list as a connected group of toggle buttons that scrolls sideways when the labels do not fit.
 * The bar only draws them: the page keeps one on at a time, the pickers let a category combine with the favorites.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExerciseFilterBar(options: List<ExerciseFilterOption>, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
    ) {
        options.forEachIndexed { index, option ->
            ToggleButton(
                checked = option.checked,
                onCheckedChange = { option.onClick() },
                shapes = when (index) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                }
            ) {
                Text(option.label, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

/** What a list of exercises says when the search and the filters leave nothing. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExerciseEmptyState(
    modifier: Modifier = Modifier,
    onReset: (() -> Unit)? = null,
    /** What was searched: with [onCreate] the list offers to make it a new exercise right here. */
    createName: String? = null,
    onCreate: (() -> Unit)? = null
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(MaterialShapes.Cookie9Sided.toShape())
                .background(Primary.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = Primary, modifier = Modifier.size(32.dp))
        }
        Text(
            text = stringResource(Res.string.no_exercises_found),
            style = MaterialTheme.typography.bodyLarge,
            color = OnSurfaceVariant,
            textAlign = TextAlign.Center
        )
        // Nothing matches what was typed: make it a new exercise from here, with the keyboard still up
        if (onCreate != null && !createName.isNullOrBlank()) {
            GymButton(onClick = onCreate) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    stringResource(Res.string.create_named_exercise, createName.trim()),
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        // With the muscle and equipment filter on, the way out is one tap away instead of a dead end
        if (onReset != null) {
            TextButton(onClick = onReset) {
                Text(stringResource(Res.string.exercise_filters_reset).uppercaseUi(), fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

/**
 * A tap on empty space of a list (not on a row, chip, button or field) closes the keyboard. iOS has no back key to
 * close it, and while it is up it hides the button to create a new exercise.
 */
fun Modifier.closeKeyboardOnTap(): Modifier = composed {
    val focusManager = LocalFocusManager.current
    pointerInput(focusManager) { detectTapGestures(onTap = { focusManager.clearFocus() }) }
}
