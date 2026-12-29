package com.emanuel5014.trainable.ui.screens.workout

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.emanuel5014.trainable.data.ExerciseTranslations
import com.emanuel5014.trainable.data.model.GlassPart
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.finish
import com.emanuel5014.trainable.sharedui.resources.next_exercise_btn
import com.emanuel5014.trainable.sharedui.resources.previous_exercise_btn
import com.emanuel5014.trainable.sharedui.resources.workout_move_on_to
import com.emanuel5014.trainable.ui.glass.surfaceGlass
import com.emanuel5014.trainable.ui.guide.GuideTip
import com.emanuel5014.trainable.ui.guide.guideAnchor
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.openRing
import com.emanuel5014.trainable.ui.redesign.redesignButton
import com.emanuel5014.trainable.ui.redesign.rememberBreath
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.screens.onboarding.rememberReduceMotion
import com.emanuel5014.trainable.ui.theme.LocalGlassSettings
import kotlin.math.pow
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

/** How loud the way to the next exercise is: quiet while sets are left to do, the main action once the exercise is done. */
enum class HubNavEmphasis { Tonal, Filled }

/** How much of the row each of the two ways takes, and the space that is never theirs. */
private const val PillShare = 0.42f
private val PillGap = 10.dp
private val PillHeight = 46.dp

/** What one of the buttons says, and at which exercise of the workout ([position]): which way the words move follows from it. */
private data class NavFace(val label: String?, val name: String, val position: Int)

/**
 * The way to the previous and next exercise (or to finishing the workout after the last one) in the bottom hub.
 * [previousName] and [nextName] are the exercises' own names, translated here. Held, the buttons fill towards their
 * end until the exercise list opens. Moving to the exercise at another [position], the old names go out the way the
 * workout moves and the new ones come in behind them; a button that was not there is born as a circle.
 */
@Composable
fun HubNav(
    emphasis: HubNavEmphasis,
    previousName: String?,
    nextName: String?,
    isLast: Boolean,
    languageCode: String,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
    position: Int = 0
) {
    val colors = rememberRedesignColors()
    val moved = remember { intArrayOf(position, 1) }
    if (moved[0] != position) {
        moved[1] = if (position > moved[0]) 1 else -1
        moved[0] = position
    }
    val forward = moved[1] > 0
    val previous = previousName?.let { NavFace(stringResource(Res.string.previous_exercise_btn), ExerciseTranslations.translate(it, languageCode), position) }
    val next = when {
        isLast -> NavFace(null, stringResource(Res.string.finish), position)
        nextName != null -> NavFace(stringResource(Res.string.next_exercise_btn), ExerciseTranslations.translate(nextName, languageCode), position)
        else -> null
    }
    // The guide rings the buttons that are there: the row when it has both, the only one otherwise
    val anchor = Modifier.guideAnchor(GuideTip.WorkoutNav, enabled = previousName != null || nextName != null)
    val both = previous != null && next != null
    BoxWithConstraints(
        modifier = modifier.fillMaxWidth().holdForExerciseOverview().then(if (both) anchor else Modifier)
            .padding(horizontal = 4.dp)
    ) {
        val pill = (maxWidth - PillGap) * PillShare
        // The wave starts from the button the names come from
        NavPill(
            previous, pill, towardsEnd = false, forward, if (forward) 70 else 0, colors,
            Modifier.align(Alignment.CenterStart).then(if (!both && previous != null) anchor else Modifier), onClick = onPrevious
        )
        NavPill(
            next, pill, towardsEnd = true, forward, if (forward) 0 else 70, colors,
            Modifier.align(Alignment.CenterEnd).then(if (!both && next != null) anchor else Modifier),
            filled = emphasis == HubNavEmphasis.Filled && !isLast, finish = isLast, onClick = if (isLast) onFinish else onNext
        )
    }
}

/** One way out of the exercise: a small label with its arrow over the name of where it goes. */
@Composable
private fun NavPill(
    face: NavFace?,
    width: Dp,
    towardsEnd: Boolean,
    /** The workout is moving on, not back. */
    forward: Boolean,
    lag: Int,
    colors: RedesignColors,
    modifier: Modifier,
    filled: Boolean = false,
    /** Ends the workout: red, with an edge that breathes to be seen. */
    finish: Boolean = false,
    onClick: () -> Unit
) {
    val last = remember { arrayOfNulls<NavFace>(1) }
    if (face != null) last[0] = face
    // Born as a circle that opens into a pill; it goes away the other way round
    val still = rememberReduceMotion()
    val life = remember { Animatable(if (face != null) 1f else 0f) }
    LaunchedEffect(face != null) {
        val to = if (face != null) 1f else 0f
        if (still) life.snapTo(to)
        else life.animateTo(to, if (face != null) tween(560, easing = RedesignMotion.Smooth) else tween(420, easing = RedesignMotion.Leave))
    }
    val shown = last[0] ?: return
    if (face == null && life.value == 0f) return
    // The name changes hands: the pill stretches towards the middle and comes back
    val stretch = remember { Animatable(0f) }
    var told by remember { mutableStateOf(shown.name) }
    LaunchedEffect(shown.name) {
        if (told == shown.name) return@LaunchedEffect
        told = shown.name
        if (still) return@LaunchedEffect
        stretch.animateTo(1f, tween(140, lag, RedesignMotion.Open))
        stretch.animateTo(0f, tween(340, easing = RedesignMotion.Smooth))
    }

    val step = with(LocalDensity.current) { 22.dp.roundToPx() }
    val glass = !filled && LocalGlassSettings.current.isOn(GlassPart.WorkoutNav)
    val red = MaterialTheme.colorScheme.error
    val (line, tint) = colors.openRing()
    val body by animateColorAsState(
        when {
            filled -> colors.action
            finish -> red.copy(alpha = if (colors.dark) 0.16f else 0.10f)
            else -> tint
        }, tween(ColorMillis, easing = RedesignMotion.Fade), label = "navBody"
    )
    val ink by animateColorAsState(
        if (finish) red else if (filled) colors.onAction else colors.on, tween(ColorMillis, easing = RedesignMotion.Fade), label = "navInk"
    )
    val breath = if (finish) rememberBreath() else null
    val edge = if (finish || filled) null else BorderStroke(1.dp, line)
    val fill = rememberHoldFill(towardsEnd, color = if (filled) ink.copy(alpha = 0.28f) else quietHoldFillColor(glass))
    Box(
        modifier
            .layout { measurable, _ ->
                val t = life.value
                val height = PillHeight.roundToPx()
                val wide = (width + 12.dp * stretch.value).roundToPx()
                val open = ((t - CircleUntil) / (1f - CircleUntil)).coerceIn(0f, 1f)
                val placeable = measurable.measure(Constraints.fixedWidth(lerp(height, wide, open)).copy(minHeight = height))
                val full = width.roundToPx()
                layout(full, placeable.height) {
                    placeable.placeWithLayer(if (towardsEnd) full - placeable.width else 0, 0) {
                        val round = (t / CircleUntil).coerceIn(0f, 1f)
                        alpha = round
                        scaleX = lerp(0.4f, 1f, round)
                        scaleY = scaleX
                    }
                }
            }
            .then(if (glass) Modifier.surfaceGlass(GlassPart.WorkoutNav) else Modifier)
            .redesignButton(CircleShape, body, edge.takeIf { !glass }, onClick = onClick)
            // The glass keeps its shape under the finger, and so does the line on it
            .then(if (glass && edge != null) Modifier.border(edge, CircleShape) else Modifier)
            .holdFill(fill)
            .then(if (finish) Modifier.breathingEdge(red) { breath?.value } else Modifier)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier.graphicsLayer {
                val words = ((life.value - 0.45f) / 0.55f).coerceIn(0f, 1f)
                alpha = words
                translationX = (1f - words) * 14.dp.toPx() * if (forward) 1f else -1f
            }
        ) {
            AnimatedContent(shown, contentKey = { it.label }, transitionSpec = { changeHands(forward, lag, step) }, contentAlignment = Alignment.Center, label = "navFace") { now ->
                if (now.label == null) Box(contentAlignment = Alignment.CenterEnd) {
                    Text(now.name, Modifier.padding(horizontal = 24.dp), fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.ExtraBold, color = ink, maxLines = 1)
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = ink, modifier = Modifier.size(18.dp))
                } else Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    NavLabel(now.label, towardsEnd, if (filled) ink.copy(alpha = 0.7f) else if (colors.material) colors.accent else colors.onVariant)
                    AnimatedContent(now, contentKey = { it.name }, transitionSpec = { changeHands(forward, lag, step) }, contentAlignment = Alignment.Center, label = "navName") {
                        SwayingName(it.name, ink)
                    }
                }
            }
        }
    }
}

private const val ColorMillis = 500
/** The part of its birth a button spends as a circle. */
private const val CircleUntil = 0.32f

/** The old words go out the way the workout moves, the new ones follow them in. */
private fun changeHands(forward: Boolean, lag: Int, step: Int): ContentTransform {
    val way = if (forward) 1 else -1
    return ContentTransform(
        slideInHorizontally(tween(340, lag + 90, RedesignMotion.Smooth)) { step * way } + fadeIn(tween(340, lag + 90, RedesignMotion.Smooth)),
        slideOutHorizontally(tween(220, lag, RedesignMotion.Close)) { -step * way } + fadeOut(tween(220, lag, RedesignMotion.Close)),
        sizeTransform = SizeTransform(clip = false) { _, _ -> tween(0) }
    )
}

/** The word over the name, in its middle: the arrow has no part in where the middle is. */
@Composable
private fun NavLabel(label: String, towardsEnd: Boolean, ink: Color) = Box(contentAlignment = if (towardsEnd) Alignment.CenterEnd else Alignment.CenterStart) {
    Text(label, Modifier.padding(horizontal = 15.dp), fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.2.sp, color = ink, maxLines = 1, softWrap = false)
    Icon(
        if (towardsEnd) Icons.AutoMirrored.Rounded.KeyboardArrowRight else Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null, tint = ink,
        modifier = Modifier.size(15.dp)
    )
}

/** A name on one line; one that does not fit goes slowly to its end and back, its edges fading. */
@Composable
private fun SwayingName(name: String, ink: Color) {
    var over by remember(name) { mutableIntStateOf(0) }
    val sway = remember(name) { Animatable(0f) }
    val still = rememberReduceMotion()
    LaunchedEffect(name, over > 0) {
        if (over <= 0 || still) return@LaunchedEffect
        while (true) {
            delay(SwayRest)
            sway.animateTo(1f, tween(SwayMillis, easing = EaseInOut))
            delay(SwayRest)
            sway.animateTo(0f, tween(SwayMillis, easing = EaseInOut))
        }
    }
    Text(
        name, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.ExtraBold, color = ink, maxLines = 1, softWrap = false,
        modifier = Modifier
            .then(if (over > 0) Modifier.fadingSides() else Modifier)
            .layout { measurable, constraints ->
                val text = measurable.measure(Constraints())
                val room = minOf(text.width, constraints.maxWidth)
                over = text.width - room
                val edge = if (over > 0) SideFade.roundToPx() else 0
                layout(room, text.height) { text.placeWithLayer(0, 0) { translationX = edge - sway.value * (over + edge * 2) } }
            }
    )
}

private val SideFade = 8.dp
private const val SwayRest = 1_800L
private const val SwayMillis = 2_200

private fun Modifier.fadingSides() = graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
    drawContent()
    val edge = SideFade.toPx() / size.width
    drawRect(Brush.horizontalGradient(0f to Color.Transparent, edge to Color.Black, 1f - edge to Color.Black, 1f to Color.Transparent), blendMode = BlendMode.DstIn)
}

/** A thin line around a pill in [color] that grows and lights up with each breath; null when it must stay still. */
internal fun Modifier.breathingEdge(color: Color, breath: () -> Float?): Modifier = drawWithContent {
    drawContent()
    val now = breath()
    val t = now?.let { EaseInOut.transform(it) }
    val width = (if (t == null) 1.5f else 1f + t).dp.toPx()
    drawRoundRect(
        color.copy(alpha = if (t == null) 0.8f else 0.45f + 0.55f * t), Offset(width / 2, width / 2), Size(size.width - width, size.height - width),
        CornerRadius((size.height - width) / 2), Stroke(width)
    )
}

/**
 * Over the strip of a finished exercise that still rests: straight on to the next exercise with something left to do
 * ([name], null when there is none to offer). It opens from a circle, and closes back into it as the hub opens
 * ([expansion]) under the finger.
 */
@Composable
fun MoveOnPill(name: String?, languageCode: String, expansion: () -> Float, colors: RedesignColors, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val offered by animateFloatAsState(
        if (name != null) 1f else 0f, if (name != null) tween(MoveOnOpens, 120, RedesignMotion.spatial(colors.material)) else tween(RedesignMotion.OPEN, easing = RedesignMotion.Leave),
        label = "moveOn"
    )
    val last = remember { arrayOfNulls<String>(1) }
    if (name != null) last[0] = name
    val shown = last[0] ?: return
    /** 0 open, 1 gone: the words first, then the pill closes to a circle, and the circle shrinks. */
    fun closing(): Float = maxOf(1f - offered, expansion().let { if (it <= 0.001f) 0f else 0.18f + 0.82f * it.pow(0.45f) })
    val gone by remember { derivedStateOf { closing() >= 1f } }
    if (gone) return
    val glass = LocalGlassSettings.current.isOn(GlassPart.WorkoutNav)
    val breath = rememberBreath()
    Box(
        modifier
            .graphicsLayer {
                val c = closing()
                scaleX = 1f - 0.6f * ((c - 0.35f) / 0.5f).coerceIn(0f, 1f)
                scaleY = scaleX
                alpha = 1f - ((c - 0.45f) / 0.55f).coerceIn(0f, 1f).pow(0.5f)
            }
            .then(if (glass) Modifier.surfaceGlass(GlassPart.WorkoutNav) else Modifier.background(colors.cardHigh, CircleShape))
            .background(Brush.linearGradient(listOf(colors.accent.copy(alpha = 0.20f), colors.accent.copy(alpha = 0.10f))), CircleShape)
            .redesignButton(CircleShape, enabled = name != null, onClick = onClick)
            .breathingEdge(colors.accent) { breath?.value }
            .clip(CircleShape)
            .heightIn(min = 48.dp),
        contentAlignment = Alignment.CenterEnd
    ) {
        Text(
            stringResource(Res.string.workout_move_on_to, ExerciseTranslations.translate(shown, languageCode)),
            fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.ExtraBold, color = colors.accent, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.layout { measurable, constraints ->
                val c = closing()
                val open = 1f - (c / 0.5f).coerceIn(0f, 1f)
                val text = measurable.measure(constraints.copy(minWidth = 0, maxWidth = (constraints.maxWidth - 80.dp.roundToPx()).coerceAtLeast(0)))
                val width = lerp(48.dp.roundToPx(), text.width + 80.dp.roundToPx(), open)
                // It stays beside the arrow, and the pill uncovers it
                layout(width, text.height) {
                    text.placeWithLayer(width - 40.dp.roundToPx() - text.width, 0) { alpha = 1f - (c / 0.22f).coerceIn(0f, 1f) }
                }
            }
        )
        Icon(
            Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = colors.accent, modifier = Modifier.padding(end = 14.dp).size(20.dp)
        )
    }
}

private const val MoveOnOpens = 420
