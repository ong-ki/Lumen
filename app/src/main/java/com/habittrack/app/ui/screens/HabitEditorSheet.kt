package com.habittrack.app.ui.screens

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.material3.Scaffold
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.window.Dialog
import androidx.compose.material3.ripple
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.habittrack.app.ui.theme.glassRim
import com.habittrack.app.ui.theme.liquidGlassSurface
import com.habittrack.app.ui.components.popOnChange
import com.habittrack.app.ui.components.pressBounce
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.text.font.FontWeight
import com.habittrack.app.ui.components.GlassCircleButton
import com.habittrack.app.ui.theme.GlassShapes
import com.habittrack.app.ui.theme.liquidGlass
import com.habittrack.app.ui.theme.tabular
import com.habittrack.app.data.Frequency
import com.habittrack.app.data.GoalDayOptions
import com.habittrack.app.data.TimeOfDay
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import com.habittrack.app.data.Habit
import com.habittrack.app.ui.components.HabitColorPalette
import com.habittrack.app.ui.components.HabitIcons
import com.habittrack.app.ui.components.colorFromHex

/**
 * Compact bottom sheet for creating (habit == null) or editing a habit.
 * Fields scroll if the screen is short; Cancel/Save stay pinned at the bottom.
 * [onSave] receives the habit with updated metadata; id == 0 means "new".
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitEditorSheet(
    habit: Habit?,
    onDismiss: () -> Unit,
    onSave: (Habit) -> Unit,
    onDelete: (Habit) -> Unit,
) {
    val isNew = habit == null
    var title by rememberSaveable { mutableStateOf(habit?.title ?: "") }
    var description by rememberSaveable { mutableStateOf(habit?.description ?: "") }
    var colorHex by rememberSaveable { mutableStateOf(habit?.colorHex ?: HabitColorPalette.first()) }
    var iconName by rememberSaveable { mutableStateOf(habit?.iconName ?: HabitIcons.keys.first()) }
    var frequency by rememberSaveable { mutableStateOf(habit?.frequency ?: Frequency.DAILY) }
    var targetCount by rememberSaveable { mutableIntStateOf(habit?.targetCount ?: 1) }
    var goalDays by rememberSaveable { mutableStateOf(habit?.goalDays) }
    val timeOfDay = habit?.timeOfDay ?: TimeOfDay.ALL_DAY
    var reminderOn by rememberSaveable { mutableStateOf(habit?.reminderEnabled ?: false) }
    var reminderHour by rememberSaveable { mutableIntStateOf(habit?.reminderHour ?: 8) }
    var reminderMinute by rememberSaveable { mutableIntStateOf(habit?.reminderMinute ?: 0) }
    var showTimePicker by rememberSaveable { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current
    // Asked only the first time a reminder is switched on (Android 13+), never at launch.
    val notifPermission = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { com.habittrack.app.ui.NavSession.permissionPromptActive = false }
    var titleError by remember { mutableStateOf(false) }

    val accent = colorFromHex(colorHex)

    val editorHaptics = com.habittrack.app.ui.components.LocalLumenHaptics.current
    fun save() {
        if (title.isBlank()) {
            titleError = true
            return
        }
        editorHaptics.success()
        onSave(
            (habit ?: Habit(title = "")).copy(
                title = title.trim(),
                description = description.trim(),
                colorHex = colorHex,
                iconName = iconName,
                frequency = frequency,
                targetCount = targetCount,
                goalDays = goalDays,
                timeOfDay = timeOfDay,
                reminderEnabled = reminderOn,
                reminderHour = reminderHour,
                reminderMinute = reminderMinute,
            )
        )
    }

    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val hairline = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    val cardShape = RoundedCornerShape(20.dp)

    // System-bar insets read from the host window: the dialog window doesn't receive them.
    // Full-screen layer inside the host screen (a Dialog window doesn't get correct system-bar
    // insets here). Scaffold insets keep the top bar under the status bar and the pinned button
    // above the navigation bar; Back closes it.
    androidx.activity.compose.BackHandler(onBack = onDismiss)
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentColor = onSurface,
        modifier = Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { } },
    ) { scaffoldPadding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(scaffoldPadding)
                .consumeWindowInsets(scaffoldPadding)
                .imePadding(),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // ── Title & note (compact) ─────────────────────────────────
                val titleStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = onSurface)
                val noteStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, color = onSurface)
                val cursor = androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.primary)
                Column(Modifier.fillMaxWidth().liquidGlassSurface(cardShape).padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(36.dp)
                                .popOnChange(iconName + colorHex, glow = accent)
                                .clip(RoundedCornerShape(11.dp))
                                .background(accent)
                                .glassRim(RoundedCornerShape(11.dp)),
                        ) {
                            Icon(HabitIcons[iconName] ?: Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        androidx.compose.foundation.text.BasicTextField(
                            value = title,
                            onValueChange = { title = it; titleError = false },
                            singleLine = true,
                            textStyle = titleStyle,
                            cursorBrush = cursor,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                            modifier = Modifier.weight(1f),
                            decorationBox = { inner ->
                                if (title.isEmpty()) Text("Title", style = titleStyle.copy(
                                    color = if (titleError) MaterialTheme.colorScheme.error else onSurfaceVariant, fontWeight = FontWeight.Medium))
                                inner()
                            },
                        )
                    }
                    if (titleError) {
                        Text("Title can't be empty", style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(start = 48.dp, top = 2.dp))
                    }
                    HorizontalDivider(Modifier.padding(start = 48.dp, top = 8.dp, bottom = 8.dp), thickness = 0.6.dp, color = hairline)
                    androidx.compose.foundation.text.BasicTextField(
                        value = description,
                        onValueChange = { description = it },
                        singleLine = true,
                        textStyle = noteStyle,
                        cursorBrush = cursor,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        modifier = Modifier.fillMaxWidth().padding(start = 48.dp),
                        decorationBox = { inner ->
                            if (description.isEmpty()) Text("Add a note (optional)", style = noteStyle.copy(color = onSurfaceVariant))
                            inner()
                        },
                    )
                }

                // ── Colour & icon ──────────────────────────────────────────
                Column(
                    Modifier.fillMaxWidth().liquidGlassSurface(cardShape).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    FieldLabel("COLOR")
                    ColorGrid(selected = colorHex, onSelect = { colorHex = it })
                    HorizontalDivider(thickness = 0.6.dp, color = hairline)
                    FieldLabel("ICON")
                    IconGrid(selected = iconName, accent = accent, onSelect = { iconName = it })
                }

                // ── Schedule & target ──────────────────────────────────────
                Column(Modifier.fillMaxWidth().liquidGlassSurface(cardShape).padding(horizontal = 14.dp)) {
                    SettingRow("Frequency") {
                        Box(Modifier.width(168.dp)) {
                            GlassSegmented(
                                options = Frequency.entries,
                                selected = frequency,
                                label = { it.name.lowercase().replaceFirstChar { c -> c.uppercase() } },
                                accent = accent,
                                onSelect = { frequency = it },
                            )
                        }
                    }
                    HorizontalDivider(thickness = 0.6.dp, color = hairline)
                    SettingRow("Times per ${if (frequency == Frequency.DAILY) "day" else "week"}") {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            GlassCircleButton(
                                onClick = { targetCount = (targetCount - 1).coerceAtLeast(1) },
                                enabled = targetCount > 1,
                                modifier = Modifier.size(34.dp),
                            ) { Icon(Icons.Filled.Remove, contentDescription = "Decrease target", modifier = Modifier.size(18.dp)) }
                            Text(
                                "$targetCount",
                                style = MaterialTheme.typography.titleMedium.tabular(),
                                color = onSurface,
                                modifier = Modifier.widthIn(min = 36.dp).popOnChange(targetCount),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            )
                            GlassCircleButton(
                                onClick = { targetCount = (targetCount + 1).coerceAtMost(99) },
                                enabled = targetCount < 99,
                                modifier = Modifier.size(34.dp),
                            ) { Icon(Icons.Filled.Add, contentDescription = "Increase target", modifier = Modifier.size(18.dp)) }
                        }
                    }
                    HorizontalDivider(thickness = 0.6.dp, color = hairline)
                    Column(Modifier.padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Goal", style = MaterialTheme.typography.bodyLarge, color = onSurface)
                        GoalChips(selected = goalDays, accent = accent, onSelect = { goalDays = it }, modifier = Modifier.fillMaxWidth())
                    }
                    HorizontalDivider(thickness = 0.6.dp, color = hairline)
                    SettingRow("Reminder") {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            androidx.compose.animation.AnimatedVisibility(reminderOn) {
                                val timePress = remember { MutableInteractionSource() }
                                Text(
                                    formatReminderTime(context, reminderHour, reminderMinute),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = accent,
                                    modifier = Modifier
                                        .pressBounce(timePress, 0.92f)
                                        .liquidGlassSurface(GlassShapes.Capsule, tint = accent, shadow = false)
                                        .clickable(timePress, null) { showTimePicker = true }
                                        .padding(horizontal = 12.dp, vertical = 7.dp),
                                )
                            }
                            androidx.compose.material3.Switch(
                                checked = reminderOn,
                                onCheckedChange = { on ->
                                    reminderOn = on
                                    if (on && android.os.Build.VERSION.SDK_INT >= 33 &&
                                        androidx.core.content.ContextCompat.checkSelfPermission(
                                            context, android.Manifest.permission.POST_NOTIFICATIONS,
                                        ) != android.content.pm.PackageManager.PERMISSION_GRANTED
                                    ) {
                                        com.habittrack.app.ui.NavSession.permissionPromptActive = true
                                        notifPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                },
                                colors = androidx.compose.material3.SwitchDefaults.colors(checkedTrackColor = accent),
                            )
                        }
                    }
                }
            }

            if (showTimePicker) {
                val pickerState = androidx.compose.material3.rememberTimePickerState(
                    reminderHour, reminderMinute, android.text.format.DateFormat.is24HourFormat(context),
                )
                androidx.compose.material3.AlertDialog(
                    onDismissRequest = { showTimePicker = false },
                    confirmButton = {
                        androidx.compose.material3.TextButton(onClick = {
                            reminderHour = pickerState.hour
                            reminderMinute = pickerState.minute
                            showTimePicker = false
                        }) { Text("Set", color = accent) }
                    },
                    dismissButton = {
                        androidx.compose.material3.TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
                    },
                    text = { androidx.compose.material3.TimePicker(pickerState) },
                )
            }

            // Pinned primary action (stays above the keyboard via imePadding)
            val savePress = remember { MutableInteractionSource() }
            Button(
                onClick = ::save,
                interactionSource = savePress,
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .height(50.dp)
                    .pressBounce(savePress, 0.96f)
                    .glassRim(GlassShapes.Capsule),
            ) {
                Text(if (isNew) "Create" else "Save", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp, letterSpacing = 0.8.sp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
    )
}

@Composable
private fun SettingRow(label: String, trailing: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f))
        trailing()
    }
}

/** Evenly spaced grid: [perRow] equal cells per row, last row padded so nothing is clipped. */
@Composable
private fun <T> EvenGrid(items: List<T>, perRow: Int, gap: androidx.compose.ui.unit.Dp, cell: @Composable (T) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(gap)) {
        items.chunked(perRow).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                row.forEach { Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { cell(it) } }
                repeat(perRow - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun ColorGrid(selected: String, onSelect: (String) -> Unit) {
    EvenGrid(HabitColorPalette, perRow = 8, gap = 6.dp) { hex ->
        val isSelected = hex.equals(selected, ignoreCase = true)
        val c = colorFromHex(hex)
        val press = remember { MutableInteractionSource() }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(34.dp)
                .pressBounce(press, 0.84f)
                .popOnChange(isSelected, glow = c)
                .then(if (isSelected) Modifier.border(2.dp, c, CircleShape) else Modifier)
                .padding(if (isSelected) 4.dp else 2.dp)
                .clip(CircleShape)
                .background(c)
                .glassRim(CircleShape)
                .clickable(press, ripple()) { onSelect(hex) },
        ) {
            if (isSelected) Icon(Icons.Filled.Check, contentDescription = "Selected", tint = Color.White, modifier = Modifier.size(15.dp))
        }
    }
}

@Composable
private fun IconGrid(selected: String, accent: Color, onSelect: (String) -> Unit) {
    val names = remember { HabitIcons.keys.toList() }
    EvenGrid(names, perRow = 5, gap = 8.dp) { name ->
        val isSelected = name == selected
        val press = remember { MutableInteractionSource() }
        val squircle = RoundedCornerShape(14.dp)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(44.dp)
                .pressBounce(press, 0.84f)
                .popOnChange(isSelected, glow = accent)
                .then(
                    if (isSelected) Modifier.clip(squircle).background(accent).glassRim(squircle)
                    else Modifier.liquidGlassSurface(squircle, shadow = false)
                )
                .clickable(press, ripple()) { onSelect(name) },
        ) {
            // Calm static glyph until selected; the selected tile plays its refined animation.
            com.habittrack.app.ui.components.AnimatedHabitIcon(
                iconName = name,
                tint = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                glow = Color.White,
                celebrate = isSelected,
                size = 24.dp,
                animate = isSelected,
            )
        }
    }
}

/** Frosted capsule track with a glowing accent thumb on the selected option. */
@Composable
private fun <T> GlassSegmented(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    accent: Color,
    onSelect: (T) -> Unit,
    textStyle: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.labelLarge,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(40.dp)
            .liquidGlass(GlassShapes.Capsule)
            .padding(3.dp),
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(GlassShapes.Capsule)
                    .background(if (isSelected) accent else Color.Transparent)
                    .clickable { onSelect(option) },
            ) {
                Text(
                    label(option),
                    style = textStyle,
                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

/** Compact single row of glass chips: Ongoing, 7d, 30d, 60d, 90d. */
@Composable
private fun GoalChips(selected: Int?, accent: Color, onSelect: (Int?) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        GoalDayOptions.forEach { option ->
            val isSelected = option == selected
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(if (option == null) 1.7f else 1f)
                    .height(32.dp)
                    .popOnChange(isSelected)
                    .liquidGlassSurface(GlassShapes.Capsule, tint = if (isSelected) accent else Color.Unspecified, shadow = false)
                    .background(if (isSelected) accent else Color.Transparent)
                    .clickable { onSelect(option) },
            ) {
                Text(
                    if (option == null) "Ongoing" else "${option}d",
                    style = MaterialTheme.typography.labelLarge.tabular(),
                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
            }
        }
    }
}

/** "08:00 AM" or "08:00", following the device's 12/24-hour setting. */
private fun formatReminderTime(context: android.content.Context, hour: Int, minute: Int): String =
    java.time.LocalTime.of(hour, minute).format(
        java.time.format.DateTimeFormatter.ofPattern(
            if (android.text.format.DateFormat.is24HourFormat(context)) "HH:mm" else "hh:mm a"
        )
    )
