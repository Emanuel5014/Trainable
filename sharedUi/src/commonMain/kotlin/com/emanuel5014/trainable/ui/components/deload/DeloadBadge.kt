package com.emanuel5014.trainable.ui.components.deload

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.deload_badge
import com.emanuel5014.trainable.ui.redesign.SmallBadge
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import org.jetbrains.compose.resources.stringResource

/** "Deload": marks a deload workout (see DeloadRules) in the workout bar, the history and the exercise detail. */
@Composable
fun DeloadBadge(modifier: Modifier = Modifier, showIcon: Boolean = true) = SmallBadge(
    stringResource(Res.string.deload_badge), rememberRedesignColors(), modifier, strong = true,
    icon = if (showIcon) Icons.AutoMirrored.Rounded.TrendingDown else null
)
