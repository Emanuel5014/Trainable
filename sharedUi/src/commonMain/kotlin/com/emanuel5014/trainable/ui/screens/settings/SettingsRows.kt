package com.emanuel5014.trainable.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowOutward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.model.GlassPart
import com.emanuel5014.trainable.ui.glass.LocalPlatformGlass
import com.emanuel5014.trainable.ui.redesign.RedesignCard
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignMenu
import com.emanuel5014.trainable.ui.redesign.RedesignMenuAction
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.RedesignSlider
import com.emanuel5014.trainable.ui.redesign.RedesignToggle
import com.emanuel5014.trainable.ui.redesign.SectionLook
import com.emanuel5014.trainable.ui.redesign.pivotItem
import com.emanuel5014.trainable.ui.redesign.pressShrink
import com.emanuel5014.trainable.ui.redesign.redesignPress
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.redesign.rememberRedesignPress
import com.emanuel5014.trainable.ui.theme.LocalGlassSettings
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map

/** The look of the settings page the rows are on, so the platform's own rows need not be handed its colours. */
val LocalSettingsLook = staticCompositionLocalOf<SectionLook?> { null }

/** The colours of what lies on a settings page; the theme's own outside one. */
@Composable
fun settingsColors(): RedesignColors = LocalSettingsLook.current?.colors ?: rememberRedesignColors()

/** From the edge of a card to its content, and to the text of a row with an icon. */
internal val RowInset = 12.dp
internal val RowTextInset = 56.dp

/** A named group of cards of a settings page. */
@Composable
fun SettingsGroup(title: String?, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().pivotItem()) {
        if (title != null) SettingsLabel(title, Modifier.padding(bottom = 8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}

/** The small line over a card, written on the page. */
@Composable
fun SettingsLabel(text: String, modifier: Modifier = Modifier) {
    val look = LocalSettingsLook.current
    val colors = settingsColors()
    Text(
        text, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold,
        color = if (colors.material && !colors.drawn) colors.accent else look?.note ?: colors.onVariant,
        modifier = modifier.padding(horizontal = 4.dp).semantics { heading() }
    )
}

/** A line of explanation written on the page, under a card. */
@Composable
fun SettingsNote(text: String, modifier: Modifier = Modifier) {
    val look = LocalSettingsLook.current
    Text(
        text, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium,
        color = look?.note ?: settingsColors().onVariant, modifier = modifier.padding(horizontal = 4.dp)
    )
}

/** A card of rows, with a line between two of them that starts at their text ([inset]). */
@Composable
fun SettingsCard(modifier: Modifier = Modifier, inset: Dp = RowTextInset, content: @Composable () -> Unit) {
    RedesignCard(
        body = settingsColors().cardHigh, modifier = modifier.fillMaxWidth(), radius = 28.dp, contentPadding = PaddingValues(0.dp)
    ) { SeparatedRows(inset = inset, content = content) }
}

/** A card that holds something else than rows. */
@Composable
fun SettingsPanel(modifier: Modifier = Modifier, spacing: Dp = 12.dp, content: @Composable ColumnScope.() -> Unit) {
    RedesignCard(body = settingsColors().cardHigh, modifier = modifier.fillMaxWidth(), radius = 28.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing), content = content)
    }
}

/**
 * One row under the other, and a hairline from [inset] to the edge between two that take room: a row that opens or
 * closes brings its line with it.
 */
@Composable
fun SeparatedRows(
    modifier: Modifier = Modifier,
    inset: Dp = RowTextInset,
    color: Color = settingsColors().separator,
    content: @Composable () -> Unit
) {
    var lines by remember { mutableStateOf(emptyList<Int>()) }
    Layout(
        content = content,
        modifier = modifier.fillMaxWidth().drawWithContent {
            drawContent()
            val start = inset.toPx()
            lines.forEach { drawRect(color, Offset(start, it.toFloat()), Size(size.width - start, 1.dp.toPx())) }
        }
    ) { measurables, constraints ->
        val rows = measurables.map { it.measure(constraints.copy(minHeight = 0)) }
        val shown = rows.filter { it.height > 0 }
        lines = shown.dropLast(1).runningFold(0) { y, row -> y + row.height }.drop(1)
        layout(constraints.maxWidth, rows.sumOf { it.height }) {
            var y = 0
            rows.forEach { it.placeRelative(0, y); y += it.height }
        }
    }
}

/** Rows that belong to the one above and show only while it is on. */
@Composable
fun SettingsReveal(visible: Boolean, inset: Dp = RowTextInset, content: @Composable () -> Unit) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(RedesignMotion.OPEN)) + expandVertically(tween(RedesignMotion.OPEN, easing = RedesignMotion.Smooth)),
        exit = fadeOut(tween(RedesignMotion.CLOSE)) + shrinkVertically(tween(RedesignMotion.CLOSE, easing = RedesignMotion.Smooth))
    ) { SeparatedRows(inset = inset, content = content) }
}

/** A row with the ones it turns on under it, as one: no line between them. */
@Composable
fun SettingsNest(open: Boolean, parent: @Composable () -> Unit, children: @Composable ColumnScope.() -> Unit) = Column(Modifier.fillMaxWidth()) {
    parent()
    AnimatedVisibility(
        visible = open,
        enter = fadeIn(tween(RedesignMotion.OPEN)) + expandVertically(tween(RedesignMotion.OPEN, easing = RedesignMotion.Smooth)),
        exit = fadeOut(tween(RedesignMotion.CLOSE)) + shrinkVertically(tween(RedesignMotion.CLOSE, easing = RedesignMotion.Smooth))
    ) { Column(Modifier.fillMaxWidth(), content = children) }
}

/** The round mark at the start of a row. */
@Composable
internal fun RowIcon(painter: Painter, danger: Boolean = false, body: Color? = null, ink: Color? = null) {
    val colors = settingsColors()
    val red = MaterialTheme.colorScheme.error
    Box(
        Modifier.size(32.dp).background(body ?: if (danger) red.copy(alpha = 0.18f) else colors.pick, CircleShape),
        contentAlignment = Alignment.Center
    ) { Icon(painter, contentDescription = null, tint = ink ?: if (danger) red else colors.onPick, modifier = Modifier.size(19.dp)) }
}

/**
 * The frame of every row: the mark, the name with what it does under it, what is at the right ([trailing]) and what is
 * too wide for it ([below]), which starts at the text unless [belowWide]. [touch] is the whole row's own gesture.
 */
@Composable
private fun RowFrame(
    title: String,
    /** The parts of the title a search has found. */
    marks: List<IntRange> = emptyList(),
    touch: Modifier,
    mark: (@Composable () -> Unit)?,
    description: String?,
    /** What is wrong, in red. */
    warning: Boolean,
    danger: Boolean,
    enabled: Boolean,
    belowWide: Boolean,
    nested: Boolean,
    trailing: (@Composable () -> Unit)?,
    below: (@Composable ColumnScope.() -> Unit)?
) {
    val colors = settingsColors()
    // Without a mark the text starts at the edge, or under the text of the row it belongs to
    val bare = if (nested) RowTextInset else 16.dp
    Column(touch.fillMaxWidth().alpha(if (enabled) 1f else 0.4f)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = if (below == null) 56.dp else 0.dp)
                .padding(start = if (mark == null) bare else RowInset, end = RowInset, top = 10.dp, bottom = if (below == null) 10.dp else 6.dp),
            horizontalArrangement = Arrangement.spacedBy(RowInset),
            // A name alone sits in the middle of its mark; with lines under it the two start together
            verticalAlignment = if (description == null) Alignment.CenterVertically else Alignment.Top
        ) {
            if (mark != null) Box(Modifier.padding(top = 2.dp)) { mark() }
            Column(Modifier.weight(1f)) {
                Text(
                    if (marks.isEmpty()) AnnotatedString(title) else marked(title, marks, colors),
                    fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = if (danger) MaterialTheme.colorScheme.error else colors.on
                )
                if (description != null) Text(
                    description, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium,
                    color = if (warning) MaterialTheme.colorScheme.error else colors.onVariant
                )
            }
            if (trailing != null) Box(Modifier.padding(top = 2.dp).heightIn(min = 32.dp), contentAlignment = Alignment.Center) { trailing() }
        }
        if (below != null) Column(
            modifier = Modifier.fillMaxWidth()
                .padding(start = if (belowWide) 0.dp else if (mark == null) bare else RowTextInset, end = if (belowWide) 0.dp else RowInset, bottom = 12.dp),
            content = below
        )
    }
}

/** What was found stands out by its ground too: in a monochrome theme the accent is the colour of the text. */
private fun marked(title: String, marks: List<IntRange>, colors: RedesignColors) = AnnotatedString(
    title, marks.map { AnnotatedString.Range(SpanStyle(color = colors.accent, background = colors.accent.copy(alpha = 0.16f)), it.first, it.last + 1) }
)

/** A row of a [SettingsCard]: something to open when there is [onClick], otherwise the name of the control it holds. */
@Composable
fun SettingsRow(
    title: String,
    modifier: Modifier = Modifier,
    danger: Boolean = false,
    icon: ImageVector? = null,
    painter: Painter? = icon?.let { rememberVectorPainter(it) },
    /** Something else than an icon before the name: a letter, a colour. */
    mark: (@Composable () -> Unit)? = painter?.let { { RowIcon(it, danger) } },
    description: String? = null,
    enabled: Boolean = true,
    busy: Boolean = false,
    /** Opens something outside the app. */
    external: Boolean = false,
    belowWide: Boolean = false,
    /** Has no mark and starts at the text of the row it belongs to. */
    nested: Boolean = false,
    /** The parts of the title a search has found. */
    marks: List<IntRange> = emptyList(),
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    below: (@Composable ColumnScope.() -> Unit)? = null
) {
    val colors = settingsColors()
    RowFrame(
        title = title, marks = marks,
        touch = if (onClick == null) modifier else modifier.redesignPress(enabled = enabled && !busy, role = Role.Button, onClick = onClick),
        mark = mark, description = description, warning = false, danger = danger, enabled = enabled, belowWide = belowWide, nested = nested,
        trailing = when {
            busy -> { { CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = colors.accent) } }
            trailing != null -> trailing
            external -> { { Icon(Icons.Rounded.ArrowOutward, contentDescription = null, tint = colors.onVariant, modifier = Modifier.size(20.dp)) } }
            else -> null
        },
        below = below
    )
}

/** A row that is on or off: all of it is the switch. */
@Composable
fun SettingsToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    painter: Painter? = icon?.let { rememberVectorPainter(it) },
    description: String? = null,
    enabled: Boolean = true,
    nested: Boolean = false
) {
    val colors = settingsColors()
    val press = rememberRedesignPress()
    // The glass switch can also be dragged: it keeps its own gesture
    val glass = enabled && LocalGlassSettings.current.isOn(GlassPart.Switches) && LocalPlatformGlass.current.hasGlassToggle
    RowFrame(
        title = title,
        touch = modifier.toggleable(
            checked, interactionSource = press.interaction, indication = null, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange
        ),
        mark = painter?.let { { RowIcon(it) } }, description = description, warning = false, danger = false, enabled = enabled, belowWide = false, nested = nested,
        trailing = { RedesignToggle(checked, colors, press = press, onCheckedChange = if (glass) onCheckedChange else null) },
        below = null
    )
}

/** A value at the right of its name. */
@Composable
internal fun RowValue(text: String) {
    val colors = settingsColors()
    Text(text, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.ExtraBold, color = colors.accent, maxLines = 1)
}

/** A part of something, slid to; it is kept once the finger leaves. [label] writes the value. */
@Composable
fun SettingsSliderRow(
    title: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    label: (Float) -> String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    description: String? = null,
    range: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    enabled: Boolean = true,
    nested: Boolean = false,
    /** The value under the finger, for what shows it at once. */
    onSlide: (Float) -> Unit = {}
) {
    val colors = settingsColors()
    var dragged by remember { mutableStateOf<Float?>(null) }
    // The value written comes back a few frames later: until then the knob stays where the finger left it
    LaunchedEffect(value) { dragged = null }
    val shown = dragged ?: value
    SettingsRow(
        title, modifier, icon = icon, description = description, enabled = enabled, nested = nested, trailing = { RowValue(label(shown)) }
    ) {
        RedesignSlider(
            value = shown, onValueChange = { dragged = it; onSlide(it) }, colors = colors, range = range, steps = steps, enabled = enabled,
            modifier = Modifier.semantics { contentDescription = title; stateDescription = label(shown) },
            onFinished = { dragged?.let(onValueChange) }
        )
    }
}

/** Two or three short choices at the right of a row (kg or lb); [spoken] is what a screen reader says for each. */
@Composable
fun <T> SettingsMiniSwitch(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit, spoken: List<String>? = null) {
    val colors = settingsColors()
    Row(
        Modifier.background(colors.track, CircleShape).padding(2.dp).selectableGroup(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEachIndexed { index, (value, label) ->
            val on = value == selected
            val press = rememberRedesignPress()
            val at by animateFloatAsState(if (on) 1f else 0f, tween(RedesignMotion.OPEN, easing = RedesignMotion.Smooth), label = "mini")
            Box(
                modifier = Modifier
                    .pressShrink(press)
                    .clip(CircleShape)
                    .background(colors.action.copy(alpha = colors.action.alpha * at))
                    .selectable(on, press.interaction, null, role = Role.RadioButton) { onSelect(value) }
                    .then(if (spoken == null) Modifier else Modifier.semantics { contentDescription = spoken[index] })
                    .widthIn(min = 42.dp)
                    .heightIn(min = 30.dp)
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label, fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold,
                    color = if (on) colors.onAction else colors.onVariant, maxLines = 1
                )
            }
        }
    }
}

/** One of several in a list: the dot at the right says which. */
@Composable
fun SettingsChoiceRow(
    title: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    description: String? = null,
    enabled: Boolean = true,
    /** The description says what is wrong with it. */
    warning: Boolean = false,
    /** More than one of them can be on. */
    several: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    val colors = settingsColors()
    val press = rememberRedesignPress()
    val role = if (several) Role.Checkbox else Role.RadioButton
    RowFrame(
        title = title,
        touch = modifier.selectable(selected, press.interaction, null, enabled = enabled, role = role, onClick = onClick),
        mark = icon?.let { { RowIcon(rememberVectorPainter(it)) } }, description = description, warning = warning, danger = false, enabled = enabled, belowWide = false, nested = false,
        trailing = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ChoiceDot(selected, colors)
                trailing?.invoke()
            }
        },
        below = null
    )
}

@Composable
internal fun ChoiceDot(selected: Boolean, colors: RedesignColors) {
    val at by animateFloatAsState(if (selected) 1f else 0f, tween(RedesignMotion.OPEN, easing = RedesignMotion.Smooth), label = "dot")
    Box(
        Modifier.size(24.dp).border(2.dp, colors.onVariant.copy(alpha = 0.6f * (1f - at)), CircleShape)
            .background(colors.action.copy(alpha = colors.action.alpha * at), CircleShape),
        contentAlignment = Alignment.Center
    ) { if (selected) Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.onAction, modifier = Modifier.size(16.dp)) }
}

/** The round button at the end of a row that opens what can be done with it. */
@Composable
fun RowMenu(description: String, actions: List<RedesignMenuAction>) {
    val colors = settingsColors()
    var open by remember { mutableStateOf(false) }
    Box {
        Box(
            Modifier.size(40.dp).redesignPress(role = Role.Button) { open = true }.padding(4.dp).background(colors.track, CircleShape),
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Rounded.MoreVert, contentDescription = description, tint = colors.on, modifier = Modifier.size(18.dp)) }
        RedesignMenu(open, onDismiss = { open = false }, actions)
    }
}

/** A small action written at the right of a row or at the foot of a card. */
@Composable
fun SettingsTextAction(label: String, modifier: Modifier = Modifier, danger: Boolean = false, enabled: Boolean = true, onClick: () -> Unit) {
    val colors = settingsColors()
    Box(
        modifier.clip(CircleShape).redesignPress(enabled = enabled, role = Role.Button, onClick = onClick).heightIn(min = 40.dp).padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label, fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold,
            color = (if (danger) MaterialTheme.colorScheme.error else colors.accent).let { if (enabled) it else it.copy(alpha = 0.4f) },
            maxLines = 1, overflow = TextOverflow.Ellipsis
        )
    }
}
