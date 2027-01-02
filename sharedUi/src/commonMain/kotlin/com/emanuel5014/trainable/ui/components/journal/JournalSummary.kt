package com.emanuel5014.trainable.ui.components.journal

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.local.entity.SessionTagEntity
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.journal_edit
import com.emanuel5014.trainable.sharedui.resources.journal_row_empty
import com.emanuel5014.trainable.sharedui.resources.journal_row_title
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.SheetRoundButton
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.theme.OnSurfaceVariant
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.stringResource

/** Tags shown on a collapsed card before they fold into a "+N". */
private const val VISIBLE_TAGS = 2

/** Whether a workout has anything in its journal to show. */
fun journalHasContent(rating: Int?, tags: List<SessionTagEntity>, note: String?): Boolean =
    rating != null || tags.isNotEmpty() || !note.isNullOrBlank()

/**
 * The journal of a workout on a collapsed history card: the rating, up to two tags (then "+N") and the first line of
 * the note. It draws nothing when there is nothing to show, so workouts without a journal look as they always did.
 * Tapping a tag hands its id to [onTagClick].
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JournalSummaryLine(
    rating: Int?,
    tags: List<SessionTagEntity>,
    note: String?,
    onTagClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (!journalHasContent(rating, tags, note)) return

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (rating != null || tags.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (rating != null) RatingPill(rating)
                tags.take(VISIBLE_TAGS).forEach { tag ->
                    TagBadge(
                        name = tag.name,
                        colorIndex = tag.colorIndex,
                        customColor = tag.customColor,
                        modifier = Modifier.clip(CircleShape).clickable { onTagClick(tag.id) }
                    )
                }
                if (tags.size > VISIBLE_TAGS) TagBadge(name = "+${tags.size - VISIBLE_TAGS}", colorIndex = 4, customColor = null)
            }
        }
        val firstLine = note?.lineSequence()?.map { it.trim() }?.firstOrNull { it.isNotEmpty() }
        if (firstLine != null) {
            Text(
                text = firstLine,
                style = MaterialTheme.typography.bodySmall,
                fontStyle = FontStyle.Italic,
                color = OnSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * The whole journal of an opened workout: stars, every tag, the full note, and a pencil that opens the journal sheet
 * (with nothing in the journal yet, a prompt to start one).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JournalDetail(
    rating: Int?,
    tags: List<SessionTagEntity>,
    note: String?,
    onTagClick: (Int) -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = rememberRedesignColors()
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(colors.rowBackground).padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(32.dp).background(colors.pick, CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.AutoMirrored.Rounded.Notes, contentDescription = null, tint = colors.onPick, modifier = Modifier.size(18.dp))
            }
            Text(
                stringResource(Res.string.journal_row_title), fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on,
                modifier = Modifier.weight(1f)
            )
            SheetRoundButton(Icons.Outlined.Edit, stringResource(Res.string.journal_edit), colors, size = Redesign.TopControl, onClick = onEdit)
        }
        val inset = Modifier.padding(horizontal = 6.dp)
        if (!journalHasContent(rating, tags, note)) Text(
            stringResource(Res.string.journal_row_empty), fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium, color = colors.onVariant, modifier = inset
        )
        if (rating != null) RatingStars(rating = rating, onRatingChange = {}, modifier = inset, readOnly = true)
        if (tags.isNotEmpty()) FlowRow(inset, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            tags.forEach { tag ->
                TagBadge(tag.name, tag.colorIndex, tag.customColor, Modifier.clip(CircleShape).clickable { onTagClick(tag.id) }, large = true)
            }
        }
        if (!note.isNullOrBlank()) Text(
            note, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, color = colors.on, modifier = inset
        )
    }
}
