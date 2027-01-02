package com.emanuel5014.trainable.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.model.GlassPart
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.close
import com.emanuel5014.trainable.sharedui.resources.create_named_exercise
import com.emanuel5014.trainable.sharedui.resources.exercise_filters_reset
import com.emanuel5014.trainable.sharedui.resources.no_exercises_found
import com.emanuel5014.trainable.sharedui.resources.search_exercises
import com.emanuel5014.trainable.ui.glass.LocalPlatformGlass
import com.emanuel5014.trainable.ui.glass.surfaceGlass
import com.emanuel5014.trainable.ui.redesign.PageChips
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignChip
import com.emanuel5014.trainable.ui.redesign.RedesignText
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.redesignPress
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.theme.LocalGlassSettings
import kotlinx.coroutines.flow.merge
import org.jetbrains.compose.resources.stringResource

/** The search box of every exercise list, then [trailing] (the filter button of a list that has one). */
@Composable
fun ExerciseSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    /** It lies on a page rather than on a sheet. */
    onPage: Boolean = false,
    trailing: (@Composable () -> Unit)? = null
) = SearchField(query, onQueryChange, stringResource(Res.string.search_exercises), modifier, onPage = onPage, trailing = trailing)

/**
 * A search box: the magnifier (or what takes its place, [leading], as wide as a top control), the text and a cross that
 * clears it once there is some, then [trailing]. Glass when the search bars are, filled otherwise.
 */
@Composable
fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    /** It lies on a page rather than on a sheet. */
    onPage: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    val colors = rememberRedesignColors()
    val glass = LocalGlassSettings.current.isOn(GlassPart.SearchBars) && LocalPlatformGlass.current.hasSurfaceGlass
    val shape = RoundedCornerShape(28.dp)
    BasicTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier.fillMaxWidth().semantics { contentDescription = placeholder },
        singleLine = true,
        textStyle = LocalTextStyle.current.merge(
            fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp, color = colors.on
        ),
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        cursorBrush = SolidColor(colors.accent)
    ) { field ->
        Row(
            modifier = Modifier
                .then(
                    if (glass) Modifier.surfaceGlass(GlassPart.SearchBars).clip(shape)
                    else Modifier.clip(shape).background(if (onPage) colors.cardMid else colors.track)
                )
                .heightIn(min = 56.dp)
                .padding(start = 6.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leading != null) leading()
            else Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.onVariant, modifier = Modifier.padding(start = 12.dp, end = 10.dp).size(20.dp))
            Box(Modifier.weight(1f)) {
                if (query.isEmpty()) Text(
                    placeholder, fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp, color = colors.onVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                field()
            }
            if (query.isNotEmpty()) Box(
                Modifier.padding(start = 10.dp).size(Redesign.TopControl).clip(CircleShape).redesignPress(role = Role.Button) { onQueryChange("") },
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.close), tint = colors.on, modifier = Modifier.size(20.dp)) }
            if (trailing != null) Box(Modifier.padding(start = 10.dp)) { trailing() }
        }
    }
}

/** One chip of an [ExerciseFilterBar]: it is [checked] when its filter is on, and [onClick] asks to switch it. */
class ExerciseFilterOption(val label: String, val checked: Boolean, val onClick: () -> Unit)

/** The filters of an exercise list as chips in one line, which scrolls sideways when they do not fit. [onPage]: to the edges of the screen. */
@Composable
fun ExerciseFilterBar(options: List<ExerciseFilterOption>, modifier: Modifier = Modifier, onPage: Boolean = false) {
    val colors = rememberRedesignColors()
    val chips: @Composable RowScope.() -> Unit = {
        options.forEach { option -> RedesignChip(option.label, option.checked, colors, onPage = onPage, onClick = option.onClick) }
    }
    RedesignText {
        if (onPage) PageChips(modifier, chips)
        else Row(modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp), content = chips)
    }
}

/** What a list of exercises says when the search and the filters leave nothing. */
@Composable
fun ExerciseEmptyState(
    modifier: Modifier = Modifier,
    onReset: (() -> Unit)? = null,
    /** What was searched: with [onCreate] the list offers to make it a new exercise right here. */
    createName: String? = null,
    onCreate: (() -> Unit)? = null
) {
    val colors = rememberRedesignColors()
    RedesignText {
        Column(
            modifier = modifier.fillMaxWidth().padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(Modifier.size(72.dp).background(colors.track, CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.on, modifier = Modifier.size(32.dp))
            }
            Text(
                stringResource(Res.string.no_exercises_found), fontSize = 18.sp, lineHeight = 23.sp, fontWeight = FontWeight.Bold, color = colors.on,
                textAlign = TextAlign.Center, modifier = Modifier.padding(bottom = 4.dp)
            )
            // Nothing matches what was typed: make it a new exercise from here, with the keyboard still up
            if (onCreate != null && !createName.isNullOrBlank()) SheetButton(
                stringResource(Res.string.create_named_exercise, createName.trim()), colors, Modifier.fillMaxWidth(), icon = Icons.Rounded.Add, main = true,
                height = 48.dp, onClick = onCreate
            )
            // With the muscle and equipment filter on, the way out is one tap away instead of a dead end
            if (onReset != null) SheetButton(stringResource(Res.string.exercise_filters_reset), colors, onClick = onReset)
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
