package com.habittrack.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.material3.ripple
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habittrack.app.BuildConfig
import com.habittrack.app.data.DEFAULT_REMINDER_PHRASES
import com.habittrack.app.data.HapticStyle
import com.habittrack.app.data.MotivationTopic
import com.habittrack.app.data.ReminderFontStyle
import com.habittrack.app.data.ReminderTextSize
import com.habittrack.app.data.ThemeMode
import com.habittrack.app.data.reminderPhraseFor
import com.habittrack.app.ui.NavSession
import com.habittrack.app.ui.components.LocalLumenHaptics
import com.habittrack.app.ui.components.LumenDialog
import com.habittrack.app.ui.components.ReminderPalette
import com.habittrack.app.ui.components.RollingReminderText
import com.habittrack.app.ui.components.SpringIconButton
import com.habittrack.app.ui.components.fontFamily
import com.habittrack.app.ui.components.fontStyle
import com.habittrack.app.ui.components.pressBounce
import com.habittrack.app.ui.components.rememberScrollBackAction
import com.habittrack.app.ui.components.reminderTextColor
import com.habittrack.app.ui.theme.GlassShapes
import com.habittrack.app.ui.theme.liquidGlassSurface
import com.habittrack.app.viewmodel.HabitUiState
import com.habittrack.app.viewmodel.HabitViewModel
import java.time.LocalDate
import java.time.LocalTime
import java.time.Year
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

private val GraphSpeedPresets = listOf(
    0.5f to "Slow",
    1.0f to "Normal",
    1.75f to "Fast",
)

private val OpenSourceCredits = listOf(
    "Jetpack Compose" to "UI toolkit · The Android Open Source Project",
    "Material 3 for Compose" to "Design components · The Android Open Source Project",
    "Room" to "Local database · The Android Open Source Project",
    "AndroidX Core & Lifecycle" to "Platform support · The Android Open Source Project",
    "Kotlin & Coroutines" to "Language and concurrency · JetBrains",
)

/**
 * Clean, minimalist full-width flat preference-list Settings screen supporting Light & Dark modes.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    state: HabitUiState,
    viewModel: HabitViewModel,
    onBack: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val haptics = LocalLumenHaptics.current
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    val handleBack = rememberScrollBackAction(scrollState) {
        haptics.tap()
        onBack()
    }

    val messages by viewModel.customReminderMessages.collectAsStateWithLifecycle()
    val font by viewModel.reminderFontStyle.collectAsStateWithLifecycle()
    val argb by viewModel.reminderTextColorHex.collectAsStateWithLifecycle()
    val textSize by viewModel.reminderTextSize.collectAsStateWithLifecycle()
    val progressNotifsOn by viewModel.progressNotificationsEnabled.collectAsStateWithLifecycle()
    val dailyMotivationOn by viewModel.dailyMotivationEnabled.collectAsStateWithLifecycle()
    val motivationHour by viewModel.dailyMotivationHour.collectAsStateWithLifecycle()
    val motivationMinute by viewModel.dailyMotivationMinute.collectAsStateWithLifecycle()
    val motivationTopic by viewModel.motivationTopic.collectAsStateWithLifecycle()
    val hapticStyle by viewModel.hapticStyle.collectAsStateWithLifecycle()

    var showMessagesDialog by rememberSaveable { mutableStateOf(false) }
    var showStyleDialog by rememberSaveable { mutableStateOf(false) }
    var showThemeDialog by rememberSaveable { mutableStateOf(false) }
    var showSpeedDialog by rememberSaveable { mutableStateOf(false) }
    var showMotivationTimeDialog by rememberSaveable { mutableStateOf(false) }
    var showMotivationTopicDialog by rememberSaveable { mutableStateOf(false) }
    var showHapticsDialog by rememberSaveable { mutableStateOf(false) }
    var showLicensesDialog by rememberSaveable { mutableStateOf(false) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { NavSession.permissionPromptActive = false }

    fun ensureNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            NavSession.permissionPromptActive = true
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val is24h = remember(context) { DateFormat.is24HourFormat(context) }
    val motivationTimeFormatted = remember(motivationHour, motivationMinute, is24h) {
        LocalTime.of(motivationHour, motivationMinute).format(
            DateTimeFormatter.ofPattern(if (is24h) "HH:mm" else "h:mm a", Locale.getDefault())
        )
    }

    val themeLabel = when (state.themeMode) {
        ThemeMode.SYSTEM -> "System"
        ThemeMode.LIGHT -> "Light"
        ThemeMode.DARK -> "Dark"
    }
    val speedLabel = GraphSpeedPresets
        .firstOrNull { abs(state.waveSpeed - it.first) < 0.08f }
        ?.second
        ?: String.format(Locale.US, "%.2gx", state.waveSpeed)

    val messagesSubtitle = when {
        messages.isEmpty() -> "Built-in daily phrases"
        messages.size == 1 -> "\"${messages.first()}\""
        else -> "${messages.size} saved · \"${messages.first()}\""
    }

    Scaffold(
        containerColor = scheme.background,
        contentColor = scheme.onBackground,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Text(
                            text = "Settings",
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold,
                            color = scheme.onSurface,
                        )
                    },
                    navigationIcon = {
                        SpringIconButton(
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Today",
                            onClick = handleBack,
                            tint = scheme.onSurface,
                            pressNudge = (-3).dp,
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = scheme.background,
                        scrolledContainerColor = scheme.background,
                    ),
                )
                HorizontalDivider(
                    thickness = 0.8.dp,
                    color = scheme.onSurface.copy(alpha = 0.10f),
                )
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(scrollState)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
        ) {
            // ── 1. Daily Reminder ────────────────────────────────────────────
            SettingsSectionHeader("Daily Reminder")
            SettingsRow(
                icon = Icons.Outlined.ChatBubbleOutline,
                title = "Reminder Messages",
                subtitle = messagesSubtitle,
                onClick = {
                    haptics.tap()
                    showMessagesDialog = true
                },
            )
            SettingsRow(
                icon = Icons.Outlined.Palette,
                title = "Reminder Style",
                subtitle = "${font.label} · ${textSize.label}",
                subtitleTrailing = {
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .border(0.8.dp, scheme.onSurface.copy(alpha = 0.25f), CircleShape)
                            .background(
                                if (argb == null) Brush.linearGradient(listOf(Color.White, Color(0xFF101B2A)))
                                else SolidColor(reminderTextColor(argb)),
                            ),
                    )
                },
                onClick = {
                    haptics.tap()
                    showStyleDialog = true
                },
            )

            SettingsGroupDivider()

            // ── 2. Appearance ────────────────────────────────────────────────
            SettingsSectionHeader("Appearance")
            SettingsRow(
                icon = Icons.Outlined.DarkMode,
                title = "Theme",
                subtitle = themeLabel,
                onClick = {
                    haptics.tap()
                    showThemeDialog = true
                },
            )
            SettingsRow(
                icon = Icons.Outlined.Speed,
                title = "Graph Motion Speed",
                subtitle = speedLabel,
                onClick = {
                    haptics.tap()
                    showSpeedDialog = true
                },
            )

            SettingsGroupDivider()

            // ── 3. Notifications ─────────────────────────────────────────────
            SettingsSectionHeader("Notifications")
            SettingsRow(
                icon = Icons.Outlined.EventAvailable,
                title = "Progress Notifications",
                subtitle = "Receive notifications about your progress.",
                trailing = {
                    Switch(
                        checked = progressNotifsOn,
                        onCheckedChange = { enabled ->
                            haptics.tap()
                            viewModel.setProgressNotificationsEnabled(enabled)
                            if (enabled) ensureNotificationPermissionIfNeeded()
                        },
                    )
                },
                onClick = {
                    haptics.tap()
                    val next = !progressNotifsOn
                    viewModel.setProgressNotificationsEnabled(next)
                    if (next) ensureNotificationPermissionIfNeeded()
                },
            )
            SettingsRow(
                icon = Icons.Outlined.Lightbulb,
                title = "Daily Motivation",
                subtitle = if (dailyMotivationOn) {
                    "Receive the quote of the day · $motivationTimeFormatted"
                } else {
                    "Receive the quote of the day."
                },
                trailing = {
                    Switch(
                        checked = dailyMotivationOn,
                        onCheckedChange = { enabled ->
                            haptics.tap()
                            viewModel.setDailyMotivationEnabled(enabled)
                            if (enabled) ensureNotificationPermissionIfNeeded()
                        },
                    )
                },
                onClick = {
                    haptics.tap()
                    showMotivationTimeDialog = true
                },
            )
            SettingsRow(
                icon = Icons.Outlined.AutoAwesome,
                title = "Motivation Focus",
                subtitle = motivationTopic.label,
                onClick = {
                    haptics.tap()
                    showMotivationTopicDialog = true
                },
            )

            SettingsGroupDivider()

            // ── 4. Haptics ───────────────────────────────────────────────────
            SettingsSectionHeader("Haptics")
            SettingsRow(
                icon = Icons.Outlined.Vibration,
                title = "Haptic Feedback",
                subtitle = hapticStyle.label,
                onClick = {
                    haptics.tap()
                    showHapticsDialog = true
                },
            )

            SettingsGroupDivider()

            // ── 5. About ─────────────────────────────────────────────────────
            SettingsSectionHeader("About")
            SettingsRow(
                icon = Icons.AutoMirrored.Outlined.MenuBook,
                title = "App Guide",
                subtitle = "Replay the onboarding walkthrough",
                onClick = {
                    haptics.tap()
                    viewModel.replayOnboarding()
                },
            )
            SettingsRow(
                icon = Icons.Outlined.Description,
                title = "Licenses",
                subtitle = "Open-source licenses and legal notices",
                onClick = {
                    haptics.tap()
                    showLicensesDialog = true
                },
            )
            SettingsRow(
                icon = Icons.Outlined.Info,
                title = "Version",
                subtitle = "Lumen v${BuildConfig.VERSION_NAME}",
                onClick = null,
            )
        }
    }

    // ── Dialogs ──────────────────────────────────────────────────────────────

    if (showMessagesDialog) {
        ReminderMessagesDialog(
            viewModel = viewModel,
            onDismiss = { showMessagesDialog = false },
        )
    }

    if (showStyleDialog) {
        ReminderStyleDialog(
            viewModel = viewModel,
            onDismiss = { showStyleDialog = false },
        )
    }

    if (showThemeDialog) {
        SingleChoiceDialog(
            title = "Theme",
            options = listOf(
                ThemeMode.SYSTEM to "System",
                ThemeMode.LIGHT to "Light",
                ThemeMode.DARK to "Dark",
            ),
            selected = state.themeMode,
            onSelect = { mode ->
                haptics.tap()
                viewModel.setThemeMode(mode)
                showThemeDialog = false
            },
            onDismiss = { showThemeDialog = false },
        )
    }

    if (showSpeedDialog) {
        val currentPreset = GraphSpeedPresets.minByOrNull { abs(state.waveSpeed - it.first) }?.first ?: 1.0f
        SingleChoiceDialog(
            title = "Graph Motion Speed",
            options = GraphSpeedPresets,
            selected = currentPreset,
            onSelect = { speed ->
                haptics.tap()
                viewModel.setWaveSpeed(speed)
                showSpeedDialog = false
            },
            onDismiss = { showSpeedDialog = false },
        )
    }

    if (showMotivationTimeDialog) {
        val pickerState = rememberTimePickerState(
            initialHour = motivationHour,
            initialMinute = motivationMinute,
            is24Hour = is24h,
        )
        LumenDialog(
            title = "Daily Motivation Time",
            onDismiss = { showMotivationTimeDialog = false },
            dismissLabel = "Cancel",
            confirmLabel = "Apply",
            onConfirm = {
                haptics.tap()
                viewModel.setDailyMotivationTime(pickerState.hour, pickerState.minute)
                if (!dailyMotivationOn) {
                    viewModel.setDailyMotivationEnabled(true)
                    ensureNotificationPermissionIfNeeded()
                }
                showMotivationTimeDialog = false
            },
        ) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                TimePicker(state = pickerState)
            }
        }
    }

    if (showMotivationTopicDialog) {
        SingleChoiceDialog(
            title = "Motivation Focus",
            options = MotivationTopic.entries.map { it to it.label },
            selected = motivationTopic,
            onSelect = { topic ->
                haptics.tap()
                viewModel.setMotivationTopic(topic)
                showMotivationTopicDialog = false
            },
            onDismiss = { showMotivationTopicDialog = false },
        )
    }

    if (showHapticsDialog) {
        SingleChoiceDialog(
            title = "Haptic Feedback",
            options = HapticStyle.entries.map { it to it.label },
            selected = hapticStyle,
            onSelect = { style ->
                viewModel.setHapticStyle(style)
                haptics.preview(style)
            },
            onDismiss = { showHapticsDialog = false },
        )
    }

    if (showLicensesDialog) {
        LicensesDialog(
            version = BuildConfig.VERSION_NAME,
            onDismiss = { showLicensesDialog = false },
        )
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        fontSize = 13.5.sp,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 72.dp, top = 16.dp, bottom = 8.dp, end = 16.dp),
    )
}

@Composable
private fun SettingsGroupDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(top = 6.dp),
        thickness = 0.8.dp,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
    )
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    subtitleTrailing: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)?,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 68.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(end = 16.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.width(72.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = scheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp),
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = subtitle,
                    fontSize = 13.5.sp,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                subtitleTrailing?.invoke()
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(12.dp))
            trailing()
        }
    }
}

@Composable
private fun <T> SingleChoiceDialog(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    LumenDialog(
        title = title,
        onDismiss = onDismiss,
        dismissLabel = null,
        confirmLabel = "Done",
        onConfirm = onDismiss,
    ) {
        Column {
            options.forEach { (value, label) ->
                val isSelected = value == selected
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelect(value) }
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(
                        selected = isSelected,
                        onClick = { onSelect(value) },
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = label,
                        fontSize = 15.5.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun ReminderMessagesDialog(
    viewModel: HabitViewModel,
    onDismiss: () -> Unit,
) {
    val messages by viewModel.customReminderMessages.collectAsStateWithLifecycle()
    val font by viewModel.reminderFontStyle.collectAsStateWithLifecycle()
    val argb by viewModel.reminderTextColorHex.collectAsStateWithLifecycle()
    val textSize by viewModel.reminderTextSize.collectAsStateWithLifecycle()
    val previewSize by animateFloatAsState(textSize.sizeSp.toFloat(), tween(220), label = "reminderPreviewSize")
    val haptics = LocalLumenHaptics.current
    val scheme = MaterialTheme.colorScheme
    var draft by rememberSaveable { mutableStateOf("") }
    var editing by rememberSaveable { mutableIntStateOf(-1) }
    var editDraft by rememberSaveable { mutableStateOf("") }
    var previewShift by rememberSaveable { mutableIntStateOf(0) }

    fun add() {
        if (draft.isNotBlank()) {
            viewModel.addReminderMessage(draft)
            draft = ""
            haptics.tap()
        }
    }

    val previewColor = reminderTextColor(argb)
    val previewPhrases = messages.ifEmpty { DEFAULT_REMINDER_PHRASES }
    val previewText = reminderPhraseFor(previewPhrases, LocalDate.now().toEpochDay(), previewShift)

    LumenDialog(
        title = "Reminder Messages",
        onDismiss = onDismiss,
        dismissLabel = null,
        confirmLabel = "Done",
        onConfirm = onDismiss,
    ) {
        // Live rolling marquee preview (tap to cycle phrases)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .clip(GlassShapes.Capsule)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClickLabel = "Next phrase",
                ) {
                    haptics.tick()
                    previewShift++
                }
                .drawBehind {
                    drawRect(scheme.onSurface.copy(alpha = 0.04f))
                    drawRect(
                        Brush.radialGradient(
                            listOf(previewColor.copy(alpha = 0.16f), Color.Transparent),
                            center = center,
                            radius = size.width * 0.45f,
                        ),
                    )
                }
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(
                Triple(previewText, font, argb),
                transitionSpec = {
                    (fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 4 })
                        .togetherWith(fadeOut(tween(160)) + slideOutVertically(tween(220)) { -it / 4 })
                },
                label = "reminderPreview",
            ) { (text, f, c) ->
                RollingReminderText(
                    text = text,
                    style = TextStyle(
                        fontSize = previewSize.sp,
                        fontFamily = f.fontFamily,
                        fontStyle = f.fontStyle,
                        fontWeight = FontWeight.Medium,
                        color = reminderTextColor(c),
                    ),
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // Add reminder input + circular '+' button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .clip(GlassShapes.Capsule)
                .background(scheme.onSurface.copy(alpha = 0.04f))
                .border(0.6.dp, scheme.onSurface.copy(alpha = 0.14f), GlassShapes.Capsule)
                .padding(start = 14.dp, end = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (draft.isEmpty()) {
                    Text(
                        "Add reminder...",
                        fontSize = 14.sp,
                        color = scheme.onSurfaceVariant.copy(alpha = 0.55f),
                        maxLines = 1,
                    )
                }
                BasicTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = scheme.onSurface,
                        fontSize = 14.sp,
                    ),
                    cursorBrush = SolidColor(scheme.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { add() }),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            val press = remember { MutableInteractionSource() }
            val enabled = draft.isNotBlank()
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .pressBounce(press, 0.85f)
                    .clip(CircleShape)
                    .background(if (enabled) scheme.primary.copy(alpha = 0.22f) else scheme.onSurface.copy(alpha = 0.06f))
                    .clickable(press, ripple(), enabled = enabled) { add() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Filled.Add,
                    contentDescription = "Add reminder",
                    modifier = Modifier.size(18.dp),
                    tint = if (enabled) scheme.primary else scheme.onSurfaceVariant.copy(alpha = 0.4f),
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        Column(
            modifier = Modifier
                .heightIn(max = 220.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            if (messages.isEmpty()) {
                Text(
                    "No custom messages yet. Lumen's built-in phrases are shown.",
                    fontSize = 13.sp,
                    color = scheme.onSurfaceVariant.copy(alpha = 0.72f),
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                )
            } else {
                messages.forEachIndexed { i, msg ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                haptics.tap()
                                editing = i
                                editDraft = msg
                            }
                            .padding(start = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (editing == i) {
                            BasicTextField(
                                value = editDraft,
                                onValueChange = { editDraft = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = scheme.onSurface,
                                    fontSize = 14.sp,
                                ),
                                cursorBrush = SolidColor(scheme.primary),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(onDone = {
                                    viewModel.updateReminderMessage(i, editDraft)
                                    editing = -1
                                }),
                                modifier = Modifier.weight(1f),
                            )
                            SettingsMiniIcon(Icons.Filled.Check, "Save", scheme.primary) {
                                haptics.tap()
                                viewModel.updateReminderMessage(i, editDraft)
                                editing = -1
                            }
                        } else {
                            Text(
                                msg,
                                fontSize = 14.sp,
                                color = scheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            SettingsMiniIcon(
                                Icons.Filled.Close,
                                "Delete reminder",
                                scheme.onSurfaceVariant.copy(alpha = 0.55f),
                            ) {
                                haptics.heavy()
                                viewModel.removeReminderMessage(i)
                                if (editing > i) editing--
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReminderStyleDialog(
    viewModel: HabitViewModel,
    onDismiss: () -> Unit,
) {
    val messages by viewModel.customReminderMessages.collectAsStateWithLifecycle()
    val font by viewModel.reminderFontStyle.collectAsStateWithLifecycle()
    val argb by viewModel.reminderTextColorHex.collectAsStateWithLifecycle()
    val textSize by viewModel.reminderTextSize.collectAsStateWithLifecycle()
    val previewSize by animateFloatAsState(textSize.sizeSp.toFloat(), tween(220), label = "stylePreviewSize")
    val haptics = LocalLumenHaptics.current
    val scheme = MaterialTheme.colorScheme
    val previewColor = reminderTextColor(argb)
    val previewPhrases = messages.ifEmpty { DEFAULT_REMINDER_PHRASES }
    val previewText = reminderPhraseFor(previewPhrases, LocalDate.now().toEpochDay(), 0)

    LumenDialog(
        title = "Reminder Style",
        onDismiss = onDismiss,
        dismissLabel = null,
        confirmLabel = "Done",
        onConfirm = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
                    .clip(GlassShapes.Capsule)
                    .drawBehind {
                        drawRect(scheme.onSurface.copy(alpha = 0.04f))
                        drawRect(
                            Brush.radialGradient(
                                listOf(previewColor.copy(alpha = 0.16f), Color.Transparent),
                                center = center,
                                radius = size.width * 0.45f,
                            ),
                        )
                    }
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                RollingReminderText(
                    text = previewText,
                    style = TextStyle(
                        fontSize = previewSize.sp,
                        fontFamily = font.fontFamily,
                        fontStyle = font.fontStyle,
                        fontWeight = FontWeight.Medium,
                        color = previewColor,
                    ),
                )
            }

            Text("Font", fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = scheme.onSurfaceVariant)
            SettingsSegmentedBar(
                options = ReminderFontStyle.entries.map { it to it.label },
                selected = font,
                onSelect = viewModel::setReminderFontStyle,
                fontFor = { it.fontFamily to it.fontStyle },
            )

            Text("Size", fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = scheme.onSurfaceVariant)
            SettingsSegmentedBar(
                options = ReminderTextSize.entries.map { it to it.label },
                selected = textSize,
                onSelect = viewModel::setReminderTextSize,
                height = 34.dp,
                labelSizeFor = {
                    when (it) {
                        ReminderTextSize.SMALL -> 11.sp
                        ReminderTextSize.MEDIUM -> 12.sp
                        ReminderTextSize.LARGE -> 13.sp
                    }
                },
                tickHaptic = true,
            )

            Text("Text color", fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = scheme.onSurfaceVariant)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                (listOf<Long?>(null) + ReminderPalette).forEach { c ->
                    val active = c == argb
                    val ring by animateColorAsState(
                        if (active) scheme.primary else Color.Transparent,
                        label = "swatchRing",
                    )
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .clickable(onClickLabel = if (c == null) "Auto color" else "Choose color") {
                                haptics.tap()
                                viewModel.setReminderTextColor(c)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .border(1.5.dp, ring, CircleShape)
                                .padding(2.dp)
                                .clip(CircleShape)
                                .background(
                                    if (c == null) Brush.linearGradient(listOf(Color.White, Color(0xFF101B2A)))
                                    else SolidColor(Color(c)),
                                ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LicensesDialog(version: String, onDismiss: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    LumenDialog(
        title = "License & Legal",
        subtitle = "Lumen · v$version",
        onDismiss = onDismiss,
        dismissLabel = null,
        confirmLabel = "Done",
        onConfirm = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .heightIn(max = 340.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                "© ${Year.now().value} Lumen. All rights reserved. Your habits and logs stay on this device.",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
            )
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 12.dp),
                thickness = 0.5.dp,
                color = scheme.onSurfaceVariant.copy(alpha = 0.18f),
            )
            Text("Open-source software", style = MaterialTheme.typography.labelLarge, color = scheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            OpenSourceCredits.forEach { (name, detail) ->
                Column(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                    Text(name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    Text(
                        "$detail · Apache License 2.0",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant.copy(alpha = 0.75f),
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "Licensed under the Apache License, Version 2.0. You may obtain a copy at " +
                    "apache.org/licenses/LICENSE-2.0. Distributed on an \"AS IS\" basis, without warranties " +
                    "or conditions of any kind.",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant.copy(alpha = 0.7f),
            )
        }
    }
}

@Composable
private fun <T> SettingsSegmentedBar(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    fontFor: (T) -> Pair<FontFamily?, FontStyle?> = { null to null },
    modifier: Modifier = Modifier.fillMaxWidth(),
    height: Dp = 34.dp,
    labelSizeFor: (T) -> TextUnit = { 12.sp },
    tickHaptic: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    val haptics = LocalLumenHaptics.current
    val index = options.indexOfFirst { it.first == selected }.coerceAtLeast(0)
    val pos = animateFloatAsState(index.toFloat(), spring(dampingRatio = 0.8f, stiffness = 500f), label = "segPill")
    BoxWithConstraints(
        modifier
            .height(height)
            .clip(GlassShapes.Capsule)
            .background(scheme.onSurface.copy(alpha = 0.05f))
            .border(0.5.dp, scheme.onSurface.copy(alpha = 0.10f), GlassShapes.Capsule)
            .padding(3.dp),
    ) {
        val segW = maxWidth / options.size
        Box(
            Modifier
                .offset { IntOffset((segW * pos.value).roundToPx(), 0) }
                .width(segW)
                .fillMaxHeight()
                .liquidGlassSurface(GlassShapes.Capsule, tint = scheme.primary, shadow = false),
        )
        Row(Modifier.fillMaxSize()) {
            options.forEach { (value, label) ->
                val active = value == selected
                val (family, fStyle) = fontFor(value)
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(GlassShapes.Capsule)
                        .clickable {
                            if (!active) {
                                if (tickHaptic) haptics.tick() else haptics.tap()
                                onSelect(value)
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label,
                        fontSize = labelSizeFor(value),
                        fontFamily = family,
                        fontStyle = fStyle,
                        maxLines = 1,
                        softWrap = false,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (active) scheme.primary else scheme.onSurfaceVariant.copy(alpha = 0.85f),
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsMiniIcon(
    icon: ImageVector,
    description: String,
    tint: Color,
    onClick: () -> Unit,
) {
    Box(
        Modifier.size(30.dp).clip(CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(15.dp))
    }
}
