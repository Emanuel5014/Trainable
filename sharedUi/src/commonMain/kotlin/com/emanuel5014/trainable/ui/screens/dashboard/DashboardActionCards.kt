package com.emanuel5014.trainable.ui.screens.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ListAlt
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.home_quick_workout
import com.emanuel5014.trainable.sharedui.resources.no_active_routines_message
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.SheetButton
import org.jetbrains.compose.resources.stringResource

/** Starts a workout without a routine; shown when the bar has no button of its own for it. */
@Composable
internal fun QuickWorkoutButton(colors: RedesignColors, onClick: () -> Unit, modifier: Modifier = Modifier) =
    SheetButton(stringResource(Res.string.home_quick_workout), colors, modifier.fillMaxWidth(), icon = Icons.Rounded.Bolt, main = true, onClick = onClick)

/** Shown in the week card when there is nothing to start or continue. Not clickable. */
@Composable
internal fun NoRoutinesInvite(colors: RedesignColors, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(44.dp).background(colors.track, CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.AutoMirrored.Rounded.ListAlt, contentDescription = null, tint = colors.onVariant, modifier = Modifier.size(22.dp))
        }
        Text(
            stringResource(Res.string.no_active_routines_message), fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium,
            color = colors.onVariant, modifier = Modifier.weight(1f)
        )
    }
}
