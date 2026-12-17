package com.emanuel5014.trainable.ui.screens.workout

import com.emanuel5014.trainable.ui.guide.guideAnchor
import com.emanuel5014.trainable.ui.guide.GuideTip
import com.emanuel5014.trainable.ui.util.uppercaseUi
import com.emanuel5014.trainable.ui.theme.OnSurfaceVariant
import com.emanuel5014.trainable.ui.components.exerciseRowEquipment
import com.emanuel5014.trainable.ui.components.LocalExercisePlatformUi
import androidx.compose.animation.animateContentSize
import com.emanuel5014.trainable.ui.components.motion.WorkoutMotion
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.semantics
import androidx.compose.material.icons.rounded.Info
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DesignServices
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.platform.LocalDensity
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.edit_program
import com.emanuel5014.trainable.sharedui.resources.emom_use_timer
import com.emanuel5014.trainable.sharedui.resources.exercise_detail_open
import com.emanuel5014.trainable.sharedui.resources.exercise_tools_group
import com.emanuel5014.trainable.sharedui.resources.one_rep_max_missing
import com.emanuel5014.trainable.sharedui.resources.one_rep_max_value
import com.emanuel5014.trainable.sharedui.resources.superset
import com.emanuel5014.trainable.sharedui.resources.swap_exercise
import com.emanuel5014.trainable.sharedui.resources.time_reps_value
import com.emanuel5014.trainable.sharedui.resources.toggle_superset_with_next
import com.emanuel5014.trainable.sharedui.resources.week_short
import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.domain.prescription.IntensityType
import com.emanuel5014.trainable.domain.prescription.PrescriptionExpander
import com.emanuel5014.trainable.domain.prescription.PrescriptionLabels
import com.emanuel5014.trainable.ui.components.PrescriptionPill
import com.emanuel5014.trainable.ui.components.ProgramEditPill
import com.emanuel5014.trainable.ui.components.ExerciseSetupAddChip
import com.emanuel5014.trainable.ui.components.ExerciseSetupCard
import com.emanuel5014.trainable.ui.components.ExerciseSetupLine
import com.emanuel5014.trainable.ui.components.ProgressionSuggestionCard
import com.emanuel5014.trainable.ui.theme.Error
import com.emanuel5014.trainable.ui.theme.OnPrimary
import com.emanuel5014.trainable.ui.theme.OnSecondaryContainer
import com.emanuel5014.trainable.ui.theme.OnSurface
import com.emanuel5014.trainable.ui.theme.Primary
import com.emanuel5014.trainable.ui.theme.SecondaryContainer
import com.emanuel5014.trainable.ui.glass.headerGlassOn
import com.emanuel5014.trainable.ui.glass.headerGroupGlass
import com.emanuel5014.trainable.ui.theme.Surface
import com.emanuel5014.trainable.ui.theme.Tertiary
import kotlin.math.abs
import kotlin.math.roundToInt

private val COMPACT_HEIGHT = 56.dp
/** What the one-line machine setup adds under the collapsed header (issue #67). */
private val COMPACT_SETUP_HEIGHT = 40.dp
private const val EXPANDED_ID = "expanded"
private const val COMPACT_ID = "compact"

/**
 * What sits above the sets of a strength or timed exercise. Expanded: the pills of what the exercise prescribes (and
 * the superset and EMOM badges), the tools of the exercise, its name with the media thumbnail and the progression
 * card. Once the sets are scrolled it collapses ([collapse]) to one row: name, week and tools.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExerciseHeader(
    targetExState: WorkoutExerciseState,
    targetIndex: Int,
    state: WorkoutState,
    ui: WorkoutScreenUiState,
    viewModel: WorkoutModel,
    languageCode: String,
    exerciseMedia: Map<Int, String>,
    largeMediaVisible: Boolean,
    pickMedia: (Int) -> Unit,
    prescriptionLabels: PrescriptionLabels,
    onOpenDetail: (Int) -> Unit,
    collapse: HeaderCollapseState
) {
    // Both are composed only while they can be seen: the tools of the one that is gone cannot be tapped
    val showExpanded by remember(collapse) { derivedStateOf { collapse.fraction < 0.99f } }
    val showCompact by remember(collapse) { derivedStateOf { collapse.fraction > 0.01f } }
    // The machine setup of the exercise (issue #67): null when it has none or the setting hides it
    val setupNotes by viewModel.exerciseSetupNotes.collectAsState()
    // On a specific piece of equipment its own setup, else the exercise's
    val allEquipment by viewModel.equipment.collectAsState()
    val equipmentSetup = allEquipment.firstOrNull { it.id == targetExState.equipmentId }?.setupNote?.takeIf { it.isNotBlank() }
    val setupNote = (equipmentSetup ?: setupNotes[targetExState.exercise.id])?.takeIf { state.exerciseSetupVisible }
    val compactHeight = if (setupNote != null) COMPACT_HEIGHT + COMPACT_SETUP_HEIGHT else COMPACT_HEIGHT
    Layout(
        modifier = Modifier.fillMaxWidth().clipToBounds(),
        content = {
            if (showExpanded) {
                Box(Modifier.layoutId(EXPANDED_ID).graphicsLayer { alpha = HeaderCollapse.expandedAlpha(collapse.fraction) }) {
                    ExpandedHeader(
                        targetExState, targetIndex, state, ui, viewModel, languageCode, exerciseMedia,
                        largeMediaVisible, pickMedia, prescriptionLabels, onOpenDetail, setupNote
                    )
                }
            }
            if (showCompact) {
                Box(Modifier.layoutId(COMPACT_ID).graphicsLayer { alpha = HeaderCollapse.compactAlpha(collapse.fraction) }) {
                    CompactHeader(targetExState, targetIndex, state, ui, viewModel, languageCode, onOpenDetail, setupNote)
                }
            }
        }
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val compactPx = compactHeight.roundToPx()
        val expanded = measurables.firstOrNull { it.layoutId == EXPANDED_ID }
            ?.measure(Constraints(minWidth = width, maxWidth = width, minHeight = 0, maxHeight = Constraints.Infinity))
        if (expanded != null) {
            val travel = (expanded.height - compactPx).coerceAtLeast(0).toFloat()
            if (abs(collapse.travelPx - travel) > 0.5f) collapse.updateTravel(travel)
        }
        val compact = measurables.firstOrNull { it.layoutId == COMPACT_ID }?.measure(Constraints.fixed(width, compactPx))
        val expandedHeight = expanded?.height ?: (compactPx + collapse.travelPx.roundToInt())
        val height = lerp(expandedHeight, compactPx, collapse.fraction)
        layout(width, height) {
            expanded?.placeRelative(0, 0)
            compact?.placeRelative(0, 0)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ExpandedHeader(
    targetExState: WorkoutExerciseState,
    targetIndex: Int,
    state: WorkoutState,
    ui: WorkoutScreenUiState,
    viewModel: WorkoutModel,
    languageCode: String,
    exerciseMedia: Map<Int, String>,
    largeMediaVisible: Boolean,
    pickMedia: (Int) -> Unit,
    prescriptionLabels: PrescriptionLabels,
    onOpenDetail: (Int) -> Unit,
    setupNote: String?
) {
    val toolsOnOwnRow = HeaderLayout.toolsOnOwnRow(
        widthDp = workoutWindowWidthDp().toFloat(),
        fontScale = LocalDensity.current.fontScale
    )
    Column(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            if (toolsOnOwnRow) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    ExerciseTools(targetExState, targetIndex, state, ui, viewModel, onOpenDetail)
                }
                Spacer(modifier = Modifier.height(8.dp))
                HeaderPills(targetExState, targetIndex, state, ui, prescriptionLabels, Modifier.fillMaxWidth())
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    HeaderPills(targetExState, targetIndex, state, ui, prescriptionLabels, Modifier.weight(1f))
                    ExerciseTools(targetExState, targetIndex, state, ui, viewModel, onOpenDetail)
                }
            }
            val exerciseDisplayName = ExerciseTranslations.translate(targetExState.exercise.nome, languageCode)
            Spacer(modifier = Modifier.height(8.dp))
            // The type of equipment (barbell, cable...) is a quiet line over the name: it never changes, unlike the
            // specific cable or machine picked below. An exercise without a type has no line.
            exerciseRowEquipment(targetExState.exercise)?.let { equipmentType ->
                val category = ExerciseTranslations.translateCategory(targetExState.exercise.categoria, languageCode)
                Text(
                    text = "$category · $equipmentType".uppercaseUi(),
                    style = MaterialTheme.typography.labelMedium,
                    color = OnSurfaceVariant,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
            }
            if (state.exerciseMediaEnabled) {
                // The thumbnail takes width from the name, so the name steps down one size
                // to wrap onto the same number of lines it did at full width.
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = exerciseDisplayName,
                        style = MaterialTheme.typography.headlineMedium,
                        color = OnSurface,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.weight(1f)
                    )
                    LocalExercisePlatformUi.current.MediaSlot(
                        fileName = exerciseMedia[targetExState.exercise.id],
                        onOpen = { ui.mediaViewer = targetExState.exercise.id to exerciseDisplayName },
                        onAdd = { pickMedia(targetExState.exercise.id) },
                        size = workoutMediaThumbSize(),
                        playing = !largeMediaVisible
                    )
                }
            } else {
                Text(
                    text = exerciseDisplayName,
                    style = MaterialTheme.typography.displaySmall,
                    color = OnSurface,
                    fontWeight = FontWeight.Black
                )
            }
            // Which cable or machine (its weights are kept apart), then how it is set up (issue #67)
            val allEquipment by viewModel.equipment.collectAsState()
            val equipmentName = allEquipment.firstOrNull { it.id == targetExState.equipmentId }?.name
            val openSetup = {
                ui.setupSheetEquipment = targetExState.equipmentId
                ui.setupSheetFor = targetExState.exercise.id to exerciseDisplayName
            }
            val showEquipment = !targetExState.isCardio
            if (showEquipment || state.exerciseSetupVisible) {
                Spacer(modifier = Modifier.height(12.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (showEquipment) EquipmentChip(name = equipmentName, onClick = { ui.equipmentSheetFor = targetIndex })
                    if (state.exerciseSetupVisible && setupNote == null) ExerciseSetupAddChip(onClick = openSetup)
                }
                if (state.exerciseSetupVisible && setupNote != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    ExerciseSetupCard(note = setupNote, onClick = openSetup)
                }
                val start = targetExState.equipmentStart
                if (equipmentName != null && start != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    EquipmentStartCard(
                        equipmentName = equipmentName,
                        fromName = allEquipment.firstOrNull { it.id == start.fromEquipmentId }?.name,
                        start = start,
                        weightUnit = state.weightUnit,
                        onStart = { viewModel.startFromOtherEquipment(targetIndex) },
                        onDismiss = { viewModel.dismissEquipmentStart(targetIndex) }
                    )
                } else if (equipmentName != null && targetExState.previousPerformance != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    EquipmentWeightsLine(name = equipmentName)
                }
            }
        }

        // Only with the switch in Workout settings; a deload workout does not progress: its weights are the deload share of the last normal ones
        targetExState.progressionToShow?.takeIf { state.progressionSuggestionEnabled && !state.isDeload }?.let { suggestion ->
            ProgressionSuggestionCard(
                suggestion = suggestion,
                weightUnit = state.weightUnit,
                onApply = { viewModel.applyProgression(targetIndex) },
                onDismiss = { viewModel.dismissProgression(targetIndex) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, bottom = 12.dp)
            )
        }
    }
}

/** One row of the name, the week and the tools: the header once the sets have been scrolled. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CompactHeader(
    targetExState: WorkoutExerciseState,
    targetIndex: Int,
    state: WorkoutState,
    ui: WorkoutScreenUiState,
    viewModel: WorkoutModel,
    languageCode: String,
    onOpenDetail: (Int) -> Unit,
    setupNote: String?
) {
    val exerciseDisplayName = ExerciseTranslations.translate(targetExState.exercise.nome, languageCode)
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(COMPACT_HEIGHT)
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = exerciseDisplayName,
                style = MaterialTheme.typography.titleMedium,
                color = OnSurface,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (targetExState.isAdvanced) {
                state.programWeek?.let { week ->
                    PrescriptionPill(
                        text = stringResource(Res.string.week_short, week),
                        containerColor = Primary,
                        contentColor = OnPrimary,
                        emphasized = true
                    )
                }
            }
            ExerciseTools(targetExState, targetIndex, state, ui, viewModel, onOpenDetail)
        }
        // The setup stays readable once the header is collapsed, on one line
        if (setupNote != null) {
            ExerciseSetupLine(
                note = setupNote,
                onClick = {
                    ui.setupSheetEquipment = targetExState.equipmentId
                    ui.setupSheetFor = targetExState.exercise.id to exerciseDisplayName
                },
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 4.dp)
            )
        }
    }
}

/**
 * What the exercise prescribes, as pills: the week and the 1RM it is loaded from (an advanced exercise), or sets by
 * reps, then the story of a changed program, and the superset and EMOM badges.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeaderPills(
    targetExState: WorkoutExerciseState,
    targetIndex: Int,
    state: WorkoutState,
    ui: WorkoutScreenUiState,
    prescriptionLabels: PrescriptionLabels,
    modifier: Modifier
) {
    // An advanced exercise reads what the current week prescribes: the plan's own
    // sets and reps targets are only kept in step with the first week
    val weekTargets = if (targetExState.isAdvanced) {
        PrescriptionExpander.legacyTargets(targetExState.blocks)
    } else null
    val setsCount = weekTargets?.first ?: targetExState.sets.size
    val repsCount = if (targetExState.isTimeAndReps) {
        val sec = targetExState.timeTargetSeconds ?: targetExState.sets.firstOrNull()?.timeSeconds ?: 45
        stringResource(Res.string.time_reps_value, sec, targetExState.repsGoal ?: 0)
    } else if (targetExState.isTimeAndWeight) {
        val sec = targetExState.timeTargetSeconds ?: targetExState.sets.firstOrNull()?.timeSeconds ?: 45
        "${sec}s"
    } else {
        weekTargets?.second ?: targetExState.repsDisplay.takeIf { it.isNotBlank() } ?: run {
            if (targetExState.sets.isEmpty()) "0"
            else {
                val allReps = targetExState.sets.map { it.reps }
                if (allReps.distinct().size == 1) allReps.first().toString()
                else allReps.joinToString("-")
            }
        }
    }
    FlowRow(
        modifier = modifier.animateContentSize(WorkoutMotion.spatial()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        itemVerticalAlignment = Alignment.CenterVertically
    ) {
        if (targetExState.isAdvanced) {
            state.programWeek?.let { week ->
                PrescriptionPill(
                    text = stringResource(Res.string.week_short, week),
                    containerColor = Primary,
                    contentColor = OnPrimary,
                    emphasized = true
                )
            }
            val usesPercent = targetExState.blocks.any { it.intensityType == IntensityType.PERCENT }
            if (usesPercent) {
                PrescriptionPill(
                    text = targetExState.oneRepMaxKg?.let { stringResource(Res.string.one_rep_max_value, prescriptionLabels.weight(it)) }
                        ?: stringResource(Res.string.one_rep_max_missing),
                    containerColor = if (targetExState.oneRepMaxKg != null) Primary.copy(alpha = 0.12f) else Error.copy(alpha = 0.12f),
                    contentColor = if (targetExState.oneRepMaxKg != null) Primary else Error
                )
            } else {
                Text(
                    text = "$setsCount × $repsCount",
                    style = MaterialTheme.typography.titleMedium,
                    color = Primary,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            // The program of this exercise was changed during the workout: tap for the story
            targetExState.lastProgramEdit?.let { edit ->
                ProgramEditPill(edit, Modifier.clickable { ui.programHistoryFor = targetIndex })
            }
        } else {
            Text(
                text = "$setsCount × $repsCount",
                style = MaterialTheme.typography.titleMedium,
                color = Primary,
                fontWeight = FontWeight.ExtraBold
            )
        }
        if (targetExState.emomStartIndex != null && targetExState.exercise.id in ui.emomManualExercises) {
            BadgePill(
                text = stringResource(Res.string.emom_use_timer),
                color = Tertiary,
                onClick = { ui.emomManualExercises = ui.emomManualExercises - targetExState.exercise.id }
            )
        }
        if (targetExState.supersetId != null) {
            BadgePill(text = stringResource(Res.string.superset).uppercaseUi(), color = Primary, onClick = null)
        }
    }
}

/** The superset and EMOM badges: a timer icon and a word in a pill of the colour of the badge. */
@Composable
private fun BadgePill(text: String, color: androidx.compose.ui.graphics.Color, onClick: (() -> Unit)?) {
    val content: @Composable () -> Unit = {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Timer,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                color = color,
                fontWeight = FontWeight.Black
            )
        }
    }
    if (onClick != null) {
        Surface(onClick = onClick, color = color.copy(alpha = 0.15f), shape = RoundedCornerShape(8.dp), content = content)
    } else {
        Surface(color = color.copy(alpha = 0.1f), shape = RoundedCornerShape(8.dp), content = content)
    }
}

/**
 * The tools of the exercise in one tonal group, in the order they always had: link to the next exercise as a
 * superset, edit the program, details, swap. 44 dp wide each and 48 dp tall.
 */
@Composable
fun ExerciseTools(
    targetExState: WorkoutExerciseState,
    targetIndex: Int,
    state: WorkoutState,
    ui: WorkoutScreenUiState,
    viewModel: WorkoutModel,
    onOpenDetail: (Int) -> Unit
) {
    val groupLabel = stringResource(Res.string.exercise_tools_group)
    val glass = headerGlassOn()
    // The neutral icon colour: on the tonal group it is the container's own, on glass it is the plain one
    val neutral = if (glass) OnSurface else OnSecondaryContainer
    Row(
        modifier = Modifier
            .guideAnchor(GuideTip.WorkoutTools, enabled = targetIndex == state.currentExerciseIndex)
            .then(
                if (glass) Modifier.headerGroupGlass()
                else Modifier.clip(RoundedCornerShape(16.dp)).background(SecondaryContainer)
            )
            .semantics { contentDescription = groupLabel },
        horizontalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        if (targetIndex < state.exercises.lastIndex) {
            val nextEx = state.exercises[targetIndex + 1]
            val isLinked = targetExState.supersetId != null && targetExState.supersetId == nextEx.supersetId
            ToolButton(
                icon = if (isLinked) Icons.Rounded.LinkOff else Icons.Rounded.Link,
                description = stringResource(Res.string.toggle_superset_with_next),
                tint = if (isLinked) Primary else neutral,
                onClick = { viewModel.toggleSupersetWithNext(targetIndex) }
            )
        }
        if (targetExState.isAdvanced && !targetExState.isCardio && !targetExState.isTimed) {
            ToolButton(
                icon = Icons.Rounded.DesignServices,
                description = stringResource(Res.string.edit_program),
                tint = if (targetExState.lastProgramEdit != null) Primary else neutral,
                onClick = { ui.programEditFor = targetIndex }
            )
        }
        if (!targetExState.isCardio) {
            ToolButton(
                icon = Icons.Rounded.Info,
                description = stringResource(Res.string.exercise_detail_open),
                tint = neutral,
                onClick = { onOpenDetail(targetExState.exercise.id) }
            )
        }
        ToolButton(
            icon = Icons.Rounded.SwapHoriz,
            description = stringResource(Res.string.swap_exercise),
            tint = neutral,
            onClick = { ui.showSwapExerciseSheet = true }
        )
    }
}

@Composable
private fun ToolButton(icon: androidx.compose.ui.graphics.vector.ImageVector, description: String, tint: androidx.compose.ui.graphics.Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(width = 44.dp, height = 48.dp)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(imageVector = icon, contentDescription = description, tint = tint, modifier = Modifier.size(24.dp))
    }
}
