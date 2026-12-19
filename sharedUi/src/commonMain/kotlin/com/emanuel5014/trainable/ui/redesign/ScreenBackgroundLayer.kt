package com.emanuel5014.trainable.ui.redesign

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.emanuel5014.trainable.data.model.ScreenBackground
import com.emanuel5014.trainable.data.model.ScreenBackgroundStyle
import kotlin.math.roundToInt

/**
 * What is drawn behind the redesigned screens: the big logo in the theme's gradient at the bottom left, the user's
 * own [photo], or the plain page, sharp or blurred. The top fades into the page so the title always reads. Static, and
 * kept in its own layer, so scrolling never redraws it. With the photo style but no photo yet (or its file missing,
 * as after a backup restored on another phone) the logo stands in.
 *
 * The drawing follows the design's 390 × 844 frame: sizes scale with the width, heights with the height, so the
 * same layer works for a phone, a tablet or the small previews in Personalization.
 */
@Composable
fun ScreenBackgroundLayer(
    background: ScreenBackground,
    colors: RedesignColors,
    modifier: Modifier = Modifier,
    photo: ImageBitmap? = null
) {
    val intensity = background.intensity.coerceIn(0f, 1f)
    val blur = background.blur.coerceIn(0f, 1f)
    Box(modifier.background(colors.page).graphicsLayer()) {
        when (background.style) {
            ScreenBackgroundStyle.Logo -> LogoBackground(colors, intensity, blur)
            ScreenBackgroundStyle.Photo ->
                if (photo != null) PhotoBackground(photo, intensity, blur) else LogoBackground(colors, intensity, blur)
            ScreenBackgroundStyle.None -> Unit
        }
        if (background.style != ScreenBackgroundStyle.None) {
            Canvas(Modifier.fillMaxSize()) {
                // The page comes back at the top: the title and the top bar sit on it
                drawRect(
                    Brush.verticalGradient(
                        0f to colors.page,
                        0.2f to colors.page.copy(alpha = 0.7f),
                        0.4f to Color.Transparent
                    )
                )
            }
        }
    }
}

/** The user's photo over the page, filling the screen; the strength sets how much of the page shows through. */
@Composable
private fun PhotoBackground(photo: ImageBitmap, intensity: Float, blur: Float) {
    val alpha = 0.25f + 0.75f * intensity
    if (blur > 0f) {
        BlurredBackground(photo, blur, alpha) { drawCropped(photo) }
        return
    }
    Image(
        bitmap = photo,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        alpha = alpha,
        modifier = Modifier.fillMaxSize()
    )
}

/** [drawing] out of focus, over the page as much as [alpha] says. It has to be opaque and is kept by its [key]. */
@Composable
private fun BlurredBackground(key: Any, blur: Float, alpha: Float, drawing: DrawScope.() -> Unit) = Spacer(
    Modifier.fillMaxSize().drawWithCache {
        val picture = if (size.minDimension >= 1f) BackgroundBlur.of(key, size, blur, drawing) else null
        onDrawBehind {
            if (picture != null) drawImage(
                picture, dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()), alpha = alpha, filterQuality = FilterQuality.Medium
            )
        }
    }
)

/** As [ContentScale.Crop]: the middle of the [photo], as large as it fills the area. */
private fun DrawScope.drawCropped(photo: ImageBitmap) {
    val k = maxOf(size.width / photo.width, size.height / photo.height)
    val width = (size.width / k).roundToInt().coerceIn(1, photo.width)
    val height = (size.height / k).roundToInt().coerceIn(1, photo.height)
    drawImage(
        photo, srcOffset = IntOffset((photo.width - width) / 2, (photo.height - height) / 2), srcSize = IntSize(width, height),
        dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()), filterQuality = FilterQuality.Medium
    )
}

private const val FRAME_W = 390f
private const val FRAME_H = 844f
internal const val LOGO_BOX = 1184.22f

/** The Trainable mark, in its 1184.22 box: the two strokes of the T. */
internal val logoPaths: List<Path> by lazy {
    listOf(
        "M1045.33,603.44c6.24-60.85-31.21-119.52-86.23-140.59-.31-.12-.62-.25-.92-.4-30.41-15.01-103.97-9.1-136.65-9.14-179.29-.24-452.87,413.69-371.89,533.75-.02-.09-.03-.16-.04-.25,22.47,40.33,72.71,64.28,119.31,54.6-.52.1-1.04.21-1.57.31,78.09-10.57,93.74-93.69,115.1-155.93.22-.65.49-1.28.82-1.88,35.12-64.85,117.39,140.53,173.5,150.38.6.11,1.2.24,1.78.42,68.5,22.02,177.47,15.38,179.79-77.92.85-46.48-69.79-127.22-99.14-164.73-56.26-73.85,106.07-55.54,105.9-186.2-.12-.19-.07-.54,0-.82.12-.52.19-1.05.25-1.59ZM577.53,1039.41c1.68-.46,3.35-.97,4.99-1.5-1.65.54-3.31,1.04-4.99,1.5Z",
        "M1045.92,270.15c0,.49-.03.98-.08,1.47-22.03,212.73-243.08,69.88-355.5,169.12-42.8,34.03-98.13,81.63-128.06,119.59-49.68,63.02-98.88,123.78-129.45,196.8-15.4,36.79-29.05,71.9-36.51,111.09-.17.87-.33,1.73-.51,2.61-4.05,20.5-7.41,41.15-9.49,61.95-12.12,120.94-188.87,153.04-238.41,36.62-6.28-14.9-9.54-31.07-9.62-47.26,0-.45.02-.91.06-1.36,16.2-175.72,100.86-339.58,210.97-467.47.16-.19.32-.37.48-.56,17.63-20.39,3.2-52.04-23.76-51.93-88.79.36-178.71-11.83-187.63-124.34-3.15-73.38,56.59-134.18,130.04-134.18,0,0,648.87,0,648.87,0,69.08-.48,128.5,56.57,128.59,127.85Z"
    ).map { PathParser().parsePathString(it).toPath() }
}

/** The app's mark in the gradient, [boxDp] wide, its top left at ([leftDp], [topFraction] of the height). */
private fun DrawScope.drawLogo(colors: RedesignColors, boxDp: Float, leftDp: Float, topFraction: Float, alpha: Float) {
    val unit = size.width / FRAME_W
    val k = boxDp * unit / LOGO_BOX
    val brush = Brush.linearGradient(
        listOf(colors.gradientStart, colors.gradientEnd),
        start = Offset(191.5f, -9.65f),
        end = Offset(962.96f, 1067.85f)
    )
    translate(left = leftDp * unit, top = size.height * topFraction) {
        scale(k, k, pivot = Offset.Zero) {
            logoPaths.forEach { drawPath(it, brush, alpha = alpha) }
        }
    }
}

/** The mark alone: no glow around it. Blurred, it is drawn full on the page first, so that its strength stays its own. */
@Composable
private fun LogoBackground(colors: RedesignColors, intensity: Float, blur: Float) {
    val mark = (if (colors.dark) 0.85f else 0.55f) * intensity
    fun DrawScope.logo(alpha: Float) = drawLogo(colors, boxDp = 520f, leftDp = -65f, topFraction = 530f / FRAME_H, alpha = alpha)
    if (blur > 0f) BlurredBackground(Triple(colors.page, colors.gradientStart, colors.gradientEnd), blur, mark) {
        drawRect(colors.page)
        logo(1f)
    } else Canvas(Modifier.fillMaxSize()) { logo(mark) }
}
