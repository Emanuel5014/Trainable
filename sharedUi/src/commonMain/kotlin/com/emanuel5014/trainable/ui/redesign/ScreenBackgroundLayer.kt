package com.emanuel5014.trainable.ui.redesign

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp
import com.emanuel5014.trainable.data.model.ScreenBackground
import com.emanuel5014.trainable.data.model.ScreenBackgroundStyle
import com.emanuel5014.trainable.ui.theme.GlassCanBlur
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * What is drawn behind the redesigned screens, in the theme's gradient: the big logo glowing from the bottom left,
 * a pattern of sport icons, soft bands of colour, or the plain page. The top fades into the page so the title
 * always reads. Static, and kept in its own layer, so scrolling never redraws it.
 *
 * The drawing follows the design's 390 × 844 frame: sizes scale with the width, heights with the height, so the
 * same layer works for a phone, a tablet or the small previews in Personalization.
 */
@Composable
fun ScreenBackgroundLayer(
    background: ScreenBackground,
    colors: RedesignColors,
    modifier: Modifier = Modifier
) {
    val intensity = background.intensity.coerceIn(0f, 1f)
    BoxWithConstraints(modifier.background(colors.page).graphicsLayer()) {
        // The blurs follow the width too: a small preview gets a small glow, not a smudge
        val unit = maxWidth.value / FRAME_W
        when (background.style) {
            ScreenBackgroundStyle.Logo -> LogoBackground(colors, intensity, unit)
            ScreenBackgroundStyle.Pattern -> PatternBackground(colors, intensity)
            ScreenBackgroundStyle.Aurora -> AuroraBackground(colors, intensity, unit)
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

private const val FRAME_W = 390f
private const val FRAME_H = 844f
private const val LOGO_BOX = 1184.22f

/** The Trainable mark, in its 1184.22 box: the two strokes of the T. */
private val logoPaths: List<Path> by lazy {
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

@Composable
private fun LogoBackground(colors: RedesignColors, intensity: Float, unit: Float) {
    val glow = (if (colors.dark) 0.75f else 0.5f) * intensity
    val mark = (if (colors.dark) 0.85f else 0.55f) * intensity
    // The glow is the mark blown up and blurred: without blur (Android before 12) it would be a second sharp logo
    if (GlassCanBlur) {
        Canvas(Modifier.fillMaxSize().blur((70f * unit).dp, BlurredEdgeTreatment.Unbounded)) {
            drawLogo(colors, boxDp = 640f, leftDp = -125f, topFraction = 470f / FRAME_H, alpha = glow)
        }
    }
    Canvas(Modifier.fillMaxSize()) {
        drawLogo(colors, boxDp = 520f, leftDp = -65f, topFraction = 530f / FRAME_H, alpha = mark)
    }
}

/** The three bands of the aurora: start, two controls and end of each curve in the 390 × 844 frame, and its width. */
private class Band(val points: List<Offset>, val width: Float)

private val auroraBands = listOf(
    Band(listOf(Offset(-90f, 300f), Offset(40f, 220f), Offset(210f, 400f), Offset(480f, 250f)), 110f),
    Band(listOf(Offset(-90f, 560f), Offset(70f, 440f), Offset(230f, 700f), Offset(490f, 520f)), 150f),
    Band(listOf(Offset(-70f, 780f), Offset(110f, 680f), Offset(270f, 900f), Offset(490f, 720f)), 120f)
)

@Composable
private fun AuroraBackground(colors: RedesignColors, intensity: Float, unit: Float) {
    val boost = intensity * 1.4f
    val tints = listOf(
        colors.middle.copy(alpha = ((if (colors.dark) 0.7f else 0.4f) * boost).coerceAtMost(1f)),
        colors.gradientStart.copy(alpha = ((if (colors.dark) 0.95f else 0.55f) * boost).coerceAtMost(1f)),
        colors.gradientEnd.copy(alpha = ((if (colors.dark) 0.8f else 0.45f) * boost).coerceAtMost(1f))
    )
    val canvasModifier = if (GlassCanBlur) Modifier.fillMaxSize().blur((38f * unit).dp, BlurredEdgeTreatment.Unbounded) else Modifier.fillMaxSize()
    Canvas(canvasModifier) {
        val sx = size.width / FRAME_W
        val sy = size.height / FRAME_H
        auroraBands.forEachIndexed { i, band ->
            val p = band.points.map { Offset(it.x * sx, it.y * sy) }
            val path = Path().apply {
                moveTo(p[0].x, p[0].y)
                cubicTo(p[1].x, p[1].y, p[2].x, p[2].y, p[3].x, p[3].y)
            }
            val width = band.width * sx
            if (GlassCanBlur) {
                drawPath(path, tints[i], style = Stroke(width = width, cap = StrokeCap.Round))
            } else {
                // No blur to soften it: rings of the band, wider and fainter, stand in for it
                val steps = 6
                for (s in steps downTo 0) {
                    drawPath(
                        path,
                        tints[i].copy(alpha = tints[i].alpha / (steps + 1)),
                        style = Stroke(width = width * (1f + 0.12f * s), cap = StrokeCap.Round)
                    )
                }
            }
        }
    }
}

/** The icons of the pattern tile: offset in the 136 tile, turn in degrees, scale; each icon is drawn in a 24 box. */
private class PatternIcon(val x: Float, val y: Float, val turn: Float, val scale: Float, val path: Path)

private val patternIcons: List<PatternIcon> by lazy {
    val dumbbell = "M6.5 8.5v7M17.5 8.5v7M4 10.5v3M20 10.5v3M6.5 12h11"
    fun icon(x: Float, y: Float, turn: Float, scale: Float, d: String) =
        PatternIcon(x, y, turn, scale, PathParser().parsePathString(d).toPath())
    listOf(
        icon(8f, 10f, -18f, 1.15f, dumbbell),
        icon(58f, 6f, 10f, 1.0f, "M12 19.5s-7-4.3-7-9.6A3.9 3.9 0 0 1 12 7.6a3.9 3.9 0 0 1 7 2.3c0 5.3-7 9.6-7 9.6zM6.5 12.5h3l1.3-2.3 2 4.4 1.3-2.1h3.4"),
        icon(104f, 26f, 16f, 0.95f, "M13 3 6 13.2h5.2L10.4 21 17.6 10.8h-5.2z"),
        icon(22f, 60f, 8f, 1.05f, "M12 20.5a7.5 7.5 0 1 0 0-15 7.5 7.5 0 0 0 0 15zM12 9.5v3.5l2.3 1.4M10 3h4M17.8 6.2l1.3-1.3"),
        icon(74f, 52f, -10f, 1.1f, "M9.2 7.2a2.8 2.8 0 0 1 5.6 0M8.6 9h6.8M12 20a6 6 0 0 0 4.6-9.8 6 6 0 0 0-9.2 0A6 6 0 0 0 12 20z"),
        icon(118f, 82f, -14f, 0.85f, "M12 4s-5.6 6.1-5.6 9.8a5.6 5.6 0 0 0 11.2 0C17.6 10.1 12 4 12 4z"),
        icon(46f, 98f, 12f, 1.0f, "M8.5 3.5 12 9l3.5-5.5M12 21a5.2 5.2 0 1 0 0-10.4A5.2 5.2 0 0 0 12 21zM12 13.4l.9 1.8 2 .3-1.45 1.4.35 2-1.8-.95-1.8.95.35-2-1.45-1.4 2-.3z"),
        icon(92f, 104f, -6f, 1.0f, "M3.5 16.5h16.2a1.3 1.3 0 0 0 .8-2.3l-2.2-1.6c-1-.7-2.2-1-3.4-1h-1.4L10.8 8.5H8.2c-.4 1.3-1.6 2-3 2H4.2c-.4 0-.7.3-.7.7zM3.5 18.6h17"),
        icon(2f, 112f, 30f, 0.8f, dumbbell)
    )
}

private const val TILE = 136f
private const val PATTERN_TURN = -8f

@Composable
private fun PatternBackground(colors: RedesignColors, intensity: Float) {
    val washA = colors.gradientStart.copy(alpha = ((if (colors.dark) 0.5f else 0.32f) * intensity * 1.4f).coerceAtMost(1f))
    val washB = colors.gradientEnd.copy(alpha = ((if (colors.dark) 0.36f else 0.26f) * intensity * 1.4f).coerceAtMost(1f))
    val iconAlpha = ((if (colors.dark) 0.5f else 0.42f) * intensity / 0.6f).coerceIn(0f, 1f)
    Canvas(Modifier.fillMaxSize()) {
        // Two soft washes: the start colour from the bottom left, the end colour from the upper right
        drawEllipseWash(washA, center = Offset(0f, size.height), radiusX = 1.3f * size.width, radiusY = 0.7f * size.height)
        drawEllipseWash(washB, center = Offset(size.width, 0.25f * size.height), radiusX = 1.2f * size.width, radiusY = 0.6f * size.height)

        val unit = size.width / FRAME_W
        // The stroke is drawn inside each icon's own scale, as in the design (1.5 of the icon's 24 box)
        val stroke = Stroke(width = 1.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val turn = PATTERN_TURN * PI.toFloat() / 180f
        val tile = TILE * unit
        // The tiles that can show once the grid is turned: a margin of two tiles all round
        val cols = ceil(size.width / tile).toInt() + 2
        val rows = ceil(size.height / tile).toInt() + 2
        rotate(PATTERN_TURN, pivot = Offset.Zero) {
            for (r in -2..rows) for (c in -2..cols) {
                patternIcons.forEach { icon ->
                    val x = c * tile + icon.x * unit
                    val y = r * tile + icon.y * unit
                    // Each icon takes the gradient's colour where it sits on the screen
                    val cx = x + 12f * unit
                    val cy = y + 12f * unit
                    val sxScreen = cx * cos(turn) - cy * sin(turn)
                    val syScreen = cx * sin(turn) + cy * cos(turn)
                    val t = ((sxScreen / size.width + syScreen / size.height) / 2f).coerceIn(0f, 1f)
                    val tint = if (t < 0.55f) lerp(colors.gradientEnd, colors.middle, t / 0.55f)
                    else lerp(colors.middle, colors.gradientStart, (t - 0.55f) / 0.45f)
                    withTransform({
                        translate(x, y)
                        rotate(icon.turn, pivot = Offset(12f * unit, 12f * unit))
                        scale(icon.scale * unit, icon.scale * unit, pivot = Offset.Zero)
                    }) {
                        drawPath(icon.path, tint, alpha = iconAlpha, style = stroke)
                    }
                }
            }
        }
    }
}

/** A radial wash stretched into an ellipse, fading out at 70 % of its radii. */
private fun DrawScope.drawEllipseWash(color: Color, center: Offset, radiusX: Float, radiusY: Float) {
    val r = min(radiusX, radiusY)
    scale(radiusX / r, radiusY / r, pivot = center) {
        drawCircle(
            Brush.radialGradient(0f to color, 0.7f to Color.Transparent, center = center, radius = r),
            radius = r,
            center = center
        )
    }
}
