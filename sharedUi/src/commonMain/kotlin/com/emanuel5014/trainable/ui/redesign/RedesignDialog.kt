package com.emanuel5014.trainable.ui.redesign

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.cancel
import com.kyant.shapes.RoundedRectangle
import org.jetbrains.compose.resources.stringResource

internal val DialogWidth = 300.dp
private val BenchDialogWidth = 480.dp
private val DialogButtonHeight = 48.dp
private val DialogButtonGap = 8.dp

/**
 * A small window in the middle of the screen: [title], a line or two under it, what it holds ([body]) and its
 * [buttons] at the bottom.
 */
@Composable
fun RedesignDialog(
    title: String,
    colors: RedesignColors,
    onDismiss: () -> Unit,
    text: String? = null,
    body: (@Composable ColumnScope.() -> Unit)? = null,
    /** Over the title. */
    mark: (@Composable () -> Unit)? = null,
    /** A calendar needs more room than the words of a question. */
    width: Dp = DialogWidth,
    buttons: @Composable () -> Unit
) {
    val shape = RoundedRectangle(Redesign.BigCardRadius)
    val apart = offTheFold()
    val narrow = width <= DialogWidth && apart == null
    // Over or under a fold there is little height: a wider window shows more of what it asks
    val room = if (apart != null && benchFold != null) maxOf(width, BenchDialogWidth) else width
    Dialog(onDismiss, if (colors.frosted) veiledDialogProperties(narrow) else DialogProperties(usePlatformDefaultWidth = narrow)) {
        if (colors.frosted) BareWindow(still = false)
        val frost = frostBehind(veil = true)
        RedesignText { BesideTheFold(apart, onDismiss) {
            Column(
                modifier = Modifier
                    .imePadding()
                    .padding(horizontal = if (narrow) 0.dp else 16.dp)
                    .widthIn(max = room)
                    .fillMaxWidth()
                    // A value typed over it leaves the window: its edge cannot blur with the rest, the platform cuts it there
                    .then(if (frost != null) Modifier.graphicsLayer { alpha = 1f - PageBlur.amount } else Modifier)
                    .clip(shape)
                    .background(colors.sheetBody)
                    .border(0.5.dp, colors.sheetRim, shape)
                    // With the room around what it holds: a button on the edge of what blurs would run down from it
                    .then(if (frost != null) Modifier.frostedUnder(frost) else Modifier)
                    .padding(horizontal = 16.dp)
                    .padding(top = 24.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Long texts and large fonts scroll: the buttons always stay on screen
                Column(
                    modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (mark != null) Box(Modifier.padding(bottom = 14.dp)) { mark() }
                    Text(
                        text = title, fontSize = 19.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold, color = colors.on,
                        textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 6.dp).semantics { heading() }
                    )
                    if (text != null) Text(
                        text = text, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium, color = colors.onVariant,
                        textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 6.dp).padding(top = 8.dp)
                    )
                    if (body != null) Column(Modifier.fillMaxWidth().padding(top = 18.dp), content = body)
                }
                buttons()
            }
        } }
    }
}

/**
 * The window the [content] is in lies in the middle of the screen: with what [apart] keeps free on one side of it, the
 * content is in the middle of the other. A touch there is still one outside the content.
 */
@Composable
private fun BesideTheFold(apart: PaddingValues?, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    if (apart == null) return content()
    val dismiss by rememberUpdatedState(onDismiss)
    Box(Modifier.pointerInput(Unit) { detectTapGestures { dismiss() } }.padding(apart)) {
        Box(Modifier.pointerInput(Unit) { detectTapGestures {} }) { content() }
    }
}

/**
 * The two buttons of a window side by side, the quiet one first; one over the other, the main one on top, when a
 * label does not fit its half.
 */
@Composable
fun DialogButtons(
    confirmLabel: String,
    colors: RedesignColors,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    dismissLabel: String = stringResource(Res.string.cancel),
    danger: Boolean = false,
    /** The quiet button takes something away (a date, a value). */
    dismissDanger: Boolean = false,
    enabled: Boolean = true
) = Layout(
    content = {
        SheetButton(dismissLabel, colors, height = DialogButtonHeight, main = dismissDanger, danger = dismissDanger, onClick = onDismiss)
        SheetButton(confirmLabel, colors, main = true, danger = danger, enabled = enabled, height = DialogButtonHeight, onClick = onConfirm)
    },
    modifier = Modifier.fillMaxWidth()
) { (dismiss, confirm), constraints ->
    val gap = DialogButtonGap.roundToPx()
    val half = (constraints.maxWidth - gap) / 2
    val height = DialogButtonHeight.roundToPx()
    val fits = maxOf(dismiss.maxIntrinsicWidth(height), confirm.maxIntrinsicWidth(height)) <= half
    val each = Constraints.fixed(if (fits) half else constraints.maxWidth, height)
    val quiet = dismiss.measure(each)
    val main = confirm.measure(each)
    if (fits) layout(constraints.maxWidth, height) {
        quiet.placeRelative(0, 0)
        main.placeRelative(half + gap, 0)
    } else layout(constraints.maxWidth, height * 2 + gap) {
        main.placeRelative(0, 0)
        quiet.placeRelative(0, height + gap)
    }
}

/** Asks before doing something; [danger] paints the button that does it red (deleting, losing something). */
@Composable
fun RedesignConfirm(
    title: String,
    text: String,
    confirmLabel: String,
    colors: RedesignColors,
    onDismiss: () -> Unit,
    danger: Boolean = false,
    dismissLabel: String = stringResource(Res.string.cancel),
    onConfirm: () -> Unit
) = RedesignDialog(title = title, colors = colors, onDismiss = onDismiss, text = text) {
    DialogButtons(
        confirmLabel = confirmLabel, colors = colors, onDismiss = onDismiss, onConfirm = onConfirm,
        dismissLabel = dismissLabel, danger = danger
    )
}
