package landed.model

import kotlinx.serialization.Serializable
import kotlin.math.roundToInt

/**
 * One rung of the Hellos ladder: something small enough to actually do today.
 *
 * [tiny] is the two-minute version, and it is what the card leads with, because the usual reason
 * a person skips one of these is that they pictured a bigger version of it. [monthly] marks the
 * one bigger challenge on each level.
 */
data class Challenge(
    val id: String,
    val title: String,
    val tiny: String,
    val tip: String,
    val level: Int,
    val monthly: Boolean = false,
) {
    /** Level ten points, and fifty more for a monthly one. */
    val points: Int get() = level * POINTS_PER_LEVEL + if (monthly) MONTHLY_BONUS else 0

    companion object {
        const val POINTS_PER_LEVEL = 10
        const val MONTHLY_BONUS = 50

        /** A note written afterwards is worth a little, because writing it is the reflection. */
        const val NOTE_BONUS = 5
    }
}

data class Level(val number: Int, val name: String, val note: String, val challenges: List<Challenge>)

/** Where you are on the ladder. These are the only reward the app gives out. */
enum class Rank(val label: String, val from: Int) {
    NEWCOMER("Newcomer", 0),
    EXPLORER("Explorer", 30),
    REGULAR("Regular", 90),
    CONNECTOR("Connector", 180),
    LOCAL("Local", 300),
    COMMUNITY_BUILDER("Community builder", 450),
}

/**
 * One hello that actually happened.
 *
 * [expected] and [actual] are the two numbers this whole feature exists for: what you thought it
 * would be like, and what it was like. Gathered over weeks, the difference between them is the
 * only honest argument against the feeling that stops you — and it is about your own life, not a
 * statistic about people in general.
 *
 * [plan] is the if-then sentence written before doing it, and [note] whatever was worth saying
 * afterwards. Both are optional and both stay on the device.
 */
@Serializable
data class Hello(
    val challengeId: String,
    val expected: Int,
    val actual: Int,
    val epochDay: Long,
    val plan: String = "",
    val note: String = "",
) {
    init {
        require(expected in RATINGS) { "expected out of range: $expected" }
        require(actual in RATINGS) { "actual out of range: $actual" }
    }

    val surprise: Int get() = actual - expected

    /** What this hello was worth: the challenge's points, and a little for writing a note. */
    fun points(): Int {
        val challenge = Ladder.challenge(challengeId) ?: return 0
        return challenge.points + if (note.isNotBlank()) Challenge.NOTE_BONUS else 0
    }

    companion object {
        val RATINGS = 1..5
        val RATING_LABELS = listOf("Awful", "Bad", "OK", "Good", "Great")

        fun label(rating: Int): String = RATING_LABELS[rating - 1]
    }
}

/** Everything the app remembers about the people half of the move. */
@Serializable
data class HellosLog(
    val entries: List<Hello> = emptyList(),
    /** How many hellos a week this person has chosen to aim for. */
    val weeklyGoal: Int = Ladder.DEFAULT_WEEKLY_GOAL,
) {
    fun add(hello: Hello): HellosLog = copy(entries = entries + hello)

    fun withGoal(goal: Int): HellosLog = copy(weeklyGoal = goal.coerceIn(Ladder.GOAL_RANGE))
}

/**
 * The ladder as the app ships it: five levels, twenty challenges.
 *
 * Level 1 is deliberately almost free — eye contact and a thank-you. Nobody arrives at level 5 by
 * deciding to be different; they arrive by having done level 1 eleven times. The shape is a graded
 * exposure ladder, which is the one thing that reliably works for this, written out as a game
 * rather than as homework.
 */
object Ladder {

    const val TO_UNLOCK_NEXT = 2
    const val DEFAULT_WEEKLY_GOAL = 2
    val GOAL_RANGE = 1..7

    val levels: List<Level> = listOf(
        Level(
            number = 1,
            name = "Smile & greet",
            note = "Tiny moments: eye contact, a hello, a thank-you.",
            challenges = listOf(
                Challenge("cashier", "Say thank you and smile at a cashier", "Just look up and say \"thanks\".", "Cashiers speak to hundreds of people a day. A warm thank-you is a nice change.", 1),
                Challenge("neighbour", "Say hello to a neighbour or flatmate", "A nod and \"hi\" in the corridor.", "A greeting today makes a conversation easier next week.", 1),
                Challenge("driver", "Thank the bus driver on your way out", "\"Cheers, thanks.\"", "A one-word hello still counts. The point is the doing, not the wording.", 1),
                Challenge("barista", "Tell the barista your name and ask theirs", "Smile and ask how their day is going.", "This is the monthly one because it is a real exchange with a stranger — and it is over in thirty seconds.", 1, monthly = true),
            ),
        ),
        Level(
            number = 2,
            name = "Small talk",
            note = "One or two sentences with someone you see often.",
            challenges = listOf(
                Challenge("classmate", "Greet the person sitting next to you", "\"Hi, is this seat free?\"", "Most people are waiting for someone else to speak first.", 2),
                Challenge("lecture", "Ask a classmate about the lecture", "\"Did that last part make sense to you?\"", "A shared experience is the easiest possible topic.", 2),
                Challenge("weather", "Say something about the weather and wait", "\"Grim out there today.\"", "Small talk is not about the words. It is a signal that you are open to talking.", 2),
                Challenge("compliment", "Give someone a sincere compliment", "\"I like your bag, where is it from?\"", "Compliment a choice, not a body. The monthly one, because meaning it is the hard part.", 2, monthly = true),
            ),
        ),
        Level(
            number = 3,
            name = "Ask & listen",
            note = "A question you do not know the answer to, and then listening.",
            challenges = listOf(
                Challenge("recommendation", "Ask a local for a recommendation", "\"Where would you get a coffee near here?\"", "People enjoy being asked what they think.", 3),
                Challenge("story", "Ask someone how they ended up here", "\"How long have you been in the city?\"", "Everybody who moved has this story and almost nobody gets asked for it.", 3),
                Challenge("follow", "Ask a second question about their answer", "\"What was that like?\"", "The second question is where small talk turns into a conversation.", 3),
                Challenge("name", "Learn and use someone's name", "\"Sorry — what was your name again?\"", "The monthly one. Asking twice is not rude; forgetting quietly for a year is.", 3, monthly = true),
            ),
        ),
        Level(
            number = 4,
            name = "Show up",
            note = "Being in the room, which is most of it.",
            challenges = listOf(
                Challenge("society", "Go to one society or club event for 20 minutes", "Twenty minutes, then you are allowed to leave.", "Permission to leave early is what gets you through the door.", 4),
                Challenge("speak", "Say one thing out loud in a group", "Your name and one sentence.", "A room where everybody is new is the cheapest room to speak in.", 4),
                Challenge("coffee", "Invite someone for a coffee", "\"Fancy a coffee after this?\"", "An invitation that can be cheaply declined is easier to accept.", 4),
                Challenge("number", "Swap numbers with someone you like talking to", "\"Shall I take your number?\"", "The monthly one. A conversation you never follow up on stays a conversation.", 4, monthly = true),
            ),
        ),
        Level(
            number = 5,
            name = "Bring people together",
            note = "You are the one starting it now.",
            challenges = listOf(
                Challenge("invite_two", "Invite two people to something", "A walk. A film. Anything with a time and a place.", "Two is a group. One is a date, and that is a different kind of nerve.", 5),
                Challenge("introduce", "Introduce two people to each other", "\"You two should talk — you both do X.\"", "Being the person who connects others is the fastest way to stop feeling like a guest.", 5),
                Challenge("regular", "Turn up somewhere twice in a fortnight", "The same club, the same café, the same seat.", "Familiarity does the work. You do not have to be interesting, just present.", 5),
                Challenge("dinner", "Host a small dinner", "Three people. Pasta is fine.", "The monthly one, and the end of the ladder. Somebody has to be the person who invites.", 5, monthly = true),
            ),
        ),
    )

    val all: List<Challenge> = levels.flatMap { it.challenges }

    fun challenge(id: String): Challenge? = all.firstOrNull { it.id == id }

    fun level(number: Int): Level? = levels.firstOrNull { it.number == number }

    /** Monday-based week number for a day, used by the weekly goal and the streak. */
    fun weekOf(epochDay: Long): Long = (epochDay + 3) / 7
}

/**
 * The ladder read against one person's log.
 */
class HellosStatus(private val log: HellosLog, private val today: CalendarDay) {

    private val doneIds: Set<String> = log.entries.map { it.challengeId }.toSet()

    val total: Int get() = log.entries.size

    val weeklyGoal: Int get() = log.weeklyGoal

    val points: Int = log.entries.sumOf { it.points() }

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

    /** Why a locked level is locked, in the words the person needs. */
    fun lockedReason(level: Int): String {
        val below = Ladder.level(level - 1) ?: return "Locked."
        val left = Ladder.TO_UNLOCK_NEXT - below.challenges.count { isDone(it.id) }
        val hellos = if (left == 1) "one more hello" else "$left more hellos"
        return "Locked. Do $hellos on level ${below.number} to open it."
    }

    private val thisWeek: Long = Ladder.weekOf(today.toEpochDay())

    private val weeksWithHellos: Set<Long> = log.entries.map { Ladder.weekOf(it.epochDay) }.toSet()

    val doneThisWeek: Int = log.entries.count { Ladder.weekOf(it.epochDay) == thisWeek }

    val metGoalThisWeek: Boolean get() = doneThisWeek >= weeklyGoal

    /**
     * Weeks in a row with at least one hello, forgiving a single missed week.
     *
     * "Never miss twice": one quiet week does not undo a month of them, because the week people
     * miss is usually the week they most needed the thing. Two in a row is a stop, not a slip, and
     * the streak starts again.
     */
    val streakWeeks: Int = run {
        if (weeksWithHellos.isEmpty()) return@run 0
        val earliest = weeksWithHellos.min()
        var week = thisWeek
        var count = 0
        var missedInARow = 0
        while (week >= earliest) {
            if (week in weeksWithHellos) {
                count++
                missedInARow = 0
            } else {
                missedInARow++
                if (missedInARow >= 2) break
            }
            week--
        }
        count
    }

    /** True when the current week is empty but the streak is still standing on its one forgiveness. */
    val streakIsOnItsLastLife: Boolean =
        streakWeeks > 0 && thisWeek !in weeksWithHellos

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
        val size = if (rounded < 0) -rounded else rounded
        val points = if (size == size.toInt().toDouble()) "${size.toInt()}" else "$size"
        val count = if (total == 1) "1 hello" else "$total hellos"
        return when {
            rounded >= 0.2 -> "Across $count, things went $points points better than you expected."
            rounded <= -0.2 -> "Across $count, things went $points points worse than you expected."
            else -> "Across $count, things went about as you expected."
        }
    }

    /**
     * What to say under that sentence.
     *
     * When reality has been worse than the fear, the app does not argue with the person about
     * their own week. It says so plainly and points down the ladder, because the answer to a hard
     * week is a smaller step, not a pep talk.
     */
    fun surpriseAdvice(): String? {
        val average = surprise ?: return null
        return when {
            average >= 0.2 -> "Every hello makes the next one cheaper."
            average <= -0.2 -> "That is worth taking seriously. Drop back to a smaller challenge " +
                "for a week — the ladder works from the bottom, and there is no prize for rushing."
            else -> "Keep going: the gap usually shows up after a handful of these."
        }
    }

    /** The easiest challenge not yet done, which is what the app suggests first. */
    fun suggestion(): Challenge? =
        Ladder.all.firstOrNull { isUnlocked(it.level) && !isDone(it.id) }
}
