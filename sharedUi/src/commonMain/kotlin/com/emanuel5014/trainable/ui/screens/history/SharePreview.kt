package com.emanuel5014.trainable.ui.screens.history

import com.emanuel5014.trainable.ui.redesign.sheetRim
import com.emanuel5014.trainable.ui.redesign.sheet
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.close
import com.emanuel5014.trainable.sharedui.resources.heart_title
import com.emanuel5014.trainable.sharedui.resources.preparing_share
import com.emanuel5014.trainable.sharedui.resources.save
import com.emanuel5014.trainable.sharedui.resources.share
import com.emanuel5014.trainable.sharedui.resources.share_preview
import com.emanuel5014.trainable.ui.components.GymLoadingIndicator
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignChip
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignMotion
import com.emanuel5014.trainable.ui.redesign.RedesignText
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.SheetRoundButton
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.kyant.shapes.RoundedRectangle
import org.jetbrains.compose.resources.stringResource

/**
 * The window over the history while the picture of a workout is drawn ([picture] null) and then its preview, with the
 * switch of the heart rate, "Save" and "Share". It is a layer of the page and not a dialog: what the phone opens to
 * share comes from the page itself.
 */
@Composable
fun SharePreviewLayer(
    open: Boolean,
    picture: ImageBitmap?,
    /** Whether the heart rate is on the picture; null when the workout has none. */
    heart: Boolean?,
    onHeartChange: (Boolean) -> Unit,
    saving: Boolean,
    onSave: () -> Unit,
    onShare: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = rememberRedesignColors()
    // While it closes it still shows the last picture
    var shown by remember { mutableStateOf<ImageBitmap?>(null) }
    if (open) shown = picture
    AnimatedVisibility(
        open, Modifier.zIndex(200f), enter = fadeIn(tween(RedesignMotion.OPEN)), exit = fadeOut(tween(RedesignMotion.CLOSE))
    ) {
        Box(
            Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f)).pointerInput(Unit) { detectTapGestures { onDismiss() } }.safeDrawingPadding().padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            val shape = RoundedRectangle(Redesign.BigCardRadius)
            RedesignText {
                Column(
                    Modifier
                        .animateEnterExit(
                            scaleIn(tween(RedesignMotion.OPEN, easing = RedesignMotion.Smooth), 0.92f), scaleOut(tween(RedesignMotion.CLOSE), 0.96f)
                        )
                        .widthIn(max = 400.dp).fillMaxWidth().clip(shape).background(colors.sheet).border(0.5.dp, colors.sheetRim, shape)
                        .pointerInput(Unit) { detectTapGestures {} }
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp), horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val image = shown
                    if (image == null) Preparing(colors)
                    else Preview(image, colors, heart, onHeartChange, saving, onSave, onShare, onDismiss)
                }
            }
        }
    }
}

@Composable
private fun Preparing(colors: RedesignColors) {
    Text(
        stringResource(Res.string.preparing_share), fontSize = 19.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold, color = colors.on,
        textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp, start = 12.dp, end = 12.dp)
    )
    GymLoadingIndicator(Modifier.padding(bottom = 12.dp))
}

@Composable
private fun ColumnScope.Preview(
    image: ImageBitmap, colors: RedesignColors, heart: Boolean?, onHeartChange: (Boolean) -> Unit, saving: Boolean,
    onSave: () -> Unit, onShare: () -> Unit, onDismiss: () -> Unit
) {
    Row(Modifier.padding(start = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(Res.string.share_preview), fontSize = 20.sp, lineHeight = 25.sp, fontWeight = FontWeight.Bold, color = colors.on,
            modifier = Modifier.weight(1f).semantics { heading() }
        )
        SheetRoundButton(Icons.Rounded.Close, stringResource(Res.string.close), colors, enabled = !saving, size = Redesign.TopControl, onClick = onDismiss)
    }
    // A long workout scrolls: the buttons stay
    Box(Modifier.weight(1f, fill = false).clip(RoundedCornerShape(24.dp)).verticalScroll(rememberScrollState())) {
        Image(
            image, contentDescription = stringResource(Res.string.share_preview), contentScale = ContentScale.FillWidth,
            modifier = Modifier.fillMaxWidth().aspectRatio(image.width.toFloat() / image.height)
        )
    }
    if (heart != null) RedesignChip(
        stringResource(Res.string.heart_title), heart, colors, icon = if (heart) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder
    ) { onHeartChange(!heart) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SheetButton(stringResource(Res.string.save), colors, Modifier.weight(1f), icon = Icons.Rounded.Download, enabled = !saving, height = 48.dp, onClick = onSave)
        SheetButton(stringResource(Res.string.share), colors, Modifier.weight(1f), icon = Icons.Rounded.Share, main = true, enabled = !saving, height = 48.dp, onClick = onShare)
    }
}
