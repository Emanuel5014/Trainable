package com.emanuel5014.trainable.ui.redesign

import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.close
import org.jetbrains.compose.resources.stringResource

/** What the app says at the bottom of the screen: a line, the action it offers and, if asked for, the way to close it. */
@Composable
fun RedesignSnackbarHost(state: SnackbarHostState, colors: RedesignColors, modifier: Modifier = Modifier) = SnackbarHost(state, modifier) { data ->
    val shape = RoundedCornerShape(28.dp)
    RedesignText {
        Row(
            modifier = Modifier
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .widthIn(max = PageWidth)
                .fillMaxWidth()
                .clip(shape)
                .background(colors.sheet)
                .border(1.dp, colors.separator, shape)
                .heightIn(min = 56.dp)
                .padding(start = 18.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                data.visuals.message, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on,
                modifier = Modifier.weight(1f)
            )
            data.visuals.actionLabel?.let { label ->
                Box(
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .redesignButton(CircleShape, colors.action, onClick = data::performAction)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(label, fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = colors.onAction)
                }
            }
            if (data.visuals.withDismissAction) Box(
                modifier = Modifier
                    .size(40.dp)
                    .redesignButton(CircleShape, colors.track, onClick = data::dismiss),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.close), tint = colors.on, modifier = Modifier.size(20.dp))
            }
        }
    }
}
