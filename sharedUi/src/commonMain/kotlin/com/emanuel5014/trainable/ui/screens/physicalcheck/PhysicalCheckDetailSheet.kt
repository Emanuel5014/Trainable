package com.emanuel5014.trainable.ui.screens.physicalcheck

import androidx.compose.foundation.pager.PageSize
import com.emanuel5014.trainable.ui.redesign.bleed
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SyncAlt
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.local.entity.PhysicalCheckEntity
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.delete
import com.emanuel5014.trainable.sharedui.resources.edit
import com.emanuel5014.trainable.sharedui.resources.physical_check_add_photos
import com.emanuel5014.trainable.sharedui.resources.physical_check_compare_with
import com.emanuel5014.trainable.sharedui.resources.physical_check_photos
import com.emanuel5014.trainable.sharedui.resources.physical_check_since_last
import com.emanuel5014.trainable.sharedui.resources.physical_check_weight
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignSheet
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.SheetRoundButton
import com.emanuel5014.trainable.ui.redesign.SheetTitle
import com.emanuel5014.trainable.ui.redesign.redesignButton
import com.emanuel5014.trainable.ui.redesign.redesignPress
import com.emanuel5014.trainable.ui.util.fullDate
import org.jetbrains.compose.resources.stringResource

/** The photos of the sheet: portrait, with the next one peeking in. */
private val PageShape = RoundedCornerShape(28.dp)
private val PageWidth = 270.dp

/**
 * One check opened from the list: the photos in a row that ends with the tile that adds more, the numbers, the note
 * and the way into comparing it with another check. Edit and delete are here only when swipe actions are off.
 */
@Composable
internal fun PhysicalCheckDetailSheet(
    check: PhysicalCheckEntity,
    weightChangeKg: Float?,
    weightUnit: String,
    model: PhysicalCheckModel,
    colors: RedesignColors,
    showEditDelete: Boolean,
    canCompare: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onCompare: () -> Unit,
    onAddPhotos: () -> Unit,
    onOpenPhoto: (filenames: List<String>, index: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val photos = remember(check.fotoFilenames) { check.photoFilenames() }
    RedesignSheet(
        colors = colors,
        onDismiss = onDismiss,
        header = { SheetTitle(fullDate(check.timestamp).replaceFirstChar { it.uppercase() }, colors) },
        footer = if (!showEditDelete) null else ({
            SheetRoundButton(Icons.Rounded.Delete, stringResource(Res.string.delete), colors, danger = true, onClick = onDelete)
            SheetButton(stringResource(Res.string.edit), colors, Modifier.weight(1f), icon = Icons.Rounded.Edit, main = true, onClick = onEdit)
        })
    ) {
        PhotoPager(photos, model, colors, onOpenPhoto, onAddPhotos)

        // Weight and change only when the check has a weight
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            check.peso?.let { peso ->
                CheckFigure(stringResource(Res.string.physical_check_weight), formatBodyWeight(peso, weightUnit), colors)
                if (weightChangeKg != null) CheckFigure(
                    stringResource(Res.string.physical_check_since_last), formatWeightChange(weightChangeKg, weightUnit), colors, colors.weightChange(weightChangeKg)
                )
            }
            CheckFigure(stringResource(Res.string.physical_check_photos), photos.size.toString(), colors)
        }

        check.note?.takeIf { it.isNotBlank() }?.let { note ->
            Text(
                note, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, color = colors.on,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(colors.rowBackground).padding(horizontal = 16.dp, vertical = 14.dp)
            )
        }

        if (canCompare) SheetButton(
            stringResource(Res.string.physical_check_compare_with), colors, Modifier.align(Alignment.CenterHorizontally).padding(top = 4.dp),
            icon = Icons.Rounded.SyncAlt, onClick = onCompare
        )
    }
}

@Composable
private fun PhotoPager(photos: List<String>, model: PhysicalCheckModel, colors: RedesignColors, onOpenPhoto: (List<String>, Int) -> Unit, onAddPhotos: () -> Unit) {
    if (photos.isEmpty()) {
        AddPhotoTile(colors, Modifier.fillMaxWidth().height(160.dp), PageShape, onAddPhotos)
        return
    }
    HorizontalPager(
        state = rememberPagerState { photos.size + 1 },
        modifier = Modifier.fillMaxWidth().bleed(20.dp),
        contentPadding = PaddingValues(horizontal = 20.dp),
        pageSize = PageSize.Fixed(PageWidth),
        pageSpacing = 8.dp,
        beyondViewportPageCount = 1,
        // No stretch at the first and last photo: with few pages every drag hit an edge and sprang back
        overscrollEffect = null
    ) { page ->
        val tile = Modifier.fillMaxWidth().aspectRatio(0.75f)
        if (page < photos.size) Box(tile.clip(PageShape).redesignPress(role = Role.Image) { onOpenPhoto(photos, page) }) {
            DecryptedImage(photos[page], model, Modifier.fillMaxSize())
        } else AddPhotoTile(colors, tile, PageShape, onAddPhotos)
    }
}

/** The place of a photo that is not there yet. */
@Composable
private fun AddPhotoTile(colors: RedesignColors, modifier: Modifier, shape: Shape, onClick: () -> Unit) = Column(
    modifier.redesignButton(shape, colors.track, onClick = onClick).padding(8.dp),
    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
) {
    Icon(Icons.Rounded.AddAPhoto, contentDescription = null, tint = colors.on, modifier = Modifier.size(26.dp))
    Text(stringResource(Res.string.physical_check_add_photos), fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = colors.on)
}

/** A number of the check with its name over it. */
@Composable
private fun RowScope.CheckFigure(label: String, value: String, colors: RedesignColors, ink: Color = colors.on) = Column(
    Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(22.dp)).background(colors.rowBackground).padding(horizontal = 14.dp, vertical = 12.dp)
        .semantics(mergeDescendants = true) {}
) {
    Text(label, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, color = colors.onVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    // "78,4 kg": the number large, its unit after it
    val number = value.substringBefore(' ')
    val unit = value.substringAfter(' ', "")
    Text(
        buildAnnotatedString {
            append(number)
            if (unit.isNotEmpty()) withStyle(SpanStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colors.onVariant)) { append("\u2009$unit") }
        },
        fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.ExtraBold, color = ink, maxLines = 1, softWrap = false
    )
}
