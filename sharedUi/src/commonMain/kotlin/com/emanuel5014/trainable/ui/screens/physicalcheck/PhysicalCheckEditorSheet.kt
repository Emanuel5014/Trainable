package com.emanuel5014.trainable.ui.screens.physicalcheck

import com.emanuel5014.trainable.ui.redesign.frostPage
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.emanuel5014.trainable.ui.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.emanuel5014.trainable.data.local.entity.PhysicalCheckEntity
import com.emanuel5014.trainable.platform.formatLocalDecimals
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.add
import com.emanuel5014.trainable.sharedui.resources.camera
import com.emanuel5014.trainable.sharedui.resources.gallery
import com.emanuel5014.trainable.sharedui.resources.ok
import com.emanuel5014.trainable.sharedui.resources.physical_check_date
import com.emanuel5014.trainable.sharedui.resources.physical_check_edit_check
import com.emanuel5014.trainable.sharedui.resources.physical_check_new_check
import com.emanuel5014.trainable.sharedui.resources.physical_check_notes_label
import com.emanuel5014.trainable.sharedui.resources.physical_check_remove_cd
import com.emanuel5014.trainable.sharedui.resources.physical_check_select_photo_toast
import com.emanuel5014.trainable.sharedui.resources.physical_check_weight
import com.emanuel5014.trainable.sharedui.resources.physical_check_weight_hint
import com.emanuel5014.trainable.sharedui.resources.remove
import com.emanuel5014.trainable.sharedui.resources.save
import com.emanuel5014.trainable.ui.components.LocalShowMessage
import com.emanuel5014.trainable.ui.components.shared.imageEditorDialogProperties
import com.emanuel5014.trainable.ui.redesign.DayCalendarDialog
import com.emanuel5014.trainable.ui.redesign.DialogButtons
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignDialog
import com.emanuel5014.trainable.ui.redesign.RedesignField
import com.emanuel5014.trainable.ui.redesign.RedesignSheet
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.SheetTitle
import com.emanuel5014.trainable.ui.redesign.TypeValueDialog
import com.emanuel5014.trainable.ui.redesign.ValueStrip
import com.emanuel5014.trainable.ui.redesign.bleed
import com.emanuel5014.trainable.ui.redesign.redesignButton
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.redesign.valuesWith
import com.emanuel5014.trainable.ui.screens.settings.RowIcon
import com.emanuel5014.trainable.ui.util.fullDate
import com.emanuel5014.trainable.ui.util.uppercaseUi
import com.emanuel5014.trainable.util.WeightUnitConverter
import kotlin.math.abs
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource

/** A photo in the editor: just taken or picked (a new check keeps them until saved), or already stored. */
private sealed interface EditorPhoto {
    class New(val bytes: ByteArray) : EditorPhoto
    class Stored(val filename: String) : EditorPhoto
}

private val ThumbShape = RoundedCornerShape(24.dp)
private val ThumbSize = DpSize(width = 96.dp, height = 128.dp)

/**
 * Adds a check ([existing] null) or edits one, in a bottom sheet: the photos first, with the camera and the gallery
 * right next to them, then the date, the weight and the note. A new check needs at least one photo and saves it all
 * at once; on an existing check, photos are added and removed straight away, the rest on save.
 */
@Composable
internal fun PhysicalCheckEditorSheet(
    existing: PhysicalCheckEntity?,
    lastWeightKg: Float?,
    model: PhysicalCheckModel,
    onDismiss: () -> Unit,
    onSave: (timestamp: Long, pesoKg: Float?, note: String?, newPhotos: List<ByteArray>) -> Unit
) {
    val weightUnit by model.weightUnit.collectAsState()
    val showMessage = LocalShowMessage.current
    val selectPhotoText = stringResource(Res.string.physical_check_select_photo_toast)
    val platform = LocalPhysicalCheckPlatform.current
    val colors = rememberRedesignColors()

    val zone = remember { TimeZone.currentSystemDefault() }
    var moment by remember {
        mutableStateOf((existing?.let { Instant.fromEpochMilliseconds(it.timestamp) } ?: Clock.System.now()).toLocalDateTime(zone))
    }
    var weightKg by remember { mutableStateOf(existing?.peso) }
    var note by remember { mutableStateOf(existing?.note ?: "") }
    var pickingDate by remember { mutableStateOf(false) }
    var pickingWeight by remember { mutableStateOf(false) }
    val photos = remember {
        mutableStateListOf<EditorPhoto>().apply { existing?.photoFilenames()?.forEach { add(EditorPhoto.Stored(it)) } }
    }
    var previewed by remember { mutableStateOf<EditorPhoto?>(null) }
    var photoToRemove by remember { mutableStateOf<EditorPhoto?>(null) }

    // Every taken or picked photo goes through the crop/rotate editor first, one after the other
    val editQueue = remember { mutableStateListOf<ByteArray>() }
    val editedBatch = remember { mutableListOf<ByteArray>() }
    fun startEditing(list: List<ByteArray>) {
        if (list.isEmpty()) return
        editedBatch.clear()
        editQueue.clear()
        editQueue.addAll(list)
    }
    fun onBatchEdited() {
        val batch = editedBatch.toList()
        editedBatch.clear()
        if (existing == null) batch.forEach { photos.add(EditorPhoto.New(it)) }
        else model.addPhotosToCheck(existing.id, batch) { names -> names.forEach { photos.add(EditorPhoto.Stored(it)) } }
    }
    val capture = platform.rememberPhotoCapture(
        onPicked = { list ->
            startEditing(list)
            model.setPhotoCaptureCompleted()
        },
        onCameraResult = { success, bytes ->
            if (success && bytes != null) startEditing(listOf(bytes))
            model.setPhotoCaptureCompleted()
        },
        onCameraDenied = { model.setPhotoCaptureCompleted() }
    )

    fun removePhoto(photo: EditorPhoto) {
        photos.remove(photo)
        if (photo is EditorPhoto.Stored && existing != null) model.deletePhotoFromCheck(existing.id, photo.filename)
    }

    RedesignSheet(
        colors = colors,
        onDismiss = onDismiss,
        header = { SheetTitle(stringResource(if (existing == null) Res.string.physical_check_new_check else Res.string.physical_check_edit_check), colors) },
        footer = {
            SheetButton(stringResource(Res.string.save), colors, Modifier.weight(1f), icon = Icons.Rounded.Check, main = true) {
                val newPhotos = photos.filterIsInstance<EditorPhoto.New>().map { it.bytes }
                if (existing == null && newPhotos.isEmpty()) showMessage(selectPhotoText)
                else onSave(moment.toInstant(zone).toEpochMilliseconds(), weightKg, note.takeIf { it.isNotBlank() }, newPhotos)
            }
        },
        spacing = 8.dp
    ) {
        Row(
            Modifier.fillMaxWidth().bleed(20.dp).horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            photos.forEach { photo -> key(photo) { EditorThumb(photo, model, onOpen = { previewed = photo }, onRemove = { photoToRemove = photo }) } }
            SourceTile(Icons.Rounded.PhotoCamera, stringResource(Res.string.camera), colors) {
                model.setPhotoCaptureStarted()
                capture.takePhoto()
            }
            SourceTile(Icons.Rounded.PhotoLibrary, stringResource(Res.string.gallery), colors) {
                model.setPhotoCaptureStarted()
                capture.pickPhotos()
            }
        }

        CheckField(
            Icons.Rounded.CalendarMonth, stringResource(Res.string.physical_check_date), colors,
            hint = fullDate(moment.toInstant(zone).toEpochMilliseconds()).replaceFirstChar { it.uppercase() }
        ) { pickingDate = true }
        CheckField(
            Icons.Rounded.MonitorWeight, stringResource(Res.string.physical_check_weight), colors,
            value = weightKg?.let { formatBodyWeight(it, weightUnit) } ?: stringResource(Res.string.add)
        ) { pickingWeight = true }
        RedesignField(
            note, { note = it }, stringResource(Res.string.physical_check_notes_label), colors, labelInside = true, minLines = 3, singleLine = false,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
        )
    }

    if (pickingDate) DayCalendarDialog(stringResource(Res.string.physical_check_date), moment.date, colors, onDismiss = { pickingDate = false }) { day ->
        // The time of day stays: two checks of one day keep their order
        moment = LocalDateTime(day, moment.time)
        pickingDate = false
    }

    if (pickingWeight) BodyWeightDialog(
        initialKg = weightKg ?: lastWeightKg, weightUnit = weightUnit, colors = colors, onDismiss = { pickingWeight = false },
        onRemove = if (weightKg == null) null else ({ weightKg = null; pickingWeight = false })
    ) {
        weightKg = it
        pickingWeight = false
    }

    previewed?.let { photo ->
        Dialog(onDismissRequest = { previewed = null }, properties = imageEditorDialogProperties()) {
            Box(Modifier.frostPage()) {
            when (photo) {
                is EditorPhoto.Stored -> {
                    val stored = photos.filterIsInstance<EditorPhoto.Stored>()
                    PhysicalCheckFullscreenViewer(
                        filenames = stored.map { it.filename },
                        initialIndex = stored.indexOf(photo).coerceAtLeast(0),
                        viewModel = model,
                        onDismiss = { previewed = null },
                        onDeletePhoto = { index ->
                            stored.getOrNull(index)?.let { removePhoto(it) }
                            previewed = null
                        }
                    )
                }
                is EditorPhoto.New -> NewPhotoPreview(photo.bytes, onDismiss = { previewed = null }) {
                    previewed = null
                    photoToRemove = photo
                }
            }
            }
        }
    }

    photoToRemove?.let { photo ->
        DeletePhotoDialog(onDismiss = { photoToRemove = null }) {
            removePhoto(photo)
            photoToRemove = null
        }
    }

    if (editQueue.isNotEmpty()) platform.ImageEditor(
        imageBytes = editQueue.first(),
        onDismiss = {
            // Cancelling one photo drops the rest of the batch
            editQueue.clear()
            editedBatch.clear()
        },
        onConfirm = { edited ->
            editQueue.removeAt(0)
            editedBatch.add(edited)
            if (editQueue.isEmpty()) onBatchEdited()
        }
    )
}

/** The weight slid to on a strip that starts from the last one; a tap on the number types it. */
@Composable
private fun BodyWeightDialog(
    initialKg: Float?, weightUnit: String, colors: RedesignColors, onDismiss: () -> Unit, onRemove: (() -> Unit)?, onConfirm: (Float) -> Unit
) {
    val pounds = weightUnit == "lb"
    var value by remember { mutableStateOf(WeightUnitConverter.convertDisplay(initialKg ?: DefaultWeightKg, weightUnit)) }
    var typing by remember { mutableStateOf(false) }
    // Tenths, counted whole: adding 0.1 again and again drifts away from what is written
    val steps = remember { (if (pounds) 600..5000 else 250..2500).map { it / 10f } }
    val shown = steps.firstOrNull { abs(it - value) < 0.02f } ?: value
    val title = stringResource(Res.string.physical_check_weight)
    RedesignDialog(
        title = title, colors = colors, onDismiss = onDismiss, text = stringResource(Res.string.physical_check_weight_hint),
        body = {
            ValueStrip(
                valuesWith(steps, shown), shown, { value = it }, title, colors, wide = true, onType = { typing = true },
                format = { formatLocalDecimals(it.toDouble(), 1) }
            )
            Text(
                weightUnit.uppercaseUi(), fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, color = colors.onVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    ) {
        val confirm = { onConfirm(if (initialKg != null && value == WeightUnitConverter.convertDisplay(initialKg, weightUnit)) initialKg else WeightUnitConverter.convertStorage(value, weightUnit)) }
        if (onRemove == null) DialogButtons(stringResource(Res.string.ok), colors, onDismiss = onDismiss, onConfirm = confirm)
        else DialogButtons(
            stringResource(Res.string.ok), colors, onDismiss = onRemove, onConfirm = confirm, dismissLabel = stringResource(Res.string.remove), dismissDanger = true
        )
    }
    if (typing) {
        fun read(text: String) = text.replace(',', '.').toFloatOrNull()?.takeIf { it > 0f && it < 1000f }
        TypeValueDialog(
            "$title ($weightUnit)", formatLocalDecimals(shown.toDouble(), 1), colors, decimal = true, accept = { read(it) != null }, onDismiss = { typing = false }
        ) { text ->
            read(text)?.let { value = it }
            typing = false
        }
    }
}

private const val DefaultWeightKg = 70f

/** A line of the editor that opens a window: its name, with what is chosen under it or at the right. */
@Composable
private fun CheckField(icon: ImageVector, label: String, colors: RedesignColors, hint: String? = null, value: String? = null, onClick: () -> Unit) = Row(
    Modifier.fillMaxWidth().redesignButton(CircleShape, colors.rowBackground, onClick = onClick).heightIn(min = 56.dp).padding(start = 12.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
    horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically
) {
    RowIcon(rememberVectorPainter(icon))
    Column(Modifier.weight(1f)) {
        Text(label, fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.on)
        if (hint != null) Text(hint, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, color = colors.onVariant)
    }
    if (value != null) Text(value, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.onVariant, maxLines = 1)
}

/** A photo of the editor with its remove button. */
@Composable
private fun EditorThumb(photo: EditorPhoto, model: PhysicalCheckModel, onOpen: () -> Unit, onRemove: () -> Unit) = Box(
    Modifier.size(ThumbSize).clip(ThumbShape).clickable(role = Role.Image, onClick = onOpen)
) {
    when (photo) {
        is EditorPhoto.Stored -> DecryptedImage(photo.filename, model, Modifier.fillMaxSize())
        is EditorPhoto.New -> BytesImage(photo.bytes, Modifier.fillMaxSize())
    }
    // The circle is small, what a finger hits is not
    Box(
        Modifier.align(Alignment.TopEnd).size(44.dp).clickable(remember { MutableInteractionSource() }, null, role = Role.Button, onClick = onRemove),
        contentAlignment = Alignment.Center
    ) {
        Box(Modifier.size(28.dp).background(Color.Black.copy(alpha = 0.6f), CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.physical_check_remove_cd), tint = Color.White, modifier = Modifier.size(16.dp))
        }
    }
}

/** Camera or gallery, as tall as a photo so the row reads as one strip. */
@Composable
private fun SourceTile(icon: ImageVector, label: String, colors: RedesignColors, onClick: () -> Unit) = Column(
    Modifier.size(ThumbSize).redesignButton(ThumbShape, colors.track, onClick = onClick).padding(horizontal = 4.dp),
    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
) {
    Icon(icon, contentDescription = null, tint = colors.on, modifier = Modifier.size(24.dp))
    Text(label, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Bold, color = colors.on, maxLines = 1, overflow = TextOverflow.Ellipsis)
}
