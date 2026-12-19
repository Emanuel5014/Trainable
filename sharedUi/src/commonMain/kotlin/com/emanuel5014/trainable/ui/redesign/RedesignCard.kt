package com.emanuel5014.trainable.ui.redesign

import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.geometry.Size
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import com.emanuel5014.trainable.ui.glass.CardGlassSource
import com.kyant.shapes.Capsule
import com.kyant.shapes.RoundedRectangle

/**
 * What the redesign's cards frost: a copy of the screen background, set by the screen that draws one. Null when
 * there is nothing behind them or the platform cannot: the cards are then solid.
 */
val LocalCardGlass = staticCompositionLocalOf<CardGlassSource?> { null }

/**
 * The card's surface: frosted glass over the background when there is one to frost, otherwise solid [body]. Glass only
 * bends plain rounded shapes: [glassShape] is the one for it when [shape] is drawn by hand.
 */
@Composable
fun Modifier.redesignSurface(shape: Shape, body: Color, glassShape: () -> Shape = { shape }): Modifier {
    val glass = LocalCardGlass.current
    if (glass != null) return glass.frost(this, glassShape, body)
    return solidSurface(glassShape, body)?.let { then(it) } ?: background(body, shape)
}

/**
 * A card of the redesign: continuous corners, [body] as its colour, frosted when the Card glass is on. Clickable
 * when [onClick] or [onLongClick] is given.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RedesignCard(
    body: Color,
    modifier: Modifier = Modifier,
    radius: Dp = Redesign.CardRadius,
    contentPadding: PaddingValues = PaddingValues(Redesign.CardPadding),
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val rest = RoundedRectangle(radius)
    val surface = if (onClick == null && onLongClick == null) Modifier.redesignSurface(rest, body).clip(RoundedCornerShape(radius)) else {
        val press = rememberRedesignPress()
        val shape = remember(press, radius) { CardShape(radius, press) }
        Modifier
            .pressShrink(press)
            .redesignSurface(shape, body) { press.card(radius) }
            .clip(shape)
            .redesignClick(press, onLongClick = onLongClick, onClick = onClick ?: {})
    }
    Column(modifier.then(surface).padding(contentPadding), content = content)
}

/**
 * What a card cuts and touches, while it gives way under the finger. Its corners are plain round ones, half a point from
 * the continuous ones of the surface: these are a free path, which is slow to cut with on every frame.
 */
internal class CardShape(private val radius: Dp, private val press: RedesignPress) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        press.cut(radius).createOutline(size, layoutDirection, density)
}

/** A round or pill-shaped control on the background (the + of the widgets), frosted like the cards. */
@Composable
fun RedesignCapsule(
    body: Color,
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = Capsule()
    Box(modifier.redesignSurface(shape, body).clip(CircleShape), contentAlignment = contentAlignment, content = content)
}
