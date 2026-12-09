package com.habittrack.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.habittrack.app.ui.theme.GlassShapes
import com.habittrack.app.ui.theme.glassRim
import com.habittrack.app.ui.theme.liquidGlass
import com.habittrack.app.ui.theme.liquidGlassSurface
import com.habittrack.app.ui.theme.tabular
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** SnackbarHost whose snackbars are floating frosted-glass capsules. */
@Composable
fun GlassSnackbarHost(state: SnackbarHostState, modifier: Modifier = Modifier) {
    SnackbarHost(state, modifier) { data -> GlassSnackbar(data) }
}

@Composable
private fun GlassSnackbar(data: SnackbarData) {
    Row(
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .fillMaxWidth()
            .liquidGlass(GlassShapes.Pill, elevated = true)
            .padding(start = 18.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            data.visuals.message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f).padding(vertical = 10.dp),
        )
        data.visuals.actionLabel?.let { label ->
            TextButton(onClick = { data.performAction() }) {
                Text(label, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
            }
        }
        if (data.visuals.withDismissAction) {
            SpringIconButton(Icons.Filled.Close, "Dismiss", onClick = { data.dismiss() })
        }
    }
}

/** Round glass button used for steppers and small actions. */
@Composable
fun GlassCircleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val interaction = androidx.compose.runtime.remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(40.dp)
            .pressBounce(interaction, pressedScale = 0.82f)
            .alpha(if (enabled) 1f else 0.4f)
            .liquidGlass(GlassShapes.Capsule)
            .clickable(interactionSource = interaction, indication = androidx.compose.material3.ripple(),
                enabled = enabled, role = Role.Button, onClick = onClick),
    ) {
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) { content() }
    }
}

/** Frosted capsule grouping top-bar actions. */
@Composable
fun GlassActionPill(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = modifier.padding(end = 12.dp).liquidGlass(GlassShapes.Capsule).padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/**
 * Unified 24.dp HyperOS 4 Liquid Glass dialog used across the entire app for consistent
 * container radius, hairline border, typography hierarchy (19.sp bold title, 14.sp muted
 * subtitle), and bottom pill action bar.
 */
@Composable
fun LumenDialog(
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    headerTrailing: (@Composable () -> Unit)? = null,
    dismissLabel: String? = "Cancel",
    confirmLabel: String = "Done",
    confirmColor: Color = MaterialTheme.colorScheme.primary,
    confirmEnabled: Boolean = true,
    onConfirm: () -> Unit = onDismiss,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(24.dp)
    val cancelPress = remember { MutableInteractionSource() }
    val confirmPress = remember { MutableInteractionSource() }

    Dialog(onDismissRequest = onDismiss) {
        CompositionLocalProvider(LocalContentColor provides scheme.onSurface) {
            Column(
                modifier = modifier
                    .fillMaxWidth()
                    .heightIn(max = 580.dp)
                    .liquidGlass(shape, elevated = true)
                    .padding(20.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = scheme.onSurface,
                        )
                        if (subtitle != null) {
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = subtitle,
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                                color = scheme.onSurfaceVariant,
                            )
                        }
                    }
                    headerTrailing?.invoke()
                }

                Spacer(Modifier.height(14.dp))
                content()
                Spacer(Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (dismissLabel != null) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .pressBounce(cancelPress, 0.95f)
                                .liquidGlassSurface(CircleShape, shadow = false)
                                .clip(CircleShape)
                                .clickable(cancelPress, ripple(), onClick = onDismiss),
                        ) {
                            Text(
                                text = dismissLabel,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = scheme.onSurfaceVariant,
                            )
                        }
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .pressBounce(confirmPress, 0.95f)
                            .alpha(if (confirmEnabled) 1f else 0.45f)
                            .clip(CircleShape)
                            .background(confirmColor)
                            .glassRim(CircleShape)
                            .clickable(
                                interactionSource = confirmPress,
                                indication = ripple(color = Color.White),
                                enabled = confirmEnabled,
                                onClick = onConfirm,
                            ),
                    ) {
                        Text(
                            text = confirmLabel,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (confirmColor == scheme.primary) scheme.onPrimary else Color.White,
                        )
                    }
                }
            }
        }
    }
}

/** Unified confirmation dialog built on [LumenDialog] (used for Reset Timer, Delete Habit, etc.). */
@Composable
fun LumenConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    confirmColor: Color,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    LumenDialog(
        title = title,
        onDismiss = onDismiss,
        dismissLabel = "Cancel",
        confirmLabel = confirmLabel,
        confirmColor = confirmColor,
        onConfirm = onConfirm,
    ) {
        Text(
            text = message,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Quick-adjust dialog for setting one day's exact count on a multi-target habit. */
@Composable
fun DayCountDialog(
    habitTitle: String,
    day: LocalDate,
    initialCount: Int,
    target: Int,
    accent: Color,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    var count by remember { mutableIntStateOf(initialCount) }
    Dialog(onDismissRequest = onDismiss) {
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
        Column(
            modifier = Modifier
                .liquidGlass(GlassShapes.Card, elevated = true, fillAlpha = 0.94f)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                day.format(DateTimeFormatter.ofPattern("EEEE, MMM d")),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                habitTitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(20.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                GlassCircleButton(onClick = { count = (count - 1).coerceAtLeast(0) }, enabled = count > 0) {
                    Icon(Icons.Filled.Remove, contentDescription = "Decrease")
                }
                Text(
                    "$count/$target",
                    style = MaterialTheme.typography.headlineMedium.tabular(),
                    color = if (count >= target) accent else MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(min = 112.dp),
                )
                GlassCircleButton(onClick = { count = (count + 1).coerceAtMost(99) }, enabled = count < 99) {
                    Icon(Icons.Filled.Add, contentDescription = "Increase")
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QuickChip("Clear", selected = count == 0) { count = 0 }
                QuickChip("Done", selected = count == target) { count = target }
            }
            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                TextButton(onClick = { onConfirm(count) }) { Text("Save", fontWeight = FontWeight.SemiBold) }
            }
        }
        }
    }
}

@Composable
private fun QuickChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(GlassShapes.Pill)
            .liquidGlass(GlassShapes.Pill)
            .then(
                if (selected) Modifier.background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)) else Modifier
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) { Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface) }
}
