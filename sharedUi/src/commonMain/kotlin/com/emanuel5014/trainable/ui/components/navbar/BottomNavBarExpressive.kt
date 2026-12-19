package com.emanuel5014.trainable.ui.components

import com.emanuel5014.trainable.ui.redesign.Redesign
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Surface
import com.emanuel5014.trainable.ui.guide.guideAnchor
import com.emanuel5014.trainable.ui.glass.LocalPlatformGlass
import com.emanuel5014.trainable.ui.glass.GlassSource
import com.emanuel5014.trainable.ui.glass.actionGlass
import com.emanuel5014.trainable.ui.glass.actionGlassContainer
import com.emanuel5014.trainable.ui.glass.actionGlassElevation
import com.emanuel5014.trainable.ui.util.PlatformBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.emanuel5014.trainable.ui.navigation.MainTabs
import com.emanuel5014.trainable.ui.theme.OnPrimary
import com.emanuel5014.trainable.ui.theme.OnSurfaceVariant
import com.emanuel5014.trainable.ui.theme.Primary
import com.emanuel5014.trainable.ui.theme.ShapeFull
import com.emanuel5014.trainable.ui.theme.SurfaceContainerHigh
import kotlinx.coroutines.launch

/** Between the rim of the toolbar and its tabs. */
private val ToolbarPadding = FloatingNavBar.PillInset
private val TabHeight = FloatingNavBar.Height - ToolbarPadding * 2
/** A tab with its icon alone never gets narrower than this. */
private val TabMinWidth = 40.dp
/** Inside the selected tab, before its icon and after its label. */
private val LabelSide = 14.dp
private val LabelGap = 6.dp

/** The button is as tall as the toolbar beside it, so the two read as one bar. */
private val FabSize = FloatingNavBar.Height
private val FabGap = 8.dp

/** On a tablet the bar stays a bar for one hand, in the middle. */
private val MaxWidth = 480.dp

/**
 * Material 3 Expressive navigation: a floating toolbar with the five tabs, where the selected one
 * grows into a labelled pill. The main action of the tab on screen (see [NavBarActionEffect]) sits
 * as a button next to the toolbar, and slides in and out as the tab changes.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BottomNavBarExpressive(
    navController: NavHostController,
    pagerState: PagerState,
    modifier: Modifier = Modifier,
    /** The button beside the tabs. */
    actionOf: (tab: Int) -> NavBarAction? = NavBarActionManager::actionFor,
    /** What the system keeps for itself under the bar; none where the bar is only shown, as in the Appearance settings. */
    systemInset: Dp = floatingNavSystemInset()
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val haptic = LocalHapticFeedback.current
    val hapticEnabled by LocalHapticsSetting.current.collectAsState(initial = true)
    val scope = rememberCoroutineScope()

    val isOnMainTabs = currentRoute?.contains("MainTabs") == true || currentRoute == null
    val selectedIndex = if (isOnMainTabs) pagerState.currentPage else 0
    val items = localizedNavItems()
    val motion = remember { MotionScheme.expressive() }

    val action = actionOf(selectedIndex)
    // The last action stays around so the button can animate out still showing its icon
    var retainedAction by remember { mutableStateOf(action) }
    LaunchedEffect(action) { if (action != null) retainedAction = action }
    val displayedAction = action ?: retainedAction

    var menuExpanded by remember { mutableStateOf(false) }
    LaunchedEffect(selectedIndex) { menuExpanded = false }
    val menuOpen = menuExpanded && action is NavBarAction.Menu
    PlatformBackHandler(menuOpen) { menuExpanded = false }

    val labelStyle = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val selectedTitle = items.getOrNull(selectedIndex)?.title.orEmpty()
    val labelWidth = remember(selectedTitle, labelStyle, density) {
        with(density) { textMeasurer.measure(selectedTitle, labelStyle, maxLines = 1).size.width.toDp() }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .wrapContentWidth()
            .widthIn(max = MaxWidth + Redesign.Margin * 2)
            // The edges of the bar are the edges of the cards over it
            .padding(horizontal = Redesign.Margin)
            .padding(bottom = FloatingNavBar.Margin + systemInset)
    ) {
        // The tabs share the toolbar; the selected one takes what its label needs, when the others still fit
        val tabsWidth = maxWidth - (if (action != null) FabSize + FabGap else 0.dp) - ToolbarPadding * 2
        val labelledWidth = LabelSide * 2 + 24.dp + LabelGap + labelWidth
        val showLabel = tabsWidth >= labelledWidth + TabMinWidth * (items.size - 1)
        val selectedWidth = if (showLabel && isOnMainTabs) maxOf(labelledWidth, tabsWidth / items.size) else tabsWidth / items.size
        val otherWidth = if (showLabel && isOnMainTabs) (tabsWidth - selectedWidth) / (items.size - 1) else selectedWidth

        FabMenu(
            visible = menuOpen,
            items = (displayedAction as? NavBarAction.Menu)?.items.orEmpty(),
            onItemClick = { item ->
                if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                menuExpanded = false
                item.onClick()
            },
            motion = motion
        )

        Row(
            modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.weight(1f).height(FloatingNavBar.Height),
                shape = ShapeFull,
                color = SurfaceContainerHigh,
                contentColor = OnSurfaceVariant,
                shadowElevation = 6.dp
            ) {
                Row(Modifier.padding(ToolbarPadding).selectableGroup()) {
                    items.forEachIndexed { index, item ->
                        val isSelected = isOnMainTabs && selectedIndex == index
                        NavBarTab(
                            title = item.title,
                            icon = item.icon,
                            selected = isSelected,
                            showLabel = showLabel,
                            width = if (index == selectedIndex) selectedWidth else otherWidth,
                            labelStyle = labelStyle,
                            motion = motion,
                            onClick = {
                                if (!isSelected) {
                                    if (hapticEnabled) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                    if (!isOnMainTabs) {
                                        navController.navigate(MainTabs) {
                                            launchSingleTop = true
                                        }
                                    }
                                    scope.launch { pagerState.animateScrollToPage(index) }
                                }
                            }
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = action != null,
                enter = fadeIn(motion.fastEffectsSpec()) +
                    scaleIn(motion.fastSpatialSpec(), initialScale = 0.4f) +
                    expandHorizontally(motion.fastSpatialSpec(), expandFrom = Alignment.End),
                exit = fadeOut(motion.fastEffectsSpec()) +
                    scaleOut(motion.fastSpatialSpec(), targetScale = 0.4f) +
                    shrinkHorizontally(motion.fastSpatialSpec(), shrinkTowards = Alignment.End)
            ) {
                displayedAction?.let { shown ->
                    NavBarFab(
                        action = shown,
                        menuOpen = menuOpen,
                        motion = motion,
                        modifier = Modifier.padding(start = FabGap).then(
                            // The button stands in for the tab's own floating button, tip included
                            action?.tip?.takeIf { isOnMainTabs && !menuOpen }?.let { Modifier.guideAnchor(it, onCover = true) } ?: Modifier
                        ),
                        onClick = {
                            if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            when (shown) {
                                is NavBarAction.Click -> shown.onClick()
                                is NavBarAction.Menu -> menuExpanded = !menuExpanded
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun RowScope.NavBarTab(
    title: String,
    icon: ImageVector,
    selected: Boolean,
    showLabel: Boolean,
    width: Dp,
    labelStyle: TextStyle,
    motion: MotionScheme,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val labelVisible = selected && showLabel

    val container by animateColorAsState(
        targetValue = if (selected) Primary else Color.Transparent,
        animationSpec = motion.defaultEffectsSpec(),
        label = "tabContainer"
    )
    val content by animateColorAsState(
        targetValue = if (selected) OnPrimary else OnSurfaceVariant,
        animationSpec = motion.defaultEffectsSpec(),
        label = "tabContent"
    )
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.9f else 1f,
        animationSpec = motion.fastSpatialSpec(),
        label = "tabPress"
    )
    // Its share of the toolbar: the tabs always fill it, also while the button beside them comes or goes
    val share by animateFloatAsState(width.value, motion.defaultSpatialSpec(), label = "tabWidth")
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.12f else 1f,
        animationSpec = motion.defaultSpatialSpec(),
        label = "tabIcon"
    )

    Row(
        modifier = Modifier
            .weight(share.coerceAtLeast(1f))
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .height(TabHeight)
            .clip(ShapeFull)
            .background(container)
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = Role.Tab,
                onClick = onClick
            ),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title.takeIf { !labelVisible },
            tint = content,
            modifier = Modifier
                .size(24.dp)
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                }
        )
        AnimatedVisibility(
            visible = labelVisible,
            enter = fadeIn(motion.fastEffectsSpec()) +
                expandHorizontally(motion.defaultSpatialSpec(), expandFrom = Alignment.Start),
            exit = fadeOut(motion.fastEffectsSpec()) +
                shrinkHorizontally(motion.defaultSpatialSpec(), shrinkTowards = Alignment.Start)
        ) {
            Text(
                text = title,
                style = labelStyle,
                color = content,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(start = LabelGap)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NavBarFab(
    action: NavBarAction,
    menuOpen: Boolean,
    motion: MotionScheme,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = motion.fastSpatialSpec(),
        label = "fabPress"
    )
    // Rounded square at rest, rounding off to a circle while pressed or when its menu is open
    val corner by animateDpAsState(
        targetValue = if (isPressed || menuOpen) FabSize / 2 else 18.dp,
        animationSpec = motion.fastSpatialSpec(),
        label = "fabCorner"
    )
    val rotation by animateFloatAsState(
        targetValue = if (menuOpen) 45f else 0f,
        animationSpec = motion.fastSpatialSpec(),
        label = "fabRotation"
    )

    val glass = rememberNavBarActionGlass()
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        tooltip = { PlainTooltip { LocalPlatformGlass.current.NotAnOverlay(); Text(action.label) } },
        state = rememberTooltipState(),
        modifier = modifier
    ) {
        FloatingActionButton(
            onClick = onClick,
            modifier = Modifier
                .size(FabSize)
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                }
                .actionGlass(glass, MaterialTheme.colorScheme.primaryContainer, cornerRadius = corner.coerceAtLeast(0.dp)),
            shape = RoundedCornerShape(corner.coerceAtLeast(0.dp)),
            containerColor = actionGlassContainer(glass, MaterialTheme.colorScheme.primaryContainer),
            elevation = actionGlassElevation(glass),
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            interactionSource = interactionSource
        ) {
            AnimatedContent(
                targetState = action.icon,
                transitionSpec = {
                    (fadeIn(motion.fastEffectsSpec()) + scaleIn(motion.fastSpatialSpec(), initialScale = 0.5f))
                        .togetherWith(
                            fadeOut(motion.fastEffectsSpec()) + scaleOut(motion.fastSpatialSpec(), targetScale = 0.5f)
                        )
                },
                label = "fabIcon"
            ) { icon ->
                Icon(
                    imageVector = icon,
                    contentDescription = action.label,
                    modifier = Modifier.size(24.dp).rotate(rotation)
                )
            }
        }
    }
}

/** Choices that open upwards from the action button, as in a speed dial. */
@Composable
private fun BoxScope.FabMenu(
    visible: Boolean,
    items: List<NavBarMenuItem>,
    onItemClick: (NavBarMenuItem) -> Unit,
    motion: MotionScheme
) {
    AnimatedVisibility(
        visible = visible,
        modifier = Modifier.align(Alignment.BottomEnd),
        enter = fadeIn(motion.fastEffectsSpec()) +
            scaleIn(motion.fastSpatialSpec(), initialScale = 0.6f, transformOrigin = TransformOrigin(1f, 1f)),
        exit = fadeOut(motion.fastEffectsSpec()) +
            scaleOut(motion.fastSpatialSpec(), targetScale = 0.6f, transformOrigin = TransformOrigin(1f, 1f))
    ) {
        val glass = rememberNavBarActionGlass()
        Column(
            modifier = Modifier.padding(bottom = FabSize + FabGap),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items.forEach { item ->
                ExtendedFloatingActionButton(
                    onClick = { onItemClick(item) },
                    containerColor = actionGlassContainer(glass, MaterialTheme.colorScheme.primaryContainer),
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    shape = ShapeFull,
                    elevation = actionGlassElevation(glass),
                    modifier = Modifier.actionGlass(glass, MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Icon(imageVector = item.icon, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = item.label, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

/** The navbar sits outside the screens, so its action glass bends the app-wide copy of them. */
@Composable
private fun rememberNavBarActionGlass(): GlassSource? = LocalPlatformGlass.current.rememberNavBarActionSource()
