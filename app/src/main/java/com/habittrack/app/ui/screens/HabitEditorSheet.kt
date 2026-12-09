package com.habittrack.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.habittrack.app.data.Frequency
import com.habittrack.app.data.Habit
import com.habittrack.app.data.TimeOfDay
import com.habittrack.app.ui.components.AppleEmoji
import com.habittrack.app.ui.components.AppleEmojiCatalog
import com.habittrack.app.ui.components.GlassCircleButton
import com.habittrack.app.ui.components.HabitColorPalette
import com.habittrack.app.ui.components.resolveAppleEmojiKey
import com.habittrack.app.ui.components.LocalLumenHaptics
import com.habittrack.app.ui.components.SpringIconButton
import com.habittrack.app.ui.components.StartDateTimeDialog
import com.habittrack.app.ui.components.colorFromHex
import com.habittrack.app.ui.components.formatDateTimeWithSeconds
import com.habittrack.app.ui.components.popOnChange
import com.habittrack.app.ui.components.pressBounce
import com.habittrack.app.ui.components.rememberScrollBackAction
import com.habittrack.app.ui.theme.GlassShapes
import com.habittrack.app.ui.theme.glassRim
import com.habittrack.app.ui.theme.liquidGlassSurface
import com.habittrack.app.ui.theme.tabular

private val EDITOR_GOAL_PRESETS: List<Int?> = listOf(null, 3, 7, 14, 30, 90)

/**
 * Clean, breathable full-screen sheet for creating (`habit == null`) or editing a habit.
 * Matches Lumen's unified minimalist visual language across Light & Dark modes.
 */
@Composable
fun HabitEditorSheet(
    habit: Habit?,
    onDismiss: () -> Unit,
    onSave: (Habit) -> Unit,
    @Suppress("UNUSED_PARAMETER") onDelete: (Habit) -> Unit,
) {
    val isNew = habit == null
    var title by rememberSaveable { mutableStateOf(habit?.title ?: "") }
    var description by rememberSaveable { mutableStateOf(habit?.description ?: "") }
    var colorHex by rememberSaveable { mutableStateOf(habit?.colorHex ?: HabitColorPalette.first()) }
    var iconName by rememberSaveable {
        mutableStateOf(resolveAppleEmojiKey(habit?.iconName ?: AppleEmojiCatalog.first().key))
    }
    var goalDays by rememberSaveable { mutableStateOf(habit?.goalDays) }
    var goalInput by rememberSaveable { mutableStateOf(habit?.goalDays?.toString() ?: "") }
    var startedAtMillis by rememberSaveable { mutableLongStateOf(habit?.startedAtMillis ?: System.currentTimeMillis()) }
    var startTimeEdited by rememberSaveable { mutableStateOf(false) }
    var showStartTimePicker by rememberSaveable { mutableStateOf(false) }
    var titleFocused by remember { mutableStateOf(false) }
    var titleError by remember { mutableStateOf(false) }

    val accent = colorFromHex(colorHex)
    val haptics = LocalLumenHaptics.current
    val scheme = MaterialTheme.colorScheme
    val hairline = scheme.outlineVariant

    fun save() {
        if (title.isBlank()) {
            titleError = true
            haptics.tap()
            return
        }
        haptics.success()
        onSave(
            (habit ?: Habit(title = "")).copy(
                title = title.trim(),
                description = description.trim(),
                colorHex = colorHex,
                iconName = iconName,
                frequency = habit?.frequency ?: Frequency.DAILY,
                targetCount = habit?.targetCount ?: 1,
                goalDays = goalDays,
                timeOfDay = habit?.timeOfDay ?: TimeOfDay.ALL_DAY,
                // 0L signals HabitViewModel.saveHabit to anchor to exact save-time System.currentTimeMillis().
                startedAtMillis = if (isNew && !startTimeEdited) 0L else startedAtMillis,
            )
        )
    }

    val scrollState = rememberScrollState()
    BackHandler(onBack = onDismiss)
    rememberScrollBackAction(scrollState)
    Scaffold(
        containerColor = scheme.background,
        contentColor = scheme.onSurface,
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) { detectTapGestures { } },
    ) { scaffoldPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(scaffoldPadding)
                .consumeWindowInsets(scaffoldPadding)
                .imePadding(),
        ) {
            // ── Top Header ───────────────────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .padding(start = 20.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (isNew) "New Habit" else "Edit Habit",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface,
                )
                SpringIconButton(
                    icon = Icons.Filled.Close,
                    contentDescription = "Close",
                    onClick = {
                        haptics.tap()
                        onDismiss()
                    },
                    tint = scheme.onSurfaceVariant,
                )
            }
            HorizontalDivider(thickness = 0.6.dp, color = hairline)

            // ── Scrollable Sections ──────────────────────────────────────────
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(scrollState)
                    .padding(vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                // ── Section 1: Habit Name ────────────────────────────────────
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    EditorSectionLabel("Habit Name", accent)
                    val inputShape = RoundedCornerShape(16.dp)
                    val borderColor = when {
                        titleError -> scheme.error
                        titleFocused -> scheme.primary
                        else -> scheme.outlineVariant
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .clip(inputShape)
                            .background(scheme.surface)
                            .border(if (titleFocused || titleError) 1.4.dp else 0.8.dp, borderColor, inputShape)
                            .padding(horizontal = 14.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .popOnChange(iconName + colorHex, glow = accent)
                                .clip(RoundedCornerShape(10.dp))
                                .background(scheme.background)
                                .border(0.8.dp, scheme.outlineVariant, RoundedCornerShape(10.dp)),
                        ) {
                            AppleEmoji(
                                emojiKey = iconName,
                                size = 22.dp,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        BasicTextField(
                            value = title,
                            onValueChange = { title = it; titleError = false },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = 16.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = scheme.onSurface,
                            ),
                            cursorBrush = SolidColor(accent),
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                            modifier = Modifier
                                .weight(1f)
                                .onFocusChanged { titleFocused = it.isFocused },
                            decorationBox = { inner ->
                                if (title.isEmpty()) {
                                    Text(
                                        text = "e.g. Morning Run, Read, Meditate",
                                        fontSize = 16.sp,
                                        color = scheme.onSurfaceVariant.copy(alpha = 0.55f),
                                        maxLines = 1,
                                    )
                                }
                                inner()
                            },
                        )
                    }
                    if (titleError) {
                        Text(
                            text = "Please enter a habit name",
                            fontSize = 12.sp,
                            color = scheme.error,
                            modifier = Modifier.padding(start = 4.dp),
                        )
                    }
                }

                // ── Section 2: Emoji & Accent Color ──────────────────────────
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    EditorSectionLabel("Emoji & Color", accent, Modifier.padding(horizontal = 20.dp))

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(AppleEmojiCatalog, key = { it.key }) { spec ->
                            val selected = spec.key == iconName
                            val press = remember { MutableInteractionSource() }
                            val tileShape = RoundedCornerShape(14.dp)
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(52.dp)
                                    .pressBounce(press, 0.86f)
                                    .popOnChange(selected, glow = scheme.primary)
                                    .clip(tileShape)
                                    .background(
                                        if (selected) scheme.primary.copy(alpha = 0.14f) else scheme.surface
                                    )
                                    .border(
                                        width = if (selected) 1.6.dp else 0.8.dp,
                                        color = if (selected) scheme.primary else scheme.outlineVariant,
                                        shape = tileShape,
                                    )
                                    .clickable(press, ripple()) {
                                        haptics.tap()
                                        iconName = spec.key
                                    },
                            ) {
                                AppleEmoji(
                                    emojiKey = spec.key,
                                    size = 32.dp,
                                    contentDescription = spec.label,
                                )
                            }
                        }
                    }

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(HabitColorPalette, key = { it }) { hex ->
                            val selected = hex.equals(colorHex, ignoreCase = true)
                            val c = colorFromHex(hex)
                            val press = remember { MutableInteractionSource() }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(38.dp)
                                    .pressBounce(press, 0.86f)
                                    .popOnChange(selected, glow = c)
                                    .then(if (selected) Modifier.border(2.dp, c, CircleShape) else Modifier)
                                    .padding(if (selected) 4.dp else 2.dp)
                                    .clip(CircleShape)
                                    .background(c)
                                    .glassRim(CircleShape)
                                    .clickable(press, ripple()) {
                                        haptics.tap()
                                        colorHex = hex
                                    },
                            ) {
                                if (selected) {
                                    Icon(
                                        Icons.Filled.Check,
                                        contentDescription = "Selected color",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // ── Section 3: Start Date & Time (HH:mm:ss) ──────────────────
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    EditorSectionLabel("Start Date & Time", accent)
                    val rowShape = RoundedCornerShape(16.dp)
                    val rowPress = remember { MutableInteractionSource() }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .pressBounce(rowPress, 0.98f)
                            .clip(rowShape)
                            .background(scheme.surface)
                            .border(0.8.dp, scheme.outlineVariant, rowShape)
                            .clickable(rowPress, ripple()) {
                                haptics.tap()
                                if (isNew && !startTimeEdited) startedAtMillis = System.currentTimeMillis()
                                showStartTimePicker = true
                            }
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(accent.copy(alpha = 0.14f)),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Schedule,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Start Date & Time",
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = scheme.onSurface,
                            )
                            Text(
                                text = if (isNew && !startTimeEdited) {
                                    "Now · starts at 0s on save"
                                } else {
                                    formatDateTimeWithSeconds(startedAtMillis)
                                },
                                style = MaterialTheme.typography.bodySmall.tabular(),
                                fontSize = 13.sp,
                                color = if (isNew && !startTimeEdited) scheme.onSurfaceVariant else accent,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Edit start time",
                            tint = scheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                // ── Section 4: User Goal (Days) ──────────────────────────────
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        EditorSectionLabel("Goal (Days)", accent)
                        Text(
                            text = goalDays?.let { if (it == 1) "1 day target" else "$it days target" } ?: "Auto milestones",
                            style = MaterialTheme.typography.labelMedium.tabular(),
                            color = scheme.onSurfaceVariant,
                        )
                    }

                    // Quick-select pill chips: Ongoing, 3d, 7d, 14d, 30d, 90d
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        EDITOR_GOAL_PRESETS.forEach { preset ->
                            val selected = goalDays == preset
                            val press = remember { MutableInteractionSource() }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(if (preset == null) 1.55f else 1f)
                                    .height(36.dp)
                                    .pressBounce(press, 0.92f)
                                    .clip(CircleShape)
                                    .background(
                                        if (selected) accent
                                        else scheme.onSurface.copy(alpha = 0.05f),
                                    )
                                    .then(
                                        if (selected) Modifier.glassRim(CircleShape)
                                        else Modifier.border(0.8.dp, scheme.onSurface.copy(alpha = 0.09f), CircleShape)
                                    )
                                    .clickable(press, ripple()) {
                                        haptics.tap()
                                        goalDays = preset
                                        goalInput = preset?.toString() ?: ""
                                    },
                            ) {
                                Text(
                                    text = if (preset == null) "Auto" else "${preset}d",
                                    style = MaterialTheme.typography.labelMedium.tabular(),
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (selected) Color.White else scheme.onSurface,
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    // Compact custom day stepper + numeric input
                    val stepperShape = RoundedCornerShape(16.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(stepperShape)
                            .background(scheme.surface)
                            .border(0.8.dp, scheme.outlineVariant, stepperShape)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "Custom days",
                            fontSize = 14.sp,
                            color = scheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        GlassCircleButton(
                            onClick = {
                                haptics.tap()
                                val next = ((goalDays ?: 1) - 1).coerceAtLeast(1)
                                goalDays = next
                                goalInput = next.toString()
                            },
                            enabled = (goalDays ?: 0) > 1,
                            modifier = Modifier.size(34.dp),
                        ) { Icon(Icons.Filled.Remove, contentDescription = "Decrease goal days", modifier = Modifier.size(16.dp)) }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .width(68.dp)
                                .height(36.dp)
                                .liquidGlassSurface(GlassShapes.Capsule, tint = if (goalDays != null) accent else Color.Unspecified, shadow = false),
                        ) {
                            BasicTextField(
                                value = goalInput,
                                onValueChange = { raw ->
                                    val digits = raw.filter { it.isDigit() }.take(4)
                                    goalInput = digits
                                    goalDays = digits.toIntOrNull()?.takeIf { it > 0 }?.coerceAtMost(3650)
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                textStyle = MaterialTheme.typography.titleSmall.tabular().copy(
                                    color = if (goalDays != null) accent else scheme.onSurface,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center,
                                ),
                                cursorBrush = SolidColor(accent),
                                modifier = Modifier.fillMaxWidth(),
                                decorationBox = { inner ->
                                    if (goalInput.isEmpty()) {
                                        Text(
                                            text = "—",
                                            fontSize = 14.sp,
                                            color = scheme.onSurfaceVariant.copy(alpha = 0.55f),
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                    inner()
                                },
                            )
                        }

                        GlassCircleButton(
                            onClick = {
                                haptics.tap()
                                val next = ((goalDays ?: 0) + 1).coerceAtMost(3650)
                                goalDays = next
                                goalInput = next.toString()
                            },
                            enabled = (goalDays ?: 0) < 3650,
                            modifier = Modifier.size(34.dp),
                        ) { Icon(Icons.Filled.Add, contentDescription = "Increase goal days", modifier = Modifier.size(16.dp)) }
                    }
                }
            }

            // ── Bottom Primary Pill CTA ──────────────────────────────────────
            HorizontalDivider(thickness = 0.6.dp, color = hairline)
            val savePress = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .pressBounce(savePress, 0.96f)
                        .clip(CircleShape)
                        .background(scheme.primary)
                        .clickable(
                            interactionSource = savePress,
                            indication = ripple(color = Color.White),
                            role = Role.Button,
                            onClickLabel = "Save Habit",
                            onClick = ::save,
                        ),
                ) {
                    Text(
                        text = if (isNew) "Save Habit" else "Save Changes",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onPrimary,
                    )
                }
            }
        }

        if (showStartTimePicker) {
            StartDateTimeDialog(
                initialMillis = startedAtMillis,
                accent = accent,
                onDismiss = { showStartTimePicker = false },
                onConfirm = { newMillis ->
                    startedAtMillis = newMillis
                    startTimeEdited = true
                    showStartTimePicker = false
                },
            )
        }
    }
}

@Composable
private fun EditorSectionLabel(
    text: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = accent,
        modifier = modifier,
    )
}
