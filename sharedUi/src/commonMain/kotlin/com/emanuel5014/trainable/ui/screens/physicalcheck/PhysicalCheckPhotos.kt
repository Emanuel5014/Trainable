package com.emanuel5014.trainable.ui.screens.physicalcheck

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrokenImage
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.close
import com.emanuel5014.trainable.sharedui.resources.delete
import com.emanuel5014.trainable.sharedui.resources.physical_check_delete_photo_message
import com.emanuel5014.trainable.sharedui.resources.physical_check_delete_photo_title
import com.emanuel5014.trainable.ui.redesign.RedesignConfirm
import com.emanuel5014.trainable.ui.redesign.RedesignText
import com.emanuel5014.trainable.ui.redesign.StageButton
import com.emanuel5014.trainable.ui.redesign.StageRed
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource

/** The photos on black, one page each, with the way out and the one that takes the shown photo away. */
@Composable
fun PhysicalCheckFullscreenViewer(
    filenames: List<String>,
    initialIndex: Int,
    viewModel: PhysicalCheckModel,
    onDismiss: () -> Unit,
    onDeletePhoto: ((Int) -> Unit)? = null
) {
    val pagerState = rememberPagerState(initialPage = initialIndex) { filenames.size }
    var isZoomed by remember { mutableStateOf(false) }
    var confirming by remember { mutableStateOf(false) }

    PhotoStage(
        title = if (filenames.size > 1) "${pagerState.currentPage + 1} / ${filenames.size}" else null,
        onDismiss = onDismiss, onDelete = if (onDeletePhoto != null) ({ confirming = true }) else null
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            userScrollEnabled = !isZoomed,
            beyondViewportPageCount = 1,
            // No stretch past the first and last photo, as in the sheet
            overscrollEffect = null
        ) { page ->
            ZoomablePhoto(onZoomChanged = { if (pagerState.currentPage == page) isZoomed = it }) { modifier ->
                DecryptedImage(filenames[page], viewModel, modifier, rounded = true)
            }
        }
    }

    if (confirming && onDeletePhoto != null) DeletePhotoDialog(onDismiss = { confirming = false }) {
        confirming = false
        onDeletePhoto(pagerState.currentPage)
    }
}

/** A just taken photo on black. */
@Composable
internal fun NewPhotoPreview(bytes: ByteArray, onDismiss: () -> Unit, onDelete: () -> Unit) = PhotoStage(null, onDismiss, onDelete) {
    ZoomablePhoto(onZoomChanged = {}) { modifier -> BytesImage(bytes, modifier, rounded = true) }
}

@Composable
internal fun DeletePhotoDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) = RedesignConfirm(
    stringResource(Res.string.physical_check_delete_photo_title), stringResource(Res.string.physical_check_delete_photo_message),
    stringResource(Res.string.delete), rememberRedesignColors(), onDismiss, danger = true, onConfirm = onConfirm
)

/** Black in every theme: its buttons have colours of their own. */
@Composable
private fun PhotoStage(title: String?, onDismiss: () -> Unit, onDelete: (() -> Unit)?, content: @Composable () -> Unit) = RedesignText {
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        content()
        Box(Modifier.fillMaxWidth().safeDrawingPadding().padding(horizontal = 16.dp, vertical = 10.dp)) {
            StageButton(Icons.Rounded.Close, stringResource(Res.string.close), onClick = onDismiss)
            if (title != null) Text(
                title, fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.align(Alignment.Center)
            )
            if (onDelete != null) StageButton(
                Icons.Rounded.Delete, stringResource(Res.string.delete), Modifier.align(Alignment.CenterEnd), ink = StageRed, onClick = onDelete
            )
        }
    }
}

/** A photo that two fingers make larger and one then moves. */
@Composable
private fun ZoomablePhoto(onZoomChanged: (Boolean) -> Unit, photo: @Composable (Modifier) -> Unit) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var size by remember { mutableStateOf(IntSize.Zero) }
    val transform = rememberTransformableState { _, zoom, pan, _ ->
        scale = (scale * zoom).coerceIn(1f, 5f)
        val roomX = size.width * (scale - 1f) / 2f
        val roomY = size.height * (scale - 1f) / 2f
        offset = if (scale <= 1f) Offset.Zero else Offset(
            (offset.x + pan.x * scale).coerceIn(-roomX, roomX), (offset.y + pan.y * scale).coerceIn(-roomY, roomY)
        )
    }
    LaunchedEffect(scale > 1f) { onZoomChanged(scale > 1f) }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        photo(
            Modifier
                .fillMaxWidth()
                .aspectRatio(0.75f)
                .padding(16.dp)
                .onSizeChanged { size = it }
                .graphicsLayer { scaleX = scale; scaleY = scale; translationX = offset.x; translationY = offset.y }
                .transformable(transform, canPan = { scale > 1f })
        )
    }
}

/** A stored photo, deciphered when the vault is on; a quiet body while it is read. */
@Composable
fun DecryptedImage(filename: String, viewModel: PhysicalCheckModel, modifier: Modifier = Modifier, contentScale: ContentScale = ContentScale.Crop, rounded: Boolean = false) {
    val photo by produceState<LoadedPhoto?>(null, filename) { value = LoadedPhoto(viewModel.getPhotoBytes(filename)?.let { decode(it) }) }
    PhotoOrBody(photo, modifier, contentScale, rounded)
}

@Composable
internal fun BytesImage(bytes: ByteArray, modifier: Modifier = Modifier, contentScale: ContentScale = ContentScale.Crop, rounded: Boolean = false) {
    val photo by produceState<LoadedPhoto?>(null, bytes) { value = LoadedPhoto(decode(bytes)) }
    PhotoOrBody(photo, modifier, contentScale, rounded)
}

/** What came out of reading a photo: no [bitmap] when it is not an image. */
private class LoadedPhoto(val bitmap: ImageBitmap?)

private suspend fun decode(bytes: ByteArray): ImageBitmap? = withContext(Dispatchers.Default) { decodePhotoBitmap(bytes) }

@Composable
private fun PhotoOrBody(photo: LoadedPhoto?, modifier: Modifier, contentScale: ContentScale, rounded: Boolean) {
    val bitmap = photo?.bitmap
    if (bitmap != null && rounded) Box(modifier, contentAlignment = Alignment.Center) {
        Image(bitmap, contentDescription = null, modifier = Modifier.aspectRatio(bitmap.width.toFloat() / bitmap.height).clip(RoundedCornerShape(28.dp)))
    } else if (bitmap != null) Image(bitmap, contentDescription = null, modifier = modifier, contentScale = contentScale)
    else Box(modifier.background(rememberRedesignColors().track), contentAlignment = Alignment.Center) {
        if (photo != null) Icon(Icons.Rounded.BrokenImage, contentDescription = null, tint = MaterialTheme.colorScheme.error)
    }
}
