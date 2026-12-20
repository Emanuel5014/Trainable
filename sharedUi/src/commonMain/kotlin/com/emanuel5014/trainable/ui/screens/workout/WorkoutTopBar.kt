package com.emanuel5014.trainable.ui.screens.workout

import com.emanuel5014.trainable.ui.redesign.TopActions
import com.emanuel5014.trainable.ui.redesign.TopAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Density
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.CompositionLocalProvider
import com.emanuel5014.trainable.ui.components.menu.rememberMenuKey
import com.emanuel5014.trainable.ui.components.menu.menuKey
import androidx.compose.foundation.layout.Spacer
import com.emanuel5014.trainable.ui.redesign.themedControl
import com.emanuel5014.trainable.ui.redesign.themedSurface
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.LocalTextStyle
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.close_workout
import com.emanuel5014.trainable.sharedui.resources.deload_weights_at
import com.emanuel5014.trainable.sharedui.resources.live_pill_workout
import com.emanuel5014.trainable.sharedui.resources.warmup_timer
import com.emanuel5014.trainable.sharedui.resources.cancel_workout
import com.emanuel5014.trainable.ui.components.deload.DeloadBadge
import com.emanuel5014.trainable.ui.components.rememberWorkoutElapsed
import com.emanuel5014.trainable.ui.guide.GuideTip
import com.emanuel5014.trainable.ui.guide.guideAnchor
import com.emanuel5014.trainable.ui.redesign.PageEyebrow
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignText
import com.emanuel5014.trainable.ui.redesign.ThemedCircleButton
import com.emanuel5014.trainable.ui.redesign.redesignPress
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.screens.history.displayText
import com.emanuel5014.trainable.ui.theme.RitmoInk
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import org.jetbrains.compose.resources.stringResource
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.onLongClick
import com.emanuel5014.trainable.sharedui.resources.music_controls
import com.emanuel5014.trainable.ui.music.LocalMusicControls
import com.emanuel5014.trainable.ui.music.MusicWindow
import com.emanuel5014.trainable.ui.redesign.PillOrigin
import com.emanuel5014.trainable.ui.redesign.pillOrigin
import com.emanuel5014.trainable.ui.redesign.pressShrink
import com.emanuel5014.trainable.ui.redesign.rememberRedesignPress

/**
 * Over the exercises: the way out, the clock of the workout, the warm-up timer and the bin, then how far along it is, and
 * the name of the workout, which opens its menu.
 */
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
            Box(Modifier.fillMaxWidth().height(Redesign.TopBarHeight).padding(horizontal = Redesign.Margin)) {
                ThemedCircleButton(Icons.Rounded.Close, stringResource(Res.string.close_workout), colors, Modifier.align(Alignment.CenterStart), onClick = onClose)
                state.sessionStartTime?.let { WorkoutClock(it, state, colors, Modifier.align(Alignment.Center)) }
                WorkoutActions(state, ui, colors, Modifier.align(Alignment.CenterEnd))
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

/** The warm-up timer and the bin in one capsule; the bin alone, round like the way out, without a timer to start. */
@Composable
private fun WorkoutActions(state: WorkoutState, ui: WorkoutScreenUiState, colors: RedesignColors, modifier: Modifier) {
    val delete = stringResource(Res.string.cancel_workout)
    // The warm-up runs in the panel below, which comes with the first exercise
    if (state.totalExercises == 0 || !state.warmupTimerEnabled) {
        return ThemedCircleButton(Icons.Rounded.DeleteOutline, delete, colors, modifier, tint = colors.alive, origin = ui.cancelOrigin, onClick = ui.cancelOrigin::start)
    }
    TopActions(
        listOf(
            TopAction(Icons.Rounded.Timer, stringResource(Res.string.warmup_timer), origin = ui.warmupOrigin) {
                ui.warmupTimerDuration = state.lastWarmupSeconds
                ui.warmupOrigin.start()
            },
            TopAction(Icons.Rounded.DeleteOutline, delete, tint = colors.alive, origin = ui.cancelOrigin, onClick = ui.cancelOrigin::start)
        ),
        colors, modifier, themed = true
    )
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
    PageEyebrow(state.title.displayText(), colors, Modifier.weight(1f, fill = false), large = true)
    if (state.isDeload) {
        DeloadBadge(showIcon = false)
        Text(
            stringResource(Res.string.deload_weights_at, "${state.deloadPercent}%"),
            fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, color = colors.onVariant, maxLines = 1
        )
    }
    TitleMenuChevron(open = open, colors = colors)
}

/** The red of something live, and of what throws it away. */
internal val RedesignColors.alive: Color get() = if (dark) RitmoInk.RedDark else RitmoInk.RedLight

/** The clock, and with [musicControls] on the music of the phone that opens out of it when it is held. */
@Composable
private fun WorkoutClock(startedAt: Long, state: WorkoutState, colors: RedesignColors, modifier: Modifier) {
    val music = LocalMusicControls.current?.takeIf { state.musicControls } ?: return ClockPill(startedAt, colors, modifier)
    val origin = remember { PillOrigin() }
    val press = rememberRedesignPress()
    val haptic = LocalHapticFeedback.current
    val label = stringResource(Res.string.music_controls)
    ClockPill(
        startedAt, colors,
        modifier
            .pillOrigin(origin)
            .pressShrink(press)
            // Only held: a tap does nothing, and is not announced as if it did
            .pointerInput(state.hapticEnabled) {
                detectTapGestures(
                    onPress = {
                        val down = PressInteraction.Press(it)
                        press.interaction.emit(down)
                        press.interaction.emit(if (tryAwaitRelease()) PressInteraction.Release(down) else PressInteraction.Cancel(down))
                    },
                    onLongPress = {
                        if (state.hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        origin.start()
                    }
                )
            }
            .semantics {
                onLongClick(label) {
                    origin.start()
                    true
                }
            }
    )
    MusicWindow(origin, music, colors, face = { ClockPill(startedAt, colors) }, header = { ClockPill(startedAt, colors, solid = true) })
}

/** How long the workout has been going, in a small capsule that breathes red inside the theme's line; [solid] with no glass of its own. */
@Composable
private fun ClockPill(startedAt: Long, colors: RedesignColors, modifier: Modifier = Modifier, solid: Boolean = false) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val resumed by lifecycle.currentStateFlow.collectAsState()
    val onScreen = resumed.isAtLeast(Lifecycle.State.STARTED)
    val breath = rememberBreath(onScreen)
    val red = colors.alive
    val line = if (colors.material) colors.accent else colors.themedControl().line
    Box(
        modifier.height(32.dp).then(if (solid) Modifier.clip(CircleShape).border(1.dp, line, CircleShape) else Modifier.themedSurface(colors, line = line)),
        contentAlignment = Alignment.Center
    ) {
        // In a layer of its own: breathing draws nothing again
        Box(Modifier.matchParentSize().graphicsLayer { alpha = 0.16f + 0.36f * (breath?.value ?: 0.5f) }.background(red))
        // Alone in its composable, so that only the digits are drawn again every second
        WorkoutClockDigits(startedAt, onScreen, colors)
    }
}

@Composable
private fun WorkoutClockDigits(startedAt: Long, onScreen: Boolean, colors: RedesignColors) {
    val time = rememberWorkoutElapsed(startedAt, isActive = onScreen)
    val label = stringResource(Res.string.live_pill_workout)
    val density = LocalDensity.current
    // Between two buttons it can grow only so much
    CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale.coerceAtMost(1.2f))) {
        Text(
            time, style = LocalTextStyle.current.merge(fontFeatureSettings = "tnum"), fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.ExtraBold,
            color = colors.on, maxLines = 1,
            modifier = Modifier.padding(horizontal = 14.dp).semantics { contentDescription = "$label $time" }
        )
    }
}
