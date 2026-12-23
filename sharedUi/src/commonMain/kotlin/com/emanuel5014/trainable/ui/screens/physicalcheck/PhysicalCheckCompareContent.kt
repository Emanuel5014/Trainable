package com.emanuel5014.trainable.ui.screens.physicalcheck

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.emanuel5014.trainable.ui.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.local.entity.PhysicalCheckEntity
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.physical_check_after
import com.emanuel5014.trainable.sharedui.resources.physical_check_before
import com.emanuel5014.trainable.sharedui.resources.physical_check_compare_title
import com.emanuel5014.trainable.sharedui.resources.physical_check_in_days
import com.emanuel5014.trainable.sharedui.resources.physical_check_same_day
import com.emanuel5014.trainable.sharedui.resources.physical_check_side_by_side
import com.emanuel5014.trainable.sharedui.resources.physical_check_slider_mode
import com.emanuel5014.trainable.sharedui.resources.physical_check_title
import com.emanuel5014.trainable.ui.components.GymLoadingIndicator
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignSwitch
import com.emanuel5014.trainable.ui.screens.settings.SettingsPage
import com.emanuel5014.trainable.ui.screens.settings.settingsColors
import com.emanuel5014.trainable.ui.util.shortMonthName
import kotlin.time.Instant
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Two checks side by side in time: the photos in one card (a slider over each other, or next to each other), then
 * what changed (weight and days) and, when a check has several photos, the strips to pick which ones.
 */
@Composable
fun PhysicalCheckCompareContent(
    checkId1: Int,
    checkId2: Int,
    onNavigateBack: () -> Unit,
    viewModel: PhysicalCheckModel
) {
    // The photos are behind the same locks as the list (they come back on top after the app was in the background)
    PhysicalCheckGate(viewModel, onNavigateBack) {
        SettingsPage(
            stringResource(Res.string.physical_check_compare_title), onNavigateBack, eyebrow = stringResource(Res.string.physical_check_title)
        ) { CompareBody(checkId1, checkId2, viewModel) }
    }
}

@Composable
private fun ColumnScope.CompareBody(checkId1: Int, checkId2: Int, model: PhysicalCheckModel) {
    val checks by model.checks.collectAsState()
    val weightUnit by model.weightUnit.collectAsState()
    val colors = settingsColors()
    val (older, newer) = remember(checks, checkId1, checkId2) {
        checks.filter { it.id == checkId1 || it.id == checkId2 }.sortedBy { it.timestamp }.takeIf { it.size == 2 }
    } ?: return Box(Modifier.fillMaxWidth().height(300.dp), contentAlignment = Alignment.Center) { GymLoadingIndicator() }

    val olderPhotos = remember(older.fotoFilenames) { older.photoFilenames() }
    val newerPhotos = remember(newer.fotoFilenames) { newer.photoFilenames() }
    var olderPhoto by remember(olderPhotos) { mutableStateOf(olderPhotos.firstOrNull()) }
    var newerPhoto by remember(newerPhotos) { mutableStateOf(newerPhotos.firstOrNull()) }
    var useSlider by remember { mutableStateOf(true) }

    RedesignSwitch(
        listOf(true to stringResource(Res.string.physical_check_slider_mode), false to stringResource(Res.string.physical_check_side_by_side)),
        useSlider, { useSlider = it }, colors, onPage = true
    )

    val before = stringResource(Res.string.physical_check_before)
    val after = stringResource(Res.string.physical_check_after)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.clip(RoundedCornerShape(32.dp)).background(colors.cardMid).padding(10.dp)) {
            Box(Modifier.fillMaxWidth().aspectRatio(0.75f).clip(RoundedCornerShape(22.dp))) {
                if (useSlider && olderPhoto != null && newerPhoto != null) BeforeAfterSlider(
                    before = { StagePhoto(olderPhoto, model) },
                    after = { StagePhoto(newerPhoto, model) },
                    beforeLabel = { StageLabel(before) },
                    afterLabel = { StageLabel(after) }
                ) else Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Box(Modifier.weight(1f).fillMaxHeight()) {
                        StagePhoto(olderPhoto, model)
                        StageLabel(before, Modifier.align(Alignment.TopStart).padding(10.dp))
                    }
                    Box(Modifier.weight(1f).fillMaxHeight()) {
                        StagePhoto(newerPhoto, model)
                        StageLabel(after, Modifier.align(Alignment.TopEnd).padding(10.dp))
                    }
                }
            }
        }

        ChangeSummary(older, newer, weightUnit, colors)

        if (olderPhotos.size > 1 || newerPhotos.size > 1) Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PhotoStrip(olderPhotos, olderPhoto, model, colors, Modifier.weight(1f)) { olderPhoto = it }
            PhotoStrip(newerPhotos, newerPhoto, model, colors, Modifier.weight(1f)) { newerPhoto = it }
        }
    }
}

/** A photo to look at whole: what its shape leaves free is black. */
@Composable
private fun StagePhoto(filename: String?, model: PhysicalCheckModel) = Box(Modifier.fillMaxSize().background(Color.Black)) {
    if (filename != null) DecryptedImage(filename, model, Modifier.fillMaxSize(), ContentScale.Fit)
}

@Composable
private fun StageLabel(text: String, modifier: Modifier = Modifier) = Text(
    text, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, maxLines = 1,
    modifier = modifier.background(Color.Black.copy(alpha = 0.6f), CircleShape).padding(horizontal = 12.dp, vertical = 6.dp)
)

/** Before and after with their dates and weights, and in the middle how much changed in how many days. */
@Composable
private fun ChangeSummary(older: PhysicalCheckEntity, newer: PhysicalCheckEntity, weightUnit: String, colors: RedesignColors) {
    val days = remember(older.timestamp, newer.timestamp) { daysBetween(older.timestamp, newer.timestamp, TimeZone.currentSystemDefault()) }
    val from = older.peso
    val to = newer.peso
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(colors.cardMid).padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically
    ) {
        CheckSide(stringResource(Res.string.physical_check_before), older, weightUnit, colors, Alignment.Start)
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (from != null && to != null) Text(
                formatWeightChange(to - from, weightUnit), fontSize = 26.sp, lineHeight = 32.sp, fontWeight = FontWeight.ExtraBold,
                color = colors.weightChange(to - from), maxLines = 1
            )
            Text(
                if (days == 0) stringResource(Res.string.physical_check_same_day) else pluralStringResource(Res.plurals.physical_check_in_days, days, days),
                fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, color = colors.onVariant, textAlign = TextAlign.Center
            )
        }
        CheckSide(stringResource(Res.string.physical_check_after), newer, weightUnit, colors, Alignment.End)
    }
}

@Composable
private fun RowScope.CheckSide(label: String, check: PhysicalCheckEntity, weightUnit: String, colors: RedesignColors, alignment: Alignment.Horizontal) {
    val date = remember(check.timestamp) { Instant.fromEpochMilliseconds(check.timestamp).toLocalDateTime(TimeZone.currentSystemDefault()) }
    Column(Modifier.weight(1f), horizontalAlignment = alignment) {
        Text(label, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, color = colors.onVariant, maxLines = 1)
        Text(
            "${date.day} ${shortMonthName(date.month.ordinal + 1)} ${date.year}", fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Bold,
            color = colors.on, maxLines = 1, softWrap = false
        )
        check.peso?.let {
            Text(formatBodyWeight(it, weightUnit), fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold, color = colors.on, maxLines = 1)
        }
    }
}

/** The photos of one check, to pick the one that is compared; empty space when it has only one. */
@Composable
private fun PhotoStrip(photos: List<String>, selected: String?, model: PhysicalCheckModel, colors: RedesignColors, modifier: Modifier, onSelect: (String) -> Unit) =
    Box(modifier) {
        if (photos.size > 1) Row(Modifier.horizontalScroll(rememberScrollState()).selectableGroup(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            photos.forEach { photo ->
                val shape = RoundedCornerShape(14.dp)
                val on = photo == selected
                Box(
                    Modifier.size(width = 48.dp, height = 64.dp).clip(shape)
                        .selectable(on, role = Role.RadioButton) { onSelect(photo) }
                        .then(if (on) Modifier.border(3.dp, colors.accent, shape) else Modifier)
                ) { DecryptedImage(photo, model, Modifier.fillMaxSize()) }
            }
        }
    }
