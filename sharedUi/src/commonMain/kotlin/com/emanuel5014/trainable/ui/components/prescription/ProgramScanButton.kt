package com.emanuel5014.trainable.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.emanuel5014.trainable.ui.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.emanuel5014.trainable.data.ai.ScannedProgram
import com.emanuel5014.trainable.domain.prescription.IntensityType
import com.emanuel5014.trainable.domain.prescription.LoadCalculator
import com.emanuel5014.trainable.domain.prescription.PrescriptionBlock
import com.emanuel5014.trainable.domain.prescription.PrescriptionFormatter
import com.emanuel5014.trainable.domain.prescription.PrescriptionLabels
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.ai_program_found_max
import com.emanuel5014.trainable.sharedui.resources.ai_program_import_count
import com.emanuel5014.trainable.sharedui.resources.ai_program_not_matched
import com.emanuel5014.trainable.sharedui.resources.ai_program_other_exercises
import com.emanuel5014.trainable.sharedui.resources.ai_program_review_hint
import com.emanuel5014.trainable.sharedui.resources.ai_program_review_pick_week
import com.emanuel5014.trainable.sharedui.resources.ai_program_review_summary
import com.emanuel5014.trainable.sharedui.resources.ai_program_review_title
import com.emanuel5014.trainable.sharedui.resources.ai_program_save_max_short
import com.emanuel5014.trainable.sharedui.resources.ai_program_scan_button
import com.emanuel5014.trainable.sharedui.resources.ai_program_scan_desc
import com.emanuel5014.trainable.sharedui.resources.ai_program_scan_title
import com.emanuel5014.trainable.sharedui.resources.cancel
import com.emanuel5014.trainable.sharedui.resources.week_n
import com.emanuel5014.trainable.ui.components.shared.ScanConsentDialog
import com.emanuel5014.trainable.ui.redesign.RedesignChip
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignSheet
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.SheetRows
import com.emanuel5014.trainable.ui.redesign.SheetTitle
import com.emanuel5014.trainable.ui.redesign.SheetToggleRow
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.screens.routines.ProgramScanModel
import com.emanuel5014.trainable.ui.screens.routines.ProgramScanState
import com.emanuel5014.trainable.ui.screens.routines.ScanProgressOverlay
import com.emanuel5014.trainable.ui.screens.routines.ScanSourceSheet
import com.emanuel5014.trainable.util.sortedByKeys
import org.jetbrains.compose.resources.stringResource

/** The advanced editor's program scan, from choosing a photo through applying the selected weeks. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <Metrics> ProgramScanButton(
    model: ProgramScanModel<Metrics>,
    exerciseName: String?,
    singleWeek: Boolean,
    currentOneRepMaxKg: Float?,
    weightUnit: String,
    roundingIncrement: Float,
    takePhoto: () -> Unit,
    pickPhoto: () -> Unit,
    showError: suspend (ProgramScanState.Failed) -> Unit,
    onApply: (ProgramScanApplication) -> Unit,
    modifier: Modifier = Modifier,
    progressDialogProperties: DialogProperties = DialogProperties(
        dismissOnBackPress = false,
        dismissOnClickOutside = false,
        usePlatformDefaultWidth = false
    ),
    resourceAnalytics: @Composable (Metrics) -> Unit = {}
) {
    val state by model.state.collectAsState()
    val consent by model.consent.collectAsState()
    var showSource by remember { mutableStateOf(false) }

    LaunchedEffect(state) {
        val failed = state as? ProgramScanState.Failed
        if (failed != null) {
            showError(failed)
            model.reset()
        }
    }

    consent?.let { request ->
        ScanConsentDialog(
            request = request,
            onAccept = model::acceptConsent,
            onDecline = model::declineConsent
        )
    }

    val colors = rememberRedesignColors()
    SheetButton(stringResource(Res.string.ai_program_scan_button), colors, modifier, icon = Icons.Rounded.AutoAwesome, height = 48.dp) { showSource = true }

    if (showSource) ScanSourceSheet(
        stringResource(Res.string.ai_program_scan_title), colors, onCamera = takePhoto, onGallery = pickPhoto, onDismiss = { showSource = false },
        text = stringResource(Res.string.ai_program_scan_desc)
    )

    (state as? ProgramScanState.Scanning)?.let { scanningState ->
        // Own window so the overlay also covers the bottom sheet that hosts the button
        Dialog(
            onDismissRequest = {},
            properties = progressDialogProperties
        ) {
            val stream by model.stream.collectAsState()
            ScanProgressOverlay(
                phase = scanningState.phase,
                stream = stream,
                onCancel = model::cancel
            ) {
                stream.metrics?.let { resourceAnalytics(it) }
            }
        }
    }

    (state as? ProgramScanState.Result)?.let { result ->
        ProgramScanReviewDialog(
            program = result.program,
            requestedName = exerciseName,
            singleWeek = singleWeek,
            currentOneRepMaxKg = currentOneRepMaxKg,
            weightUnit = weightUnit,
            roundingIncrement = roundingIncrement,
            onDismiss = { model.reset() },
            onApply = {
                model.reset()
                onApply(it)
            }
        )
    }
}

/**
 * Shows what the model read so the user can pick what to import; everything stays editable afterwards.
 * A sheet rather than a small dialog: one card per week with a row per block (intensity, volume,
 * techniques and the resulting load), in the regular text colours so it stays readable.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProgramScanReviewDialog(
    program: ScannedProgram,
    requestedName: String?,
    singleWeek: Boolean,
    currentOneRepMaxKg: Float?,
    weightUnit: String,
    roundingIncrement: Float,
    onDismiss: () -> Unit,
    onApply: (ProgramScanApplication) -> Unit
) {
    val labels = rememberPrescriptionLabels(weightUnit)
    val candidates = remember(program) { listOf(program.copy(others = emptyList())) + program.others }
    var candidateIndex by remember(program) { mutableStateOf(0) }
    val chosen = candidates[candidateIndex]

    val weeks = remember(chosen) { chosen.weeks.sortedByKeys() }
    val selected = remember(chosen) {
        mutableStateMapOf<Int, Boolean>().apply { weeks.keys.forEachIndexed { i, week -> put(week, if (singleWeek) i == 0 else true) } }
    }
    val foundMax = chosen.oneRepMaxKg
    var saveMax by remember(chosen) { mutableStateOf(foundMax != null && foundMax != currentOneRepMaxKg) }
    val anySelected = selected.values.any { it }
    val selectedCount = selected.values.count { it }
    val blockCount = weeks.values.sumOf { it.size }
    // Loads are worked out from the max on the page, else from the one already saved for the exercise
    val referenceMax = foundMax ?: currentOneRepMaxKg

    val colors = rememberRedesignColors()
    RedesignSheet(
        colors = colors,
        onDismiss = onDismiss,
        header = {
            Column(Modifier.weight(1f)) {
                SheetTitle(stringResource(Res.string.ai_program_review_title), colors)
                Text(
                    stringResource(Res.string.ai_program_review_summary, weeks.size, blockCount), fontSize = 14.sp, lineHeight = 19.sp,
                    fontWeight = FontWeight.Medium, color = colors.onVariant
                )
            }
        },
        footer = { close ->
            SheetButton(stringResource(Res.string.cancel), colors, Modifier.weight(1f), height = 56.dp, onClick = close)
            SheetButton(stringResource(Res.string.ai_program_import_count, selectedCount), colors, Modifier.weight(1f), main = true, enabled = anySelected) {
                val picked = weeks.filterKeys { selected[it] == true }
                val result = if (singleWeek) mapOf(1 to picked.values.first()) else picked
                onApply(ProgramScanApplication(result, foundMax.takeIf { saveMax }))
            }
        },
        spacing = 8.dp
    ) {
        if (candidates.size > 1) {
            Text(
                text = if (!program.matched && requestedName != null) stringResource(Res.string.ai_program_not_matched, requestedName)
                else stringResource(Res.string.ai_program_other_exercises),
                fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium,
                color = if (!program.matched) MaterialTheme.colorScheme.error else colors.onVariant, modifier = Modifier.padding(horizontal = 6.dp)
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                candidates.forEachIndexed { index, candidate ->
                    RedesignChip(candidate.title?.takeIf { it.isNotBlank() } ?: "#${index + 1}", index == candidateIndex, colors) { candidateIndex = index }
                }
            }
        }
        Text(
            stringResource(if (singleWeek) Res.string.ai_program_review_pick_week else Res.string.ai_program_review_hint), fontSize = 14.sp,
            lineHeight = 19.sp, fontWeight = FontWeight.Medium, color = colors.onVariant, modifier = Modifier.padding(horizontal = 6.dp)
        )
        if (foundMax != null) SheetRows(colors) {
            SheetToggleRow(
                stringResource(Res.string.ai_program_found_max) + " · " + formatWeight(foundMax, weightUnit), stringResource(Res.string.ai_program_save_max_short),
                saveMax, colors
            ) { saveMax = it }
        }
        weeks.forEach { (week, blocks) ->
            val checked = selected[week] == true
            SheetRows(colors) {
                Column(
                    Modifier
                        .selectable(checked, role = if (singleWeek) Role.RadioButton else Role.Checkbox) {
                            if (singleWeek) weeks.keys.forEach { selected[it] = it == week } else selected[week] = !checked
                        }
                        .padding(start = 16.dp, end = 14.dp, top = 12.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(Res.string.week_n, week), fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold, color = colors.on,
                            modifier = Modifier.weight(1f)
                        )
                        Box(Modifier.size(28.dp).background(if (checked) colors.pick else colors.track, CircleShape), contentAlignment = Alignment.Center) {
                            if (checked) Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.onPick, modifier = Modifier.size(18.dp))
                        }
                    }
                    blocks.forEach { ScannedBlockRow(it, labels, weightUnit, referenceMax, roundingIncrement, colors) }
                }
            }
        }
    }
}

/** One block as a readable line: intensity, volume, techniques and the load it works out to. */
@Composable
private fun ScannedBlockRow(
    block: PrescriptionBlock,
    labels: PrescriptionLabels,
    weightUnit: String,
    oneRepMaxKg: Float?,
    roundingIncrement: Float,
    colors: RedesignColors
) {
    val prescriptionText = LocalPrescriptionText.current
    val load = if (block.intensityType == IntensityType.PERCENT && block.intensityValue != null && oneRepMaxKg != null) {
        formatWeight(LoadCalculator.weightForPercent(oneRepMaxKg, block.intensityValue!!, weightUnit, roundingIncrement), weightUnit)
    } else null
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f)) {
            Text(PrescriptionFormatter.headline(block, labels), fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on)
            if (block.techniques.isNotEmpty()) Text(
                block.techniques.joinToString(" · ") { prescriptionText.technique(it) }, fontSize = 13.sp, lineHeight = 17.sp,
                fontWeight = FontWeight.Medium, color = colors.onVariant
            )
        }
        if (load != null) Text(load, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.accent)
    }
}
