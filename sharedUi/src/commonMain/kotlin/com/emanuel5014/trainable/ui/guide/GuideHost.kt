package com.emanuel5014.trainable.ui.guide

import kotlin.time.TimeSource
import kotlin.time.TimeMark
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.SideEffect
import kotlinx.coroutines.launch
import com.emanuel5014.trainable.ui.components.NavBarPage
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.pager.PagerState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.guide_tip_got_it
import com.emanuel5014.trainable.sharedui.resources.guide_tip_never
import com.emanuel5014.trainable.ui.screens.onboarding.rememberReduceMotion
import com.emanuel5014.trainable.ui.theme.OnPrimary
import com.emanuel5014.trainable.ui.theme.Primary
import com.emanuel5014.trainable.ui.util.uppercaseUi
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import kotlin.math.max
import kotlin.math.min

/**
 * The guide over the app's screens: its tips, and where the first steps lead. Each platform puts it last in the
 * box that holds its navigation, with the pager of the four tabs and its own way to open the Settings.
 */
@Composable
fun GuideLayer(guide: GuideController, pagerState: PagerState, onOpenSettings: () -> Unit, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    val openSettings by rememberUpdatedState(onOpenSettings)
    DisposableEffect(guide, pagerState) {
        guide.navigate = { destination ->
            when (destination) {
                GuideDestination.Routines -> scope.launch { pagerState.animateScrollToPage(NavBarPage.Routines) }
                GuideDestination.History -> scope.launch { pagerState.animateScrollToPage(NavBarPage.History) }
                GuideDestination.Settings -> openSettings()
            }
        }
        onDispose { guide.navigate = {} }
    }
    GuideHost(guide, modifier)
}

/**
 * Draws the tip for the element on screen that still has one to read: a ring around the element and a bubble next
 * to it. Nothing is dimmed and touches outside the bubble go to the screen as usual, so a tip never blocks a set.
 * Goes over the navigation, filling the window; sheets and dialogs are their own windows and cover it.
 */
@Composable
fun GuideHost(guide: GuideController, modifier: Modifier = Modifier) {
    val enabled by guide.tipsEnabled.collectAsState()
    if (!enabled) return
    val seen by guide.seenTips.collectAsState()

    // A screen that left starts a new visit when it comes back
    val present = guide.anchors.keys.mapTo(mutableSetOf()) { it.screen }
    LaunchedEffect(present) { guide.forgetAbsent(present) }

    // The element has to stay put a moment before its tip opens: screens slide in, lists settle
    val candidate = guide.candidate(seen)
    var shown by remember { mutableStateOf<GuideTip?>(null) }
    // After a tip is read the next one of the same screen waits a little: one thing at a time
    var lastRead by remember { mutableStateOf<Pair<GuideScreen, TimeMark>?>(null) }
    LaunchedEffect(candidate) {
        if (candidate != shown) {
            shown?.let { if (it.id in guide.seenTips.value || it !in guide.anchors) lastRead = it.screen to TimeSource.Monotonic.markNow() }
            shown = null
            if (candidate != null) {
                val sinceRead = lastRead?.takeIf { it.first == candidate.screen }?.second?.elapsedNow()?.inWholeMilliseconds
                delay(if (sinceRead == null) SETTLE_MILLIS else (BETWEEN_TIPS_MILLIS - sinceRead).coerceAtLeast(SETTLE_MILLIS))
                shown = candidate
            }
        }
    }

    SideEffect { guide.showing = shown }

    val tip = shown ?: return
    val spot = guide.anchors[tip] ?: return
    var origin by remember { mutableStateOf(Offset.Zero) }
    val target = spot.translate(-origin.x, -origin.y)
    val safeArea = WindowInsets.safeDrawing
    val density = LocalDensity.current
    val reduceMotion = rememberReduceMotion()
    val color = Primary
    var bubble by remember(tip) { mutableStateOf<IntRect?>(null) }

    val appear = remember(tip) { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(tip) { appear.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow)) }
    val pulse = if (reduceMotion) 0f else rememberInfiniteTransition().animateFloat(
        0f, 1f, infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Restart)
    ).value

    Box(modifier.fillMaxSize().onGloballyPositioned { origin = it.positionInRoot() }) {
        Canvas(Modifier.fillMaxSize()) {
            val inset = 5.dp.toPx()
            val ring = Rect(target.left - inset, target.top - inset, target.right + inset, target.bottom + inset)
            val corner = min(min(ring.width, ring.height) / 2f, 28.dp.toPx())
            val visible = appear.value.coerceIn(0f, 1f)
            drawRoundRect(
                color = color.copy(alpha = visible), topLeft = ring.topLeft, size = ring.size,
                cornerRadius = CornerRadius(corner), style = Stroke(2.5.dp.toPx())
            )
            if (pulse > 0f) {
                val grow = pulse * 12.dp.toPx()
                drawRoundRect(
                    color = color.copy(alpha = (1f - pulse) * 0.8f * visible),
                    topLeft = Offset(ring.left - grow, ring.top - grow),
                    size = Size(ring.width + grow * 2, ring.height + grow * 2),
                    cornerRadius = CornerRadius(corner + grow), style = Stroke(2.dp.toPx())
                )
            }
            // The pointer of the bubble: a small square on its corner, half under the bubble's edge
            bubble?.let { box ->
                val side = 14.dp.toPx()
                val below = box.top >= target.bottom
                val x = target.center.x.coerceIn(box.left + 24.dp.toPx(), box.right - 24.dp.toPx())
                val y = if (below) box.top.toFloat() else box.bottom.toFloat()
                rotate(45f, pivot = Offset(x, y)) {
                    drawRoundRect(
                        color = color.copy(alpha = visible), topLeft = Offset(x - side / 2, y - side / 2),
                        size = Size(side, side), cornerRadius = CornerRadius(3.dp.toPx())
                    )
                }
            }
        }

        Layout(
            content = {
                TipBubble(
                    tip = tip,
                    onGotIt = { guide.gotIt(tip) },
                    onNever = { guide.setTipsEnabled(false) },
                    modifier = Modifier.graphicsLayer {
                        val box = bubble
                        val scale = 0.86f + 0.14f * appear.value
                        scaleX = scale
                        scaleY = scale
                        alpha = appear.value.coerceIn(0f, 1f)
                        if (box != null && box.width > 0) {
                            transformOrigin = TransformOrigin(
                                ((target.center.x - box.left) / box.width).coerceIn(0f, 1f),
                                if (box.top >= target.bottom) 0f else 1f
                            )
                        }
                    }
                )
            },
            modifier = Modifier.fillMaxSize()
        ) { measurables, constraints ->
            val margin = 16.dp.roundToPx()
            val gap = 16.dp.roundToPx()
            val top = safeArea.getTop(density) + margin
            val bottom = constraints.maxHeight - safeArea.getBottom(density) - margin
            val width = min(constraints.maxWidth - margin * 2, 340.dp.roundToPx())
            val placeable = measurables.first().measure(Constraints(maxWidth = max(width, 0), maxHeight = max(bottom - top, 0)))
            val roomBelow = bottom - (target.bottom.toInt() + gap)
            val roomAbove = target.top.toInt() - gap - top
            // Under the element when it fits there and the element is in the upper half, else above it
            val below = when {
                placeable.height <= roomBelow && (target.center.y < constraints.maxHeight / 2f || placeable.height > roomAbove) -> true
                placeable.height <= roomAbove -> false
                else -> roomBelow >= roomAbove
            }
            val y = (if (below) target.bottom.toInt() + gap else target.top.toInt() - gap - placeable.height)
                .coerceIn(top, max(top, bottom - placeable.height))
            val x = (target.center.x.toInt() - placeable.width / 2)
                .coerceIn(margin, max(margin, constraints.maxWidth - margin - placeable.width))
            bubble = IntRect(IntOffset(x, y), IntSize(placeable.width, placeable.height))
            layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(x, y) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TipBubble(tip: GuideTip, onGotIt: () -> Unit, onNever: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        color = Primary,
        contentColor = OnPrimary,
        shape = RoundedCornerShape(24.dp),
        modifier = modifier
            .semantics { liveRegion = LiveRegionMode.Polite }
            // Taps on the bubble stay on the bubble
            .pointerInput(Unit) { detectTapGestures { } }
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(tip.title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
            Text(stringResource(tip.body), style = MaterialTheme.typography.bodyMedium)
            FlowRow(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                itemVerticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onNever,
                    colors = ButtonDefaults.textButtonColors(contentColor = OnPrimary),
                    contentPadding = PaddingValues(horizontal = 4.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(stringResource(Res.string.guide_tip_never).uppercaseUi(), fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, letterSpacing = 0.5.sp)
                }
                Button(
                    onClick = onGotIt,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = OnPrimary, contentColor = Primary),
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    modifier = Modifier.heightIn(min = 44.dp)
                ) {
                    Text(stringResource(Res.string.guide_tip_got_it).uppercaseUi(), fontWeight = FontWeight.Black, fontSize = 13.sp, letterSpacing = 0.5.sp)
                }
            }
        }
    }
}

private const val SETTLE_MILLIS = 650L
private const val BETWEEN_TIPS_MILLIS = 6000L
