package com.emanuel5014.trainable.ui.screens.onboarding

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.domain.prescription.LoadCalculator
import com.emanuel5014.trainable.domain.prescription.PrescriptionFormatter
import com.emanuel5014.trainable.sharedui.resources.*
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.RedesignSwitch
import com.emanuel5014.trainable.ui.redesign.StripTitle
import com.emanuel5014.trainable.ui.redesign.ValueStrip
import com.emanuel5014.trainable.ui.screens.settings.RpeScaleOptions
import com.emanuel5014.trainable.ui.screens.settings.SeparatedRows
import com.emanuel5014.trainable.ui.screens.settings.SettingsCard
import com.emanuel5014.trainable.ui.screens.settings.SettingsNest
import com.emanuel5014.trainable.ui.screens.settings.SettingsRow
import com.emanuel5014.trainable.ui.screens.settings.SettingsToggleRow
import com.emanuel5014.trainable.ui.screens.settings.settingsColors
import com.emanuel5014.trainable.util.TimerAdjustment
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private fun TweakGroup.titleRes(): StringResource = when (this) {
    TweakGroup.Program -> Res.string.onboarding_group_program
    TweakGroup.Timers -> Res.string.onboarding_group_timers
    TweakGroup.ExercisesAndGestures -> Res.string.onboarding_group_exercises
    TweakGroup.Journal -> Res.string.onboarding_group_journal
}

private val TweakGroup.icon: ImageVector
    get() = when (this) {
        TweakGroup.Program -> Icons.Rounded.Tune
        TweakGroup.Timers -> Icons.Rounded.Timer
        TweakGroup.ExercisesAndGestures -> Icons.Rounded.TouchApp
        TweakGroup.Journal -> Icons.Rounded.EditNote
    }

/** From the edge of a card to the text of its rows: they have no mark of their own. */
private val Inset = 16.dp

/** "Le tue funzioni": every feature in four cards that open, already set by the chosen style, each row one preference. */
@Composable
internal fun TweaksStep(choices: OnboardingChoices, hero: @Composable () -> Unit) {
    val style by choices.style
    OnboardingPage(
        stringResource(Res.string.onboarding_eyebrow_features), stringResource(Res.string.onboarding_tweaks_title), hero,
        stringResource(Res.string.onboarding_tweaks_subtitle, stringResource(style.nameRes()))
    ) {
        val open = remember { mutableStateMapOf(TweakGroup.Program to true) }
        TweakGroup.entries.forEach { group -> GroupCard(group, choices, open[group] == true) { open[group] = open[group] != true } }
    }
}

@Composable
private fun GroupCard(group: TweakGroup, choices: OnboardingChoices, open: Boolean, onToggle: () -> Unit) {
    val colors = settingsColors()
    val turn by animateFloatAsState(if (open) 180f else 0f, tween(RedesignMotion.OPEN, easing = RedesignMotion.Smooth), label = "group")
    val count = choices.activeCount(group)
    val spoken = stringResource(Res.string.onboarding_group_active, count)
    SettingsCard {
        SettingsNest(open, parent = {
            SettingsRow(stringResource(group.titleRes()), icon = group.icon, onClick = onToggle, trailing = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        Modifier.background(colors.pick, CircleShape).defaultMinSize(28.dp, 28.dp).padding(horizontal = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            count.toString(), fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.ExtraBold, color = colors.onPick,
                            modifier = Modifier.clearAndSetSemantics { contentDescription = spoken }
                        )
                    }
                    Icon(Icons.Rounded.ExpandMore, contentDescription = null, tint = colors.onVariant, modifier = Modifier.size(22.dp).graphicsLayer { rotationZ = turn })
                }
            })
        }) {
            SeparatedRows(inset = Inset) {
                when (group) {
                    TweakGroup.Program -> ProgramRows(choices)
                    TweakGroup.Timers -> TimerRows(choices)
                    TweakGroup.ExercisesAndGestures -> ExerciseRows(choices)
                    TweakGroup.Journal -> JournalRows(choices)
                }
            }
        }
    }
}

@Composable
private fun ProgramRows(c: OnboardingChoices) {
    val colors = settingsColors()
    Feature(c.rpeEnabled, Res.string.rpe_setting, Res.string.rpe_setting_desc) {
        RpeScaleOptions(c.rpeScale.value, { c.rpeScale.value = it }, Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp))
    }
    Feature(c.startingWeight, Res.string.starting_weight, Res.string.starting_weight_desc)
    SettingsRow(stringResource(Res.string.starting_reps), description = stringResource(Res.string.starting_reps_desc), belowWide = true) {
        RedesignSwitch(
            listOf(false to stringResource(Res.string.starting_reps_routine), true to stringResource(Res.string.starting_reps_last_workout)),
            c.repsFromLastWorkout.value, { c.repsFromLastWorkout.value = it }, colors, Modifier.padding(horizontal = 12.dp)
        )
    }
    Feature(c.setPerformance, Res.string.set_performance_setting, Res.string.set_performance_setting_desc)
    Feature(c.advancedProgramming, Res.string.advanced_programming, Res.string.advanced_programming_desc) {
        val unit = c.weightUnit.value
        Strip(
            Res.string.load_rounding, unit, if (unit == "lb") LoadCalculator.INCREMENTS_LB else LoadCalculator.INCREMENTS_KG,
            c.loadRounding.floatValue, { c.pickRounding(it) }
        ) { PrescriptionFormatter.number(it) }
    }
    Feature(c.inlineModifications, Res.string.inline_exercise_modifications, Res.string.inline_exercise_modifications_desc)
}

@Composable
private fun TimerRows(c: OnboardingChoices) {
    Feature(c.restTimerEnabled, Res.string.rest_timer_setting, Res.string.rest_timer_setting_desc)
    Feature(c.warmupTimerEnabled, Res.string.warmup_timer, Res.string.warmup_timer_settings_desc)
    Feature(c.workoutTimerEnabled, Res.string.workout_timer, Res.string.workout_timer_desc)
    Feature(c.timerAddEnabled, Res.string.timer_add_time, null) {
        Strip(Res.string.onboarding_step_seconds, "s", TimerAdjustment.ADD_OPTIONS, c.timerAddSeconds.intValue, { c.timerAddSeconds.intValue = it }) { "+$it" }
    }
    Feature(c.timerSubtractEnabled, Res.string.timer_subtract_time, null) {
        Strip(
            Res.string.onboarding_step_seconds, "s", TimerAdjustment.SUBTRACT_OPTIONS, c.timerSubtractSeconds.intValue, { c.timerSubtractSeconds.intValue = it }
        ) { "−$it" }
    }
    Feature(c.timerShowNextSetButton, Res.string.timer_next_set_button, Res.string.timer_next_set_button_desc)
    Feature(c.keepScreenOnSetTimer, Res.string.keep_screen_on_set_timer, Res.string.keep_screen_on_set_timer_desc)
    Feature(c.keepScreenOnCardioTimer, Res.string.keep_screen_on_cardio_timer, Res.string.keep_screen_on_cardio_timer_desc)
    Feature(c.autoStopCardioAtTarget, Res.string.auto_stop_cardio_at_target, Res.string.auto_stop_cardio_at_target_desc)
    Feature(c.autoStopTimeWeightAtTarget, Res.string.auto_stop_time_weight_at_target, Res.string.auto_stop_time_weight_at_target_desc) {
        Inner(c.autoAdvanceTimedSets, Res.string.auto_advance_timed_sets)
    }
}

@Composable
private fun ExerciseRows(c: OnboardingChoices) {
    Feature(c.exerciseMedia, Res.string.exercise_media_show, Res.string.exercise_media_desc) {
        Column {
            StripTitle(stringResource(Res.string.exercise_media_large), settingsColors())
            RedesignSwitch(
                listOf(false to stringResource(Res.string.onboarding_media_size_small), true to stringResource(Res.string.onboarding_media_size_large)),
                c.exerciseMediaLarge.value, { c.exerciseMediaLarge.value = it }, settingsColors(), Modifier.padding(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 12.dp)
            )
        }
    }
    Feature(c.exerciseSetup, Res.string.exercise_setup_setting, Res.string.exercise_setup_setting_desc)
    Feature(c.plateCalculator, Res.string.plate_calculator, Res.string.plate_calculator_desc)
    Feature(c.editablePresets, Res.string.editable_preset_exercises, Res.string.editable_preset_exercises_desc)
    Feature(c.swipeActionsEnabled, Res.string.swipe_actions, Res.string.swipe_actions_desc)
    Feature(c.hapticEnabled, Res.string.tactile_feedback, Res.string.tactile_feedback_desc)
}

@Composable
private fun JournalRows(c: OnboardingChoices) = Feature(c.journalEnabled, Res.string.journal_title, Res.string.journal_desc) {
    Inner(c.journalPromptAtFinish, Res.string.journal_prompt_finish)
    Inner(c.journalRating, Res.string.journal_rating_setting)
}

/** One preference, with what it is set with under it while it is on. */
@Composable
private fun Feature(state: MutableState<Boolean>, title: StringResource, desc: StringResource?, options: (@Composable () -> Unit)? = null) {
    var on by state
    val row = @Composable { SettingsToggleRow(stringResource(title), on, { on = it }, description = desc?.let { stringResource(it) }) }
    if (options == null) row() else SettingsNest(on, parent = row) { options() }
}

/** A switch that belongs to the feature over it. */
@Composable
private fun Inner(state: MutableState<Boolean>, title: StringResource) {
    var on by state
    SettingsToggleRow(stringResource(title), on, { on = it }, Modifier.padding(start = Inset))
}

/** A value of the feature over it, to slide to. */
@Composable
private fun <T> Strip(title: StringResource, unit: String, values: List<T>, value: T, onPick: (T) -> Unit, format: (T) -> String) = Column {
    val name = stringResource(title)
    StripTitle(name, settingsColors(), unit = unit)
    ValueStrip(values, value, onPick, name, settingsColors(), Modifier.padding(bottom = 10.dp), wide = true, format = format)
}
