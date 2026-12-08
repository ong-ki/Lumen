package com.habittrack.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

class ReminderPhrasesTest {
    @Test fun thirtyDistinctPhrases() = assertEquals(30, DEFAULT_REMINDER_PHRASES.toSet().size)

    @Test fun tapsAdvanceAndWrap() {
        val p = DEFAULT_REMINDER_PHRASES
        assertEquals(p[0], reminderPhraseFor(p, 30, 0))
        assertEquals(p[1], reminderPhraseFor(p, 30, 1))
        assertEquals(p[0], reminderPhraseFor(p, 29, 1))
        assertEquals(p[29], reminderPhraseFor(p, 0, -1))
    }
}
