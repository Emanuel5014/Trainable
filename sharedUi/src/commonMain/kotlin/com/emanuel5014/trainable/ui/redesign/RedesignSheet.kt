package com.emanuel5014.trainable.ui.redesign

import com.kyant.shapes.RoundedRectangle
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.fillMaxSize
import com.emanuel5014.trainable.ui.components.floatingButtonBottom
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.RoundedPolygon
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.close
import com.emanuel5014.trainable.ui.glass.LocalPlatformGlass
import com.emanuel5014.trainable.ui.util.uppercaseUi
import com.kyant.shapes.UnevenRoundedRectangle
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/** The body of what opens over a page (sheets, the routine's preview). */
val RedesignColors.sheet: Color
    get() = when {
        material -> cardHigh
        dark -> Color(0xFF121214)
        else -> Color(0xFFFCFCFE)
    }

/** The hairline around [sheet], which keeps it apart from a page of nearly the same colour. */
val RedesignColors.sheetRim: Color
    get() = if (material) Color.Transparent else if (dark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.08f)

/** From the edge of the screen to the content of a sheet. */
private val SheetMargin = 20.dp

/** The frost is all there a little before the sheet is, and stays while its content grows or shrinks. */
private const val RISEN_EARLY = 1.4f
private val SheetRadius = 44.dp

/** Height of the buttons that float over the end of a sheet, and of the fade the content goes under. */
private val FooterHeight = 56.dp
private val FooterGap = 18.dp
private val FooterFade = 54.dp
private val HeaderFade = 12.dp

/**
 * The redesign's sheet: it fills the width and the bottom of the screen, round only at the top, with the handle, [title] and the
 * button that closes it. The content scrolls under them.
 */
@Composable
fun RedesignSheet(title: String, colors: RedesignColors, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) =
    RedesignSheet(
        colors = colors,
        onDismiss = onDismiss,
        header = { SheetTitle(title, colors) },
        content = { content() }
    )

/** The name of a sheet under the line that says what it does ("NEW ROUTINE"), in its header. */
@Composable
fun SheetTitle(eyebrow: String, title: String, colors: RedesignColors, modifier: Modifier = Modifier) = Column(modifier) {
    PageEyebrow(eyebrow, colors)
    SheetTitle(title, colors)
}

/** The name of a sheet, in its header. */
@Composable
fun SheetTitle(title: String, colors: RedesignColors, modifier: Modifier = Modifier) = Text(
    text = title,
    fontSize = 22.sp,
    lineHeight = 28.sp,
    fontWeight = FontWeight.Medium,
    color = colors.on,
    modifier = modifier.semantics { heading() }
)

/**
 * The same sheet with a [header] of its own beside the close button and, when given, a [footer] of 56 dp buttons that
 * floats over the end of the content, which fades under it. Both the content and the footer get `close`, which slides
 * the sheet away first.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun RedesignSheet(
    colors: RedesignColors,
    onDismiss: () -> Unit,
    header: @Composable RowScope.(close: () -> Unit) -> Unit,
    footer: (@Composable RowScope.(close: () -> Unit) -> Unit)? = null,
    spacing: Dp = 12.dp,
    /** False for a content that is a list of its own: it then keeps its own margins too. */
    scrolls: Boolean = true,
    /** The button it grows out of; without one it comes up from the bottom. */
    origin: SheetOrigin? = null,
    content: @Composable ColumnScope.(close: () -> Unit) -> Unit
) {
    val theme = MaterialTheme.motionScheme
    val motion = remember(origin) { SheetMotionScheme(inPlace = origin != null) }
    MaterialTheme(motionScheme = motion) {
        SheetWindow(colors, onDismiss, header, footer, spacing, scrolls, origin, theme, content)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SheetWindow(
    colors: RedesignColors,
    onDismiss: () -> Unit,
    header: @Composable RowScope.(close: () -> Unit) -> Unit,
    footer: (@Composable RowScope.(close: () -> Unit) -> Unit)?,
    spacing: Dp,
    scrolls: Boolean,
    origin: SheetOrigin?,
    /** The app's own motion, for what is inside. */
    theme: MotionScheme,
    content: @Composable ColumnScope.(close: () -> Unit) -> Unit
) {
    val scope = rememberCoroutineScope()
    val dismiss by rememberUpdatedState(onDismiss)
    var leaving by remember { mutableStateOf(false) }
    val handle = remember { arrayOfNulls<SheetState>(1) }
    val rest = remember { floatArrayOf(Float.NaN) }
    // Back into the button, unless a finger is already taking the sheet down
    fun shrink(): Boolean {
        if (origin == null || rest[0].isNaN()) return false
        val at = handle[0]?.let { runCatching { it.requireOffset() }.getOrNull() } ?: return false
        if (at > rest[0] + 1f) {
            scope.launch { origin.slidesAway() }
            return false
        }
        if (!leaving) {
            leaving = true
            scope.launch { origin.close(); dismiss() }
        }
        return true
    }
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true, confirmValueChange = { it != SheetValue.Hidden || !shrink() })
    handle[0] = state
    if (origin != null) LaunchedEffect(origin) {
        snapshotFlow { state.currentValue == SheetValue.Expanded && !state.isAnimationRunning }.first { it }
        rest[0] = state.requireOffset()
        origin.open()
    }
    val close: () -> Unit = { if (!shrink()) scope.launch { state.hide() }.invokeOnCompletion { if (!state.isVisible) dismiss() } }
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val shape = UnevenRoundedRectangle(topStart = SheetRadius, topEnd = SheetRadius)
    val rim = with(LocalDensity.current) {
        Brush.verticalGradient(listOf(colors.sheetRim, colors.sheetRim.copy(alpha = 0f)), startY = 0f, endY = SheetRadius.toPx())
    }
    // On its own side of the fold. It lies in the middle of what is left: to what grows out of a button, in the middle of a wider window
    val apart = offTheFold()
    val screen = LocalWindowInfo.current.containerSize
    val aside = apart?.calculateLeftPadding(LayoutDirection.Ltr) ?: 0.dp
    val window = IntSize(screen.width + with(LocalDensity.current) { aside.roundToPx() }, screen.height)
    val top = maxOf(topInset, apart?.calculateTopPadding() ?: 0.dp) + 8.dp
    val sides = sheetSides()
    val outline = remember(origin, window) { origin?.shape(shape, SheetRadius, window) ?: shape }
    // The page darkens as the sheet grows, not before
    val veil = origin?.presence ?: 1f
    var tall by remember { mutableIntStateOf(0) }
    val over = with(LocalDensity.current) { top.roundToPx() }
    // How far up the sheet is: the page under it clears as the sheet goes down
    fun risen(): Float {
        val at = runCatching { state.requireOffset() }.getOrNull() ?: return 0f
        return if (tall == 0) 0f else (RISEN_EARLY * (window.height - at) / (tall + over)).coerceIn(0f, 1f)
    }
    SideEffect { origin?.follows { (runCatching { state.requireOffset() }.getOrNull() ?: 0f) + over } }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = Modifier.absolutePadding(left = aside, top = top),
        sheetState = state,
        // The surface is the sheet's own, which stretches with its movement: nothing shows through under it
        shape = outline,
        containerColor = colors.sheetBody,
        contentColor = colors.on,
        tonalElevation = 0.dp,
        scrimColor = (if (colors.frosted) colors.veil else Color.Black.copy(alpha = if (colors.dark) 0.45f else 0.22f)).let { it.copy(alpha = it.alpha * veil) },
        dragHandle = null,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) }
    ) {
        val bottom = floatingButtonBottom()
        // The page is sharp again by the time the button is back in it
        if (leaving) LocalPlatformGlass.current.NoOverlayBlur()
        // Nor does it blur, the button with it, before the sheet starts out of it
        else if (origin?.waiting == true) LocalPlatformGlass.current.NoOverlayBlur(lingers = false)
        val frost = rememberFrostLayer { (origin?.presence ?: 1f) * risen() }
        MaterialTheme(motionScheme = theme) { RedesignText { SheetEdge { edge ->
            Column(
                edge
                    .fillMaxWidth()
                    .onSizeChanged { tall = it.height }
                    .then(if (frost != null) Modifier.frostedUnder(frost) else Modifier)
                    .then(
                        if (origin == null) Modifier
                        else with(origin) { Modifier.grows(if (colors.material) MaterialTheme.colorScheme.primaryContainer else colors.action, window) }
                    )
                    .border(0.5.dp, rim, if (origin?.scalesContent == true) shape else outline)
                    // A field in the sheet stays over the keyboard, with the sheet's body behind it
                    .imePadding()
            ) {
                Box(
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(top = 8.dp)
                        .size(width = 36.dp, height = 5.dp)
                        .background(colors.on.copy(alpha = 0.22f), CircleShape)
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(sides).padding(start = 28.dp, end = SheetMargin, top = 8.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) { header(close) }
                    Box(
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .size(Redesign.TopControl)
                            .redesignButton(CircleShape, colors.track, polygon = MaterialShapes.Cookie4Sided, onClick = close),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.close), tint = colors.on, modifier = Modifier.size(22.dp))
                    }
                }
                val scroll = rememberScrollState()
                if (!scrolls) Column(Modifier.weight(1f, fill = false).padding(sides)) { content(close) }
                else Box(Modifier.weight(1f, fill = false).padding(sides)) {
                    Column(
                        modifier = Modifier
                            .fadeEdges(scroll, footer = if (footer != null) bottom else null)
                            .verticalScroll(scroll)
                            .padding(horizontal = SheetMargin)
                            .padding(bottom = if (footer != null) bottom + FooterHeight + FooterGap else bottom),
                        verticalArrangement = Arrangement.spacedBy(spacing),
                        content = { content(close) }
                    )
                    if (footer != null) {
                        Row(
                            // The whole band takes the touches: a button that is off, the gap between two and the room
                            // under them would otherwise let a tap through to the faded row behind
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .pointerInput(Unit) {}
                                .padding(horizontal = SheetMargin)
                                .padding(bottom = bottom),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            content = { footer(close) }
                        )
                    }
                }
            }
        } } }
    }
}

/** The corners of a [RedesignPanel], those of the panel of a workout, and from its edge to what is in it. */
private val PanelRadius = 36.dp
private val PanelMargin = 16.dp

/**
 * What a sheet shows, always there beside a list: a card as tall as it is given, with its [header], what scrolls under it
 * and a [footer] of 56 dp buttons that floats over the end of the content. [body] is what it is made of over a drawing.
 */
@Composable
fun RedesignPanel(
    colors: RedesignColors,
    body: Color,
    modifier: Modifier = Modifier,
    header: @Composable RowScope.() -> Unit,
    footer: (@Composable RowScope.() -> Unit)?,
    spacing: Dp = 12.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val glass = LocalCardGlass.current
    val shape = RoundedCornerShape(PanelRadius)
    Column(
        modifier
            .redesignSurface(RoundedRectangle(PanelRadius), if (glass != null) body else colors.sheet)
            .border(0.5.dp, colors.sheetRim, shape)
            .clip(shape)
    ) {
        // The cards in it lie on the panel, not on the page
        CompositionLocalProvider(LocalCardGlass provides null) { RedesignText {
            Row(
                Modifier.fillMaxWidth().padding(start = PanelMargin + 4.dp, end = PanelMargin, top = PanelMargin, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically, content = header
            )
            val scroll = rememberScrollState()
            Box(Modifier.weight(1f)) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .fadeEdges(scroll, footer = if (footer != null) PanelMargin else null)
                        .verticalScroll(scroll)
                        .padding(horizontal = PanelMargin)
                        .padding(bottom = if (footer != null) PanelMargin + FooterHeight + FooterGap else PanelMargin),
                    verticalArrangement = Arrangement.spacedBy(spacing),
                    content = content
                )
                if (footer != null) Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .pointerInput(Unit) {}
                        .padding(horizontal = PanelMargin)
                        .padding(bottom = PanelMargin),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    content = footer
                )
            }
        } }
    }
}

/**
 * The content is never cut: it goes out under the header once scrolled and, with floating buttons [footer] above the
 * sheet's edge, behind them, with no band under either.
 */
private fun Modifier.fadeEdges(scroll: ScrollState, footer: Dp?): Modifier = graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    .drawWithContent {
        drawContent()
        val top = minOf(HeaderFade.toPx(), scroll.value.toFloat())
        if (top > 0f) drawRect(
            Brush.verticalGradient(listOf(Color.Transparent, Color.Black), startY = 0f, endY = top),
            size = Size(size.width, top), blendMode = BlendMode.DstIn
        )
        if (footer != null) {
            val gone = size.height - (footer + FooterHeight * 0.4f).toPx()
            val from = gone - FooterFade.toPx()
            drawRect(
                Brush.verticalGradient(listOf(Color.Black, Color.Transparent), startY = from, endY = gone),
                topLeft = Offset(0f, from), size = Size(size.width, size.height - from), blendMode = BlendMode.DstIn
            )
        }
    }

/** A list of its own under floating buttons of 56 dp: it fades out behind them. [bottom] is where they start, from the end of the screen. */
fun Modifier.fadesUnderButtons(bottom: Dp): Modifier = graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen).drawWithContent {
    drawContent()
    val gone = size.height - (bottom + FooterHeight * 0.4f).toPx()
    val from = gone - FooterFade.toPx()
    drawRect(
        Brush.verticalGradient(listOf(Color.Black, Color.Transparent), startY = from, endY = gone),
        topLeft = Offset(0f, from), size = Size(size.width, size.height - from), blendMode = BlendMode.DstIn
    )
}

/** How much of an action that is off is left. Never its sheet-coloured ground: it may float over the content. */
private const val OffAlpha = 0.4f

/** A full-width action of a sheet: the theme's colour for the main one, otherwise a quiet fill. */
@Composable
fun SheetButton(
    label: String,
    colors: RedesignColors,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    main: Boolean = false,
    /** Deletes or takes something away: the main button is then red. */
    danger: Boolean = false,
    enabled: Boolean = true,
    height: Dp = if (main) FooterHeight else Redesign.TopControl,
    onClick: () -> Unit
) {
    // Off, every button is the same quiet grey: a faded accent leaves its label unreadable
    val (body, ink) = when {
        !enabled -> colors.track to colors.onVariant.copy(alpha = 0.7f)
        main && danger -> colors.danger()
        main -> colors.action to colors.onAction
        else -> colors.track to (if (danger) MaterialTheme.colorScheme.error else colors.on)
    }
    Row(
        modifier = modifier
            .height(height)
            .redesignButton(CircleShape, body.compositeOver(colors.sheet), enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(20.dp))
        Text(label, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight(650), color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** A round action beside the main one of a sheet. */
@Composable
fun SheetRoundButton(
    icon: ImageVector,
    description: String,
    colors: RedesignColors,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    busy: Boolean = false,
    danger: Boolean = false,
    size: Dp = FooterHeight,
    /** Google's shape it has in Material; a circle without one. */
    polygon: RoundedPolygon? = null,
    onClick: () -> Unit
) {
    val red = MaterialTheme.colorScheme.error
    val ink = if (danger) red else colors.on
    Box(
        modifier = modifier
            .size(size)
            .redesignButton(
                CircleShape, (if (danger) red.copy(alpha = 0.18f) else colors.track).compositeOver(colors.sheet), enabled = enabled && !busy,
                polygon = polygon, onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        if (busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = colors.accent)
        else Icon(icon, contentDescription = description, tint = ink.copy(alpha = if (enabled) 1f else OffAlpha), modifier = Modifier.size(22.dp))
    }
}

/** The line over a group of things in a sheet, with room for a note on the right. */
@Composable
fun SheetLabel(text: String, colors: RedesignColors, modifier: Modifier = Modifier, trailing: (@Composable () -> Unit)? = null) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (colors.material) text else text.uppercaseUi(),
            fontSize = if (colors.material) 13.sp else 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight(650),
            letterSpacing = if (colors.material) 0.1.sp else 0.6.sp,
            color = colors.onVariant,
            maxLines = 1,
            modifier = Modifier.weight(1f).semantics { heading() }
        )
        trailing?.invoke()
    }
}
