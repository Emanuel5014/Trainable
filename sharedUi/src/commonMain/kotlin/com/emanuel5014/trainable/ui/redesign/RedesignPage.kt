package com.emanuel5014.trainable.ui.redesign

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.ui.graphics.Shape
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.RoundedPolygon
import com.emanuel5014.trainable.data.model.GlassPart
import com.emanuel5014.trainable.data.model.ScreenBackground
import com.emanuel5014.trainable.data.model.ScreenBackgroundStyle
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.back
import com.emanuel5014.trainable.sharedui.resources.close
import com.emanuel5014.trainable.sharedui.resources.ic_app_logo
import com.emanuel5014.trainable.sharedui.resources.workouts_selected
import com.emanuel5014.trainable.ui.components.motion.RollingText
import com.emanuel5014.trainable.ui.components.withButtonHaptic
import com.emanuel5014.trainable.ui.glass.CardGlassSource
import com.emanuel5014.trainable.ui.glass.LocalPlatformGlass
import com.emanuel5014.trainable.ui.profile.ProfilePhoto
import com.emanuel5014.trainable.ui.profile.rememberProfilePhoto
import com.emanuel5014.trainable.ui.theme.LocalGlassSettings
import com.emanuel5014.trainable.ui.theme.headerGlass
import com.emanuel5014.trainable.ui.util.uppercaseUi
import kotlin.time.Clock
import kotlinx.coroutines.flow.merge
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** What a section of the app is drawn with: its colours, the drawing behind it and the copy of it its cards frost. */
@Immutable
class SectionLook(
    /** The style's own colours, for what opens over the page. */
    val solid: RedesignColors,
    /** The colours of the page itself: see-through cards when there is a drawing to frost. */
    val colors: RedesignColors,
    val background: ScreenBackground,
    val photo: ImageBitmap?,
    val cardGlass: CardGlassSource?
) {
    /** The quiet lines written straight on the page: on a drawing or a photo the usual grey would get lost. */
    val note: Color get() = if (background.style != ScreenBackgroundStyle.None) colors.on.copy(alpha = 0.85f) else colors.onVariant
}

/** The cards frost a copy of the drawing behind them only when there is one. */
@Composable
fun rememberSectionLook(background: ScreenBackground): SectionLook {
    val solid = rememberRedesignColors()
    val glass = LocalGlassSettings.current
    val drawn = LocalPlatformGlass.current.hasSurfaceGlass
    val onDrawing = background.style != ScreenBackgroundStyle.None
    val lens = if (drawn && glass.isOn(GlassPart.Cards)) CardLens(glass) else null
    val frosted = drawn && lens == null && onDrawing
    val colors = if (!onDrawing) solid else remember(solid, frosted) {
        if (frosted) solid.copy(cardMid = solid.cardVeil, cardHigh = solid.cardVeil, tile = solid.tile.copy(alpha = 0.86f), drawn = true) else solid.copy(drawn = true)
    }
    // The photo is read only while it is in use
    val photo = rememberProfilePhoto(ProfilePhoto.Background, if (background.style == ScreenBackgroundStyle.Photo) background.photo else 0L)
    val cardGlass = remember(solid, background, photo, lens, frosted) {
        if (lens != null || frosted) StillCards(behindCards(background, solid, photo), lens) else null
    }
    return remember(solid, colors, background, photo, cardGlass) { SectionLook(solid, colors, background, photo, cardGlass) }
}

/**
 * What the head of a page does as it scrolls, point by point with the finger: the veil comes first, then what is on the
 * right shrinks ([collapse]), while the big title goes up with the page and melts into the small one of the bar.
 */
class TopBarProgress(private val scrolledDp: () -> Float) {
    private fun step(from: Float, length: Float) = ((scrolledDp() - from) / length).coerceIn(0f, 1f)
    val veil: Float get() = step(0f, 16f)
    val collapse: Float get() = step(8f, 24f)
    val smallTitle: Float get() = step(0.15f * TITLE, 0.45f * TITLE).let { it * it * (3f - 2f * it) }
    val bigTitle: Float get() = 1f - smallTitle

    /** The line over the title does not go up: it fades where it is. */
    val eyebrow: Float get() = 1f - step(0f, 28f)
    val scrolled: Float get() = scrolledDp()

    private companion object {
        /** The scroll that takes the big title under the bar. */
        const val TITLE = 64f
    }
}

/** Holds the line over a title in its place while the page goes up under it, until it has faded. */
private fun Modifier.staysWhileFading(bar: TopBarProgress?): Modifier = if (bar == null) this else graphicsLayer {
    alpha = bar.eyebrow
    translationY = bar.scrolled.coerceIn(0f, 28f) * density
}

/** Between the big title and the grey one of the next section. */
private val TitleGap = 24.dp

/** The next section's title: there, but not yet. */
internal val RedesignColors.peek: Color
    get() = when {
        material -> lerp(page, onVariant, 0.4f)
        dark -> Color(0xFF3A3A3E)
        else -> Color(0xFFC7C7CC)
    }

/**
 * The top bar of a section, over the page: the logo on the left, the small title that appears as the big one scrolls
 * away, and what the section does on the right.
 */
@Composable
fun SectionTopBar(
    title: String,
    titleAlpha: () -> Float,
    colors: RedesignColors,
    modifier: Modifier = Modifier,
    logoModifier: Modifier = Modifier,
    onLogoTripleClick: (() -> Unit)? = null,
    actions: @Composable BoxScope.() -> Unit
) {
    Box(modifier.fillMaxWidth().height(Redesign.TopBarHeight).padding(horizontal = Redesign.Margin)) {
        GradientLogo(
            colors = colors, onTripleClick = onLogoTripleClick, modifier = Modifier.align(Alignment.CenterStart).pivotLogo().then(logoModifier)
        )
        Text(
            text = title,
            fontSize = 19.sp,
            lineHeight = 24.sp,
            fontWeight = FontWeight.Medium,
            color = colors.on,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.align(Alignment.Center).pivotStill().graphicsLayer { alpha = titleAlpha() }
        )
        actions()
    }
}

/**
 * The top bar of a page that is not a section, or of a section while things are selected: [onBack] on the left, the
 * small title that appears as the big one scrolls away, and what the page does on the right.
 */
@Composable
fun PageTopBar(
    title: String,
    titleAlpha: () -> Float,
    colors: RedesignColors,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    /** The way back leaves something that was started on the page (picking two checks). */
    cancels: Boolean = false,
    actions: @Composable () -> Unit = {}
) {
    Row(
        modifier = modifier.fillMaxWidth().height(Redesign.TopBarHeight).padding(horizontal = Redesign.Margin),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) TopCircleButton(
            if (cancels) Icons.Rounded.Close else Icons.AutoMirrored.Rounded.ArrowBack, stringResource(if (cancels) Res.string.close else Res.string.back),
            colors, onClick = onBack
        )
        Text(
            text = title, fontSize = 19.sp, lineHeight = 24.sp, fontWeight = FontWeight.Medium, color = colors.on,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).graphicsLayer { alpha = titleAlpha() }
        )
        actions()
    }
}

/** What the top bar becomes while cards are selected: how many, what can be done with them, and the way out. */
@Composable
fun SelectionTopBar(
    count: Int,
    colors: RedesignColors,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit
) {
    Box(modifier.fillMaxWidth().height(Redesign.TopBarHeight).padding(horizontal = Redesign.Margin)) {
        Text(
            text = pluralStringResource(Res.plurals.workouts_selected, count, count),
            fontSize = 22.sp,
            fontWeight = FontWeight.ExtraBold,
            color = colors.on,
            maxLines = 1,
            modifier = Modifier.align(Alignment.CenterStart)
        )
        Row(Modifier.align(Alignment.CenterEnd), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            actions()
            TopCircleButton(Icons.Rounded.Close, stringResource(Res.string.close), colors, onClick = onClear)
        }
    }
}

/**
 * The page comes back under the bar as the content scrolls beneath it: solid down to the bar's bottom edge, so the
 * small title never sits on a card's text, then a short fade. [top] is the status bar.
 */
@Composable
fun TopBarVeil(top: Dp, alpha: () -> Float, colors: RedesignColors, fade: Dp = 28.dp) {
    val barBottom = top + Redesign.TopBarHeight + 8.dp
    val veil = barBottom + fade
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(veil)
            .pivotStill(PivotMath.LEAVE)
            .graphicsLayer { this.alpha = alpha() }
            .background(Brush.verticalGradient(0f to colors.page, barBottom / veil to colors.page, 1f to Color.Transparent))
    )
}

/**
 * The head of a section: a line over the big title, and beside it the name of the next section in grey, cut by the
 * edge of the screen: a tap goes there, unless scrolling has already taken it away ([bar]).
 */
@Composable
fun SectionHeader(
    eyebrow: String,
    title: String,
    next: String,
    onNext: () -> Unit,
    colors: RedesignColors,
    bar: TopBarProgress,
    modifier: Modifier = Modifier
) {
    val page = LocalPivotPage.current
    Column(modifier) {
        PageEyebrow(eyebrow, colors, Modifier.staysWhileFading(bar).pivotItem(still = true), color = colors.onPage)
        Row(
            // As wide as it needs: the next title runs past the margin and off the screen. The layers come after, as wide as
            // the titles: one that fades is cut at its bounds, and would show "Schec" until it is opaque
            modifier = Modifier
                .layout { measurable, constraints ->
                    val row = measurable.measure(constraints.copy(minWidth = 0, maxWidth = Constraints.Infinity))
                    layout(constraints.maxWidth, row.height) { row.placeRelative(0, 0) }
                }
                .graphicsLayer { alpha = bar.bigTitle }
                .pivotTitle(TitleGap),
            horizontalArrangement = Arrangement.spacedBy(TitleGap)
        ) {
            Text(
                text = title, fontSize = 46.sp, lineHeight = 52.sp, fontWeight = FontWeight.Medium, letterSpacing = (-1.2).sp,
                color = colors.on, maxLines = 1, softWrap = false,
                modifier = Modifier.onSizeChanged { page?.titleWidth = it.width }.semantics { heading() }
            )
            Text(
                text = next, fontSize = 46.sp, lineHeight = 52.sp, fontWeight = FontWeight.Normal, letterSpacing = (-1.2).sp,
                color = colors.peek, maxLines = 1, softWrap = false,
                modifier = Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button, onClick = { if (bar.bigTitle > 0.05f) onNext() }
                )
            )
        }
    }
}

/** The small line over a title: what it belongs to. [large] where it is also something to press. */
@Composable
fun PageEyebrow(text: String, colors: RedesignColors, modifier: Modifier = Modifier, large: Boolean = false, color: Color = colors.accent) = Text(
    text = if (colors.material) text else text.uppercaseUi(),
    fontSize = if (large) 15.sp else 12.sp,
    lineHeight = if (large) 20.sp else 16.sp,
    fontWeight = if (colors.material) FontWeight.Medium else FontWeight(650),
    letterSpacing = if (colors.material) 0.1.sp else 1.4.sp,
    color = color,
    maxLines = 1,
    overflow = TextOverflow.Ellipsis,
    modifier = modifier
)

/** An eyebrow that counts something: what changes in it rolls. */
@Composable
internal fun RollingEyebrow(text: String, colors: RedesignColors, modifier: Modifier = Modifier) = Box(modifier) {
    RollingText(
        if (colors.material) text else text.uppercaseUi(),
        style = LocalTextStyle.current.merge(
            TextStyle(
                fontSize = 12.sp, lineHeight = 16.sp, fontWeight = if (colors.material) FontWeight.Medium else FontWeight(650),
                letterSpacing = if (colors.material) 0.1.sp else 1.4.sp
            )
        ),
        color = colors.accent
    )
}

/** The head of a page that is not one of the sections: a name of any length, smaller before it needs a third line. */
@Composable
fun PageHeader(
    eyebrow: String,
    title: String,
    colors: RedesignColors,
    bar: TopBarProgress?,
    modifier: Modifier = Modifier,
    /** What the page is for, under its name. */
    subtitle: String? = null,
    /** The page is about something that is no longer there. */
    dimmed: Boolean = false
) {
    Column(modifier) {
        PageEyebrow(eyebrow, colors, Modifier.staysWhileFading(bar).pivotItem(still = true), color = colors.onPage)
        BasicText(
            text = title,
            style = LocalTextStyle.current.merge(fontWeight = FontWeight.Medium, letterSpacing = (-0.9).sp, lineHeight = 1.14.em, color = if (dimmed) colors.on.copy(alpha = 0.55f) else colors.on),
            autoSize = ShrinkToFit(24.sp, 36.sp),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 2.dp).heightIn(max = 84.dp).semantics { heading() }.graphicsLayer { alpha = bar?.bigTitle ?: 1f }.pivotItem(still = true)
        )
        if (!subtitle.isNullOrBlank()) Text(
            subtitle, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium, color = colors.on.copy(alpha = 0.7f),
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}

/** Nothing to list: why, and what to do about it. */
@Composable
fun PageEmpty(
    icon: ImageVector,
    title: String,
    text: String,
    colors: RedesignColors,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(Modifier.size(64.dp).background(colors.track, CircleShape), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = colors.on, modifier = Modifier.size(28.dp))
        }
        Text(
            title, fontSize = 19.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold, color = colors.on, textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 16.dp)
        )
        Text(
            text, fontSize = 14.sp, lineHeight = 20.sp, color = colors.onVariant, textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 6.dp)
        )
        if (action != null) Box(Modifier.padding(top = 20.dp)) { action() }
    }
}

/** The app's mark in the theme's gradient; [onTripleClick] is what three quick taps do. */
@Composable
fun GradientLogo(colors: RedesignColors, modifier: Modifier = Modifier, onTripleClick: (() -> Unit)? = null) {
    var clicks by remember { mutableIntStateOf(0) }
    var lastClick by remember { mutableLongStateOf(0L) }
    val brush = colors.gradient
    Icon(
        painter = painterResource(Res.drawable.ic_app_logo),
        contentDescription = if (onTripleClick != null) "Trainable Logo" else null,
        tint = Color.Black,
        modifier = modifier
            .size(36.dp)
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
            .drawWithContent {
                drawContent()
                drawRect(brush, blendMode = BlendMode.SrcIn)
            }
            .then(
                if (onTripleClick == null) Modifier else Modifier.clickable(remember { MutableInteractionSource() }, indication = null) {
                    val now = Clock.System.now().toEpochMilliseconds()
                    clicks = if (now - lastClick < 500L) clicks + 1 else 1
                    lastClick = now
                    if (clicks >= 3) {
                        clicks = 0
                        onTripleClick()
                    }
                }
            )
    )
}

/** The surface of a top control: the header glass when the user has it on, otherwise the card colour. */
@Composable
internal fun Modifier.topControlSurface(colors: RedesignColors): Modifier =
    if (LocalGlassSettings.current.isOn(GlassPart.HeaderButtons)) headerGlass().clip(CircleShape)
    else clip(CircleShape).background(colors.cardHigh)

/** A top control to press. The header glass already answers the finger by itself: it swells and lights up. */
@Composable
internal fun Modifier.topControl(
    body: Color,
    border: BorderStroke? = null,
    polygon: RoundedPolygon? = null,
    onClickLabel: String? = null,
    onClick: () -> Unit
): Modifier =
    if (LocalGlassSettings.current.isOn(GlassPart.HeaderButtons)) headerGlass().clip(CircleShape)
        .redesignClick(rememberRedesignPress(), role = Role.Button, onClickLabel = onClickLabel, onClick = withButtonHaptic(onClick))
    else redesignButton(CircleShape, body, border = border, polygon = polygon, onClickLabel = onClickLabel, onClick = onClick)

/**
 * The surface of a control in the colour of the theme ([themedControl]): over a background drawing the tint lies on the
 * frost of the cards, and with the header glass on it colours the glass.
 */
@Composable
internal fun Modifier.themedSurface(colors: RedesignColors, shape: Shape = CircleShape, line: Color = colors.themedControl().line): Modifier {
    val control = colors.themedControl()
    val settings = LocalGlassSettings.current
    val surface = when {
        settings.isOn(GlassPart.HeaderButtons) -> headerGlass().clip(shape).background(control.body)
        // The cards' frost, not their glass: that one has a switch of its own
        LocalCardGlass.current != null && !settings.isOn(GlassPart.Cards) -> redesignSurface(shape, control.body.compositeOver(colors.cardVeil)).clip(shape)
        else -> clip(shape).background(control.body)
    }
    return surface.border(1.dp, line, shape)
}

/** A round control in the colour of the theme, over the page of a workout. In Material it takes Google's shape. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ThemedCircleButton(
    icon: ImageVector,
    description: String,
    colors: RedesignColors,
    modifier: Modifier = Modifier,
    tint: Color = colors.themedControl().ink,
    /** When it opens into a window of its own. */
    origin: PillOrigin? = null,
    onClick: () -> Unit
) {
    val press = rememberRedesignPress()
    val glass = LocalGlassSettings.current.isOn(GlassPart.HeaderButtons)
    Box(
        modifier = modifier.size(Redesign.TopControl).then(
            if (colors.material && !glass) Modifier.redesignButton(CircleShape, colors.themedControl().body, polygon = MaterialShapes.Cookie4Sided, onClick = onClick)
            else Modifier.pressShrink(press).themedSurface(colors).redesignClick(press, role = Role.Button, onClick = withButtonHaptic(onClick))
        ),
        contentAlignment = Alignment.Center
    ) { Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.actionOrigin(origin).size(TopActionIcon)) }
}

/** The window takes the place of the whole button, and only the icon leaves the page. */
@Composable
private fun Modifier.actionOrigin(origin: PillOrigin?): Modifier = if (origin == null) this else fillMaxSize().pillOrigin(origin).wrapContentSize()

/** A round control of the top bar; [badge], when above zero, sits on its corner. */
@Composable
fun TopCircleButton(
    icon: ImageVector,
    description: String?,
    colors: RedesignColors,
    modifier: Modifier = Modifier,
    tint: Color = colors.on,
    badge: Int = 0,
    /** The control of a section, which changes shape in place as the sections change. */
    section: Boolean = false,
    /** Google's shape it has in Material; a circle without one. */
    polygon: RoundedPolygon? = null,
    onClick: () -> Unit
) {
    Box(modifier) {
        Box(
            modifier = Modifier
                .then(if (section) Modifier.pivotAction(Redesign.TopControl).height(Redesign.TopControl) else Modifier.size(Redesign.TopControl))
                .topControl(colors.cardHigh, polygon = polygon, onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.then(if (section) Modifier.pivotActionContent() else Modifier).size(22.dp))
        }
        if (badge > 0) CountBadge(badge, colors, Modifier.align(Alignment.TopEnd))
    }
}

internal val TopActionIcon = 22.dp

/** One of the actions of [TopActions]; [origin] when it opens into a window of its own. */
class TopAction(val icon: ImageVector, val description: String?, val tint: Color? = null, val origin: PillOrigin? = null, val onClick: () -> Unit)

/** The actions at the right of a top bar in one capsule, a line between two of them. [themed]: in the colour of the theme, as in a workout. */
@Composable
fun TopActions(actions: List<TopAction>, colors: RedesignColors, modifier: Modifier = Modifier, themed: Boolean = false) {
    val ink = if (themed) colors.themedControl().ink else colors.on
    Row(modifier.height(Redesign.TopControl).then(if (themed) Modifier.themedSurface(colors) else Modifier.topControlSurface(colors)), verticalAlignment = Alignment.CenterVertically) {
        actions.forEachIndexed { index, action ->
            if (index > 0) Box(Modifier.size(width = 1.dp, height = 20.dp).background(if (themed) ink.copy(alpha = 0.35f) else colors.separator))
            Box(
                // The round ends of the capsule take a little of the first and last one
                modifier = Modifier
                    .width(if (index == 0 || index == actions.lastIndex) 46.dp else 42.dp)
                    .fillMaxHeight()
                    .redesignPress(role = Role.Button, onClick = withButtonHaptic(action.onClick)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    action.icon, contentDescription = action.description, tint = action.tint ?: ink,
                    modifier = Modifier.actionOrigin(action.origin).size(TopActionIcon)
                )
            }
        }
    }
}

@Composable
private fun CountBadge(count: Int, colors: RedesignColors, modifier: Modifier) {
    Box(
        modifier
            .layout { measurable, constraints ->
                val badge = measurable.measure(constraints)
                // Half out of the button's corner, without taking room from it
                layout(badge.width, badge.height) { badge.place(4.dp.roundToPx(), -4.dp.roundToPx()) }
            }
            .size(20.dp)
            .background(colors.action, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text("$count", fontSize = 12.sp, lineHeight = 14.sp, fontWeight = FontWeight.Bold, color = colors.onAction, maxLines = 1)
    }
}
