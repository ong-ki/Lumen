package com.habittrack.app.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DirectionsBike
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.SmokeFree
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

/** Icons users can pick from; the key is what gets stored in `Habit.iconName`. */
val HabitIcons: Map<String, ImageVector> = linkedMapOf(
    "CheckCircle" to Icons.Filled.CheckCircle,
    "LocalDrink" to Icons.Filled.LocalDrink,
    "FitnessCenter" to Icons.Filled.FitnessCenter,
    "DirectionsRun" to Icons.Filled.DirectionsRun,
    "DirectionsBike" to Icons.Filled.DirectionsBike,
    "SelfImprovement" to Icons.Filled.SelfImprovement,
    "MenuBook" to Icons.Filled.MenuBook,
    "Bedtime" to Icons.Filled.Bedtime,
    "WbSunny" to Icons.Filled.WbSunny,
    "Restaurant" to Icons.Filled.Restaurant,
    "LocalCafe" to Icons.Filled.LocalCafe,
    "SmokeFree" to Icons.Filled.SmokeFree,
    "Spa" to Icons.Filled.Spa,
    "Favorite" to Icons.Filled.Favorite,
    "Code" to Icons.Filled.Code,
    "Translate" to Icons.Filled.Translate,
    "MusicNote" to Icons.Filled.MusicNote,
    "Brush" to Icons.Filled.Brush,
    "Savings" to Icons.Filled.Savings,
    "Pets" to Icons.Filled.Pets,
)

fun iconFor(name: String): ImageVector = HabitIcons[name] ?: Icons.Filled.CheckCircle

/** Colors users can pick from; stored as `Habit.colorHex`. */
val HabitColorPalette: List<String> = listOf(
    "#6750A4", "#3F51B5", "#2196F3", "#00ACC1", "#009688", "#43A047",
    "#7CB342", "#FBC02D", "#FB8C00", "#F4511E", "#E53935", "#D81B60",
    "#8E24AA", "#6D4C41", "#546E7A",
)

fun colorFromHex(hex: String): Color =
    runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(Color(0xFF6750A4))
