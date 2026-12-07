package landed.model

import kotlinx.serialization.Serializable
import kotlin.math.roundToInt

/**
 * One rung of the Hellos ladder: something small enough to actually do today.
 *
 * [tiny] is the smallest version that still counts, because the usual reason a person skips one
 * of these is that they pictured a bigger version of it. [boss] marks the once-a-month one.
 */
data class Challenge(
    val id: String,
    val title: String,
    val tiny: String,
    val tip: String,
    val level: Int,
    val points: Int,
    val boss: Boolean = false,
)

data class Level(val number: Int, val name: String, val note: String, val challenges: List<Challenge>)

/** Where you are on the ladder. The labels are the only reward the app gives out. */
enum class Rank(val label: String, val from: Int) {
    NEWCOMER("Newcomer", 0),
    EXPLORER("Explorer", 30),
    REGULAR("Regular", 90),
    CONNECTOR("Connector", 180),
}

/**
 * One hello that actually happened, with the two numbers that make this app worth building:
 * what you thought it would be like, and what it was like.
 *
 * Both are 1..5. The difference between them, gathered over weeks, is the only honest argument
 * against the feeling that stops you — and it is yours, about your own life, not a statistic
 * about people in general.
 */
@Serializable
data class Hello(
    val challengeId: String,
    val expected: Int,
    val actual: Int,
    val epochDay: Long,
) {
    init {
        require(expected in RATINGS) { "expected out of range: $expected" }
        require(actual in RATINGS) { "actual out of range: $actual" }
    }

    val surprise: Int get() = actual - expected

    companion object {
        val RATINGS = 1..5
        val RATING_LABELS = listOf("Awful", "Bad", "OK", "Good", "Great")

        fun label(rating: Int): String = RATING_LABELS[rating - 1]
    }
}

/** Everything the app remembers about the people half of the move. */
@Serializable
data class HellosLog(val entries: List<Hello> = emptyList()) {
    fun add(hello: Hello): HellosLog = copy(entries = entries + hello)
}

/**
 * The ladder as the app ships it.
 *
 * Level 1 is deliberately almost free: eye contact and a thank-you. Nobody arrives at level 3
 * by deciding to be different; they arrive by having done level 1 eleven times.
 */
object Ladder {

    val levels: List<Level> = listOf(
        Level(
            number = 1,
            name = "Smile & greet",
            note = "Tiny moments: eye contact, a hello, a thank-you.",
            challenges = listOf(
                Challenge("cashier", "Say thank you and smile at a cashier", "Just look up and say \"thanks\".", "Cashiers speak to hundreds of people a day. A warm thank-you is a nice change.", 1, 10),
                Challenge("neighbour", "Say hello to a neighbour or flatmate", "A nod and \"hi\" in the corridor.", "A greeting today makes a conversation easier next week.", 1, 10),
                Challenge("classmate", "Greet the person next to you", "\"Hi, is this seat free?\"", "Most people are waiting for someone else to speak first.", 1, 10),
                Challenge("driver", "Thank the bus driver on your way out", "\"Cheers, thanks.\"", "A one-word hello still counts. The point is the doing, not the wording.", 1, 10),
                Challenge("barista", "Tell the barista your name, ask theirs", "Smile and ask how their day is going.", "This one is the monthly challenge because it is a real conversation with a stranger, and it is over in thirty seconds.", 1, 60, boss = true),
            ),
        ),
        Level(
            number = 2,
            name = "Small talk",
            note = "One or two sentences with someone you see often.",
            challenges = listOf(
                Challenge("compliment", "Give someone a sincere compliment", "\"I like your bag, where is it from?\"", "Compliment a choice, not a body.", 2, 20),
                Challenge("lecture", "Ask a classmate about the lecture", "\"Did that last part make sense to you?\"", "A shared experience is the easiest possible topic.", 2, 20),
                Challenge("weather", "Say something about the weather and wait", "\"Grim out there today.\"", "Small talk is not about the words. It is a signal that you are open to talking.", 2, 20),
                Challenge("shop", "Ask a shop assistant for a recommendation", "\"Which of these would you pick?\"", "People enjoy being asked what they think.", 2, 20),
                Challenge("society", "Speak once at a club or society", "Say your name and one sentence.", "The monthly one. A room where everybody is new is the cheapest room to speak in.", 2, 80, boss = true),
            ),
        ),
        Level(
            number = 3,
            name = "Ask & listen",
            note = "A real conversation, and a second meeting.",
            challenges = listOf(
                Challenge("story", "Ask someone how they ended up here", "\"How long have you been in the city?\"", "Everybody who moved has this story and almost nobody gets asked for it.", 3, 30),
                Challenge("coffee", "Invite someone for a coffee", "\"Fancy a coffee after this?\"", "An invitation that can be declined cheaply is easier to accept.", 3, 40),
                Challenge("number", "Swap numbers with someone you like talking to", "\"Shall I take your number?\"", "The conversation you never follow up on stays a conversation.", 3, 40),
                Challenge("host", "Invite two people to something you organise", "A walk. A film. Anything with a time and a place.", "The monthly one, and the end of the ladder: you are the person starting it now.", 3, 100, boss = true),
            ),
        ),
    )

    /** How many challenges of a level must be done before the next one opens. */
    const val TO_UNLOCK_NEXT = 2

    /** The weekly nudge. Two is small enough to keep in a bad week. */
    const val WEEKLY_GOAL = 2

    val all: List<Challenge> = levels.flatMap { it.challenges }

    fun challenge(id: String): Challenge? = all.firstOrNull { it.id == id }

    fun level(number: Int): Level? = levels.firstOrNull { it.number == number }
}

/**
 * The ladder read against one person's log.
 *
 * Points are awarded once per challenge, so the ladder is a route rather than a grind, but every
 * repeat is still logged: repeats are what a streak is made of.
 */
class HellosStatus(private val log: HellosLog, private val today: CalendarDay) {

    private val doneIds: Set<String> = log.entries.map { it.challengeId }.toSet()

    val total: Int get() = log.entries.size

    val points: Int = doneIds.sumOf { Ladder.challenge(it)?.points ?: 0 }

    val rank: Rank = Rank.entries.last { points >= it.from }

    val nextRank: Rank? = Rank.entries.firstOrNull { it.from > points }

    val pointsToNext: Int? = nextRank?.let { it.from - points }

    /** 0f..1f through the current rank; a full bar at the top rank. */
    val rankProgress: Float = nextRank?.let {
        (points - rank.from).toFloat() / (it.from - rank.from).toFloat()
    } ?: 1f

    fun isDone(challengeId: String): Boolean = challengeId in doneIds

    fun timesDone(challengeId: String): Int = log.entries.count { it.challengeId == challengeId }

    /** Level 1 is always open; after that you need [Ladder.TO_UNLOCK_NEXT] done one rung below. */
    fun isUnlocked(level: Int): Boolean {
        if (level <= 1) return true
        val below = Ladder.level(level - 1) ?: return false
        return below.challenges.count { isDone(it.id) } >= Ladder.TO_UNLOCK_NEXT
    }

    fun doneInLevel(level: Int): Int =
        Ladder.level(level)?.challenges?.count { isDone(it.id) } ?: 0

    private fun weekOf(epochDay: Long): Long = (epochDay + 3) / 7 // Monday-based weeks

    private val thisWeek: Long = weekOf(today.toEpochDay())

    val doneThisWeek: Int = log.entries.count { weekOf(it.epochDay) == thisWeek }

    /**
     * Consecutive weeks up to this one with at least one hello in them.
     *
     * The current week counts while it is still running, so a streak is never broken by the fact
     * that it is Monday.
     */
    val streakWeeks: Int = run {
        val weeks = log.entries.map { weekOf(it.epochDay) }.toSet()
        if (weeks.isEmpty()) return@run 0
        var week = if (thisWeek in weeks) thisWeek else thisWeek - 1
        if (week !in weeks) return@run 0
        var count = 0
        while (week in weeks) {
            count++
            week--
        }
        count
    }

    /**
     * The average of (how it went) minus (how you thought it would go).
     *
     * Null until there is something to average. Positive means the room was kinder than the
     * feeling that nearly kept you out of it.
     */
    val surprise: Double? =
        if (log.entries.isEmpty()) null
        else log.entries.sumOf { it.surprise }.toDouble() / log.entries.size

    /** The one sentence this whole feature exists to be able to say. */
    fun surpriseSentence(): String? {
        val average = surprise ?: return null
        val rounded = (average * 10).roundToInt() / 10.0
        val count = if (total == 1) "1 hello" else "$total hellos"
        return when {
            rounded >= 0.2 -> "Across $count, things went $rounded points better than you expected."
            rounded <= -0.2 -> "Across $count, things went ${-rounded} points worse than you expected. Worth looking at which ones."
            else -> "Across $count, things went about as you expected."
        }
    }
}
