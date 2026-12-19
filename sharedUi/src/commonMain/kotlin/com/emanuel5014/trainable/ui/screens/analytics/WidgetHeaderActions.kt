package com.emanuel5014.trainable.ui.screens.analytics

import com.emanuel5014.trainable.ui.components.menu.rememberMenuKey
import com.emanuel5014.trainable.ui.components.menu.menuKey
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.deform
import com.emanuel5014.trainable.ui.redesign.pressShrink
import com.emanuel5014.trainable.ui.redesign.redesignClick
import com.emanuel5014.trainable.ui.redesign.rememberRedesignPress
import com.emanuel5014.trainable.ui.components.menu.ExpressiveMenuItem
import com.emanuel5014.trainable.ui.components.menu.ExpressiveMenuGap
import com.emanuel5014.trainable.ui.components.menu.ExpressiveMenu
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.redesignPress
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.analytics_more_options
import com.emanuel5014.trainable.sharedui.resources.analytics_period
import com.emanuel5014.trainable.sharedui.resources.analytics_remove
import com.emanuel5014.trainable.sharedui.resources.edit
import org.jetbrains.compose.resources.stringResource

/** One entry of a widget's ⋮ menu. */
data class WidgetMenuAction(
    val label: String,
    val icon: ImageVector,
    val isDestructive: Boolean = false,
    val onClick: () -> Unit
)

/** The usual ⋮ entries: "Modifica" (when [onEdit] is given) then "Rimuovi" (when [onRemove] is given). */
@Composable
fun widgetMenuActions(onEdit: (() -> Unit)?, onRemove: (() -> Unit)?): List<WidgetMenuAction> {
    val editLabel = stringResource(Res.string.edit)
    val removeLabel = stringResource(Res.string.analytics_remove)
    return buildList {
        if (onEdit != null) add(WidgetMenuAction(editLabel, Icons.Rounded.Edit, onClick = onEdit))
        if (onRemove != null) add(WidgetMenuAction(removeLabel, Icons.Rounded.Delete, isDestructive = true, onClick = onRemove))
    }
}

/** Right side of a chart's header: an optional period chip, which changes the period at once, and the \u22EE menu. */
@Composable
fun WidgetHeaderActions(
    period: AnalyticsTimeRange?,
    onPeriodChange: (AnalyticsTimeRange) -> Unit,
    menuActions: List<WidgetMenuAction>,
    colors: RedesignColors,
    modifier: Modifier = Modifier
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        if (period != null) PeriodChip(period, onPeriodChange, colors)
        if (menuActions.isNotEmpty()) OverflowMenu(menuActions, colors)
    }
}

/** A choice written in a 32 dp capsule, 44 to the touch, with the arrow that says it opens. */
@Composable
fun ChoiceChip(
    label: String,
    description: String,
    colors: RedesignColors,
    modifier: Modifier = Modifier,
    /** While its menu is open the arrow points back up. */
    open: Boolean = false,
    onClick: () -> Unit
) {
    val press = rememberRedesignPress()
    val turn by animateFloatAsState(
        if (open) 180f else 0f, tween(if (open) RedesignMotion.OPEN else RedesignMotion.CLOSE, easing = RedesignMotion.Open), label = "arrow"
    )
    Box(
        modifier = modifier
            .redesignClick(press, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description }
            .height(Redesign.TopControl),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.pressShrink(press).height(32.dp).background(colors.track, press.deform(CircleShape)).padding(start = 12.dp, end = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = colors.on,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false)
            )
            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = colors.on, modifier = Modifier.size(18.dp).graphicsLayer { rotationZ = turn })
        }
    }
}

@Composable
private fun PeriodChip(period: AnalyticsTimeRange, onPeriodChange: (AnalyticsTimeRange) -> Unit, colors: RedesignColors) {
    var open by remember { mutableStateOf(false) }
    val label = stringResource(period.labelResId)
    Box {
        val key = rememberMenuKey()
        ChoiceChip(label, stringResource(Res.string.analytics_period, label), colors, Modifier.menuKey(key), open = open) { open = true }
        // The periods as joined rows; the chosen one is the filled pill with a check
        val ranges = AnalyticsTimeRange.entries
        ExpressiveMenu(
            expanded = open, onDismissRequest = { open = false }, key = key,
            keyContent = { ChoiceChip(label, "", colors, open = open) {} }
        ) {
            ranges.forEachIndexed { i, range ->
                ExpressiveMenuItem(
                    text = stringResource(range.labelResId),
                    selected = range == period,
                    onClick = {
                        open = false
                        if (range != period) onPeriodChange(range)
                    }
                )
            }
        }
    }
}

@Composable
private fun OverflowMenu(actions: List<WidgetMenuAction>, colors: RedesignColors) {
    var open by remember { mutableStateOf(false) }
    Box {
        val key = rememberMenuKey()
        @Composable
        fun Dots() = Icon(
            Icons.Rounded.MoreVert, contentDescription = stringResource(Res.string.analytics_more_options), tint = colors.onVariant, modifier = Modifier.size(22.dp)
        )
        Box(Modifier.menuKey(key).size(Redesign.TopControl).redesignPress(role = Role.Button) { open = true }, contentAlignment = Alignment.Center) { Dots() }
        // Plain actions as joined rows; a destructive one ("Remove") is set apart in its own run, in red
        val plain = actions.filter { !it.isDestructive }
        val destructive = actions.filter { it.isDestructive }
        ExpressiveMenu(
            expanded = open, onDismissRequest = { open = false }, key = key, keyContent = { Box(contentAlignment = Alignment.Center) { Dots() } }
        ) {
            plain.forEachIndexed { i, action ->
                ExpressiveMenuItem(
                    text = action.label,
                    leadingIcon = action.icon,
                    onClick = {
                        open = false
                        action.onClick()
                    }
                )
            }
            if (plain.isNotEmpty() && destructive.isNotEmpty()) ExpressiveMenuGap()
            destructive.forEachIndexed { i, action ->
                ExpressiveMenuItem(
                    text = action.label,
                    leadingIcon = action.icon,
                    destructive = true,
                    onClick = {
                        open = false
                        action.onClick()
                    }
                )
            }
        }
    }
}
