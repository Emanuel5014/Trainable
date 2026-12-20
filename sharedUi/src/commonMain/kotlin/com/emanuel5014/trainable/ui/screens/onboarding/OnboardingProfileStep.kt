package com.emanuel5014.trainable.ui.screens.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.domain.WeeklyGoal
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.onboarding_goal_label
import com.emanuel5014.trainable.sharedui.resources.onboarding_membership_clear
import com.emanuel5014.trainable.sharedui.resources.onboarding_membership_expiry
import com.emanuel5014.trainable.sharedui.resources.onboarding_membership_pick
import com.emanuel5014.trainable.sharedui.resources.onboarding_setup_footer
import com.emanuel5014.trainable.sharedui.resources.onboarding_setup_username_label
import com.emanuel5014.trainable.sharedui.resources.onboarding_setup_weight_label
import com.emanuel5014.trainable.sharedui.resources.onboarding_weight_unit
import com.emanuel5014.trainable.sharedui.resources.onboarding_you_title
import com.emanuel5014.trainable.sharedui.resources.profile_title
import com.emanuel5014.trainable.ui.redesign.DateWheelDialog
import com.emanuel5014.trainable.ui.redesign.NumberStrip
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignField
import com.emanuel5014.trainable.ui.redesign.RedesignSwitch
import com.emanuel5014.trainable.ui.redesign.SheetRoundButton
import com.emanuel5014.trainable.ui.redesign.TypeValueDialog
import com.emanuel5014.trainable.ui.redesign.redesignButton
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.screens.settings.settingsColors
import com.emanuel5014.trainable.ui.util.DateFormatter
import kotlin.time.Clock
import org.jetbrains.compose.resources.stringResource

/** "Iniziamo da te": name, unit, workouts per week, weight and the optional membership expiry. */
@Composable
internal fun ProfileStep(choices: OnboardingChoices, hero: @Composable () -> Unit) = OnboardingPage(
    stringResource(Res.string.profile_title), stringResource(Res.string.onboarding_you_title), hero, stringResource(Res.string.onboarding_setup_footer)
) {
    var username by choices.username
    var weightInput by choices.weightInput
    var goal by choices.weeklyGoalInput
    val unit by choices.weightUnit
    val expiry by choices.membershipExpiryDate
    var pickingDate by remember { mutableStateOf(false) }
    var typingGoal by remember { mutableStateOf(false) }
    val colors = settingsColors()
    val expiryLabel = stringResource(Res.string.onboarding_membership_expiry)

    val nameLabel = stringResource(Res.string.onboarding_setup_username_label)
    SetupField(nameLabel) {
        RedesignField(
            username, { username = it }, nameLabel, colors, placeholder = "Athlete",
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done)
        )
    }
    SetupField(stringResource(Res.string.onboarding_weight_unit)) {
        RedesignSwitch(listOf("kg" to "kg", "lb" to "lb"), unit, { choices.changeUnit(it) }, colors)
    }
    // A count of workouts, not weekdays: it can go past 7
    val goalLabel = stringResource(Res.string.onboarding_goal_label)
    SetupField(goalLabel, wide = true) {
        NumberStrip(WeeklyGoal.parse(goal), 1..WeeklyGoal.MAX, { goal = it.toString() }, goalLabel, colors, onType = { typingGoal = true })
    }
    val weightLabel = stringResource(Res.string.onboarding_setup_weight_label)
    SetupField(weightLabel) {
        RedesignField(
            weightInput, { weightInput = it }, weightLabel, colors, placeholder = "0",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
            trailing = { Text(unit, fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.onVariant) }
        )
    }
    SetupField(expiryLabel) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .redesignButton(CircleShape, colors.track) { pickingDate = true }
                    .heightIn(min = Redesign.TopControl)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = if (expiry != null) colors.accent else colors.on, modifier = Modifier.size(20.dp))
                Text(
                    expiry?.let { DateFormatter.format(it) } ?: stringResource(Res.string.onboarding_membership_pick),
                    fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on
                )
            }
            if (expiry != null) SheetRoundButton(
                Icons.Rounded.Close, stringResource(Res.string.onboarding_membership_clear), colors, size = Redesign.TopControl
            ) { choices.pickMembershipDate(null) }
        }
    }

    if (typingGoal) TypeValueDialog(
        goalLabel, WeeklyGoal.parse(goal).toString(), rememberRedesignColors(),
        accept = { text -> text.toIntOrNull()?.let { it in 1..WeeklyGoal.MAX } == true }, onDismiss = { typingGoal = false }
    ) {
        goal = it
        typingGoal = false
    }
    if (pickingDate) DateWheelDialog(
        expiryLabel, expiry ?: Clock.System.now().toEpochMilliseconds(), rememberRedesignColors(), onDismiss = { pickingDate = false }
    ) {
        choices.pickMembershipDate(it)
        pickingDate = false
    }
}
