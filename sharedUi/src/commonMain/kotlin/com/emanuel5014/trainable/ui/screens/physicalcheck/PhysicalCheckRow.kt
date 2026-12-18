package com.emanuel5014.trainable.ui.screens.physicalcheck

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.local.entity.PhysicalCheckEntity
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.delete
import com.emanuel5014.trainable.sharedui.resources.edit
import com.emanuel5014.trainable.sharedui.resources.physical_check_count
import com.emanuel5014.trainable.sharedui.resources.physical_check_photo_count
import com.emanuel5014.trainable.ui.components.ShrinkSwipeBox
import com.emanuel5014.trainable.ui.components.quickSwipeDanger
import com.emanuel5014.trainable.ui.components.quickSwipePrimary
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.pressShrink
import com.emanuel5014.trainable.ui.redesign.redesignClick
import com.emanuel5014.trainable.ui.redesign.rememberRedesignPress
import com.emanuel5014.trainable.ui.screens.settings.ChoiceDot
import com.emanuel5014.trainable.ui.util.fullDate
import com.emanuel5014.trainable.ui.util.monthName
import com.emanuel5014.trainable.ui.util.shortDayName
import com.emanuel5014.trainable.ui.util.shortMonthName
import kotlin.time.Instant
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** The colour a weight change is written in: a loss in the theme's, a gain or no change in the quiet one. */
internal fun RedesignColors.weightChange(kg: Float): Color = if (kg < -0.05f) accent else onVariant

/** From the edge of a check's card to its text: the cover and the room around it. */
internal val CheckTextInset = 72.dp

/** One check of a month's card: its first photo, the day, the weight with how it moved, the photos and the note. */
@Composable
internal fun PhysicalCheckRow(
    check: PhysicalCheckEntity,
    weightChangeKg: Float?,
    colors: RedesignColors,
    weightUnit: String,
    languageCode: String,
    model: PhysicalCheckModel,
    /** Null out of the selection mode. */
    selected: Boolean?,
    onSwipeEdit: (() -> Unit)?,
    onSwipeDelete: (() -> Unit)?,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val photos = remember(check.fotoFilenames) { check.photoFilenames() }
    val date = remember(check.timestamp) { Instant.fromEpochMilliseconds(check.timestamp).toLocalDateTime(TimeZone.currentSystemDefault()) }
    val dayName = remember(date.dayOfWeek, languageCode) { shortDayName(date.dayOfWeek) }
    val monthShort = remember(date.month, languageCode) { shortMonthName(date.month.ordinal + 1) }
    val spokenDate = remember(check.timestamp, languageCode) { fullDate(check.timestamp) }
    val press = rememberRedesignPress()
    val lit by animateFloatAsState(if (selected == true) 1f else 0f, tween(RedesignMotion.CLOSE), label = "picked")
    val light = colors.track
    ShrinkSwipeBox(
        startToEnd = if (onSwipeEdit != null) quickSwipePrimary(Icons.Rounded.Edit, stringResource(Res.string.edit)) else null,
        endToStart = if (onSwipeDelete != null) quickSwipeDanger(Icons.Rounded.Delete, stringResource(Res.string.delete)) else null,
        onSwiped = { direction ->
            when (direction) {
                SwipeToDismissBoxValue.StartToEnd -> onSwipeEdit?.invoke()
                SwipeToDismissBoxValue.EndToStart -> onSwipeDelete?.invoke()
                SwipeToDismissBoxValue.Settled -> {}
            }
        },
        radius = 24.dp,
        // The month's card is the body of its rows
        surface = {}
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind { drawRect(light, alpha = lit) }
                .redesignClick(press, onLongClickLabel = null, onLongClick = onLongClick, onClick = onClick)
                .then(if (selected != null) Modifier.semantics { this.selected = selected } else Modifier)
                .pressShrink(press)
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PhysicalCheckCover(photos.firstOrNull(), model, colors, Modifier.size(width = 48.dp, height = 64.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "${date.day} $monthShort \u00B7 $dayName", fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.ExtraBold, color = colors.on,
                    maxLines = 1, modifier = Modifier.semantics { contentDescription = spokenDate }
                )
                check.peso?.let { peso ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            formatBodyWeight(peso, weightUnit), fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on, maxLines = 1
                        )
                        if (weightChangeKg != null) Text(
                            formatWeightChange(weightChangeKg, weightUnit), fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.ExtraBold,
                            color = colors.weightChange(weightChangeKg), maxLines = 1
                        )
                    }
                }
                val details = buildList {
                    if (photos.isNotEmpty()) add(pluralStringResource(Res.plurals.physical_check_photo_count, photos.size, photos.size))
                    check.note?.takeIf { it.isNotBlank() }?.let { add(it.replace('\n', ' ')) }
                }
                if (details.isNotEmpty()) Text(
                    details.joinToString(" \u00B7 "), fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, color = colors.onVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
            if (selected != null) ChoiceDot(selected, colors)
        }
    }
}

/** The first photo of a check; an icon when it has none. */
@Composable
internal fun PhysicalCheckCover(filename: String?, model: PhysicalCheckModel, colors: RedesignColors, modifier: Modifier = Modifier) = Box(
    modifier.clip(RoundedCornerShape(16.dp)).background(colors.track), contentAlignment = Alignment.Center
) {
    if (filename != null) DecryptedImage(filename, model, Modifier.fillMaxSize())
    else Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = colors.onVariant, modifier = Modifier.size(20.dp))
}

/** What stands over a month's card: its name (with the year when not this one), its checks and how the weight moved. */
@Composable
internal fun monthLine(month: PhysicalCheckMonth, weightUnit: String, currentYear: Int, languageCode: String): String {
    val name = remember(month.month, languageCode) { monthName(month.month) }.replaceFirstChar { it.uppercase() }
    val count = month.checks.size
    return listOfNotNull(
        name + if (month.year != currentYear) " ${month.year}" else "",
        pluralStringResource(Res.plurals.physical_check_count, count, count),
        month.weightChangeKg?.let { formatWeightChange(it, weightUnit) }
    ).joinToString(" \u00B7 ")
}
