package com.emanuel5014.trainable.ui.screens.settings

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Scale
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.emanuel5014.trainable.ui.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.model.AvatarStyle
import com.emanuel5014.trainable.domain.WeeklyGoal
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.ai_section_title
import com.emanuel5014.trainable.sharedui.resources.ai_settings_desc
import com.emanuel5014.trainable.sharedui.resources.distance_unit
import com.emanuel5014.trainable.sharedui.resources.distance_unit_desc
import com.emanuel5014.trainable.sharedui.resources.exercises_manage_desc
import com.emanuel5014.trainable.sharedui.resources.exercises_title
import com.emanuel5014.trainable.sharedui.resources.kilometers
import com.emanuel5014.trainable.sharedui.resources.member_since
import com.emanuel5014.trainable.sharedui.resources.mi
import com.emanuel5014.trainable.sharedui.resources.miles
import com.emanuel5014.trainable.sharedui.resources.nav_dashboard
import com.emanuel5014.trainable.sharedui.resources.nav_settings
import com.emanuel5014.trainable.sharedui.resources.notifications_settings_desc
import com.emanuel5014.trainable.sharedui.resources.notifications_title
import com.emanuel5014.trainable.sharedui.resources.personalization_desc
import com.emanuel5014.trainable.sharedui.resources.personalization_title
import com.emanuel5014.trainable.sharedui.resources.preferences
import com.emanuel5014.trainable.sharedui.resources.profile
import com.emanuel5014.trainable.sharedui.resources.profile_title
import com.emanuel5014.trainable.sharedui.resources.swipe_actions
import com.emanuel5014.trainable.sharedui.resources.swipe_actions_desc
import com.emanuel5014.trainable.sharedui.resources.tactile_feedback
import com.emanuel5014.trainable.sharedui.resources.tactile_feedback_desc
import com.emanuel5014.trainable.sharedui.resources.target_workouts
import com.emanuel5014.trainable.sharedui.resources.today
import com.emanuel5014.trainable.sharedui.resources.week_start_auto
import com.emanuel5014.trainable.sharedui.resources.week_start_desc
import com.emanuel5014.trainable.sharedui.resources.week_start_title
import com.emanuel5014.trainable.sharedui.resources.weekly_goal
import com.emanuel5014.trainable.sharedui.resources.weight_unit
import com.emanuel5014.trainable.sharedui.resources.weight_unit_desc
import com.emanuel5014.trainable.sharedui.resources.workout_settings
import com.emanuel5014.trainable.sharedui.resources.workout_settings_desc
import com.emanuel5014.trainable.ui.components.navBarBottomClearance
import com.emanuel5014.trainable.ui.guide.GuideSettingsSection
import com.emanuel5014.trainable.ui.guide.GuideTip
import com.emanuel5014.trainable.ui.guide.guideAnchor
import com.emanuel5014.trainable.ui.profile.ProfileAvatar
import com.emanuel5014.trainable.ui.profile.ProfilePhoto
import com.emanuel5014.trainable.ui.profile.rememberProfilePhoto
import com.emanuel5014.trainable.ui.redesign.NumberStrip
import com.emanuel5014.trainable.ui.redesign.RedesignCard
import com.emanuel5014.trainable.ui.redesign.RedesignSwitch
import com.emanuel5014.trainable.ui.redesign.TypeValueDialog
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.screens.settings.search.SettingKey
import com.emanuel5014.trainable.ui.screens.settings.search.SettingsPlace
import com.emanuel5014.trainable.ui.screens.settings.search.SettingsSearchResults
import com.emanuel5014.trainable.ui.screens.settings.search.SettingsSearchSource
import com.emanuel5014.trainable.ui.screens.settings.search.rememberSettingsSearchState
import com.emanuel5014.trainable.ui.screens.settings.search.settingsPanelTarget
import com.emanuel5014.trainable.ui.screens.settings.search.settingsTarget
import com.emanuel5014.trainable.ui.util.DateFormatter
import com.emanuel5014.trainable.ui.util.shortDayName
import kotlinx.datetime.DayOfWeek
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** The Settings, the fifth tab of the app. */
@Composable
fun SettingsContent(
    state: SettingsState,
    onNavigateToWorkoutSettings: () -> Unit,
    onNavigateToExercises: () -> Unit,
    onNavigateToAiSettings: () -> Unit,
    onNavigateToPersonalizationSettings: () -> Unit,
    /** Settings › Profile: avatar, nickname and the membership card's look. */
    onNavigateToProfile: () -> Unit,
    onNavigateToNotificationSettings: () -> Unit,
    /** What the search needs to know from the platform, and the rows only it has. */
    searchSource: SettingsSearchSource,
    /** The first section, named in grey beside the title. */
    onOpenDashboard: () -> Unit = {},
    /** The language row: choosing one restarts the Android app and redraws the iOS one. */
    languageRow: @Composable () -> Unit = {},
    platformSections: @Composable ColumnScope.() -> Unit = {},
    aboutSection: @Composable ColumnScope.() -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    scrollState: ScrollState = rememberScrollState(),
    aiDescription: StringResource = Res.string.ai_settings_desc
) {
    val search = rememberSettingsSearchState()
    SettingsSectionPage(
        title = stringResource(Res.string.nav_settings),
        eyebrow = "Trainable",
        next = stringResource(Res.string.nav_dashboard),
        onNext = onOpenDashboard,
        scroll = scrollState,
        bottom = navBarBottomClearance(),
        snackbarHost = snackbarHost,
        search = search,
        results = { progress, frame ->
            SettingsSearchResults(search, progress, state, searchSource, scrollState, frame) { page ->
                when (page) {
                    SettingsPlace.Home -> Unit
                    SettingsPlace.Profile -> onNavigateToProfile()
                    SettingsPlace.Workout -> onNavigateToWorkoutSettings()
                    SettingsPlace.Exercises -> onNavigateToExercises()
                    SettingsPlace.Ai -> onNavigateToAiSettings()
                    SettingsPlace.Appearance -> onNavigateToPersonalizationSettings()
                    SettingsPlace.Notifications -> onNavigateToNotificationSettings()
                }
            }
        }
    ) {
        ProfileGroup(state, onNavigateToProfile)
        PreferencesGroup(
            state, languageRow, aiDescription, guided = !search.open,
            onWorkout = onNavigateToWorkoutSettings,
            onExercises = onNavigateToExercises,
            onAi = onNavigateToAiSettings,
            onPersonalization = onNavigateToPersonalizationSettings,
            onNotifications = onNavigateToNotificationSettings
        )
        GuideSettingsSection()
        platformSections()
        aboutSection()
    }
}

/** Who is using the app; all of the card opens the profile. */
@Composable
private fun ProfileGroup(state: SettingsState, onOpen: () -> Unit) {
    val colors = settingsColors()
    val user by state.currentUser.collectAsState()
    val look by state.profileLook.collectAsState()
    val name = user?.username ?: "Athlete"
    val photo = rememberProfilePhoto(ProfilePhoto.Avatar, if (look.avatar == AvatarStyle.Photo) look.avatarPhoto else 0L)
    SettingsGroup(stringResource(Res.string.profile)) {
        RedesignCard(
            body = colors.cardHigh, modifier = Modifier.settingsPanelTarget(SettingKey.ProfilePage).fillMaxWidth(), radius = 28.dp,
            contentPadding = PaddingValues(start = 12.dp, top = 12.dp, end = 10.dp, bottom = 12.dp), onClick = onOpen
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                ProfileAvatar(look = look, name = name, photo = photo, size = 64.dp, colors = colors)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        name, fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp, color = colors.on,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        stringResource(Res.string.member_since, user?.dataIscrizione?.let { DateFormatter.format(it) } ?: stringResource(Res.string.today)),
                        fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium, color = colors.onVariant
                    )
                }
                Box(Modifier.size(44.dp).background(colors.track, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Edit, contentDescription = stringResource(Res.string.profile_title), tint = colors.on, modifier = Modifier.size(19.dp))
                }
            }
        }
    }
}

@Composable
private fun PreferencesGroup(
    state: SettingsState,
    languageRow: @Composable () -> Unit,
    aiDescription: StringResource,
    /** The guide may point at a row: not at one hidden behind the search. */
    guided: Boolean,
    onWorkout: () -> Unit,
    onExercises: () -> Unit,
    onAi: () -> Unit,
    onPersonalization: () -> Unit,
    onNotifications: () -> Unit
) {
    val colors = settingsColors()
    val weeklyGoal by state.weeklyGoal.collectAsState()
    val weekStartDay by state.weekStartDay.collectAsState()
    val hapticEnabled by state.hapticEnabled.collectAsState()
    val weightUnit by state.weightUnit.collectAsState()
    val distanceUnit by state.distanceUnit.collectAsState()
    val swipeActionsEnabled by state.swipeActionsEnabled.collectAsState()
    var typeGoal by remember { mutableStateOf(false) }
    val goalTitle = stringResource(Res.string.weekly_goal)
    SettingsGroup(stringResource(Res.string.preferences)) {
        SettingsCard {
            SettingsRow(
                stringResource(Res.string.weight_unit), icon = Icons.Rounded.Scale, description = stringResource(Res.string.weight_unit_desc),
                trailing = { SettingsMiniSwitch(listOf("kg" to "kg", "lb" to "lb"), weightUnit, state::setWeightUnit) },
                modifier = Modifier.settingsTarget(SettingKey.WeightUnit)
            )
            // Distances stay stored in km: this only changes what is shown and typed
            SettingsRow(
                stringResource(Res.string.distance_unit), icon = Icons.Rounded.Straighten, description = stringResource(Res.string.distance_unit_desc),
                trailing = {
                    SettingsMiniSwitch(
                        listOf("km" to "km", "mi" to stringResource(Res.string.mi)), distanceUnit, state::setDistanceUnit,
                        spoken = listOf(stringResource(Res.string.kilometers), stringResource(Res.string.miles))
                    )
                }, modifier = Modifier.settingsTarget(SettingKey.DistanceUnit)
            )
            SettingsRow(
                goalTitle, Modifier.settingsTarget(SettingKey.WeeklyGoal), icon = Icons.Rounded.Flag, description = stringResource(Res.string.target_workouts),
                belowWide = true
            ) {
                NumberStrip(weeklyGoal, 1..WeeklyGoal.MAX, state::setWeeklyGoal, goalTitle, colors, onType = { typeGoal = true })
            }
            // Where the weekly goal count starts again: the language's day unless the user picks one
            SettingsRow(
                stringResource(Res.string.week_start_title), icon = Icons.Rounded.CalendarMonth, description = stringResource(Res.string.week_start_desc),
                modifier = Modifier.settingsTarget(SettingKey.WeekStart)
            ) {
                RedesignSwitch(
                    listOf(
                        0 to stringResource(Res.string.week_start_auto), 1 to shortDayName(DayOfWeek.MONDAY), 7 to shortDayName(DayOfWeek.SUNDAY)
                    ),
                    weekStartDay, state::setWeekStartDay, colors
                )
            }
            SettingsToggleRow(
                stringResource(Res.string.tactile_feedback), hapticEnabled, state::setHapticEnabled,
                icon = Icons.Rounded.Vibration, description = stringResource(Res.string.tactile_feedback_desc),
                modifier = Modifier.settingsTarget(SettingKey.Haptics)
            )
            Box(Modifier.settingsTarget(SettingKey.Language)) { languageRow() }
            SettingsToggleRow(
                stringResource(Res.string.swipe_actions), swipeActionsEnabled, state::setSwipeActionsEnabled,
                icon = Icons.Rounded.Swipe, description = stringResource(Res.string.swipe_actions_desc),
                modifier = Modifier.settingsTarget(SettingKey.SwipeActions)
            )
            SettingsRow(
                stringResource(Res.string.workout_settings), Modifier.guideAnchor(GuideTip.SettingsWorkout, enabled = guided).settingsTarget(SettingKey.WorkoutPage),
                icon = Icons.Rounded.Timer, description = stringResource(Res.string.workout_settings_desc), onClick = onWorkout
            )
            SettingsRow(
                stringResource(Res.string.exercises_title), Modifier.guideAnchor(GuideTip.SettingsExercises, enabled = guided).settingsTarget(SettingKey.ExercisesPage),
                icon = Icons.Rounded.Collections, description = stringResource(Res.string.exercises_manage_desc), onClick = onExercises
            )
            SettingsRow(
                stringResource(Res.string.ai_section_title), icon = Icons.Rounded.DocumentScanner, description = stringResource(aiDescription), onClick = onAi,
                modifier = Modifier.settingsTarget(SettingKey.AiPage)
            )
            SettingsRow(
                stringResource(Res.string.personalization_title), icon = Icons.Rounded.Palette,
                description = stringResource(Res.string.personalization_desc), onClick = onPersonalization,
                modifier = Modifier.settingsTarget(SettingKey.AppearancePage)
            )
            SettingsRow(
                stringResource(Res.string.notifications_title), icon = Icons.Rounded.Notifications,
                description = stringResource(Res.string.notifications_settings_desc), onClick = onNotifications,
                modifier = Modifier.settingsTarget(SettingKey.NotificationsPage)
            )
        }
    }
    if (typeGoal) TypeValueDialog(
        goalTitle, weeklyGoal.toString(), rememberRedesignColors(),
        accept = { text -> text.toIntOrNull()?.let { it in 1..WeeklyGoal.MAX } == true }, onDismiss = { typeGoal = false }
    ) {
        state.setWeeklyGoal(it.toInt())
        typeGoal = false
    }
}
