package com.emanuel5014.trainable.ui.components

import com.emanuel5014.trainable.ui.redesign.frostPage
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.emanuel5014.trainable.data.local.entity.WorkoutPlanImageEntity
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.add_photo
import com.emanuel5014.trainable.sharedui.resources.camera
import com.emanuel5014.trainable.sharedui.resources.delete
import com.emanuel5014.trainable.sharedui.resources.gallery
import com.emanuel5014.trainable.sharedui.resources.remove_photo
import com.emanuel5014.trainable.sharedui.resources.routine_photo_remove_message
import com.emanuel5014.trainable.sharedui.resources.routine_photo_remove_title
import com.emanuel5014.trainable.sharedui.resources.select_photo_source
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignConfirm
import com.emanuel5014.trainable.ui.redesign.RedesignSheet
import com.emanuel5014.trainable.ui.redesign.SheetRow
import com.emanuel5014.trainable.ui.redesign.SheetRowSeparator
import com.emanuel5014.trainable.ui.redesign.SheetRows
import com.emanuel5014.trainable.ui.redesign.redesignPress
import com.emanuel5014.trainable.ui.redesign.redesignSurface
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.util.fullscreenDialogProperties
import com.emanuel5014.trainable.ui.util.fullscreenDialogTopInset
import org.jetbrains.compose.resources.stringResource

/** The camera and gallery of one routine photo strip, from [RoutinePhotoPlatform.rememberSources]. */
class RoutinePhotoSources(val takePhoto: () -> Unit, val pickFromGallery: () -> Unit)

/** What the routine photos need from each platform: drawing a stored photo, adding one, deleting its file. */
interface RoutinePhotoPlatform {
    /** Draws the photo stored at [uri] (a path as saved in the database). */
    @Composable
    fun Image(uri: String, modifier: Modifier, contentScale: ContentScale)

    /**
     * Camera and gallery for one strip. [onAdded] gets the stored path of a new photo; [onFinished] runs when a
     * picker or the camera closes (also without a photo), not when the camera permission is refused.
     */
    @Composable
    fun rememberSources(onAdded: (String) -> Unit, onFinished: () -> Unit): RoutinePhotoSources

    /** Removes the photo file at [uri] when it is one of the app's own files. */
    fun deleteFile(uri: String)
}

@Composable
fun RoutineImagePicker(
    images: List<WorkoutPlanImageEntity>,
    onImageAdd: (String) -> Unit,
    onImageRemove: (WorkoutPlanImageEntity) -> Unit,
    platform: RoutinePhotoPlatform,
    modifier: Modifier = Modifier
) {
    var selectedImageIndex by remember { mutableStateOf<Int?>(null) }

    // Read once: on iOS the dialog's content recomposes once more while it closes, after the index became null
    val openIndex = selectedImageIndex
    if (openIndex != null) {
        Dialog(
            onDismissRequest = { selectedImageIndex = null },
            properties = fullscreenDialogProperties()
        ) {
            Box(Modifier.frostPage()) {
                FullscreenImageViewerContent(
                    images = images,
                    initialIndex = openIndex,
                    platform = platform,
                    onDismiss = { selectedImageIndex = null }
                )
            }
        }
    }

    ImagePickerContent(
        images = images,
        onImageAdd = onImageAdd,
        onImageRemove = onImageRemove,
        onImageClick = { clickedImage ->
            selectedImageIndex = images.indexOf(clickedImage).takeIf { it != -1 }
        },
        platform = platform,
        modifier = modifier
    )
}

@Composable
private fun ImagePickerContent(
    images: List<WorkoutPlanImageEntity>,
    onImageAdd: (String) -> Unit,
    onImageRemove: (WorkoutPlanImageEntity) -> Unit,
    onImageClick: (WorkoutPlanImageEntity) -> Unit,
    platform: RoutinePhotoPlatform,
    modifier: Modifier = Modifier
) {
    val colors = rememberRedesignColors()
    var choosing by remember { mutableStateOf(false) }
    val sources = platform.rememberSources(onAdded = onImageAdd, onFinished = { choosing = false })
    if (choosing) RedesignSheet(stringResource(Res.string.select_photo_source), colors, onDismiss = { choosing = false }) {
        SheetRows(colors) {
            SheetRow(Icons.Rounded.PhotoCamera, stringResource(Res.string.camera), colors, filled = true) { sources.takePhoto() }
            SheetRowSeparator(colors)
            SheetRow(Icons.Rounded.PhotoLibrary, stringResource(Res.string.gallery), colors, filled = true) { sources.pickFromGallery() }
        }
    }

    // Nothing to show yet: a slim button instead of a big empty tile
    if (images.isEmpty()) {
        Row(
            modifier = modifier
                .padding(horizontal = Redesign.Margin)
                .redesignSurface(CircleShape, colors.cardMid)
                .clip(CircleShape)
                .redesignPress(role = Role.Button) { choosing = true }
                .heightIn(min = Redesign.TopControl)
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = colors.accent, modifier = Modifier.size(22.dp))
            Text(stringResource(Res.string.add_photo), fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on)
        }
        return
    }

    // The X deletes the photo file too: asked first, like the photos of a physical check
    var imageToRemove by remember { mutableStateOf<WorkoutPlanImageEntity?>(null) }
    imageToRemove?.let { image ->
        RedesignConfirm(
            title = stringResource(Res.string.routine_photo_remove_title),
            text = stringResource(Res.string.routine_photo_remove_message),
            confirmLabel = stringResource(Res.string.delete),
            colors = colors,
            danger = true,
            onDismiss = { imageToRemove = null }
        ) {
            imageToRemove = null
            onImageRemove(image)
            platform.deleteFile(image.imageUri)
        }
    }

    val shape = RoundedCornerShape(24.dp)
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        // The strip runs to the edges of the screen, its first photo in line with the cards
        contentPadding = PaddingValues(horizontal = Redesign.Margin),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(images, key = { it.id }) { image ->
            Box(Modifier.size(PhotoTile).clip(shape).clickable { onImageClick(image) }) {
                platform.Image(uri = image.imageUri, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                // The touch target is wider than the circle it draws
                Box(
                    modifier = Modifier.align(Alignment.TopEnd).size(48.dp).clip(CircleShape).clickable(role = Role.Button) { imageToRemove = image },
                    contentAlignment = Alignment.Center
                ) {
                    Box(Modifier.size(32.dp).background(Color.Black.copy(alpha = 0.6f), CircleShape), contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.Close, contentDescription = stringResource(Res.string.remove_photo), tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
        item {
            Column(
                modifier = Modifier
                    .size(PhotoTile)
                    .redesignSurface(shape, colors.cardMid)
                    .clip(shape)
                    .redesignPress(role = Role.Button) { choosing = true }
                    .padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
            ) {
                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = colors.accent, modifier = Modifier.size(28.dp))
                Text(
                    stringResource(Res.string.add_photo), fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.Bold, color = colors.on,
                    textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private val PhotoTile = 112.dp

@Composable
private fun FullscreenImageViewerContent(
    images: List<WorkoutPlanImageEntity>,
    initialIndex: Int,
    platform: RoutinePhotoPlatform,
    onDismiss: () -> Unit
) {
    val pagerState = rememberPagerState(initialPage = initialIndex) { images.size }
    var isZoomed by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            userScrollEnabled = !isZoomed,
            beyondViewportPageCount = 1
        ) { page ->
            val image = images[page]

            ZoomableImage(
                imageUri = image.imageUri,
                platform = platform,
                onZoomChanged = { zoomed ->
                    if (pagerState.currentPage == page) {
                        isZoomed = zoomed
                    }
                }
            )
        }

        // Top controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .fullscreenDialogTopInset()
                .padding(16.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${pagerState.currentPage + 1} / ${images.size}",
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier
                    .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            )

            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .background(Color.Black.copy(alpha = 0.5f), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close",
                    tint = Color.White
                )
            }
        }
    }
}

@Composable
private fun ZoomableImage(
    imageUri: String,
    platform: RoutinePhotoPlatform,
    onZoomChanged: (Boolean) -> Unit
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }
    var imageSize by remember { mutableStateOf(IntSize.Zero) }

    val transformableState = rememberTransformableState { _, zoomChange, panChange, _ ->
        val oldScale = scale
        val newScale = (oldScale * zoomChange).coerceIn(1f, 5f)
        scale = newScale

        if (newScale <= 1f) {
            offsetX = 0f
            offsetY = 0f
            return@rememberTransformableState
        }

        val maxX = (imageSize.width * (newScale - 1f)) / 2f
        val maxY = (imageSize.height * (newScale - 1f)) / 2f

        val newOffsetX = offsetX + (panChange.x * newScale)
        val newOffsetY = offsetY + (panChange.y * newScale)

        offsetX = newOffsetX.coerceIn(-maxX, maxX)
        offsetY = newOffsetY.coerceIn(-maxY, maxY)
    }

    LaunchedEffect(scale) {
        onZoomChanged(scale > 1f)
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        platform.Image(
            uri = imageUri,
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { imageSize = it }
                .graphicsLayer(
                    scaleX = scale,
                    scaleY = scale,
                    translationX = offsetX,
                    translationY = offsetY
                )
                .transformable(
                    state = transformableState,
                    canPan = { scale > 1f }
                ),
            contentScale = ContentScale.Fit
        )
    }
}
