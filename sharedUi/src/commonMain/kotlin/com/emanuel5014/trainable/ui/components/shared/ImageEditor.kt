package com.emanuel5014.trainable.ui.components.shared

import com.emanuel5014.trainable.ui.components.floatingButtonBottom
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.WindowInsets
import com.emanuel5014.trainable.ui.redesign.frostPage
import com.emanuel5014.trainable.ui.redesign.RedesignText
import androidx.compose.foundation.background
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Close
import com.emanuel5014.trainable.ui.redesign.rememberStageColors
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateLeft
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.cancel
import com.emanuel5014.trainable.sharedui.resources.crop_aspect_16_9
import com.emanuel5014.trainable.sharedui.resources.crop_aspect_1_1
import com.emanuel5014.trainable.sharedui.resources.crop_aspect_4_3
import com.emanuel5014.trainable.sharedui.resources.crop_aspect_free
import com.emanuel5014.trainable.sharedui.resources.image_editor_rotate_cd
import com.emanuel5014.trainable.sharedui.resources.image_editor_title
import com.emanuel5014.trainable.sharedui.resources.reset
import com.emanuel5014.trainable.sharedui.resources.save
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignSlider
import com.emanuel5014.trainable.ui.redesign.StageBody
import com.emanuel5014.trainable.ui.redesign.StageButton
import com.emanuel5014.trainable.ui.redesign.redesignButton
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

enum class CropAspectRatio(val ratio: Float?, val labelRes: StringResource) {
    FREE(null, Res.string.crop_aspect_free),
    ONE_ONE(1f, Res.string.crop_aspect_1_1),
    FOUR_THREE(4f/3f, Res.string.crop_aspect_4_3),
    SIXTEEN_NINE(16f/9f, Res.string.crop_aspect_16_9)
}

@Composable
fun ImageEditorDialog(
    imageBytes: ByteArray,
    onDismiss: () -> Unit,
    onConfirm: (ByteArray) -> Unit,
    /**
     * The one shape the photo can be cut to (width over height), that of the place it goes in: no other is offered, and
     * the photo always fills it, so the result never has black edges. Null leaves the choice, and room around the photo.
     */
    lockedRatio: Float? = null,
    /** The place it goes in is a circle: so is the frame. The photo is still cut square. */
    round: Boolean = false
) {
    val scope = rememberCoroutineScope()

    // Keyed on the photo: when several photos are picked, the same dialog edits them one after the other and each
    // must start fresh (before, the spinner of the first save stayed on for the second photo).
    var bitmap by remember(imageBytes) { mutableStateOf<ImageBitmap?>(null) }
    var isProcessing by remember(imageBytes) { mutableStateOf(false) }

    LaunchedEffect(imageBytes) {
        withContext(Dispatchers.Default) {
            bitmap = decodeEditorImage(imageBytes)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = imageEditorDialogProperties()
    ) {
        Box(Modifier.fillMaxSize().frostPage().background(Color.Black)) {
            if (bitmap == null || isProcessing) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Color.White)
                }
            } else key(imageBytes) {
                RedesignText { ImageEditorContent(
                    bitmap = bitmap!!,
                    lockedRatio = lockedRatio,
                    round = round,
                    onCancel = onDismiss,
                    onSave = { scale, offset, rotation, cropRect, containerSize ->
                        isProcessing = true
                        scope.launch(Dispatchers.Default) {
                            try {
                                val editedBytes = cropAndRotateImage(
                                    originalBitmap = bitmap!!,
                                    scale = scale,
                                    offsetX = offset.x,
                                    offsetY = offset.y,
                                    rotationAngle = rotation,
                                    cropRect = cropRect,
                                    containerSize = containerSize
                                )
                                withContext(Dispatchers.Main) {
                                    onConfirm(editedBytes)
                                }
                            } catch (e: Exception) {
                                e.printStackTrace()
                                withContext(Dispatchers.Main) {
                                    isProcessing = false
                                }
                            }
                        }
                    }
                ) }
            }
        }
    }
}

@Composable
fun ImageEditorContent(
    bitmap: ImageBitmap,
    lockedRatio: Float? = null,
    round: Boolean = false,
    onCancel: () -> Unit,
    onSave: (scale: Float, offset: Offset, rotation: Float, cropRect: Rect, containerSize: Size) -> Unit
) {
    // On black in every theme: the dark look's colours
    val colors = rememberStageColors()
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var rotationAngle by remember { mutableFloatStateOf(0f) }
    var selectedAspect by remember { mutableStateOf(CropAspectRatio.FREE) }
    val locked by rememberUpdatedState(lockedRatio)

    var containerSize by remember { mutableStateOf(Size.Zero) }
    var isTransforming by remember { mutableStateOf(false) }

    val originalWidth = bitmap.width
    val originalHeight = bitmap.height

    fun frame() = CropMath.frame(locked ?: selectedAspect.ratio, containerSize)

    // With a locked shape: zoom no less than what covers the frame and pan no further than its edges, turned or not
    fun keepCropFilled() {
        if (locked == null || containerSize == Size.Zero) return
        val (zoom, place) = CropMath.filled(
            CropMath.fit(originalWidth, originalHeight, containerSize), frame(), containerSize, scale, offset, rotationAngle
        )
        scale = zoom
        offset = place
    }

    /** Turned to [degrees], the same angle said between -180 and 180 as the slider has it. */
    fun turn(degrees: Float) {
        rotationAngle = if (degrees in -180f..180f) degrees else degrees - 360f * floor((degrees + 180f) / 360f)
        keepCropFilled()
    }
    LaunchedEffect(containerSize, locked) { keepCropFilled() }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StageButton(Icons.Rounded.Close, stringResource(Res.string.cancel), onClick = onCancel)
            // As wide as the two buttons on the other side, so the title is in the middle
            Spacer(Modifier.size(Redesign.TopControl))
            Text(
                stringResource(Res.string.image_editor_title), color = Color.White, fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).semantics { heading() }
            )
            StageButton(Icons.Rounded.Refresh, stringResource(Res.string.reset)) {
                scale = 1f
                offset = Offset.Zero
                rotationAngle = 0f
                selectedAspect = CropAspectRatio.FREE
                keepCropFilled()
            }
            StageButton(Icons.Rounded.Check, stringResource(Res.string.save), body = colors.action, ink = colors.onAction) {
                if (containerSize != Size.Zero) onSave(scale, offset, rotationAngle, frame(), containerSize)
            }
        }

        // Image Canvas / Editor Workspace (constrained between top bar and bottom controls)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .graphicsLayer { clip = true }
                .onGloballyPositioned { coordinates ->
                    containerSize = Size(
                        coordinates.size.width.toFloat(),
                        coordinates.size.height.toFloat()
                    )
                }
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, rotation ->
                        isTransforming = true
                        scale = (scale * zoom).coerceIn(0.5f, 5f)
                        offset = offset + pan
                        turn(rotationAngle + rotation)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            if (containerSize != Size.Zero) {
                // Calculate display size for the image (fit inside container)
                val (baseWidth, baseHeight) = CropMath.fit(originalWidth, originalHeight, containerSize)

                // Render image with transformations
                androidx.compose.foundation.Image(
                    bitmap = bitmap,
                    contentDescription = null,
                    modifier = Modifier
                        .size(
                            width = with(LocalDensity.current) { baseWidth.toDp() },
                            height = with(LocalDensity.current) { baseHeight.toDp() }
                        )
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = offset.x
                            translationY = offset.y
                            rotationZ = rotationAngle
                        }
                )

                // Crop Overlay Window
                CropOverlay(cropRect = frame(), containerSize = containerSize, showGrid = isTransforming, round = round)
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal)).padding(horizontal = 24.dp).padding(top = 8.dp, bottom = floatingButtonBottom()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
                StageButton(Icons.AutoMirrored.Rounded.RotateLeft, stringResource(Res.string.image_editor_rotate_cd)) { turn(rotationAngle - 90f) }
                Column(Modifier.weight(1f)) {
                    Text(
                        "${rotationAngle.roundToInt()}\u00B0", color = Color.White, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.End)
                    )
                    val rotate = stringResource(Res.string.image_editor_rotate_cd)
                    RedesignSlider(
                        value = rotationAngle,
                        onValueChange = {
                            isTransforming = true
                            turn(it)
                        },
                        colors = colors, range = -180f..180f, modifier = Modifier.semantics { contentDescription = rotate },
                        onFinished = { isTransforming = false }
                    )
                }
            }
            if (lockedRatio == null) Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CropAspectRatio.entries.forEach { aspect ->
                    val on = selectedAspect == aspect
                    Box(
                        Modifier.weight(1f).heightIn(min = Redesign.TopControl)
                            .redesignButton(CircleShape, if (on) colors.action else StageBody) { selectedAspect = aspect }
                            .semantics { selected = on },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            stringResource(aspect.labelRes), fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold,
                            color = if (on) colors.onAction else Color.White, maxLines = 1
                        )
                    }
                }
            }
        }
    }

    // Reset isTransforming overlay state when gestures stop
    LaunchedEffect(scale, offset, rotationAngle) {
        kotlinx.coroutines.delay(800)
        isTransforming = false
    }
}

@Composable
fun CropOverlay(
    cropRect: Rect,
    containerSize: Size,
    showGrid: Boolean,
    round: Boolean = false
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        // Draw the dim background
        val path = Path().apply {
            // Add entire container bounds
            addRect(Rect(0f, 0f, containerSize.width, containerSize.height))
            // Cut out the cropRect viewport
            val cutoutPath = Path().apply {
                if (round) addOval(cropRect) else addRect(cropRect)
            }
            op(this, cutoutPath, androidx.compose.ui.graphics.PathOperation.Difference)
        }
        drawPath(path = path, color = Color.Black.copy(alpha = 0.6f))

        // Draw crop frame border
        val border = Stroke(width = 2.dp.toPx())
        if (round) drawOval(Color.White, cropRect.topLeft, cropRect.size, style = border)
        else drawRect(Color.White, cropRect.topLeft, cropRect.size, style = border)

        // Draw Rule of Thirds grid guidelines if user is transforming the image
        if (showGrid) {
            val oneThirdW = cropRect.width / 3f
            val oneThirdH = cropRect.height / 3f

            // Vertical grid lines
            drawLine(
                color = Color.White.copy(alpha = 0.5f),
                start = Offset(cropRect.left + oneThirdW, cropRect.top),
                end = Offset(cropRect.left + oneThirdW, cropRect.bottom),
                strokeWidth = 1.dp.toPx()
            )
            drawLine(
                color = Color.White.copy(alpha = 0.5f),
                start = Offset(cropRect.left + 2 * oneThirdW, cropRect.top),
                end = Offset(cropRect.left + 2 * oneThirdW, cropRect.bottom),
                strokeWidth = 1.dp.toPx()
            )

            // Horizontal grid lines
            drawLine(
                color = Color.White.copy(alpha = 0.5f),
                start = Offset(cropRect.left, cropRect.top + oneThirdH),
                end = Offset(cropRect.right, cropRect.top + oneThirdH),
                strokeWidth = 1.dp.toPx()
            )
            drawLine(
                color = Color.White.copy(alpha = 0.5f),
                start = Offset(cropRect.left, cropRect.top + 2 * oneThirdH),
                end = Offset(cropRect.right, cropRect.top + 2 * oneThirdH),
                strokeWidth = 1.dp.toPx()
            )
        }
    }
}
