package com.habittrack.app.ui.components

import com.habittrack.app.ui.theme.liquidGlassSurface
import com.habittrack.app.ui.theme.glassRim
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.remember
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.habittrack.app.data.Frequency
import com.habittrack.app.data.HabitLog
import com.habittrack.app.ui.theme.GlassShapes
import com.habittrack.app.ui.theme.tabular
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

private enum class DayStatus { DONE, PARTIAL, NONE }

/**
 * Compact row of [days] (oldest first; the last one is the selected date and gets a ring).
 * Each day is a small weekday initial over a 24dp circle: filled with the habit [accent] and a
 * bold number + tiny check when done, lightly tinted for partial progress, muted otherwise.
 * Days before the habit existed are faded; days after [today] are disabled. Each pill is its own
 * touch target: [onDayClick] receives the day and its current count.
 */
@Composable
fun DayStrip(
    days: List<LocalDate>,
    logs: Map<Long, HabitLog>,
    frequency: Frequency,
    target: Int,
    accent: Color,
    createdDay: Long,
    onDayClick: (LocalDate, Int) -> Unit,
    modifier: Modifier = Modifier,
    today: LocalDate = LocalDate.now(),
) {
    val selected = days.lastOrNull() ?: return
    val haptics = com.habittrack.app.ui.components.LocalLumenHaptics.current
    val scheme = MaterialTheme.colorScheme
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        days.forEach { day ->
            val epochDay = day.toEpochDay()
            val future = day.isAfter(today)
            val log = logs[epochDay]
            val count = log?.count ?: 0
            val dayTarget = log?.target ?: target
            val status = when {
                count <= 0 -> DayStatus.NONE
                // A weekly habit's target spans the week, so any check-in counts as "done that day".
                frequency == Frequency.WEEKLY || count >= dayTarget -> DayStatus.DONE
                else -> DayStatus.PARTIAL
            }
            val isSelected = day == selected
            val dayName = day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())
            val description = buildString {
                append(if (day == today) "Today" else dayName).append(' ').append(day.dayOfMonth).append(": ")
                append(
                    when {
                        future -> "upcoming"
                        status == DayStatus.DONE -> "done"
                        status == DayStatus.PARTIAL -> "$count of $dayTarget"
                        day == today -> "pending"
                        else -> "missed"
                    }
                )
            }
            val click = {
                haptics.tick()
                onDayClick(day, count)
            }

            // The whole column (initial + circle, 1/5 of the row) is the touch target.
            val interaction = remember { MutableInteractionSource() }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .alpha(if (future) 0.35f else if (epochDay < createdDay) 0.45f else 1f)
                    .clip(GlassShapes.Pill)
                    .pressBounce(interaction, pressedScale = 0.86f)
                    .clickable(
                        interactionSource = interaction,
                        indication = null,
                        enabled = !future,
                        role = Role.Button,
                        onClick = click,
                    )
                    .clearAndSetSemantics {
                        contentDescription = if (future) description else "$description. Tap to change."
                        role = Role.Button
                        if (!future) onClick { click(); true }
                    }
                    .padding(vertical = 2.dp),
            ) {
                // Mini pill capsule: weekday letter over the day number.
                val pill = GlassShapes.Capsule
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .size(width = 30.dp, height = 38.dp)
                        .popOnChange(status, glow = accent)
                        .then(
                            when (status) {
                                DayStatus.DONE -> Modifier.clip(pill).background(
                                    Brush.verticalGradient(listOf(lerp(accent, Color.White, 0.18f), accent))
                                ).glassRim(pill)
                                DayStatus.PARTIAL -> Modifier.liquidGlassSurface(pill, tint = accent, shadow = false)
                                    .background(accent.copy(alpha = 0.22f))
                                DayStatus.NONE -> Modifier.liquidGlassSurface(pill, shadow = false)
                            }
                        )
                        .then(if (isSelected) Modifier.border(1.5.dp, accent.copy(alpha = 0.9f), pill) else Modifier),
                ) {
                    val onPill = if (status == DayStatus.DONE) Color.White else scheme.onSurface
                    Text(
                        dayName.take(1).uppercase(),
                        fontSize = 9.sp,
                        lineHeight = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (status == DayStatus.DONE) Color.White.copy(alpha = 0.85f)
                        else if (isSelected) accent else scheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                    Text(
                        day.dayOfMonth.toString(),
                        style = MaterialTheme.typography.labelMedium.tabular(),
                        fontSize = 11.sp,
                        lineHeight = 13.sp,
                        fontWeight = if (isSelected || status == DayStatus.DONE) FontWeight.Bold else FontWeight.Medium,
                        color = onPill,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
