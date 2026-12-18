package com.emanuel5014.trainable.ui.components.heart

import com.emanuel5014.trainable.ui.components.shareBlock
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emanuel5014.trainable.data.local.entity.SessionHeartDataEntity
import com.emanuel5014.trainable.domain.heart.HeartMath
import com.emanuel5014.trainable.domain.heart.HeartPoint
import com.emanuel5014.trainable.sharedui.resources.Res
import com.emanuel5014.trainable.sharedui.resources.heart_active_kcal
import com.emanuel5014.trainable.sharedui.resources.heart_avg
import com.emanuel5014.trainable.sharedui.resources.heart_max
import com.emanuel5014.trainable.sharedui.resources.heart_title
import com.emanuel5014.trainable.sharedui.resources.heart_total_kcal
import com.emanuel5014.trainable.ui.redesign.RedesignColors
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.stringResource

/** A workout's heart rate as the share card shows it. */
data class ShareHeart(
    val avgBpm: Int,
    val maxBpm: Int?,
    val kcal: Double?,
    /** [kcal] are the active ones (else the total). */
    val activeKcal: Boolean,
    val points: List<HeartPoint>,
    val durationSeconds: Int,
    /** Seconds in zones 1..5; null when the readings are too sparse for zones. */
    val zoneSeconds: List<Int>?,
    val source: String?
)

/** The saved heart rate of a workout, ready for the share card; null without heart rate. */
fun SessionHeartDataEntity.toShareHeart(maxHeartRate: Int): ShareHeart? {
    val avg = avgBpm ?: return null
    val points = HeartMath.decode(samples)
    val duration = ((windowEnd - windowStart) / 1000L).toInt().coerceAtLeast(1)
    val zones = HeartMath.zoneSeconds(points, duration, maxHeartRate).takeIf { it.sum() > 0 && it.sum() * 2 >= duration }
    return ShareHeart(
        avgBpm = avg,
        maxBpm = maxBpm,
        kcal = activeKcal ?: totalKcal,
        activeKcal = activeKcal != null,
        points = points,
        durationSeconds = duration,
        zoneSeconds = zones,
        source = source
    )
}

/** The heart rate on the share card: its numbers on one line, a thin curve and the zones as a bar. */
@Composable
internal fun ShareHeartSection(heart: ShareHeart, colors: RedesignColors, modifier: Modifier = Modifier) = Column(
    modifier.fillMaxWidth().background(colors.shareBlock, RoundedCornerShape(22.dp)).padding(horizontal = 16.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp)
) {
    val numbers = listOfNotNull(
        "${heart.avgBpm} " + stringResource(Res.string.heart_avg),
        heart.maxBpm?.let { "$it " + stringResource(Res.string.heart_max) },
        heart.kcal?.let { "${it.roundToInt()} " + stringResource(if (heart.activeKcal) Res.string.heart_active_kcal else Res.string.heart_total_kcal) }
    ).joinToString(" · ")
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            stringResource(Res.string.heart_title), fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold, color = colors.on,
            modifier = Modifier.alignByBaseline()
        )
        Text(
            numbers, fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold, color = colors.onVariant,
            modifier = Modifier.weight(1f).alignByBaseline()
        )
    }
    if (heart.points.size >= 2) HeartCurve(
        points = heart.points, durationSeconds = heart.durationSeconds, average = heart.avgBpm, color = colors.accent, labelColor = null,
        strokeWidth = 2.dp, modifier = Modifier.fillMaxWidth().height(60.dp)
    )
    heart.zoneSeconds?.let { ZoneBar(it, height = 8.dp, zoneColors(colors.accent), empty = colors.track) }
}
