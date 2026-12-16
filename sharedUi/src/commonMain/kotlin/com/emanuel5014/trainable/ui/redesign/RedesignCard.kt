package com.emanuel5014.trainable.ui.redesign

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.remember
import com.emanuel5014.trainable.data.model.AppStyle
import com.emanuel5014.trainable.ui.theme.LocalAppLook
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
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

/** The card's surface: frosted glass over the background when there is one to frost, otherwise solid [body]. */
@Composable
fun Modifier.redesignSurface(shape: Shape, body: Color): Modifier {
    val glass = LocalCardGlass.current
    return if (glass != null) glass.frost(this, shape, body) else background(body, shape)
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
    val shape = RoundedRectangle(radius)
    val material = LocalAppLook.current.appStyle == AppStyle.Material
    val interaction = remember { MutableInteractionSource() }
    val clickable = onClick != null || onLongClick != null
    Column(
        modifier
            .pressShrink(interaction, enabled = clickable && !material)
            .redesignSurface(shape, body)
            .clip(shape)
            .then(
                if (clickable) Modifier.combinedClickable(
                    interactionSource = interaction,
                    indication = if (material) LocalIndication.current else null,
                    onClick = onClick ?: {},
                    onLongClick = onLongClick
                ) else Modifier
            )
            .padding(contentPadding),
        content = content
    )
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
    Box(modifier.redesignSurface(shape, body).clip(shape), contentAlignment = contentAlignment, content = content)
}
