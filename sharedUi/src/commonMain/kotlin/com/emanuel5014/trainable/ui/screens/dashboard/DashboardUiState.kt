package com.emanuel5014.trainable.ui.screens.dashboard

import com.emanuel5014.trainable.data.local.relation.PlanWithDetails
import com.emanuel5014.trainable.data.local.entity.WorkoutPlanEntity
import com.emanuel5014.trainable.data.local.relation.SessionWithPlanName
import com.emanuel5014.trainable.data.model.HomeWidget
import com.emanuel5014.trainable.data.model.ProfileLook
import com.emanuel5014.trainable.data.model.ScreenBackground
import com.emanuel5014.trainable.domain.dashboard.HomeWidgetStats
import com.emanuel5014.trainable.domain.dashboard.WeekDay

data class DashboardUiState(
    val username: String = "Athlete",
    val suggestedPlan: WorkoutPlanEntity? = null,
    val todayPlan: WorkoutPlanEntity? = null,
    val weeklyVolumeTons: Float = 0f,
    val weeklyGoal: Int = 3,
    val workoutsThisWeek: Int = 0,
    val cardioWorkoutsThisWeek: Int = 0,
    val unfinishedSessions: List<SessionWithPlanName> = emptyList(),
    val prSnapshots: List<PrSnapshot> = emptyList(),
    val gymMembershipExpiryDate: Long? = null,
    /** How the user shows up in the chip and on the membership card. */
    val profile: ProfileLook = ProfileLook(),
    val dynamicColor: Boolean = true,
    val themePalette: Int = 0,
    val floatingNavBar: Boolean = false,
    val swipeActionsEnabled: Boolean = true,
    val selectedSessionIds: Set<Int> = emptySet(),
    val isSelectionMode: Boolean = false,
    /** The unfinished workout the live card follows (see [LiveWorkout.pick]); null when none. */
    val liveSession: SessionWithPlanName? = null,
    /** What the open workout last wrote about itself; may belong to another session or be missing. */
    val liveSnapshot: LiveWorkoutSnapshot? = null,
    /** The switch: while a workout runs, the dashboard puts the live panel and the exercise list on top. */
    val workoutMode: Boolean = false,
    val restButtons: RestButtons = RestButtons(),
    /** The seven days of this week, from the week-start setting, marked trained or not. */
    val weekDays: List<WeekDay> = emptyList(),
    /** What is drawn behind the Dashboard (the glass cards frost it). */
    val background: ScreenBackground = ScreenBackground(),
    /** The statistics widgets on the Dashboard, in the order they were added. */
    val homeWidgets: List<HomeWidget> = HomeWidget.DefaultHome,
    val widgetStats: HomeWidgetStats = HomeWidgetStats(),
    val weightUnit: String = "kg",
    /** The exercises of [todayPlan] and [suggestedPlan], by routine id. */
    val routines: Map<Int, PlanWithDetails> = emptyMap(),
    val isLoading: Boolean = true
)

data class PrSnapshot(
    val exerciseName: String,
    val weightKg: Float,
    val isTrendingUp: Boolean
)

/** What the Dashboard changes; each platform's state holder carries it out. */
interface DashboardActions {
    fun setGymMembershipExpiryDate(timestampMillis: Long?)
    fun deleteSession(sessionId: Int)
    fun toggleSelection(sessionId: Int)
    fun clearSelection()
    fun deleteSelectedSessions()
    fun adjustRest(sessionId: Int, button: RestButton)
    /** Puts [widget] on the Dashboard (at the end) or, with [onHome] false, takes it off. */
    fun setWidgetOnHome(widget: HomeWidget, onHome: Boolean)
    /** The widgets on the Dashboard in this order, as the finger left them. */
    fun moveWidgets(order: List<HomeWidget>)
}
