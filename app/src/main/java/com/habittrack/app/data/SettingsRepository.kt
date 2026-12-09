package com.habittrack.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode { SYSTEM, LIGHT, DARK }

enum class HapticStyle(val label: String) { OFF("Off"), WHISPER("Whisper"), CRISP("Crisp"), PULSE("Pulse"), STRONG("Strong") }

enum class GraphStyle(val label: String) {
    WAVE_MESH("Wave Mesh"),
    SILK_HELIX("Silk Helix"),
    CONTOUR_RINGS("Contour Rings"),
    AURORA_FIELD("Aurora Field"),
}

/** Typeface for the Daily Reminder phrase (mapped to fonts in the UI layer). */
enum class ReminderFontStyle(val label: String) {
    EDITORIAL_SERIF_ITALIC("Italic"),
    CLEAN_SANS("Clean"),
    CLASSIC_SERIF("Serif"),
    MODERN_MONO("Mono"),
    SOFT_ROUNDED("Soft"),
}

/** Size tier for the Daily Reminder phrase (Today top bar and the settings preview). */
enum class ReminderTextSize(val label: String, val sizeSp: Int) {
    SMALL("Small", 13),
    MEDIUM("Medium", 16),
    LARGE("Large", 19),
}

/** Small app-wide preferences store, backed by SharedPreferences. */
class SettingsRepository(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    private val _themeMode = MutableStateFlow(
        runCatching { ThemeMode.valueOf(prefs.getString(KEY_THEME, null)!!) }.getOrDefault(ThemeMode.SYSTEM)
    )
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _waveSpeed = MutableStateFlow(
        prefs.getFloat(KEY_WAVE_SPEED, 1.0f).coerceIn(0.25f, 2.5f)
    )
    val waveSpeed: StateFlow<Float> = _waveSpeed.asStateFlow()

    private val _graphStyle = MutableStateFlow(
        runCatching {
            // Styles that were replaced map onto their successors.
            when (val stored = prefs.getString(KEY_GRAPH_STYLE, null)!!) {
                "GLASS_TUBES", "DAILY_BARS", "SLIM_COLUMNS", "PILLARS_3D" -> GraphStyle.SILK_HELIX
                "TREND_LINE" -> GraphStyle.CONTOUR_RINGS
                "LAYERED_AREA", "ACTIVITY_HEATMAP" -> GraphStyle.AURORA_FIELD
                else -> GraphStyle.valueOf(stored)
            }
        }.getOrDefault(GraphStyle.WAVE_MESH)
    )
    val graphStyle: StateFlow<GraphStyle> = _graphStyle.asStateFlow()

    private val _notificationsEnabled = MutableStateFlow(prefs.getBoolean(KEY_NOTIFICATIONS, true))
    /** Master switch: pauses every habit reminder without touching per-habit settings. */
    val notificationsEnabled: StateFlow<Boolean> = _notificationsEnabled.asStateFlow()

    fun setNotificationsEnabled(on: Boolean) {
        prefs.edit().putBoolean(KEY_NOTIFICATIONS, on).apply()
        _notificationsEnabled.value = on
    }

    private val _progressNotificationsEnabled = MutableStateFlow(
        prefs.getBoolean(KEY_PROGRESS_NOTIFS, prefs.getBoolean(KEY_NOTIFICATIONS, true))
    )
    /** Progress & milestone achievement notifications. */
    val progressNotificationsEnabled: StateFlow<Boolean> = _progressNotificationsEnabled.asStateFlow()

    fun setProgressNotificationsEnabled(on: Boolean) {
        prefs.edit().putBoolean(KEY_PROGRESS_NOTIFS, on).apply()
        _progressNotificationsEnabled.value = on
    }

    private val _dailyMotivationEnabled = MutableStateFlow(prefs.getBoolean(KEY_DAILY_MOTIVATION, false))
    /** Daily quote-of-the-day motivation notification. */
    val dailyMotivationEnabled: StateFlow<Boolean> = _dailyMotivationEnabled.asStateFlow()

    fun setDailyMotivationEnabled(on: Boolean) {
        prefs.edit().putBoolean(KEY_DAILY_MOTIVATION, on).apply()
        _dailyMotivationEnabled.value = on
    }

    private val _dailyMotivationHour = MutableStateFlow(prefs.getInt(KEY_DAILY_MOTIVATION_HOUR, 9).coerceIn(0, 23))
    val dailyMotivationHour: StateFlow<Int> = _dailyMotivationHour.asStateFlow()

    private val _dailyMotivationMinute = MutableStateFlow(prefs.getInt(KEY_DAILY_MOTIVATION_MINUTE, 0).coerceIn(0, 59))
    val dailyMotivationMinute: StateFlow<Int> = _dailyMotivationMinute.asStateFlow()

    fun setDailyMotivationTime(hour: Int, minute: Int) {
        val h = hour.coerceIn(0, 23)
        val m = minute.coerceIn(0, 59)
        prefs.edit()
            .putInt(KEY_DAILY_MOTIVATION_HOUR, h)
            .putInt(KEY_DAILY_MOTIVATION_MINUTE, m)
            .apply()
        _dailyMotivationHour.value = h
        _dailyMotivationMinute.value = m
    }

    private val _motivationTopic = MutableStateFlow(
        runCatching { MotivationTopic.valueOf(prefs.getString(KEY_MOTIVATION_TOPIC, null)!!) }
            .getOrDefault(MotivationTopic.ALL)
    )
    /** Topic filter for Daily Motivation notifications (default: All Topics 120+). */
    val motivationTopic: StateFlow<MotivationTopic> = _motivationTopic.asStateFlow()

    fun setMotivationTopic(topic: MotivationTopic) {
        prefs.edit().putString(KEY_MOTIVATION_TOPIC, topic.name).apply()
        _motivationTopic.value = topic
    }

    /**
     * Draws the next non-repeating Daily Motivation quote from the active topic + user custom
     * reminder messages and persists the shuffled deck state in SharedPreferences.
     */
    fun drawNextDailyMotivationQuote(): MotivationQuote {
        val pool = MotivationQuotes.mergedPool(_motivationTopic.value, _customReminderMessages.value)
        val savedOrder = runCatching {
            val arr = org.json.JSONArray(prefs.getString(KEY_QUOTE_DECK_ORDER, "[]"))
            List(arr.length()) { arr.getString(it) }
        }.getOrDefault(emptyList())
        val savedCursor = prefs.getInt(KEY_QUOTE_DECK_CURSOR, 0)
        val lastShown = prefs.getString(KEY_QUOTE_LAST_ID, null)

        val (quote, nextState) = MotivationQuotes.drawNextQuote(
            pool = pool,
            state = QuoteDeckState(savedOrder, savedCursor, lastShown),
        )
        prefs.edit()
            .putString(KEY_QUOTE_DECK_ORDER, org.json.JSONArray(nextState.order).toString())
            .putInt(KEY_QUOTE_DECK_CURSOR, nextState.cursor)
            .putString(KEY_QUOTE_LAST_ID, nextState.lastShownId)
            .apply()
        return quote
    }

    // Read synchronously at startup, so routing is decided before the splash leaves.
    private val _onboardingDone = MutableStateFlow(prefs.getBoolean(
        KEY_ONBOARDING,
        // Existing installs (any saved preference) skip the walkthrough after updating.
        prefs.contains(KEY_THEME) || prefs.contains(KEY_WAVE_SPEED) || prefs.contains(KEY_GRAPH_STYLE),
    ))
    val hasCompletedOnboarding: StateFlow<Boolean> = _onboardingDone.asStateFlow()

    fun setOnboardingDone(done: Boolean) {
        prefs.edit().putBoolean(KEY_ONBOARDING, done).apply()
        _onboardingDone.value = done
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME, mode.name).apply()
        _themeMode.value = mode
    }

    fun setWaveSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.25f, 2.5f)
        prefs.edit().putFloat(KEY_WAVE_SPEED, clamped).apply()
        _waveSpeed.value = clamped
    }

    fun setGraphStyle(style: GraphStyle) {
        prefs.edit().putString(KEY_GRAPH_STYLE, style.name).apply()
        _graphStyle.value = style
    }

    private val _customReminderMessages = MutableStateFlow(
        runCatching {
            val arr = org.json.JSONArray(prefs.getString(KEY_REMINDER_MESSAGES, "[]"))
            List(arr.length()) { arr.getString(it) }
        }.getOrDefault(emptyList())
    )
    /** User's own daily reminder lines; empty = built-in motivational phrases. */
    val customReminderMessages: StateFlow<List<String>> = _customReminderMessages.asStateFlow()

    fun setCustomReminderMessages(messages: List<String>) {
        val clean = messages.map { it.trim() }.filter { it.isNotEmpty() }
        prefs.edit().putString(KEY_REMINDER_MESSAGES, org.json.JSONArray(clean).toString()).apply()
        _customReminderMessages.value = clean
    }

    private val _reminderTextColorHex = MutableStateFlow(
        if (prefs.contains(KEY_REMINDER_COLOR)) prefs.getLong(KEY_REMINDER_COLOR, 0L) else null
    )
    /** ARGB color for the reminder phrase; null = adaptive theme color. */
    val reminderTextColorHex: StateFlow<Long?> = _reminderTextColorHex.asStateFlow()

    fun setReminderTextColorHex(argb: Long?) {
        prefs.edit().apply { if (argb == null) remove(KEY_REMINDER_COLOR) else putLong(KEY_REMINDER_COLOR, argb) }.apply()
        _reminderTextColorHex.value = argb
    }

    private val _reminderFontStyle = MutableStateFlow(
        runCatching { ReminderFontStyle.valueOf(prefs.getString(KEY_REMINDER_FONT, null)!!) }
            .getOrDefault(ReminderFontStyle.EDITORIAL_SERIF_ITALIC)
    )
    val reminderFontStyle: StateFlow<ReminderFontStyle> = _reminderFontStyle.asStateFlow()

    fun setReminderFontStyle(style: ReminderFontStyle) {
        prefs.edit().putString(KEY_REMINDER_FONT, style.name).apply()
        _reminderFontStyle.value = style
    }

    private val _reminderTextSize = MutableStateFlow(
        runCatching { ReminderTextSize.valueOf(prefs.getString(KEY_REMINDER_SIZE, null)!!) }
            .getOrDefault(ReminderTextSize.MEDIUM)
    )
    val reminderTextSize: StateFlow<ReminderTextSize> = _reminderTextSize.asStateFlow()

    fun setReminderTextSize(size: ReminderTextSize) {
        prefs.edit().putString(KEY_REMINDER_SIZE, size.name).apply()
        _reminderTextSize.value = size
    }

    private val _hapticStyle = MutableStateFlow(
        runCatching { HapticStyle.valueOf(prefs.getString(KEY_HAPTIC, null)!!) }.getOrDefault(HapticStyle.CRISP)
    )
    val hapticStyle: StateFlow<HapticStyle> = _hapticStyle.asStateFlow()

    fun setHapticStyle(style: HapticStyle) {
        prefs.edit().putString(KEY_HAPTIC, style.name).apply()
        _hapticStyle.value = style
    }

    private companion object {
        const val KEY_HAPTIC = "haptic_style"
        const val KEY_REMINDER_MESSAGES = "reminder_messages"
        const val KEY_REMINDER_COLOR = "reminder_text_color"
        const val KEY_REMINDER_FONT = "reminder_font_style"
        const val KEY_REMINDER_SIZE = "reminder_text_size"
        const val KEY_THEME = "theme_mode"
        const val KEY_ONBOARDING = "has_completed_onboarding"
        const val KEY_NOTIFICATIONS = "notifications_enabled"
        const val KEY_PROGRESS_NOTIFS = "progress_notifications_enabled"
        const val KEY_DAILY_MOTIVATION = "daily_motivation_enabled"
        const val KEY_DAILY_MOTIVATION_HOUR = "daily_motivation_hour"
        const val KEY_DAILY_MOTIVATION_MINUTE = "daily_motivation_minute"
        const val KEY_MOTIVATION_TOPIC = "daily_motivation_topic"
        const val KEY_QUOTE_DECK_ORDER = "daily_motivation_deck_order"
        const val KEY_QUOTE_DECK_CURSOR = "daily_motivation_deck_cursor"
        const val KEY_QUOTE_LAST_ID = "daily_motivation_last_id"
        const val KEY_WAVE_SPEED = "wave_speed"
        const val KEY_GRAPH_STYLE = "graph_style"
    }
}
