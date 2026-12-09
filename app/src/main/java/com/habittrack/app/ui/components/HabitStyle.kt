package com.habittrack.app.ui.components

import androidx.compose.ui.graphics.Color

/** Colors users can pick from; stored as `Habit.colorHex`. */
val HabitColorPalette: List<String> = listOf(
    "#6750A4", "#3F51B5", "#2196F3", "#00ACC1", "#009688", "#43A047",
    "#7CB342", "#FBC02D", "#FB8C00", "#F4511E", "#E53935", "#D81B60",
    "#8E24AA", "#6D4C41", "#546E7A",
)

fun colorFromHex(hex: String): Color =
    runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(Color(0xFF6750A4))
