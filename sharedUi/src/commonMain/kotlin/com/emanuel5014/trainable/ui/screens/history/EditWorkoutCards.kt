package com.emanuel5014.trainable.ui.screens.history

import com.emanuel5014.trainable.data.local.entity.kind
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.SyncAlt
import androidx.compose.material.icons.rounded.Timelapse
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.data.local.entity.CardioExerciseLogs
import com.emanuel5014.trainable.data.local.entity.CardioLogEntity
import com.emanuel5014.trainable.data.local.entity.ExerciseEntity
import com.emanuel5014.trainable.data.local.entity.SessionPrescriptionEditEntity
import com.emanuel5014.trainable.data.local.entity.SetLogEntity
import com.emanuel5014.trainable.data.local.entity.SetLogKind
import com.emanuel5014.trainable.data.local.entity.toPrescriptionBlocks
import com.emanuel5014.trainable.domain.exercise.CardioNames
import com.emanuel5014.trainable.domain.prescription.PrescriptionFormatter
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.add
import com.emanuel5014.trainable.sharedui.resources.add_workout_exercise_count
import com.emanuel5014.trainable.sharedui.resources.block_header
import com.emanuel5014.trainable.sharedui.resources.cancel
import com.emanuel5014.trainable.sharedui.resources.cardio_cat_label
import com.emanuel5014.trainable.sharedui.resources.change
import com.emanuel5014.trainable.sharedui.resources.delete
import com.emanuel5014.trainable.sharedui.resources.edit
import com.emanuel5014.trainable.sharedui.resources.exercise_type_time_and_reps
import com.emanuel5014.trainable.sharedui.resources.exercise_type_time_and_weight
import com.emanuel5014.trainable.sharedui.resources.extra_badge
import com.emanuel5014.trainable.sharedui.resources.link_with_next
import com.emanuel5014.trainable.sharedui.resources.move_down
import com.emanuel5014.trainable.sharedui.resources.move_up
import com.emanuel5014.trainable.sharedui.resources.prescription
import com.emanuel5014.trainable.sharedui.resources.superset
import com.emanuel5014.trainable.sharedui.resources.unlink_superset
import com.emanuel5014.trainable.ui.components.DeletedExercisePill
import com.emanuel5014.trainable.ui.components.LocalAdvancedProgramming
import com.emanuel5014.trainable.ui.components.LocalPrescriptionText
import com.emanuel5014.trainable.ui.components.ProgramEditHistoryDialog
import com.emanuel5014.trainable.ui.components.ProgramEditPill
import com.emanuel5014.trainable.ui.components.RestoreExerciseDialog
import com.emanuel5014.trainable.ui.components.SetLogBadges
import com.emanuel5014.trainable.ui.components.cardioSetValueText
import com.emanuel5014.trainable.ui.components.rememberPrescriptionLabels
import com.emanuel5014.trainable.ui.components.setValueText
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignCard
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.SheetRowSeparator
import com.emanuel5014.trainable.ui.redesign.SmallBadge
import com.emanuel5014.trainable.ui.redesign.redesignButton
import com.emanuel5014.trainable.ui.redesign.redesignPress
import com.emanuel5014.trainable.ui.redesign.redesignSurface
import com.emanuel5014.trainable.ui.screens.settings.settingsColors
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private val JointCorner = 8.dp

/** A card, with smaller corners where it lies against another one of its superset. */
internal fun joinedShape(above: Boolean, below: Boolean): RoundedCornerShape {
    val top = if (above) JointCorner else Redesign.CardRadius
    val bottom = if (below) JointCorner else Redesign.CardRadius
    return RoundedCornerShape(top, top, bottom, bottom)
}

/** "lun 7 dic 2026 · 52m · 6 exercises" in a card that opens the sheet that changes them. */
@Composable
internal fun SessionDetailsCard(timestamp: Long, durationMs: Long?, exerciseCount: Int, colors: RedesignColors, onClick: () -> Unit) {
    val date = remember(timestamp) { formatSessionDate(timestamp, longMonth = false) }
    val length = durationMs?.takeIf { it > 0L }?.let {
        val minutes = it / 60_000
        if (minutes >= 60) "${minutes / 60}h ${minutes % 60}m" else "${minutes}m"
    }
    RedesignCard(colors.cardMid, Modifier.fillMaxWidth(), contentPadding = PaddingValues(start = 18.dp, end = 14.dp, top = 14.dp, bottom = 14.dp), onClick = onClick) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                DetailLine(Icons.Rounded.CalendarMonth, date, colors)
                if (length != null) DetailLine(Icons.Rounded.Timer, length, colors)
                DetailLine(
                    Icons.Rounded.FitnessCenter, pluralStringResource(Res.plurals.add_workout_exercise_count, exerciseCount, exerciseCount), colors, quiet = true
                )
            }
            Box(Modifier.size(Redesign.TopControl).background(colors.cardHigh, CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Edit, contentDescription = stringResource(Res.string.edit), tint = colors.on, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun DetailLine(icon: ImageVector, text: String, colors: RedesignColors, quiet: Boolean = false) =
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = if (quiet) colors.onVariant else colors.accent, modifier = Modifier.size(18.dp))
        Text(text, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, color = if (quiet) colors.onVariant else colors.on)
    }

/** What can be done to an exercise of the workout and to its sets. */
internal interface ExerciseEditActions {
    fun editSet(set: SetLogEntity)
    fun addSet()
    fun moveSet(set: SetLogEntity, up: Boolean)
    fun move(up: Boolean)
    fun toggleSuperset()
    fun swap()
    fun editPrescription()
    fun restore()
    fun delete()
}

@Composable
internal fun ExerciseEditCard(
    exerciseState: EditExerciseState,
    languageCode: String,
    shape: RoundedCornerShape,
    isFirst: Boolean,
    isLast: Boolean,
    isSuperset: Boolean,
    isLinked: Boolean,
    weightUnit: String,
    /** Changes made to the prescription of this exercise while the workout was done, oldest first. */
    programEdits: List<SessionPrescriptionEditEntity>,
    actions: ExerciseEditActions,
    modifier: Modifier = Modifier
) {
    val colors = settingsColors()
    val exercise = exerciseState.exercise
    val name = ExerciseTranslations.translate(exercise.nome, languageCode)
    val sets = exerciseState.sets
    val kind = sets.kind
    var showProgramEdits by remember { mutableStateOf(false) }
    val advancedOn = LocalAdvancedProgramming.current
    EditCard(
        category = ExerciseTranslations.translateCategory(exercise.categoria, languageCode), name = name, deleted = exercise.isDeleted,
        shape = shape, colors = colors, modifier = modifier, onRestore = actions::restore,
        buttons = {
            MoveButtons(isFirst, isLast, colors, actions::move)
            if (!isLast) CardButton(
                if (isLinked) Icons.Rounded.LinkOff else Icons.Rounded.Link,
                stringResource(if (isLinked) Res.string.unlink_superset else Res.string.link_with_next), colors, onClick = actions::toggleSuperset
            )
            CardButton(Icons.Rounded.SyncAlt, stringResource(Res.string.change), colors, onClick = actions::swap)
            CardButton(Icons.Outlined.Delete, stringResource(Res.string.delete), colors, danger = true, onClick = actions::delete)
        },
        badges = {
            programEdits.lastOrNull()?.let { ProgramEditPill(it, Modifier.clip(CircleShape).clickable { showProgramEdits = true }) }
            if (isSuperset) SmallBadge(stringResource(Res.string.superset), colors, icon = Icons.Rounded.Link)
            if (kind.isTimed) SmallBadge(
                stringResource(if (kind == SetLogKind.TIME_AND_REPS) Res.string.exercise_type_time_and_reps else Res.string.exercise_type_time_and_weight), colors,
                icon = if (kind == SetLogKind.TIME_AND_REPS) Icons.Rounded.Timelapse else Icons.Rounded.Timer
            )
        },
        footer = {
            CardTextButton(Icons.Rounded.Add, stringResource(Res.string.add), colors, actions::addSet)
            if (!kind.isTimed && advancedOn) CardTextButton(Icons.Rounded.Percent, stringResource(Res.string.prescription), colors, actions::editPrescription)
        }
    ) {
        val headers = if (advancedOn && sets.any { it.blockIndex != null }) blockHeaders(sets, weightUnit) else emptyMap()
        sets.forEachIndexed { index, set ->
            val header = headers[index]
            if (index > 0) SheetRowSeparator(colors, inset = if (header == null) 56.dp else 0.dp)
            if (header != null) Text(
                header, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Bold, color = colors.accent,
                modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 2.dp).semantics { heading() }
            )
            SetEditRow(
                number = set.numeroSerie, value = setValueText(set, weightUnit), note = set.note, colors = colors, onEdit = { actions.editSet(set) },
                badges = { SetLogBadges(set) }
            ) {
                RowArrow(Icons.Rounded.KeyboardArrowUp, stringResource(Res.string.move_up), index > 0, colors) { actions.moveSet(set, up = true) }
                RowArrow(Icons.Rounded.KeyboardArrowDown, stringResource(Res.string.move_down), index < sets.lastIndex, colors) { actions.moveSet(set, up = false) }
            }
        }
    }
    if (showProgramEdits) ProgramEditHistoryDialog(exerciseName = name, edits = programEdits, weightUnit = weightUnit, onDismiss = { showProgramEdits = false })
}

/** The line over the first set of every block, by the index of that set: "Block 1 · 4 × 8 @ 75%", or "Extra". */
@Composable
private fun blockHeaders(sets: List<SetLogEntity>, weightUnit: String): Map<Int, String> {
    val text = LocalPrescriptionText.current
    val labels = rememberPrescriptionLabels(weightUnit)
    val blocks = remember(sets) {
        val indexes = sets.filter { it.blockIndex != null && !it.isExtra }.map { it.blockIndex!! }.distinct().sorted()
        indexes.zip(sets.toPrescriptionBlocks()).toMap()
    }
    val headers = mutableMapOf<Int, String>()
    sets.forEachIndexed { index, set ->
        val previous = sets.getOrNull(index - 1)
        if (index > 0 && previous?.blockIndex == set.blockIndex && previous?.isExtra == set.isExtra) return@forEachIndexed
        val block = if (set.isExtra) null else set.blockIndex?.let { blocks[it] }
        if (block != null) headers[index] = stringResource(
            Res.string.block_header, (set.blockIndex ?: 0) + 1,
            (listOf(PrescriptionFormatter.headline(block, labels)) + block.techniques.map { text.technique(it) }).joinToString(" · ")
        ) else if (set.isExtra) headers[index] = stringResource(Res.string.extra_badge)
    }
    return headers
}

@Composable
internal fun CardioEditCard(
    cardio: CardioExerciseLogs,
    exercises: Map<Int, ExerciseEntity>,
    languageCode: String,
    isFirst: Boolean,
    isLast: Boolean,
    onEditSet: (CardioLogEntity) -> Unit,
    onAddSet: () -> Unit,
    onDelete: () -> Unit,
    onMove: (up: Boolean) -> Unit,
    /** Adds the linked exercise back to the exercise list when the user deleted it from there. */
    onRestoreExercise: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = settingsColors()
    // Only a row linked to an exercise can be greyed: an unlinked one shows as before
    val linked = cardio.first.exerciseId?.let { exercises[it] }
    EditCard(
        category = stringResource(Res.string.cardio_cat_label), name = CardioNames.of(cardio.first, exercises, languageCode), deleted = linked?.isDeleted == true,
        shape = joinedShape(above = false, below = false), colors = colors, modifier = modifier, onRestore = { linked?.let { onRestoreExercise(it.id) } },
        buttons = {
            MoveButtons(isFirst, isLast, colors, onMove)
            CardButton(Icons.Outlined.Delete, stringResource(Res.string.delete), colors, danger = true, onClick = onDelete)
        },
        footer = { CardTextButton(Icons.Rounded.Add, stringResource(Res.string.add), colors, onAddSet) }
    ) {
        cardio.sets.forEachIndexed { index, set ->
            if (index > 0) SheetRowSeparator(colors, inset = 56.dp)
            SetEditRow(index + 1, cardioSetValueText(set), set.note, colors, onEdit = { onEditSet(set) })
        }
    }
}

/** An exercise of the workout: its category and its buttons on one line, its name, its badges, its sets in a panel of their own. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditCard(
    category: String,
    name: String,
    deleted: Boolean,
    shape: RoundedCornerShape,
    colors: RedesignColors,
    onRestore: () -> Unit,
    buttons: @Composable () -> Unit,
    footer: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    badges: @Composable () -> Unit = {},
    sets: @Composable () -> Unit
) {
    var restoring by remember { mutableStateOf(false) }
    Column(modifier.fillMaxWidth().redesignSurface(shape, colors.cardMid).clip(shape).padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                category, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, color = colors.onVariant,
                maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 4.dp, end = 8.dp)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { buttons() }
        }
        Text(
            name, fontSize = 19.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold,
            // Deleted from the exercise list: still in the workout, greyed out
            color = if (deleted) colors.onVariant else colors.on, modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 4.dp).semantics { heading() }
        )
        FlowRow(
            Modifier.padding(start = 4.dp, end = 4.dp, top = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (deleted) DeletedExercisePill(Modifier.clip(CircleShape).clickable { restoring = true })
            badges()
        }
        Column(Modifier.padding(top = 8.dp).fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(colors.cardHigh)) { sets() }
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { footer() }
    }
    if (restoring) RestoreExerciseDialog(
        exerciseNames = listOf(name),
        onRestore = {
            onRestore()
            restoring = false
        },
        onSkip = { restoring = false }, onDismiss = { restoring = false }, skipLabel = stringResource(Res.string.cancel)
    )
}

/** A set that opens to be changed: its number, its value with what there is to say about it, its note, and [trailing] at the end. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SetEditRow(
    number: Int,
    value: String,
    note: String?,
    colors: RedesignColors,
    onEdit: () -> Unit,
    badges: @Composable () -> Unit = {},
    trailing: @Composable () -> Unit = {}
) {
    Row(
        Modifier.fillMaxWidth().redesignPress(role = Role.Button, onClick = onEdit).heightIn(min = 56.dp).padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(32.dp).background(colors.track, CircleShape), contentAlignment = Alignment.Center) {
            Text("$number", fontSize = 15.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = colors.on)
        }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp), itemVerticalAlignment = Alignment.CenterVertically
            ) {
                Text(value, fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold, color = colors.on)
                badges()
            }
            if (!note.isNullOrBlank()) Text(note, fontSize = 13.sp, lineHeight = 17.sp, fontStyle = FontStyle.Italic, color = colors.onVariant)
        }
        trailing()
    }
}

@Composable
private fun MoveButtons(isFirst: Boolean, isLast: Boolean, colors: RedesignColors, onMove: (up: Boolean) -> Unit) {
    CardButton(Icons.Rounded.KeyboardArrowUp, stringResource(Res.string.move_up), colors, enabled = !isFirst) { onMove(true) }
    CardButton(Icons.Rounded.KeyboardArrowDown, stringResource(Res.string.move_down), colors, enabled = !isLast) { onMove(false) }
}

/** A round button of a card. Off, it stays where it is and fades. */
@Composable
private fun CardButton(
    icon: ImageVector, description: String, colors: RedesignColors, enabled: Boolean = true, danger: Boolean = false, onClick: () -> Unit
) = Box(
    Modifier.size(40.dp).redesignButton(CircleShape, colors.cardHigh, enabled = enabled, onClick = onClick), contentAlignment = Alignment.Center
) {
    val ink = if (danger) MaterialTheme.colorScheme.error else colors.on
    Icon(icon, contentDescription = description, tint = ink.copy(alpha = if (enabled) 1f else 0.3f), modifier = Modifier.size(20.dp))
}

@Composable
private fun RowArrow(icon: ImageVector, description: String, enabled: Boolean, colors: RedesignColors, onClick: () -> Unit) = Box(
    Modifier.size(width = 36.dp, height = 44.dp).redesignPress(enabled = enabled, role = Role.Button, onClick = onClick), contentAlignment = Alignment.Center
) { Icon(icon, contentDescription = description, tint = colors.onVariant.copy(alpha = if (enabled) 1f else 0.3f), modifier = Modifier.size(22.dp)) }

@Composable
private fun CardTextButton(icon: ImageVector, label: String, colors: RedesignColors, onClick: () -> Unit) = Row(
    Modifier.redesignButton(CircleShape, colors.cardHigh, onClick = onClick).height(Redesign.TopControl).padding(start = 14.dp, end = 18.dp),
    horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically
) {
    Icon(icon, contentDescription = null, tint = colors.on, modifier = Modifier.size(18.dp))
    Text(label, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on, maxLines = 1)
}
