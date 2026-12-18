package com.emanuel5014.trainable.ui.screens.workout

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.domain.prescription.Technique
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.assisted_reps_label
import com.emanuel5014.trainable.sharedui.resources.mini_set_end
import com.emanuel5014.trainable.sharedui.resources.mini_set_log
import com.emanuel5014.trainable.sharedui.resources.mini_set_offer
import com.emanuel5014.trainable.sharedui.resources.mini_set_offer_free
import com.emanuel5014.trainable.sharedui.resources.mini_set_so_far
import com.emanuel5014.trainable.sharedui.resources.mini_set_title
import com.emanuel5014.trainable.sharedui.resources.partial_reps_label
import com.emanuel5014.trainable.sharedui.resources.performed_apply_following
import com.emanuel5014.trainable.sharedui.resources.performed_restore
import com.emanuel5014.trainable.sharedui.resources.performed_technique_hint
import com.emanuel5014.trainable.sharedui.resources.performed_technique_title
import com.emanuel5014.trainable.sharedui.resources.reps
import com.emanuel5014.trainable.sharedui.resources.save
import com.emanuel5014.trainable.sharedui.resources.set_extras_more
import com.emanuel5014.trainable.sharedui.resources.set_extras_more_technique
import com.emanuel5014.trainable.sharedui.resources.technique_edit
import com.emanuel5014.trainable.sharedui.resources.technique_not_done
import com.emanuel5014.trainable.sharedui.resources.technique_pause
import com.emanuel5014.trainable.ui.components.HubChip
import com.emanuel5014.trainable.ui.components.LocalPrescriptionText
import com.emanuel5014.trainable.ui.redesign.DialogButtons
import com.emanuel5014.trainable.ui.redesign.IntStrip
import com.emanuel5014.trainable.ui.redesign.NumberStrip
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import com.emanuel5014.trainable.ui.redesign.RedesignDialog
import com.emanuel5014.trainable.ui.redesign.RedesignField
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.redesign.SheetRowSeparator
import com.emanuel5014.trainable.ui.redesign.SheetRows
import com.emanuel5014.trainable.ui.redesign.SheetToggleRow
import com.emanuel5014.trainable.ui.redesign.TypeValueDialog
import com.emanuel5014.trainable.ui.redesign.redesignButton
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.firstOrNull
import org.jetbrains.compose.resources.stringResource

/**
 * Under the rest timer when the set just logged came out short of its reps: a tap turns the rest into the short
 * pause of a mini-set. Left alone, the rest simply goes on.
 */
@Composable
fun MiniSetOfferButton(missing: Int, onClick: () -> Unit, modifier: Modifier = Modifier) = HubChip(
    if (missing > 0) stringResource(Res.string.mini_set_offer, missing) else stringResource(Res.string.mini_set_offer_free),
    Icons.Rounded.Replay, rememberRedesignColors(), modifier, chevron = false, onClick = onClick
)

/**
 * The hub once the pause of a mini-set is over: how many reps it had (starting from the ones still missing), what the
 * set has so far, and the way out to the normal rest.
 */
@Composable
fun MiniSetEntry(
    setNumber: Int,
    soFar: String,
    initialReps: Int,
    onLog: (Int) -> Unit,
    onEnd: () -> Unit
) {
    val colors = rememberRedesignColors()
    var reps by remember(setNumber, soFar) { mutableIntStateOf(initialReps.coerceAtLeast(1)) }
    var typing by remember { mutableStateOf(false) }
    val label = stringResource(Res.string.reps)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(stringResource(Res.string.mini_set_title, setNumber), fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight(650), color = colors.on)
        Text(stringResource(Res.string.mini_set_so_far, soFar), fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold, color = colors.onVariant)
        NumberStrip(reps, 1..99, { reps = it }, label, colors, Modifier.padding(vertical = 8.dp), onType = { typing = true })
        SheetButton(stringResource(Res.string.mini_set_log), colors, Modifier.fillMaxWidth(), icon = Icons.Rounded.Check, main = true, height = 48.dp) { onLog(reps) }
        QuietAction(stringResource(Res.string.mini_set_end), colors, Modifier.padding(top = 8.dp), onClick = onEnd)
    }
    if (typing) TypeValueDialog(label, "$reps", colors, accept = { text -> text.toIntOrNull()?.let { it in 1..99 } == true }, onDismiss = { typing = false }) {
        reps = it.toInt()
        typing = false
    }
}

/** An action of the hub that stays behind the others: only its text, as wide as the hub. */
@Composable
internal fun QuietAction(label: String, colors: RedesignColors, modifier: Modifier = Modifier, icon: ImageVector? = null, onClick: () -> Unit) = Row(
    modifier.fillMaxWidth().heightIn(min = 44.dp).redesignButton(CircleShape, onClick = onClick),
    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically
) {
    if (icon != null) Icon(icon, contentDescription = null, tint = colors.on, modifier = Modifier.size(18.dp))
    Text(label, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight(650), color = if (icon != null) colors.on else colors.onVariant)
}

/**
 * Under the weight and reps of a set: the reps a spotter helped with, the partials, and, for a set with a prescribed
 * technique, the way to say it was done another way.
 */
@Composable
fun SetExtrasRow(
    assisted: Int,
    partial: Int,
    onAssistedChange: (Int) -> Unit,
    onPartialChange: (Int) -> Unit,
    onEditTechnique: (() -> Unit)?,
    techniqueChanged: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = rememberRedesignColors()
    // Folded away until needed (the panel is already full on a small phone); open when the set has something in it
    var expanded by remember { mutableStateOf(assisted > 0 || partial > 0 || techniqueChanged) }
    if (!expanded) {
        QuietAction(
            stringResource(if (onEditTechnique != null) Res.string.set_extras_more_technique else Res.string.set_extras_more), colors, modifier,
            icon = Icons.Rounded.Add
        ) { expanded = true }
        return
    }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(Modifier.background(colors.rowBackground, RoundedCornerShape(28.dp)).padding(horizontal = 8.dp, vertical = 4.dp)) {
            IntStrip(stringResource(Res.string.assisted_reps_label), assisted, 0..99, colors, onPick = onAssistedChange)
            SheetRowSeparator(colors)
            IntStrip(stringResource(Res.string.partial_reps_label), partial, 0..99, colors, onPick = onPartialChange)
        }
        if (onEditTechnique != null) HubChip(stringResource(Res.string.performed_technique_title), Icons.Rounded.Tune, colors, onClick = onEditTechnique)
    }
}

/**
 * The techniques a set was really done with, starting from the prescribed ones (or what was already changed): a pause
 * or a tempo can be changed, any technique can be left out, a custom one can be rewritten ("Discesa 3, Fermo 1,
 * Salita 3"). Saving what the prescription says goes back to it.
 */
@Composable
fun PerformedTechniqueDialog(
    planned: List<Technique>,
    performed: List<Technique>?,
    onDismiss: () -> Unit,
    onSave: (techniques: List<Technique>?, applyToFollowing: Boolean) -> Unit,
    /** Off for a set of a past workout: there is no set still to do to carry it to. */
    showApplyToFollowing: Boolean = true
) {
    val prescriptionText = LocalPrescriptionText.current
    val start = performed ?: planned
    // One row per planned technique, with what was done instead (null: left out)
    val rows = remember {
        mutableStateListOf<Technique?>().apply {
            planned.forEach { p -> add(start.firstOrNull { sameKind(it, p) }) }
        }
    }
    var applyToFollowing by remember { mutableStateOf(true) }

    val colors = rememberRedesignColors()
    RedesignDialog(
        title = stringResource(Res.string.performed_technique_title), colors = colors, onDismiss = onDismiss,
        text = stringResource(Res.string.performed_technique_hint),
        body = {
            Column(Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                planned.forEachIndexed { index, technique ->
                    SheetRows(colors) { TechniqueDone(technique, rows[index], colors) { rows[index] = it } }
                }
                if (showApplyToFollowing) SheetRows(colors) {
                    SheetToggleRow(stringResource(Res.string.performed_apply_following), null, applyToFollowing, colors) { applyToFollowing = it }
                }
                SheetButton(stringResource(Res.string.performed_restore), colors, Modifier.fillMaxWidth()) { onSave(null, applyToFollowing) }
            }
        }
    ) {
        DialogButtons(stringResource(Res.string.save), colors, onDismiss = onDismiss, onConfirm = {
            // Empty texts are not a technique: as if left out
            val done = rows.filterNotNull().filter {
                when (it) {
                    is Technique.Custom -> it.text.isNotBlank()
                    is Technique.Tempo -> it.pattern.isNotBlank()
                    else -> true
                }
            }
            onSave(done.takeIf { it != planned }, applyToFollowing)
        })
    }
}

/** One planned technique: whether it was done, and how it went when that can differ (the seconds held, the tempo, its own words). */
@Composable
private fun TechniqueDone(planned: Technique, done: Technique?, colors: RedesignColors, onChange: (Technique?) -> Unit) {
    val text = LocalPrescriptionText.current
    SheetToggleRow(text.technique(planned), if (done == null) stringResource(Res.string.technique_not_done) else null, done != null, colors) {
        onChange(if (it) planned else null)
    }
    val label = stringResource(Res.string.technique_edit)
    val field = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
    when (done) {
        is Technique.Pause -> IntStrip(stringResource(Res.string.technique_pause), done.seconds, 1..30, colors, unit = "s") { onChange(Technique.Pause(it)) }
        is Technique.Tempo -> RedesignField(
            done.pattern, { typed -> onChange(Technique.Tempo(typed.filter { it.isDigit() || it == '-' || it == 'X' || it == 'x' }.take(11))) }, label, colors, field,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii)
        )
        is Technique.Custom -> RedesignField(done.text, { onChange(Technique.Custom(it.take(60))) }, label, colors, field)
        else -> Unit
    }
}

/** Two techniques of the same kind (a pause of any length, any tempo, any custom text). */
private fun sameKind(a: Technique, b: Technique): Boolean = when (a) {
    is Technique.Pause -> b is Technique.Pause
    is Technique.Tempo -> b is Technique.Tempo
    is Technique.Custom -> b is Technique.Custom
    else -> a == b
}
