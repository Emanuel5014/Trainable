package com.emanuel5014.trainable.ui.components.journal

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.local.entity.SessionTagEntity
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.journal_row_empty
import com.emanuel5014.trainable.sharedui.resources.journal_row_title
import com.emanuel5014.trainable.ui.redesign.RedesignCard
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.stringResource

/**
 * The journal of a workout as one row, "★ 4 · Home gym · With a friend" and the start of the note, or a prompt to add one
 * when there is nothing yet. Tapping it opens the journal sheet.
 */
@Composable
fun JournalRow(
    rating: Int?,
    tags: List<SessionTagEntity>,
    note: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = rememberRedesignColors()
    val summary = listOfNotNull(rating?.let { "★ $it" }) + tags.map { it.name }
    RedesignCard(colors.cardMid, modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp), onClick = onClick) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).background(colors.pick, CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.AutoMirrored.Rounded.Notes, contentDescription = null, tint = colors.onPick, modifier = Modifier.size(20.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(Res.string.journal_row_title), fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on)
                @Composable
                fun line(text: String) = Text(
                    text, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium, color = colors.onVariant,
                    maxLines = 2, overflow = TextOverflow.Ellipsis
                )
                if (summary.isNotEmpty()) line(summary.joinToString(" · "))
                if (!note.isNullOrBlank()) line(note)
                if (!journalHasContent(rating, tags, note)) line(stringResource(Res.string.journal_row_empty))
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.onVariant, modifier = Modifier.size(22.dp))
        }
    }
}
