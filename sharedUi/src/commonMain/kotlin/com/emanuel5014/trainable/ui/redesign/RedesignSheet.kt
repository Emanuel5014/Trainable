package com.emanuel5014.trainable.ui.redesign

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.close
import com.kyant.shapes.RoundedRectangle
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/** The body of what opens over a page (sheets, the routine's preview). */
val RedesignColors.sheet: Color
    get() = when {
        material -> cardHigh
        dark -> Color(0xFF121214)
        else -> Color(0xFFFCFCFE)
    }

/** The hairline around [sheet], which keeps it apart from a page of nearly the same colour. */
val RedesignColors.sheetRim: Color
    get() = if (material) Color.Transparent else if (dark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.08f)

private val SheetInset = 4.dp
private val SheetRadius = 44.dp

/** Above this the navigation bar has buttons: the sheet stays over them instead of reaching the edge. */
private val ButtonsInset = 40.dp

/**
 * The redesign's sheet: it floats [SheetInset] from the edges of the screen, all its corners round, with the handle,
 * [title] and the button that closes it. The content scrolls under them.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RedesignSheet(title: String, colors: RedesignColors, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        shape = RectangleShape,
        containerColor = Color.Transparent,
        contentColor = colors.on,
        tonalElevation = 0.dp,
        scrimColor = Color.Black.copy(alpha = if (colors.dark) 0.45f else 0.22f),
        dragHandle = null,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) }
    ) {
        val navigation = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val buttons = navigation > ButtonsInset
        val shape = RoundedRectangle(SheetRadius)
        RedesignText {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SheetInset)
                    .padding(bottom = if (buttons) navigation + SheetInset else SheetInset)
                    .background(colors.sheet, shape)
                    .border(0.5.dp, colors.sheetRim, shape)
                    .clip(shape)
            ) {
                Box(
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(top = 8.dp)
                        .size(width = 36.dp, height = 5.dp)
                        .background(colors.on.copy(alpha = 0.22f), CircleShape)
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 16.dp, top = 8.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        fontSize = 22.sp,
                        lineHeight = 28.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.on,
                        modifier = Modifier.weight(1f).semantics { heading() }
                    )
                    Box(
                        modifier = Modifier
                            .size(Redesign.TopControl)
                            .clip(CircleShape)
                            .background(colors.track)
                            .redesignPress(role = Role.Button) {
                                scope.launch { state.hide() }.invokeOnCompletion { if (!state.isVisible) onDismiss() }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.close), tint = colors.on, modifier = Modifier.size(22.dp))
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                        .padding(bottom = if (buttons) 16.dp else 16.dp + navigation / 2),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    content = content
                )
            }
        }
    }
}
