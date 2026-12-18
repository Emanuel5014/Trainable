package com.emanuel5014.trainable.ui.components.heart

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.close
import com.emanuel5014.trainable.sharedui.resources.heart_privacy_eyebrow
import com.emanuel5014.trainable.sharedui.resources.heart_privacy_text
import com.emanuel5014.trainable.sharedui.resources.heart_privacy_title
import com.emanuel5014.trainable.ui.redesign.RedesignCard
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.screens.settings.SettingsPage
import com.emanuel5014.trainable.ui.screens.settings.settingsColors
import org.jetbrains.compose.resources.stringResource

/** What Trainable does with health data: the page Health Connect opens from its permission screen. */
@Composable
fun HealthPrivacyContent(onClose: () -> Unit) {
    SettingsPage(
        title = stringResource(Res.string.heart_privacy_title), onBack = onClose, eyebrow = stringResource(Res.string.heart_privacy_eyebrow),
        floating = { SheetButton(stringResource(Res.string.close), settingsColors(), icon = Icons.Rounded.Close, main = true, onClick = onClose) }
    ) {
        val colors = settingsColors()
        RedesignCard(colors.cardMid, Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
            HeartBadge(colors)
            Text(
                stringResource(Res.string.heart_privacy_text), fontSize = 17.sp, lineHeight = 24.sp, fontWeight = FontWeight.Medium, color = colors.on,
                modifier = Modifier.padding(top = 14.dp)
            )
        }
    }
}
