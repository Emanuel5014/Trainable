package com.emanuel5014.trainable.ui.redesign

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.model.GlassPart
import com.emanuel5014.trainable.data.model.ScreenBackground
import com.emanuel5014.trainable.data.model.ScreenBackgroundStyle
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.close
import com.emanuel5014.trainable.sharedui.resources.ic_app_logo
import com.emanuel5014.trainable.sharedui.resources.selected
import com.emanuel5014.trainable.ui.glass.CardGlassSource
import com.emanuel5014.trainable.ui.glass.LocalPlatformGlass
import com.emanuel5014.trainable.ui.profile.ProfilePhoto
import com.emanuel5014.trainable.ui.profile.rememberProfilePhoto
import com.emanuel5014.trainable.ui.theme.LocalGlassSettings
import com.emanuel5014.trainable.ui.theme.headerGlass
import com.emanuel5014.trainable.ui.util.uppercaseUi
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock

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
    /** The quiet lines written straight on the page: on a photo the usual grey would get lost. */
    val note: Color get() = if (photo != null) colors.on.copy(alpha = 0.85f) else colors.onVariant
}

/** Material draws nothing behind its tonal cards; the cards frost a copy of the drawing only when there is one. */
@Composable
fun rememberSectionLook(chosen: ScreenBackground): SectionLook {
    val solid = rememberRedesignColors()
    val background = if (solid.material) chosen.copy(style = ScreenBackgroundStyle.None) else chosen
    val glass = LocalPlatformGlass.current
    val lens = glass.rememberCardSource()
    val frost = if (lens == null && background.style != ScreenBackgroundStyle.None) glass.rememberFrostSource() else null
    val colors = if (frost == null) solid else remember(solid) {
        solid.copy(cardMid = solid.cardVeil, cardHigh = solid.cardVeil, tile = solid.tile.copy(alpha = 0.86f))
    }
    // The photo is read only while it is in use
    val photo = rememberProfilePhoto(ProfilePhoto.Background, if (background.style == ScreenBackgroundStyle.Photo) background.photo else 0L)
    val cardGlass = lens ?: frost
    return remember(solid, colors, background, photo, cardGlass) { SectionLook(solid, colors, background, photo, cardGlass) }
}

/**
 * The three steps of a page's top bar as it scrolls, so nothing in it ever overlaps: the veil comes first, then what
 * is on the right shrinks ([collapse]), and the small title shows only once the big one has gone under the bar.
 */
class TopBarProgress(private val scrolledDp: () -> Float) {
    private fun step(from: Float, length: Float) = ((scrolledDp() - from) / length).coerceIn(0f, 1f)
    val veil: Float get() = step(0f, 16f)
    val collapse: Float get() = step(8f, 24f)
    val smallTitle: Float get() = step(28f, 12f)
    val bigTitle: Float get() = 1f - step(10f, 28f)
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
        GradientLogo(colors = colors, onTripleClick = onLogoTripleClick, modifier = Modifier.align(Alignment.CenterStart).then(logoModifier))
        Text(
            text = title,
            fontSize = 19.sp,
            lineHeight = 24.sp,
            fontWeight = FontWeight.Medium,
            color = colors.on,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.align(Alignment.Center).graphicsLayer { alpha = titleAlpha() }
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
            text = "$count ${stringResource(Res.string.selected)}",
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
fun TopBarVeil(top: Dp, alpha: () -> Float, colors: RedesignColors) {
    val barBottom = top + Redesign.TopBarHeight + 8.dp
    val veil = barBottom + 28.dp
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(veil)
            .graphicsLayer { this.alpha = alpha() }
            .background(Brush.verticalGradient(0f to colors.page, barBottom / veil to colors.page, 1f to Color.Transparent))
    )
}

/**
 * The head of a section: a line over the big title, and beside it the name of the next section in grey, cut by the
 * edge of the screen: a tap goes there. The titles fade with [titleAlpha] as the small one takes over in the bar.
 */
@Composable
fun SectionHeader(
    eyebrow: String,
    title: String,
    next: String,
    onNext: () -> Unit,
    colors: RedesignColors,
    titleAlpha: () -> Float,
    modifier: Modifier = Modifier
) {
    Column(modifier) {
        Text(
            text = if (colors.material) eyebrow else eyebrow.uppercaseUi(),
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = if (colors.material) FontWeight.Medium else FontWeight(650),
            letterSpacing = if (colors.material) 0.1.sp else 1.4.sp,
            color = colors.accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Row(
            // As wide as it needs: the next title runs past the margin and off the screen
            modifier = Modifier
                .graphicsLayer { alpha = titleAlpha() }
                .layout { measurable, constraints ->
                    val row = measurable.measure(constraints.copy(minWidth = 0, maxWidth = Constraints.Infinity))
                    layout(constraints.maxWidth, row.height) { row.placeRelative(0, 0) }
                },
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = title, fontSize = 46.sp, lineHeight = 52.sp, fontWeight = FontWeight.Medium, letterSpacing = (-1.2).sp,
                color = colors.on, maxLines = 1, softWrap = false, modifier = Modifier.semantics { heading() }
            )
            Text(
                text = next, fontSize = 46.sp, lineHeight = 52.sp, fontWeight = FontWeight.Normal, letterSpacing = (-1.2).sp,
                color = colors.onVariant.copy(alpha = 0.55f), maxLines = 1, softWrap = false,
                modifier = Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button, onClick = onNext
                )
            )
        }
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
private fun Modifier.topControlSurface(colors: RedesignColors): Modifier =
    if (LocalGlassSettings.current.isOn(GlassPart.HeaderButtons)) headerGlass().clip(CircleShape)
    else clip(CircleShape).background(colors.cardHigh)

/** A round control of the top bar; [badge], when above zero, sits on its corner. */
@Composable
fun TopCircleButton(
    icon: ImageVector,
    description: String?,
    colors: RedesignColors,
    modifier: Modifier = Modifier,
    tint: Color = colors.on,
    badge: Int = 0,
    onClick: () -> Unit
) {
    Box(modifier) {
        Box(
            modifier = Modifier
                .size(Redesign.TopControl)
                .topControlSurface(colors)
                .clickable(role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(22.dp))
        }
        if (badge > 0) CountBadge(badge, colors, Modifier.align(Alignment.TopEnd))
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
