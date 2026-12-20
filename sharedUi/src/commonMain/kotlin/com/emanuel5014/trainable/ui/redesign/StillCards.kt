package com.emanuel5014.trainable.ui.redesign

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.emanuel5014.trainable.data.model.GlassSettings
import com.emanuel5014.trainable.ui.glass.CardGlassSource
import com.kyant.shapes.RoundedCornerStyle
import com.kyant.shapes.RoundedRectangularShape
import kotlin.math.ceil
import kotlin.math.roundToInt

/*
 * The cards over a background that does not move. Blurring what is behind each of them on every frame, with a lens, a
 * rim and a shadow in layers of their own, cost more than all the rest of the page: the background is blurred once
 * instead, small, and each card draws its own part of it, bent along the rim, in a single pass of a shader with its
 * corners, its rim and its shadow. No outline is drawn: the continuous corners are a free path, and Android turns each
 * one into a mask drawn by the processor and sent to the graphics chip on every frame.
 */

/** How the Liquid Glass of the cards looks: the same measures as the glass of LiquidGlass.kt. */
@Immutable
internal data class CardLens(val amount: Float, val blurScale: Float) {
    constructor(settings: GlassSettings) : this(settings.intensity, settings.blurScale)

    val blur get() = lerp(18f, 28f, amount).dp * blurScale
    val height get() = lerp(14f, 28f, amount).dp
    val bend get() = lerp(20f, 44f, amount).dp

    /** With little or no blur the body grows denser, so the background's sharp edges never run through the numbers. */
    fun body(body: Color): Color = body.copy(alpha = body.alpha * lerp(0.84f, lerp(0.86f, 0.58f, amount), blurScale.coerceIn(0f, 1f)))
    fun rim(dark: Boolean) = if (dark) lerp(0.35f, 0.6f, amount) else lerp(0.7f, 1f, amount)
    fun shadow(dark: Boolean) = if (dark) 0.25f else 0.08f
}

/** What is behind the cards: the [page]'s colour, and what [picture] gives for an area, already blurred; null for the page alone. */
internal class Behind(val page: Color, val picture: ((area: Size, blur: Float) -> ImageBitmap)?)

/** The plain frost's blur, of the design. */
private val FrostBlur = 24.dp

/** The frost of the cards over what is [behind] them, or their Liquid Glass with a [lens]. */
internal class StillCards(private val behind: Behind, private val lens: CardLens?) : CardGlassSource {
    /** Where the background is; read while drawing. */
    private var area: LayoutCoordinates? by mutableStateOf(null)

    override fun record(modifier: Modifier): Modifier = modifier.onGloballyPositioned { area = it }

    @Composable
    override fun frost(modifier: Modifier, shape: () -> Shape, body: Color): Modifier = modifier.then(StillSurface(this, shape, body))

    /** The surface of a card, whose place is [coordinates]. */
    fun DrawScope.drawSurface(coordinates: LayoutCoordinates?, shape: Shape, body: Color) {
        val page = area?.takeIf { it.isAttached && it.size.width > 0 && it.size.height > 0 }
        val picture = if (page == null || coordinates == null) null
        else behind.picture?.invoke(Size(page.size.width.toFloat(), page.size.height.toFloat()), (lens?.blur ?: FrostBlur).toPx())
        val glass = lens?.body(body) ?: body
        val fill = if (picture == null) glass.compositeOver(vibrant(behind.page)) else glass
        val corners = if (canShade) cornersOf(shape) else null
        if (corners != null) {
            drawCard(corners, shape.isContinuous, fill, lens, body.luminance() < 0.5f, picture?.let { Part(it, page!!.size, page.placeOf(coordinates!!)) })
            return
        }
        val outline = shape.createOutline(size, layoutDirection, this)
        if (picture == null) drawOutline(outline, fill) else {
            val at = page!!.placeOf(coordinates!!)
            clipPath(Path().apply { addOutline(outline) }) {
                translate(-at.x, -at.y) { drawImage(picture, dstSize = page.size, filterQuality = FilterQuality.Low) }
                drawRect(fill)
            }
        }
        if (lens != null) drawOutline(outline, Color.White, alpha = 0.2f * lens.rim(body.luminance() < 0.5f), style = Stroke(ceil(0.5.dp.toPx())), blendMode = BlendMode.Plus)
    }
}

/** The part of the [picture] of a whole page, [page] large, that is behind a card placed [at] a point of it. */
private class Part(val picture: ImageBitmap, val page: IntSize, val at: Offset)

/** A card in one go: [fill] over the [part] behind it, and with a [lens] its bending, its rim and its shadow. */
private fun DrawScope.drawCard(corners: FloatArray, continuous: Boolean, fill: Color, lens: CardLens?, dark: Boolean, part: Part?) {
    if (size.width < 1f || size.height < 1f) return
    val shader = if (part == null) CardShaders.plain else CardShaders.over
    if (part != null) {
        shader.read("picture", part.picture)
        shader.set("toPicture", part.picture.width / part.page.width.toFloat(), part.picture.height / part.page.height.toFloat())
        shader.set("at", part.at.x, part.at.y)
        shader.set("bend", lens?.height?.toPx() ?: 0f, lens?.bend?.toPx() ?: 0f)
    }
    val reach = if (lens == null) 1f else ShadowRadius.toPx() * 1.5f
    shader.set("size", size.width, size.height)
    shader.set("corners", *corners)
    shader.set("soft", if (continuous) 1f else 0f)
    shader.set("fill", fill.red, fill.green, fill.blue, fill.alpha)
    shader.set("rim", if (lens == null) 0f else ceil(0.5.dp.toPx()), if (lens == null) 0f else 0.5f * lens.rim(dark))
    // A blur's radius is wider than its gaussian
    shader.set("shadow", ShadowRadius.toPx() * RADIUS_TO_SIGMA, ShadowRadius.toPx() / 6f, lens?.shadow(dark) ?: 0f)
    drawRect(ShaderBrush(shader.shader()), topLeft = Offset(-reach, -reach), size = Size(size.width + reach * 2f, size.height + reach * 2f))
}

private val ShadowRadius = 24.dp
internal const val RADIUS_TO_SIGMA = 0.57735f

private fun LayoutCoordinates.placeOf(other: LayoutCoordinates): Offset =
    try {
        localPositionOf(other)
    } catch (_: Exception) {
        other.positionInWindow() - positionInWindow()
    }

private val Shape.isContinuous get() = this is RoundedRectangularShape && style == RoundedCornerStyle.Continuous

/** The radii of [shape], clockwise from the top left; null when it is not a rounded rectangle, which a lens cannot follow. */
private fun DrawScope.cornersOf(shape: Shape): FloatArray? = when (shape) {
    is RoundedRectangularShape -> shape.corners(size, layoutDirection, this).let { floatArrayOf(it.topLeft, it.topRight, it.bottomRight, it.bottomLeft) }
    is CornerBasedShape -> {
        val most = size.minDimension / 2f
        val start = floatArrayOf(shape.topStart.toPx(size, this), shape.topEnd.toPx(size, this), shape.bottomEnd.toPx(size, this), shape.bottomStart.toPx(size, this))
        val turned = if (layoutDirection == LayoutDirection.Ltr) start else floatArrayOf(start[1], start[0], start[3], start[2])
        FloatArray(4) { turned[it].coerceAtMost(most) }
    }
    else -> null
}

/** A plain card, in [body] alone, drawn as the frosted ones are; null where the system has no shaders. */
internal fun solidSurface(shape: () -> Shape, body: Color): Modifier? = if (canShade) StillSurface(null, shape, body) else null

private data class StillSurface(val cards: StillCards?, val shape: () -> Shape, val body: Color) : ModifierNodeElement<StillSurfaceNode>() {
    override fun create() = StillSurfaceNode(cards, shape, body)
    override fun update(node: StillSurfaceNode) {
        node.cards = cards
        node.shape = shape
        node.body = body
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "stillSurface"
        properties["body"] = body
    }
}

private class StillSurfaceNode(cards: StillCards?, shape: () -> Shape, body: Color) :
    Modifier.Node(), LayoutModifierNode, DrawModifierNode, GlobalPositionAwareModifierNode {
    // Read while drawing, or a new colour would not show: Compose redraws the layer around a node that also lays out, and
    // the surface is drawn in the one it places
    var cards by mutableStateOf(cards)
    var shape by mutableStateOf(shape)
    var body by mutableStateOf(body)
    private var place by mutableStateOf<Place?>(null)

    /** New each time the card moves, so that its surface is drawn again and nothing else. */
    private class Place(val coordinates: LayoutCoordinates)

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        if (cards != null && coordinates.isAttached) place = Place(coordinates)
    }

    // What is on the card has a layer of its own: as the card moves only the surface under it is drawn again
    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        val placeable = measurable.measure(constraints)
        return layout(placeable.width, placeable.height) { placeable.placeWithLayer(IntOffset.Zero) }
    }

    override fun ContentDrawScope.draw() {
        val now = shape()
        val glass = cards
        if (glass != null) with(glass) { drawSurface(place?.coordinates?.takeIf { it.isAttached }, now, body) } else {
            val corners = cornersOf(now)
            if (corners != null) drawCard(corners, now.isContinuous, body, null, false, null)
            else drawOutline(now.createOutline(size, layoutDirection, this), body)
        }
        drawContent()
    }

    override fun onDetach() {
        place = null
    }
}

/** The colours of what is behind the glass, livened up: the saturation of Backdrop's vibrancy. */
internal fun vibrant(color: Color): Color {
    val grey = -0.5f * (0.213f * color.red + 0.715f * color.green + 0.072f * color.blue)
    fun channel(v: Float) = (grey + 1.5f * v).coerceIn(0f, 1f)
    return Color(channel(color.red), channel(color.green), channel(color.blue), color.alpha)
}

/** [vibrant] on every point of an opaque picture. */
internal fun livenUp(pixels: IntArray) {
    for (i in pixels.indices) {
        val point = pixels[i]
        val r = (point ushr 16) and 0xFF
        val g = (point ushr 8) and 0xFF
        val b = point and 0xFF
        val grey = -0.5f * (0.213f * r + 0.715f * g + 0.072f * b)
        fun channel(v: Int) = (grey + 1.5f * v).roundToInt().coerceIn(0, 255)
        pixels[i] = (0xFF shl 24) or (channel(r) shl 16) or (channel(g) shl 8) or channel(b)
    }
}

/**
 * The programs of the cards, made once. The bending and the light of the rim are those of Kyant's Backdrop (Apache 2.0).
 * A continuous corner is the curve |u|^n + |v|^n = 1 in a box a little larger than its radius: measured against the
 * path of Kyant's shapes it is never further than 0.4% of the radius.
 */
private object CardShaders {
    /** Over a picture. */
    val over by lazy { PageShader(code("uniform shader picture;\nuniform float2 toPicture;\nuniform float2 at;\nuniform float2 bend;", BENT)) }

    /** Of one colour. */
    val plain by lazy { PageShader(code("", "half4 under = half4(half3(fill.rgb) * half(fill.a), half(fill.a));")) }

    /** The picture behind, bent in the band along the rim, under the colour of the card. */
    private const val BENT = """
    float2 from = p;
    float depth = max(-d, 0.0);
    if (depth < bend.x) {
        float x = 1.0 - depth / bend.x;
        from = p - (1.0 - sqrt(max(1.0 - x * x, 0.0))) * bend.y * outwards(c, halfSize, min(radius * 1.5, min(halfSize.x, halfSize.y)));
    }
    half4 under = half4(mix(picture.eval((from + at) * toPicture).rgb, half3(fill.rgb), half(fill.a)), 1.0);"""

    private fun code(behind: String, under: String) = """
$behind
uniform float2 size;
uniform float4 corners;
uniform float soft;
uniform float4 fill;
uniform float2 rim;
uniform float3 shadow;

float radiusAt(float2 c) {
    if (c.x >= 0.0) { if (c.y <= 0.0) { return corners.y; } return corners.z; }
    if (c.y <= 0.0) { return corners.x; }
    return corners.w;
}
float roundTo(float2 c, float2 halfSize, float radius) {
    float2 q = abs(c) - (halfSize - float2(radius));
    return length(max(q, 0.0)) - radius + min(max(q.x, q.y), 0.0);
}
float edgeOf(float2 c, float2 halfSize, float radius) {
    if (soft < 0.5 || radius < 1.0) { return roundTo(c, halfSize, radius); }
    float2 room = clamp((halfSize / radius - 1.0) * 1.5, 0.0, 1.0);
    float2 box = radius * (1.0 + 0.298 * room);
    float2 q = abs(c) - (halfSize - box);
    if (q.x <= 0.0 || q.y <= 0.0) { return max(abs(c.x) - halfSize.x, abs(c.y) - halfSize.y); }
    float n = 2.0 + 0.355 * (room.x + room.y);
    float2 u = max(q / box, float2(0.001));
    float f = pow(pow(u.x, n) + pow(u.y, n), 1.0 / n);
    return (f - 1.0) / max(pow(f, 1.0 - n) * length(float2(pow(u.x, n - 1.0), pow(u.y, n - 1.0)) / box), 0.0001);
}
float2 outwards(float2 c, float2 halfSize, float radius) {
    float2 q = abs(c) - (halfSize - float2(radius));
    if (q.x > 0.0 || q.y > 0.0) { return sign(c) * normalize(max(q, 0.0)); }
    float x = step(q.y, q.x);
    return sign(c) * float2(x, 1.0 - x);
}
half4 main(float2 p) {
    float2 halfSize = size * 0.5;
    float2 c = p - halfSize;
    float radius = radiusAt(c);
    float d = edgeOf(c, halfSize, radius);
    half inside = half(clamp(0.5 - d, 0.0, 1.0));
    half4 result = half4(0.0);
    if (inside > 0.0) {
$under
        if (rim.y > 0.0 && d > -rim.x - 1.0) {
            float light = abs(dot(outwards(c, halfSize, min(halfSize.x, halfSize.y)), float2(0.70711)));
            under.rgb = min(under.rgb + half3(light * rim.y * clamp(d + rim.x + 0.5, 0.0, 1.0)), half3(1.0));
        }
        result = under * inside;
    }
    if (shadow.z > 0.0 && inside < 1.0) {
        // Nothing under the card itself, which is see-through
        float2 s = c - float2(0.0, shadow.y);
        float there = 1.0 / (1.0 + exp(1.7 * roundTo(s, halfSize, radiusAt(s)) / shadow.x));
        result.a += half(there * shadow.z) * (1.0 - inside);
    }
    return result;
}"""
}
