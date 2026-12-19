package com.emanuel5014.trainable.ui.redesign

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.ui.glass.LocalPlatformGlass

/** Something a menu does; [danger] writes it in red. */
class RedesignMenuAction(val label: String, val icon: ImageVector?, val danger: Boolean = false, val onClick: () -> Unit)

/** The menu of a small button: what can be done, each with its icon, if it has one, at the right. */
@Composable
fun RedesignMenu(open: Boolean, onDismiss: () -> Unit, actions: List<RedesignMenuAction>) {
    val colors = rememberRedesignColors()
    DropdownMenu(
        expanded = open, onDismissRequest = onDismiss, shape = RoundedCornerShape(22.dp), containerColor = colors.sheetBody,
        border = BorderStroke(0.5.dp, colors.sheetRim),
        // A shadow would show through the see-through body
        shadowElevation = if (colors.frosted) 0.dp else MenuDefaults.ShadowElevation
    ) {
        LocalPlatformGlass.current.NotAnOverlay()
        frostBehind(veil = true, open = open)
        actions.forEachIndexed { index, action ->
            if (index > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(colors.separator))
            val ink = if (action.danger) MaterialTheme.colorScheme.error else colors.on
            DropdownMenuItem(
                text = { Text(action.label, fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp, color = ink) },
                trailingIcon = action.icon?.let { { Icon(it, contentDescription = null, tint = ink, modifier = Modifier.size(20.dp)) } },
                contentPadding = PaddingValues(horizontal = 18.dp),
                modifier = Modifier.widthIn(min = 200.dp),
                onClick = { onDismiss(); action.onClick() }
            )
        }
    }
}
