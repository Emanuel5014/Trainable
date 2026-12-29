package com.emanuel5014.trainable.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.EventSeat
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.MoreTime
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Scale
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.runtime.Composable
import com.emanuel5014.trainable.ui.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.emanuel5014.trainable.data.repository.UserPreferencesRepository
import com.emanuel5014.trainable.domain.prescription.LoadCalculator
import com.emanuel5014.trainable.domain.prescription.PrescriptionFormatter
import com.emanuel5014.trainable.domain.session.DeloadRules
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.advanced_programming
import com.emanuel5014.trainable.sharedui.resources.compare_reps
import com.emanuel5014.trainable.sharedui.resources.compare_reps_desc
import com.emanuel5014.trainable.sharedui.resources.advanced_programming_desc
import com.emanuel5014.trainable.sharedui.resources.auto_advance_timed_sets
import com.emanuel5014.trainable.sharedui.resources.auto_advance_timed_sets_desc
import com.emanuel5014.trainable.sharedui.resources.auto_stop_cardio_at_target
import com.emanuel5014.trainable.sharedui.resources.auto_stop_cardio_at_target_desc
import com.emanuel5014.trainable.sharedui.resources.auto_stop_time_weight_at_target
import com.emanuel5014.trainable.sharedui.resources.auto_stop_time_weight_at_target_desc
import com.emanuel5014.trainable.sharedui.resources.deload_counts_for_goal
import com.emanuel5014.trainable.sharedui.resources.deload_counts_for_goal_desc
import com.emanuel5014.trainable.sharedui.resources.deload_weight_percent
import com.emanuel5014.trainable.sharedui.resources.deload_weight_percent_desc
import com.emanuel5014.trainable.sharedui.resources.exercise_setup_setting
import com.emanuel5014.trainable.sharedui.resources.exercise_setup_setting_desc
import com.emanuel5014.trainable.sharedui.resources.heart_max_setting
import com.emanuel5014.trainable.sharedui.resources.heart_max_setting_desc
import com.emanuel5014.trainable.sharedui.resources.heart_setting_desc
import com.emanuel5014.trainable.sharedui.resources.heart_setting_install
import com.emanuel5014.trainable.sharedui.resources.heart_setting_title
import com.emanuel5014.trainable.sharedui.resources.inline_exercise_modifications
import com.emanuel5014.trainable.sharedui.resources.inline_exercise_modifications_desc
import com.emanuel5014.trainable.sharedui.resources.journal_desc
import com.emanuel5014.trainable.sharedui.resources.journal_manage_tags
import com.emanuel5014.trainable.sharedui.resources.journal_manage_tags_desc
import com.emanuel5014.trainable.sharedui.resources.journal_prompt_finish
import com.emanuel5014.trainable.sharedui.resources.journal_prompt_finish_desc
import com.emanuel5014.trainable.sharedui.resources.journal_rating_setting
import com.emanuel5014.trainable.sharedui.resources.journal_rating_setting_desc
import com.emanuel5014.trainable.sharedui.resources.journal_title
import com.emanuel5014.trainable.sharedui.resources.keep_screen_on_cardio_timer
import com.emanuel5014.trainable.sharedui.resources.keep_screen_on_cardio_timer_desc
import com.emanuel5014.trainable.sharedui.resources.keep_screen_on_set_timer
import com.emanuel5014.trainable.sharedui.resources.keep_screen_on_set_timer_desc
import com.emanuel5014.trainable.sharedui.resources.load_rounding
import com.emanuel5014.trainable.sharedui.resources.load_rounding_desc
import com.emanuel5014.trainable.sharedui.resources.one_rep_maxes
import com.emanuel5014.trainable.sharedui.resources.one_rep_maxes_empty_desc
import com.emanuel5014.trainable.sharedui.resources.plate_calculator
import com.emanuel5014.trainable.sharedui.resources.plate_calculator_desc
import com.emanuel5014.trainable.sharedui.resources.plate_calculator_plates
import com.emanuel5014.trainable.sharedui.resources.plate_calculator_plates_desc
import com.emanuel5014.trainable.sharedui.resources.progression_suggestion_setting
import com.emanuel5014.trainable.sharedui.resources.progression_suggestion_setting_desc
import com.emanuel5014.trainable.sharedui.resources.rest_timer_setting
import com.emanuel5014.trainable.sharedui.resources.rest_timer_setting_desc
import com.emanuel5014.trainable.sharedui.resources.rpe_setting
import com.emanuel5014.trainable.sharedui.resources.rpe_setting_desc
import com.emanuel5014.trainable.sharedui.resources.set_performance_setting
import com.emanuel5014.trainable.sharedui.resources.set_performance_setting_desc
import com.emanuel5014.trainable.sharedui.resources.starting_reps
import com.emanuel5014.trainable.sharedui.resources.starting_reps_desc
import com.emanuel5014.trainable.sharedui.resources.starting_reps_last_workout
import com.emanuel5014.trainable.sharedui.resources.starting_reps_routine
import com.emanuel5014.trainable.sharedui.resources.starting_weight
import com.emanuel5014.trainable.sharedui.resources.starting_weight_desc
import com.emanuel5014.trainable.sharedui.resources.timer_add_time
import com.emanuel5014.trainable.sharedui.resources.timer_buttons
import com.emanuel5014.trainable.sharedui.resources.timer_buttons_desc
import com.emanuel5014.trainable.sharedui.resources.timer_next_set_button
import com.emanuel5014.trainable.sharedui.resources.timer_next_set_button_desc
import com.emanuel5014.trainable.sharedui.resources.timer_subtract_time
import com.emanuel5014.trainable.sharedui.resources.workout_section_after
import com.emanuel5014.trainable.sharedui.resources.workout_section_deload
import com.emanuel5014.trainable.sharedui.resources.workout_section_programming
import com.emanuel5014.trainable.sharedui.resources.workout_section_session
import com.emanuel5014.trainable.sharedui.resources.workout_section_timers
import com.emanuel5014.trainable.sharedui.resources.workout_settings
import com.emanuel5014.trainable.sharedui.resources.workout_timer
import com.emanuel5014.trainable.sharedui.resources.workout_timer_desc
import com.emanuel5014.trainable.ui.components.heart.rememberHealthAccess
import com.emanuel5014.trainable.ui.redesign.NumberStrip
import com.emanuel5014.trainable.ui.redesign.RedesignChip
import com.emanuel5014.trainable.ui.redesign.RedesignSwitch
import com.emanuel5014.trainable.ui.redesign.TypeValueDialog
import com.emanuel5014.trainable.ui.redesign.ValueStrip
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.screens.settings.search.SettingKey
import com.emanuel5014.trainable.ui.screens.settings.search.settingsTarget
import com.emanuel5014.trainable.util.PlateCalculator
import com.emanuel5014.trainable.util.TimerAdjustment
import com.emanuel5014.trainable.util.WeightUnitConverter
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.datetime.number
import org.jetbrains.compose.resources.stringResource
import androidx.compose.material.icons.rounded.MusicNote
import com.emanuel5014.trainable.sharedui.resources.music_controls
import com.emanuel5014.trainable.ui.music.LocalMusicControls
import com.emanuel5014.trainable.ui.music.MusicReach

/** Settings › Workout: what the workout offers, its timers, how routines are written, deloads and the journal. */
@Composable
fun WorkoutSettingsContent(
    onNavigateBack: () -> Unit,
    onNavigateToOneRepMaxes: () -> Unit = {},
    onNavigateToJournalTags: () -> Unit = {},
    state: SettingsState
) = SettingsPage(stringResource(Res.string.workout_settings), onNavigateBack) {
    SettingsGroup(stringResource(Res.string.workout_section_session)) { DuringWorkoutCard(state) }
    SettingsGroup(stringResource(Res.string.workout_section_timers)) { TimersAndCardioCard(state) }
    SettingsGroup(stringResource(Res.string.workout_section_programming)) { RoutinesAndExercisesCard(state, onNavigateToOneRepMaxes) }
    SettingsGroup(stringResource(Res.string.workout_section_deload)) { DeloadCard(state) }
    SettingsGroup(stringResource(Res.string.workout_section_after)) { AfterWorkoutCard(state, onNavigateToJournalTags) }
}

/** What the workout screen offers while you train: adding sets, set details, plates. */
@Composable
private fun DuringWorkoutCard(state: SettingsState) {
    val workoutTimerEnabled by state.workoutTimerEnabled.collectAsState()
    val musicControls by state.musicControls.collectAsState()
    val inlineExerciseModificationsEnabled by state.inlineExerciseModificationsEnabled.collectAsState()
    val setPerformanceEnabled by state.setPerformanceEnabled.collectAsState()
    val plateCalculatorEnabled by state.plateCalculatorEnabled.collectAsState()
    val rpeEnabled by state.rpeEnabled.collectAsState()
    val rpeScale by state.rpeScale.collectAsState()
    val exerciseSetupVisible by state.exerciseSetupVisible.collectAsState()
    SettingsCard {
        SettingsToggleRow(
            stringResource(Res.string.workout_timer), workoutTimerEnabled, state::setWorkoutTimerEnabled,
            icon = Icons.Rounded.Timer, description = stringResource(Res.string.workout_timer_desc), modifier = Modifier.settingsTarget(SettingKey.WorkoutTimer)
        )
        LocalMusicControls.current?.let { music ->
            // iOS: Spotify in place of Apple's Music app, with a code of the user's own
            val spotify = music.spotify
            // Which player it is changes the moment the code is saved or removed
            val code by (spotify?.clientId ?: flowOf("")).collectAsState(initial = "")
            val reach = when {
                spotify == null -> music.reach
                code.isEmpty() -> MusicReach.AppleMusic
                else -> MusicReach.Spotify
            }
            val toggle = @Composable {
                SettingsToggleRow(
                    stringResource(Res.string.music_controls), musicControls, state::setMusicControls,
                    icon = Icons.Rounded.MusicNote, description = stringResource(reach.description),
                    modifier = Modifier.settingsTarget(SettingKey.MusicControls)
                )
            }
            if (spotify == null) toggle() else SettingsNest(musicControls, parent = toggle) { SpotifyRow(spotify) }
        }
        SettingsToggleRow(
            stringResource(Res.string.inline_exercise_modifications), inlineExerciseModificationsEnabled, state::setInlineExerciseModificationsEnabled,
            icon = Icons.Rounded.Add, description = stringResource(Res.string.inline_exercise_modifications_desc),
            modifier = Modifier.settingsTarget(SettingKey.InlineChanges)
        )
        // The machine setup above the sets (issue #67)
        SettingsToggleRow(
            stringResource(Res.string.exercise_setup_setting), exerciseSetupVisible, state::setExerciseSetupVisible,
            icon = Icons.Rounded.EventSeat, description = stringResource(Res.string.exercise_setup_setting_desc),
            modifier = Modifier.settingsTarget(SettingKey.MachineSetup)
        )
        // Mini-sets, assisted and partial reps, technique as done
        SettingsToggleRow(
            stringResource(Res.string.set_performance_setting), setPerformanceEnabled, state::setSetPerformanceEnabled,
            icon = Icons.Rounded.Tune, description = stringResource(Res.string.set_performance_setting_desc),
            modifier = Modifier.settingsTarget(SettingKey.SetDetails)
        )
        // How hard each set felt, on the scale the user picks
        SettingsNest(rpeEnabled, parent = {
            SettingsToggleRow(
                stringResource(Res.string.rpe_setting), rpeEnabled, state::setRpeEnabled,
                icon = Icons.Rounded.Speed, description = stringResource(Res.string.rpe_setting_desc), modifier = Modifier.settingsTarget(SettingKey.Rpe)
            )
        }) { RpeScaleOptions(rpeScale, state::setRpeScale, Modifier.padding(start = RowInset, end = RowInset, bottom = RowInset)) }
        SettingsNest(plateCalculatorEnabled, parent = {
            SettingsToggleRow(
                stringResource(Res.string.plate_calculator), plateCalculatorEnabled, state::setPlateCalculatorEnabled,
                icon = Icons.Rounded.FitnessCenter, description = stringResource(Res.string.plate_calculator_desc),
                modifier = Modifier.settingsTarget(SettingKey.PlateCalculator)
            )
        }) { GymPlates(state) }
    }
}

/** The plates of the user's gym, on or off. */
@Composable
private fun GymPlates(state: SettingsState) {
    val weightUnit by state.weightUnit.collectAsState()
    val plates by state.plateCalculatorPlates.collectAsState()
    val colors = settingsColors()
    SettingsRow(
        stringResource(Res.string.plate_calculator_plates), description = stringResource(Res.string.plate_calculator_plates_desc), nested = true,
        modifier = Modifier.settingsTarget(SettingKey.GymPlates)
    ) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PlateCalculator.plateChoices(weightUnit).forEach { plate ->
                val on = plate in plates
                RedesignChip(
                    "${WeightUnitConverter.format(plate)} $weightUnit", on, colors, icon = if (on) Icons.Rounded.Check else null
                ) {
                    // The calculator needs at least one plate to work with
                    val updated = if (on) plates - plate else plates + plate
                    if (updated.isNotEmpty()) state.setPlateCalculatorPlates(updated)
                }
            }
        }
    }
}

/** The rest timer switch, the rest and warmup timer buttons, then the cardio and timed-set switches, each type side by side. */
@Composable
private fun TimersAndCardioCard(state: SettingsState) {
    val restTimerEnabled by state.restTimerEnabled.collectAsState()
    val addSeconds by state.timerAddSeconds.collectAsState()
    val subtractSeconds by state.timerSubtractSeconds.collectAsState()
    val addEnabled by state.timerAddEnabled.collectAsState()
    val subtractEnabled by state.timerSubtractEnabled.collectAsState()
    val timerShowNextSetButton by state.timerShowNextSetButton.collectAsState()
    val autoStopCardioAtTarget by state.autoStopCardioAtTarget.collectAsState()
    val keepScreenOnCardioTimer by state.keepScreenOnCardioTimer.collectAsState()
    val autoStopTimeWeightAtTarget by state.autoStopTimeWeightAtTarget.collectAsState()
    val autoAdvanceTimedSets by state.autoAdvanceTimedSets.collectAsState()
    val keepScreenOnSetTimer by state.keepScreenOnSetTimer.collectAsState()
    SettingsCard {
        // The countdown after each set; the warmup timer is its own thing
        SettingsToggleRow(
            stringResource(Res.string.rest_timer_setting), restTimerEnabled, state::setRestTimerEnabled,
            icon = Icons.Rounded.Timer, description = stringResource(Res.string.rest_timer_setting_desc),
            modifier = Modifier.settingsTarget(SettingKey.RestTimer)
        )
        // How far the + and - buttons of the rest and warmup timers move the countdown
        Column {
            SettingsRow(
                stringResource(Res.string.timer_buttons), icon = Icons.Rounded.MoreTime, description = stringResource(Res.string.timer_buttons_desc),
                modifier = Modifier.settingsTarget(SettingKey.TimerButtons)
            )
            // Each button has its own switch: only -, only +, both or neither
            TimerButton(
                SettingKey.TimerAdd, stringResource(Res.string.timer_add_time), "+", addEnabled, state::setTimerAddEnabled, TimerAdjustment.ADD_OPTIONS,
                addSeconds, state::setTimerAddSeconds
            )
            TimerButton(
                SettingKey.TimerSubtract, stringResource(Res.string.timer_subtract_time), "−", subtractEnabled, state::setTimerSubtractEnabled,
                TimerAdjustment.SUBTRACT_OPTIONS, subtractSeconds, state::setTimerSubtractSeconds
            )
        }
        // "Set done" on the finished-rest notification / Live Activity
        SettingsToggleRow(
            stringResource(Res.string.timer_next_set_button), timerShowNextSetButton, state::setTimerShowNextSetButton,
            icon = Icons.Rounded.CheckCircle, description = stringResource(Res.string.timer_next_set_button_desc),
            modifier = Modifier.settingsTarget(SettingKey.SetDoneButton)
        )
        SettingsToggleRow(
            stringResource(Res.string.auto_stop_cardio_at_target), autoStopCardioAtTarget, state::setAutoStopCardioAtTarget,
            icon = Icons.AutoMirrored.Rounded.DirectionsRun, description = stringResource(Res.string.auto_stop_cardio_at_target_desc),
            modifier = Modifier.settingsTarget(SettingKey.CardioAutoStop)
        )
        SettingsToggleRow(
            stringResource(Res.string.keep_screen_on_cardio_timer), keepScreenOnCardioTimer, state::setKeepScreenOnCardioTimer,
            icon = Icons.Rounded.PhoneAndroid, description = stringResource(Res.string.keep_screen_on_cardio_timer_desc),
            modifier = Modifier.settingsTarget(SettingKey.CardioScreenOn)
        )
        SettingsToggleRow(
            stringResource(Res.string.auto_stop_time_weight_at_target), autoStopTimeWeightAtTarget, state::setAutoStopTimeWeightAtTarget,
            icon = Icons.Rounded.FitnessCenter, description = stringResource(Res.string.auto_stop_time_weight_at_target_desc),
            modifier = Modifier.settingsTarget(SettingKey.TimedAutoStop)
        )
        // Builds on the auto-stop: the set stopped at its target is logged and the chain goes on (issue #65)
        SettingsReveal(autoStopTimeWeightAtTarget) {
            SettingsToggleRow(
                stringResource(Res.string.auto_advance_timed_sets), autoAdvanceTimedSets, state::setAutoAdvanceTimedSets,
                icon = Icons.Rounded.FastForward, description = stringResource(Res.string.auto_advance_timed_sets_desc),
                modifier = Modifier.settingsTarget(SettingKey.TimedAutoAdvance)
            )
        }
        SettingsToggleRow(
            stringResource(Res.string.keep_screen_on_set_timer), keepScreenOnSetTimer, state::setKeepScreenOnSetTimer,
            icon = Icons.Rounded.PhoneAndroid, description = stringResource(Res.string.keep_screen_on_set_timer_desc),
            modifier = Modifier.settingsTarget(SettingKey.TimedScreenOn)
        )
    }
}

/** A timer button: a switch to show it, and the seconds to pick from while it is on. */
@Composable
private fun TimerButton(
    key: SettingKey, title: String, sign: String, enabled: Boolean, onEnabled: (Boolean) -> Unit, options: List<Int>, seconds: Int, onSeconds: (Int) -> Unit
) = SettingsNest(enabled, parent = { SettingsToggleRow("$title · s", enabled, onEnabled, Modifier.settingsTarget(key), nested = true) }) {
    ValueStrip(options, seconds, onSeconds, title, settingsColors(), Modifier.padding(bottom = 10.dp), wide = true) { "$sign$it" }
}

/** How routines are written: a weight to start from and the %1RM programming tools. */
@Composable
private fun RoutinesAndExercisesCard(state: SettingsState, onNavigateToOneRepMaxes: () -> Unit) {
    val weightUnit by state.weightUnit.collectAsState()
    val startingWeightEnabled by state.startingWeightEnabled.collectAsState()
    val repsFromLastWorkout by state.repsFromLastWorkout.collectAsState()
    val compareReps by state.compareReps.collectAsState()
    val progressionSuggestion by state.progressionSuggestionEnabled.collectAsState()
    val advancedProgramming by state.advancedProgrammingEnabled.collectAsState()
    val loadRoundingIncrement by state.loadRoundingIncrement.collectAsState()
    val colors = settingsColors()
    SettingsCard {
        // A weight per exercise of a routine for its first workouts
        SettingsToggleRow(
            stringResource(Res.string.starting_weight), startingWeightEnabled, state::setStartingWeightEnabled,
            icon = Icons.Rounded.Scale, description = stringResource(Res.string.starting_weight_desc),
            modifier = Modifier.settingsTarget(SettingKey.StartingWeight)
        )
        // The reps a routine exercise opens with: the routine's or those of the last workout
        SettingsRow(
            stringResource(Res.string.starting_reps), icon = Icons.Rounded.Repeat, description = stringResource(Res.string.starting_reps_desc),
            modifier = Modifier.settingsTarget(SettingKey.StartingReps)
        ) {
            RedesignSwitch(
                listOf(false to stringResource(Res.string.starting_reps_routine), true to stringResource(Res.string.starting_reps_last_workout)),
                repsFromLastWorkout, state::setRepsFromLastWorkout, colors
            )
        }
        // The other of the two beside the reps of each set to do, in another colour
        SettingsToggleRow(
            stringResource(Res.string.compare_reps), compareReps, state::setCompareReps,
            icon = Icons.AutoMirrored.Rounded.CompareArrows, description = stringResource(Res.string.compare_reps_desc),
            modifier = Modifier.settingsTarget(SettingKey.CompareReps)
        )
        // Double progression: "Try 42.5 kg" once every set of the last workout reached the top of the rep range
        SettingsToggleRow(
            stringResource(Res.string.progression_suggestion_setting), progressionSuggestion, state::setProgressionSuggestionEnabled,
            icon = Icons.AutoMirrored.Rounded.TrendingUp, description = stringResource(Res.string.progression_suggestion_setting_desc),
            modifier = Modifier.settingsTarget(SettingKey.HeavierSuggestion)
        )
        // Powerlifting / %1RM prescriptions
        SettingsToggleRow(
            stringResource(Res.string.advanced_programming), advancedProgramming, state::setAdvancedProgrammingEnabled,
            icon = Icons.Rounded.FitnessCenter, description = stringResource(Res.string.advanced_programming_desc),
            modifier = Modifier.settingsTarget(SettingKey.AdvancedProgramming)
        )
        SettingsReveal(advancedProgramming) {
            SettingsRow(
                stringResource(Res.string.one_rep_maxes), icon = Icons.Rounded.EmojiEvents, description = stringResource(Res.string.one_rep_maxes_empty_desc),
                onClick = onNavigateToOneRepMaxes, modifier = Modifier.settingsTarget(SettingKey.OneRepMaxes)
            )
            val rounding = stringResource(Res.string.load_rounding)
            SettingsRow(
                "$rounding · $weightUnit", Modifier.settingsTarget(SettingKey.LoadRounding), nested = true, description = stringResource(Res.string.load_rounding_desc),
                belowWide = true
            ) {
                val increments = if (weightUnit == "lb") LoadCalculator.INCREMENTS_LB else LoadCalculator.INCREMENTS_KG
                ValueStrip(increments, loadRoundingIncrement, state::setLoadRoundingIncrement, rounding, colors, wide = true) { PrescriptionFormatter.number(it) }
            }
        }
    }
}

/** Deload workouts (see DeloadRules): the share of the last weights they propose, and whether they count as days trained. */
@Composable
private fun DeloadCard(state: SettingsState) {
    val percent by state.deloadWeightPercent.collectAsState()
    val countsForGoal by state.deloadCountsForGoal.collectAsState()
    SettingsCard {
        SettingsSliderRow(
            stringResource(Res.string.deload_weight_percent), percent.toFloat(), { state.setDeloadWeightPercent(it.roundToInt()) },
            label = { "${it.roundToInt()}%" }, description = stringResource(Res.string.deload_weight_percent_desc),
            range = DeloadRules.MIN_PERCENT.toFloat()..DeloadRules.MAX_PERCENT.toFloat(),
            steps = (DeloadRules.MAX_PERCENT - DeloadRules.MIN_PERCENT) / DeloadRules.PERCENT_STEP - 1,
            modifier = Modifier.settingsTarget(SettingKey.DeloadWeight)
        )
        SettingsToggleRow(
            stringResource(Res.string.deload_counts_for_goal), countsForGoal, state::setDeloadCountsForGoal,
            icon = Icons.Rounded.EventAvailable, description = stringResource(Res.string.deload_counts_for_goal_desc),
            modifier = Modifier.settingsTarget(SettingKey.DeloadGoal)
        )
    }
}

/** Workout journal: a rating, tags and a note on each workout. */
@Composable
private fun AfterWorkoutCard(state: SettingsState, onNavigateToJournalTags: () -> Unit) {
    val journalEnabled by state.journalEnabled.collectAsState()
    val journalPromptAtFinish by state.journalPromptAtFinish.collectAsState()
    val journalRatingEnabled by state.journalRatingEnabled.collectAsState()
    SettingsCard {
        SettingsNest(journalEnabled, parent = {
            SettingsToggleRow(
                stringResource(Res.string.journal_title), journalEnabled, state::setJournalEnabled,
                icon = Icons.Rounded.EditNote, description = stringResource(Res.string.journal_desc), modifier = Modifier.settingsTarget(SettingKey.Journal)
            )
        }) {
            SettingsToggleRow(
                stringResource(Res.string.journal_prompt_finish), journalPromptAtFinish, state::setJournalPromptAtFinish,
                description = stringResource(Res.string.journal_prompt_finish_desc), nested = true,
                modifier = Modifier.settingsTarget(SettingKey.JournalAtFinish)
            )
            SettingsToggleRow(
                stringResource(Res.string.journal_rating_setting), journalRatingEnabled, state::setJournalRatingEnabled,
                description = stringResource(Res.string.journal_rating_setting_desc), nested = true,
                modifier = Modifier.settingsTarget(SettingKey.JournalRating)
            )
        }
        SettingsReveal(journalEnabled) {
            SettingsRow(
                stringResource(Res.string.journal_manage_tags), description = stringResource(Res.string.journal_manage_tags_desc), nested = true,
                onClick = onNavigateToJournalTags, modifier = Modifier.settingsTarget(SettingKey.JournalTags)
            )
        }
        HeartRateSettings(state)
    }
}

/**
 * Heart rate from Health Connect (Android only: hidden where there is no store). Switching it on asks for the read
 * permissions first; it stays off when they are refused.
 */
@Composable
private fun HeartRateSettings(state: SettingsState) {
    val access = rememberHealthAccess()
    if (!access.available) return
    val enabled by state.heartRateEnabled.collectAsState()
    val maxHeartRate by state.maxHeartRate.collectAsState()
    val scope = rememberCoroutineScope()
    var typing by remember { mutableStateOf(false) }
    val maxTitle = stringResource(Res.string.heart_max_setting)
    val range = UserPreferencesRepository.MIN_MAX_HEART_RATE..UserPreferencesRepository.MAX_MAX_HEART_RATE
    SettingsNest(enabled, parent = {
        SettingsToggleRow(
            stringResource(Res.string.heart_setting_title), enabled, onCheckedChange = { on ->
                if (!on) state.setHeartRateEnabled(false)
                else scope.launch {
                    if (access.isGranted()) state.setHeartRateEnabled(true)
                    else access.request { granted -> if (granted) state.setHeartRateEnabled(true) }
                }
            },
            icon = Icons.Rounded.MonitorHeart,
            description = stringResource(if (access.needsInstall) Res.string.heart_setting_install else Res.string.heart_setting_desc),
            modifier = Modifier.settingsTarget(SettingKey.HeartRate)
        )
    }) {
        SettingsRow(
            "$maxTitle · bpm", Modifier.settingsTarget(SettingKey.MaxHeartRate), description = stringResource(Res.string.heart_max_setting_desc), nested = true,
            belowWide = true
        ) {
            NumberStrip(maxHeartRate, range, state::setMaxHeartRate, maxTitle, settingsColors(), wide = true, onType = { typing = true })
        }
    }
    if (typing) TypeValueDialog(
        maxTitle, maxHeartRate.toString(), rememberRedesignColors(), accept = { text -> text.toIntOrNull()?.let { it in range } == true },
        onDismiss = { typing = false }
    ) {
        state.setMaxHeartRate(it.toInt())
        typing = false
    }
}
