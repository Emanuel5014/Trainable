package com.emanuel5014.trainable.ui.screens.workout

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.local.entity.ExerciseEntity
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.cardio_start_all
import com.emanuel5014.trainable.sharedui.resources.cardio_start_text
import com.emanuel5014.trainable.sharedui.resources.cardio_start_title
import com.emanuel5014.trainable.sharedui.resources.suggested
import com.emanuel5014.trainable.ui.components.cardioSetValueText
import com.emanuel5014.trainable.ui.components.PastTime
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.SheetLabel
import com.emanuel5014.trainable.ui.redesign.pageGroup
import com.emanuel5014.trainable.ui.redesign.redesignPress
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.data.ExerciseTranslations
import org.jetbrains.compose.resources.stringResource

/** A cardio to propose, with the [last] time it was done; null when it never was. */
data class SuggestedCardio(val exercise: ExerciseEntity, val last: PastTime.Cardio?)

/**
 * "What are you doing today?": what a workout started with "Cardio" shows first. The cardio done lately with what was
 * done then, then every one of the library; the one tapped starts at once. [suggested] is null until it is read.
 */
@Composable
internal fun CardioStart(
    suggested: List<SuggestedCardio>?,
    exercises: List<ExerciseEntity>,
    /** When each exercise was last done, by id. */
    lastDone: Map<Int, Long>,
    languageCode: String,
    onPick: (ExerciseEntity) -> Unit,
    modifier: Modifier = Modifier,
    bottomInset: Dp = 0.dp
) {
    val colors = rememberRedesignColors()
    val all = remember(exercises, languageCode) {
        exercises.filter { !it.isDeleted && it.categoria.equals("Cardio", ignoreCase = true) }
            .map { it to ExerciseTranslations.translate(it.nome, languageCode) }
            .sortedBy { (_, name) -> name.lowercase() }
    }
    // Nothing until it is all read, so the list does not change under the finger
    if (suggested == null) return
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = Redesign.Margin, end = Redesign.Margin, top = 4.dp, bottom = 24.dp + bottomInset)
    ) {
        item(key = "header") {
            Column(Modifier.padding(bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    stringResource(Res.string.cardio_start_title), fontSize = 32.sp, lineHeight = 37.sp, fontWeight = FontWeight.Medium,
                    letterSpacing = (-0.9).sp, color = colors.on, modifier = Modifier.semantics { heading() }
                )
                Text(
                    stringResource(Res.string.cardio_start_text), fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium,
                    color = colors.on.copy(alpha = 0.7f)
                )
            }
        }
        if (suggested.isNotEmpty()) {
            item(key = "label-suggested") { SheetLabel(stringResource(Res.string.suggested), colors, Modifier.padding(top = 14.dp, bottom = 8.dp)) }
            pageGroup(suggested, { "suggested-${it.exercise.id}" }, colors, inset = 60.dp) { cardio ->
                val last = cardio.last?.let { time -> "${daysAgoText(time.timestamp)} · ${time.sets.map { cardioSetValueText(it) }.joinToString(" · ")}" }
                CardioRow(ExerciseTranslations.translate(cardio.exercise.nome, languageCode), last, colors) { onPick(cardio.exercise) }
            }
        }
        item(key = "label-all") { SheetLabel(stringResource(Res.string.cardio_start_all), colors, Modifier.padding(top = 22.dp, bottom = 8.dp)) }
        pageGroup(all, { (exercise, _) -> "all-${exercise.id}" }, colors, inset = 60.dp) { (exercise, name) ->
            CardioRow(name, lastDone[exercise.id]?.let { daysAgoText(it) }, colors) { onPick(exercise) }
        }
    }
}

@Composable
private fun CardioRow(name: String, detail: String?, colors: RedesignColors, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .redesignPress(role = Role.Button, onClick = onClick)
            .heightIn(min = 64.dp)
            .padding(start = 12.dp, end = 14.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(Modifier.size(36.dp).background(colors.tile, CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.AutoMirrored.Rounded.DirectionsRun, contentDescription = null, tint = colors.onTile, modifier = Modifier.size(20.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(name, fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold, color = colors.on, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (detail != null) Text(
                detail, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold, color = colors.onVariant, maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.onVariant, modifier = Modifier.size(22.dp))
    }
}
