package com.emanuel5014.trainable.ui.screens.onboarding

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.guide_question_body
import com.emanuel5014.trainable.sharedui.resources.guide_question_eyebrow
import com.emanuel5014.trainable.sharedui.resources.guide_question_footnote
import com.emanuel5014.trainable.sharedui.resources.guide_question_no
import com.emanuel5014.trainable.sharedui.resources.guide_question_title
import com.emanuel5014.trainable.sharedui.resources.guide_question_topic_progress
import com.emanuel5014.trainable.sharedui.resources.guide_question_topic_progress_hint
import com.emanuel5014.trainable.sharedui.resources.guide_question_topic_routine
import com.emanuel5014.trainable.sharedui.resources.guide_question_topic_routine_hint
import com.emanuel5014.trainable.sharedui.resources.guide_question_topic_workout
import com.emanuel5014.trainable.sharedui.resources.guide_question_topic_workout_hint
import com.emanuel5014.trainable.sharedui.resources.guide_question_yes
import com.emanuel5014.trainable.ui.redesign.DialogButtons
import com.emanuel5014.trainable.ui.redesign.RedesignSheet
import com.emanuel5014.trainable.ui.redesign.SheetTitle
import com.emanuel5014.trainable.ui.redesign.rememberRedesignColors
import com.emanuel5014.trainable.ui.screens.settings.SettingsRow
import com.emanuel5014.trainable.ui.screens.settings.SettingsSheetRows
import org.jetbrains.compose.resources.stringResource

/**
 * Asked once, after the last step of the setup and before the app opens: whether the newcomer wants the guide
 * (the "first steps" card and the tips on each screen). Whoever restores a backup never gets here.
 */
@Composable
internal fun GuideQuestion(enabled: Boolean, onYes: () -> Unit, onNo: () -> Unit, onDismiss: () -> Unit) {
    val colors = rememberRedesignColors()
    RedesignSheet(
        colors = colors, onDismiss = onDismiss,
        header = { SheetTitle(stringResource(Res.string.guide_question_eyebrow), stringResource(Res.string.guide_question_title), colors) }
    ) { _ ->
        SetupSheetText(stringResource(Res.string.guide_question_body), colors)
        SettingsSheetRows(inset = 56.dp) {
            SettingsRow(
                stringResource(Res.string.guide_question_topic_routine), icon = Icons.AutoMirrored.Rounded.Notes,
                description = stringResource(Res.string.guide_question_topic_routine_hint)
            )
            SettingsRow(
                stringResource(Res.string.guide_question_topic_workout), icon = Icons.Rounded.Check,
                description = stringResource(Res.string.guide_question_topic_workout_hint)
            )
            SettingsRow(
                stringResource(Res.string.guide_question_topic_progress), icon = Icons.Rounded.Insights,
                description = stringResource(Res.string.guide_question_topic_progress_hint)
            )
        }
        Text(
            stringResource(Res.string.guide_question_footnote), fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium, color = colors.onVariant,
            modifier = Modifier.padding(horizontal = 6.dp)
        )
        DialogButtons(
            stringResource(Res.string.guide_question_yes), colors, onDismiss = onNo, onConfirm = onYes, dismissLabel = stringResource(Res.string.guide_question_no),
            enabled = enabled
        )
    }
}
