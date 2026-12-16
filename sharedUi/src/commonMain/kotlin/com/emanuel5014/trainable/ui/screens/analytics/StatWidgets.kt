package com.emanuel5014.trainable.ui.screens.analytics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.model.HomeWidget
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.widget_move_home
import com.emanuel5014.trainable.sharedui.resources.widgets_title
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.redesignPress
import com.emanuel5014.trainable.ui.redesign.redesignSurface
import com.emanuel5014.trainable.ui.screens.dashboard.WidgetCard
import org.jetbrains.compose.resources.stringResource

/**
 * The statistics widgets that are not on the Dashboard, two to a row, each with "Move to the Dashboard" under it.
 * Nothing at all when every widget is on the Dashboard.
 */
@Composable
internal fun StatWidgetsSection(ui: StatWidgetsUi, colors: RedesignColors, onMoveHome: (HomeWidget) -> Unit, modifier: Modifier = Modifier) {
    if (ui.widgets.isEmpty()) return
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PartTitle(stringResource(Res.string.widgets_title), null, colors, colors.onVariant)
        ui.widgets.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { widget ->
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        WidgetCard(widget, ui.stats[widget], ui.weightUnit, colors, Modifier.fillMaxWidth())
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .redesignSurface(CircleShape, colors.cardMid)
                                .clip(CircleShape)
                                .redesignPress(role = Role.Button) { onMoveHome(widget) }
                                .heightIn(min = Redesign.TopControl)
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Dashboard, contentDescription = null, tint = colors.on, modifier = Modifier.size(16.dp))
                            Text(
                                text = stringResource(Res.string.widget_move_home), fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.Bold,
                                color = colors.on, maxLines = 2, overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}
