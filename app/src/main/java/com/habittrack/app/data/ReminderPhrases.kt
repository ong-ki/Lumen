package com.habittrack.app.data

/** Built-in daily reminder phrases, used whenever the user has no custom messages. */
val DEFAULT_REMINDER_PHRASES: List<String> = listOf(
    "Own today.",
    "Small steps count.",
    "Stay steady.",
    "Keep the momentum.",
    "Show up today.",
    "Progress over perfection.",
    "Quiet consistency wins.",
    "One habit at a time.",
    "Trust the rhythm.",
    "Build your streak.",
    "Make today matter.",
    "Focus on now.",
    "Calm and consistent.",
    "Do the small things.",
    "Every day adds up.",
    "Stay the course.",
    "Begin with intention.",
    "Keep moving forward.",
    "Light the way.",
    "Discipline brings freedom.",
    "Breathe and begin.",
    "Honor your routine.",
    "Steady wins the day.",
    "Choose your future.",
    "Momentum starts now.",
    "Keep your promise.",
    "Rise with purpose.",
    "Little by little.",
    "Flow into focus.",
    "Today is yours.",
)

/** Phrase for [epochDay], advanced by [tapOffset] taps; wraps across [phrases]. */
fun reminderPhraseFor(phrases: List<String>, epochDay: Long, tapOffset: Int): String =
    phrases[Math.floorMod(epochDay + tapOffset, phrases.size.toLong()).toInt()]
