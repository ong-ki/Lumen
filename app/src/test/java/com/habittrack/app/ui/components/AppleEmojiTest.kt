package com.habittrack.app.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppleEmojiTest {
    @Test fun catalogHas28UniqueEntries() {
        assertEquals(28, AppleEmojiCatalog.size)
        assertEquals(28, AppleEmojiCatalog.map { it.key }.toSet().size)
        assertEquals(28, AppleEmojiCatalog.map { it.drawableRes }.toSet().size)
        assertTrue(AppleEmojiCatalog.all { it.unicode.isNotBlank() && it.label.isNotBlank() })
    }

    @Test fun legacyIconKeysMapCleanlyToAppleEmojis() {
        assertEquals("cyclist", resolveAppleEmojiKey("DirectionsBike"))
        assertEquals("cyclist", resolveAppleEmojiKey("bicycle"))
        assertEquals("salad", resolveAppleEmojiKey("Restaurant"))
        assertEquals("salad", resolveAppleEmojiKey("utensils"))
        assertEquals("lion", resolveAppleEmojiKey("Pets"))
        assertEquals("lion", resolveAppleEmojiKey("paw"))
        assertEquals("bullseye", resolveAppleEmojiKey("CheckCircle"))
        assertEquals("bullseye", resolveAppleEmojiKey("check"))
        assertEquals("books", resolveAppleEmojiKey("MenuBook"))
        assertEquals("books", resolveAppleEmojiKey("book"))
        assertEquals("sleeping", resolveAppleEmojiKey("Bedtime"))
        assertEquals("sleeping", resolveAppleEmojiKey("sleep"))
        assertEquals("lotus_meditation", resolveAppleEmojiKey("SelfImprovement"))
        assertEquals("lotus_meditation", resolveAppleEmojiKey("meditate"))
        assertEquals("fire", resolveAppleEmojiKey("fire"))
        assertEquals("fire", resolveAppleEmojiKey("unknown_legacy_key"))
    }
}
