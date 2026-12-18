package com.emanuel5014.trainable.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.domain.exercise.Equipment
import com.emanuel5014.trainable.domain.exercise.Muscle
import com.emanuel5014.trainable.domain.exercise.MuscleZone
import com.emanuel5014.trainable.domain.exercise.TraitFilter
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.exercise_filters_active_count
import com.emanuel5014.trainable.sharedui.resources.exercise_filters_heading
import com.emanuel5014.trainable.sharedui.resources.exercise_filters_reset
import com.emanuel5014.trainable.sharedui.resources.exercise_filters_title
import com.emanuel5014.trainable.sharedui.resources.exercise_traits_equipment
import com.emanuel5014.trainable.sharedui.resources.exercise_traits_muscles
import com.emanuel5014.trainable.sharedui.resources.exercise_traits_muscles_count
import com.emanuel5014.trainable.sharedui.resources.filter_show_n_exercises
import com.emanuel5014.trainable.sharedui.resources.filter_whole_zone
import com.emanuel5014.trainable.ui.redesign.FieldLabel
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignChip
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignSheet
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.SheetRows
import com.emanuel5014.trainable.ui.redesign.SheetTitle
import com.emanuel5014.trainable.ui.redesign.redesignButton
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.util.uppercaseUi
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.isActive
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The search field of an exercise list with the button of the muscle and equipment filter beside it; the sheet opens from the
 * button. [resultCount] is how many exercises the list shows with the current filter.
 */
@Composable
fun ExerciseSearchWithTraitFilter(
    query: String,
    onQueryChange: (String) -> Unit,
    traitFilter: TraitFilter,
    onTraitFilterChange: (TraitFilter) -> Unit,
    resultCount: Int,
    languageCode: String,
    modifier: Modifier = Modifier,
    onPage: Boolean = false
) {
    var sheetOpen by remember { mutableStateOf(false) }
    ExerciseSearchField(query, onQueryChange, modifier, onPage) { ExerciseTraitFilterButton(traitFilter, onClick = { sheetOpen = true }) }
    if (sheetOpen) ExerciseTraitFilterSheet(traitFilter, resultCount, languageCode, onTraitFilterChange, onDismiss = { sheetOpen = false })
}

/** The filter button: filled while the filter is on, with how many choices are on in its corner. */
@Composable
fun ExerciseTraitFilterButton(filter: TraitFilter, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = rememberRedesignColors()
    val title = stringResource(Res.string.exercise_filters_title)
    val description =
        if (filter.isActive) "$title, ${stringResource(Res.string.exercise_filters_active_count, filter.activeCount)}" else title
    Box(modifier) {
        Box(
            Modifier.size(Redesign.TopControl).redesignButton(CircleShape, if (filter.isActive) colors.action else colors.track, onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Rounded.FilterList, contentDescription = description, tint = if (filter.isActive) colors.onAction else colors.on,
                modifier = Modifier.size(20.dp)
            )
        }
        if (filter.isActive) Box(
            Modifier.align(Alignment.TopEnd).offset(x = 3.dp, y = (-3).dp).heightIn(min = 18.dp).widthIn(min = 18.dp)
                .background(colors.on, CircleShape).padding(horizontal = 4.dp),
            contentAlignment = Alignment.Center
        ) { Text("${filter.activeCount}", fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.ExtraBold, color = colors.page) }
    }
}

/**
 * The sheet to narrow an exercise list down by muscle and equipment: any chosen muscle passes, any chosen equipment passes,
 * and both groups must be satisfied ([TraitFilter]). The muscles come by area of the body ([MuscleZone]), each area a
 * card of the joined group with its category's shape and a button that takes the whole area; what is on shows on top
 * as chips that take it off. "Reset" clears it; the button at the bottom says how many exercises are left
 * ([resultCount] follows the choices as they change) and closes the sheet.
 */
@Composable
fun ExerciseTraitFilterSheet(
    filter: TraitFilter,
    resultCount: Int,
    languageCode: String,
    onFilterChange: (TraitFilter) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = rememberRedesignColors()
    RedesignSheet(
        colors = colors,
        onDismiss = onDismiss,
        header = {
            SheetTitle(stringResource(Res.string.exercise_filters_title), stringResource(Res.string.exercise_filters_heading), colors, Modifier.weight(1f))
            if (filter.isActive) SheetButton(stringResource(Res.string.exercise_filters_reset), colors) { onFilterChange(TraitFilter.NONE) }
        },
        // Always in reach: how many exercises are left, and the way back to them
        footer = { close ->
            SheetButton(pluralStringResource(Res.plurals.filter_show_n_exercises, resultCount, resultCount), colors, Modifier.weight(1f), main = true, onClick = close)
        },
        spacing = 8.dp
    ) {
        // What is on, each one a tap away from going off
        if (filter.isActive) TraitChips {
            Muscle.entries.filter { it in filter.muscles }.forEach { muscle ->
                RedesignChip(stringResource(muscle.labelText()), true, colors, icon = Icons.Rounded.Close) { onFilterChange(filter.toggle(muscle)) }
            }
            Equipment.entries.filter { it in filter.equipment }.forEach { equipment ->
                RedesignChip(stringResource(equipment.labelText()), true, colors, icon = Icons.Rounded.Close) { onFilterChange(filter.toggle(equipment)) }
            }
        }
        FieldLabel(stringResource(Res.string.exercise_traits_muscles), colors)
        MuscleZone.entries.forEach { MuscleZoneCard(it, filter, languageCode, colors, onFilterChange) }
        FieldLabel(stringResource(Res.string.exercise_traits_equipment), colors)
        SheetRows(colors) {
            TraitChips(Modifier.padding(10.dp)) {
                Equipment.entries.forEach { equipment ->
                    RedesignChip(stringResource(equipment.labelText()), equipment in filter.equipment, colors) { onFilterChange(filter.toggle(equipment)) }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TraitChips(modifier: Modifier = Modifier, content: @Composable () -> Unit) =
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }

/** One area of the body: its name and how many of its muscles are on, a button for all of them, then each one. */
@Composable
private fun MuscleZoneCard(
    zone: MuscleZone,
    filter: TraitFilter,
    languageCode: String,
    colors: RedesignColors,
    onFilterChange: (TraitFilter) -> Unit
) {
    val chosen = zone.muscles.count { it in filter.muscles }
    val name = ExerciseTranslations.translateCategory(zone.categoryKey, languageCode)
    SheetRows(colors) {
        Row(
            Modifier.padding(start = 14.dp, end = 10.dp, top = 10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(32.dp).background(if (chosen > 0) colors.pick else colors.track, CircleShape), contentAlignment = Alignment.Center) {
                Text(
                    name.take(1).uppercaseUi(), fontSize = 15.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold,
                    color = if (chosen > 0) colors.onPick else colors.onVariant, maxLines = 1
                )
            }
            Column(Modifier.weight(1f)) {
                Text(name, fontSize = 17.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold, color = colors.on)
                if (chosen > 0) Text(
                    stringResource(Res.string.exercise_traits_muscles_count, chosen, zone.muscles.size), fontSize = 13.sp, lineHeight = 16.sp,
                    fontWeight = FontWeight.Bold, color = colors.onVariant
                )
            }
            RedesignChip(stringResource(Res.string.filter_whole_zone), filter.hasWhole(zone), colors) { onFilterChange(filter.toggle(zone)) }
        }
        TraitChips(Modifier.padding(10.dp)) {
            zone.muscles.forEach { muscle ->
                RedesignChip(stringResource(muscle.labelText()), muscle in filter.muscles, colors) { onFilterChange(filter.toggle(muscle)) }
            }
        }
    }
}
