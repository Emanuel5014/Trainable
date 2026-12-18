package com.emanuel5014.trainable.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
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

/** A line drawing on a 24 by 24 grid. */
private fun glyph(name: String, path: String): ImageVector = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).addPath(
    pathData = PathParser().parsePathString(path).toNodes(),
    stroke = SolidColor(Color.Black),
    strokeLineWidth = 2.2f,
    strokeLineCap = StrokeCap.Round,
    strokeLineJoin = StrokeJoin.Round
).build()

private val BarbellGlyph by lazy { glyph("barbell", "M2.5 12h19M6 7.5v9M18 7.5v9M3.5 9.5v5M20.5 9.5v5") }
private val DumbbellGlyph by lazy { glyph("dumbbell", "M8 12h8M6 8.5v7M18 8.5v7M4 10.5v3M20 10.5v3") }
private val CableGlyph by lazy { glyph("cable", "M12 3.5v9M12 12.5l-4 6.5M12 12.5l4 6.5M7 3.5h10") }
private val MachineGlyph by lazy { glyph("machine", "M5.5 20.5V3.5M5.5 6.5h12.5M5.5 11.5h12.5M18 4v10M10 17.5h8.5") }
private val BodyweightGlyph by lazy { glyph("bodyweight", "M3 5.5h18M5.5 5.5V20M18.5 5.5V20M9.5 5.5v4.5M14.5 5.5v4.5M3.5 20h4M16.5 20h4") }

private fun Equipment.glyph(): ImageVector? = when (this) {
    Equipment.BARBELL, Equipment.SMITH_MACHINE, Equipment.LANDMINE -> BarbellGlyph
    Equipment.DUMBBELL -> DumbbellGlyph
    Equipment.CABLE -> CableGlyph
    Equipment.MACHINE -> MachineGlyph
    Equipment.BODYWEIGHT -> BodyweightGlyph
    Equipment.OTHER -> null
}

/** The disc of an exercise: what it is done with, a runner for a cardio; its initial when its equipment is not known. */
@Composable
fun ExerciseTile(exercise: ExerciseEntity, languageCode: String, colors: RedesignColors, size: Dp = 32.dp) {
    val equipment = remember(exercise.id, exercise.equipment) { ExerciseTraits.of(exercise).equipment }
    val icon = if (exercise.categoria.equals("cardio", ignoreCase = true)) Icons.AutoMirrored.Rounded.DirectionsRun else equipment?.glyph()
    Box(Modifier.size(size).background(colors.tile, CircleShape), contentAlignment = Alignment.Center) {
        if (icon != null) Icon(icon, contentDescription = null, tint = colors.onTile, modifier = Modifier.size(size * 0.58f))
        else Text(
            ExerciseTranslations.translate(exercise.nome, languageCode).trim().take(1).uppercaseUi(), fontSize = 15.sp, lineHeight = 18.sp,
            fontWeight = FontWeight.Bold, color = colors.onTile, maxLines = 1
        )
    }
}

/** [items] as one rounded body of a sheet's list, a line between two of them. [keyPrefix] tells apart the same item in two groups. */
fun <T> LazyListScope.sheetGroup(
    items: List<T>,
    keyPrefix: String,
    key: (T) -> Any,
    colors: RedesignColors,
    separatorInset: Dp = 56.dp,
    row: @Composable (T) -> Unit
) = itemsIndexed(items, key = { _, item -> "$keyPrefix-${key(item)}" }) { index, item ->
    val top = if (index == 0) GroupRadius else 0.dp
    val bottom = if (index == items.lastIndex) GroupRadius else 0.dp
    Column(Modifier.clip(RoundedCornerShape(top, top, bottom, bottom)).background(colors.rowBackground)) {
        row(item)
        if (index != items.lastIndex) SheetRowSeparator(colors, inset = separatorInset)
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
        val media = exercise.mediaPath
        Crossfade(selectionNumber, animationSpec = tween(RedesignMotion.OPEN), label = "pick_number") { number ->
            when {
                number != null -> Box(Modifier.size(if (showThumbnail) PickerPicture else 32.dp), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(if (showThumbnail) 40.dp else 32.dp).background(colors.pick, CircleShape), contentAlignment = Alignment.Center) {
                        Text("$number", fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.onPick)
                    }
                }
                showThumbnail && media != null -> LocalExercisePlatformUi.current.ListThumbnail(media, onThumbnailClick, PickerPicture)
                // As wide as a picture, so the names line up
                showThumbnail -> Box(Modifier.size(PickerPicture), contentAlignment = Alignment.Center) { ExerciseTile(exercise, languageCode, colors, 40.dp) }
                else -> ExerciseTile(exercise, languageCode, colors)
            }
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
                val category = ExerciseTranslations.translateCategory(exercise.categoria, languageCode)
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
