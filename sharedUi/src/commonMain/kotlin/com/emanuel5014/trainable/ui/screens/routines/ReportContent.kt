package com.emanuel5014.trainable.ui.screens.routines

import com.emanuel5014.trainable.ui.redesign.windowSides
import com.emanuel5014.trainable.ui.redesign.pageSides
import com.emanuel5014.trainable.ui.components.scaffoldButtonBottom
import com.emanuel5014.trainable.ui.redesign.redesignPress
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.emanuel5014.trainable.ui.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.report.HtmlReportFormatter
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.export_successful
import com.emanuel5014.trainable.sharedui.resources.report
import com.emanuel5014.trainable.sharedui.resources.report_preview
import com.emanuel5014.trainable.sharedui.resources.save
import com.emanuel5014.trainable.sharedui.resources.share
import com.emanuel5014.trainable.ui.components.GymLoadingIndicator
import com.emanuel5014.trainable.ui.glass.GlassSource
import com.emanuel5014.trainable.ui.glass.actionGlass
import com.emanuel5014.trainable.ui.glass.actionGlassContainer
import com.emanuel5014.trainable.ui.glass.actionGlassSource
import com.emanuel5014.trainable.ui.glass.rememberActionGlassSource
import com.emanuel5014.trainable.ui.redesign.PageHeader
import com.emanuel5014.trainable.ui.redesign.PageTopBar
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignText
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.util.bodyPadding
import com.emanuel5014.trainable.ui.util.scrollEndInset
import org.jetbrains.compose.resources.stringResource

/**
 * The report's preview with Save and Share. Writing the file, sharing it and showing the HTML ([preview]) are the
 * platform's.
 */
@Composable
fun ReportContent(
    state: ReportModel,
    onNavigateBack: () -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit,
    /** Shows the page; [endInset] is the room its end keeps for the bottom area the page runs under (iOS). */
    preview: @Composable (html: String, modifier: Modifier, endInset: androidx.compose.ui.unit.Dp) -> Unit
) {
    val uiState by state.uiState.collectAsState()
    val showMessage = com.emanuel5014.trainable.ui.components.LocalShowMessage.current
    val savedText = stringResource(Res.string.export_successful)

    LaunchedEffect(uiState.saveSuccess) {
        if (uiState.saveSuccess) {
            showMessage(savedText)
            state.clearSaveSuccess()
        }
    }

    val colors = rememberRedesignColors()
    val actionGlass = rememberActionGlassSource()
    Scaffold(
        containerColor = colors.page,
        floatingActionButton = { if (uiState.html != null) ReportActions(actionGlass, colors, onSave, onShare, Modifier.scaffoldButtonBottom()) }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = paddingValues.calculateTopPadding(), bottom = paddingValues.bodyPadding().calculateBottomPadding())
        ) {
            // Only the header is recorded for the buttons' glass, never the preview: the glass draws its recording again
            // through a blur, and a WebView drawn into such an off-screen layer flickers and then crashes the app
            // (Chromium's Vulkan draw on the Pixel). Over the page the buttons bend the plain screen background.
            RedesignText {
                Column(Modifier.actionGlassSource(actionGlass)) {
                    // The page scrolls inside its own view: the big title stays, the small one is never needed
                    PageTopBar(title = "", titleAlpha = { 0f }, colors = colors, onBack = onNavigateBack)
                    PageHeader(
                        stringResource(Res.string.report_preview), stringResource(Res.string.report), colors, null,
                        Modifier.padding(pageSides()).padding(start = Redesign.Margin, end = Redesign.Margin, top = 4.dp, bottom = 12.dp)
                    )
                }
            }

            if (uiState.isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    GymLoadingIndicator()
                }
            } else if (uiState.error != null) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = uiState.error.orEmpty(), color = colors.onVariant, textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 40.dp)
                    )
                }
            } else if (uiState.html != null) {
                // The preview follows the app's light or dark; the saved and shared file follows whoever opens it
                val dark = androidx.compose.material3.MaterialTheme.colorScheme.surface.luminance() < 0.5f
                val html = uiState.html!!
                val previewHtml = androidx.compose.runtime.remember(html, dark) { HtmlReportFormatter.withScheme(html, dark) }
                preview(previewHtml, Modifier.fillMaxSize().padding(windowSides()), paddingValues.scrollEndInset())
            }
        }
    }
}

/** Save and Share in one capsule over the page. */
@Composable
private fun ReportActions(glass: GlassSource?, colors: RedesignColors, onSave: () -> Unit, onShare: () -> Unit, modifier: Modifier = Modifier) {
    val shape = if (colors.material) RoundedCornerShape(20.dp) else CircleShape
    Row(
        modifier = modifier
            .height(56.dp)
            .actionGlass(glass, colors.action, cornerRadius = if (colors.material) 20.dp else null)
            .clip(shape)
            .background(actionGlassContainer(glass, colors.action)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ReportAction(Icons.Rounded.Download, stringResource(Res.string.save), colors, Modifier.padding(start = 20.dp, end = 16.dp), onSave)
        Box(Modifier.size(width = 1.dp, height = 24.dp).background(colors.onAction.copy(alpha = 0.25f)))
        ReportAction(Icons.Rounded.Share, stringResource(Res.string.share), colors, Modifier.padding(start = 16.dp, end = 20.dp), onShare)
    }
}

@Composable
private fun ReportAction(icon: ImageVector, label: String, colors: RedesignColors, inset: Modifier, onClick: () -> Unit) = Row(
    modifier = Modifier.fillMaxHeight().redesignPress(role = Role.Button, onClick = onClick).then(inset),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.CenterVertically
) {
    Icon(icon, contentDescription = null, tint = colors.onAction, modifier = Modifier.size(20.dp))
    Text(label, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.sp, color = colors.onAction, maxLines = 1)
}
