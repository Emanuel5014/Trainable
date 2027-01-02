package com.emanuel5014.trainable.ui.components

import com.emanuel5014.trainable.ui.redesign.barSides
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.heading
import androidx.compose.foundation.combinedClickable
import com.emanuel5014.trainable.sharedui.resources.delete
import com.emanuel5014.trainable.sharedui.resources.cancel_workout_message
import com.emanuel5014.trainable.sharedui.resources.cancel_workout_title
import com.emanuel5014.trainable.sharedui.resources.cancel_workout
import com.emanuel5014.trainable.ui.redesign.DialogButtons
import com.emanuel5014.trainable.ui.redesign.TimerRing
import com.emanuel5014.trainable.ui.redesign.pillOrigin
import com.emanuel5014.trainable.ui.redesign.PillWindow
import com.emanuel5014.trainable.ui.redesign.PillWindowPlace
import com.emanuel5014.trainable.ui.redesign.PillOrigin
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.unit.Density
import com.emanuel5014.trainable.sharedui.resources.close
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import com.emanuel5014.trainable.ui.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.emanuel5014.trainable.data.local.relation.SessionWithPlanName
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.live_pill_back
import com.emanuel5014.trainable.sharedui.resources.live_pill_rest
import com.emanuel5014.trainable.sharedui.resources.live_pill_workout
import com.emanuel5014.trainable.sharedui.resources.next_set_done
import com.emanuel5014.trainable.sharedui.resources.skip_rest
import com.emanuel5014.trainable.ui.guide.GuideTip
import com.emanuel5014.trainable.ui.guide.guideAnchor
import com.emanuel5014.trainable.ui.guide.guideCover
import com.emanuel5014.trainable.data.model.NavBarStyle
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.screens.dashboard.LiveWorkoutSnapshot
import com.emanuel5014.trainable.ui.screens.dashboard.LiveWorkoutUi
import com.emanuel5014.trainable.ui.screens.dashboard.SetKind
import com.emanuel5014.trainable.ui.screens.dashboard.loadText
import com.emanuel5014.trainable.ui.screens.dashboard.rememberLiveNow
import com.emanuel5014.trainable.ui.screens.history.displayText
import com.emanuel5014.trainable.ui.util.PlatformBackHandler
import com.emanuel5014.trainable.ui.screens.onboarding.rememberReduceMotion
import com.emanuel5014.trainable.ui.theme.RitmoInk
import com.emanuel5014.trainable.ui.util.uppercaseUi
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.exp

/** The tint of the redesign's bars over their blur: dark or light in Ritmo, a tonal container in Material. */
@Composable
fun navFrost(colors: RedesignColors): Color = when {
    colors.material -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (colors.dark) 0.64f else 0.60f)
    colors.dark -> Color(0xFF0E0E10).copy(alpha = 0.72f)
    else -> Color(0xFFFCFCFE).copy(alpha = 0.72f)
}

/** What scrolls behind, blurred under [tint]: no lens, no reflections. */
fun Modifier.navFrost(state: HazeState, tint: Color): Modifier = hazeEffect(state = state) {
    blurRadius = 24.dp
    tints = listOf(HazeTint(tint))
    noiseFactor = 0f
}

/**
 * The workout to come back to, for the pill over the bar. The Dashboard, which follows it, publishes it; the pill
 * keeps a clock of its own, because the Dashboard stops counting while another tab is on screen.
 */
data class LivePill(
    val session: SessionWithPlanName,
    val snapshot: LiveWorkoutSnapshot?,
    /** The Dashboard has a window open over the page: no pill there. */
    val hiddenOnDashboard: Boolean,
    val onOpen: () -> Unit,
    val onSkipRest: () -> Unit,
    /** Opens the workout and ticks the set of this token. */
    val onSetDone: (token: String) -> Unit,
    /** The workout is cancelled, for good. */
    val onDelete: () -> Unit
)

object LivePillManager {
    private var owner: Any? = null
    var pill by mutableStateOf<LivePill?>(null)
        private set

    internal fun update(by: Any, value: LivePill?) {
        if (value == null) {
            if (owner === by) { owner = null; pill = null }
        } else {
            owner = by
            pill = value
        }
    }
}

/** Publishes the workout in progress while this is composed; null when there is none. */
@Composable
fun LivePillEffect(pill: LivePill?) {
    val owner = remember { Any() }
    SideEffect { LivePillManager.update(owner, pill) }
    DisposableEffect(Unit) { onDispose { LivePillManager.update(owner, null) } }
}

private val PillGap = 8.dp
/** The glow inside the pill at its fullest. */
private const val GlowAlpha = 0.45f

/** The glow of the pill: a shadow of 12 dp inside its edge, 1 dp in. */
private val GlowBlur = 12.dp
private val GlowSpread = 1.dp

/**
 * A soft light inside the edge of a pill as tall as this, as an inner shadow blurred by [GlowBlur] draws it, made of
 * thin outlines one inside the other, each as strong as the blur is at that depth. The inner shadow itself blurs a
 * picture as large as the pill on the processor every time the pill is made: a fiftieth of a second in the first frame
 * of every way back to the sections.
 */
private fun DrawScope.innerGlow(color: Color, alpha: Float) {
    if (alpha <= 0f) return
    // The blur of a shadow of this radius, as the platforms make it
    val sigma = GlowBlur.toPx() * 0.57735f + 0.5f
    val spread = GlowSpread.toPx()
    var depth = 0.5f
    while (depth < size.height / 2) {
        val light = alpha * blurredEdge((depth - spread) / sigma)
        if (light < 1f / 510f) break
        drawRoundRect(
            color = color.copy(alpha = light),
            topLeft = Offset(depth, depth),
            size = Size(size.width - depth * 2, size.height - depth * 2),
            cornerRadius = CornerRadius(size.height / 2 - depth),
            style = Stroke(1f)
        )
        depth += 1f
    }
}

/** How much of a blurred edge is left [sigmas] inside it: a half on the edge, nothing a few sigmas in. */
private fun blurredEdge(sigmas: Float): Float {
    // The normal curve's tail, by Abramowitz and Stegun's 26.2.17
    val x = abs(sigmas)
    val t = 1f / (1f + 0.2316419f * x)
    val tail = 0.3989423f * exp(-x * x / 2f) *
        t * (0.3193815f + t * (-0.3565638f + t * (1.781478f + t * (-1.821256f + t * 1.330274f))))
    return if (sigmas >= 0f) tail else 1f - tail
}

/** How long the wave of the ring takes to go on by one crest. */
private const val WaveSeconds = 1.2f

/**
 * What floats over the floating bar and the classic one, fixed while the tabs change: one button for the whole app, which only changes
 * its width and its label from tab to tab and shrinks away in the Settings, and the workout in progress, when there
 * is one. The button makes room for the pill by dropping its label.
 */
@Composable
fun FloatingNavActions(pagerState: PagerState, hazeState: HazeState, modifier: Modifier = Modifier) {
    // The section on top, which changes when the finger lets go, not while it drags
    val page by remember(pagerState) { derivedStateOf { NavBarActionManager.section ?: pagerState.targetPage } }
    val action = NavBarActionManager.actionFor(page)
    var menuExpanded by remember { mutableStateOf(false) }
    LaunchedEffect(page) { menuExpanded = false }
    val menuOpen = menuExpanded && action is NavBarAction.Menu
    // Only while it is open: the last one to come wins, and the pages put theirs again each time they are back on screen
    if (menuOpen) PlatformBackHandler { menuExpanded = false }
    // The menu is the button grown: while it is there the button is not
    var buttonThere by remember { mutableStateOf(true) }
    val items = (action as? NavBarAction.Menu)?.items.orEmpty()
    var retainedItems by remember { mutableStateOf(items) }
    SideEffect { if (items.isNotEmpty()) retainedItems = items }

    val colors = rememberRedesignColors()
    val live = livePillOn(page)
    val face = action?.let { ButtonFace(it.icon, it.label, showLabel = live == null) }
    val buttonWidth = remember { floatArrayOf(0f) }
    // Back from another page the button comes in again with the pill already beside it
    val firstPage = remember { page }
    val changed = remember { booleanArrayOf(false) }
    if (page != firstPage) changed[0] = true

    Box(if (menuOpen) modifier.fillMaxSize() else modifier, contentAlignment = Alignment.BottomEnd) {
        if (menuOpen) {
            val close = stringResource(Res.string.close)
            Box(
                Modifier.fillMaxSize()
                    .clickable(interactionSource = null, indication = null, onClickLabel = close) { menuExpanded = false }
                    .semantics { contentDescription = close }
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(barSides())
                // In line with the bar where that floats, with the cards where it goes from side to side
                .padding(horizontal = if (LocalNavBarStyle.current == NavBarStyle.Classic) Redesign.Margin else FloatingNavBar.Margin)
                .padding(bottom = navBarTop() + FloatingNavBar.ActionGap),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LivePillPlace(live, colors, hazeState, Modifier.weight(1f))
            Box(contentAlignment = Alignment.BottomEnd) {
                NavActionButton(
                    target = face,
                    colors = colors,
                    // Alone, the pill sits at the margin: the gap goes with the button
                    gap = PillGap,
                    slides = changed[0],
                    modifier = Modifier
                        .graphicsLayer { alpha = if (buttonThere) 1f else 0f }
                        .then(action?.tip?.takeIf { !menuOpen }?.let { Modifier.guideAnchor(it, onCover = true) } ?: Modifier),
                    onWidth = { buttonWidth[0] = it },
                    onClick = {
                        when (val current = action) {
                            is NavBarAction.Click -> current.onClick()
                            is NavBarAction.Menu -> menuExpanded = true
                            null -> Unit
                        }
                    }
                )
                NavActionMenu(
                    open = menuOpen,
                    items = retainedItems,
                    face = face,
                    from = { buttonWidth[0] },
                    colors = colors,
                    onClose = { menuExpanded = false },
                    onGone = { buttonThere = it },
                    hazeState = hazeState,
                    // Over the page without taking room in the row
                    modifier = Modifier.hangingMenu()
                )
            }
        }
    }
}

@Composable
private fun livePillOn(page: Int): LivePill? = LivePillManager.pill?.takeIf { !(page == NavBarPage.Dashboard && it.hiddenOnDashboard) }

/** Where the pill comes and goes, at the right end. */
@Composable
private fun LivePillPlace(live: LivePill?, colors: RedesignColors, hazeState: HazeState, modifier: Modifier = Modifier) {
    var retained by remember { mutableStateOf(live) }
    LaunchedEffect(live) { if (live != null) retained = live }
    Box(modifier, contentAlignment = Alignment.CenterEnd) {
        androidx.compose.animation.AnimatedVisibility(
            visible = live != null,
            enter = fadeIn(tween(RedesignMotion.OPEN)) + scaleIn(tween(RedesignMotion.OPEN, easing = RedesignMotion.Open), 0.8f, TransformOrigin(1f, 0.5f)),
            exit = fadeOut(tween(RedesignMotion.CLOSE)) + scaleOut(tween(RedesignMotion.CLOSE), 0.8f, TransformOrigin(1f, 0.5f))
        ) {
            // The pill is as tall as the button beside it, so its two lines stop growing before they leave it
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale.coerceAtMost(1.1f))) {
                (live ?: retained)?.let { LiveWorkoutPill(it, colors, hazeState) }
            }
        }
    }
}

/**
 * The workout in progress over the expressive bar, whose button is beside it. The pages make room for it
 * ([navBarBottomClearance]).
 */
@Composable
fun LivePillOverBar(pagerState: PagerState, hazeState: HazeState, modifier: Modifier = Modifier) {
    val page by remember(pagerState) { derivedStateOf { NavBarActionManager.section ?: pagerState.targetPage } }
    LivePillPlace(
        livePillOn(page), rememberRedesignColors(), hazeState,
        modifier.fillMaxWidth()
            .padding(barSides())
            .padding(horizontal = Redesign.Margin)
            .padding(bottom = ExpressiveNavBarHeight + floatingNavSystemInset() + LivePillLift)
    )
}

/** The pill on the page: a tap goes back to the workout; held down, it opens into the question whether to cancel it. */
@Composable
private fun LiveWorkoutPill(pill: LivePill, colors: RedesignColors, hazeState: HazeState) {
    val haptic = LocalHapticFeedback.current
    val hapticEnabled by LocalHapticsSetting.current.collectAsState(initial = true)
    val origin = remember { PillOrigin() }
    val title = stringResource(Res.string.cancel_workout_title)
    PillWindow(
        origin, colors, radius = FloatingNavBar.ActionHeight / 2, title = title, place = PillWindowPlace.Up,
        face = { LivePillBody(pill, colors, hazeState = null, onClick = {}, onHold = {}) }
    ) { window ->
        Column(
            Modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                title, fontSize = 19.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold, color = colors.on, textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 6.dp).semantics { heading() }
            )
            Text(
                stringResource(Res.string.cancel_workout_message), fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium,
                color = colors.onVariant, textAlign = TextAlign.Center, modifier = Modifier.padding(start = 6.dp, end = 6.dp, bottom = 10.dp)
            )
            DialogButtons(
                stringResource(Res.string.delete), colors, danger = true, onDismiss = { window.close() },
                // The pill is there again for a moment, then it goes with its workout
                onConfirm = { window.close(after = pill.onDelete) }
            )
        }
    }
    LivePillBody(
        pill, colors, hazeState, onClick = pill.onOpen,
        onHold = {
            if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            origin.start()
        },
        modifier = Modifier.pillOrigin(origin).guideCover("livepill").guideAnchor(GuideTip.DashboardResume, onCover = true)
    )
}

/**
 * "ALLENAMENTO · 18:42" and the exercise to do, or the rest and the set after it; its border breathes. Without a
 * [hazeState] it has a body of its own: in another window there is nothing to blur.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun LivePillBody(
    pill: LivePill, colors: RedesignColors, hazeState: HazeState?, onClick: () -> Unit, onHold: () -> Unit, modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val hapticEnabled by LocalHapticsSetting.current.collectAsState(initial = true)
    val now = rememberLiveNow(isActive = true, counting = true)
    val ui = LiveWorkoutUi.from(pill.session, pill.snapshot, now)
    val next = ui.next
    val resting = ui.phase == LiveWorkoutUi.Phase.REST || ui.phase == LiveWorkoutUi.Phase.WARMUP
    val timed = resting || ui.phase == LiveWorkoutUi.Phase.SET_TIMER || ui.phase == LiveWorkoutUi.Phase.CARDIO
    val name = ui.workoutTitle.displayText()
    val elapsed = ((now - ui.startedAt) / 1000L).toInt().coerceAtLeast(0)

    val reduceMotion = rememberReduceMotion()
    val breath = if (reduceMotion) null else rememberInfiniteTransition(label = "livePill").animateFloat(
        0f, 1f, infiniteRepeatable(tween(RedesignMotion.BREATH / 2, easing = LinearEasing), RepeatMode.Reverse), label = "breath"
    )
    val shape = RoundedCornerShape(FloatingNavBar.ActionHeight / 2)
    val back = stringResource(Res.string.live_pill_back, name)
    val cancel = stringResource(Res.string.cancel_workout)
    Row(
        modifier = Modifier
            .widthIn(max = 310.dp)
            .fillMaxWidth()
            .height(FloatingNavBar.ActionHeight)
            .then(modifier)
            .clip(shape)
            .then(if (hazeState != null) Modifier.navFrost(hazeState, navFrost(colors)) else Modifier.background(navFrost(colors)))
            .background(colors.accent.copy(alpha = if (colors.dark) 0.18f else 0.12f))
            .drawWithContent {
                drawContent()
                // The glow that comes in with the ring
                if (breath != null) innerGlow(colors.accent, GlowAlpha * breath.value)
                // The accent ring from 1 to 2 dp, all inside the shape
                val t = breath?.value ?: 0.4f
                val ring = lerp(1f, 2f, t).dp.toPx()
                drawRoundRect(
                    color = colors.accent.copy(alpha = lerp(0.45f, 1f, t)),
                    topLeft = Offset(ring / 2, ring / 2),
                    size = Size(size.width - ring, size.height - ring),
                    cornerRadius = CornerRadius((size.height - ring) / 2),
                    style = Stroke(ring)
                )
            }
            .combinedClickable(role = Role.Button, onClickLabel = back, onLongClickLabel = cancel, onLongClick = onHold, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // The number that matters: the time left in its ring, or the set to do over how many
        Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
            val progress = when {
                timed && ui.totalSeconds > 0 -> if (resting) timeGone(ui.seconds, ui.totalSeconds) else ui.seconds.toFloat() / ui.totalSeconds
                next != null && next.setsInExercise > 0 -> (next.setNumber - 1f) / next.setsInExercise
                else -> 0f
            }.coerceIn(0f, 1f)
            if (colors.material) {
                val stroke = with(LocalDensity.current) { Stroke(3.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round) }
                CircularWavyProgressIndicator(
                    progress = { progress }, modifier = Modifier.size(44.dp), color = colors.accent, trackColor = colors.track,
                    stroke = stroke, trackStroke = stroke, gapSize = 2.dp, wavelength = 10.dp,
                    waveSpeed = if (reduceMotion) 0.dp else 10.dp / WaveSeconds,
                    amplitude = { p -> if (p <= 0.02f || p >= 0.98f) 0f else 1f }
                )
            }
            when {
                timed && !colors.material && ui.totalSeconds > 0 -> TimerRing(progress, 44.dp, 3.dp, colors) {
                    // Inside a ring the text cannot grow with the text size of the phone
                    CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density)) {
                        PillNumber(clockText(ui.seconds), "", colors, small = true)
                    }
                }
                timed -> PillNumber(clockText(ui.seconds), "", colors, small = colors.material)
                next != null -> PillNumber(next.setNumber.toString(), "/${next.setsInExercise}", colors, small = colors.material)
                // Nothing to count (a workout still without exercises, or all done): the minutes are already beside it
                else -> Icon(
                    if (ui.phase == LiveWorkoutUi.Phase.ALL_DONE) Icons.Rounded.Check else Icons.Rounded.FitnessCenter,
                    contentDescription = null, tint = colors.on, modifier = Modifier.size(if (colors.material) 20.dp else 24.dp)
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(7.dp)
                        .graphicsLayer { alpha = lerp(1f, 0.35f, breath?.value ?: 0f) }
                        .background(if (colors.dark) RitmoInk.RedDark else RitmoInk.RedLight, CircleShape)
                )
                Spacer(Modifier.width(5.dp))
                val top = stringResource(if (resting) Res.string.live_pill_rest else Res.string.live_pill_workout)
                Text(
                    "${if (colors.material) top else top.uppercaseUi()} · ${clockText(elapsed)}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 12.5.sp, lineHeight = 16.sp, fontWeight = FontWeight(650), fontFeatureSettings = "tnum",
                        letterSpacing = if (colors.material) 0.1.sp else 0.5.sp
                    ),
                    color = colors.onVariant, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                when {
                    next == null -> name
                    resting -> "${next.setNumber}/${next.setsInExercise} · ${next.loadText()}"
                    else -> next.exerciseName
                },
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight(650), letterSpacing = 0.sp),
                color = colors.on, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
        // Skip while resting, tick the set while lifting; a timed or cardio set is done inside the workout
        val token = next?.keyToken?.takeIf { ui.phase == LiveWorkoutUi.Phase.LIFTING && next.kind == SetKind.STRENGTH }
        if (ui.phase == LiveWorkoutUi.Phase.REST || token != null) {
            val skip = token == null
            val label = stringResource(if (skip) Res.string.skip_rest else Res.string.next_set_done)
            Spacer(Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(colors.action)
                    .clickable(role = Role.Button) {
                        if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        if (token != null) pill.onSetDone(token) else pill.onSkipRest()
                    }
                    .semantics { contentDescription = label },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (skip) Icons.Rounded.SkipNext else Icons.Rounded.Check, contentDescription = null,
                    tint = colors.onAction, modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
private fun PillNumber(main: String, rest: String, colors: RedesignColors, small: Boolean) {
    val long = main.length > 3
    val size = if (small) (if (long) 11 else 14) else if (long) 16 else 23
    Row(verticalAlignment = Alignment.Bottom) {
        Text(
            main, maxLines = 1, softWrap = false, color = colors.on,
            style = MaterialTheme.typography.titleSmall.copy(
                fontSize = size.sp, lineHeight = size.sp, fontWeight = FontWeight(600), letterSpacing = (-0.3).sp, fontFeatureSettings = "tnum"
            ),
            modifier = Modifier.alignByBaseline()
        )
        if (rest.isNotEmpty()) Text(
            rest, maxLines = 1, softWrap = false, color = if (small) colors.on else colors.onVariant,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp, lineHeight = 12.sp, fontWeight = FontWeight(600), letterSpacing = (-0.3).sp),
            modifier = Modifier.alignByBaseline()
        )
    }
}

private fun clockText(seconds: Int): String {
    val s = seconds.coerceAtLeast(0)
    val h = s / 3600
    val m = (s % 3600) / 60
    val sec = (s % 60).toString().padStart(2, '0')
    return if (h > 0) "$h:${m.toString().padStart(2, '0')}:$sec" else "$m:$sec"
}
