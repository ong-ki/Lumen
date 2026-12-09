package com.habittrack.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random

class MotivationQuotesTest {

    @Test fun libraryHasAtLeast120UniqueNonBlankQuotesAcrossThreeTopics() {
        assertTrue("Expected >= 40 NoFap quotes", MotivationQuotes.nofapQuotes.size >= 40)
        assertTrue("Expected >= 40 Meditation quotes", MotivationQuotes.meditationQuotes.size >= 40)
        assertTrue("Expected >= 40 Health quotes", MotivationQuotes.healthQuotes.size >= 40)

        val all = MotivationQuotes.allQuotes()
        assertTrue("Expected >= 120 total quotes, got ${all.size}", all.size >= 120)
        assertTrue(all.all { it.text.isNotBlank() && it.id.isNotBlank() })
        assertEquals(all.size, all.map { it.id }.toSet().size)
        assertEquals(all.size, all.map { it.text.lowercase() }.toSet().size)
    }

    @Test fun mergedPoolIncludesTopicAndCustomMessages() {
        val pool = MotivationQuotes.mergedPool(
            MotivationTopic.NOFAP,
            listOf("Stay focused and win today.", "   ", "Stay focused and win today."),
        )
        assertEquals(MotivationQuotes.nofapQuotes.size + 1, pool.size)
        assertEquals(QuoteCategory.CUSTOM, pool.last().category)
        assertEquals("Stay focused and win today.", pool.last().text)
    }

    @Test fun deckRotatesThroughFullCollectionWithoutImmediateDuplicates() {
        val pool = MotivationQuotes.allQuotes()
        val rng = Random(42L)
        var state = QuoteDeckState()
        val seenInFirstCycle = LinkedHashSet<String>()
        var lastQuoteId: String? = null

        repeat(pool.size) {
            val (quote, next) = MotivationQuotes.drawNextQuote(pool, state, rng)
            assertTrue("Duplicate quote drawn before full rotation: ${quote.id}", seenInFirstCycle.add(quote.id))
            assertNotEquals(lastQuoteId, quote.id)
            lastQuoteId = quote.id
            state = next
        }
        assertEquals(pool.size, seenInFirstCycle.size)

        // Crossing into the second shuffled cycle must not repeat the last quote back-to-back.
        val (firstOfSecondCycle, _) = MotivationQuotes.drawNextQuote(pool, state, rng)
        assertNotEquals(lastQuoteId, firstOfSecondCycle.id)
    }
}
