package com.emanuel5014.trainable.ui.screens.dashboard

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.emanuel5014.trainable.ui.theme.OnSurface
import com.emanuel5014.trainable.ui.theme.OnSurfaceVariant
import com.emanuel5014.trainable.ui.theme.Primary
import com.emanuel5014.trainable.ui.theme.Shapes
import com.emanuel5014.trainable.ui.theme.SurfaceContainerHigh
import com.emanuel5014.trainable.ui.theme.Tertiary
import com.emanuel5014.trainable.sharedui.resources.Res
import org.jetbrains.compose.resources.stringResource
import com.emanuel5014.trainable.sharedui.resources.goal_met
import com.emanuel5014.trainable.sharedui.resources.weekly_goal
import com.emanuel5014.trainable.sharedui.resources.workout_remaining
import com.emanuel5014.trainable.sharedui.resources.workouts_remaining

internal fun DrawScope.drawWavyPattern(
    color: Color,
    percent: Float,
    shift: Float,
    periodPx: Float = 60f,
    amplitudePx: Float = 8f,
) {
    if (size.height <= 0f || size.width <= 0f) return

    val clampedPercent = percent.coerceIn(0f, 1f)
    val edgeX = size.width * clampedPercent
    val height = size.height

    if (clampedPercent <= 0f) return

    if (clampedPercent >= 1f || edgeX >= size.width) {
        drawRect(color = color, size = size)
        return
    }

    val halfPeriod = periodPx / 2

    val wavyPath = Path().apply {
        moveTo(x = 0f, y = 0f)
        lineTo(x = edgeX, y = 0f)

        val phaseOffset = shift * halfPeriod
        val wavesNeeded = kotlin.math.ceil(height / halfPeriod + 2).toInt()

        for (i in 0 until wavesNeeded) {
            val baseY = i * halfPeriod - phaseOffset
            if (baseY > height + halfPeriod) break
            if (baseY < -halfPeriod) continue

            val direction = if (i % 2 == 0) 1 else -1
            val waveX = edgeX + amplitudePx * direction

            val startY = baseY.coerceAtLeast(0f)
            val endY = (baseY + halfPeriod).coerceAtMost(height)

            if (startY < height && endY > startY) {
                val midY = (startY + endY) / 2
                quadraticTo(
                    x1 = waveX,
                    y1 = midY,
                    x2 = edgeX,
                    y2 = endY
                )
            }
        }

        lineTo(x = 0f, y = height)
        close()
    }

    drawPath(path = wavyPath, color = color)
}

@Composable
internal fun WeeklyGoalCard(workoutsThisWeek: Int, weeklyGoal: Int, cardioWorkoutsThisWeek: Int, isActive: Boolean = true) {
    val progress = if (weeklyGoal > 0) (workoutsThisWeek.toFloat() / weeklyGoal.toFloat()).coerceIn(0f, 1f) else 0f
    val density = LocalDensity.current
    val periodPx = remember { with(density) { 42.dp.toPx() } }
    val amplitudePx = remember { with(density) { 6.dp.toPx() } }
    val remaining = weeklyGoal - workoutsThisWeek
    val goalMet = progress >= 1f
    val primaryColor = Primary
    val tertiaryColor = Tertiary
    val progressColor = if (goalMet) tertiaryColor else primaryColor

    val shift = remember { Animatable(2f) }

    LaunchedEffect(isActive) {
        if (isActive) {
            shift.snapTo(2f)
            while (true) {
                shift.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(3000, easing = LinearEasing)
                )
                shift.snapTo(2f)
            }
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = Shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = SurfaceContainerHigh,
            contentColor = OnSurface,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawWavyPattern(
                        color = primaryColor.copy(alpha = 0.15f),
                        percent = progress,
                        shift = shift.value,
                        periodPx = periodPx,
                        amplitudePx = amplitudePx,
                    )
                }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp, horizontal = 20.dp)
            ) {
                Text(
                    text = stringResource(Res.string.weekly_goal),
                    style = MaterialTheme.typography.labelSmall,
                    color = OnSurfaceVariant,
                    fontWeight = FontWeight.ExtraBold,
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = "$workoutsThisWeek",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = OnSurface,
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "/ $weeklyGoal",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = OnSurface,
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    if (goalMet) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = stringResource(Res.string.goal_met),
                            tint = tertiaryColor,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = when {
                            goalMet -> stringResource(Res.string.goal_met)
                            remaining == 1 -> stringResource(Res.string.workout_remaining, remaining)
                            else -> stringResource(Res.string.workouts_remaining, remaining)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = progressColor,
                        fontWeight = FontWeight.Bold,
                    )
                    if (cardioWorkoutsThisWeek > 0) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "\u2022 $cardioWorkoutsThisWeek CARDIO",
                            style = MaterialTheme.typography.bodySmall,
                            color = OnSurfaceVariant,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}
