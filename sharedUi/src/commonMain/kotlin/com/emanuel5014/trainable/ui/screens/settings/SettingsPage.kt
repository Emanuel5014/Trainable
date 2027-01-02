package com.emanuel5014.trainable.ui.screens.settings

import com.emanuel5014.trainable.ui.redesign.pagePadding
import com.emanuel5014.trainable.ui.redesign.pageSides
import com.emanuel5014.trainable.ui.components.FloatingButtonRoom
import com.emanuel5014.trainable.ui.components.floatingButtonBottom
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.emanuel5014.trainable.data.model.ScreenBackground
import com.emanuel5014.trainable.data.model.ScreenBackgroundStyle
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.nav_settings
import com.emanuel5014.trainable.ui.redesign.LocalCardGlass
import com.emanuel5014.trainable.ui.redesign.PageHeader
import com.emanuel5014.trainable.ui.redesign.PageTopBar
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignText
import com.emanuel5014.trainable.ui.redesign.ScreenBackgroundLayer
import com.emanuel5014.trainable.ui.redesign.SectionHeader
import com.emanuel5014.trainable.ui.redesign.SectionLook
import com.emanuel5014.trainable.ui.redesign.SectionTopBar
import com.emanuel5014.trainable.ui.redesign.TopBarProgress
import com.emanuel5014.trainable.ui.redesign.TopBarVeil
import com.emanuel5014.trainable.ui.redesign.pivotBackground
import com.emanuel5014.trainable.ui.redesign.pivotItem
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.redesign.rememberSectionLook
import com.emanuel5014.trainable.ui.screens.settings.search.LocalSettingsFrame
import com.emanuel5014.trainable.ui.screens.settings.search.SettingsFrame
import com.emanuel5014.trainable.ui.screens.settings.search.SettingsSearchBody
import com.emanuel5014.trainable.ui.screens.settings.search.SettingsSearchEffects
import com.emanuel5014.trainable.ui.screens.settings.search.SettingsSearchField
import com.emanuel5014.trainable.ui.screens.settings.search.SettingsSearchState
import com.emanuel5014.trainable.ui.screens.settings.search.settingsSearchProgress
import org.jetbrains.compose.resources.stringResource

/** What the user wants behind the pages, for those with no state of their own to read it from. */
val LocalScreenBackground = compositionLocalOf { ScreenBackground(ScreenBackgroundStyle.None) }

/** Between two groups of a settings page. */
internal val GroupGap = 22.dp

/** Over the bar of a page, and where the floating buttons at the end of one are. */
@Composable
private fun PageFrame(
    look: SectionLook,
    bar: TopBarProgress,
    top: Dp,
    /** What the bottom of the screen covers. */
    bottom: Dp,
    /** Where the rows of the page can be seen, for the one the search asks for. */
    frame: SettingsFrame,
    sections: Boolean,
    topBar: @Composable (Modifier) -> Unit,
    footer: (@Composable () -> Unit)?,
    veilFade: Dp = 28.dp,
    content: @Composable () -> Unit
) {
    with(LocalDensity.current) {
        frame.top = (top + Redesign.TopBarHeight + 16.dp).toPx()
        frame.bottom = (bottom + 16.dp).toPx()
    }
    Box(Modifier.fillMaxSize().onPlaced { frame.viewport = it }) {
        ScreenBackgroundLayer(
            background = look.background,
            colors = look.colors,
            photo = look.photo,
            modifier = Modifier.fillMaxSize().then(if (sections) Modifier.pivotBackground() else Modifier)
                .let { base -> look.cardGlass?.record(base) ?: base }
        )
        CompositionLocalProvider(
            LocalCardGlass provides look.cardGlass,
            LocalSettingsLook provides look,
            LocalSettingsFrame provides frame,
            LocalTextStyle provides LocalTextStyle.current.copy(letterSpacing = 0.sp)
        ) {
            content()
            TopBarVeil(top = top, alpha = { bar.veil }, colors = look.colors, fade = veilFade)
            topBar(Modifier.padding(top = top))
            footer?.invoke()
        }
    }
}

/** The Settings as a section of the app: the logo and its big title, with the first section's beside it. */
@Composable
fun SettingsSectionPage(
    title: String,
    eyebrow: String,
    next: String,
    onNext: () -> Unit,
    scroll: ScrollState,
    bottom: Dp,
    snackbarHost: @Composable () -> Unit,
    search: SettingsSearchState,
    /** What the search found, given how open it is and where the page is. */
    results: @Composable (State<Float>, SettingsFrame) -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val look = rememberSectionLook(LocalScreenBackground.current)
    val density = LocalDensity.current
    val bar = remember(density, scroll) { TopBarProgress { with(density) { scroll.value.toDp().value } } }
    val frame = remember(scroll) { SettingsFrame(scroll, collects = true) }
    val searching = settingsSearchProgress(search)
    SettingsSearchEffects(search, searching, scroll, frame)
    // The tab's bar and the pill of the workout in progress float over this page: what it says goes over them too
    Scaffold(containerColor = Color.Transparent, snackbarHost = { Box(Modifier.padding(bottom = bottom)) { snackbarHost() } }) { paddingValues ->
        val top = paddingValues.calculateTopPadding()
        val end = paddingValues.calculateBottomPadding() + bottom
        // Under the bar the open search stays still: the content goes behind the two of them
        PageFrame(look, bar, top, end, frame, sections = true, footer = null, veilFade = if (search.open) 4.dp else 28.dp, topBar = { modifier ->
            SectionTopBar(title, { bar.smallTitle }, look.colors, modifier) {}
        }) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { search.pageHeight = it.height }
                    .verticalScroll(scroll)
                    .padding(pageSides())
                    .padding(horizontal = Redesign.Margin)
                    .padding(top = top + Redesign.TopBarHeight + 12.dp)
            ) {
                SectionHeader(eyebrow, title, next, onNext, look.colors, bar)
                Spacer(Modifier.height(GroupGap))
                SettingsSearchField(search, searching, Modifier.staysUnderBar(scroll, enabled = search.open).pivotItem())
                SettingsSearchBody(search, searching, bar = top + Redesign.TopBarHeight, results = { results(searching, frame) }) {
                    Column(Modifier.fillMaxWidth().padding(top = GroupGap, bottom = end), verticalArrangement = Arrangement.spacedBy(GroupGap), content = content)
                }
            }
        }
    }
}

/** A page opened from the Settings: the way back, its name under "Settings", and its groups one under the other. */
@Composable
fun SettingsPage(
    title: String,
    onBack: () -> Unit,
    eyebrow: String = stringResource(Res.string.nav_settings),
    snackbarHost: @Composable () -> Unit = {},
    actions: @Composable () -> Unit = {},
    /** The button that floats at the end of the page. */
    floating: (@Composable () -> Unit)? = null,
    subtitle: String? = null,
    scroll: ScrollState = rememberScrollState(),
    /** How softly the content goes under the bar; short where something stays still right below it ([staysUnderBar]). */
    veilFade: Dp = 28.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val look = rememberSectionLook(LocalScreenBackground.current)
    val density = LocalDensity.current
    val bar = remember(density, scroll) { TopBarProgress { with(density) { scroll.value.toDp().value } } }
    Scaffold(containerColor = look.colors.page, snackbarHost = snackbarHost) { paddingValues ->
        val top = paddingValues.calculateTopPadding()
        val bottom = paddingValues.calculateBottomPadding()
        PageFrame(
            look, bar, top, bottom, remember(scroll) { SettingsFrame(scroll) }, sections = false, veilFade = veilFade,
            footer = floating?.let { { Floating(it) } },
            topBar = { modifier -> RedesignText { PageTopBar(title, { bar.smallTitle }, look.colors, modifier, onBack = onBack, actions = actions) } }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
                    .verticalScroll(scroll)
                    .padding(pageSides())
                    .padding(horizontal = Redesign.Margin)
                    .padding(top = top + Redesign.TopBarHeight + 12.dp, bottom = if (floating == null) bottom + 32.dp else floatingButtonBottom() + FloatingButtonRoom),
                verticalArrangement = Arrangement.spacedBy(GroupGap)
            ) {
                PageHeader(eyebrow, title, look.colors, bar, subtitle = subtitle)
                content()
            }
        }
    }
}

/**
 * Something of a [SettingsPage] that stops under the bar while the rest goes on scrolling behind it, over the page's own
 * colour. [enabled] false where the window is too short to give it that room.
 */
@Composable
fun Modifier.staysUnderBar(scroll: ScrollState, enabled: Boolean): Modifier {
    val page = (LocalSettingsLook.current?.colors ?: rememberRedesignColors()).page
    val at = remember { mutableFloatStateOf(Float.MAX_VALUE) }
    val frame = LocalSettingsFrame.current
    SideEffect { if (!enabled) frame?.pinned = 0f }
    // The page starts 12 under the bar's row; stopped, it stays 8 under it, where the bar's veil ends
    fun GraphicsLayerScope.over() = if (enabled) (scroll.value - at.floatValue - 4.dp.toPx()).coerceAtLeast(0f) else 0f
    return onPlaced {
        at.floatValue = it.positionInParent().y
        // A row the search asks for has to stop under this
        frame?.pinned = if (enabled) it.size.height.toFloat() else 0f
    }
        .zIndex(1f)
        .graphicsLayer { translationY = over() }
        .drawBehind {
            val stopped = if (enabled) ((scroll.value - at.floatValue) / 12.dp.toPx()).coerceIn(0f, 1f) else 0f
            if (stopped == 0f) return@drawBehind
            val side = Redesign.Margin.toPx()
            val fade = 16.dp.toPx()
            val tall = size.height + fade
            drawRect(
                Brush.verticalGradient(0f to page, size.height / tall to page, 1f to page.copy(alpha = 0f), startY = 0f, endY = tall),
                Offset(-side, 0f), Size(size.width + side * 2, tall), alpha = stopped
            )
        }
}

@Composable
private fun Floating(button: @Composable () -> Unit) =
    Box(Modifier.fillMaxSize().imePadding().padding(pageSides()).padding(end = Redesign.Margin, bottom = floatingButtonBottom()), contentAlignment = Alignment.BottomEnd) { button() }

/** The same page over a list that may be long. */
@Composable
fun SettingsListPage(
    title: String,
    onBack: () -> Unit,
    eyebrow: String = stringResource(Res.string.nav_settings),
    state: LazyListState = rememberLazyListState(),
    spacing: Dp = 12.dp,
    snackbarHost: @Composable () -> Unit = {},
    actions: @Composable () -> Unit = {},
    floating: (@Composable () -> Unit)? = null,
    subtitle: String? = null,
    dimmed: Boolean = false,
    /** Back only leaves what was started on the page: see [PageTopBar]. */
    cancels: Boolean = false,
    listModifier: Modifier = Modifier,
    /** False while something of the list is held: the finger then moves that. */
    scrolls: Boolean = true,
    content: LazyListScope.() -> Unit
) {
    val look = rememberSectionLook(LocalScreenBackground.current)
    val density = LocalDensity.current
    val bar = remember(density, state) {
        TopBarProgress { if (state.firstVisibleItemIndex > 0) 1000f else with(density) { state.firstVisibleItemScrollOffset.toDp().value } }
    }
    Scaffold(containerColor = look.colors.page, snackbarHost = snackbarHost) { paddingValues ->
        val top = paddingValues.calculateTopPadding()
        val bottom = paddingValues.calculateBottomPadding()
        val frame = remember(state) { SettingsFrame(state) }
        LaunchedEffect(frame) { frame.lookFurther() }
        PageFrame(
            look, bar, top, bottom, frame, sections = false,
            footer = floating?.let { { Floating(it) } },
            topBar = { modifier ->
                RedesignText { PageTopBar(title, { bar.smallTitle }, look.colors, modifier, onBack = onBack, cancels = cancels, actions = actions) }
            }
        ) {
            LazyColumn(
                state = state,
                userScrollEnabled = scrolls,
                modifier = Modifier.fillMaxSize().imePadding().then(listModifier),
                contentPadding = pagePadding(
                    top = top + Redesign.TopBarHeight + 12.dp, bottom = if (floating == null) bottom + 32.dp else floatingButtonBottom() + FloatingButtonRoom
                ),
                verticalArrangement = Arrangement.spacedBy(spacing)
            ) {
                item(key = "page_header") { PageHeader(eyebrow, title, look.colors, bar, Modifier.padding(bottom = (GroupGap - spacing).coerceAtLeast(0.dp)), subtitle, dimmed) }
                content()
            }
        }
    }
}

/** Settings rows in a sheet or a window: the same rows over its own body, in the style's solid colours. */
@Composable
fun SettingsSheetRows(modifier: Modifier = Modifier, inset: Dp = 16.dp, content: @Composable () -> Unit) {
    val colors = rememberRedesignColors()
    CompositionLocalProvider(LocalSettingsLook provides null, LocalCardGlass provides null) {
        Column(modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(colors.rowBackground)) {
            SeparatedRows(inset = inset, content = content)
        }
    }
}
