package com.emanuel5014.trainable.ui.screens.onboarding

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.emanuel5014.trainable.sharedui.resources.*
import com.emanuel5014.trainable.ui.redesign.NumberStrip
import com.emanuel5014.trainable.ui.screens.settings.RowValue
import com.emanuel5014.trainable.ui.screens.settings.SettingsCard
import com.emanuel5014.trainable.ui.screens.settings.SettingsNest
import com.emanuel5014.trainable.ui.screens.settings.SettingsReveal
import com.emanuel5014.trainable.ui.screens.settings.SettingsRow
import com.emanuel5014.trainable.ui.screens.settings.SettingsToggleRow
import com.emanuel5014.trainable.ui.screens.settings.settingsColors
import com.emanuel5014.trainable.ui.util.workoutLiveCardSeparateAlertSupported
import com.emanuel5014.trainable.ui.util.workoutLiveCardSupported
import org.jetbrains.compose.resources.stringResource

/** "Resta aggiornato": the rows of Settings › Notifications (the lock-screen vibration only on Android). */
@Composable
internal fun AlertsStep(choices: OnboardingChoices, customVibrationSupported: Boolean, hero: @Composable () -> Unit) = OnboardingPage(
    stringResource(Res.string.notifications_title), stringResource(Res.string.onboarding_notifications_title), hero, stringResource(Res.string.onboarding_alerts_desc)
) {
    var timer by choices.timerNotificationsEnabled
    var vibration by choices.timerFinishedLockscreenVibrationDuration
    var membership by choices.gymMembershipExpiryNotificationsEnabled
    var liveCard by choices.workoutLiveCard
    var setDone by choices.workoutLiveCardSetDone
    var alert by choices.workoutLiveCardAlert
    var daysBefore by choices.gymMembershipExpiryNotificationDaysBefore
    val colors = settingsColors()

    SettingsCard {
        SettingsToggleRow(
            stringResource(Res.string.timer_notifications), timer, { timer = it },
            icon = Icons.Rounded.Notifications, description = stringResource(Res.string.timer_notifications_desc)
        )
        SettingsReveal(timer) {
            if (customVibrationSupported) {
                val title = stringResource(Res.string.lockscreen_vibration)
                SettingsRow(
                    title, icon = Icons.Rounded.Vibration, description = stringResource(Res.string.lockscreen_vibration_desc), belowWide = true,
                    trailing = { RowValue(if (vibration == 0) stringResource(Res.string.vibration_default) else "$vibration s") }
                ) { NumberStrip(vibration, 0..30, { vibration = it }, title, colors) }
            }
            // One card for the whole workout, only where the platform draws it and the timers notify at all
            if (workoutLiveCardSupported) SettingsNest(liveCard, parent = {
                SettingsToggleRow(
                    stringResource(Res.string.workout_live_card), liveCard, { liveCard = it },
                    icon = Icons.Rounded.NotificationsActive, description = stringResource(Res.string.workout_live_card_desc)
                )
            }) {
                SettingsToggleRow(
                    stringResource(Res.string.workout_live_card_set_done), setDone, { setDone = it },
                    icon = Icons.Rounded.CheckCircle, description = stringResource(Res.string.workout_live_card_set_done_desc)
                )
                if (workoutLiveCardSeparateAlertSupported) SettingsToggleRow(
                    stringResource(Res.string.workout_live_card_alert), alert, { alert = it },
                    icon = Icons.Rounded.Watch, description = stringResource(Res.string.workout_live_card_alert_desc)
                )
            }
        }
        SettingsNest(membership, parent = {
            SettingsToggleRow(
                stringResource(Res.string.gym_membership_notifications), membership, { membership = it },
                icon = Icons.Rounded.CreditCard, description = stringResource(Res.string.gym_membership_notifications_desc)
            )
        }) {
            val title = stringResource(Res.string.notify_days_before)
            SettingsRow(title, icon = Icons.Rounded.Flag, description = stringResource(Res.string.notify_days_before_desc), belowWide = true) {
                NumberStrip(daysBefore, 1..30, { daysBefore = it }, title, colors)
            }
        }
    }
}
