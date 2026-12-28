package com.emanuel5014.trainable.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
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
import com.emanuel5014.trainable.domain.prescription.RepRange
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
import com.emanuel5014.trainable.sharedui.resources.rep_mode_total
import com.emanuel5014.trainable.sharedui.resources.reps
import com.emanuel5014.trainable.sharedui.resources.reps_mode_fixed
import com.emanuel5014.trainable.sharedui.resources.reps_mode_per_set
import com.emanuel5014.trainable.sharedui.resources.same_as_exercise
import com.emanuel5014.trainable.sharedui.resources.set_number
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
import com.emanuel5014.trainable.ui.redesign.SheetRowSeparator
import com.emanuel5014.trainable.ui.redesign.SheetRows
import com.emanuel5014.trainable.ui.redesign.redesignButton
import com.emanuel5014.trainable.ui.redesign.redesignPress
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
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
 * Editor for an advanced prescription: an ordered list of blocks in one card, the open one with its numbers to slide
 * (intensity · sets · reps) and the rest of it folded in rows. [footerActions] sit next to "Add block" (e.g. the AI scan button).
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

    val actions: @Composable () -> Unit = {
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
    if (blocks.isEmpty()) Box(modifier) { actions() }
    else SheetRows(colors, modifier) {
        Column(Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
            Box(Modifier.padding(top = 4.dp)) { actions() }
        }
    }
}

/** What of a block is folded away until it is wanted. */
private enum class BlockPart { TECHNIQUES, REST, NOTE }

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
    val load = blockLoadLabel(block, labels, oneRepMaxKg, weightUnit, roundingIncrement)
    val tick = { if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) }

    val body by animateColorAsState(if (expanded) colors.rowBackground else colors.rowBackground.copy(alpha = 0f), tween(RedesignMotion.OPEN), label = "block")
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).drawBehind { drawRect(body) }) {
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
            Chevron(expanded, colors)
        }
        Unfolding(expanded) {
            Column(Modifier.padding(bottom = 4.dp)) {
                IntensityFields(block, load, oneRepMaxKg, weightUnit, roundingIncrement, colors, tick, onChange)
                VolumeFields(block, index, colors, tick, onChange)

                var open by remember(index) { mutableStateOf<BlockPart?>(null) }
                fun fold(part: BlockPart) = { open = if (open == part) null else part }
                FoldedRow(
                    stringResource(Res.string.techniques), block.techniques.joinToString(" · ") { prescriptionText.technique(it) }, open == BlockPart.TECHNIQUES, colors,
                    fold(BlockPart.TECHNIQUES)
                ) {
                    TechniquesPicker(block.techniques, colors) {
                        tick()
                        onChange(block.copy(techniques = it))
                    }
                }
                FoldedRow(
                    stringResource(Res.string.block_rest), block.restSeconds?.let { formatRestTime(it) } ?: stringResource(Res.string.same_as_exercise),
                    open == BlockPart.REST, colors, fold(BlockPart.REST)
                ) { BlockRest(block, index, colors, tick, onChange) }
                FoldedRow(stringResource(Res.string.block_note), block.note.orEmpty(), open == BlockPart.NOTE, colors, fold(BlockPart.NOTE)) {
                    var noteText by remember(index) { mutableStateOf(block.note.orEmpty()) }
                    RedesignField(
                        noteText,
                        {
                            noteText = it
                            onChange(block.copy(note = it.ifBlank { null }))
                        },
                        stringResource(Res.string.block_note), colors, Modifier.padding(horizontal = 8.dp), singleLine = false
                    )
                }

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

/** How hard the block is: its kind over the strip, a tap on it shows the others. */
@Composable
private fun IntensityFields(
    block: PrescriptionBlock, load: String?, oneRepMaxKg: Float?, weightUnit: String, roundingIncrement: Float, colors: RedesignColors,
    tick: () -> Unit, onChange: (PrescriptionBlock) -> Unit
) {
    var choosing by remember { mutableStateOf(false) }
    val type = block.intensityType
    val name = stringResource(
        when (type) {
            IntensityType.PERCENT -> Res.string.intensity_percent
            IntensityType.RPE -> Res.string.intensity_rpe
            IntensityType.WEIGHT -> Res.string.intensity_weight
            IntensityType.BODYWEIGHT -> Res.string.added_load
            IntensityType.NONE -> Res.string.intensity_none
        }
    )
    val title: @Composable () -> Unit = {
        val weighed = type == IntensityType.WEIGHT || type == IntensityType.BODYWEIGHT
        Row(Modifier.padding(start = 8.dp, end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier.redesignPress(role = Role.Button, onClickLabel = stringResource(Res.string.intensity)) { choosing = !choosing }
                    .heightIn(min = 44.dp).padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically
            ) {
                Text(if (weighed) "$name · $weightUnit" else name, fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold, color = colors.on)
                Chevron(choosing, colors)
            }
            Spacer(Modifier.weight(1f))
            if (type == IntensityType.PERCENT && load != null) Text(
                "= $load", fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = colors.accent, maxLines = 1
            )
        }
        Choices(choosing) {
            RedesignSwitch(
                options = listOf(
                    IntensityType.PERCENT to stringResource(Res.string.intensity_percent),
                    IntensityType.RPE to stringResource(Res.string.intensity_rpe),
                    IntensityType.WEIGHT to stringResource(Res.string.intensity_weight),
                    IntensityType.BODYWEIGHT to stringResource(Res.string.intensity_bodyweight),
                    IntensityType.NONE to stringResource(Res.string.intensity_none)
                ),
                selected = type,
                onSelect = { picked ->
                    choosing = false
                    if (picked != type) {
                        tick()
                        val value = when (picked) {
                            IntensityType.PERCENT -> 70f
                            IntensityType.RPE -> 8f
                            IntensityType.WEIGHT -> oneRepMaxKg?.let { LoadCalculator.weightForPercent(it, 70f, weightUnit, roundingIncrement) } ?: 0f
                            IntensityType.BODYWEIGHT -> 0f
                            IntensityType.NONE -> null
                        }
                        onChange(block.copy(intensityType = picked, intensityValue = value))
                    }
                },
                colors = colors
            )
        }
    }
    when (type) {
        IntensityType.PERCENT -> {
            DecimalStrip(name, block.intensityValue ?: 70f, 5f..120f, 2.5f, colors, title = title) { onChange(block.copy(intensityValue = it)) }
            if (load == null) Hint(stringResource(Res.string.one_rep_max_missing), colors)
        }
        IntensityType.RPE -> DecimalStrip(name, block.intensityValue ?: 8f, 5f..10f, 0.5f, colors, title = title) { onChange(block.copy(intensityValue = it)) }
        IntensityType.WEIGHT, IntensityType.BODYWEIGHT -> DecimalStrip(
            name, WeightUnitConverter.convertDisplay(block.intensityValue ?: 0f, weightUnit), 0f..roundingIncrement * 200, roundingIncrement, colors,
            unit = weightUnit, typeUpTo = 1000f, title = title
        ) { onChange(block.copy(intensityValue = WeightUnitConverter.convertStorage(it, weightUnit))) }
        IntensityType.NONE -> Column { title() }
    }
}

/** How the reps of a block are written. */
private enum class RepsKind { SAME, PER_SET, MAX, TOTAL }

/** The sets and their reps, each slid to: the same in every set, a number for each, as many as they come, or a total to reach. */
@Composable
private fun VolumeFields(block: PrescriptionBlock, index: Int, colors: RedesignColors, tick: () -> Unit, onChange: (PrescriptionBlock) -> Unit) {
    var choosing by remember { mutableStateOf(false) }
    // One set with its own reps is written as any other single set: which of the two it is only lives here
    var perSet by remember(index) { mutableStateOf(block.repsList.size > 1) }
    var chosenSet by remember(index) { mutableStateOf(0) }
    val kind = when (block.repMode) {
        RepMode.TOTAL -> RepsKind.TOTAL
        RepMode.AMRAP -> RepsKind.MAX
        RepMode.FIXED -> if (block.repsList.size > 1 || perSet && block.sets == 1) RepsKind.PER_SET else RepsKind.SAME
    }
    val names = listOf(
        RepsKind.SAME to stringResource(Res.string.reps_mode_fixed),
        RepsKind.PER_SET to stringResource(Res.string.reps_mode_per_set),
        RepsKind.MAX to stringResource(Res.string.rep_mode_amrap),
        RepsKind.TOTAL to stringResource(Res.string.rep_mode_total)
    )
    val label = stringResource(Res.string.reps)
    if (kind != RepsKind.TOTAL) IntStrip(stringResource(Res.string.sets), if (kind == RepsKind.PER_SET) block.effectiveSets else block.sets, 1..30, colors) {
        onChange(block.withSets(it, perSet = kind == RepsKind.PER_SET))
    }
    val title: @Composable () -> Unit = {
        Row(Modifier.padding(start = 16.dp, end = 8.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(label, Modifier.weight(1f), fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold, color = colors.on)
            Row(
                Modifier.redesignButton(CircleShape, colors.track, onClickLabel = stringResource(Res.string.volume)) { choosing = !choosing }
                    .heightIn(min = 40.dp).padding(start = 14.dp, end = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically
            ) {
                Text(names.first { it.first == kind }.second, fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = colors.on)
                Chevron(choosing, colors)
            }
        }
        Choices(choosing) {
            RedesignSwitch(
                options = names, selected = kind,
                onSelect = { picked ->
                    choosing = false
                    if (picked != kind) {
                        tick()
                        perSet = picked == RepsKind.PER_SET
                        chosenSet = 0
                        onChange(
                            when (picked) {
                                RepsKind.SAME -> block.withSameReps()
                                RepsKind.PER_SET -> block.withRepsPerSet()
                                RepsKind.MAX -> block.copy(repMode = RepMode.AMRAP, sets = block.effectiveSets, reps = "", totalReps = null)
                                RepsKind.TOTAL -> block.copy(repMode = RepMode.TOTAL, sets = 1, reps = "", totalReps = block.totalReps ?: 20)
                            }
                        )
                    }
                },
                colors = colors
            )
        }
    }
    when (kind) {
        RepsKind.SAME -> IntStrip(label, block.repsPerSet.first(), 1..RepRange.MAX_REPS, colors, typeUpTo = 999, title = title) {
            onChange(block.copy(reps = it.toString()))
        }
        RepsKind.PER_SET -> {
            val own = block.repsPerSet
            val set = chosenSet.coerceAtMost(own.lastIndex)
            Column { title() }
            SetTiles(own, set, colors) {
                if (it != set) tick()
                chosenSet = it
            }
            // A strip of its own for each set: one still turning must not write on the set picked after it
            key(set) {
                IntStrip(stringResource(Res.string.set_number, set + 1), own[set], 1..RepRange.MAX_REPS, colors, typeUpTo = 999, title = {}) { reps ->
                    onChange(block.withRepsPerSet(own.mapIndexed { i, was -> if (i == set) reps else was }))
                }
            }
        }
        RepsKind.MAX -> Column(Modifier.padding(bottom = 10.dp)) { title() }
        RepsKind.TOTAL -> IntStrip(label, block.totalReps ?: 20, 1..300, colors, title = title) { onChange(block.copy(totalReps = it)) }
    }
}

/** Every set with its reps, the [chosen] one is what the strip under them changes. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SetTiles(reps: List<Int>, chosen: Int, colors: RedesignColors, onChoose: (Int) -> Unit) = FlowRow(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp).selectableGroup(),
    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(6.dp)
) {
    reps.forEachIndexed { i, count ->
        val on = i == chosen
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(18.dp))
                .background(if (on) colors.pick else colors.track)
                .selectable(on, role = Role.Tab) { onChoose(i) }
                .widthIn(min = 64.dp).heightIn(min = 56.dp).padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
        ) {
            val ink = if (on) colors.onPick else colors.on
            Text(
                stringResource(Res.string.set_number, i + 1), fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.SemiBold,
                color = if (on) ink else colors.onVariant, maxLines = 1
            )
            Text("$count", fontSize = 19.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold, color = ink, maxLines = 1)
        }
    }
}

/** The rest after this block's sets: the exercise's own, one of the usual ones, or any other, which has its strip. */
@Composable
private fun BlockRest(block: PrescriptionBlock, index: Int, colors: RedesignColors, tick: () -> Unit, onChange: (PrescriptionBlock) -> Unit) {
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
}

/** Something of the block with what it is now; a tap opens what changes it under it. */
@Composable
private fun FoldedRow(label: String, value: String, open: Boolean, colors: RedesignColors, onToggle: () -> Unit, content: @Composable () -> Unit) {
    SheetRowSeparator(colors, inset = 16.dp)
    Row(
        modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onToggle).heightIn(min = 54.dp).padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold, color = colors.on)
        Text(
            value.ifBlank { "—" }, Modifier.weight(1f), fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold, color = colors.onVariant,
            textAlign = TextAlign.End, maxLines = 1, overflow = TextOverflow.Ellipsis
        )
        Chevron(open, colors)
    }
    Unfolding(open) { Column(Modifier.padding(bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { content() } }
}

/** The kinds a title can be changed to, under it. */
@Composable
private fun Choices(open: Boolean, content: @Composable () -> Unit) =
    Unfolding(open) { Box(Modifier.padding(start = 8.dp, end = 8.dp, top = 4.dp, bottom = 6.dp)) { content() } }

@Composable
private fun Unfolding(open: Boolean, content: @Composable () -> Unit) = AnimatedVisibility(
    visible = open,
    enter = fadeIn(tween(RedesignMotion.OPEN)) + expandVertically(tween(RedesignMotion.OPEN, easing = RedesignMotion.Smooth)),
    exit = fadeOut(tween(RedesignMotion.CLOSE)) + shrinkVertically(tween(RedesignMotion.CLOSE, easing = RedesignMotion.Smooth))
) { content() }

@Composable
private fun Chevron(open: Boolean, colors: RedesignColors) {
    val turn by animateFloatAsState(if (open) 180f else 0f, tween(RedesignMotion.OPEN, easing = RedesignMotion.Smooth), label = "chevron")
    Icon(
        Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = colors.onVariant,
        modifier = Modifier.size(20.dp).graphicsLayer { rotationZ = turn }
    )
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
