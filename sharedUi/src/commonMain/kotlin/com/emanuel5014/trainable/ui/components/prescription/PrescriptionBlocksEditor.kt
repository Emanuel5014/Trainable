package com.emanuel5014.trainable.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.domain.prescription.IntensityType
import com.emanuel5014.trainable.domain.prescription.LoadCalculator
import com.emanuel5014.trainable.domain.prescription.PrescriptionBlock
import com.emanuel5014.trainable.domain.prescription.PrescriptionFormatter
import com.emanuel5014.trainable.domain.prescription.PrescriptionLabels
import com.emanuel5014.trainable.domain.prescription.RepMode
import com.emanuel5014.trainable.domain.prescription.Technique
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.add
import com.emanuel5014.trainable.sharedui.resources.add_block
import com.emanuel5014.trainable.sharedui.resources.add_block_short
import com.emanuel5014.trainable.sharedui.resources.added_load
import com.emanuel5014.trainable.sharedui.resources.block_note
import com.emanuel5014.trainable.sharedui.resources.block_rest
import com.emanuel5014.trainable.sharedui.resources.block_rest_other
import com.emanuel5014.trainable.sharedui.resources.custom_technique_hint
import com.emanuel5014.trainable.sharedui.resources.delete
import com.emanuel5014.trainable.sharedui.resources.duplicate
import com.emanuel5014.trainable.sharedui.resources.exercise_rest_between
import com.emanuel5014.trainable.sharedui.resources.intensity
import com.emanuel5014.trainable.sharedui.resources.intensity_bodyweight
import com.emanuel5014.trainable.sharedui.resources.intensity_none
import com.emanuel5014.trainable.sharedui.resources.intensity_percent
import com.emanuel5014.trainable.sharedui.resources.intensity_rpe
import com.emanuel5014.trainable.sharedui.resources.intensity_weight
import com.emanuel5014.trainable.sharedui.resources.move_down
import com.emanuel5014.trainable.sharedui.resources.move_up
import com.emanuel5014.trainable.sharedui.resources.one_rep_max_missing
import com.emanuel5014.trainable.sharedui.resources.rep_mode_amrap
import com.emanuel5014.trainable.sharedui.resources.rep_mode_fixed
import com.emanuel5014.trainable.sharedui.resources.rep_mode_total
import com.emanuel5014.trainable.sharedui.resources.reps
import com.emanuel5014.trainable.sharedui.resources.reps_hint
import com.emanuel5014.trainable.sharedui.resources.same_as_exercise
import com.emanuel5014.trainable.sharedui.resources.sets
import com.emanuel5014.trainable.sharedui.resources.technique_bands
import com.emanuel5014.trainable.sharedui.resources.technique_chains
import com.emanuel5014.trainable.sharedui.resources.technique_competition
import com.emanuel5014.trainable.sharedui.resources.technique_custom
import com.emanuel5014.trainable.sharedui.resources.technique_deficit
import com.emanuel5014.trainable.sharedui.resources.technique_emom
import com.emanuel5014.trainable.sharedui.resources.technique_feet_up
import com.emanuel5014.trainable.sharedui.resources.technique_pause
import com.emanuel5014.trainable.sharedui.resources.technique_pause_seconds
import com.emanuel5014.trainable.sharedui.resources.technique_tempo
import com.emanuel5014.trainable.sharedui.resources.technique_tempo_value
import com.emanuel5014.trainable.sharedui.resources.techniques
import com.emanuel5014.trainable.sharedui.resources.tempo_hint
import com.emanuel5014.trainable.sharedui.resources.volume
import com.emanuel5014.trainable.ui.redesign.DecimalStrip
import com.emanuel5014.trainable.ui.redesign.FieldLabel
import com.emanuel5014.trainable.ui.redesign.IntStrip
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignChip
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignField
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.RedesignSwitch
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.SheetRoundButton
import com.emanuel5014.trainable.ui.redesign.SheetRows
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.theme.OnPrimary
import com.emanuel5014.trainable.ui.theme.OnSurfaceVariant
import com.emanuel5014.trainable.ui.theme.Primary
import com.emanuel5014.trainable.ui.theme.SurfaceContainerHigh
import com.emanuel5014.trainable.util.WeightUnitConverter
import org.jetbrains.compose.resources.stringResource

/** The rests offered for a block; any other one is slid to. */
private val BlockRests = listOf(60, 90, 120)

/** Human-readable planned load for a block ("172.5 kg", "RPE 8", "BW +5 kg"), null when free. */
fun blockLoadLabel(
    block: PrescriptionBlock,
    labels: PrescriptionLabels,
    oneRepMaxKg: Float?,
    weightUnit: String,
    roundingIncrement: Float
): String? = when (block.intensityType) {
    IntensityType.PERCENT -> {
        val percent = block.intensityValue
        if (percent != null && oneRepMaxKg != null && oneRepMaxKg > 0f) {
            labels.weight(LoadCalculator.weightForPercent(oneRepMaxKg, percent, weightUnit, roundingIncrement))
        } else null
    }
    IntensityType.NONE -> null
    else -> PrescriptionFormatter.intensity(block, labels)
}

/**
 * Editor for an advanced prescription: an ordered list of expandable block cards
 * (intensity · volume · techniques · rest). [footerActions] sit next to "Add block" (e.g. the AI scan button).
 */
@Composable
fun PrescriptionBlocksEditor(
    blocks: List<PrescriptionBlock>,
    onBlocksChange: (List<PrescriptionBlock>) -> Unit,
    oneRepMaxKg: Float?,
    weightUnit: String,
    roundingIncrement: Float,
    hapticEnabled: Boolean,
    modifier: Modifier = Modifier,
    footerActions: (@Composable RowScope.() -> Unit)? = null
) {
    val colors = rememberRedesignColors()
    val labels = rememberPrescriptionLabels(weightUnit)
    var expandedIndex by remember { mutableStateOf<Int?>(null) }

    fun update(transform: (MutableList<PrescriptionBlock>) -> Unit) {
        onBlocksChange(blocks.toMutableList().also(transform))
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        blocks.forEachIndexed { index, block ->
            PrescriptionBlockCard(
                index = index,
                block = block,
                expanded = expandedIndex == index,
                labels = labels,
                oneRepMaxKg = oneRepMaxKg,
                weightUnit = weightUnit,
                roundingIncrement = roundingIncrement,
                hapticEnabled = hapticEnabled,
                isFirst = index == 0,
                isLast = index == blocks.lastIndex,
                colors = colors,
                onToggle = { expandedIndex = if (expandedIndex == index) null else index },
                onChange = { updated -> update { it[index] = updated } },
                onMoveUp = {
                    update { list -> list.add(index - 1, list.removeAt(index)) }
                    expandedIndex = index - 1
                },
                onMoveDown = {
                    update { list -> list.add(index + 1, list.removeAt(index)) }
                    expandedIndex = index + 1
                },
                onDuplicate = {
                    update { it.add(index + 1, block) }
                    expandedIndex = index + 1
                },
                onDelete = {
                    update { it.removeAt(index) }
                    expandedIndex = null
                }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SheetButton(
                stringResource(if (footerActions != null) Res.string.add_block_short else Res.string.add_block), colors, Modifier.weight(1f),
                icon = Icons.Rounded.Add, height = 48.dp
            ) {
                val last = blocks.lastOrNull()
                val next = when {
                    last == null -> PrescriptionBlock(sets = 3, reps = "5", intensityType = IntensityType.PERCENT, intensityValue = 70f)
                    last.intensityType == IntensityType.PERCENT ->
                        last.copy(intensityValue = ((last.intensityValue ?: 70f) + 5f).coerceAtMost(100f), techniques = last.techniques)
                    else -> last
                }
                update { it.add(next) }
                expandedIndex = blocks.size
            }
            footerActions?.invoke(this)
        }
    }
}

@Composable
private fun PrescriptionBlockCard(
    index: Int,
    block: PrescriptionBlock,
    expanded: Boolean,
    labels: PrescriptionLabels,
    oneRepMaxKg: Float?,
    weightUnit: String,
    roundingIncrement: Float,
    hapticEnabled: Boolean,
    isFirst: Boolean,
    isLast: Boolean,
    colors: RedesignColors,
    onToggle: () -> Unit,
    onChange: (PrescriptionBlock) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    val prescriptionText = LocalPrescriptionText.current
    val haptic = LocalHapticFeedback.current
    val turn by animateFloatAsState(if (expanded) 180f else 0f, tween(RedesignMotion.OPEN, easing = RedesignMotion.Smooth), label = "block_chevron")
    val load = blockLoadLabel(block, labels, oneRepMaxKg, weightUnit, roundingIncrement)
    val tick = { if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) }

    SheetRows(colors) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onToggle)
                .heightIn(min = 56.dp)
                .padding(start = 10.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(32.dp).background(colors.track, CircleShape), contentAlignment = Alignment.Center) {
                Text("${index + 1}", fontSize = 14.sp, lineHeight = 18.sp, color = colors.on, fontWeight = FontWeight.Bold, maxLines = 1)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    PrescriptionFormatter.headline(block, labels), fontSize = 16.sp, lineHeight = 20.sp, color = colors.on, fontWeight = FontWeight.Bold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                if (block.techniques.isNotEmpty()) Text(
                    block.techniques.joinToString(" · ") { prescriptionText.technique(it) }, fontSize = 12.sp, lineHeight = 16.sp,
                    color = colors.onVariant, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
            if (block.intensityType == IntensityType.PERCENT && load != null) {
                Text(load, fontSize = 15.sp, lineHeight = 20.sp, color = colors.accent, fontWeight = FontWeight.Bold, maxLines = 1)
            }
            Icon(
                Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = colors.onVariant,
                modifier = Modifier.size(22.dp).graphicsLayer { rotationZ = turn }
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(tween(RedesignMotion.OPEN)) + expandVertically(tween(RedesignMotion.OPEN, easing = RedesignMotion.Smooth)),
            exit = fadeOut(tween(RedesignMotion.CLOSE)) + shrinkVertically(tween(RedesignMotion.CLOSE, easing = RedesignMotion.Smooth))
        ) {
            Column(Modifier.padding(bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val inset = Modifier.padding(horizontal = 8.dp)

                FieldLabel(stringResource(Res.string.intensity), colors, inset)
                RedesignSwitch(
                    options = listOf(
                        IntensityType.PERCENT to stringResource(Res.string.intensity_percent),
                        IntensityType.RPE to stringResource(Res.string.intensity_rpe),
                        IntensityType.WEIGHT to stringResource(Res.string.intensity_weight),
                        IntensityType.BODYWEIGHT to stringResource(Res.string.intensity_bodyweight),
                        IntensityType.NONE to stringResource(Res.string.intensity_none)
                    ),
                    selected = block.intensityType,
                    onSelect = { type ->
                        if (type != block.intensityType) {
                            tick()
                            val value = when (type) {
                                IntensityType.PERCENT -> 70f
                                IntensityType.RPE -> 8f
                                IntensityType.WEIGHT -> oneRepMaxKg?.let { LoadCalculator.weightForPercent(it, 70f, weightUnit, roundingIncrement) } ?: 0f
                                IntensityType.BODYWEIGHT -> 0f
                                IntensityType.NONE -> null
                            }
                            onChange(block.copy(intensityType = type, intensityValue = value))
                        }
                    },
                    colors = colors,
                    modifier = inset
                )
                when (block.intensityType) {
                    IntensityType.PERCENT -> {
                        DecimalStrip(
                            stringResource(Res.string.intensity_percent), block.intensityValue ?: 70f, 5f..120f, 2.5f, colors,
                            trailing = load?.let { "= $it" }
                        ) { onChange(block.copy(intensityValue = it)) }
                        if (load == null) Hint(stringResource(Res.string.one_rep_max_missing), colors)
                    }
                    IntensityType.RPE -> DecimalStrip(stringResource(Res.string.intensity_rpe), block.intensityValue ?: 8f, 5f..10f, 0.5f, colors) {
                        onChange(block.copy(intensityValue = it))
                    }
                    IntensityType.WEIGHT, IntensityType.BODYWEIGHT -> DecimalStrip(
                        stringResource(if (block.intensityType == IntensityType.BODYWEIGHT) Res.string.added_load else Res.string.intensity_weight),
                        WeightUnitConverter.convertDisplay(block.intensityValue ?: 0f, weightUnit),
                        0f..roundingIncrement * 200, roundingIncrement, colors, unit = weightUnit, typeUpTo = 1000f
                    ) { onChange(block.copy(intensityValue = WeightUnitConverter.convertStorage(it, weightUnit))) }
                    IntensityType.NONE -> Unit
                }

                FieldLabel(stringResource(Res.string.volume), colors, inset)
                RedesignSwitch(
                    options = listOf(
                        RepMode.FIXED to stringResource(Res.string.rep_mode_fixed),
                        RepMode.AMRAP to stringResource(Res.string.rep_mode_amrap),
                        RepMode.TOTAL to stringResource(Res.string.rep_mode_total)
                    ),
                    selected = block.repMode,
                    onSelect = { mode ->
                        if (mode != block.repMode) {
                            tick()
                            onChange(
                                when (mode) {
                                    RepMode.FIXED -> block.copy(repMode = mode, reps = block.reps.ifBlank { "5" }, totalReps = null)
                                    RepMode.AMRAP -> block.copy(repMode = mode, reps = "", totalReps = null)
                                    RepMode.TOTAL -> block.copy(repMode = mode, sets = 1, reps = "", totalReps = block.totalReps ?: 20)
                                }
                            )
                        }
                    },
                    colors = colors,
                    modifier = inset
                )
                if (block.repMode == RepMode.TOTAL) {
                    IntStrip(stringResource(Res.string.rep_mode_total), block.totalReps ?: 20, 1..300, colors) { onChange(block.copy(totalReps = it)) }
                } else {
                    IntStrip(stringResource(Res.string.sets), block.sets, 1..30, colors) { onChange(block.copy(sets = it)) }
                }
                if (block.repMode == RepMode.FIXED) {
                    var repsText by remember(index) { mutableStateOf(block.reps) }
                    FieldLabel(stringResource(Res.string.reps), colors, inset)
                    RedesignField(
                        repsText,
                        { raw ->
                            val cleaned = raw.filter { it.isDigit() || it == '-' }
                            repsText = cleaned
                            val list = cleaned.split("-").mapNotNull { it.trim().toIntOrNull() }
                            onChange(block.copy(reps = cleaned, sets = if (list.size > 1) list.size else block.sets))
                        },
                        stringResource(Res.string.reps), colors, inset, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                    )
                    Hint(stringResource(Res.string.reps_hint), colors)
                }

                FieldLabel(stringResource(Res.string.techniques), colors, inset)
                TechniquesPicker(block.techniques, colors) {
                    tick()
                    onChange(block.copy(techniques = it))
                }

                FieldLabel(stringResource(Res.string.block_rest), colors, inset)
                // Any other rest than the usual ones has its strip
                val other = block.restSeconds != null && block.restSeconds !in BlockRests
                var ownRest by remember(index) { mutableStateOf(other) }
                Chips {
                    RedesignChip(stringResource(Res.string.same_as_exercise), block.restSeconds == null && !ownRest, colors) {
                        tick()
                        ownRest = false
                        onChange(block.copy(restSeconds = null))
                    }
                    BlockRests.forEach { seconds ->
                        RedesignChip(formatRestTime(seconds), block.restSeconds == seconds && !ownRest, colors) {
                            tick()
                            ownRest = false
                            onChange(block.copy(restSeconds = seconds))
                        }
                    }
                    RedesignChip(stringResource(Res.string.block_rest_other), ownRest, colors) {
                        tick()
                        ownRest = true
                        if (block.restSeconds == null || block.restSeconds in BlockRests) onChange(block.copy(restSeconds = 180))
                    }
                }
                if (ownRest) IntStrip(
                    stringResource(Res.string.exercise_rest_between), block.restSeconds ?: 180, 15..600, colors, step = 15, wide = true, typeUpTo = 3600,
                    typedUnit = "s", format = { "${it / 60}:${(it % 60).toString().padStart(2, '0')}" }
                ) { onChange(block.copy(restSeconds = it)) }

                var noteText by remember(index) { mutableStateOf(block.note.orEmpty()) }
                RedesignField(
                    noteText,
                    {
                        noteText = it
                        onChange(block.copy(note = it.ifBlank { null }))
                    },
                    stringResource(Res.string.block_note), colors, inset.padding(top = 6.dp), singleLine = false
                )

                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                ) {
                    val round = Modifier.size(Redesign.TopControl)
                    SheetRoundButton(Icons.Rounded.ArrowUpward, stringResource(Res.string.move_up), colors, round, enabled = !isFirst, onClick = onMoveUp)
                    SheetRoundButton(Icons.Rounded.ArrowDownward, stringResource(Res.string.move_down), colors, round, enabled = !isLast, onClick = onMoveDown)
                    SheetRoundButton(Icons.Rounded.ContentCopy, stringResource(Res.string.duplicate), colors, round, onClick = onDuplicate)
                    SheetRoundButton(Icons.Rounded.Delete, stringResource(Res.string.delete), colors, round, danger = true, onClick = onDelete)
                }
            }
        }
    }
}

@Composable
private fun TechniquesPicker(techniques: List<Technique>, colors: RedesignColors, onChange: (List<Technique>) -> Unit) {
    val pause = techniques.filterIsInstance<Technique.Pause>().firstOrNull()
    val tempo = techniques.filterIsInstance<Technique.Tempo>().firstOrNull()
    val customs = techniques.filterIsInstance<Technique.Custom>()
    var writing by remember { mutableStateOf(false) }

    fun toggle(technique: Technique, present: Boolean) {
        onChange(if (present) techniques.filterNot { it::class == technique::class } else techniques + technique)
    }

    Chips {
        RedesignChip(
            pause?.let { stringResource(Res.string.technique_pause_seconds, it.seconds) } ?: stringResource(Res.string.technique_pause), pause != null, colors
        ) { toggle(Technique.Pause(2), pause != null) }
        listOf(
            Technique.Chains to Res.string.technique_chains,
            Technique.Bands to Res.string.technique_bands,
            Technique.FeetUp to Res.string.technique_feet_up,
            Technique.Competition to Res.string.technique_competition,
            Technique.Deficit to Res.string.technique_deficit,
            Technique.Emom to Res.string.technique_emom
        ).forEach { (technique, label) ->
            val present = technique in techniques
            RedesignChip(stringResource(label), present, colors) { toggle(technique, present) }
        }
        RedesignChip(
            tempo?.let { stringResource(Res.string.technique_tempo_value, it.pattern) } ?: stringResource(Res.string.technique_tempo), tempo != null, colors
        ) { toggle(Technique.Tempo("3-1-1"), tempo != null) }
        customs.forEach { custom -> RedesignChip(custom.text, true, colors, icon = Icons.Rounded.Close) { onChange(techniques - custom) } }
        RedesignChip("+ " + stringResource(Res.string.technique_custom), writing, colors) { writing = !writing }
    }

    val inset = Modifier.padding(horizontal = 8.dp)
    if (pause != null) IntStrip(stringResource(Res.string.technique_pause), pause.seconds, 1..10, colors, unit = "″", typedUnit = "s") { seconds ->
        onChange(techniques.map { if (it is Technique.Pause) Technique.Pause(seconds) else it })
    }
    if (tempo != null) {
        var tempoText by remember { mutableStateOf(tempo.pattern) }
        FieldLabel(stringResource(Res.string.technique_tempo), colors, inset)
        RedesignField(
            tempoText,
            { raw ->
                tempoText = raw.uppercase().filter { it.isDigit() || it == '-' || it == 'X' }
                if (tempoText.isNotBlank()) onChange(techniques.map { if (it is Technique.Tempo) Technique.Tempo(tempoText) else it })
            },
            stringResource(Res.string.technique_tempo), colors, inset, placeholder = "3-1-1", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
        )
        Hint(stringResource(Res.string.tempo_hint), colors)
    }
    if (writing) {
        var customText by remember { mutableStateOf("") }
        val add = {
            val text = customText.trim()
            if (text.isNotEmpty()) {
                onChange(techniques + Technique.Custom(text))
                writing = false
            }
        }
        FieldLabel(stringResource(Res.string.technique_custom), colors, inset)
        Row(inset, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            RedesignField(
                customText, { customText = it }, stringResource(Res.string.technique_custom), colors, Modifier.weight(1f),
                placeholder = stringResource(Res.string.custom_technique_hint), keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions { add() }
            )
            SheetRoundButton(
                Icons.Rounded.Add, stringResource(Res.string.add), colors, Modifier.size(48.dp), enabled = customText.isNotBlank(), onClick = add
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Chips(content: @Composable () -> Unit) = FlowRow(
    modifier = Modifier.padding(horizontal = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)
) { content() }

@Composable
private fun Hint(text: String, colors: RedesignColors) = Text(
    text, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium, color = colors.onVariant, modifier = Modifier.padding(horizontal = 16.dp)
)

/** Connected expressive toggle group (single choice). */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ConnectedToggleRow(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    /** With very large text the options go one under the other instead of being cut short on one line. */
    stackWhenTextIsLarge: Boolean = false
) {
    if (stackWhenTextIsLarge && LocalDensity.current.fontScale >= LARGE_TEXT_SCALE) {
        Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            options.forEachIndexed { index, label ->
                ToggleButton(
                    checked = index == selectedIndex,
                    onCheckedChange = { if (index != selectedIndex) onSelect(index) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ToggleButtonDefaults.toggleButtonColors(
                        containerColor = SurfaceContainerHigh,
                        contentColor = OnSurfaceVariant,
                        checkedContainerColor = Primary,
                        checkedContentColor = OnPrimary
                    )
                ) {
                    Text(text = label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
        return
    }
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
    ) {
        options.forEachIndexed { index, label ->
            ToggleButton(
                checked = index == selectedIndex,
                onCheckedChange = { if (index != selectedIndex) onSelect(index) },
                modifier = Modifier.weight(1f),
                shapes = when (index) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                },
                colors = ToggleButtonDefaults.toggleButtonColors(
                    containerColor = SurfaceContainerHigh,
                    contentColor = OnSurfaceVariant,
                    checkedContainerColor = Primary,
                    checkedContentColor = OnPrimary
                ),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** − [ value ] + with a typed field in the middle for exact values. */
@Composable
fun NumberStepper(
    value: Float,
    step: Float,
    range: ClosedFloatingPointRange<Float>,
    label: String,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    suffix: String = "",
    onTick: () -> Unit = {}
) {
    var text by remember { mutableStateOf(PrescriptionFormatter.number(value)) }
    LaunchedEffect(value) {
        if (text.replace(',', '.').toFloatOrNull() != value) text = PrescriptionFormatter.number(value)
    }
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        FilledTonalIconButton(
            onClick = {
                onTick()
                onValueChange(LoadCalculator.roundTo(value - step, step).coerceIn(range.start, range.endInclusive))
            },
            colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = SurfaceContainerHigh, contentColor = Primary)
        ) { Icon(Icons.Rounded.Remove, contentDescription = null) }
        GymInputField(
            value = text,
            onValueChange = { raw ->
                text = raw.filter { it.isDigit() || it == '.' || it == ',' }
                text.replace(',', '.').toFloatOrNull()?.let { onValueChange(it.coerceIn(range.start, range.endInclusive)) }
            },
            label = if (suffix.isNotEmpty() && !label.contains(suffix)) "$label ($suffix)" else label,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.weight(1f).padding(horizontal = 6.dp),
            textAlign = TextAlign.Center
        )
        FilledTonalIconButton(
            onClick = {
                onTick()
                onValueChange(LoadCalculator.roundTo(value + step, step).coerceIn(range.start, range.endInclusive))
            },
            colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = SurfaceContainerHigh, contentColor = Primary)
        ) { Icon(Icons.Rounded.Add, contentDescription = null) }
    }
}

private const val LARGE_TEXT_SCALE = 1.4f
