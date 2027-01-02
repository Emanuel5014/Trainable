package com.emanuel5014.trainable.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.tab_analytics
import com.emanuel5014.trainable.sharedui.resources.tab_home
import com.emanuel5014.trainable.sharedui.resources.tab_settings
import com.emanuel5014.trainable.sharedui.resources.nav_history
import com.emanuel5014.trainable.sharedui.resources.nav_routines
import org.jetbrains.compose.resources.stringResource

@Composable
fun localizedNavItems(): List<LocalizedNavItem> = listOf(
    LocalizedNavItem(
        stringResource(Res.string.tab_home),
        Icons.Rounded.Home
    ),
    LocalizedNavItem(
        stringResource(Res.string.nav_routines),
        Icons.AutoMirrored.Rounded.Notes
    ),
    LocalizedNavItem(
        stringResource(Res.string.nav_history),
        Icons.Rounded.History
    ),
    LocalizedNavItem(
        stringResource(Res.string.tab_analytics),
        Icons.Rounded.Insights
    ),
    LocalizedNavItem(
        stringResource(Res.string.tab_settings),
        Icons.Rounded.Settings
    )
)

/**
 * The words under the icons of the floating bar: as large as reads well, smaller all together where the longest one
 * would not fit its [cell] (a small phone, a large font).
 */
@Composable
internal fun rememberNavLabelStyle(items: List<LocalizedNavItem>, cell: Dp): TextStyle {
    val style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp, lineHeight = 15.sp, fontWeight = FontWeight(750), letterSpacing = 0.sp)
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val titles = items.map { it.title }
    return remember(titles, style, cell, density) {
        val widest = titles.maxOf { measurer.measure(it, style, maxLines = 1, softWrap = false).size.width }
        // Clear of the round ends of the tab, which cut what reaches them
        val room = with(density) { (cell - 10.dp).toPx() }
        if (widest <= room) style else style.copy(fontSize = style.fontSize * (room / widest))
    }
}

data class LocalizedNavItem(
    val title: String,
    val icon: ImageVector
)
