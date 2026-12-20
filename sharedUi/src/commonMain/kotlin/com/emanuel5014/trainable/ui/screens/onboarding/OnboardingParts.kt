package com.emanuel5014.trainable.ui.screens.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.ui.redesign.RedesignCard
import com.emanuel5014.trainable.ui.screens.settings.settingsColors

/** Position of a row inside a joined list: big outer corners, small corners between rows (as on Routines). */
enum class JoinedPosition { Single, First, Middle, Last }

fun joinedPosition(index: Int, count: Int): JoinedPosition = when {
    count <= 1 -> JoinedPosition.Single
    index == 0 -> JoinedPosition.First
    index == count - 1 -> JoinedPosition.Last
    else -> JoinedPosition.Middle
}

fun joinedShape(position: JoinedPosition): RoundedCornerShape {
    val outer = 18.dp
    val inner = 4.dp
    return when (position) {
        JoinedPosition.Single -> RoundedCornerShape(outer)
        JoinedPosition.First -> RoundedCornerShape(outer, outer, inner, inner)
        JoinedPosition.Middle -> RoundedCornerShape(inner)
        JoinedPosition.Last -> RoundedCornerShape(inner, inner, outer, outer)
    }
}

/** A card of the setup with one thing to fill in or pick, under its name; [wide] for a strip that slides from edge to edge. */
@Composable
internal fun SetupField(label: String, wide: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    val colors = settingsColors()
    RedesignCard(colors.cardHigh, Modifier.fillMaxWidth(), radius = 28.dp, contentPadding = PaddingValues(vertical = 14.dp)) {
        Text(
            label, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, color = if (colors.material) colors.accent else colors.onVariant,
            modifier = Modifier.padding(horizontal = 18.dp).semantics { heading() }
        )
        Column(
            Modifier.padding(horizontal = if (wide) 0.dp else 12.dp).padding(top = if (wide) 2.dp else 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp), content = content
        )
    }
}
