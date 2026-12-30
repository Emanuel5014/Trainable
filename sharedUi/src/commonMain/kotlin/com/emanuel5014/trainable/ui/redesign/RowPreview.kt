package com.emanuel5014.trainable.ui.redesign

import kotlinx.coroutines.flow.first
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.composed
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.home_preview
import com.emanuel5014.trainable.ui.components.BottomBarManager
import com.emanuel5014.trainable.ui.guide.guideCover
import com.emanuel5014.trainable.ui.util.PlatformBackHandler
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

private val WindowRadius = 32.dp
private val WindowTop = 132.dp

/** How far the window's start reaches around the row it grows from. */
private val GhostPadding = 12.dp

/** How far the finger slides before it picks something. */
private val PreviewSlop = 16.dp
private val OpenEasing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)
private val CloseEasing = CubicBezierEasing(0.4f, 0f, 1f, 1f)

/**
 * The finger that holds a row down, followed from the page ([previewFinger]) to the window the row has become: let go,
 * the window is a row again; slid onto something to do it lights up, and letting go there does it.
 */
@Stable
class PreviewFinger {
    internal var down by mutableStateOf(false)

    /** True while the finger that opened the window is still the same one. */
    internal var holding by mutableStateOf(false)
    internal var over by mutableStateOf<Any?>(null)

    /** Where the finger was when the window opened: what comes up under a finger that stays there is not chosen. */
    private var start: Offset? = null
    private var slid = false

    internal fun hold() {
        start = null
        slid = false
        over = null
        holding = true
    }

    internal val places = mutableMapOf<Any, () -> LayoutCoordinates?>()
    internal val actions = mutableMapOf<Any, () -> Unit>()

    internal fun at(point: Offset, slop: Float) {
        val from = start ?: point.also { start = it }
        if (!slid && (point - from).getDistance() < slop) return
        slid = true
        over = places.entries.firstOrNull { (_, place) -> place()?.takeIf { it.isAttached }?.boundsInWindow()?.contains(point) == true }?.key
    }
}

internal val LocalPreviewFinger = staticCompositionLocalOf<PreviewFinger?> { null }

/** On the page under the window, which the finger started on: it keeps getting its moves. */
fun Modifier.previewFinger(finger: PreviewFinger): Modifier = composed {
    val here = remember { arrayOfNulls<LayoutCoordinates>(1) }
    onPlaced { here[0] = it }.pointerInput(finger) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                finger.down = event.changes.any { it.pressed }
                if (finger.holding) {
                    here[0]?.takeIf { it.isAttached }?.let { finger.at(it.localToWindow(event.changes.first().position), PreviewSlop.toPx()) }
                    // Neither the list nor the sections move with it
                    event.changes.forEach { it.consume() }
                }
            }
        }
    }
}

/** How much the page behind a whole [RowPreview] is blurred; more when the window is see-through. */
@Composable
fun previewBlur(): Dp = if (LocalFrost.current) frostRadius() else 6.dp

/**
 * A long press on a row: it grows into a window with more about it and what can be done with it. One shape all the
 * way: position, width and height go from [from] to the window's place and back, while the row ([line]) gives way to
 * the content. What is chosen happens once the window is a row again.
 */
@Composable
fun RowPreview(
    progress: Animatable<Float, AnimationVector1D>,
    /** The row's place inside the area this fills, read again when closing. */
    from: () -> Rect?,
    colors: RedesignColors,
    /** The row as it is in the list, inside its own padding. */
    line: @Composable () -> Unit,
    onClosed: () -> Unit,
    /** How far the window's start reaches around the row it grows from; none for a row that is a card of its own. */
    reach: Dp = GhostPadding,
    /** The room the row keeps around its line where it is in the list, when [reach] is not it. */
    linePadding: Dp = 0.dp,
    /** The room around the line once the window is open. */
    headPadding: Dp = 16.dp,
    /** The finger that opened it, when the page follows it. */
    finger: PreviewFinger? = null,
    /** What the window holds under the row; `close` turns it back into the row and then does what was chosen. */
    content: @Composable ColumnScope.(close: (then: () -> Unit) -> Unit) -> Unit
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val ghost = remember { Animatable(1f) }
    val body = remember { Animatable(0f) }
    var start by remember { mutableStateOf(from() ?: Rect.Zero) }
    val ghostShown by remember { derivedStateOf { ghost.value > 0f } }
    var closing by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        progress.snapTo(0f)
        launch { progress.animateTo(1f, tween(RedesignMotion.OPEN, easing = OpenEasing)) }
        launch { ghost.animateTo(0f, tween(70, easing = LinearEasing)) }
        body.animateTo(1f, tween(110, delayMillis = 70, easing = LinearEasing))
    }
    fun close(then: () -> Unit) {
        if (closing) return
        closing = true
        from()?.let { start = it }
        scope.launch {
            coroutineScope {
                launch { progress.animateTo(0f, tween(RedesignMotion.CLOSE, easing = CloseEasing)) }
                launch { body.animateTo(0f, tween(70, easing = LinearEasing)) }
                launch { ghost.animateTo(1f, tween(90, delayMillis = 70, easing = LinearEasing)) }
            }
            onClosed()
            then()
        }
    }
    PlatformBackHandler { close {} }
    if (finger != null) {
        val haptics = LocalHapticFeedback.current
        LaunchedEffect(finger) {
            // Opened without a finger on it (by a screen reader, say), it stays until something is chosen
            if (!finger.down) return@LaunchedEffect
            finger.hold()
            launch { snapshotFlow { finger.over }.collect { if (it != null) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick) } }
            snapshotFlow { finger.down }.first { !it }
            val chosen = finger.over?.let { finger.actions[it] }
            finger.holding = false
            finger.over = null
            if (chosen != null) chosen() else close {}
        }
        DisposableEffect(finger) { onDispose { finger.holding = false; finger.over = null } }
    }
    // Nothing else moves while the window is up: the bar steps aside and the tabs do not slide
    DisposableEffect(Unit) {
        BottomBarManager.isVisibleOverride = false
        BottomBarManager.swipeLocked = true
        onDispose {
            BottomBarManager.isVisibleOverride = true
            BottomBarManager.swipeLocked = false
        }
    }

    val insets = WindowInsets.systemBars.asPaddingValues()
    val insetTop = insets.calculateTopPadding() + 16.dp
    val insetBottom = insets.calculateBottomPadding() + 16.dp
    val sides = windowSides()
    val shape = RoundedCornerShape(WindowRadius)
    val full = remember { arrayOf(IntSize.Zero) }
    val pad = with(density) { reach.toPx() }
    val title = stringResource(Res.string.home_preview)

    Box(
        Modifier
            .fillMaxSize()
            // The window is drawn in the page, under the guide: the tips of what it hides wait until it is closed
            .guideCover("preview")
            .graphicsLayer { alpha = progress.value.coerceIn(0f, 1f) }
            .background(if (colors.dark) Color.Black.copy(alpha = 0.40f) else Color.White.copy(alpha = 0.45f))
            .pointerInput(Unit) { detectTapGestures { close {} } }
    )
    Box(
        Modifier
            .layout { measurable, constraints ->
                val margin = Redesign.Margin.roundToPx()
                val left = sides.calculateLeftPadding(layoutDirection).roundToPx()
                val room = constraints.maxWidth - left - sides.calculateRightPadding(layoutDirection).roundToPx()
                val width = (room - 2 * margin).coerceAtMost(440.dp.roundToPx())
                val top = insetTop.roundToPx()
                val bottom = constraints.maxHeight - insetBottom.roundToPx()
                val window = measurable.measure(Constraints(maxWidth = width, maxHeight = (bottom - top).coerceAtLeast(0)))
                layout(constraints.maxWidth, constraints.maxHeight) {
                    val t = progress.value
                    val restX = left + (room - width) / 2f
                    val restY = minOf(WindowTop.toPx(), bottom - full[0].height.toFloat()).coerceAtLeast(top.toFloat())
                    window.place(lerp(start.left - pad, restX, t).toInt(), lerp(start.top - pad, restY, t).toInt())
                }
            }
            .then(if (colors.dark) Modifier else Modifier.shadow(16.dp, shape))
            .background(colors.sheetBody, shape)
            .border(0.5.dp, colors.sheetRim, shape)
            .clip(shape)
            .layout { measurable, constraints ->
                // The content is laid out once, at its full size: the window only uncovers it
                val content = measurable.measure(constraints.copy(minWidth = constraints.maxWidth))
                full[0] = IntSize(content.width, content.height)
                val t = progress.value
                layout(
                    lerp(start.width + 2 * pad, content.width.toFloat(), t).toInt().coerceIn(0, constraints.maxWidth),
                    lerp(start.height + 2 * pad, content.height.toFloat(), t).toInt().coerceIn(0, constraints.maxHeight)
                ) { content.place(0, 0) }
            }
            .semantics { paneTitle = title }
    ) {
        Column(Modifier.fillMaxWidth().graphicsLayer { alpha = body.value }) {
            Box(Modifier.padding(headPadding)) { line() }
            CompositionLocalProvider(LocalPreviewFinger provides finger) { content(::close) }
            Spacer(Modifier.height(6.dp))
        }
        if (ghostShown) {
            Box(
                Modifier
                    .graphicsLayer { alpha = ghost.value }
                    .wrapContentSize(Alignment.TopStart, unbounded = true)
                    .padding(reach)
                    .width(with(density) { start.width.toDp() })
                    .padding(linePadding)
            ) { line() }
        }
    }
}

/** The exercises of a preview, coming in one after the other; the part that scrolls when the window is full. */
@Composable
fun ColumnScope.PreviewExercises(count: Int, modifier: Modifier = Modifier, exercise: @Composable (index: Int) -> Unit) {
    Column(
        modifier = modifier
            .weight(1f, fill = false)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp)
            .padding(bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        repeat(count) { index ->
            Staggered(delay = 30 + index.coerceAtMost(10) * 30, from = 10f) { exercise(index) }
        }
    }
}

@Composable
fun PreviewSeparator(colors: RedesignColors) = Box(Modifier.fillMaxWidth().height(1.dp).background(colors.separator))

/** Comes in [delay] ms later than the window, sliding up by [from] dp. */
@Composable
private fun Staggered(delay: Int, from: Float, content: @Composable () -> Unit) {
    val shown = remember { Animatable(0f) }
    LaunchedEffect(Unit) { shown.animateTo(1f, tween(300, delayMillis = delay, easing = RedesignMotion.Smooth)) }
    Box(Modifier.graphicsLayer { alpha = shown.value; translationY = (1f - shown.value) * from * density }) { content() }
}

/** One exercise in a preview or a summary: its number in a circle, the name and a line about it. */
@Composable
fun PreviewExercise(number: Int, name: String, meta: String, colors: RedesignColors) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .background(colors.rowBackground, RoundedCornerShape(27.dp))
            .padding(start = 9.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(36.dp).background(colors.tile, CircleShape), contentAlignment = Alignment.Center) {
            Text("$number", fontSize = 14.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, color = colors.onTile)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                name, fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Text(
                meta, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium, color = colors.onVariant,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** One thing to do with the row of a preview. */
@Composable
fun PreviewAction(icon: ImageVector, label: String, colors: RedesignColors, strong: Boolean = false, tint: Color? = null, onClick: () -> Unit) {
    val finger = LocalPreviewFinger.current
    val id = remember { Any() }
    val place = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val click by rememberUpdatedState(onClick)
    if (finger != null) DisposableEffect(finger) {
        finger.places[id] = { place[0] }
        finger.actions[id] = { click() }
        onDispose { finger.places.remove(id); finger.actions.remove(id) }
    }
    val lit by animateFloatAsState(if (finger?.over === id) 1f else 0f, tween(120), label = "lit")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .onPlaced { place[0] = it }
            .drawBehind {
                val side = 8.dp.toPx()
                if (lit > 0f) drawRoundRect(
                    colors.rowBackground.copy(alpha = colors.rowBackground.alpha * lit), Offset(side, 0f), Size(size.width - side * 2, size.height),
                    CornerRadius(size.height / 2)
                )
            }
            .heightIn(min = 50.dp)
            .redesignPress(role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val ink = tint ?: if (strong) colors.accent else colors.on
        Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Text(label, fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight(650), color = ink)
    }
}
