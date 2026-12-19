package com.emanuel5014.trainable.ui.screens.workout

import com.emanuel5014.trainable.ui.components.menu.rememberMenuKey
import com.emanuel5014.trainable.ui.components.menu.menuKey
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import com.emanuel5014.trainable.ui.redesign.topControlSurface
import com.emanuel5014.trainable.ui.redesign.rememberBreath
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.close_workout
import com.emanuel5014.trainable.sharedui.resources.deload_weights_at
import com.emanuel5014.trainable.sharedui.resources.live_pill_workout
import com.emanuel5014.trainable.sharedui.resources.workout_more_actions
import com.emanuel5014.trainable.ui.components.deload.DeloadBadge
import com.emanuel5014.trainable.ui.components.rememberWorkoutElapsed
import com.emanuel5014.trainable.ui.guide.GuideTip
import com.emanuel5014.trainable.ui.guide.guideAnchor
import com.emanuel5014.trainable.ui.redesign.PageEyebrow
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignText
import com.emanuel5014.trainable.ui.redesign.TopCircleButton
import com.emanuel5014.trainable.ui.redesign.redesignPress
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.screens.history.displayText
import com.emanuel5014.trainable.ui.theme.RitmoInk
import com.emanuel5014.trainable.ui.util.uppercaseUi
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import org.jetbrains.compose.resources.stringResource

/**
 * Over the exercises: the way out, the clock of the workout and what else can be done, then how far along it is, and
 * the name of the workout, which opens its menu.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun WorkoutTopBar(
    state: WorkoutState,
    ui: WorkoutScreenUiState,
    onClose: () -> Unit,
    onNavigateToRoutine: (Int) -> Unit,
    onSetDeload: (Boolean) -> Unit = {},
    onSelectExercise: (Int) -> Unit = {}
) {
    val colors = rememberRedesignColors()
    val fractions = remember(state.exercises) { ExerciseProgress.fractions(state.exercises) }
    RedesignText {
        Column(Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars).padding(top = 7.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().height(Redesign.TopBarHeight).padding(horizontal = Redesign.Margin),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TopCircleButton(Icons.Rounded.Close, stringResource(Res.string.close_workout), colors, polygon = MaterialShapes.Cookie4Sided, onClick = onClose)
                Box(Modifier.weight(1f).padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
                    WorkoutClock(if (state.showWorkoutElapsed) state.sessionStartTime else null, colors)
                }
                TopCircleButton(Icons.Rounded.MoreHoriz, stringResource(Res.string.workout_more_actions), colors, polygon = MaterialShapes.Cookie4Sided) {
                    ui.showActionsSheet = true
                }
            }
            val current = state.currentExercise
            ExerciseProgressStrip(
                fractions = fractions,
                currentIndex = state.currentExerciseIndex,
                completedCount = state.completedExercises,
                modifier = Modifier.guideAnchor(GuideTip.WorkoutStrip, enabled = fractions.size > 1),
                hapticEnabled = state.hapticEnabled,
                currentSets = current?.let { exercise -> if (exercise.isCardio) exercise.cardioSets.map { it.isCompleted } else exercise.sets.map { it.isCompleted } }.orEmpty(),
                // An EMOM running keeps its exercise, like the previous/next buttons
                onSelect = onSelectExercise.takeIf { state.emomRun == null }
            )
            // No strip over it yet: the name keeps its distance from the buttons
            if (fractions.isEmpty()) Spacer(Modifier.height(8.dp))
            WorkoutName(state, ui, colors, onNavigateToRoutine, onSetDeload)
        }
    }
}

/** The line over the exercise: the workout's name, and that it is a deload. It opens what can be done with the workout. */
@Composable
private fun WorkoutName(
    state: WorkoutState,
    ui: WorkoutScreenUiState,
    colors: RedesignColors,
    onNavigateToRoutine: (Int) -> Unit,
    onSetDeload: (Boolean) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    val key = rememberMenuKey()
    val routineId = state.planId?.takeUnless { state.isQuickWorkout }
    Box(Modifier.padding(horizontal = Redesign.Margin)) {
        NameLine(
            state, open, colors,
            Modifier
                .menuKey(key)
                .guideAnchor(GuideTip.WorkoutTitle)
                .redesignPress(role = Role.Button) { open = true }
                .heightIn(min = 40.dp)
        )
        WorkoutTitleMenu(
            expanded = open,
            onDismiss = { open = false },
            key = key,
            keyContent = { NameLine(state, open, colors) },
            canRename = state.allowsExerciseChanges,
            canOpenRoutine = routineId != null,
            isDeload = state.isDeload,
            canOrganize = state.allowsExerciseChanges && state.exercises.isNotEmpty(),
            onOrganize = { ui.showOrganizeSheet = true },
            onRename = {
                ui.newSessionName = state.editableName
                ui.showRenameDialog = true
            },
            onOpenRoutine = { routineId?.let(onNavigateToRoutine) },
            onSetDeload = onSetDeload
        )
    }
}

/** The name, the deload it is and the arrow that turns over while the menu is open. */
@Composable
private fun NameLine(state: WorkoutState, open: Boolean, colors: RedesignColors, modifier: Modifier = Modifier) = Row(
    modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
) {
    PageEyebrow(state.title.displayText(), colors, Modifier.weight(1f, fill = false))
    if (state.isDeload) {
        DeloadBadge(showIcon = false)
        Text(
            stringResource(Res.string.deload_weights_at, "${state.deloadPercent}%"),
            fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, color = colors.onVariant, maxLines = 1
        )
    }
    TitleMenuChevron(open = open, colors = colors)
}

/** "ALLENAMENTO 0:42" in a capsule, the red dot of something live before it; without a clock ([startedAt]) only the word. */
@Composable
private fun WorkoutClock(startedAt: Long?, colors: RedesignColors) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val resumed by lifecycle.currentStateFlow.collectAsState()
    val onScreen = resumed.isAtLeast(Lifecycle.State.STARTED)
    val breath = rememberBreath(onScreen)
    Row(
        modifier = Modifier.height(Redesign.TopControl).topControlSurface(colors).padding(horizontal = 18.dp).semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(8.dp)
                .graphicsLayer { alpha = 1f - 0.6f * (breath?.value ?: 0f) }
                .background(if (colors.dark) RitmoInk.RedDark else RitmoInk.RedLight, CircleShape)
        )
        val label = stringResource(Res.string.live_pill_workout)
        Text(
            if (colors.material) label else label.uppercaseUi(),
            fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = if (colors.material) 0.1.sp else 0.8.sp,
            color = colors.onVariant, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false)
        )
        if (startedAt != null) {
            // Alone in its composable, so that only the digits are drawn again every second
            WorkoutClockDigits(startedAt, onScreen, colors)
        }
    }
}

@Composable
private fun WorkoutClockDigits(startedAt: Long, onScreen: Boolean, colors: RedesignColors) = Text(
    rememberWorkoutElapsed(startedAt, isActive = onScreen),
    style = LocalTextStyle.current.merge(fontFeatureSettings = "tnum"),
    fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.ExtraBold, color = colors.on, maxLines = 1
)
