package com.habittrack.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.habittrack.app.data.Frequency
import com.habittrack.app.data.Habit
import com.habittrack.app.data.TimeOfDay
import com.habittrack.app.ui.components.AppleEmoji
import com.habittrack.app.ui.components.AppleEmojiCatalog
import com.habittrack.app.ui.components.GlassCircleButton
import com.habittrack.app.ui.components.HabitColorPalette
import com.habittrack.app.ui.components.LocalLumenHaptics
import com.habittrack.app.ui.components.SpringIconButton
import com.habittrack.app.ui.components.StartDateTimeDialog
import com.habittrack.app.ui.components.colorFromHex
import com.habittrack.app.ui.components.formatDateTimeWithSeconds
import com.habittrack.app.ui.components.popOnChange
import com.habittrack.app.ui.components.pressBounce
import com.habittrack.app.ui.components.rememberScrollBackAction
import com.habittrack.app.ui.theme.glassRim
import com.habittrack.app.ui.theme.liquidGlassSurface
import com.habittrack.app.ui.theme.tabular

private const val TOTAL_STEPS = 4
private val WIZARD_GOAL_CHIPS = listOf(3, 7, 14, 30, 90)

/**
 * Full-screen 4-step conversational Q&A wizard for creating a new habit:
 * Step 1: Habit Name
 * Step 2: Icon & Accent Color
 * Step 3: User Goal (Days)
 * Step 4: Start Date & Time (HH:mm:ss)
 */
@Composable
fun NewHabitWizardScreen(
    onDismiss: () -> Unit,
    onSave: (Habit) -> Unit,
) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    var title by rememberSaveable { mutableStateOf("") }
    var iconName by rememberSaveable { mutableStateOf(AppleEmojiCatalog.first().key) }
    var colorHex by rememberSaveable { mutableStateOf(HabitColorPalette.first()) }
    var goalDays by rememberSaveable { mutableStateOf<Int?>(7) }
    var goalInput by rememberSaveable { mutableStateOf("7") }
    var useCustomStart by rememberSaveable { mutableStateOf(false) }
    var customStartMillis by rememberSaveable { mutableLongStateOf(System.currentTimeMillis()) }
    var showStartPicker by rememberSaveable { mutableStateOf(false) }

    val accent = colorFromHex(colorHex)
    val haptics = LocalLumenHaptics.current
    val scheme = MaterialTheme.colorScheme
    val hairline = scheme.outlineVariant

    fun goBack() {
        haptics.tap()
        if (step > 0) step-- else onDismiss()
    }

    fun finish() {
        if (title.isBlank()) return
        haptics.success()
        onSave(
            Habit(
                title = title.trim(),
                colorHex = colorHex,
                iconName = iconName,
                frequency = Frequency.DAILY,
                targetCount = 1,
                goalDays = goalDays,
                timeOfDay = TimeOfDay.ALL_DAY,
                // 0L signals HabitViewModel.saveHabit to anchor cleanly to exact save-time System.currentTimeMillis().
                startedAtMillis = if (useCustomStart) customStartMillis else 0L,
            )
        )
    }

    fun advance() {
        if (step == 0 && title.isBlank()) return
        if (step < TOTAL_STEPS - 1) {
            haptics.tap()
            step++
        } else {
            finish()
        }
    }

    val canAdvance = when (step) {
        0 -> title.isNotBlank()
        else -> true
    }

    val stepScrollState = remember(step) { ScrollState(0) }
    BackHandler(onBack = ::goBack)
    val handleBack = rememberScrollBackAction(stepScrollState, onBackAtTop = ::goBack)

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
            // ── Top Bar: Back ← | 4-Segment Progress Bar + Step Label | Close ✕ ──
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SpringIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = if (step > 0) "Previous step" else "Cancel",
                    onClick = handleBack,
                    tint = scheme.onSurface,
                    pressNudge = (-3).dp,
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        repeat(TOTAL_STEPS) { index ->
                            val filled = index <= step
                            val barColor by animateColorAsState(
                                targetValue = if (filled) accent else scheme.onSurface.copy(alpha = 0.12f),
                                animationSpec = tween(240),
                                label = "seg$index",
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(barColor),
                            )
                        }
                    }
                    Text(
                        text = "Step ${step + 1} of $TOTAL_STEPS",
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        fontSize = 11.5.sp,
                        color = scheme.onSurfaceVariant,
                    )
                }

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

            // ── Step Content with Smooth Horizontal Slide + Fade ─────────────
            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    if (targetState > initialState) {
                        (slideInHorizontally(tween(260)) { it / 3 } + fadeIn(tween(240)))
                            .togetherWith(slideOutHorizontally(tween(220)) { -it / 3 } + fadeOut(tween(180)))
                    } else {
                        (slideInHorizontally(tween(260)) { -it / 3 } + fadeIn(tween(240)))
                            .togetherWith(slideOutHorizontally(tween(220)) { it / 3 } + fadeOut(tween(180)))
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                label = "wizardStep",
            ) { currentStep ->
                when (currentStep) {
                    0 -> StepHabitName(
                        title = title,
                        accent = accent,
                        scrollState = stepScrollState,
                        onTitleChange = { title = it },
                        onNext = ::advance,
                    )
                    1 -> StepAppearance(
                        title = title.trim().ifEmpty { "New Habit" },
                        iconName = iconName,
                        colorHex = colorHex,
                        accent = accent,
                        scrollState = stepScrollState,
                        onIconSelect = { iconName = it },
                        onColorSelect = { colorHex = it },
                    )
                    2 -> StepUserGoal(
                        goalDays = goalDays,
                        goalInput = goalInput,
                        accent = accent,
                        scrollState = stepScrollState,
                        onGoalChange = { days, raw ->
                            goalDays = days
                            goalInput = raw
                        },
                    )
                    else -> StepStartTime(
                        useCustomStart = useCustomStart,
                        customStartMillis = customStartMillis,
                        accent = accent,
                        scrollState = stepScrollState,
                        onSelectNow = {
                            haptics.tap()
                            useCustomStart = false
                        },
                        onSelectCustom = {
                            haptics.tap()
                            if (!useCustomStart) customStartMillis = System.currentTimeMillis()
                            useCustomStart = true
                            showStartPicker = true
                        },
                    )
                }
            }

            // ── Bottom Pinned Primary Pill CTA ───────────────────────────────
            HorizontalDivider(thickness = 0.6.dp, color = hairline)
            val ctaPress = remember { MutableInteractionSource() }
            val ctaLabel = if (step == TOTAL_STEPS - 1) "Start Habit" else "Continue"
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
                        .pressBounce(ctaPress, 0.96f)
                        .alpha(if (canAdvance) 1f else 0.42f)
                        .clip(CircleShape)
                        .background(scheme.primary)
                        .clickable(
                            interactionSource = ctaPress,
                            indication = ripple(color = Color.White),
                            enabled = canAdvance,
                            role = Role.Button,
                            onClickLabel = ctaLabel,
                            onClick = ::advance,
                        ),
                ) {
                    Text(
                        text = ctaLabel,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onPrimary,
                    )
                }
            }
        }

        if (showStartPicker) {
            StartDateTimeDialog(
                initialMillis = customStartMillis,
                accent = accent,
                onDismiss = { showStartPicker = false },
                onConfirm = { newMillis ->
                    customStartMillis = newMillis
                    useCustomStart = true
                    showStartPicker = false
                },
            )
        }
    }
}

@Composable
private fun WizardStepHeader(
    headline: String,
    subtitle: String,
) {
    val scheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = headline,
            fontSize = 25.sp,
            lineHeight = 31.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.25).sp,
            color = scheme.onSurface,
        )
        Text(
            text = subtitle,
            fontSize = 14.5.sp,
            lineHeight = 21.sp,
            color = scheme.onSurfaceVariant,
        )
    }
}

// ── Step 1: Habit Name ───────────────────────────────────────────────────────

@Composable
private fun StepHabitName(
    title: String,
    accent: Color,
    scrollState: ScrollState,
    onTitleChange: (String) -> Unit,
    onNext: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val focusRequester = remember { FocusRequester() }
    var focused by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 24.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(26.dp),
    ) {
        WizardStepHeader(
            headline = "What habit are you starting?",
            subtitle = "Give your commitment a clear, simple name.",
        )

        val shape = RoundedCornerShape(16.dp)
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .clip(shape)
                .background(scheme.surface)
                .border(
                    width = if (focused) 1.4.dp else 0.8.dp,
                    color = if (focused) scheme.primary else scheme.outlineVariant,
                    shape = shape,
                )
                .padding(horizontal = 16.dp),
        ) {
            BasicTextField(
                value = title,
                onValueChange = onTitleChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                    color = scheme.onSurface,
                ),
                cursorBrush = SolidColor(accent),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Next,
                ),
                keyboardActions = KeyboardActions(
                    onNext = { if (title.isNotBlank()) onNext() },
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .onFocusChanged { focused = it.isFocused },
                decorationBox = { inner ->
                    if (title.isEmpty()) {
                        Text(
                            text = "e.g. Morning Run, Read, No Sugar",
                            fontSize = 17.sp,
                            color = scheme.onSurfaceVariant.copy(alpha = 0.50f),
                            maxLines = 1,
                        )
                    }
                    inner()
                },
            )
        }
    }
}

// ── Step 2: Icon & Accent Color ──────────────────────────────────────────────

@Composable
private fun StepAppearance(
    title: String,
    iconName: String,
    colorHex: String,
    accent: Color,
    scrollState: ScrollState,
    onIconSelect: (String) -> Unit,
    onColorSelect: (String) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val haptics = LocalLumenHaptics.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 24.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        WizardStepHeader(
            headline = "How should it look?",
            subtitle = "Pick an emoji and accent color for your progress card.",
        )

        // Live preview card
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlassSurface(RoundedCornerShape(20.dp), tint = accent, shadow = false)
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(46.dp)
                    .popOnChange(iconName + colorHex, glow = accent)
                    .clip(RoundedCornerShape(14.dp))
                    .background(scheme.surface)
                    .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(14.dp)),
            ) {
                AppleEmoji(
                    emojiKey = iconName,
                    size = 28.dp,
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "Elapsed Time · 0s",
                    style = MaterialTheme.typography.labelMedium.tabular(),
                    color = accent,
                )
            }
        }

        // Accent color swatches
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Accent Color", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = scheme.onSurfaceVariant)
            WizardEvenGrid(HabitColorPalette, perRow = 8, gap = 8.dp) { hex ->
                val selected = hex.equals(colorHex, ignoreCase = true)
                val c = colorFromHex(hex)
                val press = remember { MutableInteractionSource() }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .pressBounce(press, 0.84f)
                        .popOnChange(selected, glow = c)
                        .then(if (selected) Modifier.border(2.dp, c, CircleShape) else Modifier)
                        .padding(if (selected) 4.dp else 2.dp)
                        .clip(CircleShape)
                        .background(c)
                        .glassRim(CircleShape)
                        .clickable(press, ripple()) {
                            haptics.tap()
                            onColorSelect(hex)
                        },
                ) {
                    if (selected) {
                        Icon(Icons.Filled.Check, contentDescription = "Selected", tint = Color.White, modifier = Modifier.size(15.dp))
                    }
                }
            }
        }

        // 28 Apple iOS emojis in matte rounded tiles with calm sky-cyan selection border
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Emoji", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = scheme.onSurfaceVariant)
            WizardEvenGrid(AppleEmojiCatalog, perRow = 5, gap = 10.dp) { spec ->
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
                            onIconSelect(spec.key)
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
    }
}

// ── Step 3: User Goal (Days) ─────────────────────────────────────────────────

@Composable
private fun StepUserGoal(
    goalDays: Int?,
    goalInput: String,
    accent: Color,
    scrollState: ScrollState,
    onGoalChange: (Int?, String) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val haptics = LocalLumenHaptics.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 24.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(26.dp),
    ) {
        WizardStepHeader(
            headline = "What is your target goal?",
            subtitle = "Your 270° progress ring will track toward this milestone.",
        )

        // Large centered goal display with - / + steppers & direct numeric input
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlassSurface(RoundedCornerShape(24.dp))
                .padding(horizontal = 20.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassCircleButton(
                    onClick = {
                        haptics.tap()
                        val next = ((goalDays ?: 1) - 1).coerceAtLeast(1)
                        onGoalChange(next, next.toString())
                    },
                    enabled = (goalDays ?: 0) > 1,
                    modifier = Modifier.size(46.dp),
                ) { Icon(Icons.Filled.Remove, contentDescription = "Decrease days", modifier = Modifier.size(20.dp)) }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.widthIn(min = 120.dp),
                ) {
                    BasicTextField(
                        value = goalInput,
                        onValueChange = { raw ->
                            val digits = raw.filter { it.isDigit() }.take(4)
                            val parsed = digits.toIntOrNull()?.takeIf { it > 0 }?.coerceAtMost(3650)
                            onGoalChange(parsed, digits)
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        textStyle = MaterialTheme.typography.displaySmall.tabular().copy(
                            fontSize = 38.sp,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            textAlign = TextAlign.Center,
                        ),
                        cursorBrush = SolidColor(accent),
                        modifier = Modifier.width(120.dp),
                        decorationBox = { inner ->
                            if (goalInput.isEmpty()) {
                                Text(
                                    text = "Auto",
                                    fontSize = 32.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = accent,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            inner()
                        },
                    )
                    Text(
                        text = when (goalDays) {
                            null -> "Progressive milestones"
                            1 -> "Day"
                            else -> "Days"
                        },
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = scheme.onSurfaceVariant,
                    )
                }

                GlassCircleButton(
                    onClick = {
                        haptics.tap()
                        val next = ((goalDays ?: 0) + 1).coerceAtMost(3650)
                        onGoalChange(next, next.toString())
                    },
                    enabled = (goalDays ?: 0) < 3650,
                    modifier = Modifier.size(46.dp),
                ) { Icon(Icons.Filled.Add, contentDescription = "Increase days", modifier = Modifier.size(20.dp)) }
            }
        }

        // Quick-select pill chips: 3d, 7d, 14d, 30d, 90d
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                WIZARD_GOAL_CHIPS.forEach { preset ->
                    val selected = goalDays == preset
                    val press = remember { MutableInteractionSource() }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .pressBounce(press, 0.92f)
                            .clip(CircleShape)
                            .background(if (selected) accent else scheme.onSurface.copy(alpha = 0.05f))
                            .then(
                                if (selected) Modifier.glassRim(CircleShape)
                                else Modifier.border(0.8.dp, scheme.onSurface.copy(alpha = 0.09f), CircleShape)
                            )
                            .clickable(press, ripple()) {
                                haptics.tap()
                                onGoalChange(preset, preset.toString())
                            },
                    ) {
                        Text(
                            text = "${preset}d",
                            style = MaterialTheme.typography.labelLarge.tabular(),
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (selected) Color.White else scheme.onSurface,
                        )
                    }
                }
            }

            // Optional Ongoing (auto milestone) pill
            val isOngoing = goalDays == null
            val ongoingPress = remember { MutableInteractionSource() }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .pressBounce(ongoingPress, 0.96f)
                    .clip(CircleShape)
                    .background(if (isOngoing) accent.copy(alpha = 0.16f) else Color.Transparent)
                    .border(
                        width = if (isOngoing) 1.2.dp else 0.8.dp,
                        color = if (isOngoing) accent else scheme.onSurface.copy(alpha = 0.10f),
                        shape = CircleShape,
                    )
                    .clickable(ongoingPress, ripple()) {
                        haptics.tap()
                        onGoalChange(null, "")
                    },
            ) {
                Text(
                    text = "No fixed end date (auto milestones)",
                    fontSize = 13.5.sp,
                    fontWeight = if (isOngoing) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (isOngoing) accent else scheme.onSurfaceVariant,
                )
            }
        }
    }
}

// ── Step 4: Start Date & Time ────────────────────────────────────────────────

@Composable
private fun StepStartTime(
    useCustomStart: Boolean,
    customStartMillis: Long,
    accent: Color,
    scrollState: ScrollState,
    onSelectNow: () -> Unit,
    onSelectCustom: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 24.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        WizardStepHeader(
            headline = "When did you start?",
            subtitle = "Seconds begin counting immediately from this timestamp.",
        )

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            StartOptionCard(
                icon = Icons.Outlined.Bolt,
                title = "Starting right now",
                subtitle = "Timer starts cleanly at 0s when you tap Start Habit.",
                selected = !useCustomStart,
                accent = accent,
                showChevron = false,
                onClick = onSelectNow,
            )
            StartOptionCard(
                icon = Icons.Outlined.Schedule,
                title = "Custom date & time",
                subtitle = if (useCustomStart) {
                    formatDateTimeWithSeconds(customStartMillis)
                } else {
                    "Pick an exact past date, hour, minute, and second."
                },
                selected = useCustomStart,
                accent = accent,
                showChevron = true,
                onClick = onSelectCustom,
            )
        }
    }
}

@Composable
private fun StartOptionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    accent: Color,
    showChevron: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(18.dp)
    val press = remember { MutableInteractionSource() }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .pressBounce(press, 0.97f)
            .clip(shape)
            .background(
                if (selected) accent.copy(alpha = 0.10f)
                else scheme.surface,
            )
            .border(
                width = if (selected) 1.4.dp else 0.8.dp,
                color = if (selected) accent else scheme.outlineVariant,
                shape = shape,
            )
            .clickable(press, ripple(), onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 16.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (selected) accent else scheme.onSurface.copy(alpha = 0.08f)),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) Color.White else scheme.onSurfaceVariant,
                modifier = Modifier.size(21.dp),
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = scheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.tabular(),
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = if (selected && showChevron) accent else scheme.onSurfaceVariant,
            )
        }
        if (showChevron) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = if (selected) accent else scheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        } else if (selected) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(accent),
            ) {
                Icon(Icons.Filled.Check, contentDescription = "Selected", tint = Color.White, modifier = Modifier.size(14.dp))
            }
        }
    }
}

@Composable
private fun <T> WizardEvenGrid(
    items: List<T>,
    perRow: Int,
    gap: androidx.compose.ui.unit.Dp,
    cell: @Composable (T) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(gap)) {
        items.chunked(perRow).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                row.forEach { item ->
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { cell(item) }
                }
                repeat(perRow - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}
