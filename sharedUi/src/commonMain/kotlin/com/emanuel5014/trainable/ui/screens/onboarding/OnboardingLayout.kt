package com.emanuel5014.trainable.ui.screens.onboarding

import com.emanuel5014.trainable.ui.theme.Surface
import com.emanuel5014.trainable.ui.theme.Primary
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.layout
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.draw.drawBehind
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.ui.theme.OnSurface
import com.emanuel5014.trainable.ui.theme.ResponsiveSize
import kotlin.math.max

/**
 * Measures that every setup step shares, derived from the window instead of being fixed at 32dp:
 * the same title position, margins and type scale on a compact phone, a tall phone, a tablet or with
 * a large system font.
 */
object OnboardingMetrics {
    /** Widest the content gets; on tablets and landscape it is centered instead of stretched. */
    val maxContentWidth: Dp = 560.dp

    val horizontalPadding: Dp
        get() = when {
            ResponsiveSize.screenWidthDp < 340 -> 20.dp
            ResponsiveSize.screenWidthDp < 380 -> 24.dp
            ResponsiveSize.screenWidthDp < 600 -> 28.dp
            else -> 32.dp
        }

    /** Space between the status bar and the title: proportional to the screen height, so titles don't hug the top. */
    val topPadding: Dp
        get() = if (ResponsiveSize.isShortHeight) 16.dp
        else (ResponsiveSize.screenHeightDp * 0.06f).coerceIn(32f, 72f).dp

    /** Gap between a step's title, its groups of options and its footnote. */
    val sectionSpacing: Dp
        get() = when {
            ResponsiveSize.screenHeightDp < 640 -> 20.dp
            ResponsiveSize.screenHeightDp < 760 -> 26.dp
            else -> 32.dp
        }

    val titleSize: TextUnit get() = scaled(
        when {
            ResponsiveSize.screenWidthDp < 340 -> 26f
            ResponsiveSize.screenWidthDp < 360 -> 28f
            ResponsiveSize.screenWidthDp < 400 -> 34f
            ResponsiveSize.screenWidthDp < 600 -> 36f
            else -> 44f
        }
    )

    val welcomeTitleSize: TextUnit get() = scaled(
        when {
            ResponsiveSize.screenWidthDp < 340 -> 30f
            ResponsiveSize.screenWidthDp < 380 -> 36f
            ResponsiveSize.screenWidthDp < 600 -> 44f
            else -> 56f
        }
    )

    /** Welcome artwork scale: smaller on short screens so title and text still fit above the button. */
    val artworkScale: Float get() = (ResponsiveSize.screenHeightDp / 820f).coerceIn(0.62f, 1.1f)

    /**
     * `sp` already grows with the system font size; past 1.2× the titles would outgrow narrow screens,
     * so the nominal size gives way a little to keep the apparent size bounded.
     */
    private fun scaled(base: Float): TextUnit = (base / max(1f, ResponsiveSize.fontScale / 1.2f)).sp
}

/**
 * One step of the setup: scrolls when it doesn't fit, stays below the status bar (and above the controls, which
 * sit under the pager rather than over it) and follows the keyboard. Every step starts at the same height.
 *
 * @param centered centers the content in the free space instead of starting at the top (the welcome step).
 */
@Composable
fun OnboardingPage(
    modifier: Modifier = Modifier,
    centered: Boolean = false,
    /** The fixed back/progress row sits above the page: no status-bar inset and a smaller top gap. */
    underTopRow: Boolean = false,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(OnboardingMetrics.sectionSpacing),
    content: @Composable ColumnScope.() -> Unit
) {
    val top = remember { mutableFloatStateOf(0f) }
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .then(if (underTopRow) Modifier else Modifier.statusBarsPadding())
            .onGloballyPositioned { top.floatValue = it.positionInRoot().y }
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        val viewport = maxHeight
        val scroll = rememberScrollState()
        CompositionLocalProvider(LocalOnboardingScroll provides remember(scroll) { OnboardingScroll(scroll, top) }) { Column(
            modifier = Modifier
                .widthIn(max = OnboardingMetrics.maxContentWidth)
                .fillMaxWidth()
                .verticalScroll(scroll)
                .then(if (centered) Modifier.heightIn(min = viewport) else Modifier)
                .padding(horizontal = OnboardingMetrics.horizontalPadding)
                .padding(top = if (centered) 0.dp else if (underTopRow) PageTop else OnboardingMetrics.topPadding, bottom = 24.dp),
            horizontalAlignment = horizontalAlignment,
            verticalArrangement = if (centered) Arrangement.Center else verticalArrangement,
            content = content
        ) }
    }
}

/** How far the page is scrolled, and where it starts in the window. */
private class OnboardingScroll(val state: ScrollState, val top: MutableFloatState)

private val LocalOnboardingScroll = compositionLocalOf<OnboardingScroll?> { null }

/**
 * A part of an [OnboardingPage] that stops at its top while the rest goes on scrolling behind it, over the setup's own
 * background; on a short window it scrolls away as everything else.
 */
@Composable
fun ColumnScope.StaysInSight(content: @Composable () -> Unit) {
    val page = LocalOnboardingScroll.current ?: return content()
    val density = LocalDensity.current
    val window = LocalWindowInfo.current.containerSize
    val enabled = with(density) { window.height.toDp() } >= 680.dp
    val at = remember { mutableFloatStateOf(Float.MAX_VALUE) }
    val over = { if (enabled) (page.state.value - at.floatValue).coerceAtLeast(0f) else 0f }
    val surface = Surface
    val tint = onboardingTint()
    Box(Modifier.fillMaxWidth().onPlaced { at.floatValue = it.positionInParent().y }.zIndex(1f).graphicsLayer { translationY = over() }) {
        Spacer(
            Modifier
                .matchParentSize()
                // To the edges of the screen, up to where the page starts, and a little under it, where it fades
                .layout { measurable, constraints ->
                    val side = OnboardingMetrics.horizontalPadding.roundToPx()
                    val veil = measurable.measure(Constraints.fixed(constraints.maxWidth + side * 2, constraints.maxHeight + (PageTop + VeilFade).roundToPx()))
                    layout(constraints.maxWidth, constraints.maxHeight) { veil.place(-side, -PageTop.roundToPx()) }
                }
                .graphicsLayer {
                    alpha = (over() / 12.dp.toPx()).coerceIn(0f, 1f)
                    compositingStrategy = CompositingStrategy.Offscreen
                }
                .drawBehind {
                    drawRect(surface)
                    // The same gradient that is behind the pages, where it would be here
                    drawRect(Brush.verticalGradient(tint, startY = -page.top.floatValue, endY = window.height - page.top.floatValue))
                    drawRect(Brush.verticalGradient(listOf(Color.Black, Color.Transparent), size.height - VeilFade.toPx(), size.height), blendMode = BlendMode.DstIn)
                }
        )
        content()
    }
}

private val VeilFade = 16.dp

/** Over the first line of a page under the back and progress row; what [StaysInSight] stops there too. */
private val PageTop = 16.dp

/** The gradient behind every step, over the surface. */
@Composable
internal fun onboardingTint(): List<Color> = listOf(Primary.copy(alpha = 0.15f), Surface, Surface)

/** Big step title, sized for the window and the system font scale. */
@Composable
fun OnboardingTitle(text: String, modifier: Modifier = Modifier) {
    val size = OnboardingMetrics.titleSize
    Text(
        text = text,
        modifier = modifier,
        style = MaterialTheme.typography.displaySmall,
        color = OnSurface,
        fontWeight = FontWeight.Black,
        fontSize = size,
        lineHeight = size * 1.22f
    )
}
