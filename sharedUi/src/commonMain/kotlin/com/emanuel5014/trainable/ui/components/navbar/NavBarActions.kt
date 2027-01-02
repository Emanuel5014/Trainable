package com.emanuel5014.trainable.ui.components

import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.ui.platform.LocalLayoutDirection
import com.emanuel5014.trainable.ui.redesign.windowSides
import com.emanuel5014.trainable.ui.redesign.pageSides
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.emanuel5014.trainable.ui.redesign.BarButtonOrigin
import androidx.compose.ui.geometry.Rect
import com.emanuel5014.trainable.ui.guide.GuideTip
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.model.NavBarStyle

/** Style of the bottom navigation in use, so screens know whether the bar carries their main action. */
val LocalNavBarStyle = compositionLocalOf { NavBarStyle.Floating }

/** Height the expressive bar takes over the system's own, its lift included: as tall and as low as the floating one. */
val ExpressiveNavBarHeight = FloatingNavBar.Height + FloatingNavBar.Margin

/** Free space the main tabs keep below their content so the last item can scroll clear of the navbar. */
@Composable
fun navBarBottomClearance(): Dp =
    if (LocalNavBarStyle.current == NavBarStyle.Expressive) {
        ExpressiveNavBarHeight + floatingNavSystemInset() + 24.dp + livePillRoom()
    } else {
        // The bar and the button over it, with room to read the last card
        navBarTop() + FloatingNavBar.ActionGap + FloatingNavBar.ActionHeight + 10.dp
    }

/** Where the floating bar and the classic one end, from the bottom of the screen: the button and the workout pill stand over it. */
@Composable
internal fun navBarTop(): Dp =
    if (LocalNavBarStyle.current == NavBarStyle.Classic) classicNavBarHeight() + classicNavSystemInset()
    else FloatingNavBar.Margin + FloatingNavBar.Height + floatingNavSystemInset()

/** The classic bar without what it keeps for the system: the compact one of Material 3, taller only for a large font. */
@Composable
internal fun classicNavBarHeight(): Dp = maxOf(64.dp, 44.dp + with(LocalDensity.current) { 16.sp.toDp() })

/**
 * What the classic bar keeps free at the bottom: all of the 3-button bar, but only the room of the handle with gestures
 * and on iOS, where the system asks for more than the handle takes.
 */
@Composable
internal fun classicNavSystemInset(): Dp =
    maxOf(floatingNavSystemInset(), minOf(WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(), 16.dp))

/** Between the pill of the workout in progress and the expressive bar under it. */
internal val LivePillLift = 8.dp

/**
 * What the pill of the workout in progress takes over the expressive bar, for what the pages keep at their bottom. The
 * other bars always leave room for their button, where the pill goes.
 */
@Composable
private fun livePillRoom(): Dp =
    if (LivePillManager.pill == null) 0.dp else FloatingNavBar.ActionHeight + LivePillLift

/**
 * Height of the system bar the floating navbar must stay above: the 3-button bar on Android. It is 0 with gesture
 * navigation (the pill sits over the gesture handle on purpose) and on iOS, so those layouts don't move.
 */
@Composable
fun floatingNavSystemInset(): Dp = WindowInsets.tappableElement.asPaddingValues().calculateBottomPadding()

/**
 * From the bottom of the screen to the buttons that float over the end of a page or a sheet: as low as the floating bar,
 * wherever there is no bar for them to stand on.
 */
@Composable
fun floatingButtonBottom(): Dp = FloatingNavBar.Margin + floatingNavSystemInset()

/**
 * The same for what stands beside the bar, in the right column of a wide window: as low as the floating bar, which is in
 * the left one, but over the classic bar, which goes from side to side.
 */
@Composable
internal fun besideBarBottom(): Dp =
    if (LocalNavBarStyle.current == NavBarStyle.Classic) navBarTop() + 12.dp else floatingButtonBottom()

/** What a page keeps free over [floatingButtonBottom]: the button, and room to read the last row over it. */
val FloatingButtonRoom = FloatingNavBar.ActionHeight + 20.dp

/**
 * The button of a Scaffold, which would keep it over the system's bar and 16 more: down to [bottom]. On a
 * window wider than the page it follows the page in from the edge.
 */
@Composable
fun Modifier.scaffoldButtonBottom(bottom: Dp = floatingButtonBottom()): Modifier {
    val direction = LocalLayoutDirection.current
    return offset(
        x = windowSides().calculateEndPadding(direction) - pageSides().calculateEndPadding(direction),
        y = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 16.dp - bottom
    )
}

/** The floating bar's measures: 64 high, 20 from the sides and the bottom, its pill 4 inside the rim. */
object FloatingNavBar {
    val Margin = 20.dp
    val Height = 64.dp
    val PillInset = 4.dp
    val IconSize = 24.dp
    /** The button and the workout pill over the bar. */
    val ActionHeight = 56.dp
    val ActionIcon = 24.dp
    val ActionText = 16.sp
    val ActionPadding = 20.dp
    val ActionGap = 16.dp
}

/** Index of each tab of the main pager. */
object NavBarPage {
    const val Dashboard = 0
    const val Routines = 1
    const val History = 2
    const val Analytics = 3
    const val Settings = 4
    const val Count = 5
}

/** Main action of a tab: the one floating button over the bar, or the one next to the expressive toolbar. */
@Immutable
sealed interface NavBarAction {
    val icon: ImageVector
    val label: String

    /** What the newcomer's guide says about this button, if anything. */
    val tip: GuideTip?

    data class Click(
        override val icon: ImageVector,
        override val label: String,
        override val tip: GuideTip? = null,
        val onClick: () -> Unit
    ) : NavBarAction

    /** An action that opens a few choices above the button. */
    data class Menu(
        override val icon: ImageVector,
        override val label: String,
        val items: List<NavBarMenuItem>,
        override val tip: GuideTip? = null
    ) : NavBarAction
}

/** A name the choice of a menu can be given before it goes on; null when it is left empty. */
@Immutable
data class NavBarAsk(val title: String, val field: String, val confirm: String, val onConfirm: (String?) -> Unit)

@Immutable
data class NavBarMenuItem(
    val icon: ImageVector,
    val label: String,
    /** What the choice is for, under its name. */
    val detail: String? = null,
    /** What it wants to know first: the menu opens into the box that asks it, which then does the choice in place of [onClick]. */
    val ask: NavBarAsk? = null,
    val onClick: () -> Unit
)

/**
 * Where the tabs of the main pager hand their action to the navbar. The pager keeps every tab
 * composed, so actions are keyed by tab and the navbar picks the one of the tab on screen.
 */
object NavBarActionManager {
    private class Entry(val owner: Any, val action: NavBarAction)

    private val entries = mutableStateMapOf<Int, Entry>()

    /** Where the floating button is in the window, for the sheet that grows out of it; null while it is not there. */
    internal val buttonPlace: Rect? get() = buttonCoordinates?.takeIf { it.isAttached }?.boundsInWindow()

    internal var buttonCoordinates: LayoutCoordinates? = null

    /** Its corner right now, in px. */
    internal var buttonCorner = 0f

    /** Draws its icon and words, from its top left corner. */
    internal var buttonWords: (DrawScope.(alpha: Float) -> Unit)? = null

    /** Its body, which the sheet starts from. */
    internal var buttonColour = Color.Unspecified

    /** The sheet it has opened into: the button is not drawn for as long as that is there. */
    internal var openedInto: BarButtonOrigin? by mutableStateOf(null)

    /** How much of the button the sheet it has opened into leaves on the page. */
    internal val buttonPresence: Float get() = openedInto?.buttonPresence ?: 1f

    /** The section on top while the main pager is there: the finger may be dragging the next one in already. */
    var section by mutableStateOf<Int?>(null)
        internal set

    fun actionFor(page: Int): NavBarAction? = entries[page]?.action

    internal fun update(page: Int, owner: Any, action: NavBarAction?) {
        val current = entries[page]
        if (action == null) {
            if (current?.owner === owner) entries.remove(page)
        } else if (current == null || current.owner !== owner || current.action != action) {
            entries[page] = Entry(owner, action)
        }
    }
}

/**
 * Publishes [action] as the main action of [page] while this is composed; pass null when the tab has nothing to offer
 * right now.
 */
@Composable
fun NavBarActionEffect(page: Int, action: NavBarAction?) {
    // Tells apart two compositions of the same tab (e.g. while navigating back to it)
    val owner = remember { Any() }

    SideEffect { NavBarActionManager.update(page, owner, action) }
    DisposableEffect(page) {
        onDispose { NavBarActionManager.update(page, owner, null) }
    }
}

/**
 * For a sheet the floating button opens: the button itself grows into it and comes back when it closes. Null when the
 * button is not there, or when something else [opened][fromButton] the sheet.
 */
@Composable
internal fun rememberBarButtonOrigin(fromButton: Boolean = true): BarButtonOrigin? {
    val origin = remember {
        NavBarActionManager.buttonPlace?.takeIf { fromButton }?.let {
            BarButtonOrigin(it, { NavBarActionManager.buttonCorner }, NavBarActionManager.buttonWords, NavBarActionManager.buttonColour)
        }
    }
    DisposableEffect(origin) {
        NavBarActionManager.openedInto = origin
        onDispose { NavBarActionManager.openedInto = null }
    }
    return origin
}

/**
 * The Settings tab is heavy and rarely the first thing opened: it is composed a moment after the app has settled, or
 * as soon as the pager heads there, and then stays.
 */
@Composable
fun rememberSettingsReady(pagerState: PagerState): Boolean {
    var ready by remember { mutableStateOf(false) }
    LaunchedEffect(pagerState) {
        withTimeoutOrNull(SETTINGS_IDLE_MILLIS) {
            snapshotFlow { pagerState.targetPage >= NavBarPage.Analytics || pagerState.currentPage >= NavBarPage.Analytics }.first { it }
        }
        ready = true
    }
    return ready
}

private const val SETTINGS_IDLE_MILLIS = 3000L
