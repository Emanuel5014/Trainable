package com.emanuel5014.trainable.ui.screens.settings.search

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import com.emanuel5014.trainable.ui.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emanuel5014.trainable.data.model.AppStyle
import com.emanuel5014.trainable.data.model.RitmoPalette
import com.emanuel5014.trainable.data.model.ThemeSource
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.back
import com.emanuel5014.trainable.sharedui.resources.settings_search
import com.emanuel5014.trainable.sharedui.resources.settings_search_none
import com.emanuel5014.trainable.sharedui.resources.settings_search_none_text
import com.emanuel5014.trainable.ui.components.BottomBarManager
import com.emanuel5014.trainable.ui.components.NavBarActionManager
import com.emanuel5014.trainable.ui.components.NavBarPage
import com.emanuel5014.trainable.ui.components.SearchField
import com.emanuel5014.trainable.ui.music.LocalMusicControls
import com.emanuel5014.trainable.ui.redesign.PageEmpty
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.pageGroup
import com.emanuel5014.trainable.ui.redesign.redesignPress
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.screens.onboarding.rememberReduceMotion
import com.emanuel5014.trainable.ui.screens.settings.GroupGap
import com.emanuel5014.trainable.ui.screens.settings.RowTextInset
import com.emanuel5014.trainable.ui.screens.settings.SettingsRow
import com.emanuel5014.trainable.ui.screens.settings.SettingsState
import com.emanuel5014.trainable.ui.screens.settings.settingsColors
import com.emanuel5014.trainable.ui.components.heart.rememberHealthAccess
import com.emanuel5014.trainable.ui.theme.GlassCanBlur
import com.emanuel5014.trainable.ui.util.PlatformBackHandler
import com.emanuel5014.trainable.ui.util.workoutLiveCardSeparateAlertSupported
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.ResourceEnvironment
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.rememberResourceEnvironment
import org.jetbrains.compose.resources.stringResource

/** A setting to be found, in the words of the language in use. */
internal class SettingItem(
    val key: SettingKey,
    val title: String,
    val description: String?,
    val icon: ImageVector?,
    val place: SettingsPlace,
    /** Where it is, from its page (left out on the home) to the row it belongs to. */
    val path: List<String>,
    val needs: Set<SettingNeed> = emptySet(),
    val drawable: DrawableResource? = null,
    val opens: SettingsPlace? = null
)

/** A setting that only one platform has, in the words of the language in use. */
class PlatformSetting(
    val key: SettingKey,
    val title: String,
    val description: String?,
    val icon: ImageVector,
    /** A row of the [SettingsIndex] it is on the same page as, and in the same group unless it has its own [group]. */
    val beside: SettingKey,
    val group: String? = null,
    val needs: Set<SettingNeed> = emptySet()
)

/** What the platform tells the search: the language, what this phone can do, and the rows that only it has. */
class SettingsSearchSource(
    /** The two-letter code of the app's language. */
    val language: String,
    val has: Set<SettingNeed> = emptySet(),
    val settings: List<PlatformSetting> = emptyList()
)

/** The search of the Settings home: open or not, and what is typed. It is still there when a found page is left. */
@Stable
class SettingsSearchState internal constructor(open: Boolean, query: String, pageHeight: Int, fieldHeight: Int, internal var cameFrom: Int) {
    var open by mutableStateOf(open)
        private set
    var query by mutableStateOf(query)

    /** In px, kept too: the page comes back as tall as it was, or its scroll would be lost at the first frame. */
    internal var pageHeight by mutableIntStateOf(pageHeight)
    internal var fieldHeight by mutableIntStateOf(fieldHeight)
    internal var fieldTop = 0f
    internal var focused = false

    fun open() {
        open = true
    }

    fun close() {
        open = false
        query = ""
    }

    internal companion object {
        val Saver = listSaver<SettingsSearchState, Any>(
            save = { listOf(it.open, it.query, it.pageHeight, it.fieldHeight, it.cameFrom) },
            restore = { SettingsSearchState(it[0] as Boolean, it[1] as String, it[2] as Int, it[3] as Int, it[4] as Int) }
        )
    }
}

@Composable
fun rememberSettingsSearchState(): SettingsSearchState =
    rememberSaveable(saver = SettingsSearchState.Saver) { SettingsSearchState(open = false, query = "", pageHeight = 0, fieldHeight = 0, cameFrom = NOWHERE) }

private const val NOWHERE = -1

/** How far past the field the page goes for it to be stopped under the bar, on its own ground: see `staysUnderBar`. */
private val Pinned = 12.dp

/** How open the search is: from 0, the page, to 1, the results. */
@Composable
internal fun settingsSearchProgress(search: SettingsSearchState): State<Float> {
    val still = rememberReduceMotion()
    return animateFloatAsState(
        if (search.open) 1f else 0f,
        if (still) snap() else if (search.open) tween(RedesignMotion.OPEN, easing = RedesignMotion.Open) else tween(RedesignMotion.CLOSE, easing = RedesignMotion.Fade),
        label = "settings search"
    )
}

/**
 * What the search does to the rest of the app while it is open: no bars over the keyboard, no swipe to the next section
 * while typing, back closes it. The page goes just as far up as the field needs and comes back where it was.
 */
@Composable
internal fun SettingsSearchEffects(search: SettingsSearchState, progress: State<Float>, scroll: ScrollState, frame: SettingsFrame) {
    val focus = LocalFocusManager.current
    val pinned = with(LocalDensity.current) { Pinned.toPx() }
    if (search.open) {
        DisposableEffect(Unit) {
            BottomBarManager.isVisibleOverride = false
            BottomBarManager.swipeLocked = true
            onDispose {
                BottomBarManager.isVisibleOverride = true
                BottomBarManager.swipeLocked = false
            }
        }
        // Something else (a widget, a notification) has taken the app to another section
        val section = NavBarActionManager.section
        LaunchedEffect(section) {
            if (section != null && section != NavBarPage.Settings) {
                focus.clearFocus()
                search.close()
            }
        }
    }
    PlatformBackHandler(search.open) {
        focus.clearFocus()
        search.close()
    }
    val still = rememberReduceMotion()
    LaunchedEffect(search.open) {
        suspend fun goTo(value: Int) = if (still) scroll.scrollTo(value) else scroll.animateScrollTo(value, tween(RedesignMotion.OPEN, easing = RedesignMotion.Smooth))
        if (search.open) {
            // Back from a page it opened, the search remembers where the home was before it
            if (search.cameFrom == NOWHERE) search.cameFrom = scroll.value
            val limit = (search.fieldTop + pinned).toInt()
            if (scroll.value > limit) goTo(limit)
        } else if (search.cameFrom != NOWHERE) {
            val before = search.cameFrom
            search.cameFrom = NOWHERE
            // The page first has to be as long as it was
            withFrameNanos { }
            // A setting of the home takes the page to itself
            if (SettingsTarget.wanted == null && scroll.value != before) goTo(before)
        }
    }
    val away by remember(progress) { derivedStateOf { progress.value > 0f } }
    // Read here, not in the effect, or its end would go unnoticed
    val moving = away
    SideEffect { frame.moving = moving }
}

/** The search of the Settings, where it is on the page: a tap opens it in place, its magnifier turns into the way back. */
@Composable
internal fun SettingsSearchField(search: SettingsSearchState, progress: State<Float>, modifier: Modifier = Modifier) {
    val colors = rememberRedesignColors()
    val focus = LocalFocusManager.current
    SearchField(
        query = search.query, onQueryChange = { search.query = it }, placeholder = stringResource(Res.string.settings_search),
        // Before what holds it still under the bar: where it is on the page, not where it is drawn
        modifier = Modifier
            .onSizeChanged { search.fieldHeight = it.height }
            .onPlaced { search.fieldTop = it.positionInParent().y }
            .then(modifier)
            .onFocusChanged {
                search.focused = it.isFocused
                if (it.isFocused) search.open()
            },
        onPage = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
        leading = {
            Box(
                Modifier.size(Redesign.TopControl).then(
                    if (!search.open) Modifier else Modifier.clip(CircleShape).redesignPress(role = Role.Button) {
                        focus.clearFocus()
                        search.close()
                    }
                ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.Search, contentDescription = null, tint = colors.onVariant,
                    modifier = Modifier.size(20.dp).graphicsLayer {
                        alpha = 1f - progress.value
                        rotationZ = 90f * progress.value
                    }
                )
                if (search.open) Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(Res.string.back), tint = colors.on,
                    modifier = Modifier.size(20.dp).graphicsLayer {
                        alpha = progress.value
                        rotationZ = -90f * (1f - progress.value)
                    }
                )
            }
        }
    )
}

/**
 * Under the search field: the groups of the page ([groups]), and over them, while the search is open, what it found
 * ([results]), as tall as the rest of the screen. The groups stay as they are, only out of sight, so closing is instant.
 */
@Composable
internal fun SettingsSearchBody(
    search: SettingsSearchState,
    progress: State<Float>,
    /** The bar the field stops under. */
    bar: Dp,
    results: @Composable () -> Unit,
    groups: @Composable () -> Unit
) {
    val there by remember(search, progress) { derivedStateOf { search.open || progress.value > 0f } }
    val alone by remember(search, progress) { derivedStateOf { search.open && progress.value == 1f } }
    Layout(contents = listOf(groups, { if (there) results() })) { (page, found), constraints ->
        val below = page.map { it.measure(constraints.copy(minHeight = 0)) }
        val room = (search.pageHeight - bar.roundToPx() - search.fieldHeight).coerceAtLeast(0)
        val over = found.map { it.measure(Constraints.fixed(constraints.maxWidth, room)) }
        // As long as the groups can be seen the page is as long as they are, or it would jump
        val height = if (alone) room else maxOf(below.sumOf { it.height }, room)
        layout(constraints.maxWidth, height) {
            if (!there) below.forEach { it.place(0, 0) }
            else if (!alone) below.forEach {
                it.placeWithLayer(0, 0) {
                    alpha = 1f - progress.value
                    translationY = 24.dp.toPx() * progress.value
                }
            }
            over.forEach { it.place(0, 0) }
        }
    }
}

/** What the search found, or the pages of the Settings while nothing is typed. */
@Composable
internal fun SettingsSearchResults(
    search: SettingsSearchState,
    progress: State<Float>,
    state: SettingsState,
    source: SettingsSearchSource,
    scroll: ScrollState,
    frame: SettingsFrame,
    /** Goes to one of the pages. */
    onOpen: (SettingsPlace) -> Unit
) {
    val environment = rememberResourceEnvironment()
    // The source is made anew with the page; what it says changes with the language only
    val index by produceState(LoadedIndex.of(source.language), environment, source.language) {
        value = LoadedIndex.of(source.language) ?: loadIndex(environment, source).also { LoadedIndex.keep(source.language, it) }
    }
    val met = metNeeds(state, source.has)
    // While it closes the list stays as it was
    val shown = remember { mutableStateOf(search.query) }
    SideEffect { if (search.open) shown.value = search.query }
    val query = if (search.open) search.query else shown.value

    // The rows of the home say themselves that they are there, a moment after the page is
    val home = frame.rows.orEmpty()
    fun isThere(item: SettingItem) = if (item.place == SettingsPlace.Home) item.key in home else met.containsAll(item.needs)
    val pages = settingsPages()
    val typed = query.isNotBlank()
    val found = remember(index, query) { index?.find(query) }.takeIf { home.isNotEmpty() }
    val rows = if (!typed) pages.map { SearchHit(it, 0, emptyList()) } else found.orEmpty().filter { isThere(it.item) }

    val still = rememberReduceMotion()
    // The rows come in one after the other the first time; coming back from a page they are just there
    val entrance = remember { Animatable(if (still || Snapshot.withoutReadObservation { progress.value } == 1f) 1f else 0f) }
    LaunchedEffect(Unit) { if (entrance.value < 1f) entrance.animateTo(1f, tween(STAGGER_TIME, easing = LinearEasing)) }

    val focus = LocalFocusManager.current
    val density = LocalDensity.current
    val list = rememberLazyListState()
    StartsOverWith(query, list)
    val colors = rememberRedesignColors()
    val body = colors.cardHigh
    LazyColumn(
        state = list,
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = progress.value }
            .nestedScroll(remember(search, scroll, focus, density) { FieldFirst(search, scroll, focus, with(density) { Pinned.toPx() }) })
            .imePadding(),
        contentPadding = PaddingValues(top = GroupGap, bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 24.dp)
    ) {
        if (typed && found != null && rows.isEmpty()) item(key = "none") {
            PageEmpty(
                Icons.Rounded.Search, stringResource(Res.string.settings_search_none), stringResource(Res.string.settings_search_none_text, query.trim()),
                settingsColors(), Modifier.padding(top = 32.dp).semantics { liveRegion = LiveRegionMode.Polite }
            )
        }
        pageGroup(rows.withIndex().toList(), key = { it.value.item.key.name }, colors = colors, inset = RowTextInset, body = body, moves = !still) { (at, hit) ->
            val item = hit.item
            SettingsRow(
                title = item.title,
                modifier = Modifier.graphicsLayer {
                    val time = entrance.value * STAGGER_TIME - minOf(at, STAGGER_ROWS) * STAGGER
                    val part = RedesignMotion.Enter.transform((time / RedesignMotion.OPEN).coerceIn(0f, 1f))
                    alpha = part
                    translationY = 12.dp.toPx() * (1f - part)
                },
                painter = item.drawable?.let { painterResource(it) } ?: item.icon?.let { rememberVectorPainter(it) },
                description = if (item.opens != null) item.description else item.path.joinToString(" › "),
                marks = hit.marks,
                onClick = {
                    focus.clearFocus()
                    val page = item.opens ?: item.place
                    if (item.opens == null) SettingsTarget.show(item.key)
                    if (page == SettingsPlace.Home) search.close() else onOpen(page)
                }
            )
        }
    }
}

private const val STAGGER = 30
private const val STAGGER_ROWS = 8
private const val STAGGER_TIME = RedesignMotion.OPEN + STAGGER_ROWS * STAGGER

/** A new search is read from its first result, not from the row that was on top before. */
@Composable
private fun StartsOverWith(query: String, list: LazyListState) {
    val last = remember { arrayOf(query) }
    // Before the list is measured with its new rows
    SideEffect {
        if (last[0] != query) {
            last[0] = query
            list.requestScrollToItem(0)
        }
    }
}

/** Going down the results first takes the head of the page away, up to the field; the keyboard leaves room to them too. */
private class FieldFirst(
    private val search: SettingsSearchState,
    private val scroll: ScrollState,
    private val focus: FocusManager,
    private val gap: Float
) : NestedScrollConnection {
    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (source == NestedScrollSource.UserInput && search.focused) focus.clearFocus()
        val left = search.fieldTop + gap - scroll.value
        if (available.y >= 0f || left <= 0f) return Offset.Zero
        return Offset(0f, -scroll.dispatchRawDelta(minOf(-available.y, left)))
    }
}

/** The pages in the order of the home, read straight from the resources: they are what the search opens with. */
@Composable
private fun settingsPages(): List<SettingItem> = SettingsIndex.entries.filter { it.opens != null }.map {
    SettingItem(it.key, stringResource(it.title), it.description?.let { text -> stringResource(text) }, it.icon, it.place, emptyList(), opens = it.opens)
}

/** The index is made once for a language, the first time the search is opened. */
private object LoadedIndex {
    private var language: String? = null
    private var index: SearchIndex<SettingItem>? = null

    fun of(language: String) = index.takeIf { this.language == language }

    fun keep(language: String, index: SearchIndex<SettingItem>) {
        this.language = language
        this.index = index
    }
}

private suspend fun loadIndex(environment: ResourceEnvironment, source: SettingsSearchSource) = withContext(Dispatchers.Default) {
    suspend fun pathOf(entry: SettingEntry, group: String?): List<String> {
        val page = entry.place.takeIf { it != SettingsPlace.Home }?.title
        return if (group != null) listOfNotNull(page).map { getString(environment, it) } + group
        else listOfNotNull(page, entry.group, entry.under).map { getString(environment, it) }
    }
    val shared = SettingsIndex.entries.map { entry ->
        SettingItem(
            key = entry.key, title = getString(environment, entry.title), description = entry.description?.let { getString(environment, it) },
            icon = entry.icon, place = entry.place, path = pathOf(entry, null), needs = entry.needs, drawable = entry.drawable, opens = entry.opens
        )
    }
    val platform = source.settings.mapNotNull { setting ->
        SettingsIndex.entry(setting.beside)?.let { near ->
            SettingItem(setting.key, setting.title, setting.description, setting.icon, near.place, pathOf(near, setting.group), setting.needs)
        }
    }
    SearchIndex((shared + platform).map { it to SearchText(it.title, searchWords(it.key, source.language), it.description) })
}

/** What is on right now, of what the rows outside the home depend on. */
@Composable
private fun metNeeds(state: SettingsState, platform: Set<SettingNeed>): Set<SettingNeed> {
    val plates by state.plateCalculatorEnabled.collectAsState()
    val music by state.musicControls.collectAsState()
    val timedStop by state.autoStopTimeWeightAtTarget.collectAsState()
    val advanced by state.advancedProgrammingEnabled.collectAsState()
    val journal by state.journalEnabled.collectAsState()
    val heartRate by state.heartRateEnabled.collectAsState()
    val media by state.exerciseMediaEnabled.collectAsState()
    val editablePresets by state.editablePresetExercises.collectAsState()
    val aiScan by state.aiScanEnabled.collectAsState()
    val aiOnPhone by state.aiRunsOnPhone.collectAsState()
    val stored by state.themeSettings.collectAsState()
    val workoutGlow by state.workoutGlow.collectAsState()
    val glass by state.glassSettings.collectAsState()
    val timers by state.timerNotificationsEnabled.collectAsState()
    val liveCard by state.workoutLiveCard.collectAsState()
    val membership by state.gymMembershipExpiryNotificationsEnabled.collectAsState()
    val systemColors = SettingNeed.SystemColors in platform
    val theme = remember(stored, systemColors) { stored?.migrated(systemColors, emptyList()) }
    val checks = listOf(
        SettingNeed.Music to (LocalMusicControls.current != null),
        SettingNeed.Spotify to (music && LocalMusicControls.current?.spotify != null),
        SettingNeed.Plates to plates,
        SettingNeed.TimedStop to timedStop,
        SettingNeed.Advanced to advanced,
        SettingNeed.Journal to journal,
        SettingNeed.HealthStore to rememberHealthAccess().available,
        SettingNeed.HeartRate to heartRate,
        SettingNeed.ExerciseMedia to media,
        SettingNeed.EditablePresets to editablePresets,
        SettingNeed.AiScan to aiScan,
        SettingNeed.LocalModel to (SettingNeed.LocalModel in platform && aiOnPhone),
        SettingNeed.Material to (theme?.appStyle == AppStyle.Material),
        SettingNeed.Contrast to (theme?.takesContrast(systemColors) == true),
        SettingNeed.CustomColor to (theme?.source == ThemeSource.Custom),
        SettingNeed.SavedThemes to (theme != null && if (theme.appStyle == AppStyle.Material) theme.source == ThemeSource.Custom
            else theme.ritmoPalette == RitmoPalette.Custom || theme.ritmoSaved.isNotEmpty()),
        SettingNeed.WorkoutGlow to workoutGlow,
        SettingNeed.Glass to glass.enabled,
        // The frost already blurs what is behind the windows
        SettingNeed.GlassOverlays to !(glass.frost && GlassCanBlur),
        SettingNeed.Timers to timers,
        SettingNeed.LiveCard to liveCard,
        SettingNeed.LiveCardAlert to workoutLiveCardSeparateAlertSupported,
        SettingNeed.Membership to membership,
        SettingNeed.CustomVibration to (SettingNeed.CustomVibration in platform),
        SettingNeed.KeepAwake to (SettingNeed.KeepAwake in platform)
    )
    return checks.mapNotNullTo(mutableSetOf()) { (need, met) -> need.takeIf { met } }
}
