package com.emanuel5014.trainable.ui.screens.settings

import androidx.compose.ui.Modifier
import com.emanuel5014.trainable.ui.screens.settings.search.SettingKey
import com.emanuel5014.trainable.ui.screens.settings.search.settingsTarget
import com.emanuel5014.trainable.ui.util.workoutLiveCardSupported
import com.emanuel5014.trainable.ui.util.workoutLiveCardSeparateAlertSupported
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LockClock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.runtime.Composable
import com.emanuel5014.trainable.ui.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.gym_membership_notifications
import com.emanuel5014.trainable.sharedui.resources.gym_membership_notifications_desc
import com.emanuel5014.trainable.sharedui.resources.lockscreen_vibration
import com.emanuel5014.trainable.sharedui.resources.lockscreen_vibration_desc
import com.emanuel5014.trainable.sharedui.resources.notifications_title
import com.emanuel5014.trainable.sharedui.resources.notifications_unavailable
import com.emanuel5014.trainable.sharedui.resources.notify_days_before
import com.emanuel5014.trainable.sharedui.resources.notify_days_before_desc
import com.emanuel5014.trainable.sharedui.resources.timer_notifications
import com.emanuel5014.trainable.sharedui.resources.timer_notifications_desc
import com.emanuel5014.trainable.sharedui.resources.vibration_default
import com.emanuel5014.trainable.sharedui.resources.warmup_timer
import com.emanuel5014.trainable.sharedui.resources.warmup_timer_settings_desc
import com.emanuel5014.trainable.sharedui.resources.workout_keep_awake
import com.emanuel5014.trainable.sharedui.resources.workout_keep_awake_desc
import com.emanuel5014.trainable.sharedui.resources.workout_live_card
import com.emanuel5014.trainable.sharedui.resources.workout_live_card_alert
import com.emanuel5014.trainable.sharedui.resources.workout_live_card_alert_desc
import com.emanuel5014.trainable.sharedui.resources.workout_live_card_desc
import com.emanuel5014.trainable.sharedui.resources.workout_live_card_set_done
import com.emanuel5014.trainable.sharedui.resources.workout_live_card_set_done_desc
import com.emanuel5014.trainable.ui.redesign.NumberStrip
import org.jetbrains.compose.resources.stringResource

/** Settings › Notifications: the timers', the workout's live card and the membership's. */
@Composable
fun NotificationSettingsContent(
    onNavigateBack: () -> Unit,
    state: SettingsState,
    onTimerNotificationsChange: (Boolean) -> Unit,
    onMembershipNotificationsChange: (Boolean) -> Unit,
    onMembershipDaysBeforeChange: (Int) -> Unit,
    deliveryAvailable: Boolean = true,
    customVibrationAvailable: Boolean = true,
    /** iPhone only (iOS 26+): the app can stay awake during a workout, see the switch below. */
    keepAwakeAvailable: Boolean = false
) = SettingsPage(stringResource(Res.string.notifications_title), onNavigateBack) {
    val timers by state.timerNotificationsEnabled.collectAsState()
    val vibration by state.timerFinishedLockscreenVibrationDuration.collectAsState()
    val membership by state.gymMembershipExpiryNotificationsEnabled.collectAsState()
    val daysBefore by state.gymMembershipExpiryNotificationDaysBefore.collectAsState()
    val warmupTimerEnabled by state.warmupTimerEnabled.collectAsState()
    val liveCard by state.workoutLiveCard.collectAsState()
    val liveCardSetDone by state.workoutLiveCardSetDone.collectAsState()
    val liveCardAlert by state.workoutLiveCardAlert.collectAsState()
    val keepAwake by state.workoutKeepAwake.collectAsState()
    val colors = settingsColors()
    SettingsGroup(null) {
        if (!deliveryAvailable) SettingsNote(stringResource(Res.string.notifications_unavailable))
        SettingsCard {
            SettingsToggleRow(
                stringResource(Res.string.timer_notifications), timers && deliveryAvailable, onTimerNotificationsChange,
                icon = Icons.Rounded.Notifications, description = stringResource(Res.string.timer_notifications_desc), enabled = deliveryAvailable,
                modifier = Modifier.settingsTarget(SettingKey.TimerNotifications)
            )
            SettingsReveal(timers && deliveryAvailable) {
                if (customVibrationAvailable) {
                    val title = stringResource(Res.string.lockscreen_vibration)
                    SettingsRow(
                        title, Modifier.settingsTarget(SettingKey.LockVibration), icon = Icons.Rounded.Vibration,
                        description = stringResource(Res.string.lockscreen_vibration_desc), belowWide = true,
                        trailing = { RowValue(if (vibration == 0) stringResource(Res.string.vibration_default) else "$vibration s") }
                    ) { NumberStrip(vibration, 0..30, state::setTimerFinishedLockscreenVibrationDuration, title, colors) }
                }
                // One card for the whole workout in place of the rest, warm-up and EMOM ones
                if (workoutLiveCardSupported) SettingsNest(liveCard, parent = {
                    SettingsToggleRow(
                        stringResource(Res.string.workout_live_card), liveCard, state::setWorkoutLiveCard,
                        icon = Icons.Rounded.NotificationsActive, description = stringResource(Res.string.workout_live_card_desc),
                        modifier = Modifier.settingsTarget(SettingKey.LiveCard)
                    )
                }) {
                    SettingsToggleRow(
                        stringResource(Res.string.workout_live_card_set_done), liveCardSetDone, state::setWorkoutLiveCardSetDone,
                        icon = Icons.Rounded.CheckCircle, description = stringResource(Res.string.workout_live_card_set_done_desc),
                        modifier = Modifier.settingsTarget(SettingKey.LiveCardSetDone)
                    )
                    // Watches and bands skip ongoing notifications: the end of a timer also gets a plain one
                    if (workoutLiveCardSeparateAlertSupported) SettingsToggleRow(
                        stringResource(Res.string.workout_live_card_alert), liveCardAlert, state::setWorkoutLiveCardAlert,
                        icon = Icons.Rounded.Watch, description = stringResource(Res.string.workout_live_card_alert_desc),
                        modifier = Modifier.settingsTarget(SettingKey.LiveCardAlert)
                    )
                }
                // iOS redraws a card whose countdown ran out only late: awake, the app does it on time
                if (keepAwakeAvailable) SettingsToggleRow(
                    stringResource(Res.string.workout_keep_awake), keepAwake, state::setWorkoutKeepAwake,
                    icon = Icons.Rounded.LockClock, description = stringResource(Res.string.workout_keep_awake_desc),
                    modifier = Modifier.settingsTarget(SettingKey.KeepAwake)
                )
            }
            SettingsToggleRow(
                stringResource(Res.string.warmup_timer), warmupTimerEnabled, state::setWarmupTimerEnabled,
                icon = Icons.Rounded.Timer, description = stringResource(Res.string.warmup_timer_settings_desc),
                modifier = Modifier.settingsTarget(SettingKey.WarmupTimer)
            )
            SettingsNest(membership && deliveryAvailable, parent = {
                SettingsToggleRow(
                    stringResource(Res.string.gym_membership_notifications), membership && deliveryAvailable, onMembershipNotificationsChange,
                    icon = Icons.Rounded.CreditCard, description = stringResource(Res.string.gym_membership_notifications_desc), enabled = deliveryAvailable,
                    modifier = Modifier.settingsTarget(SettingKey.MembershipAlerts)
                )
            }) {
                val title = stringResource(Res.string.notify_days_before)
                SettingsRow(
                    title, Modifier.settingsTarget(SettingKey.MembershipLeadTime), icon = Icons.Rounded.Flag,
                    description = stringResource(Res.string.notify_days_before_desc), belowWide = true
                ) {
                    NumberStrip(daysBefore, 1..30, onMembershipDaysBeforeChange, title, colors)
                }
            }
        }
    }
}
