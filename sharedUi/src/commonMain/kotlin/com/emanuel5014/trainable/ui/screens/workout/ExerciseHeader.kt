package com.emanuel5014.trainable.ui.screens.workout

import com.emanuel5014.trainable.ui.redesign.pillOrigin
import com.emanuel5014.trainable.ui.redesign.themedControl
import com.emanuel5014.trainable.ui.redesign.themedSurface
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.DesignServices
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import com.emanuel5014.trainable.ui.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.domain.prescription.IntensityType
import com.emanuel5014.trainable.domain.prescription.PrescriptionExpander
import com.emanuel5014.trainable.domain.prescription.PrescriptionLabels
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.edit_program
import com.emanuel5014.trainable.sharedui.resources.emom_use_timer
import com.emanuel5014.trainable.sharedui.resources.exercise_detail_open
import com.emanuel5014.trainable.sharedui.resources.exercise_tools_group
import com.emanuel5014.trainable.sharedui.resources.next_exercise_btn
import com.emanuel5014.trainable.sharedui.resources.one_rep_max_missing
import com.emanuel5014.trainable.sharedui.resources.one_rep_max_value
import com.emanuel5014.trainable.sharedui.resources.superset
import com.emanuel5014.trainable.sharedui.resources.swap_exercise
import com.emanuel5014.trainable.sharedui.resources.time_reps_value
import com.emanuel5014.trainable.sharedui.resources.toggle_superset_with_next
import com.emanuel5014.trainable.sharedui.resources.week_short
import com.emanuel5014.trainable.ui.components.ExerciseSetupAddChip
import com.emanuel5014.trainable.ui.components.ExerciseSetupCard
import com.emanuel5014.trainable.ui.components.ExerciseSetupLine
import com.emanuel5014.trainable.ui.components.LocalExercisePlatformUi
import com.emanuel5014.trainable.ui.components.ProgramEditPill
import com.emanuel5014.trainable.ui.components.ProgressionSuggestionCard
import com.emanuel5014.trainable.ui.components.exerciseRowEquipment
import com.emanuel5014.trainable.ui.components.motion.WorkoutMotion
import com.emanuel5014.trainable.ui.guide.GuideTip
import com.emanuel5014.trainable.ui.guide.guideAnchor
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.ShrinkToFit
import com.emanuel5014.trainable.ui.redesign.SmallBadge
import com.emanuel5014.trainable.ui.redesign.benchFold
import com.emanuel5014.trainable.ui.redesign.peek
import com.emanuel5014.trainable.ui.redesign.redesignPress
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import com.emanuel5014.trainable.ui.redesign.PillOrigin
import androidx.compose.material.icons.rounded.EditNote
import com.emanuel5014.trainable.sharedui.resources.cardio_set_note
import org.jetbrains.compose.resources.stringResource

private val COMPACT_HEIGHT = 56.dp
/** What the one-line machine setup adds under the collapsed header (issue #67). */
private val COMPACT_SETUP_HEIGHT = 40.dp
private const val EXPANDED_ID = "expanded"
private const val COMPACT_ID = "compact"

/**
 * What sits above the sets of a strength or timed exercise. Expanded: its name with the media thumbnail, what
 * it prescribes and the tools, the equipment and machine setup, and the progression card. Once the sets are scrolled it collapses ([collapse]) to one row: name, week and tools.
 */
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
    collapse: HeaderCollapseState,
    /** Whether the tools of the exercise are here: in two columns they are over the other one. */
    withTools: Boolean = true
) {
    // Both are composed only while they can be seen: the tools of the one that is gone cannot be tapped
    val showExpanded by remember(collapse) { derivedStateOf { collapse.fraction < 0.99f || !collapse.measured } }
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
                        largeMediaVisible, pickMedia, prescriptionLabels, onOpenDetail, setupNote, withTools
                    )
                }
            }
            if (showCompact) {
                Box(Modifier.layoutId(COMPACT_ID).turning(0).graphicsLayer { alpha = HeaderCollapse.compactAlpha(collapse.fraction) }) {
                    CompactHeader(targetExState, targetIndex, state, ui, viewModel, languageCode, onOpenDetail, setupNote, withTools)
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

/** Between the name and the one that peeks after it. */
private val NameGap = 10.dp
private val NameStyle = TextStyle(fontSize = 40.sp, lineHeight = 46.sp, fontWeight = FontWeight.Medium, letterSpacing = (-1.6).sp)

/**
 * The name of the exercise, as large as it fits: on one line the [next] one peeks in after it, and a tap goes there;
 * a longer name takes two smaller lines.
 */
@Composable
internal fun ExerciseName(name: String, next: String?, colors: RedesignColors, modifier: Modifier = Modifier, onNext: () -> Unit = {}) {
    val measurer = rememberTextMeasurer()
    val style = LocalTextStyle.current.merge(NameStyle)
    val turn = LocalPageTurn.current
    BoxWithConstraints(if (turn != null) modifier.graphicsLayer { translationX = turn.nameOffset() } else modifier) {
        val room = constraints.maxWidth - with(LocalDensity.current) { Redesign.Margin.roundToPx() }
        val width = remember(name, style) { measurer.measure(name, style, softWrap = false, maxLines = 1).size.width }
        val large = width <= room
        val peekAt = if (large && next != null) width + with(LocalDensity.current) { NameGap.toPx() } else null
        if (turn != null) SideEffect { turn.peekAt = peekAt }
        if (large) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(NameGap)) {
            BasicText(
                name, style = style, color = { lerp(colors.on, colors.peek, turn?.nameInk() ?: 0f) }, maxLines = 1, softWrap = false,
                modifier = Modifier.semantics { heading() }
            )
            if (next != null) BasicText(
                next, style = style, color = { lerp(colors.peek, colors.on, turn?.peekInk() ?: 0f) }, maxLines = 1, softWrap = false,
                // Whole, though the screen ends first: it shows more of itself while the page slides
                overflow = TextOverflow.Visible,
                modifier = Modifier.weight(1f).redesignPress(role = Role.Button, onClickLabel = stringResource(Res.string.next_exercise_btn), onClick = onNext)
            )
        } else BasicText(
            text = name,
            style = style.merge(color = colors.on, lineHeight = 1.14.em, letterSpacing = (-0.9).sp),
            autoSize = ShrinkToFit(24.sp, 36.sp),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(end = Redesign.Margin).heightIn(max = 84.dp).semantics { heading() }
        )
    }
}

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
    setupNote: String?,
    withTools: Boolean
) {
    val colors = rememberRedesignColors()
    val toolsOnOwnRow = HeaderLayout.toolsOnOwnRow(
        widthDp = workoutWindowWidthDp().toFloat(),
        fontScale = LocalDensity.current.fontScale
    )
    val name = ExerciseTranslations.translate(targetExState.exercise.nome, languageCode)
    Column(
        modifier = Modifier.fillMaxWidth().padding(start = Redesign.Margin, top = 2.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (state.exerciseMediaEnabled) {
            Row(Modifier.fillMaxWidth().padding(end = Redesign.Margin), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ExerciseName(name, next = null, colors, Modifier.weight(1f))
                Box(Modifier.turning(0)) { LocalExercisePlatformUi.current.MediaSlot(
                    fileName = exerciseMedia[targetExState.exercise.id],
                    onOpen = { ui.mediaViewer = targetExState.exercise.id to name },
                    onAdd = { pickMedia(targetExState.exercise.id) },
                    size = workoutMediaThumbSize(),
                    playing = !largeMediaVisible
                ) }
            }
        } else {
            val next = state.exercises.getOrNull(targetIndex + 1)?.exercise?.nome?.let { ExerciseTranslations.translate(it, languageCode) }
            ExerciseName(name, next, colors, Modifier.fillMaxWidth()) { viewModel.nextExercise() }
        }
        Column(Modifier.fillMaxWidth().turning(1).padding(end = Redesign.Margin), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            // Without the tools beside it the plan has room for the badges
            if (!withTools) FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically
            ) {
                Plan(targetExState, languageCode, colors, Modifier, kindWidth = 240.dp)
                HeaderBadges(targetExState, targetIndex, state, ui, prescriptionLabels, colors)
            } else if (toolsOnOwnRow) {
                Plan(targetExState, languageCode, colors, Modifier.fillMaxWidth())
                ExerciseTools(targetExState, targetIndex, state, ui, viewModel, onOpenDetail)
            } else Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Plan(targetExState, languageCode, colors, Modifier.weight(1f))
                ExerciseTools(targetExState, targetIndex, state, ui, viewModel, onOpenDetail)
            }
            if (withTools) HeaderBadges(targetExState, targetIndex, state, ui, prescriptionLabels, colors)

            // Which cable or machine (its weights are kept apart), then how it is set up (issue #67)
            val allEquipment by viewModel.equipment.collectAsState()
            val equipmentName = allEquipment.firstOrNull { it.id == targetExState.equipmentId }?.name
            val openSetup = { ui.openSetup(targetExState.exercise.id, name, targetExState.equipmentId, fromLine = false) }
            val showEquipment = !targetExState.isCardio
            if (showEquipment || state.exerciseSetupVisible) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (showEquipment) EquipmentChip(equipmentName, { ui.openEquipment(targetIndex) }, Modifier.pillOrigin(ui.equipmentOrigin))
                        if (state.exerciseSetupVisible && setupNote == null) ExerciseSetupAddChip(openSetup, Modifier.pillOrigin(ui.setupOrigin))
                    }
                    if (state.exerciseSetupVisible && setupNote != null) ExerciseSetupCard(setupNote, openSetup, Modifier.pillOrigin(ui.setupOrigin))
                    val start = targetExState.equipmentStart
                    if (equipmentName != null && start != null) {
                        EquipmentStartCard(
                            equipmentName = equipmentName,
                            fromName = allEquipment.firstOrNull { it.id == start.fromEquipmentId }?.name,
                            start = start,
                            weightUnit = state.weightUnit,
                            onStart = { viewModel.startFromOtherEquipment(targetIndex) },
                            onDismiss = { viewModel.dismissEquipmentStart(targetIndex) }
                        )
                    } else if (equipmentName != null && targetExState.previousPerformance != null) EquipmentWeightsLine(name = equipmentName)
                }
            }
            // Only with the switch in Workout settings; a deload workout does not progress: its weights are the deload share of the last normal ones
            targetExState.progressionToShow?.takeIf { state.progressionSuggestionEnabled && !state.isDeload }?.let { suggestion ->
                ProgressionSuggestionCard(
                    suggestion = suggestion,
                    weightUnit = state.weightUnit,
                    onApply = { viewModel.applyProgression(targetIndex) },
                    onDismiss = { viewModel.dismissProgression(targetIndex) },
                    modifier = Modifier.fillMaxWidth(),
                    body = workoutColors().cardMid
                )
            }
        }
    }
}

/** One row of the name, the week and the tools: the header once the sets have been scrolled. */
@Composable
private fun CompactHeader(
    targetExState: WorkoutExerciseState,
    targetIndex: Int,
    state: WorkoutState,
    ui: WorkoutScreenUiState,
    viewModel: WorkoutModel,
    languageCode: String,
    onOpenDetail: (Int) -> Unit,
    setupNote: String?,
    withTools: Boolean
) {
    val colors = rememberRedesignColors()
    val name = ExerciseTranslations.translate(targetExState.exercise.nome, languageCode)
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = Redesign.Margin)) {
        Row(
            modifier = Modifier.fillMaxWidth().height(COMPACT_HEIGHT),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                name, fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.ExtraBold, color = colors.on, maxLines = 1,
                overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)
            )
            // Beside the rest of a phone on a bench the row is half as wide: the name comes first
            if (targetExState.isAdvanced && (benchFold == null || state.remainingRestSeconds <= 0)) state.programWeek?.let { SmallBadge(stringResource(Res.string.week_short, it), colors, strong = true) }
            if (withTools) ExerciseTools(targetExState, targetIndex, state, ui, viewModel, onOpenDetail)
        }
        // The setup stays readable once the header is collapsed, on one line
        if (setupNote != null) ExerciseSetupLine(
            note = setupNote,
            onClick = { ui.openSetup(targetExState.exercise.id, name, targetExState.equipmentId, fromLine = true) },
            modifier = Modifier.padding(bottom = 4.dp).pillOrigin(ui.setupLineOrigin)
        )
    }
}

/** How much the exercise asks for, large, then its muscle and type of equipment. */
@Composable
private fun Plan(targetExState: WorkoutExerciseState, languageCode: String, colors: RedesignColors, modifier: Modifier, kindWidth: Dp = KindWidth) {
    // An advanced exercise reads what the current week prescribes: the plan's own sets and reps targets are only kept
    // in step with the first week
    val weekTargets = if (targetExState.isAdvanced) PrescriptionExpander.legacyTargets(targetExState.blocks) else null
    val seconds = targetExState.timeTargetSeconds ?: targetExState.sets.firstOrNull()?.timeSeconds ?: 45
    val reps = when {
        targetExState.isTimeAndReps -> stringResource(Res.string.time_reps_value, seconds, targetExState.repsGoal ?: 0)
        targetExState.isTimeAndWeight -> "${seconds}s"
        else -> weekTargets?.second ?: targetExState.repsDisplay.takeIf { it.isNotBlank() }
            ?: targetExState.sets.map { it.reps }.let { all -> if (all.distinct().size <= 1) "${all.firstOrNull() ?: 0}" else all.joinToString("-") }
    }
    // One loaded from the 1RM says so in its badges: its sets differ from each other
    val usesPercent = targetExState.isAdvanced && targetExState.blocks.any { it.intensityType == IntensityType.PERCENT }
    val category = ExerciseTranslations.translateCategory(targetExState.exercise.categoria, languageCode)
    val kind = listOfNotNull(category, exerciseRowEquipment(targetExState.exercise)).joinToString(" · ")
    val amount = if (usesPercent) null else "${weekTargets?.first ?: targetExState.sets.size} × $reps"
    val amountStyle = LocalTextStyle.current.merge(fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.6).sp, lineHeight = 1.15.em, color = colors.on)
    val kindStyle = LocalTextStyle.current.merge(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, color = colors.onVariant)
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(modifier) {
        val density = LocalDensity.current
        // A long plan ("5 × 8-6-4-6-8") does not fit beside the muscle even at its smallest: it takes the whole width, over it
        val beside = amount == null || remember(amount, kind, kindWidth, constraints.maxWidth, amountStyle, kindStyle, density) {
            fun width(text: String, style: TextStyle) = measurer.measure(text, style, softWrap = false, maxLines = 1).size.width
            with(density) { width(amount, amountStyle.copy(fontSize = PlanSmallest)) + PlanGap.roundToPx() + minOf(width(kind, kindStyle), kindWidth.roundToPx()) <= constraints.maxWidth }
        }
        if (beside) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(PlanGap)) {
            if (amount != null) PlanAmount(amount, amountStyle, Modifier.weight(1f, fill = false))
            // The muscle over the equipment when they do not fit side by side
            Text(kind, Modifier.widthIn(max = kindWidth), style = kindStyle, maxLines = 2, overflow = TextOverflow.Ellipsis)
        } else Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            PlanAmount(amount.orEmpty(), amountStyle, Modifier)
            Text(kind, style = kindStyle, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

private val PlanGap = 10.dp
private val KindWidth = 108.dp
private val PlanSmallest = 16.sp

/** "5 × 8-6-4-6-8", as large as it fits on a line; one longer than that goes on under itself after a dash, never after the sets. */
@Composable
internal fun PlanAmount(amount: String, style: TextStyle, modifier: Modifier) = BasicText(
    text = amount.replace(' ', '\u00A0').replace("-", "-\u200B"),
    style = style,
    autoSize = ShrinkToFit(PlanSmallest, 30.sp),
    maxLines = 2,
    overflow = TextOverflow.Ellipsis,
    modifier = modifier.heightIn(max = 40.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)).clearAndSetSemantics { text = AnnotatedString(amount) }
)

/** The week and the 1RM an advanced exercise is loaded from, the story of a changed program, superset and EMOM. */
@Composable
private fun HeaderBadges(
    targetExState: WorkoutExerciseState,
    targetIndex: Int,
    state: WorkoutState,
    ui: WorkoutScreenUiState,
    prescriptionLabels: PrescriptionLabels,
    colors: RedesignColors
) {
    val week = state.programWeek?.takeIf { targetExState.isAdvanced }
    val usesPercent = targetExState.isAdvanced && targetExState.blocks.any { it.intensityType == IntensityType.PERCENT }
    val edit = targetExState.lastProgramEdit?.takeIf { targetExState.isAdvanced }
    val manualEmom = targetExState.emomStartIndex != null && targetExState.exercise.id in ui.emomManualExercises
    if (week == null && !usesPercent && edit == null && !manualEmom && targetExState.supersetId == null) return
    FlowRow(
        modifier = Modifier.animateContentSize(WorkoutMotion.spatial()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        itemVerticalAlignment = Alignment.CenterVertically
    ) {
        if (week != null) SmallBadge(stringResource(Res.string.week_short, week), colors, strong = true)
        if (usesPercent) {
            val max = targetExState.oneRepMaxKg
            if (max != null) SmallBadge(stringResource(Res.string.one_rep_max_value, prescriptionLabels.weight(max)), colors)
            else SmallBadge(stringResource(Res.string.one_rep_max_missing), colors, outlined = true)
        }
        // The program of this exercise was changed during the workout: tap for the story
        if (edit != null) ProgramEditPill(edit, Modifier.redesignPress(role = Role.Button) { ui.programHistoryFor = targetIndex })
        if (manualEmom) SmallBadge(
            stringResource(Res.string.emom_use_timer), colors, strong = true, icon = Icons.Rounded.Timer,
            modifier = Modifier.redesignPress(role = Role.Button) { ui.emomManualExercises -= targetExState.exercise.id }
        )
        if (targetExState.supersetId != null) SmallBadge(stringResource(Res.string.superset), colors, icon = Icons.Rounded.Link)
    }
}

/**
 * The tools of the exercise in one capsule, in the order they always had: link to the next exercise as a superset,
 * edit the program, details, swap.
 */
@Composable
fun ExerciseTools(
    targetExState: WorkoutExerciseState,
    targetIndex: Int,
    state: WorkoutState,
    ui: WorkoutScreenUiState,
    viewModel: WorkoutModel,
    onOpenDetail: (Int) -> Unit,
    /** A cardio exercise has no rows with a note each: the note of the set to do opens from here. */
    noteOrigin: PillOrigin? = null,
    noted: Boolean = false
) {
    val colors = rememberRedesignColors()
    val groupLabel = stringResource(Res.string.exercise_tools_group)
    Row(
        modifier = Modifier
            .guideAnchor(GuideTip.WorkoutTools, enabled = targetIndex == state.currentExerciseIndex)
            .height(48.dp)
            .themedSurface(colors)
            .semantics { contentDescription = groupLabel }
            .padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (noteOrigin != null) Box(Modifier.pillOrigin(noteOrigin)) {
            ToolButton(CardioNoteIcon, stringResource(Res.string.cardio_set_note), colors, marked = noted, onClick = noteOrigin::start)
        }
        if (!targetExState.isCardio && targetIndex < state.exercises.lastIndex) {
            val nextEx = state.exercises[targetIndex + 1]
            val isLinked = targetExState.supersetId != null && targetExState.supersetId == nextEx.supersetId
            ToolButton(
                icon = if (isLinked) Icons.Rounded.LinkOff else Icons.Rounded.Link,
                description = stringResource(Res.string.toggle_superset_with_next),
                marked = isLinked,
                colors = colors,
                onClick = { viewModel.toggleSupersetWithNext(targetIndex) }
            )
        }
        if (targetExState.canEditProgram) ToolButton(
            icon = Icons.Rounded.DesignServices,
            description = stringResource(Res.string.edit_program),
            marked = targetExState.lastProgramEdit != null,
            colors = colors,
            onClick = { ui.programEditFor = targetIndex }
        )
        ToolButton(
            icon = Icons.Outlined.Info,
            description = stringResource(Res.string.exercise_detail_open),
            colors = colors,
            onClick = { onOpenDetail(targetExState.exercise.id) }
        )
        ToolButton(
            icon = Icons.Rounded.SwapHoriz,
            description = stringResource(Res.string.swap_exercise),
            colors = colors,
            onClick = { ui.showSwapExerciseSheet = true }
        )
    }
}

internal val CardioNoteIcon get() = Icons.Rounded.EditNote

internal val WorkoutExerciseState.canEditProgram: Boolean get() = isAdvanced && !isCardio && !isTimed

/** [marked]: what the tool does is already on. */
@Composable
private fun ToolButton(icon: ImageVector, description: String, colors: RedesignColors, marked: Boolean = false, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .redesignPress(role = Role.Button, onClick = onClick)
            .then(if (marked) Modifier.padding(4.dp).background(colors.pick, CircleShape) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = description, tint = if (marked) colors.onPick else colors.themedControl().ink, modifier = Modifier.size(22.dp))
    }
}
