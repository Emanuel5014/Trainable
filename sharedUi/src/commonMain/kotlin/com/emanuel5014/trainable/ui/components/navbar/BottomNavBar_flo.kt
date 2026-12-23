package com.emanuel5014.trainable.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.emanuel5014.trainable.ui.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.emanuel5014.trainable.ui.navigation.MainTabs
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.theme.ShapeFull
import dev.chrisbanes.haze.HazeState

private val BarPadding = FloatingNavBar.PillInset

@Composable
fun BottomNavBarFlo(
    navController: NavHostController,
    pagerState: androidx.compose.foundation.pager.PagerState,
    hazeState: HazeState,
    isDark: Boolean = true,
    modifier: Modifier = Modifier,
    /** What the system keeps for itself under the bar; none where the bar is only shown, as in the Appearance settings. */
    systemInset: Dp = floatingNavSystemInset()
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val haptic = LocalHapticFeedback.current
    val hapticEnabled by LocalHapticsSetting.current.collectAsState(initial = true)

    val isOnMainTabs = currentRoute?.contains("MainTabs") == true || currentRoute == null
    val items = localizedNavItems()
    val pillState = rememberNavPillState(pagerState, items.size)
    val colors = rememberRedesignColors()
    val frost = navFrost(colors)
    val barShape = RoundedCornerShape(FloatingNavBar.Height / 2)
    // Ritmo fills the chosen tab with the full colour, Material with its quiet container
    val pillColor = if (colors.material) colors.done else colors.action
    val pillInk = if (colors.material) colors.onDone else colors.onAction

    // The pill swells a little while a finger holds it. Kept as State so only the draw phase reads it.
    val grab = animateFloatAsState(
        targetValue = if (pillState.isDragging) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "pillGrab"
    )

    Surface(
        modifier = modifier
            .padding(horizontal = FloatingNavBar.Margin)
            .padding(bottom = FloatingNavBar.Margin + systemInset),
        shape = barShape,
        color = Color.Transparent,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(barShape)
                .navFrost(hazeState, frost)
                .border(width = 0.5.dp, color = colors.separator, shape = barShape)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    // Both of these see the whole bar (before the padding): the finger and the pill
                    // share one coordinate space. Taps never reach this gesture, only a horizontal drag does.
                    .pointerInput(pillState) {
                        val barPadding = BarPadding.toPx()
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val dragStart = awaitHorizontalTouchSlopOrCancellation(down.id) { change, _ ->
                                change.consume()
                            } ?: return@awaitEachGesture

                            val cellWidth = (size.width - 2 * barPadding) / pillState.count
                            fun fingerPosition(x: Float) =
                                NavPillMath.positionForFinger(x - barPadding, cellWidth, pillState.count)

                            var tickIndex = NavPillMath.nearestIndex(
                                fingerPosition(dragStart.position.x), pillState.count
                            )
                            pillState.beginDrag(fingerPosition(dragStart.position.x))
                            val finished = horizontalDrag(dragStart.id) { change ->
                                val position = fingerPosition(change.position.x)
                                pillState.dragTo(position)
                                change.consume()

                                val index = NavPillMath.closestIndexWithHysteresis(
                                    tickIndex, position, pillState.count
                                )
                                if (index != tickIndex) {
                                    tickIndex = index
                                    if (hapticEnabled) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                }
                            }
                            pillState.endDrag(cancelled = !finished)
                        }
                    }
                    // Active indicator: a capsule nearly as tall as the bar that follows the finger,
                    // the pager or its settle spring. Drawn here so moving it never recomposes anything.
                    .drawBehind {
                        val barPadding = BarPadding.toPx()
                        val inset = barPadding
                        val cellWidth = (size.width - 2 * barPadding) / pillState.count
                        val pillSize = Size(
                            width = cellWidth + 2 * (barPadding - inset),
                            height = size.height - 2 * inset
                        )
                        val topLeft = Offset(inset + pillState.position * cellWidth, inset)
                        val swell = 1f + 0.03f * grab.value
                        scale(swell, swell, pivot = topLeft + Offset(pillSize.width / 2, pillSize.height / 2)) {
                            drawRoundRect(
                                color = pillColor,
                                topLeft = topLeft,
                                size = pillSize,
                                cornerRadius = CornerRadius(pillSize.height / 2)
                            )
                        }
                    }
                    .padding(horizontal = BarPadding, vertical = BarPadding)
            ) {
                BoxWithConstraints {
                    val labels = rememberNavLabelStyle(items, maxWidth / items.size)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items.forEachIndexed { index, item ->
                            val interactionSource = remember { MutableInteractionSource() }
                            val isPressed by interactionSource.collectIsPressedAsState()

                            // 1 with the pill right on this item, fading to 0 one item away: tint and weight
                            // follow it, so the item lights up as the pill passes
                            val proximity by remember(index) {
                                derivedStateOf { NavPillMath.proximity(pillState.position, index) }
                            }
                            val itemTint = lerpColor(colors.onVariant, pillInk, proximity)

                            // Squeeze feedback on press, snapping back with a spring
                            val pressScale by animateFloatAsState(
                                targetValue = if (isPressed) 0.92f else 1f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessHigh
                                ),
                                label = "pressScale"
                            )

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(FloatingNavBar.Height - BarPadding * 2)
                                    .clip(ShapeFull)
                                    .clickable(
                                        interactionSource = interactionSource,
                                        indication = null
                                    ) {
                                        if (!isOnMainTabs || index != pagerState.targetPage) {
                                            if (hapticEnabled) {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            }
                                            if (!isOnMainTabs) {
                                                navController.navigate(MainTabs) {
                                                    launchSingleTop = true
                                                }
                                            }
                                            pillState.settleOn(index)
                                        }
                                    }
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.scale(pressScale)
                                ) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = item.title,
                                        tint = itemTint,
                                        modifier = Modifier.size(FloatingNavBar.IconSize)
                                    )
                                }

                                Spacer(modifier = Modifier.height(2.dp))

                                Text(
                                    text = item.title,
                                    style = labels.copy(fontWeight = FontWeight(lerp(650, 750, proximity))),
                                    color = itemTint,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
