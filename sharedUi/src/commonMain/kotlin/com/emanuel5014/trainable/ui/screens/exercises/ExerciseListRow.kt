package com.emanuel5014.trainable.ui.screens.exercises

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.custom
import com.emanuel5014.trainable.sharedui.resources.exercise_deleted_badge
import com.emanuel5014.trainable.sharedui.resources.exercise_favorite_marker
import com.emanuel5014.trainable.ui.components.LocalExercisePlatformUi
import com.emanuel5014.trainable.ui.redesign.SmallBadge
import com.emanuel5014.trainable.ui.redesign.redesignPress
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import org.jetbrains.compose.resources.stringResource

/**
 * A row of the exercises page: the thumbnail (its own click: open the media or add one), the name, the category with the
 * type of equipment, and a pill for a custom or a hidden exercise. The rest of the row opens the detail. No button sits
 * beside the text, so a long name keeps its room on a small screen. With [mediaAction] false the thumbnail is only a
 * picture, for a list where the whole row opens the detail (the hidden exercises). A favorite shows a small star before
 * the category: a sign, not a button, since the star is changed in the detail.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExerciseListRow(
    name: String,
    category: String,
    mediaFile: String?,
    isCustom: Boolean,
    isHidden: Boolean,
    onThumbnailClick: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    mediaAction: Boolean = true,
    isFavorite: Boolean = false,
    /** The type of equipment, shown after the category ([com.emanuel5014.trainable.ui.components.exerciseRowEquipment]). */
    equipment: String? = null
) {
    val mediaUi = LocalExercisePlatformUi.current
    val colors = rememberRedesignColors()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .redesignPress(role = Role.Button, onClick = onClick)
            .heightIn(min = 64.dp)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Still images only: a long list of GIFs would animate all at once
        if (mediaAction) mediaUi.MediaSlot(fileName = mediaFile, onOpen = onThumbnailClick, onAdd = onThumbnailClick, size = 40.dp, playing = false)
        else mediaUi.ListThumbnail(fileName = mediaFile, onClick = null, size = 40.dp)
        Column(Modifier.weight(1f).alpha(if (isHidden) 0.7f else 1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(name, fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp), itemVerticalAlignment = Alignment.CenterVertically
            ) {
                if (isFavorite) Icon(
                    Icons.Rounded.Star, contentDescription = stringResource(Res.string.exercise_favorite_marker), tint = colors.accent,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    buildAnnotatedString {
                        append(category)
                        if (equipment != null) {
                            append(" \u00B7 ")
                            withStyle(SpanStyle(color = colors.on, fontWeight = FontWeight.Bold)) { append(equipment) }
                        }
                    },
                    fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, color = colors.onVariant
                )
                if (isCustom) SmallBadge(stringResource(Res.string.custom), colors)
                if (isHidden) SmallBadge(stringResource(Res.string.exercise_deleted_badge), colors)
            }
        }
    }
}
