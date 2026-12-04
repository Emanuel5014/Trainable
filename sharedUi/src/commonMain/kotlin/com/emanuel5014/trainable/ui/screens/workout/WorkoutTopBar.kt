package com.emanuel5014.trainable.ui.screens.workout

import com.emanuel5014.trainable.ui.guide.guideAnchor
import com.emanuel5014.trainable.ui.guide.GuideTip
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.layout.BoxWithConstraints
import com.emanuel5014.trainable.ui.screens.history.displayText
import com.emanuel5014.trainable.ui.theme.OnSecondaryContainer
import com.emanuel5014.trainable.ui.theme.SecondaryContainer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.remember
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import com.emanuel5014.trainable.ui.components.rememberWorkoutElapsed
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.foundation.layout.Box
import com.emanuel5014.trainable.sharedui.resources.deload_weights_at
import com.emanuel5014.trainable.ui.components.deload.DeloadBadge
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.cancel_workout
import com.emanuel5014.trainable.sharedui.resources.close_workout
import com.emanuel5014.trainable.sharedui.resources.session_in_progress_title
import com.emanuel5014.trainable.sharedui.resources.warmup_timer
import com.emanuel5014.trainable.ui.components.GymIconButton
import com.emanuel5014.trainable.ui.theme.Error
import com.emanuel5014.trainable.ui.theme.OnSurface
import com.emanuel5014.trainable.ui.theme.OnSurfaceVariant
import com.emanuel5014.trainable.ui.theme.Primary
import com.emanuel5014.trainable.ui.theme.Surface
import com.emanuel5014.trainable.ui.theme.SurfaceContainerHigh
import com.emanuel5014.trainable.ui.glass.headerGlassOn
import com.emanuel5014.trainable.ui.glass.headerGroupGlass

/** The top bar of the workout: close, plan name, progress, warm-up timer and cancel. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun WorkoutTopBar(
    state: WorkoutState,
    ui: WorkoutScreenUiState,
    onClose: () -> Unit,
    onNavigateToRoutine: (Int) -> Unit,
    onSetDeload: (Boolean) -> Unit = {},
    onSelectExercise: (Int) -> Unit = {}
) {
    val fractions = remember(state.exercises) { ExerciseProgress.fractions(state.exercises) }
    Column {
    TopAppBar(
        title = { 
            Column {
                // The title opens a menu: rename (quick workouts, or with inline changes on), open the routine, and
                // mark the workout as a deload
                var showTitleMenu by remember { mutableStateOf(false) }
                val routineId = state.planId?.takeUnless { state.isQuickWorkout }
                val canRename = state.allowsExerciseChanges
                Box {
                Row(
                    modifier = Modifier
                        .guideAnchor(GuideTip.WorkoutTitle)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { showTitleMenu = true },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WorkoutTitleText(
                        title = state.title.displayText(),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (state.isDeload) DeloadBadge(showIcon = false)
                    TitleMenuChevron(open = showTitleMenu)
                }
                WorkoutTitleMenu(
                    expanded = showTitleMenu,
                    onDismiss = { showTitleMenu = false },
                    canRename = canRename,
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
                val startedAt = state.sessionStartTime
                if (state.isDeload) {
                    DeloadSubtitle(state.deloadPercent, if (state.showWorkoutElapsed) startedAt else null)
                } else if (state.showWorkoutElapsed && startedAt != null) {
                    SessionElapsedLabel(startedAt)
                } else {
                    Text(
                        text = stringResource(Res.string.session_in_progress_title),
                        style = MaterialTheme.typography.labelSmall,
                        color = OnSurfaceVariant,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        },
        navigationIcon = {
            GymIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                onClick = onClose,
                containerColor = Color.Transparent,
                description = stringResource(Res.string.close_workout)
            )
        },
        actions = {
            // Timer and cancel are one connected pair, like reset and edit on the routine screen
            val showWarmupTimer = state.totalExercises > 0 && state.warmupTimerEnabled
            if (headerGlassOn()) {
                // On glass the pair is one capsule; a lone cancel button is a glass circle of its own
                val cancel: @Composable (Color) -> Unit = { container ->
                    GymIconButton(
                        icon = Icons.Rounded.Delete,
                        onClick = { ui.showCancelDialog = true },
                        containerColor = container,
                        contentColor = Error,
                        description = stringResource(Res.string.cancel_workout)
                    )
                }
                if (showWarmupTimer) {
                    Row(modifier = Modifier.headerGroupGlass()) {
                        GymIconButton(
                            icon = Icons.Rounded.Timer,
                            onClick = {
                                ui.warmupTimerDuration = state.lastWarmupSeconds
                                ui.showWarmupTimerDialog = true
                            },
                            containerColor = Color.Transparent,
                            contentColor = if (state.warmupTimerRemaining > 0) Primary else OnSurface,
                            description = stringResource(Res.string.warmup_timer)
                        )
                        cancel(Color.Transparent)
                    }
                } else {
                    cancel(SurfaceContainerHigh)
                }
            } else {
            Row(horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
                if (showWarmupTimer) {
                    GymIconButton(
                        icon = Icons.Rounded.Timer,
                        onClick = {
                            ui.warmupTimerDuration = state.lastWarmupSeconds
                            ui.showWarmupTimerDialog = true
                        },
                        containerColor = SecondaryContainer,
                        contentColor = if (state.warmupTimerRemaining > 0) Primary else OnSecondaryContainer,
                        description = stringResource(Res.string.warmup_timer),
                        shape = RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp, topEnd = 8.dp, bottomEnd = 8.dp)
                    )
                }
                GymIconButton(
                    icon = Icons.Rounded.Delete,
                    onClick = { ui.showCancelDialog = true },
                    containerColor = SecondaryContainer,
                    contentColor = Error,
                    description = stringResource(Res.string.cancel_workout),
                    shape = if (showWarmupTimer) {
                        RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp, topEnd = 24.dp, bottomEnd = 24.dp)
                    } else {
                        RoundedCornerShape(16.dp)
                    }
                )
            }
            }
            // The bar keeps 4 dp at its edge: with these 16 the buttons end 20 dp from the screen, like the exercise tools
            Spacer(modifier = Modifier.width(16.dp))
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Surface,
            titleContentColor = OnSurface,
            navigationIconContentColor = OnSurface
        )
    )
    ExerciseProgressStrip(
        fractions = fractions,
        currentIndex = state.currentExerciseIndex,
        completedCount = state.completedExercises,
        modifier = Modifier.guideAnchor(GuideTip.WorkoutStrip, enabled = fractions.size > 1),
        hapticEnabled = state.hapticEnabled,
        // An EMOM running keeps its exercise, like the previous/next buttons
        onSelect = onSelectExercise.takeIf { state.emomRun == null }
    )
    }
}

/** "WEIGHTS AT 60%", with the clock of the workout after it when that is on ("WEIGHTS AT 60% · 0:42:07"). */
@Composable
private fun DeloadSubtitle(percent: Int, startedAt: Long?) {
    val label = stringResource(Res.string.deload_weights_at, "$percent%")
    if (startedAt == null) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = OnSecondaryContainer,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )
        return
    }
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    val resumed by lifecycle.currentStateFlow.collectAsState()
    val elapsed = rememberWorkoutElapsed(startedAt, isActive = resumed.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED))
    Text(
        text = "$label · $elapsed",
        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
        color = OnSecondaryContainer,
        fontWeight = FontWeight.ExtraBold,
        maxLines = 1
    )
}

/**
 * "SESSION IN PROGRESS · 0:42:07": the clock of the whole workout (Workout settings), alone in its composable so only
 * this line redraws every second.
 */
@Composable
private fun SessionElapsedLabel(startedAt: Long) {
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    val resumed by lifecycle.currentStateFlow.collectAsState()
    val elapsed = rememberWorkoutElapsed(startedAt, isActive = resumed.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED))
    Text(
        text = stringResource(Res.string.session_in_progress_title) + " · " + elapsed,
        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
        color = OnSurfaceVariant,
        fontWeight = FontWeight.ExtraBold,
        maxLines = 1
    )
}

/** The smallest share of its size the workout's name shrinks to before it takes a second line. */
private const val TITLE_MIN_SCALE = 0.75f

/**
 * The workout's name on one line beside the top bar's buttons: it shrinks (down to [TITLE_MIN_SCALE]) rather than
 * wrap, so "Quick Workout" or a long routine name does not push the progress strip down. A name too long even then
 * goes back to the full size on two lines, ending in an ellipsis.
 */
@Composable
private fun WorkoutTitleText(title: String, style: TextStyle, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier = modifier) {
        val measurer = rememberTextMeasurer()
        val maxWidthPx = constraints.maxWidth
        // The system font size is part of the measure: a change of it must measure again
        val density = androidx.compose.ui.platform.LocalDensity.current
        val fitted = remember(title, style, maxWidthPx, density) {
            if (maxWidthPx == Constraints.Infinity || maxWidthPx <= 0 || !style.fontSize.isSp) return@remember null
            val base = style.fontSize.value
            var size = base
            while (size >= base * TITLE_MIN_SCALE) {
                val candidate = style.copy(fontSize = size.sp)
                if (measurer.measure(title, candidate, maxLines = 1, softWrap = false).size.width <= maxWidthPx) return@remember candidate
                size -= 0.5f
            }
            null
        }
        if (fitted != null) {
            Text(text = title, style = fitted, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
        } else {
            Text(text = title, style = style, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}
