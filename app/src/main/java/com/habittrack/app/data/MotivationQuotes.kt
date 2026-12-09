package com.habittrack.app.data

import java.util.Random

/** User-selectable focus filter for Daily Motivation notifications. */
enum class MotivationTopic(val label: String) {
    ALL("All Topics (120+)"),
    NOFAP("NoFap & Self-Mastery"),
    MEDITATION("Meditation"),
    HEALTH("Health"),
}

/** Category tag displayed cleanly in Daily Motivation notification headers. */
enum class QuoteCategory(val notificationTag: String) {
    NOFAP("Self-Mastery"),
    MEDITATION("Meditation"),
    HEALTH("Health"),
    CUSTOM("Personal"),
}

data class MotivationQuote(
    val id: String,
    val text: String,
    val category: QuoteCategory,
)

/** Persisted non-repeating shuffled deck state for daily quote rotation. */
data class QuoteDeckState(
    val order: List<String> = emptyList(),
    val cursor: Int = 0,
    val lastShownId: String? = null,
)

/**
 * Curated library of 126 distinct, concise, high-impact quotes across NoFap & Self-Mastery (42),
 * Meditation & Mindfulness (42), and Health & Vitality (42).
 */
object MotivationQuotes {

    val nofapQuotes: List<MotivationQuote> = listOf(
        "Every urge you outlast rewires your brain toward freedom.",
        "Temporary pleasure steals permanent strength. Hold the line.",
        "You do not have to obey every impulse that knocks on your mind.",
        "Self-respect is built in the quiet moments nobody sees.",
        "An urge peaks and fades in minutes; regret lingers far longer.",
        "Trade cheap dopamine for deep, lasting pride.",
        "Discipline is choosing what you want most over what you want right now.",
        "Your focus is sacred — guard what you feed your mind.",
        "Each clean day restores clarity, drive, and quiet confidence.",
        "You are stronger than a five-minute craving.",
        "Master your impulses and you become the architect of your life.",
        "Real freedom is being able to say no to yourself and mean it.",
        "The man who conquers himself needs no applause from the crowd.",
        "Starve the distraction; nourish the mission.",
        "Comfort whispers excuses; discipline builds character.",
        "Never sacrifice your future self for a fleeting screen.",
        "When the urge rises, step away, breathe, and watch it lose power.",
        "Clean habits sharpen your ambition and steady your gaze.",
        "Every victorious 'no' strengthens the neural path of self-control.",
        "Do not negotiate with an urge — redirect your energy immediately.",
        "Your energy is meant to create, build, and lead — not be drained.",
        "Strength grows every time you refuse to numb your boredom.",
        "True pleasure comes from real achievement, not artificial hits.",
        "A clear mind is worth more than a thousand hollow moments.",
        "You didn't come this far just to hand control back to an impulse.",
        "Stand firm today so tomorrow's version of you stands taller.",
        "Self-mastery turns restless energy into unstoppable momentum.",
        "Choose dignity over dopamine.",
        "Urges are tests of identity — prove who you are becoming.",
        "What you resist with calm resolve eventually stops calling your name.",
        "Protect your peace, your focus, and your personal standards.",
        "One disciplined decision tonight protects an entire week of clarity.",
        "Real confidence comes from keeping the promises you make to yourself.",
        "Boredom is a doorway to creativity if you refuse the easy escape.",
        "Stay alert when tired, stressed, or alone — guard your streak.",
        "Your mind deserves real connection, not manufactured illusions.",
        "Walk past the trigger once and the path gets easier every time.",
        "True vitality returns when you stop leaking focus into empty habits.",
        "Be the master of your attention, never the servant of an appetite.",
        "Calm resolve beats brute willpower — step out, move, and reset.",
        "Every clean sunrise is proof that you are in command.",
        "Hold your standard high; freedom feels infinitely better than relapse.",
    ).mapIndexed { i, text -> MotivationQuote("nf_$i", text, QuoteCategory.NOFAP) }

    val meditationQuotes: List<MotivationQuote> = listOf(
        "You are the sky; the urges and thoughts are only passing weather.",
        "Five quiet breaths can reset an entire day.",
        "Notice the thought, let it float by, and return gently to your breath.",
        "Stillness is not doing nothing; it is seeing clearly without reacting.",
        "Between stimulus and response lies a calm space of total freedom.",
        "Peace begins the moment you stop arguing with the present second.",
        "Your breath is an anchor you carry everywhere you go.",
        "Observe the storm inside without stepping into the wind.",
        "A quiet mind hears solutions that a rushed mind misses.",
        "Let your shoulders drop, unclench your jaw, and breathe deeply.",
        "Thoughts are visitors — you decide which ones stay.",
        "Presence turns ordinary minutes into restorative clarity.",
        "Slow down your exhale and your nervous system will follow.",
        "You do not need to control every thought; simply stop chasing them.",
        "In stillness, restless noise settles into clear water.",
        "Return to this breath — it is the only moment that truly exists.",
        "Mindfulness is noticing the spark before it becomes a fire.",
        "Silence is where your sharpest insight quietly gathers.",
        "Breathe in steadiness; breathe out everything you cannot control.",
        "Awareness weakens every automatic habit the instant you spot it.",
        "Give your mind ten minutes of quiet and it will give you hours of focus.",
        "Do not rush through today trying to arrive at tomorrow.",
        "A calm observer cannot be swept away by a passing emotion.",
        "Soften your attention and let the tension dissolve on the exhale.",
        "Clarity comes not from thinking harder, but from quieting the noise.",
        "Each time you return to the breath, you train your focus like a muscle.",
        "Nothing outside you can disturb a mind rooted in presence.",
        "Sit quietly long enough to remember who you are beneath the noise.",
        "Watch cravings with curiosity instead of panic — they fade under light.",
        "Inner peace is a daily practice, not a distant destination.",
        "One conscious breath breaks the chain of mindless reaction.",
        "Let go of yesterday's replay and tomorrow's rehearsal.",
        "Calmness is a superpower in a loud, distracted world.",
        "Rest your awareness on the rhythm of breathing and feel grounded.",
        "When the mind scatters, gently gather it back without judgment.",
        "Still water reflects the truth clearly.",
        "You are allowed to pause before answering any feeling.",
        "Serenity grows in the moments you choose awareness over autopilot.",
        "Meet discomfort with steady breath and watch its edges soften.",
        "Presence is the highest gift you can offer your own mind.",
        "Quiet the chatter; listen to the steady rhythm beneath it.",
        "A few mindful minutes today ripple into a calmer week.",
    ).mapIndexed { i, text -> MotivationQuote("med_$i", text, QuoteCategory.MEDITATION) }

    val healthQuotes: List<MotivationQuote> = listOf(
        "Discipline in how you fuel and rest your body powers everything else.",
        "Strong habits build a resilient mind and an unbreakable body.",
        "Treat sleep like your sharpest performance tool, not an afterthought.",
        "Move your body today — motion creates the energy you are waiting for.",
        "Hydration, sunlight, and whole food quietly transform your mood.",
        "Take care of your body; it is the only home you have to live in.",
        "Morning light and fresh air set your focus for the next sixteen hours.",
        "Small workouts done consistently outperform heroic bursts done rarely.",
        "Clean fuel produces clean thinking and steady energy.",
        "A brisk walk clears fog that hours of scrolling only thicken.",
        "Strength is earned one rep, one glass of water, and one good night's sleep at a time.",
        "Your future vitality is being shaped by today's ordinary choices.",
        "Respect your recovery as much as your effort.",
        "Sweat out the stress before it settles into your shoulders.",
        "Nourish yourself for how you want to feel two hours from now.",
        "Consistent movement is the most reliable upgrade for mental clarity.",
        "Protect your bedtime — tomorrow's willpower begins tonight.",
        "Drink water first; half of fatigue is simple dehydration.",
        "A strong posture and steady lungs change how you meet every challenge.",
        "Health is not a finish line; it is the foundation under every dream.",
        "Give your body real nutrients and it will repay you with steady drive.",
        "Every mile walked and every early night compounds into longevity.",
        "Step outside, feel the air, and remind your body it was built to move.",
        "Physical discipline makes emotional discipline dramatically easier.",
        "You never regret finishing a workout or choosing clean food.",
        "Energy is not found — it is generated through sleep, nutrition, and movement.",
        "Keep your body strong so your mind can aim higher.",
        "Restorative sleep repairs both memory and self-control.",
        "Choose foods that energize your afternoon instead of draining it.",
        "Consistency beats intensity when building lifelong vitality.",
        "Stretch, breathe, hydrate, and watch your afternoon focus rebound.",
        "Your heart, lungs, and mind thrive when you keep promises to move.",
        "Good health turns hard days into manageable ones.",
        "Build a body that supports your ambitions without holding you back.",
        "An active morning sets an unstoppable tone for the entire day.",
        "Care for your nervous system with deep rest and clean rhythms.",
        "Skip the shortcut; real vitality comes from simple daily fundamentals.",
        "Every healthy choice is a quiet vote for a stronger, sharper life.",
        "Fuel with intention, train with patience, and rest without guilt.",
        "Vitality is the natural reward of respecting your body's design.",
        "Show up for your health on ordinary days and extraordinary results follow.",
        "Strong body, clear mind, steady spirit — build all three daily.",
    ).mapIndexed { i, text -> MotivationQuote("hlth_$i", text, QuoteCategory.HEALTH) }

    fun allQuotes(): List<MotivationQuote> = nofapQuotes + meditationQuotes + healthQuotes

    fun quotesFor(topic: MotivationTopic): List<MotivationQuote> = when (topic) {
        MotivationTopic.ALL -> allQuotes()
        MotivationTopic.NOFAP -> nofapQuotes
        MotivationTopic.MEDITATION -> meditationQuotes
        MotivationTopic.HEALTH -> healthQuotes
    }

    /** Combines built-in quotes for [topic] with any user-saved custom reminder messages. */
    fun mergedPool(topic: MotivationTopic, customMessages: List<String>): List<MotivationQuote> {
        val base = quotesFor(topic)
        val seenTexts = base.mapTo(HashSet(base.size)) { it.text.lowercase() }
        val custom = customMessages.mapNotNull { raw ->
            val trimmed = raw.trim()
            if (trimmed.isEmpty() || !seenTexts.add(trimmed.lowercase())) null
            else MotivationQuote("custom_${trimmed.hashCode()}", trimmed, QuoteCategory.CUSTOM)
        }
        return base + custom
    }

    /**
     * Draws the next unseen quote from [pool] using a persisted shuffled deck ([state]).
     * Never repeats any quote until the entire [pool] has been shown, and prevents an immediate
     * back-to-back repeat across reshuffle boundaries.
     */
    fun drawNextQuote(
        pool: List<MotivationQuote>,
        state: QuoteDeckState,
        random: Random = Random(),
    ): Pair<MotivationQuote, QuoteDeckState> {
        require(pool.isNotEmpty()) { "Motivation quote pool must not be empty" }
        val byId = pool.associateBy { it.id }

        // Keep only IDs still present in the active pool.
        val validExisting = state.order.filter { it in byId }
        val alreadyInDeck = validExisting.toHashSet()
        val newlyAdded = pool.map { it.id }.filter { it !in alreadyInDeck }

        var deck = if (validExisting.isNotEmpty() && state.cursor < validExisting.size) {
            if (newlyAdded.isEmpty()) validExisting
            else {
                // Append newly added custom quotes shuffled into the remaining unseen tail.
                val head = validExisting.subList(0, state.cursor)
                val tail = (validExisting.subList(state.cursor, validExisting.size) + newlyAdded).toMutableList()
                tail.shuffle(random)
                head + tail
            }
        } else {
            emptyList()
        }
        var cursor = if (deck.isEmpty()) 0 else state.cursor

        if (deck.isEmpty() || cursor >= deck.size) {
            val fresh = pool.map { it.id }.toMutableList()
            fresh.shuffle(random)
            // Prevent immediate back-to-back duplicate when starting a brand-new cycle.
            if (fresh.size > 1 && fresh.first() == state.lastShownId) {
                val tmp = fresh[0]
                fresh[0] = fresh[fresh.lastIndex]
                fresh[fresh.lastIndex] = tmp
            }
            deck = fresh
            cursor = 0
        }

        val chosenId = deck[cursor]
        val quote = byId.getValue(chosenId)
        return quote to QuoteDeckState(
            order = deck,
            cursor = cursor + 1,
            lastShownId = chosenId,
        )
    }
}
