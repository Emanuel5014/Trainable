package com.emanuel5014.trainable.ui.guide

import com.emanuel5014.trainable.sharedui.resources.*
import org.jetbrains.compose.resources.StringResource

/** The screens that have tips; each counts the tips read during one visit on its own. */
enum class GuideScreen { Workout, Routines, RoutineDetail, Dashboard, History, Analytics, Settings }

/**
 * Everything the guide points at, most useful first: when several elements with an unread tip are on screen, the
 * one that comes first here is told first. Most are things a newcomer would not find alone: a long press, a swipe,
 * a tap on something that does not look like a button.
 *
 * [id] is what is saved once the tip is read, so it never changes; a new tip gets a new id.
 */
enum class GuideTip(
    val id: String,
    val screen: GuideScreen,
    val title: StringResource,
    val body: StringResource
) {
    // In a workout
    WorkoutSetDone("workout_set_done", GuideScreen.Workout, Res.string.guide_tip_workout_set_done, Res.string.guide_tip_workout_set_done_body),
    WorkoutSetValues("workout_set_values", GuideScreen.Workout, Res.string.guide_tip_workout_set_values, Res.string.guide_tip_workout_set_values_body),
    WorkoutSetRow("workout_set_row", GuideScreen.Workout, Res.string.guide_tip_workout_set_row, Res.string.guide_tip_workout_set_row_body),
    WorkoutTools("workout_tools", GuideScreen.Workout, Res.string.guide_tip_workout_tools, Res.string.guide_tip_workout_tools_body),
    WorkoutNav("workout_nav", GuideScreen.Workout, Res.string.guide_tip_workout_nav, Res.string.guide_tip_workout_nav_body),
    WorkoutStrip("workout_strip", GuideScreen.Workout, Res.string.guide_tip_workout_strip, Res.string.guide_tip_workout_strip_body),
    WorkoutTitle("workout_title", GuideScreen.Workout, Res.string.guide_tip_workout_title, Res.string.guide_tip_workout_title_body),
    WorkoutHubPill("workout_hub_pill", GuideScreen.Workout, Res.string.guide_tip_workout_hub_pill, Res.string.guide_tip_workout_hub_pill_body),

    // Routines
    RoutinesCreate("routines_create", GuideScreen.Routines, Res.string.guide_tip_routines_create, Res.string.guide_tip_routines_create_body),
    RoutinesRowHold("routines_row_hold", GuideScreen.Routines, Res.string.guide_tip_routines_row_hold, Res.string.guide_tip_routines_row_hold_body),
    RoutinesRowSwipe("routines_row_swipe", GuideScreen.Routines, Res.string.guide_tip_routines_row_swipe, Res.string.guide_tip_routines_row_swipe_body),

    // One routine
    DetailStart("detail_start", GuideScreen.RoutineDetail, Res.string.guide_tip_detail_start, Res.string.guide_tip_detail_start_body),
    DetailReorder("detail_reorder", GuideScreen.RoutineDetail, Res.string.guide_tip_detail_reorder, Res.string.guide_tip_detail_reorder_body),
    DetailWeek("detail_week", GuideScreen.RoutineDetail, Res.string.guide_tip_detail_week, Res.string.guide_tip_detail_week_body),

    // Dashboard
    DashboardResume("dashboard_resume", GuideScreen.Dashboard, Res.string.guide_tip_dashboard_resume, Res.string.guide_tip_dashboard_resume_body),
    DashboardQuick("dashboard_quick", GuideScreen.Dashboard, Res.string.guide_tip_dashboard_quick, Res.string.guide_tip_dashboard_quick_body),
    DashboardLogo("dashboard_logo", GuideScreen.Dashboard, Res.string.guide_tip_dashboard_logo, Res.string.guide_tip_dashboard_logo_body),
    DashboardWidgets("dashboard_widgets", GuideScreen.Dashboard, Res.string.guide_tip_dashboard_widgets, Res.string.guide_tip_dashboard_widgets_body),

    // History
    HistoryRowSwipe("history_row_swipe", GuideScreen.History, Res.string.guide_tip_history_row_swipe, Res.string.guide_tip_history_row_swipe_body),
    HistoryCompare("history_compare", GuideScreen.History, Res.string.guide_tip_history_compare, Res.string.guide_tip_history_compare_body),
    HistoryAdd("history_add", GuideScreen.History, Res.string.guide_tip_history_add, Res.string.guide_tip_history_add_body),

    // Analytics
    AnalyticsReorder("analytics_reorder", GuideScreen.Analytics, Res.string.guide_tip_analytics_reorder, Res.string.guide_tip_analytics_reorder_body),

    // Settings
    SettingsWorkout("settings_workout", GuideScreen.Settings, Res.string.guide_tip_settings_workout, Res.string.guide_tip_settings_workout_body),
    SettingsExercises("settings_exercises", GuideScreen.Settings, Res.string.guide_tip_settings_exercises, Res.string.guide_tip_settings_exercises_body)
}
