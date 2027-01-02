package com.emanuel5014.trainable.ui.screens.physicalcheck

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

private class LeftClipShape(private val fraction: () -> Float) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: androidx.compose.ui.unit.Density
    ): Outline {
        val w = (size.width * fraction()).coerceAtLeast(0f)
        return Outline.Rectangle(Rect(0f, 0f, w, size.height))
    }
}

private class RightClipShape(private val fraction: () -> Float) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: androidx.compose.ui.unit.Density
    ): Outline {
        val left = (size.width * fraction()).coerceIn(0f, size.width)
        return Outline.Rectangle(Rect(left, 0f, size.width, size.height))
    }
}

@Composable
fun BeforeAfterSlider(
    before: @Composable () -> Unit,
    after: @Composable () -> Unit,
    beforeLabel: @Composable () -> Unit = {},
    afterLabel: @Composable () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var sliderPosition by remember { mutableFloatStateOf(0.5f) }
    var layoutSize by remember { mutableStateOf(IntSize.Zero) }
    val density = LocalDensity.current
    val handleSizeDp = 44.dp
    val handleSizePx = with(density) { handleSizeDp.toPx() }
    val leftClipShape = remember { LeftClipShape { sliderPosition } }
    val rightClipShape = remember { RightClipShape { sliderPosition } }

    Box(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .onSizeChanged { layoutSize = it }
    ) {
        Box(Modifier.fillMaxSize()) { after() }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    clip = true
                    shape = leftClipShape
                }
        ) { before() }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    clip = true
                    shape = leftClipShape
                }
        ) {
            Box(Modifier.align(Alignment.TopStart).padding(10.dp)) {
                beforeLabel()
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    clip = true
                    shape = rightClipShape
                }
        ) {
            Box(Modifier.align(Alignment.TopEnd).padding(10.dp)) {
                afterLabel()
            }
        }

        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(3.dp)
                .offset {
                    val x = (sliderPosition * layoutSize.width).roundToInt()
                    IntOffset(x - 1, 0)
                }
                .background(Color.White)
        )

        Canvas(
            modifier = Modifier
                .size(handleSizeDp)
                .offset {
                    val x = (sliderPosition * layoutSize.width - handleSizePx / 2).roundToInt()
                    val y = (layoutSize.height / 2 - handleSizePx / 2).roundToInt()
                    IntOffset(x, y)
                }
        ) {
            drawCircle(Color.White)
            drawCircle(Color.Black.copy(alpha = 0.15f), radius = size.width / 2f - 5.dp.toPx())
            // Two points that look away from the line
            val wide = 7.dp.toPx()
            val tall = 5.dp.toPx()
            val gap = 2.5.dp.toPx()
            for (side in listOf(-1f, 1f)) drawPath(
                Path().apply {
                    moveTo(center.x + side * (gap + wide), center.y)
                    lineTo(center.x + side * gap, center.y - tall)
                    lineTo(center.x + side * gap, center.y + tall)
                    close()
                },
                Color.DarkGray
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            if (layoutSize.width > 0) {
                                sliderPosition = (offset.x / layoutSize.width).coerceIn(0f, 1f)
                            }
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            if (layoutSize.width > 0) {
                                sliderPosition = (change.position.x / layoutSize.width).coerceIn(0f, 1f)
                            }
                        }
                    )
                }
        )
    }
}
