package com.emanuel5014.trainable.ui.screens.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.local.relation.TagWithUsage
import com.emanuel5014.trainable.domain.journal.RatingBucket
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.journal_bucket_high
import com.emanuel5014.trainable.sharedui.resources.journal_bucket_low
import com.emanuel5014.trainable.sharedui.resources.journal_bucket_mid
import com.emanuel5014.trainable.sharedui.resources.journal_filter_remove_cd
import com.emanuel5014.trainable.sharedui.resources.journal_filter_with_note
import com.emanuel5014.trainable.sharedui.resources.journal_not_rated
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.redesignPress
import com.emanuel5014.trainable.ui.util.DateFormatter
import org.jetbrains.compose.resources.stringResource

private class ActiveFilter(val key: String, val label: String, val withoutIt: HistoryFilters)

/**
 * One removable chip per active filter, above the list, so what narrows the history is always in sight and a tap away
 * from being undone. Shows nothing when no filter is active. [planName] names the routine filter.
 */
@Composable
fun ActiveFiltersBar(
    filters: HistoryFilters,
    planName: String?,
    tags: List<TagWithUsage>,
    journalEnabled: Boolean,
    onFiltersChange: (HistoryFilters) -> Unit,
    colors: RedesignColors,
    modifier: Modifier = Modifier
) {
    if (!filters.isActive(journalEnabled)) return

    val bucketLabels = mapOf(
        RatingBucket.LOW to stringResource(Res.string.journal_bucket_low),
        RatingBucket.MID to stringResource(Res.string.journal_bucket_mid),
        RatingBucket.HIGH to stringResource(Res.string.journal_bucket_high),
        RatingBucket.UNRATED to stringResource(Res.string.journal_not_rated)
    )
    val withNoteLabel = stringResource(Res.string.journal_filter_with_note)

    val active = buildList {
        if ((filters.planId != null || filters.groupId != null) && planName != null) {
            add(ActiveFilter("plan", planName, filters.anyRoutine()))
        }
        if (filters.startDate != null || filters.endDate != null) {
            val label = listOfNotNull(filters.startDate, filters.endDate).joinToString(" – ") { DateFormatter.formatShort(it) }
            add(ActiveFilter("dates", label, filters.copy(startDate = null, endDate = null)))
        }
        if (journalEnabled) {
            val journal = filters.journal
            tags.filter { it.id in journal.tagIds }.forEach { tag ->
                add(ActiveFilter("tag_${tag.id}", tag.name, filters.copy(journal = journal.copy(tagIds = journal.tagIds - tag.id))))
            }
            journal.ratingBuckets.sortedBy { it.ordinal }.forEach { bucket ->
                add(
                    ActiveFilter(
                        "bucket_${bucket.name}",
                        bucketLabels.getValue(bucket),
                        filters.copy(journal = journal.copy(ratingBuckets = journal.ratingBuckets - bucket))
                    )
                )
            }
            if (journal.onlyWithNote) {
                add(ActiveFilter("note", withNoteLabel, filters.copy(journal = journal.copy(onlyWithNote = false))))
            }
        }
    }

    LazyRow(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = Redesign.Margin),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(active, key = { it.key }) { filter ->
            // Material's chips keep their tight corners; Ritmo's are pills
            val shape = if (colors.material) RoundedCornerShape(8.dp) else CircleShape
            val remove = stringResource(Res.string.journal_filter_remove_cd, filter.label)
            Row(
                modifier = Modifier
                    .height(Redesign.TopControl)
                    .clip(shape)
                    .background(if (colors.material) colors.done else colors.action)
                    .redesignPress(role = Role.Button, onClickLabel = remove) { onFiltersChange(filter.withoutIt) }
                    .padding(start = 16.dp, end = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val ink = if (colors.material) colors.onDone else colors.onAction
                Text(
                    filter.label, fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight(650), color = ink,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 260.dp)
                )
                Icon(Icons.Rounded.Close, contentDescription = null, tint = ink, modifier = Modifier.size(18.dp))
            }
        }
    }
}
