package com.emanuel5014.trainable.ui.screens.workout

import com.emanuel5014.trainable.ui.components.menu.MenuKey
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.ListAlt
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.unit.dp
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.deload_workout
import com.emanuel5014.trainable.sharedui.resources.deload_workout_desc
import com.emanuel5014.trainable.sharedui.resources.open_routine
import com.emanuel5014.trainable.sharedui.resources.organize_exercises
import com.emanuel5014.trainable.sharedui.resources.rename_workout
import com.emanuel5014.trainable.ui.components.menu.ExpressiveMenu
import com.emanuel5014.trainable.ui.components.menu.ExpressiveMenuGap
import com.emanuel5014.trainable.ui.components.menu.ExpressiveMenuItem
import com.emanuel5014.trainable.ui.components.menu.ExpressiveMenuSwitchItem
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.theme.OnSurfaceVariant
import org.jetbrains.compose.resources.stringResource

/**
 * The menu under the workout's name ([ExpressiveMenu]): what to do with the workout (rename, open its routine), then
 * the deload switch, a little apart.
 */
@Composable
internal fun WorkoutTitleMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    /** The name it comes out of, which stays over the veil. */
    key: MenuKey,
    keyContent: @Composable () -> Unit,
    canRename: Boolean,
    canOpenRoutine: Boolean,
    isDeload: Boolean,
    /** "Organise exercises", offered in a quick workout that has some. */
    canOrganize: Boolean = false,
    onOrganize: () -> Unit = {},
    onRename: () -> Unit,
    onOpenRoutine: () -> Unit,
    onSetDeload: (Boolean) -> Unit
) {
    ExpressiveMenu(expanded = expanded, onDismissRequest = onDismiss, width = 304.dp, key = key, keyContent = keyContent, indent = 8.dp) {
        val actions = buildList {
            if (canRename) add(TitleAction.RENAME)
            if (canOrganize) add(TitleAction.ORGANIZE)
            if (canOpenRoutine) add(TitleAction.OPEN_ROUTINE)
        }
        actions.forEachIndexed { i, action ->
            ExpressiveMenuItem(
                text = stringResource(
                    when (action) {
                        TitleAction.RENAME -> Res.string.rename_workout
                        TitleAction.ORGANIZE -> Res.string.organize_exercises
                        TitleAction.OPEN_ROUTINE -> Res.string.open_routine
                    }
                ),
                leadingIcon = when (action) {
                    TitleAction.RENAME -> Icons.Rounded.Edit
                    TitleAction.ORGANIZE -> Icons.Rounded.SwapVert
                    TitleAction.OPEN_ROUTINE -> Icons.AutoMirrored.Rounded.ListAlt
                },
                onClick = {
                    onDismiss()
                    when (action) {
                        TitleAction.RENAME -> onRename()
                        TitleAction.ORGANIZE -> onOrganize()
                        TitleAction.OPEN_ROUTINE -> onOpenRoutine()
                    }
                },
                // Opening the routine leaves the workout screen: the arrow says so
                trailing = if (action != TitleAction.OPEN_ROUTINE) null else {
                    { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = OnSurfaceVariant) }
                }
            )
        }
        if (actions.isNotEmpty()) ExpressiveMenuGap()
        // A deload workout stays in the history, out of stats, records and the next workout's values (DeloadRules)
        ExpressiveMenuSwitchItem(
            text = stringResource(Res.string.deload_workout),
            supportingText = stringResource(Res.string.deload_workout_desc),
            leadingIcon = Icons.AutoMirrored.Rounded.TrendingDown,
            checked = isDeload,
            onCheckedChange = onSetDeload
        )
    }
}

private enum class TitleAction { RENAME, ORGANIZE, OPEN_ROUTINE }

/** The small round arrow after the workout's name: the name opens a menu; it turns over while the menu is open. */
@Composable
internal fun TitleMenuChevron(open: Boolean, colors: RedesignColors, modifier: Modifier = Modifier) {
    val turn by animateFloatAsState(if (open) 180f else 0f, tween(RedesignMotion.OPEN, easing = RedesignMotion.Open), label = "title_menu_chevron")
    Box(modifier.size(24.dp).background(colors.track, CircleShape), contentAlignment = Alignment.Center) {
        Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = colors.on, modifier = Modifier.size(18.dp).rotate(turn))
    }
}
