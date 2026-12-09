package com.habittrack.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habittrack.app.R
import java.util.Locale

@Immutable
data class AppleEmojiSpec(
    val key: String,
    @DrawableRes val drawableRes: Int,
    val unicode: String,
    val label: String,
)

/**
 * Curated library of 28 authentic Apple iOS emojis bundled as crisp 96×96 WebP drawables
 * (`res/drawable-nodpi/ios_emoji_*.webp`, ~127 KB total).
 */
val AppleEmojiCatalog: List<AppleEmojiSpec> = listOf(
    AppleEmojiSpec("fire", R.drawable.ios_emoji_fire, "🔥", "Fire"),
    AppleEmojiSpec("lotus_meditation", R.drawable.ios_emoji_lotus_meditation, "🧘", "Meditation"),
    AppleEmojiSpec("muscle", R.drawable.ios_emoji_muscle, "💪", "Strength"),
    AppleEmojiSpec("droplet", R.drawable.ios_emoji_droplet, "💧", "Hydration"),
    AppleEmojiSpec("runner", R.drawable.ios_emoji_runner, "🏃", "Running"),
    AppleEmojiSpec("books", R.drawable.ios_emoji_books, "📚", "Reading"),
    AppleEmojiSpec("sleeping", R.drawable.ios_emoji_sleeping, "😴", "Sleep"),
    AppleEmojiSpec("bullseye", R.drawable.ios_emoji_bullseye, "🎯", "Goal"),
    AppleEmojiSpec("brain", R.drawable.ios_emoji_brain, "🧠", "Mind"),
    AppleEmojiSpec("zap", R.drawable.ios_emoji_zap, "⚡", "Energy"),
    AppleEmojiSpec("seedling", R.drawable.ios_emoji_seedling, "🌱", "Growth"),
    AppleEmojiSpec("sun", R.drawable.ios_emoji_sun, "☀️", "Morning"),
    AppleEmojiSpec("gem", R.drawable.ios_emoji_gem, "💎", "Discipline"),
    AppleEmojiSpec("shield", R.drawable.ios_emoji_shield, "🛡️", "Self-Mastery"),
    AppleEmojiSpec("dove", R.drawable.ios_emoji_dove, "🕊️", "Peace"),
    AppleEmojiSpec("trophy", R.drawable.ios_emoji_trophy, "🏆", "Victory"),
    AppleEmojiSpec("heart", R.drawable.ios_emoji_heart, "❤️", "Health"),
    AppleEmojiSpec("salad", R.drawable.ios_emoji_salad, "🥗", "Nutrition"),
    AppleEmojiSpec("no_smoking", R.drawable.ios_emoji_no_smoking, "🚭", "Quit Smoking"),
    AppleEmojiSpec("no_mobile", R.drawable.ios_emoji_no_mobile, "📵", "Digital Detox"),
    AppleEmojiSpec("cyclist", R.drawable.ios_emoji_cyclist, "🚴", "Cycling"),
    AppleEmojiSpec("writing", R.drawable.ios_emoji_writing, "✍️", "Journaling"),
    AppleEmojiSpec("broom", R.drawable.ios_emoji_broom, "🧹", "Clean Space"),
    AppleEmojiSpec("money_bag", R.drawable.ios_emoji_money_bag, "💰", "Savings"),
    AppleEmojiSpec("alarm_clock", R.drawable.ios_emoji_alarm_clock, "⏰", "Wake Early"),
    AppleEmojiSpec("ocean_wave", R.drawable.ios_emoji_ocean_wave, "🌊", "Flow"),
    AppleEmojiSpec("lion", R.drawable.ios_emoji_lion, "🦁", "Courage"),
    AppleEmojiSpec("sparkles", R.drawable.ios_emoji_sparkles, "✨", "Clarity"),
)

private val AppleEmojiByKey: Map<String, AppleEmojiSpec> = AppleEmojiCatalog.associateBy { it.key }

/**
 * Backward-compatible mapping from all legacy vector icon keys (Material / custom keys)
 * to matching Apple iOS emoji keys so every existing saved habit upgrades seamlessly.
 */
private val LegacyIconToEmojiKey: Map<String, String> = mapOf(
    "checkcircle" to "bullseye",
    "check" to "bullseye",
    "target" to "bullseye",
    "goal" to "bullseye",
    "localdrink" to "droplet",
    "water" to "droplet",
    "drink" to "droplet",
    "fitnesscenter" to "muscle",
    "gym" to "muscle",
    "workout" to "muscle",
    "dumbbell" to "muscle",
    "directionsrun" to "runner",
    "run" to "runner",
    "running" to "runner",
    "directionsbike" to "cyclist",
    "bicycle" to "cyclist",
    "bike" to "cyclist",
    "cycling" to "cyclist",
    "selfimprovement" to "lotus_meditation",
    "meditate" to "lotus_meditation",
    "meditation" to "lotus_meditation",
    "yoga" to "lotus_meditation",
    "menubook" to "books",
    "book" to "books",
    "read" to "books",
    "reading" to "books",
    "study" to "books",
    "bedtime" to "sleeping",
    "sleep" to "sleeping",
    "bed" to "sleeping",
    "wbsunny" to "sun",
    "sunny" to "sun",
    "morning" to "sun",
    "restaurant" to "salad",
    "utensils" to "salad",
    "food" to "salad",
    "eat" to "salad",
    "localcafe" to "zap",
    "coffee" to "zap",
    "cafe" to "zap",
    "smokefree" to "no_smoking",
    "nosmoking" to "no_smoking",
    "spa" to "dove",
    "calm" to "dove",
    "zen" to "dove",
    "favorite" to "heart",
    "love" to "heart",
    "health" to "heart",
    "code" to "brain",
    "coding" to "brain",
    "focus" to "brain",
    "translate" to "writing",
    "language" to "writing",
    "journal" to "writing",
    "write" to "writing",
    "musicnote" to "sparkles",
    "music" to "sparkles",
    "brush" to "broom",
    "clean" to "broom",
    "savings" to "money_bag",
    "piggy" to "money_bag",
    "money" to "money_bag",
    "pets" to "lion",
    "paw" to "lion",
    "pet" to "lion",
    "flame" to "fire",
    "streak" to "fire",
)

/** Resolves any stored `Habit.iconName` (new Apple emoji key or legacy vector key) to a valid catalog key. */
fun resolveAppleEmojiKey(rawKey: String): String {
    val trimmed = rawKey.trim()
    if (trimmed in AppleEmojiByKey) return trimmed
    val normalized = trimmed.lowercase(Locale.US)
    if (normalized in AppleEmojiByKey) return normalized
    return LegacyIconToEmojiKey[normalized] ?: AppleEmojiCatalog.first().key
}

/** Returns the [AppleEmojiSpec] for any current or legacy habit icon key. */
fun appleEmojiSpecFor(emojiKey: String): AppleEmojiSpec =
    AppleEmojiByKey[resolveAppleEmojiKey(emojiKey)] ?: AppleEmojiCatalog.first()

/** Returns the Unicode emoji string (e.g. "🔥") for notifications and plain-text surfaces. */
fun appleEmojiUnicodeFor(emojiKey: String): String = appleEmojiSpecFor(emojiKey).unicode

/**
 * Renders the authentic Apple iOS emoji artwork for [emojiKey] (or any legacy vector key)
 * crisply with `ContentScale.Fit`.
 */
@Composable
fun AppleEmoji(
    emojiKey: String,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
    contentDescription: String? = null,
) {
    val spec = remember(emojiKey) { appleEmojiSpecFor(emojiKey) }
    Image(
        painter = painterResource(spec.drawableRes),
        contentDescription = contentDescription,
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size),
    )
}
