package com.habittrack.app.ui.components

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habittrack.app.data.computeGoalOrMilestoneProgress
import com.habittrack.app.data.formatCompactElapsed
import com.habittrack.app.data.rollingDay
import com.habittrack.app.ui.theme.GlassShapes
import com.habittrack.app.ui.theme.LocalGlassDark
import com.habittrack.app.ui.theme.liquidGlassSurface
import com.habittrack.app.ui.theme.tabular
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DATE_FMT_SHORT = DateTimeFormatter.ofPattern("MMM d", Locale.getDefault())
private val DATE_FMT_FULL = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault())
private val TIME_FMT_24 = DateTimeFormatter.ofPattern("HH:mm:ss", Locale.US)
private val TIME_FMT_12 = DateTimeFormatter.ofPattern("h:mm:ss a", Locale.US)

/** Formats an epoch millisecond timestamp to second-precision time (e.g. "19:45:08" or "7:45:08 PM"). */
@Composable
fun formatTimeWithSeconds(millis: Long): String {
    val context = LocalContext.current
    val is24h = remember(context) { DateFormat.is24HourFormat(context) }
    return remember(millis, is24h) {
        val zdt = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
        zdt.format(if (is24h) TIME_FMT_24 else TIME_FMT_12)
    }
}

/** Formats an epoch millisecond timestamp to compact Date + second-precision time (e.g. "Dec 9 · 19:45:08"). */
@Composable
fun formatDateTimeWithSeconds(millis: Long): String {
    val context = LocalContext.current
    val is24h = remember(context) { DateFormat.is24HourFormat(context) }
    return remember(millis, is24h) {
        val zdt = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
        val dateStr = zdt.format(DATE_FMT_SHORT)
        val timeStr = zdt.format(if (is24h) TIME_FMT_24 else TIME_FMT_12)
        "$dateStr · $timeStr"
    }
}

/**
 * Isolated second-ticking count-up composable for Habit Detail so only this leaf recomposes
 * every second, never the parent screen or list.
 */
@Composable
fun LiveCycleTimer(
    startedAtMillis: Long,
    goalDays: Int?,
    secondTicker: Flow<Long>,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val now by secondTicker.collectAsStateWithLifecycle(initialValue = System.currentTimeMillis())
    val cycle = rollingDay(startedAtMillis, now)
    val progress = computeGoalOrMilestoneProgress(startedAtMillis, goalDays, now)
    val subtitle = if (progress.isAchieved) {
        "Goal Achieved · ${progress.label}"
    } else {
        "Day ${cycle.currentDayNumber} · ${progress.percentLabel} of ${progress.label}"
    }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(
            text = formatCompactElapsed(startedAtMillis, now),
            style = MaterialTheme.typography.titleMedium.tabular(),
            fontWeight = FontWeight.SemiBold,
            color = accent,
            maxLines = 1,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall.tabular(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

/**
 * Isolated leaf composable for the prominent live count-up elapsed time on Today habit cards
 * (e.g. "4d 19h 12m 3s"). Uses tabular numerals so ticking seconds never jitter horizontally.
 */
@Composable
fun LiveElapsedTimeText(
    startedAtMillis: Long,
    secondTicker: Flow<Long>,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val now by secondTicker.collectAsStateWithLifecycle(initialValue = System.currentTimeMillis())
    Text(
        text = formatCompactElapsed(startedAtMillis, now),
        style = MaterialTheme.typography.titleMedium.tabular(),
        fontSize = 18.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold,
        color = color,
        maxLines = 1,
        modifier = modifier,
    )
}

/**
 * Isolated leaf composable drawing a sleek 270° open horseshoe circular progress arc gauge
 * (`98.dp` ring diameter, `8.dp` round stroke) driven strictly by the user's Goal
 * (`goalDays * 86_400_000L`), falling back to automatic progressive milestones when Ongoing.
 * The uppercase milestone label sits cleanly below the arc's bottom stroke tips with ~5.dp
 * vertical clearance so the rounded stroke ends never crowd the text.
 */
@Composable
fun LiveMilestoneArcGauge(
    startedAtMillis: Long,
    goalDays: Int?,
    secondTicker: Flow<Long>,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val now by secondTicker.collectAsStateWithLifecycle(initialValue = System.currentTimeMillis())
    val milestone = computeGoalOrMilestoneProgress(startedAtMillis, goalDays, now)
    val dark = LocalGlassDark.current
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val gaugeAccent = if (milestone.isAchieved) lerp(AllDoneGreen, accent, 0.30f) else accent
    val trackColor = onSurface.copy(alpha = if (dark) 0.13f else 0.09f)
    val highlightAccent = remember(gaugeAccent, dark) {
        lerp(gaugeAccent, Color.White, if (dark) 0.28f else 0.16f)
    }

    Box(
        modifier = modifier.size(width = 98.dp, height = 104.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        // 98.dp circular 270° arc + centered percentage
        Box(
            modifier = Modifier.size(98.dp),
            contentAlignment = Alignment.Center,
        ) {
            Spacer(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val strokePx = 8.dp.toPx()
                        val halfStroke = strokePx / 2f
                        val arcSize = Size(size.width - strokePx, size.height - strokePx)
                        val topLeft = Offset(halfStroke, halfStroke)
                        val trackStroke = Stroke(width = strokePx, cap = StrokeCap.Round)
                        val glowStroke = Stroke(width = strokePx + 3.dp.toPx(), cap = StrokeCap.Round)
                        val progressBrush = Brush.linearGradient(
                            colors = listOf(gaugeAccent, highlightAccent),
                            start = Offset(0f, size.height),
                            end = Offset(size.width, 0f),
                        )
                        val glowColor = gaugeAccent.copy(alpha = if (dark) 0.24f else 0.14f)

                        onDrawBehind {
                            // 270° open horseshoe background track (opening centered at bottom)
                            drawArc(
                                color = trackColor,
                                startAngle = 135f,
                                sweepAngle = 270f,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = trackStroke,
                            )
                            val sweep = (270f * milestone.fraction).coerceIn(0f, 270f)
                            if (sweep > 0.4f) {
                                // Subtle Liquid Glass ambient glow behind active arc
                                drawArc(
                                    color = glowColor,
                                    startAngle = 135f,
                                    sweepAngle = sweep,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = glowStroke,
                                )
                                // Vivid accent progress sweep
                                drawArc(
                                    brush = progressBrush,
                                    startAngle = 135f,
                                    sweepAngle = sweep,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = trackStroke,
                                )
                            }
                        }
                    },
            )

            // Centered bold percentage (18.5.sp bold + 12.sp '%', tabular numerals)
            Text(
                text = buildAnnotatedString {
                    withStyle(
                        SpanStyle(
                            fontSize = 18.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = gaugeAccent,
                        )
                    ) {
                        append(milestone.percentNumber)
                    }
                    withStyle(
                        SpanStyle(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = gaugeAccent.copy(alpha = 0.85f),
                        )
                    ) {
                        append("%")
                    }
                },
                style = MaterialTheme.typography.titleMedium.tabular(),
                maxLines = 1,
            )
        }

        // Uppercase goal / milestone label seated cleanly below the bottom stroke tips (~5.dp clearance)
        Text(
            text = milestone.label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.5.sp,
            lineHeight = 12.sp,
            letterSpacing = 0.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = onSurfaceVariant.copy(alpha = if (dark) 0.80f else 0.74f),
            maxLines = 1,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

private fun formatTwoDigits(value: Int): String = String.format(Locale.US, "%02d", value)

private fun twoDigitField(value: Int): TextFieldValue {
    val text = formatTwoDigits(value)
    return TextFieldValue(text = text, selection = TextRange(text.length))
}

/** Parses and clamps a numeric time-unit buffer safely to `0..maxValue`, falling back when blank. */
internal fun parseTimeUnitInput(text: String, fallback: Int, maxValue: Int): Int {
    val digits = text.filter { it.isDigit() }
    val parsed = digits.toIntOrNull() ?: return fallback.coerceIn(0, maxValue)
    return parsed.coerceIn(0, maxValue)
}

/**
 * Extracts up to 2 numeric digits from an incoming edit; when typing into an already full 2-digit
 * box without selection, cleanly starts a fresh entry with the newly typed digit.
 */
internal fun extractTimeDigits(previousText: String, incomingText: String): String {
    val digits = incomingText.filter { it.isDigit() }
    if (digits.length <= 2) return digits
    if (previousText.length == 2 && digits.length == 3) {
        if (digits.startsWith(previousText)) return digits.last().toString()
        if (digits.endsWith(previousText)) return digits.first().toString()
    }
    return digits.take(2)
}

/**
 * Compact matte dialog for picking an exact start Date + Time down to the second (HH:mm:ss),
 * supporting both direct numeric keyboard input (with smart clamping & auto-advance) and
 * tactile `^` / `v` steppers + `Now` quick-fill.
 */
@Composable
fun StartDateTimeDialog(
    initialMillis: Long,
    accent: Color,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit,
) {
    val zone = remember { ZoneId.systemDefault() }
    val initialZdt = remember(initialMillis) { Instant.ofEpochMilli(initialMillis).atZone(zone) }

    var date by remember(initialMillis) { mutableStateOf(initialZdt.toLocalDate()) }
    var hour by remember(initialMillis) { mutableIntStateOf(initialZdt.hour) }
    var minute by remember(initialMillis) { mutableIntStateOf(initialZdt.minute) }
    var second by remember(initialMillis) { mutableIntStateOf(initialZdt.second) }

    var hourField by remember(initialMillis) { mutableStateOf(twoDigitField(initialZdt.hour)) }
    var minuteField by remember(initialMillis) { mutableStateOf(twoDigitField(initialZdt.minute)) }
    var secondField by remember(initialMillis) { mutableStateOf(twoDigitField(initialZdt.second)) }

    val hourFocus = remember { FocusRequester() }
    val minuteFocus = remember { FocusRequester() }
    val secondFocus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    val haptics = LocalLumenHaptics.current
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val hairline = onSurface.copy(alpha = 0.08f)

    fun setHourSynced(next: Int) {
        val clamped = next.coerceIn(0, 23)
        hour = clamped
        hourField = twoDigitField(clamped)
    }

    fun setMinuteSynced(next: Int) {
        val clamped = next.coerceIn(0, 59)
        minute = clamped
        minuteField = twoDigitField(clamped)
    }

    fun setSecondSynced(next: Int) {
        val clamped = next.coerceIn(0, 59)
        second = clamped
        secondField = twoDigitField(clamped)
    }

    LumenDialog(
        title = "Start Date & Time",
        onDismiss = onDismiss,
        modifier = Modifier.imePadding(),
        headerTrailing = {
            val nowPress = remember { MutableInteractionSource() }
            Text(
                "Now",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = accent,
                modifier = Modifier
                    .pressBounce(nowPress, 0.92f)
                    .liquidGlassSurface(GlassShapes.Capsule, tint = accent, shadow = false)
                    .clickable(nowPress, null) {
                        haptics.tap()
                        focusManager.clearFocus()
                        val nowZdt = LocalDateTime.now()
                        date = nowZdt.toLocalDate()
                        setHourSynced(nowZdt.hour)
                        setMinuteSynced(nowZdt.minute)
                        setSecondSynced(nowZdt.second)
                    }
                    .padding(horizontal = 12.dp, vertical = 5.dp),
            )
        },
        dismissLabel = "Cancel",
        confirmLabel = "Apply",
        confirmColor = accent,
        onConfirm = {
            focusManager.clearFocus()
            haptics.success()
            val finalHour = parseTimeUnitInput(hourField.text, hour, 23)
            val finalMinute = parseTimeUnitInput(minuteField.text, minute, 59)
            val finalSecond = parseTimeUnitInput(secondField.text, second, 59)
            val millis = LocalDateTime.of(date, LocalTime.of(finalHour, finalMinute, finalSecond))
                .atZone(zone)
                .toInstant()
                .toEpochMilli()
            onConfirm(millis)
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            // Date row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassCircleButton(
                    onClick = { haptics.tap(); date = date.minusDays(1) },
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous day", modifier = Modifier.size(20.dp))
                }
                Text(
                    text = date.format(DATE_FMT_FULL),
                    style = MaterialTheme.typography.titleMedium.tabular(),
                    fontWeight = FontWeight.Medium,
                    color = onSurface,
                )
                val canAdvance = date < LocalDate.now()
                GlassCircleButton(
                    onClick = { haptics.tap(); date = date.plusDays(1) },
                    enabled = canAdvance,
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next day", modifier = Modifier.size(20.dp))
                }
            }

            HorizontalDivider(thickness = 0.6.dp, color = hairline)

            // HH : MM : SS direct numeric inputs + steppers
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TimeUnitStepper(
                    label = "HR",
                    fieldValue = hourField,
                    maxValue = 23,
                    accent = accent,
                    imeAction = ImeAction.Next,
                    focusRequester = hourFocus,
                    onFieldChange = { hourField = it },
                    onValueCommit = { hour = it },
                    onSelectAll = { hourField = hourField.copy(selection = TextRange(0, hourField.text.length)) },
                    onCommitFormatted = { setHourSynced(parseTimeUnitInput(hourField.text, hour, 23)) },
                    onIncrement = {
                        haptics.tap()
                        setHourSynced((hour + 1) % 24)
                    },
                    onDecrement = {
                        haptics.tap()
                        setHourSynced((hour + 23) % 24)
                    },
                    onAdvance = { minuteFocus.requestFocus() },
                )
                Text(
                    ":",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = onSurfaceVariant,
                    modifier = Modifier.padding(top = 14.dp),
                )
                TimeUnitStepper(
                    label = "MIN",
                    fieldValue = minuteField,
                    maxValue = 59,
                    accent = accent,
                    imeAction = ImeAction.Next,
                    focusRequester = minuteFocus,
                    onFieldChange = { minuteField = it },
                    onValueCommit = { minute = it },
                    onSelectAll = { minuteField = minuteField.copy(selection = TextRange(0, minuteField.text.length)) },
                    onCommitFormatted = { setMinuteSynced(parseTimeUnitInput(minuteField.text, minute, 59)) },
                    onIncrement = {
                        haptics.tap()
                        setMinuteSynced((minute + 1) % 60)
                    },
                    onDecrement = {
                        haptics.tap()
                        setMinuteSynced((minute + 59) % 60)
                    },
                    onAdvance = { secondFocus.requestFocus() },
                )
                Text(
                    ":",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = onSurfaceVariant,
                    modifier = Modifier.padding(top = 14.dp),
                )
                TimeUnitStepper(
                    label = "SEC",
                    fieldValue = secondField,
                    maxValue = 59,
                    accent = accent,
                    imeAction = ImeAction.Done,
                    focusRequester = secondFocus,
                    onFieldChange = { secondField = it },
                    onValueCommit = { second = it },
                    onSelectAll = { secondField = secondField.copy(selection = TextRange(0, secondField.text.length)) },
                    onCommitFormatted = { setSecondSynced(parseTimeUnitInput(secondField.text, second, 59)) },
                    onIncrement = {
                        haptics.tap()
                        setSecondSynced((second + 1) % 60)
                    },
                    onDecrement = {
                        haptics.tap()
                        setSecondSynced((second + 59) % 60)
                    },
                    onAdvance = { focusManager.clearFocus() },
                )
            }
        }
    }
}

@Composable
private fun TimeUnitStepper(
    label: String,
    fieldValue: TextFieldValue,
    maxValue: Int,
    accent: Color,
    imeAction: ImeAction,
    focusRequester: FocusRequester,
    onFieldChange: (TextFieldValue) -> Unit,
    onValueCommit: (Int) -> Unit,
    onSelectAll: () -> Unit,
    onCommitFormatted: () -> Unit,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onAdvance: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val dark = LocalGlassDark.current
    var isFocused by remember { mutableStateOf(false) }
    var wasFocused by remember { mutableStateOf(false) }
    val boxShape = RoundedCornerShape(12.dp)
    val boxFill = if (dark) Color(0xFF12161A) else scheme.surfaceVariant
    val boxBorder = if (isFocused) accent else scheme.outlineVariant
    val borderWidth = if (isFocused) 1.5.dp else 0.8.dp

    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            color = scheme.onSurfaceVariant,
        )
        GlassCircleButton(onClick = onIncrement, modifier = Modifier.size(34.dp)) {
            Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Increase $label", modifier = Modifier.size(18.dp))
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(width = 60.dp, height = 48.dp)
                .clip(boxShape)
                .background(boxFill)
                .border(borderWidth, boxBorder, boxShape),
        ) {
            BasicTextField(
                value = fieldValue,
                onValueChange = { incoming ->
                    // Selection-only updates (e.g. tapping the box) don't modify digits or advance focus.
                    if (incoming.text == fieldValue.text) {
                        onFieldChange(incoming)
                        return@BasicTextField
                    }
                    val previousDigits = fieldValue.text.filter { it.isDigit() }
                    val digits = extractTimeDigits(previousDigits, incoming.text)
                    if (digits == previousDigits && incoming.text.length > fieldValue.text.length) {
                        // Rejected non-digit keystroke.
                        return@BasicTextField
                    }
                    when {
                        digits.isEmpty() -> {
                            onFieldChange(TextFieldValue("", TextRange(0)))
                        }
                        digits.length == 1 -> {
                            val clamped = digits.toInt().coerceIn(0, maxValue)
                            onValueCommit(clamped)
                            onFieldChange(TextFieldValue(digits, TextRange(1)))
                        }
                        else -> {
                            val clamped = digits.toInt().coerceIn(0, maxValue)
                            val formatted = formatTwoDigits(clamped)
                            onValueCommit(clamped)
                            onFieldChange(TextFieldValue(formatted, TextRange(formatted.length)))
                            onAdvance()
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = imeAction,
                ),
                keyboardActions = KeyboardActions(
                    onNext = {
                        onCommitFormatted()
                        onAdvance()
                    },
                    onDone = {
                        onCommitFormatted()
                        onAdvance()
                    },
                ),
                textStyle = MaterialTheme.typography.headlineSmall.tabular().copy(
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    textAlign = TextAlign.Center,
                ),
                cursorBrush = SolidColor(accent),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .onFocusChanged { focusState ->
                        isFocused = focusState.isFocused
                        if (focusState.isFocused) {
                            wasFocused = true
                            onSelectAll()
                        } else if (wasFocused) {
                            wasFocused = false
                            onCommitFormatted()
                        }
                    },
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        if (fieldValue.text.isEmpty()) {
                            Text(
                                text = "00",
                                style = MaterialTheme.typography.headlineSmall.tabular().copy(
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = scheme.onSurfaceVariant.copy(alpha = 0.35f),
                                    textAlign = TextAlign.Center,
                                ),
                            )
                        }
                        inner()
                    }
                },
            )
        }
        GlassCircleButton(onClick = onDecrement, modifier = Modifier.size(34.dp)) {
            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Decrease $label", modifier = Modifier.size(18.dp))
        }
    }
}
