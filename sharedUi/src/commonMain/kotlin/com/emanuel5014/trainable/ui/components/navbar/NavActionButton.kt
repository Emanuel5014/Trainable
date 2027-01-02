package com.emanuel5014.trainable.ui.components

import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardOptions
import com.emanuel5014.trainable.ui.redesign.DialogButtons
import com.emanuel5014.trainable.ui.redesign.RedesignField
import com.emanuel5014.trainable.ui.redesign.SheetTitle
import com.emanuel5014.trainable.ui.redesign.pillOrigin
import com.emanuel5014.trainable.ui.redesign.PillWindow
import com.emanuel5014.trainable.ui.redesign.PillOrigin
import com.emanuel5014.trainable.ui.redesign.sheetBody
import dev.chrisbanes.haze.HazeState
import androidx.compose.ui.unit.Dp
import androidx.compose.runtime.Immutable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.drawText
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.runtime.SideEffect
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.runtime.DisposableEffect
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import com.emanuel5014.trainable.ui.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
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
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.emanuel5014.trainable.ui.glass.LocalPlatformGlass
import com.emanuel5014.trainable.ui.glass.actionGlass
import com.emanuel5014.trainable.ui.redesign.PivotMath
import com.emanuel5014.trainable.ui.redesign.PillWindowPlace
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.pressShrink
import com.emanuel5014.trainable.ui.redesign.sheet
import com.emanuel5014.trainable.ui.redesign.redesignClick
import com.emanuel5014.trainable.ui.redesign.redesignPress
import com.emanuel5014.trainable.ui.redesign.rememberRedesignPress
import com.emanuel5014.trainable.ui.screens.onboarding.rememberReduceMotion
import com.emanuel5014.trainable.ui.components.LocalHapticsSetting
import kotlin.math.roundToInt

private val LabelPadding = FloatingNavBar.ActionPadding
private val IconSize = FloatingNavBar.ActionIcon
private val IconGap = 8.dp

/** What the button says; null in a section without an action. */
internal data class ButtonFace(val icon: ImageVector, val label: String, val showLabel: Boolean)

/**
 * The one button of the app as the sections change under it: it stays where it is and only its width and its words
 * change. Where there is nothing to do it closes into a circle and goes; coming back the circle opens again.
 */
@Stable
internal class ButtonMotion {
    private enum class Move { None, Change, Leave, Enter }

    var face by mutableStateOf<ButtonFace?>(null)
        private set

    /** The words that are going away, inside the same button. */
    var old by mutableStateOf<ButtonFace?>(null)
        private set
    private var move by mutableStateOf(Move.None)
    private val time = Animatable(0f)
    private var startWidth = 0f
    private var lastWidth = 0f
    private var startRoom = 0f
    private var lastRoom = 0f

    /** [slides] false: what is beside the button is already in its place when the button comes in. */
    suspend fun go(to: ButtonFace?, reduceMotion: Boolean, slides: Boolean) {
        val from = face
        if (to == from && move != Move.Leave) return
        startWidth = lastWidth
        startRoom = if (from == null && !slides) 1f else lastRoom
        old = from
        if (to != null) face = to
        move = when {
            reduceMotion -> Move.None
            to == null -> Move.Leave
            from == null || move == Move.Leave -> Move.Enter
            else -> Move.Change
        }
        val length = when (move) { Move.None -> 0; Move.Change -> 420; Move.Leave -> 380; Move.Enter -> 520 }
        time.snapTo(0f)
        if (length > 0) time.animateTo(length.toFloat(), tween(length, easing = LinearEasing))
        old = null
        move = Move.None
        if (to == null) {
            face = null
            lastRoom = 0f
        }
    }

    private fun part(length: Float) = RedesignMotion.Enter.transform(PivotMath.part(time.value, 0f, length))

    /** The width now, between a circle of [height] and the [full] one of its words. */
    fun width(full: Float, height: Float): Float = when (move) {
        Move.None -> full
        Move.Change -> lerp(startWidth, full, part(420f))
        Move.Leave -> lerp(startWidth, height, (part(380f) / 0.55f).coerceAtMost(1f))
        Move.Enter -> lerp(height, full, ((part(520f) - 0.35f) / 0.65f).coerceAtLeast(0f))
    }.also { lastWidth = it }

    /**
     * How much of its place in the row the button takes. A round one has the workout's pill beside it, which goes into
     * the place the button leaves, and out of it when the button comes back, along with it and not at the end.
     */
    val room: Float
        get() = when {
            face?.showLabel != false -> 1f
            move == Move.Leave -> startRoom * (1f - RedesignMotion.Smooth.transform(PivotMath.part(time.value, 0f, 380f)))
            move == Move.Enter -> lerp(startRoom, 1f, RedesignMotion.Smooth.transform(PivotMath.part(time.value, 0f, 420f)))
            else -> 1f
        }.also { lastRoom = it }

    /** 1 when it is all there, 0 when it is gone. */
    val presence: Float
        get() = when {
            // Gone before the pill is over it, and back only once the pill has left
            face?.showLabel == false && (move == Move.Leave || startRoom < 1f && move == Move.Enter) -> ((room - 0.6f) / 0.3f).coerceIn(0f, 1f)
            else -> presenceAlone
        }

    private val presenceAlone: Float
        get() = when (move) {
            Move.Leave -> 1f - ((part(380f) - 0.55f) / 0.45f).coerceAtLeast(0f)
            Move.Enter -> (part(520f) / 0.35f).coerceAtMost(1f)
            else -> 1f
        }

    /** How much of the words of [face] can be read. */
    val words: Float
        get() = when (move) {
            Move.None -> 1f
            Move.Change -> LinearOutSlowInEasing.transform(PivotMath.part(time.value, 150f, 240f))
            Move.Enter -> LinearOutSlowInEasing.transform(PivotMath.part(time.value, 260f, 240f))
            Move.Leave -> 1f - PivotMath.part(time.value, 0f, 120f)
        }

    val oldWords: Float get() = if (move == Move.Change) 1f - LinearOutSlowInEasing.transform(PivotMath.part(time.value, 0f, 150f)) else 0f
}

/** How the button is made, for the menu that grows out of it. */
@Immutable
internal data class ButtonLook(val fill: Color, val ink: Color, val height: Dp, val corner: Dp, val icon: Dp)

/** Full colour and round ends in Ritmo, the primary container in Material. */
@Composable
internal fun barButtonLook(colors: RedesignColors): ButtonLook = ButtonLook(
    fill = if (colors.material) MaterialTheme.colorScheme.primaryContainer else colors.action,
    ink = if (colors.material) MaterialTheme.colorScheme.onPrimaryContainer else colors.onAction,
    height = FloatingNavBar.ActionHeight,
    corner = if (colors.material) 16.dp else FloatingNavBar.ActionHeight / 2,
    icon = IconSize
)

/** The words of one face, in the middle of the width they were made for, measured from the right end, which never moves. */
@Composable
private fun FaceContent(face: ButtonFace, full: Float, ink: Color, style: TextStyle, iconSize: Dp = IconSize, alpha: () -> Float) {
    Row(
        modifier = Modifier
            .layout { measurable, constraints ->
                val placeable = measurable.measure(Constraints(maxHeight = constraints.maxHeight))
                layout(constraints.maxWidth, constraints.maxHeight) {
                    val right = (full - placeable.width) / 2f
                    placeable.place((constraints.maxWidth - right - placeable.width).roundToInt(), (constraints.maxHeight - placeable.height) / 2)
                }
            }
            .graphicsLayer {
                val shown = alpha()
                this.alpha = shown
                val blur = 4.dp.toPx() * (1f - shown)
                renderEffect = if (blur > 0.2f && shown > 0f) BlurEffect(blur, blur) else null
            }
            .clearAndSetSemantics {},
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(face.icon, contentDescription = null, tint = ink, modifier = Modifier.size(iconSize))
        if (face.showLabel) {
            Spacer(Modifier.width(IconGap))
            Text(face.label, style = style, color = ink, maxLines = 1, softWrap = false, overflow = TextOverflow.Visible)
        }
    }
}

@Composable
private fun buttonStyle(): TextStyle =
    MaterialTheme.typography.labelLarge.copy(fontSize = FloatingNavBar.ActionText, lineHeight = 22.sp, fontWeight = FontWeight(650), letterSpacing = 0.sp)

/**
 * 56 high, as wide as its words: full colour in Ritmo, the primary container in Material. [target] null sends it away.
 * [gap] is what it keeps free before it, and goes with it.
 */
@Composable
internal fun NavActionButton(
    target: ButtonFace?,
    colors: RedesignColors,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    gap: Dp = 0.dp,
    /** Whether what is beside it moves over when it comes in: not when the whole row has just come. */
    slides: Boolean = true,
    /** Its width, for the menu that opens out of it. */
    onWidth: (Float) -> Unit = {}
) {
    val motion = remember { ButtonMotion() }
    val still = rememberReduceMotion()
    LaunchedEffect(target, still) { motion.go(target, still, slides) }
    val face = motion.face ?: return

    val haptic = LocalHapticFeedback.current
    val hapticEnabled by LocalHapticsSetting.current.collectAsState(initial = true)
    val press = rememberRedesignPress()
    val style = buttonStyle()
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val height = FloatingNavBar.ActionHeight
    fun full(of: ButtonFace): Float = with(density) {
        if (!of.showLabel) height.toPx()
        else (LabelPadding * 2 + IconSize + IconGap).toPx() + measurer.measure(of.label, style, maxLines = 1, softWrap = false).size.width
    }
    val wide = remember(face, style, density) { full(face) }
    val old = motion.old
    val oldWide = remember(old, style, density) { old?.let { full(it) } ?: 0f }

    // Material's keeps its corners and only gives way; Ritmo's close up as everywhere
    val look = barButtonLook(colors)
    val corner = if (colors.material) look.corner else press.corner(height.value / 2, round = true, density = 1f).dp
    val fill = look.fill
    val ink = look.ink
    val shape = RoundedCornerShape(corner)
    val icon = rememberVectorPainter(face.icon)
    val label = remember(face, style, density) { measurer.measure(face.label, style, maxLines = 1, softWrap = false) }
    SideEffect {
        NavBarActionManager.buttonCorner = with(density) { corner.toPx() }
        NavBarActionManager.buttonColour = fill
        NavBarActionManager.buttonWords = { alpha ->
            val side = IconSize.toPx()
            val tall = height.toPx()
            val left = if (face.showLabel) LabelPadding.toPx() else (tall - side) / 2
            translate(left, (tall - side) / 2) { with(icon) { draw(Size(side, side), alpha, ColorFilter.tint(ink)) } }
            if (face.showLabel) drawText(label, ink, Offset(left + side + IconGap.toPx(), (tall - label.size.height) / 2), alpha)
        }
    }
    val glass = LocalPlatformGlass.current.rememberNavBarActionSource()
    DisposableEffect(Unit) { onDispose { NavBarActionManager.buttonCoordinates = null } }
    Box(
        Modifier.layout { measurable, constraints ->
            val button = measurable.measure(constraints.copy(minWidth = 0))
            // It keeps to the right edge while its place closes
            val room = ((button.width + gap.toPx()) * motion.room).roundToInt()
            layout(room, button.height) { button.place(room - button.width, 0) }
        }
    ) { Box(
        modifier = modifier
            .onGloballyPositioned { NavBarActionManager.buttonCoordinates = it }
            .graphicsLayer {
                val there = motion.presence * NavBarActionManager.buttonPresence
                alpha = there
                scaleX = lerp(0.4f, 1f, there)
                scaleY = scaleX
            }
            .pressShrink(press)
            .layout { measurable, _ ->
                val w = motion.width(wide, height.toPx()).roundToInt()
                onWidth(w.toFloat())
                val placeable = measurable.measure(Constraints.fixed(w, height.roundToPx()))
                layout(placeable.width, placeable.height) { placeable.place(0, 0) }
            }
            .then(if (glass == null && colors.material) Modifier.shadow(4.dp, shape) else Modifier)
            .actionGlass(glass, fill, cornerRadius = corner)
            .then(if (glass == null) Modifier.background(fill, shape) else Modifier)
            .clip(shape)
            .redesignClick(press, role = Role.Button, enabled = target != null) {
                if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            }
            .semantics(mergeDescendants = true) { contentDescription = face.label }
    ) {
        if (old != null && old != face) key(old) { FaceContent(old, oldWide, ink, style) { motion.oldWords } }
        key(face) { FaceContent(face, wide, ink, style) { motion.words } }
    } }
}

private val MenuWidth = 250.dp

/** With a line under the name of each choice. */
private val MenuDetailWidth = 300.dp

/** The longest words of the languages still fit on a small phone. */
private val MenuMaxWidth = 320.dp
private val MenuRadius = 32.dp
private val MenuRow = 52.dp
private val MenuDetailRow = 64.dp

/**
 * The choices of the button: the button itself grows, from its own corner, into the panel that holds them, and closes
 * back into it. [from] is the width it had.
 */
@Composable
internal fun NavActionMenu(
    open: Boolean,
    items: List<NavBarMenuItem>,
    face: ButtonFace?,
    from: () -> Float,
    colors: RedesignColors,
    /** One was chosen: the menu closes. */
    onClose: () -> Unit,
    /** False from the moment it takes the place of the button to the moment it has given it back. */
    onGone: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    look: ButtonLook = barButtonLook(colors),
    /** The pages behind it, for its frost. */
    hazeState: HazeState? = null
) {
    val still = rememberReduceMotion()
    val grown = remember { Animatable(0f) }
    val content = remember { Animatable(0f) }
    var present by remember { mutableStateOf(false) }
    LaunchedEffect(open) {
        if (open) {
            present = true
            onGone(false)
            if (still) grown.snapTo(1f) else grown.animateTo(1f, tween(RedesignMotion.PAGE, easing = RedesignMotion.spatial(colors.material)))
        } else {
            if (still) grown.snapTo(0f) else grown.animateTo(0f, tween(260, easing = RedesignMotion.Leave))
            present = false
            onGone(true)
        }
    }
    LaunchedEffect(open) {
        if (still) content.snapTo(if (open) 1f else 0f)
        else content.animateTo(if (open) 1f else 0f, tween(if (open) 420 else 160, easing = LinearEasing))
    }
    if (!present || face == null) return

    // The choice that asks for a name, and the menu that becomes its question
    var asking by remember { mutableStateOf<NavBarMenuItem?>(null) }
    val origin = remember { PillOrigin() }
    fun pick(item: NavBarMenuItem) {
        if (item.ask != null) {
            asking = item
            origin.start()
        } else {
            onClose()
            item.onClick()
        }
    }
    asking?.let { item -> item.ask?.let { AskName(origin, item, it, items, colors, onClose) } }

    val button = look.fill
    // The button's colour leaves at once on the way out of it and is back before the panel is a button again
    val tint = remember { Animatable(1f) }
    LaunchedEffect(open) { if (still) tint.snapTo(if (open) 0f else 1f) else tint.animateTo(if (open) 0f else 1f, tween(if (open) 240 else 180)) }
    val colour = tint.value
    val style = buttonStyle()
    val density = LocalDensity.current
    val shape = remember(look.corner) { GrowingShape(look.corner.value) { grown.value } }
    Layout(
        content = {
            MenuRows(items, colors, entrance = { index -> LinearOutSlowInEasing.transform(PivotMath.part(content.value * 420f, 40f * index, 320f)) }, onPick = ::pick)
            FaceContent(face, from(), look.ink, style, look.icon) { colour }
        },
        modifier = modifier
            .pillOrigin(origin)
            .shadow(8.dp, shape)
            .clip(shape)
            .then(if (colors.frosted && hazeState != null) Modifier.navFrost(hazeState, colors.sheetBody) else Modifier.background(colors.sheet))
            .drawWithContent {
                drawRect(button.copy(alpha = button.alpha * colour))
                drawContent()
            }
            .border(0.5.dp, colors.separator, shape)
    ) { measurables, _ ->
        val panel = measurables[0].measure(Constraints())
        val small = Size(from(), look.height.toPx())
        val part = grown.value
        val w = lerp(small.width, panel.width.toFloat(), part).roundToInt().coerceAtLeast(1)
        val h = lerp(small.height, panel.height.toFloat(), part).roundToInt().coerceAtLeast(1)
        val words = measurables[1].measure(Constraints.fixed(w, look.height.roundToPx()))
        layout(w, h) {
            // Both hang from the corner that does not move
            panel.placeWithLayer(w - panel.width, h - panel.height) {
                transformOrigin = TransformOrigin(1f - small.width / 2 / panel.width, 1f - small.height / 2 / panel.height)
                val size = RedesignMotion.Open.transform((content.value * 1.6f).coerceAtMost(1f))
                scaleX = lerp(0.5f, 1f, size)
                scaleY = lerp(0.28f, 1f, size)
            }
            words.place(0, h - words.height)
        }
    }
}

/** The choices, one under the other; [entrance] is how much of each is there. */
@Composable
private fun MenuRows(items: List<NavBarMenuItem>, colors: RedesignColors, entrance: (Int) -> Float, onPick: (NavBarMenuItem) -> Unit) {
    val detailed = items.any { it.detail != null }
    Column(
        Modifier.widthIn(if (detailed) MenuDetailWidth else MenuWidth, MenuMaxWidth).width(IntrinsicSize.Max).padding(vertical = if (detailed) 4.dp else 0.dp)
    ) {
        items.forEachIndexed { index, item ->
            if (index > 0) Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp).height(0.5.dp).background(colors.separator))
            Row(
                modifier = Modifier
                    .graphicsLayer { val shown = entrance(index); alpha = shown; translationY = 16.dp.toPx() * (1f - shown) }
                    .fillMaxWidth()
                    .heightIn(min = if (detailed) MenuDetailRow else MenuRow)
                    .redesignPress(role = Role.Button) { onPick(item) }
                    .padding(horizontal = 18.dp, vertical = if (detailed) 10.dp else 0.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    val type = MaterialTheme.typography.bodyLarge
                    Text(
                        item.label, style = type.copy(fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.SemiBold),
                        color = colors.on, maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    item.detail?.let {
                        Text(
                            it, style = type.copy(fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.sp),
                            color = colors.onVariant, maxLines = 2, overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Icon(item.icon, contentDescription = null, tint = colors.accent, modifier = Modifier.size(if (detailed) 22.dp else 20.dp))
            }
        }
    }
}

/** The choice that wants a name first: the menu opens into the box that asks for it, and is closed back into when it is not given. */
@Composable
private fun AskName(origin: PillOrigin, item: NavBarMenuItem, ask: NavBarAsk, items: List<NavBarMenuItem>, colors: RedesignColors, onDone: () -> Unit) {
    var name by remember(item) { mutableStateOf("") }
    PillWindow(
        origin, colors, radius = MenuRadius, title = ask.title, place = PillWindowPlace.Up,
        face = { MenuRows(items, colors, entrance = { 1f }, onPick = {}) },
        onClosed = { name = "" }
    ) { window ->
        Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 22.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            SheetTitle(item.label, ask.title, colors, Modifier.padding(horizontal = 8.dp))
            RedesignField(
                name, { name = it }, ask.field, colors, labelInside = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done)
            )
            DialogButtons(ask.confirm, colors, onDismiss = { window.close() }, onConfirm = {
                window.leave {
                    onDone()
                    ask.onConfirm(name.trim().ifEmpty { null })
                }
            })
        }
    }
}

/** From the corners of the button to the panel's. */
private class GrowingShape(private val rest: Float, private val grown: () -> Float) : androidx.compose.ui.graphics.Shape {
    override fun createOutline(size: Size, layoutDirection: androidx.compose.ui.unit.LayoutDirection, density: Density) =
        RoundedCornerShape(lerp(rest, MenuRadius.value, grown().coerceIn(0f, 1f)).dp).createOutline(size, layoutDirection, density)
}

/** Hangs from its own bottom right corner, over the page, without taking room where it is. */
internal fun Modifier.hangingMenu(): Modifier = layout { measurable, _ ->
    val panel = measurable.measure(Constraints())
    layout(0, 0) { panel.place(-panel.width, -panel.height) }
}
