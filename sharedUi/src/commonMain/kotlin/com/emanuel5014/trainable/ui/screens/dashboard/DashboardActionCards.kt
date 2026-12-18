package com.emanuel5014.trainable.ui.screens.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ListAlt
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.delete
import com.emanuel5014.trainable.sharedui.resources.home_quick_workout
import com.emanuel5014.trainable.sharedui.resources.no_active_routines_message
import com.emanuel5014.trainable.ui.components.QuickSwipeBox
import com.emanuel5014.trainable.ui.components.quickSwipeDanger
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.SheetButton
import org.jetbrains.compose.resources.stringResource

/**
 * Fixed warm colour of an unfinished workout. Like the red of an expired membership it does not follow the palette,
 * so "resume" stands out even with Monochrome or dynamic colours.
 */
internal val ResumeAmber = Color(0xFFFFA94D)
internal val ResumeInk = Color(0xFF1A1A1A)

/** The amber gradient of an unfinished workout, with the membership card's light/dark strength. */
@Composable
internal fun resumeBrush(): Brush {
    val isDark = with(MaterialTheme.colorScheme.surface) { red + green + blue < 1.5f }
    return Brush.linearGradient(
        if (isDark) listOf(ResumeAmber.copy(alpha = 0.9f), ResumeAmber.copy(alpha = 0.6f))
        else listOf(ResumeAmber.copy(alpha = 0.45f), ResumeAmber.copy(alpha = 0.25f))
    )
}

/**
 * Swipe left to ask for deleting an unfinished workout (the dialog does the deleting); the card springs back. A fast
 * flick changes tab instead, and the delete needs a real drag that fires when the finger is lifted.
 */
@Composable
internal fun SessionSwipeToDelete(
    enabled: Boolean,
    onDeleteRequest: () -> Unit,
    content: @Composable () -> Unit
) {
    val haptic = LocalHapticFeedback.current

    QuickSwipeBox(
        startToEnd = null,
        endToStart = if (enabled) quickSwipeDanger(Icons.Rounded.DeleteSweep, stringResource(Res.string.delete)) else null,
        onSwiped = { direction ->
            if (direction == SwipeToDismissBoxValue.EndToStart) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onDeleteRequest()
            }
        },
        shape = RoundedCornerShape(Redesign.CardRadius)
    ) {
        content()
    }
}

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

/**
 * One wave flowing across the whole resume card, the same family as the weekly goal's wave. [phase] runs 0..1, one
 * wavelength.
 */
internal fun DrawScope.drawResumeWave(phase: Float) {
    val wavelength = size.width / 2f
    drawPath(
        wavePath(baseline = size.height * 0.58f, amplitude = 7.dp.toPx(), wavelength, shift = -phase * wavelength),
        color = Color.White.copy(alpha = 0.18f)
    )
}

/** A filled wave from [baseline] down to the bottom edge, moved sideways by [shift]. */
private fun DrawScope.wavePath(baseline: Float, amplitude: Float, wavelength: Float, shift: Float): Path = Path().apply {
    val half = wavelength / 2f
    var x = -wavelength + shift % wavelength - wavelength
    moveTo(x, size.height)
    lineTo(x, baseline)
    var up = true
    while (x < size.width + wavelength) {
        quadraticTo(x + half / 2f, baseline + if (up) -amplitude else amplitude, x + half, baseline)
        x += half
        up = !up
    }
    lineTo(x, size.height)
    close()
}
