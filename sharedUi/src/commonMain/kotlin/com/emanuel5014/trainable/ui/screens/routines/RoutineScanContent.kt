package com.emanuel5014.trainable.ui.screens.routines

import com.emanuel5014.trainable.ui.redesign.redesignButton
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.ai.ScanDraft
import com.emanuel5014.trainable.data.ai.ScanPhase
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.ai_scan_continue
import com.emanuel5014.trainable.sharedui.resources.ai_scan_hide_thinking
import com.emanuel5014.trainable.sharedui.resources.ai_scan_phase_connecting
import com.emanuel5014.trainable.sharedui.resources.ai_scan_phase_generating
import com.emanuel5014.trainable.sharedui.resources.ai_scan_phase_model
import com.emanuel5014.trainable.sharedui.resources.ai_scan_phase_reading
import com.emanuel5014.trainable.sharedui.resources.ai_scan_show_thinking
import com.emanuel5014.trainable.sharedui.resources.ai_scan_source_title
import com.emanuel5014.trainable.sharedui.resources.ai_scan_stop
import com.emanuel5014.trainable.sharedui.resources.ai_scan_stop_confirm_desc
import com.emanuel5014.trainable.sharedui.resources.ai_scan_stop_confirm_title
import com.emanuel5014.trainable.sharedui.resources.ai_scan_thinking_placeholder
import com.emanuel5014.trainable.sharedui.resources.ai_scanning
import com.emanuel5014.trainable.sharedui.resources.camera
import com.emanuel5014.trainable.sharedui.resources.gallery
import com.emanuel5014.trainable.sharedui.resources.scan_draft_discard
import com.emanuel5014.trainable.sharedui.resources.scan_draft_discard_desc
import com.emanuel5014.trainable.sharedui.resources.scan_draft_discard_title
import com.emanuel5014.trainable.sharedui.resources.scan_draft_resume
import com.emanuel5014.trainable.sharedui.resources.scan_draft_subtitle
import com.emanuel5014.trainable.sharedui.resources.scan_draft_title
import com.emanuel5014.trainable.ui.components.GymLoadingIndicator
import com.emanuel5014.trainable.ui.components.shared.ScanConsentDialog
import com.emanuel5014.trainable.ui.redesign.Redesign
import com.emanuel5014.trainable.ui.redesign.RedesignCard
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignConfirm
import com.emanuel5014.trainable.ui.redesign.RedesignSheet
import com.emanuel5014.trainable.ui.redesign.RedesignText
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.SheetRoundButton
import com.emanuel5014.trainable.ui.redesign.redesignPress
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.redesign.sheet
import com.emanuel5014.trainable.ui.redesign.sheetRim
import com.emanuel5014.trainable.ui.theme.Error
import com.emanuel5014.trainable.ui.util.PlatformBackHandler
import com.kyant.shapes.RoundedRectangle
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

/** Shared scan entry, draft banner and review, with the platform's photo sources and error presentation. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <Metrics> rememberRoutineScanUi(
    model: RoutineScanModel<Metrics>,
    languageCode: String,
    photo: ScanPhotoUi,
    takePhoto: () -> Unit,
    pickPhoto: () -> Unit,
    savePhoto: (String) -> String?,
    showError: suspend (AiScanState.Error) -> Unit,
    resourceAnalytics: @Composable (Metrics, Boolean) -> Unit = { _, _ -> }
): RoutineScanUi {
    val uiState by model.detail.uiState.collectAsState()
    val aiScanAvailable by model.aiScanAvailable.collectAsState()
    val scanConsent by model.consent.collectAsState()
    val aiScanState by model.aiScanState.collectAsState()
    val scanDraft by model.scanDraft.collectAsState()
    var showDiscardDraftDialog by remember { mutableStateOf(false) }
    var showScanSourceSheet by remember { mutableStateOf(false) }

    LaunchedEffect(aiScanState) {
        val state = aiScanState
        if (state is AiScanState.Error) {
            showError(state)
            model.dismissScanResult()
        }
    }

    scanConsent?.let { request ->
        ScanConsentDialog(request, model::acceptConsent, model::declineConsent)
    }

    val isScanActive = aiScanState is AiScanState.Scanning
    return object : RoutineScanUi {
        override val available: Boolean get() = aiScanAvailable
        override val isScanning: Boolean get() = isScanActive
        override val showDraftBanner: Boolean get() = scanDraft != null && aiScanState is AiScanState.Idle

        @Composable
        override fun DraftBanner(modifier: Modifier) {
            val draft = scanDraft ?: return
            ScanDraftBanner(
                draft = draft,
                onResume = { model.resumeScanDraft() },
                onDiscard = { showDiscardDraftDialog = true },
                modifier = modifier
            )
        }

        override fun openSource() {
            showScanSourceSheet = true
        }

        @Composable
        override fun Overlays(isDark: Boolean, viewWeek: Int) {
            val colors = rememberRedesignColors()
            if (showScanSourceSheet) ScanSourceSheet(
                stringResource(Res.string.ai_scan_source_title), colors, onCamera = takePhoto, onGallery = pickPhoto, onDismiss = { showScanSourceSheet = false }
            )

            if (showDiscardDraftDialog) RedesignConfirm(
                title = stringResource(Res.string.scan_draft_discard_title),
                text = stringResource(Res.string.scan_draft_discard_desc),
                confirmLabel = stringResource(Res.string.scan_draft_discard),
                colors = colors,
                danger = true,
                onDismiss = { showDiscardDraftDialog = false }
            ) {
                showDiscardDraftDialog = false
                model.discardScanDraft()
            }

            when (val state = aiScanState) {
                is AiScanState.Scanning -> {
                    val scanStream by model.aiScanStream.collectAsState()
                    ScanProgressOverlay(
                        phase = state.phase,
                        stream = scanStream,
                        onCancel = model::cancelAiScan
                    ) {
                        scanStream.metrics?.let { resourceAnalytics(it, isDark) }
                    }
                }
                is AiScanState.Success -> {
                    AiScanPreviewSheet(
                        imageUri = state.imageUri,
                        photo = photo,
                        entries = state.entries,
                        exercises = uiState.availableExercises,
                        categories = uiState.categories,
                        languageCode = languageCode,
                        onAddCustomExercise = { nome, categoria, traits, onCreated ->
                            model.detail.addCustomExercise(nome, categoria, traits, onCreated)
                        },
                        onConfirm = { entries, saveImage ->
                            if (saveImage) {
                                state.imageUri?.let(savePhoto)?.let(model.detail::addPlanImage)
                            }
                            model.applyScannedExercises(entries, targetWeek = viewWeek)
                        },
                        onDismiss = { model.dismissScanResult() },
                        onEntriesChanged = { model.saveScanDraft(it) }
                    )
                }
                else -> {}
            }
        }
    }
}


/** The scan at work, over everything: what it is doing and for how long, what the model is thinking, and the way to stop it. */
@Composable
fun ScanProgressOverlay(
    phase: ScanPhase,
    stream: RoutineScanStream<*>,
    onCancel: () -> Unit,
    resourceAnalytics: @Composable () -> Unit = {}
) {
    val colors = rememberRedesignColors()
    var showCancelConfirmation by remember { mutableStateOf(false) }

    PlatformBackHandler {
        showCancelConfirmation = true
    }

    var showThinking by remember { mutableStateOf(false) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            elapsedSeconds++
        }
    }

    val shape = RoundedRectangle(Redesign.BigCardRadius)
    Box(
        // The veil takes every touch: nothing under it can be pressed while the sheet is being read
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = if (colors.dark) 0.6f else 0.4f))
            .pointerInput(Unit) { detectTapGestures {} }
            .safeDrawingPadding()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        RedesignText {
            Column(
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .clip(shape)
                    .background(colors.sheet)
                    .border(0.5.dp, colors.sheetRim, shape)
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = 28.dp, bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                GymLoadingIndicator()
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        stringResource(Res.string.ai_scanning), fontSize = 19.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold, color = colors.on,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        aiPhaseLabel(phase) + " · ${elapsedSeconds}s", fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium,
                        color = colors.onVariant, textAlign = TextAlign.Center
                    )
                }
                LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 8.dp), color = colors.accent, trackColor = colors.track)

                resourceAnalytics()

                SheetButton(
                    stringResource(if (showThinking) Res.string.ai_scan_hide_thinking else Res.string.ai_scan_show_thinking), colors,
                    icon = Icons.Rounded.Lightbulb
                ) { showThinking = !showThinking }
                AnimatedVisibility(visible = showThinking) {
                    val text = listOf(stream.thinking, stream.output).filter { it.isNotBlank() }.joinToString("\n\n")
                    Box(
                        Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(22.dp)).background(colors.rowBackground), contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text.ifBlank { stringResource(Res.string.ai_scan_thinking_placeholder) }, fontSize = 13.sp, lineHeight = 18.sp,
                            fontWeight = FontWeight.Medium, color = colors.onVariant,
                            modifier = if (text.isBlank()) Modifier.padding(16.dp)
                            else Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)
                        )
                    }
                }
                SheetButton(
                    stringResource(Res.string.ai_scan_stop), colors, Modifier.fillMaxWidth(), icon = Icons.Rounded.Close, danger = true, height = 48.dp
                ) { showCancelConfirmation = true }
            }
        }
    }

    if (showCancelConfirmation) RedesignConfirm(
        title = stringResource(Res.string.ai_scan_stop_confirm_title),
        text = stringResource(Res.string.ai_scan_stop_confirm_desc),
        confirmLabel = stringResource(Res.string.ai_scan_stop),
        dismissLabel = stringResource(Res.string.ai_scan_continue),
        colors = colors,
        danger = true,
        onDismiss = { showCancelConfirmation = false }
    ) {
        showCancelConfirmation = false
        onCancel()
    }
}

@Composable
private fun aiPhaseLabel(phase: ScanPhase): String =
    when (phase) {
        ScanPhase.LOADING_MODEL -> stringResource(Res.string.ai_scan_phase_model)
        ScanPhase.CONNECTING -> stringResource(Res.string.ai_scan_phase_connecting)
        ScanPhase.READING_SHEET -> stringResource(Res.string.ai_scan_phase_reading)
        ScanPhase.PARSING -> stringResource(Res.string.ai_scan_phase_generating)
    }

/** Where the photo of the sheet comes from; [text] says what will be read. */
@Composable
fun ScanSourceSheet(
    title: String,
    colors: RedesignColors,
    onCamera: () -> Unit,
    onGallery: () -> Unit,
    onDismiss: () -> Unit,
    text: String? = null
) = RedesignSheet(title, colors, onDismiss) {
    if (text != null) Text(
        text, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium, color = colors.onVariant, modifier = Modifier.padding(horizontal = 8.dp)
    )
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        listOf(
            Triple(Icons.Rounded.PhotoCamera, Res.string.camera, onCamera), Triple(Icons.Rounded.PhotoLibrary, Res.string.gallery, onGallery)
        ).forEach { (icon, label, open) ->
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .redesignButton(RoundedCornerShape(28.dp), colors.rowBackground) {
                        onDismiss()
                        open()
                    }
                    .padding(horizontal = 12.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
            ) {
                Box(Modifier.size(52.dp).background(colors.tile, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = colors.onTile, modifier = Modifier.size(26.dp))
                }
                Text(
                    stringResource(label), fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on, textAlign = TextAlign.Center
                )
            }
        }
    }
}

/** Reminder that a scanned routine is waiting to be reviewed; shown until it is imported or discarded. */
@Composable
private fun ScanDraftBanner(
    draft: ScanDraft,
    onResume: () -> Unit,
    onDiscard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = rememberRedesignColors()
    RedesignCard(colors.cardMid, modifier.fillMaxWidth(), contentPadding = PaddingValues(0.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .redesignPress(role = Role.Button, onClick = onResume)
                .padding(start = 12.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(32.dp).background(colors.tile, CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = colors.onTile, modifier = Modifier.size(18.dp))
            }
            Column(Modifier.weight(1f).padding(start = 4.dp)) {
                Text(stringResource(Res.string.scan_draft_title), fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on)
                Text(
                    stringResource(Res.string.scan_draft_subtitle, draft.entries.size), fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium,
                    color = colors.onVariant
                )
            }
            SheetButton(stringResource(Res.string.scan_draft_resume), colors, onClick = onResume)
            SheetRoundButton(
                Icons.Rounded.Close, stringResource(Res.string.scan_draft_discard), colors, Modifier.size(Redesign.TopControl), onClick = onDiscard
            )
        }
    }
}
