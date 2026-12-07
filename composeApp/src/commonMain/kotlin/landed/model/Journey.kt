package landed.model

import kotlinx.serialization.Serializable

/** The four stretches of a move, in the order they happen. */
enum class Stage(val label: String) {
    BEFORE_YOU_FLY("Before you fly"),
    FIRST_DAYS("First days"),
    FIRST_MONTH("First month"),
    SETTLING_IN("Settling in"),
}

/**
 * One piece of paperwork.
 *
 * [dueAfterDays] counts from the day you arrived; a step with none is one that waits on
 * something else happening, and says so in [waitsFor].
 */
data class Step(
    val id: String,
    val title: String,
    val summary: String,
    val stage: Stage,
    val dueAfterDays: Int? = null,
    val waitsFor: String? = null,
)

enum class DueState { DONE, LATE, SOON, SCHEDULED, WAITING }

/** A step as the Journey tab draws it: the facts plus the badge the deadline earns. */
data class StepView(
    val step: Step,
    val done: Boolean,
    val state: DueState,
    val badge: String,
    val due: CalendarDay?,
)

/** How far through a stage you are. */
data class StageProgress(val stage: Stage, val done: Int, val total: Int) {
    val complete: Boolean get() = total > 0 && done == total
    val started: Boolean get() = done > 0
}

/**
 * The plan for one person: the steps their visa route asks for, pinned to the day they landed.
 *
 * Everything here is a pure function of (arrival, today, ticked ids), so the Journey tab has no
 * state of its own and the tests need no clock.
 */
class Journey(
    val route: String,
    val country: String,
    val arrival: CalendarDay,
    val steps: List<Step>,
) {

    fun dayInCountry(today: CalendarDay): Int = arrival.daysUntil(today) + 1

    fun dueDate(step: Step): CalendarDay? = step.dueAfterDays?.let { arrival.plusDays(it) }

    fun view(step: Step, today: CalendarDay, ticked: Set<String>): StepView {
        val due = dueDate(step)
        val done = step.id in ticked
        val state = when {
            done -> DueState.DONE
            due == null -> DueState.WAITING
            today.daysUntil(due) < 0 -> DueState.LATE
            today.daysUntil(due) <= 2 -> DueState.SOON
            else -> DueState.SCHEDULED
        }
        return StepView(step, done, state, badgeFor(state, due, today, step), due)
    }

    private fun badgeFor(
        state: DueState,
        due: CalendarDay?,
        today: CalendarDay,
        step: Step,
    ): String = when (state) {
        DueState.DONE -> "done"
        DueState.WAITING -> step.waitsFor ?: "later"
        DueState.LATE -> {
            val late = -today.daysUntil(due!!)
            if (late == 1) "1 day late" else "$late days late"
        }
        DueState.SOON -> when (today.daysUntil(due!!)) {
            0 -> "today"
            1 -> "tomorrow"
            else -> "in ${today.daysUntil(due)} days"
        }
        DueState.SCHEDULED -> due!!.shortLabel()
    }

    /** Up next: what is late or close, soonest first, and never anything already ticked. */
    fun upNext(today: CalendarDay, ticked: Set<String>, limit: Int = 3): List<StepView> =
        steps.asSequence()
            .map { view(it, today, ticked) }
            .filter { !it.done }
            .sortedBy { it.due?.toEpochDay() ?: Long.MAX_VALUE }
            .take(limit)
            .toList()

    fun progress(ticked: Set<String>): List<StageProgress> = Stage.entries.map { stage ->
        val inStage = steps.filter { it.stage == stage }
        StageProgress(stage, inStage.count { it.id in ticked }, inStage.size)
    }

    fun doneCount(ticked: Set<String>): Int = steps.count { it.id in ticked }

    /** A step Letter Lens can point at, by the id it worked out from the letter. */
    fun step(id: String): Step? = steps.firstOrNull { it.id == id }

    companion object {
        /**
         * The student route into the United Kingdom.
         *
         * Sixteen steps, in the order a person actually meets them. The wording is deliberately
         * plain: this is what the app is for.
         */
        fun studentUk(arrival: CalendarDay): Journey = Journey(
            route = "Student",
            country = "United Kingdom",
            arrival = arrival,
            steps = listOf(
                Step("evisa", "Set up your eVisa account", "See and prove your status online", Stage.BEFORE_YOU_FLY, -14),
                Step("cas", "Accept your place and keep the CAS letter", "The university reference your visa rests on", Stage.BEFORE_YOU_FLY, -21),
                Step("docs", "Pack your key documents", "Passport, visa decision, CAS, award letters", Stage.BEFORE_YOU_FLY, -2),
                Step("tb", "Tuberculosis test certificate", "Needed from some countries before you fly", Stage.BEFORE_YOU_FLY, -30),
                Step("sim", "Get a UK SIM card", "A UK number unlocks almost everything else", Stage.FIRST_DAYS, 2),
                Step("enrol", "Enrol at your university", "Brings the student letters you will need", Stage.FIRST_DAYS, 5),
                Step("gp", "Register with a GP", "Free. No proof of address needed.", Stage.FIRST_MONTH, 14),
                Step("bank", "Open a UK bank account", "For rent, wages and card payments", Stage.FIRST_MONTH, 12),
                Step("ctax", "Council tax student exemption", "Ask the university for a certificate, send it to the council", Stage.FIRST_MONTH, 25),
                Step("brp", "Check your eVisa shows the right status", "Fix mistakes early, not at the border", Stage.FIRST_MONTH, 21),
                Step("ni", "National Insurance number", "Needed when you start a job", Stage.FIRST_MONTH, null, "unlocks with a job"),
                Step("travel", "Student travel card", "A third off trains and buses", Stage.FIRST_MONTH, 30),
                Step("dentist", "Find an NHS dentist", "Waiting lists are long, so join one early", Stage.SETTLING_IN, 60),
                Step("contents", "Insure your things", "Laptops and phones, not the building", Stage.SETTLING_IN, 45),
                Step("tax", "Check you are not overpaying tax", "Students on part-time work often are", Stage.SETTLING_IN, null, "unlocks with a job"),
                Step("renew", "Diary your visa expiry", "Renewals start months before the date", Stage.SETTLING_IN, 90),
            ),
        )
    }
}

/** What the app remembers about the paperwork: the ids you have ticked. */
@Serializable
data class JourneyProgress(val ticked: Set<String> = emptySet()) {
    fun toggle(id: String): JourneyProgress =
        if (id in ticked) copy(ticked = ticked - id) else copy(ticked = ticked + id)
}
