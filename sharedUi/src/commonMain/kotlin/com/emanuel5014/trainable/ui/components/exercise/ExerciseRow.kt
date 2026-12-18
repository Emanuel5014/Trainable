package com.emanuel5014.trainable.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.emanuel5014.trainable.data.local.entity.ExerciseEntity
import com.emanuel5014.trainable.domain.exercise.Equipment
import com.emanuel5014.trainable.domain.exercise.ExerciseTraits
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.custom
import com.emanuel5014.trainable.ui.theme.OnSurface
import com.emanuel5014.trainable.ui.theme.OnSurfaceVariant
import com.emanuel5014.trainable.ui.theme.Shapes
import com.emanuel5014.trainable.ui.theme.SurfaceContainerHigh
import com.emanuel5014.trainable.ui.theme.SurfaceContainerHighest
import org.jetbrains.compose.resources.stringResource

/**
 * An exercise as every list shows it, the exercises page and both pickers alike: the [thumbnail] (when the list has them),
 * the name, and under it the star of a favorite, one line of plain text ([category], then the [equipment] type and a
 * [note] where the list has them), the pills of a custom or a hidden exercise, then [badges]. What only some lists have
 * goes in [trailing] (the info button of a picker). The badges sit under the name rather than beside it so a long name
 * keeps the whole width the thumbnail and the button leave it.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun ExerciseRow(
    name: String,
    category: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    /** The type of equipment (barbell, dumbbell...), already in the app's language; it stands out a little in the line. */
    equipment: String? = null,
    /** A short note closing the line, e.g. when the exercise was last done. */
    note: String? = null,
    /** A long press, where the list has one (picking more than one exercise). */
    onLongClick: (() -> Unit)? = null,
    /** Before the thumbnail, e.g. the place of a picked exercise in the order. */
    leading: (@Composable () -> Unit)? = null,
    thumbnail: (@Composable () -> Unit)? = null,
    isCustom: Boolean = false,
    isHidden: Boolean = false,
    isFavorite: Boolean = false,
    containerColor: Color = SurfaceContainerHigh,
    /** The row's outline; a picker passes its place in a joined group ([pickerRowShape]). */
    shape: Shape = Shapes.medium,
    badges: @Composable () -> Unit = {},
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(containerColor)
            .then(
                if (onLongClick != null) Modifier.combinedClickable(role = Role.Button, onLongClick = onLongClick, onClick = onClick)
                else Modifier.clickable(role = Role.Button, onClick = onClick)
            )
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        leading?.invoke()
        thumbnail?.invoke()
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = name,
                style = MaterialTheme.typography.titleMedium,
                color = OnSurface,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                itemVerticalAlignment = Alignment.CenterVertically
            ) {
                if (isFavorite) FavoriteMarker()
                Text(
                    text = exerciseRowLine(category, equipment, note),
                    style = MaterialTheme.typography.bodySmall,
                    color = OnSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                // Lighter than the row, or the pill would be a bare label
                if (isCustom) PrescriptionPill(text = stringResource(Res.string.custom), containerColor = SurfaceContainerHighest)
                if (isHidden) DeletedExercisePill()
                badges()
            }
        }
        trailing?.invoke()
    }
}

/**
 * The plain line under the name: "Chest · Dumbbell · 4 days ago". The equipment is the only part in the colour of the
 * name, so two exercises that differ by it are told apart at a glance; the line stays one line however long it gets.
 */
@Composable
private fun exerciseRowLine(category: String, equipment: String?, note: String?): AnnotatedString = buildAnnotatedString {
    append(category)
    if (equipment != null) {
        if (length > 0) append(ROW_LINE_SEPARATOR)
        withStyle(SpanStyle(color = OnSurface, fontWeight = FontWeight.Bold)) { append(equipment) }
    }
    if (note != null) {
        if (length > 0) append(ROW_LINE_SEPARATOR)
        append(note)
    }
}

private const val ROW_LINE_SEPARATOR = " · "

/**
 * The type of equipment a list row names for [exercise], or null: none set, or "Other", which tells nothing apart.
 */
@Composable
fun exerciseRowEquipment(exercise: ExerciseEntity): String? {
    val equipment = remember(exercise.id, exercise.equipment) { ExerciseTraits.of(exercise).equipment }
    return equipment?.takeIf { it != Equipment.OTHER }?.let { stringResource(it.labelText()) }
}
