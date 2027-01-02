package com.emanuel5014.trainable.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.data.local.entity.ExerciseEntity
import com.emanuel5014.trainable.domain.exercise.Equipment
import com.emanuel5014.trainable.domain.exercise.ExerciseTraits
import com.emanuel5014.trainable.domain.exercise.TraitFilter
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.close
import com.emanuel5014.trainable.sharedui.resources.custom
import com.emanuel5014.trainable.sharedui.resources.exercise_detail_open
import com.emanuel5014.trainable.sharedui.resources.exercise_favorite_marker
import com.emanuel5014.trainable.sharedui.resources.exercise_filters_active_count
import com.emanuel5014.trainable.sharedui.resources.exercise_filters_title
import com.emanuel5014.trainable.sharedui.resources.past_time_title
import com.emanuel5014.trainable.sharedui.resources.search_exercises
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.SheetRowSeparator
import com.emanuel5014.trainable.ui.redesign.redesignButton
import com.emanuel5014.trainable.ui.redesign.redesignPress
import com.emanuel5014.trainable.ui.util.uppercaseUi
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.isActive
import org.jetbrains.compose.resources.stringResource
import androidx.compose.material.icons.rounded.Check

/** The disc of an exercise without a picture: the initial of its category. */
@Composable
fun ExerciseTile(exercise: ExerciseEntity, languageCode: String, colors: RedesignColors, size: Dp = 32.dp) =
    ExerciseTile(ExerciseTranslations.translateCategory(exercise.categoria, languageCode), colors, size)

@Composable
private fun ExerciseTile(category: String, colors: RedesignColors, size: Dp) {
    Box(Modifier.size(size).background(colors.tile, CircleShape), contentAlignment = Alignment.Center) {
        Text(
            category.trim().take(1).uppercaseUi(), fontSize = (size.value * 0.47f).sp,
            lineHeight = (size.value * 0.56f).sp, fontWeight = FontWeight.Bold, color = colors.onTile, maxLines = 1
        )
    }
}

/**
 * [items] as one rounded body of a sheet's list, a line between two of them. [keyPrefix] tells apart the same item in two
 * groups. The rows that are [picked] have a body of their own: no line on its edges, where it would make a step.
 */
fun <T> LazyListScope.sheetGroup(
    items: List<T>,
    keyPrefix: String,
    key: (T) -> Any,
    colors: RedesignColors,
    separatorInset: Dp = 56.dp,
    picked: (T) -> Boolean = { false },
    row: @Composable (T) -> Unit
) = itemsIndexed(items, key = { _, item -> "$keyPrefix-${key(item)}" }) { index, item ->
    val top = if (index == 0) GroupRadius else 0.dp
    val bottom = if (index == items.lastIndex) GroupRadius else 0.dp
    Column(Modifier.clip(RoundedCornerShape(top, top, bottom, bottom)).background(colors.rowBackground)) {
        row(item)
        if (index != items.lastIndex) {
            val line by animateFloatAsState(if (picked(item) || picked(items[index + 1])) 0f else 1f, tween(RedesignMotion.OPEN), label = "line")
            Box(Modifier.graphicsLayer { alpha = line }) { SheetRowSeparator(colors, inset = separatorInset) }
        }
    }
}

private val GroupRadius = 28.dp

/**
 * An exercise to pick: its tile (its picture where the list has them), the name, and under it the star of a favorite,
 * the category, what it is done with and a [note]. [onInfoClick] opens its page, [onPastTimesClick] the times it was done.
 */
@Composable
fun PickerExerciseRow(
    exercise: ExerciseEntity,
    languageCode: String,
    colors: RedesignColors,
    showThumbnail: Boolean,
    onThumbnailClick: () -> Unit,
    onInfoClick: (() -> Unit)?,
    note: String? = null,
    /** A word that tells this one from the others: the one being replaced, the one just chosen. */
    mark: String? = null,
    onPastTimesClick: (() -> Unit)? = null,
    /** Its place among the ones picked together (1, 2, ...); null when it is not picked. */
    selectionNumber: Int? = null,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    val picked = selectionNumber != null
    val body by animateColorAsState(if (picked || mark != null) colors.track else Color.Transparent, tween(RedesignMotion.OPEN), label = "picked")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind { drawRect(body) }
            .redesignPress(role = Role.Button, onLongClick = onLongClick, onClick = onClick)
            .then(if (picked) Modifier.semantics { selected = true } else Modifier)
            .heightIn(min = 60.dp)
            .padding(start = 12.dp, end = if (onInfoClick != null) 6.dp else 12.dp, top = 8.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val category = ExerciseTranslations.translateCategory(exercise.categoria, languageCode)
        RowPicture(selectionNumber, category, exercise.mediaPath, colors, showThumbnail, onThumbnailClick) { number ->
            Text("$number", fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.onPick)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                ExerciseTranslations.translate(exercise.nome, languageCode), fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (exercise.isFavorite) Icon(
                    Icons.Rounded.Star, contentDescription = stringResource(Res.string.exercise_favorite_marker), tint = colors.accent, modifier = Modifier.size(15.dp)
                )
                val equipment = exerciseRowEquipment(exercise)
                Text(
                    text = buildAnnotatedString {
                        append(category)
                        if (equipment != null) {
                            append(" · ")
                            withStyle(SpanStyle(color = colors.on, fontWeight = FontWeight.Bold)) { append(equipment) }
                        }
                        if (note != null) append(" · $note")
                    },
                    fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium, color = colors.onVariant, maxLines = if (note != null) 2 else 1,
                    overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false)
                )
                if (mark != null) RowMark(mark, colors, strong = true)
                // When it was done last needs the room of the mark
                if (note == null && exercise.id >= ExerciseEntity.FIRST_CUSTOM_ID) RowMark(stringResource(Res.string.custom), colors)
            }
        }
        if (onInfoClick != null || onPastTimesClick != null) Row {
            if (onInfoClick != null) RowRoundButton(Icons.Outlined.Info, stringResource(Res.string.exercise_detail_open), colors, onInfoClick)
            if (onPastTimesClick != null) RowRoundButton(Icons.Rounded.Schedule, stringResource(Res.string.past_time_title), colors, onPastTimesClick)
        }
    }
}

/** At the start of a row: the picture of the exercise or its tile, or, once it is [picked], the disc with its [mark]. */
@Composable
private fun <T : Any> RowPicture(
    picked: T?, category: String, media: String?, colors: RedesignColors, showThumbnail: Boolean, onThumbnailClick: (() -> Unit)?, mark: @Composable (T) -> Unit
) = Crossfade(picked, animationSpec = tween(RedesignMotion.OPEN), label = "row_picture") { chosen ->
    when {
        chosen != null -> Box(Modifier.size(if (showThumbnail) PickerPicture else 32.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.size(if (showThumbnail) 40.dp else 32.dp).background(colors.pick, CircleShape), contentAlignment = Alignment.Center) { mark(chosen) }
        }
        showThumbnail && media != null -> LocalExercisePlatformUi.current.ListThumbnail(media, onThumbnailClick, PickerPicture)
        // As wide as a picture, so the names line up
        showThumbnail -> Box(Modifier.size(PickerPicture), contentAlignment = Alignment.Center) { ExerciseTile(category, colors, 40.dp) }
        else -> ExerciseTile(category, colors, 32.dp)
    }
}

/** An exercise with a record, to put in a chart or in the records: [PickerExerciseRow] with only its [name] and [category], and a tick when [picked]. */
@Composable
fun RecordedExerciseRow(
    name: String, category: String, mediaPath: String?, colors: RedesignColors, showThumbnail: Boolean, picked: Boolean, onClick: () -> Unit
) {
    val body by animateColorAsState(if (picked) colors.track else Color.Transparent, tween(RedesignMotion.OPEN), label = "picked")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind { drawRect(body) }
            .redesignPress(role = Role.Button, onClick = onClick)
            .semantics { selected = picked }
            .heightIn(min = 60.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RowPicture(Unit.takeIf { picked }, category, mediaPath, colors, showThumbnail, onThumbnailClick = null) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.onPick, modifier = Modifier.size(18.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(name, fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on)
            Text(
                category, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium, color = colors.onVariant, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun RowMark(text: String, colors: RedesignColors, strong: Boolean = false) = Text(
    text, fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Bold, color = if (strong) colors.onPick else colors.onVariant, maxLines = 1,
    modifier = Modifier.background(if (strong) colors.pick else colors.track, CircleShape).padding(horizontal = 8.dp, vertical = 3.dp)
)

@Composable
private fun RowRoundButton(icon: ImageVector, description: String, colors: RedesignColors, onClick: () -> Unit) = Box(
    Modifier.size(Redesign.TopControl).clip(CircleShape).redesignPress(role = Role.Button, onClick = onClick), contentAlignment = Alignment.Center
) {
    Box(Modifier.size(34.dp).background(colors.track, CircleShape), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = description, tint = colors.on, modifier = Modifier.size(18.dp))
    }
}

private val PickerPicture = 48.dp

/** The search of a sheet with the round button of the muscles and equipment filter, which counts what is on. */
@Composable
fun PickerSearch(
    query: String,
    onQueryChange: (String) -> Unit,
    traitFilter: TraitFilter,
    onTraitFilterChange: (TraitFilter) -> Unit,
    resultCount: Int,
    languageCode: String,
    colors: RedesignColors,
    modifier: Modifier = Modifier
) {
    var filtering by remember { mutableStateOf(false) }
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        SheetSearchField(query, onQueryChange, stringResource(Res.string.search_exercises), colors, Modifier.weight(1f))
        val title = stringResource(Res.string.exercise_filters_title)
        val description = if (traitFilter.isActive) "$title, ${stringResource(Res.string.exercise_filters_active_count, traitFilter.activeCount)}" else title
        Box {
            Box(
                Modifier.size(48.dp).redesignButton(CircleShape, colors.track) { filtering = true },
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Rounded.Tune, contentDescription = description, tint = colors.on, modifier = Modifier.size(22.dp)) }
            if (traitFilter.isActive) Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 3.dp, y = (-3).dp)
                    .heightIn(min = 20.dp)
                    .widthIn(min = 20.dp)
                    .background(colors.action, CircleShape)
                    .padding(horizontal = 5.dp),
                contentAlignment = Alignment.Center
            ) { Text("${traitFilter.activeCount}", fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, color = colors.onAction) }
        }
    }
    if (filtering) ExerciseTraitFilterSheet(traitFilter, resultCount, languageCode, onTraitFilterChange, onDismiss = { filtering = false })
}

/** A capsule to search a list with, and the cross that empties it. */
@Composable
fun SheetSearchField(query: String, onQueryChange: (String) -> Unit, placeholder: String, colors: RedesignColors, modifier: Modifier = Modifier) = BasicTextField(
    value = query,
    onValueChange = onQueryChange,
    modifier = modifier.fillMaxWidth().semantics { contentDescription = placeholder },
    singleLine = true,
    textStyle = LocalTextStyle.current.merge(fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.SemiBold, color = colors.on),
    cursorBrush = SolidColor(colors.accent)
) { field ->
    Row(
        modifier = Modifier.clip(CircleShape).background(colors.track).heightIn(min = 48.dp).padding(start = 16.dp, end = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.onVariant, modifier = Modifier.size(20.dp))
        Box(Modifier.weight(1f)) {
            if (query.isEmpty()) Text(
                placeholder, fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.SemiBold, color = colors.onVariant, maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            field()
        }
        if (query.isNotEmpty()) Box(
            Modifier.size(Redesign.TopControl).clip(CircleShape).redesignPress(role = Role.Button) { onQueryChange("") }, contentAlignment = Alignment.Center
        ) { Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.close), tint = colors.onVariant, modifier = Modifier.size(20.dp)) }
    }
}

/**
 * The type of equipment a list row names for [exercise], or null: none set, or "Other", which tells nothing apart.
 */
@Composable
fun exerciseRowEquipment(exercise: ExerciseEntity): String? {
    val equipment = remember(exercise.id, exercise.equipment) { ExerciseTraits.of(exercise).equipment }
    return equipment?.takeIf { it != Equipment.OTHER }?.let { stringResource(it.labelText()) }
}
