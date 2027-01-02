package com.emanuel5014.trainable.ui.screens.physicalcheck

import com.emanuel5014.trainable.ui.redesign.frostPage
import com.emanuel5014.trainable.ui.components.shared.imageEditorDialogProperties
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SyncAlt
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.emanuel5014.trainable.ui.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.emanuel5014.trainable.data.local.entity.PhysicalCheckEntity
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.delete
import com.emanuel5014.trainable.sharedui.resources.physical_check_compare_cd
import com.emanuel5014.trainable.sharedui.resources.physical_check_compare_count
import com.emanuel5014.trainable.sharedui.resources.physical_check_delete_message
import com.emanuel5014.trainable.sharedui.resources.physical_check_delete_title
import com.emanuel5014.trainable.sharedui.resources.physical_check_max_2
import com.emanuel5014.trainable.sharedui.resources.physical_check_new_button
import com.emanuel5014.trainable.sharedui.resources.physical_check_no_checks
import com.emanuel5014.trainable.sharedui.resources.physical_check_no_checks_desc
import com.emanuel5014.trainable.sharedui.resources.physical_check_pick_two
import com.emanuel5014.trainable.sharedui.resources.physical_check_settings_cd
import com.emanuel5014.trainable.sharedui.resources.physical_check_title
import com.emanuel5014.trainable.sharedui.resources.tab_home
import com.emanuel5014.trainable.ui.components.LocalHapticsSetting
import com.emanuel5014.trainable.ui.components.LocalShowMessage
import com.emanuel5014.trainable.ui.redesign.RedesignConfirm
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.TopAction
import com.emanuel5014.trainable.ui.redesign.TopActions
import com.emanuel5014.trainable.ui.redesign.TopCircleButton
import com.emanuel5014.trainable.ui.redesign.pageGroup
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.screens.settings.LocalSettingsLook
import com.emanuel5014.trainable.ui.screens.settings.SettingsLabel
import com.emanuel5014.trainable.ui.screens.settings.SettingsListPage
import com.emanuel5014.trainable.ui.screens.settings.settingsColors
import com.emanuel5014.trainable.ui.util.PlatformBackHandler
import kotlin.time.Clock
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import org.jetbrains.compose.resources.stringResource

/**
 * The physical checks: the biometric or password lock when one is set, else the checks grouped by month (newest
 * first) with the first photo as cover, opened in a bottom sheet. Two checks are picked in selection mode to compare.
 */
@Composable
fun PhysicalCheckContent(
    onNavigateBack: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToCompare: (Int, Int) -> Unit,
    viewModel: PhysicalCheckModel
) {
    val checks by viewModel.checks.collectAsState()
    val weightUnit by viewModel.weightUnit.collectAsState()
    val swipeActionsEnabled by viewModel.swipeActionsEnabled.collectAsState(initial = true)

    var showAddSheet by remember { mutableStateOf(false) }
    var selectedForCompare by remember { mutableStateOf(setOf<Int>()) }
    var isSelectionMode by remember { mutableStateOf(false) }
    var checkToDelete by remember { mutableStateOf<PhysicalCheckEntity?>(null) }
    var checkToEdit by remember { mutableStateOf<PhysicalCheckEntity?>(null) }
    var openCheckId by remember { mutableStateOf<Int?>(null) }
    var shownPhotos by remember { mutableStateOf<ShownPhotos?>(null) }

    val haptic = LocalHapticFeedback.current
    val hapticEnabled by LocalHapticsSetting.current.collectAsState(initial = true)
    val buzz = { if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
    val showMessage = LocalShowMessage.current
    val maxTwoText = stringResource(Res.string.physical_check_max_2)
    val languageCode = Locale.current.language
    val colors = rememberRedesignColors()

    fun leaveSelection() {
        isSelectionMode = false
        selectedForCompare = emptySet()
    }

    fun tap(id: Int) {
        viewModel.touch()
        if (!isSelectionMode) openCheckId = id
        else if (id in selectedForCompare) selectedForCompare -= id
        else if (selectedForCompare.size < 2) selectedForCompare += id
        else showMessage(maxTwoText)
    }

    // The fingerprint/PIN and the password come first; the screen and all its sheets and dialogs only behind them
    PhysicalCheckGate(viewModel, onNavigateBack) {
        val changes = remember(checks) { weightChangesKg(checks) }
        val months = remember(checks, changes) { physicalCheckMonths(checks, changes, TimeZone.currentSystemDefault()) }
        val currentYear = remember(months) { Clock.System.todayIn(TimeZone.currentSystemDefault()).year }

        PlatformBackHandler(isSelectionMode) { leaveSelection() }
        LaunchedEffect(isSelectionMode) { if (isSelectionMode) openCheckId = null }

        SettingsListPage(
            title = stringResource(if (isSelectionMode) Res.string.physical_check_pick_two else Res.string.physical_check_title),
            eyebrow = stringResource(Res.string.tab_home),
            onBack = { if (isSelectionMode) leaveSelection() else onNavigateBack() },
            cancels = isSelectionMode,
            spacing = 0.dp,
            actions = {
                if (!isSelectionMode) {
                    val toSettings = {
                        viewModel.touch()
                        onNavigateToSettings()
                    }
                    val settings = stringResource(Res.string.physical_check_settings_cd)
                    if (checks.size < 2) TopCircleButton(Icons.Outlined.Shield, settings, colors, onClick = toSettings)
                    else TopActions(
                        listOf(
                            TopAction(Icons.Rounded.SyncAlt, stringResource(Res.string.physical_check_compare_cd)) { isSelectionMode = true },
                            TopAction(Icons.Outlined.Shield, settings, onClick = toSettings)
                        ),
                        colors
                    )
                }
            },
            floating = {
                if (!isSelectionMode) SheetButton(
                    stringResource(Res.string.physical_check_new_button), colors, icon = Icons.Rounded.AddAPhoto, main = true
                ) {
                    viewModel.touch()
                    showAddSheet = true
                } else if (selectedForCompare.size == 2) SheetButton(
                    stringResource(Res.string.physical_check_compare_count), colors, icon = Icons.Rounded.SyncAlt, main = true
                ) {
                    val (first, second) = checks.filter { it.id in selectedForCompare }.map { it.id }
                    leaveSelection()
                    onNavigateToCompare(first, second)
                }
            }
        ) {
            if (checks.isEmpty()) item(key = "empty") { NoChecks(Modifier.fillParentMaxHeight(0.6f)) }
            months.forEachIndexed { index, month ->
                item(key = "m-${month.year}-${month.month}", contentType = "month") {
                    SettingsLabel(
                        monthLine(month, weightUnit, currentYear, languageCode), Modifier.animateItem().padding(top = if (index > 0) 22.dp else 0.dp, bottom = 8.dp)
                    )
                }
                pageGroup(month.checks, key = { it.id }, colors = colors, inset = CheckTextInset) { check ->
                    val swipes = swipeActionsEnabled && !isSelectionMode
                    PhysicalCheckRow(
                        check = check,
                        weightChangeKg = changes[check.id],
                        colors = colors,
                        weightUnit = weightUnit,
                        languageCode = languageCode,
                        model = viewModel,
                        selected = if (isSelectionMode) check.id in selectedForCompare else null,
                        onSwipeEdit = if (swipes) ({ buzz(); checkToEdit = check }) else null,
                        onSwipeDelete = if (swipes) ({ buzz(); checkToDelete = check }) else null,
                        onClick = { tap(check.id) },
                        onLongClick = {
                            if (!isSelectionMode && checks.size >= 2) {
                                buzz()
                                isSelectionMode = true
                                selectedForCompare = setOf(check.id)
                            }
                        }
                    )
                }
            }
        }

        // The opened check; it closes by itself when the check is deleted
        val openCheck = openCheckId?.let { id -> checks.firstOrNull { it.id == id } }
        LaunchedEffect(openCheckId, openCheck != null) {
            if (openCheckId != null && openCheck == null) openCheckId = null
        }
        if (openCheck != null) PhysicalCheckDetailSheet(
            check = openCheck,
            weightChangeKg = changes[openCheck.id],
            weightUnit = weightUnit,
            model = viewModel,
            colors = colors,
            showEditDelete = !swipeActionsEnabled,
            canCompare = checks.size >= 2,
            onEdit = { checkToEdit = openCheck },
            onDelete = { checkToDelete = openCheck },
            onCompare = {
                openCheckId = null
                isSelectionMode = true
                selectedForCompare = setOf(openCheck.id)
            },
            onAddPhotos = { checkToEdit = openCheck },
            onOpenPhoto = { filenames, index ->
                viewModel.touch()
                shownPhotos = ShownPhotos(openCheck.id, filenames, index)
            },
            onDismiss = { openCheckId = null }
        )

        // The last weight written down: where the strip of a new one starts
        val lastWeight = checks.filter { it.peso != null }.maxByOrNull { it.timestamp }?.peso
        if (showAddSheet) PhysicalCheckEditorSheet(
            existing = null,
            lastWeightKg = lastWeight,
            model = viewModel,
            onDismiss = { showAddSheet = false },
            onSave = { timestamp, peso, note, photos -> viewModel.addCheck(timestamp, peso, note, photos) { showAddSheet = false } }
        )

        checkToEdit?.let { check ->
            PhysicalCheckEditorSheet(
                existing = check,
                lastWeightKg = lastWeight,
                model = viewModel,
                onDismiss = { checkToEdit = null },
                onSave = { timestamp, peso, note, _ -> viewModel.updateCheck(check.id, timestamp, peso, note) { checkToEdit = null } }
            )
        }

        checkToDelete?.let { check ->
            RedesignConfirm(
                stringResource(Res.string.physical_check_delete_title), stringResource(Res.string.physical_check_delete_message),
                stringResource(Res.string.delete), colors, onDismiss = { checkToDelete = null }, danger = true
            ) {
                viewModel.deleteCheck(check)
                checkToDelete = null
            }
        }

        shownPhotos?.let { shown ->
            Dialog(onDismissRequest = { shownPhotos = null }, properties = imageEditorDialogProperties()) {
                Box(Modifier.frostPage()) {
                PhysicalCheckFullscreenViewer(
                    filenames = shown.filenames,
                    initialIndex = shown.index,
                    viewModel = viewModel,
                    onDismiss = { shownPhotos = null },
                    onDeletePhoto = { index ->
                        viewModel.deletePhotoFromCheck(shown.checkId, shown.filenames[index])
                        val left = shown.filenames.filterIndexed { i, _ -> i != index }
                        shownPhotos = if (left.isEmpty()) null else shown.copy(filenames = left, index = index.coerceAtMost(left.lastIndex))
                    }
                )
                }
            }
        }
    }
}

/** The photos of a check on the whole screen. */
private data class ShownPhotos(val checkId: Int, val filenames: List<String>, val index: Int)

@Composable
private fun NoChecks(modifier: Modifier) = Column(
    modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
) {
    val colors = settingsColors()
    Box(Modifier.size(120.dp).background(colors.track.compositeOver(colors.page), CircleShape), contentAlignment = Alignment.Center) {
        Icon(Icons.Rounded.AddAPhoto, contentDescription = null, tint = colors.on, modifier = Modifier.size(48.dp))
    }
    Text(
        stringResource(Res.string.physical_check_no_checks), fontSize = 20.sp, lineHeight = 25.sp, fontWeight = FontWeight.ExtraBold, color = colors.on,
        textAlign = TextAlign.Center, modifier = Modifier.padding(top = 12.dp)
    )
    Text(
        stringResource(Res.string.physical_check_no_checks_desc), fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium,
        color = LocalSettingsLook.current?.note ?: colors.onVariant, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 10.dp)
    )
}
