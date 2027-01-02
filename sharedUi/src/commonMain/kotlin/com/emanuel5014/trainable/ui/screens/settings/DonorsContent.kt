package com.emanuel5014.trainable.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.donor_supporter_badge
import com.emanuel5014.trainable.sharedui.resources.donors_hall_of_fame
import com.emanuel5014.trainable.sharedui.resources.donors_hero_subtitle
import com.emanuel5014.trainable.sharedui.resources.donors_hero_title
import com.emanuel5014.trainable.sharedui.resources.donors_support_button
import com.emanuel5014.trainable.sharedui.resources.donors_title
import com.emanuel5014.trainable.ui.redesign.SheetButton
import com.emanuel5014.trainable.ui.util.uppercaseUi
import org.jetbrains.compose.resources.stringResource

data class Donor(
    val name: String,
    val tier: String? = null,
    val note: String? = null
)

val defaultDonors = listOf(Donor(name = "THED4NIEL", tier = "Supporter"), Donor(name = "Ivan", tier = "Supporter"))

/** Settings › About › Donors: thanks, the way to help, and who did. */
@Composable
fun DonorsContent(onNavigateBack: () -> Unit, onSupport: () -> Unit, donors: List<Donor> = defaultDonors) =
    SettingsPage(stringResource(Res.string.donors_title), onNavigateBack) {
        val colors = settingsColors()
        SettingsPanel {
            Column(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Box(Modifier.size(72.dp).background(colors.pick, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.VolunteerActivism, contentDescription = null, tint = colors.onPick, modifier = Modifier.size(34.dp))
                }
                Text(
                    stringResource(Res.string.donors_hero_title), fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold, color = colors.on,
                    textAlign = TextAlign.Center
                )
                Text(
                    stringResource(Res.string.donors_hero_subtitle), fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium,
                    color = colors.onVariant, textAlign = TextAlign.Center
                )
                SheetButton(
                    stringResource(Res.string.donors_support_button), colors, Modifier.fillMaxWidth(), icon = Icons.Rounded.LocalCafe, main = true, onClick = onSupport
                )
            }
        }
        SettingsGroup(stringResource(Res.string.donors_hall_of_fame)) {
            SettingsCard { donors.forEach { DonorRow(it) } }
        }
    }

@Composable
private fun DonorRow(donor: Donor) {
    val colors = settingsColors()
    SettingsRow(
        donor.name, description = donor.note?.takeIf { it.isNotBlank() },
        mark = {
            Box(Modifier.size(32.dp).background(colors.pick, CircleShape), contentAlignment = Alignment.Center) {
                Text(donor.name.take(1).uppercaseUi(), fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = colors.onPick)
            }
        },
        trailing = donor.tier?.let { tier ->
            {
                Row(
                    Modifier.background(colors.track, CircleShape).padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Favorite, contentDescription = null, tint = colors.accent, modifier = Modifier.size(14.dp))
                    Text(
                        if (tier == "Supporter") stringResource(Res.string.donor_supporter_badge) else tier, fontSize = 12.sp, lineHeight = 16.sp,
                        fontWeight = FontWeight.Bold, color = colors.on
                    )
                }
            }
        }
    )
}
