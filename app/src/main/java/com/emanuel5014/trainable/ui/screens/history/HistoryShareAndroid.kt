package com.emanuel5014.trainable.ui.screens.history

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import com.emanuel5014.trainable.R
import com.emanuel5014.trainable.data.local.entity.ExerciseEntity
import com.emanuel5014.trainable.data.local.relation.PlanExerciseWithDetails
import com.emanuel5014.trainable.data.local.relation.SessionWithDetails
import com.emanuel5014.trainable.ui.components.BottomBarManager
import com.emanuel5014.trainable.ui.components.LocalDistanceUnit
import com.emanuel5014.trainable.ui.components.WorkoutShareCard
import com.emanuel5014.trainable.ui.components.captureViewToBitmap
import com.emanuel5014.trainable.ui.components.heart.ShareHeart
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.util.ShareUtils
import android.graphics.Bitmap

/**
 * Sharing a workout of the shared history as an image: the card is drawn off screen into a bitmap, previewed, then
 * saved to the gallery or shared (ShareUtils).
 */
@Composable
fun rememberAndroidHistoryShareUi(): HistoryShareUi {
    val context = LocalContext.current
    var sessionToShare by remember { mutableStateOf<AndroidShareRequest?>(null) }
    // The request behind the image on screen: the heart-rate switch draws it again with or without the heart rate
    var shownRequest by remember { mutableStateOf<AndroidShareRequest?>(null) }
    val includeHeartNow = remember { mutableStateOf(true) }
    var capturedBitmapToPreview by remember { mutableStateOf<Bitmap?>(null) }

    DisposableEffect(capturedBitmapToPreview) {
        if (capturedBitmapToPreview != null) {
            BottomBarManager.isVisibleOverride = false
            BottomBarManager.swipeLocked = true
        }
        onDispose {
            BottomBarManager.isVisibleOverride = true
            BottomBarManager.swipeLocked = false
        }
    }

    BackHandler(capturedBitmapToPreview != null) { capturedBitmapToPreview = null }

    return object : HistoryShareUi {
        override val available: Boolean get() = true

        override fun share(session: SessionWithDetails, planName: String, planExercises: List<PlanExerciseWithDetails>?, heart: ShareHeart?) {
            sessionToShare = AndroidShareRequest(session, planName, planExercises, heart, includeHeartNow.value)
        }

        @Composable
        override fun Overlay(
            languageCode: String,
            weightUnit: String,
            showPrescription: Boolean,
            exercises: Map<Int, ExerciseEntity>,
            includeHeart: Boolean,
            onIncludeHeartChange: (Boolean) -> Unit
        ) {
        SideEffect { includeHeartNow.value = includeHeart }
        // The card is drawn in a view of its own: it gets the distance unit handed over explicitly
        val distanceUnit = LocalDistanceUnit.current
        val colors = rememberRedesignColors()
        val pendingRequest = sessionToShare
        val preview = capturedBitmapToPreview
        SharePreviewLayer(
            open = pendingRequest != null || preview != null,
            picture = remember(preview) { preview?.asImageBitmap() },
            heart = shownRequest?.takeIf { it.heart != null }?.includeHeart,
            onHeartChange = { include ->
                onIncludeHeartChange(include)
                // Drawn again behind the preview, which keeps the old image until the new one is ready
                if (sessionToShare == null) sessionToShare = shownRequest?.copy(includeHeart = include)
            },
            saving = false,
            onSave = {
                val saved = preview != null && ShareUtils.saveBitmapToGallery(context, preview, "Workout")
                Toast.makeText(context, context.getString(if (saved) R.string.image_saved_gallery else R.string.failed_save_image), Toast.LENGTH_SHORT).show()
            },
            onShare = {
                if (preview != null) ShareUtils.shareBitmap(context, preview)
                capturedBitmapToPreview = null
            },
            onDismiss = { if (preview != null) capturedBitmapToPreview = null }
        )
        if (pendingRequest != null) Box(
            modifier = Modifier
                .alpha(0f)
                .zIndex(-100f)
                .fillMaxWidth()
                .wrapContentHeight(align = Alignment.Top, unbounded = true)
        ) {
            AndroidView(
                factory = { ctx ->
                    ComposeView(ctx).apply {
                        setContent {
                            CompositionLocalProvider(LocalDistanceUnit provides distanceUnit) {
                                WorkoutShareCard(
                                    sessionDetails = pendingRequest.session,
                                    planName = pendingRequest.planName,
                                    languageCode = languageCode,
                                    weightUnit = weightUnit,
                                    planExercises = pendingRequest.planExercises,
                                    showPrescription = showPrescription,
                                    exercisesById = exercises,
                                    heart = pendingRequest.heart?.takeIf { pendingRequest.includeHeart },
                                    colors = colors
                                )
                            }
                        }
                    }
                },
                update = { view ->
                    view.post {
                        capturedBitmapToPreview = captureViewToBitmap(view)
                        shownRequest = pendingRequest
                        sessionToShare = null
                    }
                }
            )
        }
        }
    }
}

/** A workout to draw as an image, with or without its heart rate. */
private data class AndroidShareRequest(
    val session: SessionWithDetails,
    val planName: String,
    val planExercises: List<PlanExerciseWithDetails>?,
    val heart: ShareHeart?,
    val includeHeart: Boolean
)
