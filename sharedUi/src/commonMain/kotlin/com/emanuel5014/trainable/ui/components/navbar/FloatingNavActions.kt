package com.emanuel5014.trainable.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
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
import com.emanuel5014.trainable.ui.glass.LocalPlatformGlass
import com.emanuel5014.trainable.ui.glass.actionGlass
import com.emanuel5014.trainable.ui.guide.guideAnchor
import com.emanuel5014.trainable.ui.guide.guideCover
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
    /** The Dashboard is showing the same workout in its own card right now: no pill there. */
    val shownOnDashboard: Boolean,
    val onOpen: () -> Unit,
    val onSkipRest: () -> Unit,
    /** Opens the workout and ticks the set of this token. */
    val onSetDone: (token: String) -> Unit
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

private const val WIDTH_MILLIS = 420
private const val LABEL_MILLIS = 240
private val ActionPadding = 18.dp
private val ActionIcon = 20.dp
private val ActionIconGap = 8.dp
private val PillGap = 8.dp

/**
 * What floats over the floating bar, fixed while the tabs change: one button for the whole app, which only changes
 * its width and its label from tab to tab and shrinks away in the Settings, and the workout in progress, when there
 * is one. The button makes room for the pill by dropping its label.
 */
@Composable
fun FloatingNavActions(pagerState: PagerState, hazeState: HazeState, modifier: Modifier = Modifier) {
    val page by remember(pagerState) { derivedStateOf { pagerState.targetPage } }
    val action = NavBarActionManager.actionFor(page)
    // The last action stays around so the button can shrink away still showing its icon
    var retained by remember { mutableStateOf(action) }
    LaunchedEffect(action) { if (action != null) retained = action }
    var menuExpanded by remember { mutableStateOf(false) }
    LaunchedEffect(page) { menuExpanded = false }
    val menuOpen = menuExpanded && action is NavBarAction.Menu
    PlatformBackHandler(menuOpen) { menuExpanded = false }

    val colors = rememberRedesignColors()
    val live = LivePillManager.pill?.takeIf { !(page == NavBarPage.Dashboard && it.shownOnDashboard) }
    var retainedLive by remember { mutableStateOf(live) }
    LaunchedEffect(live) { if (live != null) retainedLive = live }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = FloatingNavBar.Margin)
            .padding(bottom = FloatingNavBar.Margin + FloatingNavBar.Height + FloatingNavBar.ActionGap + floatingNavSystemInset()),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AnimatedVisibility(
            visible = menuOpen,
            enter = fadeIn(tween(RedesignMotion.OPEN)) + scaleIn(tween(RedesignMotion.OPEN, easing = OpenEasing), 0.7f, TransformOrigin(1f, 1f)),
            exit = fadeOut(tween(RedesignMotion.CLOSE)) + scaleOut(tween(RedesignMotion.CLOSE), 0.7f, TransformOrigin(1f, 1f))
        ) {
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                (retained as? NavBarAction.Menu)?.items.orEmpty().forEach { item ->
                    NavAction(
                        icon = item.icon, label = item.label, showLabel = true, colors = colors,
                        onClick = { menuExpanded = false; item.onClick() }
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(PillGap, Alignment.End),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = live != null,
                    enter = fadeIn(tween(RedesignMotion.OPEN)) + scaleIn(tween(RedesignMotion.OPEN, easing = OpenEasing), 0.8f, TransformOrigin(1f, 0.5f)),
                    exit = fadeOut(tween(RedesignMotion.CLOSE)) + scaleOut(tween(RedesignMotion.CLOSE), 0.8f, TransformOrigin(1f, 0.5f))
                ) {
                    (live ?: retainedLive)?.let { LiveWorkoutPill(it, colors, hazeState) }
                }
            }
            val shown = action ?: retained
            val presence by animateFloatAsState(if (action != null) 1f else 0f, tween(WIDTH_MILLIS, easing = RedesignMotion.Smooth), label = "navAction")
            if (shown != null && (action != null || presence > 0.01f)) {
                NavAction(
                    icon = shown.icon,
                    label = shown.label,
                    showLabel = action != null && live == null,
                    turned = menuOpen,
                    colors = colors,
                    modifier = Modifier
                        .graphicsLayer { alpha = presence; scaleX = lerp(0.4f, 1f, presence); scaleY = scaleX }
                        .then(shown.tip?.takeIf { action != null && !menuOpen }?.let { Modifier.guideAnchor(it, onCover = true) } ?: Modifier),
                    onClick = {
                        when (val current = action) {
                            is NavBarAction.Click -> current.onClick()
                            is NavBarAction.Menu -> menuExpanded = !menuExpanded
                            null -> Unit
                        }
                    }
                )
            }
        }
    }
}

private val OpenEasing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)

/** 48 high, as wide as its label: full colour in Ritmo, the primary container in Material. */
@Composable
private fun NavAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    showLabel: Boolean,
    colors: RedesignColors,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    turned: Boolean = false
) {
    val haptic = LocalHapticFeedback.current
    val hapticEnabled by LocalHapticsSetting.current.collectAsState(initial = true)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val style = actionLabelStyle()
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val labelWidth = remember(label, style, density) { with(density) { measurer.measure(label, style, maxLines = 1, softWrap = false).size.width.toDp() } }
    val height = FloatingNavBar.ActionHeight
    val width by animateDpAsState(
        if (showLabel) ActionPadding * 2 + ActionIcon + ActionIconGap + labelWidth + 1.dp else height,
        tween(WIDTH_MILLIS, easing = RedesignMotion.Smooth), label = "navActionWidth"
    )
    // Ritmo's corners tighten under the finger, Material's open up towards a capsule
    val rest = if (colors.material) 16.dp else height / 2
    val corner by animateDpAsState(
        if (!pressed) rest else if (colors.material) height / 2 else height / 2 * 0.6f,
        tween(RedesignMotion.OPEN, easing = RedesignMotion.Smooth), label = "navActionCorner"
    )
    val scale by animateFloatAsState(if (pressed) 0.97f else 1f, tween(RedesignMotion.OPEN, easing = RedesignMotion.Smooth), label = "navActionPress")
    val turn by animateFloatAsState(if (turned) 45f else 0f, tween(RedesignMotion.OPEN, easing = RedesignMotion.Smooth), label = "navActionTurn")
    val fill = if (colors.material) MaterialTheme.colorScheme.primaryContainer else colors.action
    val ink = if (colors.material) MaterialTheme.colorScheme.onPrimaryContainer else colors.onAction
    val shape = RoundedCornerShape(corner)
    val glass = LocalPlatformGlass.current.rememberNavBarActionSource()

    Row(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .then(if (glass == null && colors.material) Modifier.shadow(4.dp, shape) else Modifier)
            .actionGlass(glass, fill, cornerRadius = corner)
            .then(if (glass == null) Modifier.background(fill, shape) else Modifier)
            .clip(shape)
            .clickable(interaction, indication = null, role = Role.Button) {
                if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            }
            .semantics(mergeDescendants = true) { contentDescription = label }
            .height(height)
            .width(width),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(ActionIcon).rotate(turn))
        if (showLabel || width > height + 4.dp) {
            Spacer(Modifier.width(ActionIconGap))
            Crossfade(if (showLabel) label else "", animationSpec = tween(LABEL_MILLIS), label = "navActionLabel", modifier = Modifier.weight(1f, fill = false)) { text ->
                Text(text, style = style, color = ink, maxLines = 1, softWrap = false, overflow = TextOverflow.Clip, modifier = Modifier.clearAndSetSemantics {})
            }
        }
    }
}

@Composable
private fun actionLabelStyle(): TextStyle =
    MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight(650), letterSpacing = 0.sp)

/** "ALLENAMENTO · 18:42" and the exercise to do, or the rest and the set after it; its border breathes. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun LiveWorkoutPill(pill: LivePill, colors: RedesignColors, hazeState: HazeState) {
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
    Row(
        modifier = Modifier
            .widthIn(max = 274.dp)
            .fillMaxWidth()
            .height(FloatingNavBar.ActionHeight)
            .guideCover("livepill")
            .clip(shape)
            .navFrost(hazeState, navFrost(colors))
            .background(colors.accent.copy(alpha = if (colors.dark) 0.18f else 0.12f))
            .drawWithContent {
                drawContent()
                // The accent ring from 1 to 2 dp, all inside the shape
                val ring = lerp(1f, 2f, breath?.value ?: 0f).dp.toPx()
                drawRoundRect(
                    color = colors.accent.copy(alpha = lerp(0.55f, 1f, breath?.value ?: 0f)),
                    topLeft = Offset(ring / 2, ring / 2),
                    size = Size(size.width - ring, size.height - ring),
                    cornerRadius = CornerRadius((size.height - ring) / 2),
                    style = Stroke(ring)
                )
            }
            .clickable(role = Role.Button, onClickLabel = back) { pill.onOpen() }
            .padding(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // The number that matters: the time left, or the set to do over how many
        Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
            val progress = when {
                timed && ui.totalSeconds > 0 -> if (resting) 1f - ui.seconds.toFloat() / ui.totalSeconds else ui.seconds.toFloat() / ui.totalSeconds
                next != null && next.setsInExercise > 0 -> (next.setNumber - 1f) / next.setsInExercise
                else -> 0f
            }.coerceIn(0f, 1f)
            if (colors.material) {
                val stroke = with(LocalDensity.current) { Stroke(3.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round) }
                CircularWavyProgressIndicator(
                    progress = { progress }, modifier = Modifier.size(36.dp), color = colors.accent, trackColor = colors.track,
                    stroke = stroke, trackStroke = stroke, gapSize = 2.dp, wavelength = 10.dp, waveSpeed = 0.dp,
                    amplitude = { p -> if (p <= 0.02f || p >= 0.98f) 0f else 1f }
                )
            }
            when {
                timed -> PillNumber(clockText(ui.seconds), "", colors, small = colors.material)
                next != null -> PillNumber(next.setNumber.toString(), "/${next.setsInExercise}", colors, small = colors.material)
                else -> PillNumber((ui.elapsedMinutes).toString(), "'", colors, small = colors.material)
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
                        fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight(650), fontFeatureSettings = "tnum",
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
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight(650), letterSpacing = 0.sp),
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
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(if (skip) colors.done else colors.action)
                    .clickable(role = Role.Button) {
                        if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        if (token != null) pill.onSetDone(token) else pill.onSkipRest()
                    }
                    .semantics { contentDescription = label },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (skip) Icons.Rounded.SkipNext else Icons.Rounded.Check, contentDescription = null,
                    tint = if (skip) colors.onDone else colors.onAction, modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun PillNumber(main: String, rest: String, colors: RedesignColors, small: Boolean) {
    val long = main.length > 3
    val size = if (small) (if (long) 9 else 11) else if (long) 14 else 20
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
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, lineHeight = 11.sp, fontWeight = FontWeight(600), letterSpacing = (-0.3).sp),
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
