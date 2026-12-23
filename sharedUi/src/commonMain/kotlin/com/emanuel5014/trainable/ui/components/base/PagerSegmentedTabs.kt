package com.emanuel5014.trainable.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import com.emanuel5014.trainable.ui.collectAsState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.model.GlassPart
import com.emanuel5014.trainable.ui.glass.LocalPlatformGlass
import com.emanuel5014.trainable.ui.theme.LocalGlassSettings
import com.emanuel5014.trainable.ui.theme.OnSurfaceVariant
import com.emanuel5014.trainable.ui.theme.Primary
import com.emanuel5014.trainable.ui.theme.ResponsiveSize
import com.emanuel5014.trainable.ui.theme.Shapes
import com.emanuel5014.trainable.ui.theme.Surface
import com.emanuel5014.trainable.ui.theme.SurfaceContainerHigh
import com.emanuel5014.trainable.ui.util.uppercaseUi
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.round

/**
 * The tabs over a pager, as the Routines page draws them: a track with a pill that follows the pager while it moves, so
 * the pill and the pages glide together. With Liquid Glass on for tabs they are the platform's glass tabs, whose capsule
 * can also be dragged to page.
 */
@Composable
fun PagerSegmentedTabs(titles: List<String>, pagerState: PagerState, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val hapticEnabled by LocalHapticsSetting.current.collectAsState(initial = true)
    val lastIndex = (titles.size - 1).coerceAtLeast(1).toFloat()
    val labelSize = ResponsiveSize.responsiveFontSize(MaterialTheme.typography.labelLarge.fontSize)
    val select: (Int) -> Unit = { index ->
        if (pagerState.currentPage != index) {
            scope.launch {
                if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                pagerState.animateScrollToPage(index)
            }
        }
    }

    if (LocalGlassSettings.current.isOn(GlassPart.Tabs) && LocalPlatformGlass.current.hasSegmentedTabs) {
        LocalPlatformGlass.current.SegmentedTabs(
            titles = titles,
            selectedIndex = pagerState.currentPage,
            progress = { (pagerState.currentPage + pagerState.currentPageOffsetFraction).coerceIn(0f, lastIndex) },
            onSelect = select,
            labelSize = labelSize,
            // Dragging the capsule pages the content with it; letting go settles on the nearest tab
            onScrub = { position ->
                val pageSize = pagerState.layoutInfo.pageSize + pagerState.layoutInfo.pageSpacing
                val now = pagerState.currentPage + pagerState.currentPageOffsetFraction
                pagerState.dispatchRawDelta((position - now) * pageSize)
            },
            onScrubEnd = { index -> scope.launch { pagerState.animateScrollToPage(index) } },
            onTick = { if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) },
            modifier = modifier
        )
        return
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(Shapes.large)
            .background(SurfaceContainerHigh)
            .padding(4.dp)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val gap = 4.dp
            val tabWidth = (maxWidth - gap * (titles.size - 1)) / titles.size
            // Continuous, in tabs: it follows animateScrollToPage, so the pill stays with the pages under it
            val progress = (pagerState.currentPage + pagerState.currentPageOffsetFraction).coerceIn(0f, lastIndex)
            // 0 at rest on a tab, 1 half way: the pill squashes and stretches while it travels
            val transit = (abs(progress - round(progress)) * 2f).coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .width(tabWidth)
                    .height(44.dp)
                    .offset(x = (tabWidth + gap) * progress)
                    .graphicsLayer {
                        scaleX = 1f + 0.10f * transit
                        scaleY = 1f - 0.05f * transit
                    }
                    .shadow(2.dp, Shapes.medium, clip = false)
                    .clip(Shapes.medium)
                    .background(Surface)
            )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            titles.forEachIndexed { index, title ->
                val isSelected = pagerState.currentPage == index
                val contentColor by animateColorAsState(
                    targetValue = if (isSelected) Primary else OnSurfaceVariant,
                    animationSpec = tween(durationMillis = 250),
                    label = "tab_content"
                )
                val textScale by animateFloatAsState(
                    targetValue = if (isSelected) 1f else 0.94f,
                    animationSpec = spring(dampingRatio = 0.7f, stiffness = 500f),
                    label = "tab_scale"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(Shapes.medium)
                        .selectable(selected = isSelected, role = Role.Tab, onClick = { select(index) }),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = title.uppercaseUi(),
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = labelSize),
                        fontWeight = if (isSelected) FontWeight.Black else FontWeight.SemiBold,
                        color = contentColor,
                        letterSpacing = 1.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.graphicsLayer {
                            scaleX = textScale
                            scaleY = textScale
                        }
                    )
                }
            }
        }
    }
}
