package com.emanuel5014.trainable.ui.screens.analytics

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.model.HomeWidget
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.widget_move_home
import com.emanuel5014.trainable.sharedui.resources.widgets_title
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.screens.dashboard.WidgetCard
import com.emanuel5014.trainable.ui.theme.Primary
import com.emanuel5014.trainable.ui.util.uppercaseUi
import org.jetbrains.compose.resources.stringResource

/**
 * The statistics widgets that are not on the Dashboard, two to a row, each with "Move to the Dashboard" under it.
 * Nothing at all when every widget is on the Dashboard.
 */
@Composable
internal fun StatWidgetsSection(ui: StatWidgetsUi, onMoveHome: (HomeWidget) -> Unit, modifier: Modifier = Modifier) {
    if (ui.widgets.isEmpty()) return
    // The cards sit on the classic page here: the raised container keeps them apart from it
    val colors = rememberRedesignColors().copy(cardMid = MaterialTheme.colorScheme.surfaceContainerHigh)
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            stringResource(Res.string.widgets_title).uppercaseUi(),
            style = MaterialTheme.typography.labelMedium,
            color = Primary,
            fontWeight = FontWeight.Black
        )
        ui.widgets.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { widget ->
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        WidgetCard(widget, ui.stats[widget], ui.weightUnit, colors, Modifier.fillMaxWidth())
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(colors.accent.copy(alpha = 0.12f))
                                .clickable(role = Role.Button) { onMoveHome(widget) }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Dashboard, contentDescription = null, tint = colors.accent, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(Res.string.widget_move_home),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = colors.accent,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}
