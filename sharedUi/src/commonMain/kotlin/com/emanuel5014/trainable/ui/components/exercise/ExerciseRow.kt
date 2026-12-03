package com.emanuel5014.trainable.ui.components

import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.current_badge
import com.emanuel5014.trainable.sharedui.resources.custom
import com.emanuel5014.trainable.sharedui.resources.exercise_picked_badge
import com.emanuel5014.trainable.sharedui.resources.past_time_title
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.data.local.entity.ExerciseEntity
import com.emanuel5014.trainable.domain.exercise.Equipment
import com.emanuel5014.trainable.domain.exercise.ExerciseTraits
import com.emanuel5014.trainable.ui.theme.OnPrimary
import com.emanuel5014.trainable.ui.theme.OnSurface
import com.emanuel5014.trainable.ui.theme.OnSurfaceVariant
import com.emanuel5014.trainable.ui.theme.Primary
import com.emanuel5014.trainable.ui.theme.Shapes
import com.emanuel5014.trainable.ui.theme.Surface
import com.emanuel5014.trainable.ui.theme.SurfaceContainerHigh
import com.emanuel5014.trainable.ui.theme.SurfaceContainerHighest
import com.emanuel5014.trainable.ui.util.uppercaseUi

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
                if (isHidden) DeletedExercisePill(containerColor = SurfaceContainerHighest)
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

/**
 * A row of the two pickers (the add / pick sheet and the swap sheet): the tap picks the exercise, the thumbnail opens its
 * media, and [onInfoClick] (none where the sheet only chooses) its detail. [isSelected] marks the exercise chosen before
 * coming back from the next step; [isCurrent] the one being replaced.
 */
@Composable
fun ExercisePickRow(
    exercise: ExerciseEntity,
    languageCode: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    isCurrent: Boolean = false,
    showThumbnail: Boolean = false,
    onThumbnailClick: () -> Unit = {},
    onInfoClick: (() -> Unit)? = null,
    /** A small note closing the line under the name, e.g. when the exercise was last used. */
    note: String? = null,
    onLongClick: (() -> Unit)? = null,
    /** Place of the exercise among the ones picked together (1, 2, ...); null when it is not picked. */
    selectionNumber: Int? = null,
    /**
     * Opens "Which time to repeat?" for an exercise done before (the quick workout picker). The row then has only this
     * clock, so the name keeps the width: the exercise's page opens from that sheet.
     */
    onPastTimesClick: (() -> Unit)? = null,
    /** Its place in a joined group of the picker ([pickerRowShape]). */
    shape: Shape = Shapes.medium
) {
    val category = ExerciseTranslations.translateCategory(exercise.categoria, languageCode)
    ExerciseRow(
        name = ExerciseTranslations.translate(exercise.nome, languageCode),
        category = category,
        onClick = onClick,
        modifier = modifier,
        equipment = exerciseRowEquipment(exercise),
        note = note,
        onLongClick = onLongClick,
        // With pictures the number goes before the picture; without, it takes the place of the muscle shape
        leading = selectionNumber?.takeIf { showThumbnail }?.let { number -> { SelectionNumberBadge(number, size = 32.dp) } },
        thumbnail = when {
            showThumbnail && exercise.mediaPath != null -> {
                { LocalExercisePlatformUi.current.ListThumbnail(exercise.mediaPath, onThumbnailClick, null) }
            }
            // A list with pictures: one without its own keeps the muscle shape, as big as a picture so names line up
            showThumbnail -> { { CategoryAvatar(exercise.categoria, category, size = THUMBNAIL_SIZE) } }
            selectionNumber != null -> { { SelectionNumberBadge(selectionNumber) } }
            else -> { { CategoryAvatar(exercise.categoria, category) } }
        },
        shape = shape,
        isCustom = exercise.id >= ExerciseEntity.FIRST_CUSTOM_ID,
        isFavorite = exercise.isFavorite,
        containerColor = when {
            selectionNumber != null -> Primary.copy(alpha = 0.16f)
            isSelected -> Primary.copy(alpha = 0.1f)
            else -> SurfaceContainerHigh
        },
        badges = {
            when {
                isSelected -> PrescriptionPill(
                    text = stringResource(Res.string.exercise_picked_badge).uppercaseUi(),
                    containerColor = Primary,
                    contentColor = OnPrimary,
                    emphasized = true
                )
                isCurrent -> PrescriptionPill(text = stringResource(Res.string.current_badge).uppercaseUi(), containerColor = Surface)
            }
        },
        trailing = when {
            onPastTimesClick != null -> {
                {
                    IconButton(onClick = onPastTimesClick) {
                        Icon(Icons.Rounded.History, contentDescription = stringResource(Res.string.past_time_title), tint = Primary)
                    }
                }
            }
            onInfoClick != null -> { { ExerciseInfoButton(onClick = onInfoClick) } }
            else -> null
        }
    )
}

/** The size of a picture in a list row ([ExercisePlatformUi.ListThumbnail]); a muscle shape in its place takes the same. */
private val THUMBNAIL_SIZE = 56.dp
