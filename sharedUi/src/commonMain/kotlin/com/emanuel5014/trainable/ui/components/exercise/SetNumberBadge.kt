package com.emanuel5014.trainable.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import com.emanuel5014.trainable.data.model.AppStyle
import com.emanuel5014.trainable.ui.components.motion.WorkoutMotion
import com.emanuel5014.trainable.ui.components.motion.rememberAnimatedShape
import com.emanuel5014.trainable.ui.theme.LocalAppLook

enum class BadgeShape { Pending, Active, Done }

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private fun BadgeShape.polygon(): RoundedPolygon = when (this) {
    BadgeShape.Pending -> MaterialShapes.Circle
    BadgeShape.Active -> MaterialShapes.Cookie9Sided
    BadgeShape.Done -> MaterialShapes.Circle
}

/** One [Morph] for each pair of shapes: building one is the costly part of showing a row, and a list shows many rows over a handful of pairs. */
object BadgeMorphs {
    // Read and filled during composition, on the main thread only
    private val cache = HashMap<Pair<BadgeShape, BadgeShape>, Morph>()

    fun of(from: BadgeShape, to: BadgeShape): Morph = cache.getOrPut(from to to) { Morph(from.polygon(), to.polygon()) }
}

/** The number of a set in a circle; in Material the active one morphs into a cookie. */
@Composable
fun SetNumberBadge(
    number: Int,
    shape: BadgeShape,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp
) {
    val shape = if (LocalAppLook.current.appStyle == AppStyle.Material) shape else BadgeShape.Done
    var from by remember { mutableStateOf(shape) }
    var to by remember { mutableStateOf(shape) }
    val progress = remember { Animatable(1f) }
    LaunchedEffect(shape) {
        if (shape != to) {
            from = to
            to = shape
            progress.snapTo(0f)
            progress.animateTo(1f, WorkoutMotion.spatial())
        }
    }
    val morph = remember(from, to) { BadgeMorphs.of(from, to) }
    Box(
        modifier = modifier
            .size(size)
            .clip(rememberAnimatedShape(morph, progress.value.coerceIn(0f, 1f)))
            .background(containerColor),
        contentAlignment = Alignment.Center
    ) {
        Text("$number", fontSize = 15.sp, lineHeight = 19.sp, fontWeight = FontWeight.ExtraBold, color = contentColor)
    }
}
