package com.emanuel5014.trainable.ui.screens.settings.search

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.EventSeat
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LockClock
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.MoreTime
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Scale
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material.icons.rounded.ToggleOn
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.ui.graphics.vector.ImageVector
import com.emanuel5014.trainable.sharedui.resources.*
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource

/** The pages a setting can be on. */
enum class SettingsPlace(val title: StringResource) {
    Home(Res.string.nav_settings),
    Profile(Res.string.profile_title),
    Workout(Res.string.workout_settings),
    Exercises(Res.string.exercises_title),
    Ai(Res.string.ai_section_title),
    Appearance(Res.string.personalization_title),
    Notifications(Res.string.notifications_title)
}

/** A row of the Settings as the search knows it, in the words of its own resources. */
class SettingEntry(
    val key: SettingKey,
    val title: StringResource,
    val description: StringResource?,
    val icon: ImageVector?,
    val place: SettingsPlace,
    /** The group or the tab of the page it is in. */
    val group: StringResource? = null,
    /** The row it belongs to, when its name alone would not say. */
    val under: StringResource? = null,
    val needs: Set<SettingNeed> = emptySet(),
    val drawable: DrawableResource? = null,
    /** The page this row opens: found, it opens it straight away. */
    val opens: SettingsPlace? = null
)

/**
 * The index of the Settings, in the order of the pages: equal results come out in it. A new setting needs a
 * [SettingKey], its line here, its words in [searchWords] and `Modifier.settingsTarget` on its row; what only one
 * platform has comes from the platform ([PlatformSetting]).
 */
object SettingsIndex {
    val entries: List<SettingEntry> = pages() + home() + profile() + workout() + exercises() + ai() + appearance() + notifications()

    fun entry(key: SettingKey?): SettingEntry? = entries.firstOrNull { it.key == key }
}

private fun page(key: SettingKey, opens: SettingsPlace, description: StringResource, icon: ImageVector) =
    SettingEntry(key, opens.title, description, icon, SettingsPlace.Home, opens = opens)

private fun pages() = listOf(
    page(SettingKey.ProfilePage, SettingsPlace.Profile, Res.string.profile_subtitle, Icons.Rounded.AccountCircle),
    page(SettingKey.WorkoutPage, SettingsPlace.Workout, Res.string.workout_settings_desc, Icons.Rounded.Timer),
    page(SettingKey.ExercisesPage, SettingsPlace.Exercises, Res.string.exercises_manage_desc, Icons.Rounded.Collections),
    page(SettingKey.AiPage, SettingsPlace.Ai, Res.string.ai_settings_desc, Icons.Rounded.DocumentScanner),
    page(SettingKey.AppearancePage, SettingsPlace.Appearance, Res.string.personalization_desc, Icons.Rounded.Palette),
    page(SettingKey.NotificationsPage, SettingsPlace.Notifications, Res.string.notifications_settings_desc, Icons.Rounded.Notifications)
)

private fun home(): List<SettingEntry> {
    fun row(
        key: SettingKey, title: StringResource, description: StringResource?, icon: ImageVector?, group: StringResource, under: StringResource? = null,
        drawable: DrawableResource? = null
    ) = SettingEntry(key, title, description, icon, SettingsPlace.Home, group, under, drawable = drawable)

    val preferences = Res.string.preferences
    val guide = Res.string.guide_settings_title
    val data = Res.string.data_backup
    val about = Res.string.about
    val nextcloud = Res.string.nextcloud_title
    return listOf(
        row(SettingKey.WeightUnit, Res.string.weight_unit, Res.string.weight_unit_desc, Icons.Rounded.Scale, preferences),
        row(SettingKey.DistanceUnit, Res.string.distance_unit, Res.string.distance_unit_desc, Icons.Rounded.Straighten, preferences),
        row(SettingKey.WeeklyGoal, Res.string.weekly_goal, Res.string.target_workouts, Icons.Rounded.Flag, preferences),
        row(SettingKey.WeekStart, Res.string.week_start_title, Res.string.week_start_desc, Icons.Rounded.CalendarMonth, preferences),
        row(SettingKey.Haptics, Res.string.tactile_feedback, Res.string.tactile_feedback_desc, Icons.Rounded.Vibration, preferences),
        row(SettingKey.Language, Res.string.language, null, Icons.Rounded.Language, preferences),
        row(SettingKey.SwipeActions, Res.string.swipe_actions, Res.string.swipe_actions_desc, Icons.Rounded.Swipe, preferences),
        row(SettingKey.GuideTips, Res.string.guide_settings_tips, Res.string.guide_settings_tips_desc, Icons.Rounded.TipsAndUpdates, guide),
        row(SettingKey.GuideFirstSteps, Res.string.guide_settings_first_steps, Res.string.guide_settings_first_steps_desc, Icons.Rounded.Checklist, guide),
        row(SettingKey.GuideRestart, Res.string.guide_settings_restart, Res.string.guide_settings_restart_desc, Icons.Rounded.Replay, guide),
        row(SettingKey.AutoBackup, Res.string.auto_backup, null, Icons.Rounded.Backup, data),
        row(SettingKey.BackupFolder, Res.string.storage_location, null, Icons.Rounded.Folder, data, under = Res.string.auto_backup),
        row(SettingKey.Nextcloud, Res.string.nextcloud_title, Res.string.nextcloud_backup_desc, null, data, drawable = Res.drawable.ic_nextcloud),
        row(SettingKey.NextcloudAuto, Res.string.nextcloud_auto_backup, Res.string.nextcloud_auto_backup_desc, Icons.Rounded.CloudSync, data, under = nextcloud),
        row(SettingKey.NextcloudFolder, Res.string.nextcloud_remote_folder, null, Icons.Rounded.Folder, data, under = nextcloud),
        row(SettingKey.NextcloudNow, Res.string.nextcloud_backup_now, null, Icons.Rounded.CloudUpload, data, under = nextcloud),
        row(SettingKey.NextcloudRestore, Res.string.nextcloud_restore, null, Icons.Rounded.CloudDownload, data, under = nextcloud),
        row(SettingKey.ExportDatabase, Res.string.export_database, null, Icons.Rounded.CloudUpload, data),
        row(SettingKey.ImportDatabase, Res.string.import_database, null, Icons.Rounded.CloudDownload, data),
        row(SettingKey.ExportCsv, Res.string.export_csv, null, Icons.Rounded.TableChart, data),
        row(SettingKey.ImportCsv, Res.string.import_csv, null, Icons.Rounded.TableChart, data),
        row(SettingKey.ResetApp, Res.string.reset_app_button, null, Icons.Rounded.RestartAlt, data),
        row(SettingKey.WhatsNew, Res.string.whats_new_settings, null, Icons.Rounded.AutoAwesome, about),
        row(SettingKey.GitHub, Res.string.star_on_github, null, null, about, drawable = Res.drawable.ic_github),
        row(SettingKey.Coffee, Res.string.buy_me_a_coffee, null, Icons.Rounded.LocalCafe, about),
        row(SettingKey.Donors, Res.string.donors_title, Res.string.donors_desc, Icons.Rounded.VolunteerActivism, about)
    )
}

private fun profile() = listOf(
    SettingEntry(SettingKey.ProfilePhoto, Res.string.profile_photo, null, Icons.Rounded.AccountCircle, SettingsPlace.Profile),
    SettingEntry(SettingKey.Nickname, Res.string.nickname, null, Icons.Rounded.Edit, SettingsPlace.Profile),
    SettingEntry(SettingKey.CardBackground, Res.string.card_background, null, Icons.Rounded.CreditCard, SettingsPlace.Profile),
    SettingEntry(SettingKey.ProfileReset, Res.string.profile_reset, null, Icons.Rounded.RestartAlt, SettingsPlace.Profile)
)

private fun workout(): List<SettingEntry> {
    fun row(
        key: SettingKey, title: StringResource, description: StringResource?, icon: ImageVector, group: StringResource, vararg needs: SettingNeed,
        under: StringResource? = null
    ) = SettingEntry(key, title, description, icon, SettingsPlace.Workout, group, under, needs.toSet())

    val session = Res.string.workout_section_session
    val timers = Res.string.workout_section_timers
    val routines = Res.string.workout_section_programming
    val deload = Res.string.workout_section_deload
    val after = Res.string.workout_section_after
    return listOf(
        row(SettingKey.WorkoutTimer, Res.string.workout_timer, Res.string.workout_timer_desc, Icons.Rounded.Timer, session),
        row(SettingKey.MusicControls, Res.string.music_controls, null, Icons.Rounded.MusicNote, session, SettingNeed.Music),
        row(
            SettingKey.Spotify, Res.string.music_spotify, Res.string.music_spotify_desc, Icons.Rounded.MusicNote, session, SettingNeed.Spotify,
            under = Res.string.music_controls
        ),
        row(SettingKey.InlineChanges, Res.string.inline_exercise_modifications, Res.string.inline_exercise_modifications_desc, Icons.Rounded.Add, session),
        row(SettingKey.MachineSetup, Res.string.exercise_setup_setting, Res.string.exercise_setup_setting_desc, Icons.Rounded.EventSeat, session),
        row(SettingKey.SetDetails, Res.string.set_performance_setting, Res.string.set_performance_setting_desc, Icons.Rounded.Tune, session),
        row(SettingKey.Rpe, Res.string.rpe_setting, Res.string.rpe_setting_desc, Icons.Rounded.Speed, session),
        row(SettingKey.PlateCalculator, Res.string.plate_calculator, Res.string.plate_calculator_desc, Icons.Rounded.FitnessCenter, session),
        row(
            SettingKey.GymPlates, Res.string.plate_calculator_plates, Res.string.plate_calculator_plates_desc, Icons.Rounded.FitnessCenter, session,
            SettingNeed.Plates, under = Res.string.plate_calculator
        ),
        row(SettingKey.RestTimer, Res.string.rest_timer_setting, Res.string.rest_timer_setting_desc, Icons.Rounded.Timer, timers),
        row(SettingKey.TimerButtons, Res.string.timer_buttons, Res.string.timer_buttons_desc, Icons.Rounded.MoreTime, timers),
        row(SettingKey.TimerAdd, Res.string.timer_add_time, null, Icons.Rounded.MoreTime, timers, under = Res.string.timer_buttons),
        row(SettingKey.TimerSubtract, Res.string.timer_subtract_time, null, Icons.Rounded.MoreTime, timers, under = Res.string.timer_buttons),
        row(SettingKey.SetDoneButton, Res.string.timer_next_set_button, Res.string.timer_next_set_button_desc, Icons.Rounded.CheckCircle, timers),
        row(
            SettingKey.CardioAutoStop, Res.string.auto_stop_cardio_at_target, Res.string.auto_stop_cardio_at_target_desc,
            Icons.AutoMirrored.Rounded.DirectionsRun, timers
        ),
        row(SettingKey.CardioScreenOn, Res.string.keep_screen_on_cardio_timer, Res.string.keep_screen_on_cardio_timer_desc, Icons.Rounded.PhoneAndroid, timers),
        row(
            SettingKey.TimedAutoStop, Res.string.auto_stop_time_weight_at_target, Res.string.auto_stop_time_weight_at_target_desc,
            Icons.Rounded.FitnessCenter, timers
        ),
        row(
            SettingKey.TimedAutoAdvance, Res.string.auto_advance_timed_sets, Res.string.auto_advance_timed_sets_desc, Icons.Rounded.FastForward, timers,
            SettingNeed.TimedStop
        ),
        row(SettingKey.TimedScreenOn, Res.string.keep_screen_on_set_timer, Res.string.keep_screen_on_set_timer_desc, Icons.Rounded.PhoneAndroid, timers),
        row(SettingKey.StartingWeight, Res.string.starting_weight, Res.string.starting_weight_desc, Icons.Rounded.Scale, routines),
        row(SettingKey.StartingReps, Res.string.starting_reps, Res.string.starting_reps_desc, Icons.Rounded.Repeat, routines),
        row(SettingKey.CompareReps, Res.string.compare_reps, Res.string.compare_reps_desc, Icons.AutoMirrored.Rounded.CompareArrows, routines),
        row(
            SettingKey.HeavierSuggestion, Res.string.progression_suggestion_setting, Res.string.progression_suggestion_setting_desc,
            Icons.AutoMirrored.Rounded.TrendingUp, routines
        ),
        row(SettingKey.AdvancedProgramming, Res.string.advanced_programming, Res.string.advanced_programming_desc, Icons.Rounded.FitnessCenter, routines),
        row(SettingKey.OneRepMaxes, Res.string.one_rep_maxes, Res.string.one_rep_maxes_empty_desc, Icons.Rounded.EmojiEvents, routines, SettingNeed.Advanced),
        row(SettingKey.LoadRounding, Res.string.load_rounding, Res.string.load_rounding_desc, Icons.Rounded.FitnessCenter, routines, SettingNeed.Advanced),
        row(SettingKey.DeloadWeight, Res.string.deload_weight_percent, Res.string.deload_weight_percent_desc, Icons.Rounded.Scale, deload),
        row(SettingKey.DeloadGoal, Res.string.deload_counts_for_goal, Res.string.deload_counts_for_goal_desc, Icons.Rounded.EventAvailable, deload),
        row(SettingKey.Journal, Res.string.journal_title, Res.string.journal_desc, Icons.Rounded.EditNote, after),
        row(
            SettingKey.JournalAtFinish, Res.string.journal_prompt_finish, Res.string.journal_prompt_finish_desc, Icons.Rounded.EditNote, after,
            SettingNeed.Journal, under = Res.string.journal_title
        ),
        row(
            SettingKey.JournalRating, Res.string.journal_rating_setting, Res.string.journal_rating_setting_desc, Icons.Rounded.EditNote, after,
            SettingNeed.Journal, under = Res.string.journal_title
        ),
        row(
            SettingKey.JournalTags, Res.string.journal_manage_tags, Res.string.journal_manage_tags_desc, Icons.Rounded.EditNote, after,
            SettingNeed.Journal, under = Res.string.journal_title
        ),
        row(SettingKey.HeartRate, Res.string.heart_setting_title, Res.string.heart_setting_desc, Icons.Rounded.MonitorHeart, after, SettingNeed.HealthStore),
        row(
            SettingKey.MaxHeartRate, Res.string.heart_max_setting, Res.string.heart_max_setting_desc, Icons.Rounded.MonitorHeart, after,
            SettingNeed.HealthStore, SettingNeed.HeartRate
        )
    )
}

private fun exercises(): List<SettingEntry> {
    fun row(key: SettingKey, title: StringResource, description: StringResource?, icon: ImageVector, vararg needs: SettingNeed) =
        SettingEntry(key, title, description, icon, SettingsPlace.Exercises, needs = needs.toSet())
    return listOf(
        row(SettingKey.ExerciseMedia, Res.string.exercise_media_show, Res.string.exercise_media_desc, Icons.Rounded.Image),
        row(SettingKey.LargePreview, Res.string.exercise_media_large, Res.string.exercise_media_large_desc, Icons.Rounded.Image, SettingNeed.ExerciseMedia),
        row(SettingKey.EditablePresets, Res.string.editable_preset_exercises, Res.string.editable_preset_exercises_desc, Icons.Rounded.Edit),
        row(SettingKey.ResetExerciseNames, Res.string.reset_exercise_names, null, Icons.Rounded.RestartAlt, SettingNeed.EditablePresets),
        row(SettingKey.CustomCategories, Res.string.custom_categories, Res.string.custom_categories_desc, Icons.Rounded.Category)
    )
}

private fun ai() = listOf(
    SettingEntry(SettingKey.AiScan, Res.string.ai_scan_toggle, Res.string.ai_scan_desc, Icons.Rounded.DocumentScanner, SettingsPlace.Ai),
    SettingEntry(SettingKey.AiProviders, Res.string.ai_where_title, null, Icons.Rounded.Cloud, SettingsPlace.Ai, needs = setOf(SettingNeed.AiScan)),
    SettingEntry(
        SettingKey.AiModel, Res.string.ai_model_variant, null, Icons.Rounded.PhoneAndroid, SettingsPlace.Ai, under = Res.string.ai_backend_local,
        needs = setOf(SettingNeed.AiScan, SettingNeed.LocalModel)
    )
)

private fun appearance(): List<SettingEntry> {
    fun row(
        key: SettingKey, title: StringResource, description: StringResource?, icon: ImageVector, group: StringResource?, vararg needs: SettingNeed,
        under: StringResource? = null
    ) = SettingEntry(key, title, description, icon, SettingsPlace.Appearance, group, under, needs.toSet())

    fun glass(key: SettingKey, title: StringResource, description: StringResource, icon: ImageVector, vararg needs: SettingNeed) =
        row(key, title, description, icon, Res.string.appearance_tab_glass, SettingNeed.Glass, *needs, under = Res.string.liquid_glass)

    val style = Res.string.theme_section_style
    val background = Res.string.screen_background
    return listOf(
        row(SettingKey.OriginalLook, Res.string.appearance_original, Res.string.appearance_intro, Icons.Rounded.RestartAlt, null),
        row(SettingKey.Style, Res.string.theme_section_style, null, Icons.Rounded.Palette, style),
        row(SettingKey.Color, Res.string.theme_section_color, null, Icons.Rounded.Palette, style),
        row(SettingKey.Scheme, Res.string.theme_section_scheme, null, Icons.Rounded.Palette, style, SettingNeed.Material),
        row(
            SettingKey.Contrast, Res.string.theme_section_contrast, Res.string.theme_contrast_desc, Icons.Rounded.Contrast, style,
            SettingNeed.Material, SettingNeed.Contrast
        ),
        row(
            SettingKey.AdvancedColors, Res.string.theme_advanced, Res.string.theme_advanced_desc, Icons.Rounded.Palette, style,
            SettingNeed.Material, SettingNeed.CustomColor, under = Res.string.theme_section_color
        ),
        row(
            SettingKey.SavedThemes, Res.string.theme_saved, null, Icons.Rounded.Palette, style, SettingNeed.Material, SettingNeed.CustomColor,
            under = Res.string.theme_section_color
        ),
        row(SettingKey.Mode, Res.string.theme_section_mode, null, Icons.Rounded.DarkMode, style),
        row(SettingKey.PureBlack, Res.string.theme_pure_black, Res.string.theme_pure_black_desc, Icons.Rounded.DarkMode, style, SettingNeed.Material),
        row(SettingKey.Background, Res.string.screen_background, Res.string.screen_background_desc, Icons.Rounded.Image, background),
        row(SettingKey.BackgroundIntensity, Res.string.screen_background_intensity, null, Icons.Rounded.Image, background),
        row(SettingKey.BackgroundBlur, Res.string.screen_background_blur, null, Icons.Rounded.BlurOn, background),
        row(SettingKey.WorkoutGlow, Res.string.workout_glow, Res.string.workout_glow_desc, Icons.Rounded.FitnessCenter, background),
        row(
            SettingKey.GlowIntensity, Res.string.screen_background_intensity, null, Icons.Rounded.FitnessCenter, background, SettingNeed.WorkoutGlow,
            under = Res.string.workout_glow
        ),
        row(SettingKey.NavBar, Res.string.nav_bar_style, null, Icons.Rounded.Dashboard, Res.string.appearance_tab_bar),
        row(SettingKey.FrostedPanels, Res.string.frosted_windows, Res.string.frosted_windows_desc, Icons.Rounded.BlurOn, Res.string.appearance_tab_glass),
        row(SettingKey.LiquidGlass, Res.string.liquid_glass, Res.string.liquid_glass_desc, Icons.Rounded.AutoAwesome, Res.string.appearance_tab_glass),
        glass(SettingKey.GlassIntensity, Res.string.glass_intensity, Res.string.glass_intensity_desc, Icons.Rounded.Opacity),
        glass(SettingKey.GlassBlur, Res.string.glass_blur, Res.string.glass_blur_desc, Icons.Rounded.BlurOn),
        glass(SettingKey.GlassStretch, Res.string.glass_stretch, Res.string.glass_stretch_desc, Icons.Rounded.OpenInFull),
        glass(SettingKey.GlassCards, Res.string.glass_part_cards, Res.string.glass_part_cards_desc, Icons.Rounded.ViewAgenda),
        glass(SettingKey.GlassHeaderButtons, Res.string.glass_part_header_buttons, Res.string.glass_part_header_buttons_desc, Icons.Rounded.ViewAgenda),
        glass(SettingKey.GlassSearchBars, Res.string.glass_part_search_bars, Res.string.glass_part_search_bars_desc, Icons.Rounded.ViewAgenda),
        glass(SettingKey.GlassNavBar, Res.string.glass_part_nav_bar, Res.string.glass_part_nav_bar_desc, Icons.Rounded.Dashboard),
        glass(SettingKey.GlassActionButtons, Res.string.glass_part_action_buttons, Res.string.glass_part_action_buttons_desc, Icons.Rounded.Dashboard),
        glass(SettingKey.GlassJiggle, Res.string.glass_jiggle, Res.string.glass_jiggle_desc, Icons.Rounded.Dashboard),
        glass(SettingKey.GlassWorkoutPanel, Res.string.glass_part_workout_panel, Res.string.glass_part_workout_panel_desc, Icons.Rounded.FitnessCenter),
        glass(SettingKey.GlassWorkoutNav, Res.string.glass_part_workout_nav, Res.string.glass_part_workout_nav_desc, Icons.Rounded.FitnessCenter),
        glass(SettingKey.GlassSwitches, Res.string.glass_part_switches, Res.string.glass_part_switches_desc, Icons.Rounded.ToggleOn),
        glass(SettingKey.GlassSliders, Res.string.glass_part_sliders, Res.string.glass_part_sliders_desc, Icons.Rounded.ToggleOn),
        glass(SettingKey.GlassOverlays, Res.string.glass_part_overlays, Res.string.glass_part_overlays_desc, Icons.Rounded.Layers, SettingNeed.GlassOverlays)
    )
}

private fun notifications(): List<SettingEntry> {
    fun row(
        key: SettingKey, title: StringResource, description: StringResource, icon: ImageVector, vararg needs: SettingNeed, under: StringResource? = null
    ) = SettingEntry(key, title, description, icon, SettingsPlace.Notifications, under = under, needs = needs.toSet())

    val card = Res.string.workout_live_card
    return listOf(
        row(SettingKey.TimerNotifications, Res.string.timer_notifications, Res.string.timer_notifications_desc, Icons.Rounded.Notifications),
        row(
            SettingKey.LockVibration, Res.string.lockscreen_vibration, Res.string.lockscreen_vibration_desc, Icons.Rounded.Vibration,
            SettingNeed.Timers, SettingNeed.CustomVibration
        ),
        row(SettingKey.LiveCard, Res.string.workout_live_card, Res.string.workout_live_card_desc, Icons.Rounded.NotificationsActive, SettingNeed.Timers),
        row(
            SettingKey.LiveCardSetDone, Res.string.workout_live_card_set_done, Res.string.workout_live_card_set_done_desc, Icons.Rounded.CheckCircle,
            SettingNeed.Timers, SettingNeed.LiveCard, under = card
        ),
        row(
            SettingKey.LiveCardAlert, Res.string.workout_live_card_alert, Res.string.workout_live_card_alert_desc, Icons.Rounded.Watch,
            SettingNeed.Timers, SettingNeed.LiveCard, SettingNeed.LiveCardAlert, under = card
        ),
        row(
            SettingKey.KeepAwake, Res.string.workout_keep_awake, Res.string.workout_keep_awake_desc, Icons.Rounded.LockClock,
            SettingNeed.Timers, SettingNeed.KeepAwake
        ),
        row(SettingKey.WarmupTimer, Res.string.warmup_timer, Res.string.warmup_timer_settings_desc, Icons.Rounded.Timer),
        row(
            SettingKey.MembershipAlerts, Res.string.gym_membership_notifications, Res.string.gym_membership_notifications_desc, Icons.Rounded.CreditCard
        ),
        row(
            SettingKey.MembershipLeadTime, Res.string.notify_days_before, Res.string.notify_days_before_desc, Icons.Rounded.Flag, SettingNeed.Membership,
            under = Res.string.gym_membership_notifications
        )
    )
}
