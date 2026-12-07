package landed

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import landed.data.Saved
import landed.data.Store
import landed.data.todayEpochDay
import landed.model.CalendarDay
import landed.model.Challenge
import landed.model.Guide
import landed.model.GuideReply
import landed.model.Hello
import landed.model.HellosStatus
import landed.model.Journey
import landed.model.Ladder
import landed.model.LetterLens
import landed.model.LetterReading
import landed.model.Route
import landed.model.Step

enum class Tab(val label: String, val short: String) {
    JOURNEY("Journey", "Journey"),
    HELLOS("Hellos", "Hellos"),
    LETTER("Letter Lens", "Letters"),
    ASK("Ask", "Ask"),
    ME("Me", "Me"),
}

/**
 * The one state holder, shared by every platform.
 *
 * It owns nothing clever: the rules all live in `landed.model` as pure functions, so this class
 * only remembers what the person has done and writes it to the device when it changes.
 */
class AppModel(private val store: Store = Store()) {

    val today: CalendarDay = CalendarDay.fromEpochDay(todayEpochDay())

    private var saved: Saved by mutableStateOf(store.load())

    var tab: Tab by mutableStateOf(Tab.JOURNEY)
        private set

    /** The step whose detail page is open, if any. */
    var openStep: String? by mutableStateOf(null)
        private set

    var openChallenge: String? by mutableStateOf(null)
        private set

    var expected: Int? by mutableStateOf(null)
        private set

    var actual: Int? by mutableStateOf(null)
        private set

    var plan: String by mutableStateOf("")
        private set

    var note: String by mutableStateOf("")
        private set

    /** Points just awarded, which turns the challenge page into its reward state. */
    var justEarned: Int? by mutableStateOf(null)
        private set

    var letterText: String by mutableStateOf("")
        private set

    var reading: LetterReading? by mutableStateOf(null)
        private set

    var reply: GuideReply? by mutableStateOf(null)
        private set

    /** Start over asks first, because it cannot be undone. */
    var confirmingStartOver: Boolean by mutableStateOf(false)
        private set

    val route: Route? get() = saved.route

    val arrival: CalendarDay? get() = saved.arrivalEpochDay?.let { CalendarDay.fromEpochDay(it) }

    val journey: Journey? get() {
        val where = arrival ?: return null
        val why = route ?: return null
        return Journey.forRoute(why, where)
    }

    val ticked: Set<String> get() = saved.journey.ticked

    val hellos: HellosStatus get() = HellosStatus(saved.hellos, today)

    private fun commit(next: Saved) {
        saved = next
        store.save(next)
    }

    fun go(to: Tab) {
        tab = to
        closeChallenge()
        openStep = null
    }

    // Onboarding and settings ------------------------------------------------

    /**
     * Sets the route and the arrival day, and ticks what arriving already proves.
     *
     * [daysAgo] may be negative, for somebody setting the app up before the flight.
     */
    fun start(route: Route, daysAgo: Int) = commit(
        saved.copy(
            route = route,
            arrivalEpochDay = today.toEpochDay() - daysAgo,
            journey = saved.journey.copy(
                ticked = saved.journey.ticked +
                    if (daysAgo >= 0) Journey.ASSUMED_ON_ARRIVAL else emptySet(),
            ),
        ),
    )

    fun setRoute(route: Route) = commit(saved.copy(route = route))

    fun moveArrival(daysAgo: Int) = commit(saved.copy(arrivalEpochDay = today.toEpochDay() - daysAgo))

    fun setWeeklyGoal(goal: Int) = commit(saved.copy(hellos = saved.hellos.withGoal(goal)))

    fun askToStartOver() { confirmingStartOver = true }

    fun cancelStartOver() { confirmingStartOver = false }

    /** Clears everything on the device. There is nowhere else for it to have gone. */
    fun startOver() {
        confirmingStartOver = false
        tab = Tab.JOURNEY
        openStep = null
        closeChallenge()
        letterText = ""
        reading = null
        reply = null
        commit(Saved())
    }

    // Journey ----------------------------------------------------------------

    fun toggleStep(id: String) = commit(saved.copy(journey = saved.journey.toggle(id)))

    fun showStep(id: String) { openStep = id }

    fun closeStep() { openStep = null }

    fun step(id: String): Step? = journey?.step(id)

    // Hellos -----------------------------------------------------------------

    fun open(challengeId: String) {
        openChallenge = challengeId
        expected = null
        actual = null
        plan = ""
        note = ""
        justEarned = null
    }

    fun closeChallenge() {
        openChallenge = null
        expected = null
        actual = null
        plan = ""
        note = ""
        justEarned = null
    }

    fun rateExpected(rating: Int) { expected = rating }

    fun rateActual(rating: Int) { actual = rating }

    fun writePlan(text: String) { plan = text }

    fun writeNote(text: String) { note = text }

    val canFinish: Boolean get() = expected != null && actual != null && openChallenge != null

    /**
     * Logs the hello. Both ratings are required, because a hello logged without them teaches the
     * person nothing, and this app has exactly one thing to teach.
     */
    fun finishChallenge() {
        val id = openChallenge ?: return
        val before = expected ?: return
        val after = actual ?: return
        val hello = Hello(
            challengeId = id,
            expected = before,
            actual = after,
            epochDay = today.toEpochDay(),
            plan = plan.trim(),
            note = note.trim(),
        )
        commit(saved.copy(hellos = saved.hellos.add(hello)))
        justEarned = hello.points()
    }

    /** The line under the reward: what the points were for. */
    fun rewardLine(): String {
        val challenge = openChallenge?.let { Ladder.challenge(it) } ?: return ""
        val parts = mutableListOf(
            "${challenge.level * Challenge.POINTS_PER_LEVEL} for a level ${challenge.level} hello",
        )
        if (challenge.monthly) parts += "${Challenge.MONTHLY_BONUS} for a monthly one"
        if (note.isNotBlank()) parts += "${Challenge.NOTE_BONUS} for writing it down"
        val sum = when (parts.size) {
            1 -> parts.first()
            2 -> parts.joinToString(" and ")
            else -> parts.dropLast(1).joinToString(", ") + " and " + parts.last()
        }
        return sum.replaceFirstChar { it.uppercase() } + ". " + (hellos.surpriseAdvice() ?: "")
    }

    // Letter Lens ------------------------------------------------------------

    fun typeLetter(text: String) {
        letterText = text
        reading = null
    }

    fun pasteSample() = typeLetter(LetterLens.SAMPLE)

    fun explainLetter() {
        reading = LetterLens.read(letterText, today)
    }

    /** Letter Lens hands off to the Journey tab: the step the letter turned out to be about. */
    fun openStepFromLetter() {
        reading?.stepId?.let { showStep(it) }
        tab = Tab.JOURNEY
    }

    // Ask --------------------------------------------------------------------

    fun ask(question: String) {
        reply = Guide.ask(question, journey, today, ticked)
    }

    fun clearReply() { reply = null }

    /** Ask hands off to the step it was talking about. */
    fun openStepFromAsk(id: String) {
        showStep(id)
        tab = Tab.JOURNEY
    }

    /** What a guide answer points at, so the reply can offer to open it. */
    fun replyStep(): Step? = reply?.stepId?.let { step(it) }

    fun challenge(id: String): Challenge? = Ladder.challenge(id)
}
