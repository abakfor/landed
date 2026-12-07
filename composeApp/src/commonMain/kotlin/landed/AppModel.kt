package landed

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import landed.data.Saved
import landed.data.Store
import landed.data.todayEpochDay
import landed.model.CalendarDay
import landed.model.Guide
import landed.model.GuideReply
import landed.model.Hello
import landed.model.HellosStatus
import landed.model.Journey
import landed.model.LetterLens
import landed.model.LetterReading

enum class Tab(val label: String) {
    JOURNEY("Journey"),
    HELLOS("Hellos"),
    LETTER("Letter Lens"),
    ASK("Ask"),
}

/**
 * The one state holder, shared by every platform.
 *
 * It owns nothing clever: the rules all live in `landed.model` as pure functions, so this class
 * only remembers what the person has done and writes it to disk when it changes.
 */
class AppModel(private val store: Store = Store()) {

    val today: CalendarDay = CalendarDay.fromEpochDay(todayEpochDay())

    private var saved: Saved by mutableStateOf(store.load())

    var tab: Tab by mutableStateOf(Tab.JOURNEY)
        private set

    /** The challenge whose page is open, if any. */
    var openChallenge: String? by mutableStateOf(null)
        private set

    var expected: Int? by mutableStateOf(null)
        private set

    var actual: Int? by mutableStateOf(null)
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

    val arrival: CalendarDay? get() = saved.arrivalEpochDay?.let { CalendarDay.fromEpochDay(it) }

    val journey: Journey? get() = arrival?.let { Journey.studentUk(it) }

    val ticked: Set<String> get() = saved.journey.ticked

    val hellos: HellosStatus get() = HellosStatus(saved.hellos, today)

    private fun commit(next: Saved) {
        saved = next
        store.save(next)
    }

    fun go(to: Tab) {
        tab = to
        closeChallenge()
    }

    fun setArrival(daysAgo: Int) = commit(
        saved.copy(
            arrivalEpochDay = today.toEpochDay() - daysAgo,
            journey = saved.journey.copy(ticked = saved.journey.ticked + Journey.ASSUMED_ON_ARRIVAL),
        ),
    )

    fun toggleStep(id: String) = commit(saved.copy(journey = saved.journey.toggle(id)))

    fun open(challengeId: String) {
        openChallenge = challengeId
        expected = null
        actual = null
        justEarned = null
    }

    fun closeChallenge() {
        openChallenge = null
        expected = null
        actual = null
        justEarned = null
    }

    fun rateExpected(rating: Int) { expected = rating }

    fun rateActual(rating: Int) { actual = rating }

    val canFinish: Boolean get() = expected != null && actual != null && openChallenge != null

    /**
     * Logs the hello. Both ratings are required, because a hello logged without them teaches the
     * person nothing and this app has exactly one thing to teach.
     */
    fun finishChallenge() {
        val id = openChallenge ?: return
        val before = expected ?: return
        val after = actual ?: return
        val alreadyDone = hellos.isDone(id)
        commit(
            saved.copy(
                hellos = saved.hellos.add(
                    Hello(challengeId = id, expected = before, actual = after, epochDay = today.toEpochDay()),
                ),
            ),
        )
        justEarned = if (alreadyDone) 0 else landed.model.Ladder.challenge(id)?.points ?: 0
    }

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
        tab = Tab.JOURNEY
    }

    fun ask(question: String) {
        reply = Guide.ask(question)
    }

    fun clearReply() { reply = null }
}
