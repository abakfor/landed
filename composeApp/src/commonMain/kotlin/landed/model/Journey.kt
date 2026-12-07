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
 *
 * [hard] separates a date somebody else set — a council's payment date, a visa expiry — from the
 * app's own suggestion about when a thing is worth doing. Only a real deadline is allowed to go
 * red and say "late". Telling a person who has been in the country twelve days that they are
 * "10 days late" for buying a SIM card is how an app of this kind gets deleted.
 */
data class Step(
    val id: String,
    val title: String,
    val summary: String,
    val stage: Stage,
    val dueAfterDays: Int? = null,
    val waitsFor: String? = null,
    val hard: Boolean = false,
)

/**
 * [pressure] is the order Up next reads in: what you can still miss, then what is nearly here,
 * then what is simply waiting on you, then the diary, then what cannot be done yet.
 */
enum class DueState(val pressure: Int) {
    /** A real deadline, already passed. */
    LATE(0),

    /** Due within two days. */
    SOON(1),

    /** The app suggested a day and it has gone by. Still worth doing; not a failure. */
    OPEN(2),

    /** Dated, and not yet close. */
    SCHEDULED(3),

    /** Waiting on something else happening first. */
    WAITING(4),

    DONE(5),
}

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
            today.daysUntil(due) < 0 -> if (step.hard) DueState.LATE else DueState.OPEN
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
        DueState.OPEN -> "when you can"
        DueState.SCHEDULED -> due!!.shortLabel()
    }

    /**
     * Up next: a real deadline that has passed comes first, then everything else by date.
     *
     * The order is [DueState.pressure]: a passed deadline, then whatever is nearly here, then the
     * suggestions that have drifted past their day, then the diary. A suggestion never crowds out
     * a deadline, and a deadline six weeks away never crowds out either.
     */
    fun upNext(today: CalendarDay, ticked: Set<String>, limit: Int = 3): List<StepView> =
        steps.asSequence()
            .map { view(it, today, ticked) }
            .filter { !it.done }
            .sortedWith(
                compareBy({ it.state.pressure }, { it.due?.toEpochDay() ?: Long.MAX_VALUE }),
            )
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
         * What having arrived already proves.
         *
         * You cannot be issued a student visa without the university's letter, nor fly from some
         * countries without the tuberculosis certificate, and nobody lands without their papers.
         * Presenting those three as outstanding to somebody who is already here is just wrong,
         * so arriving ticks them. Setting up the eVisa account is not on this list: plenty of
         * people land without having done it, and it is the one that matters most.
         */
        val ASSUMED_ON_ARRIVAL = setOf("cas", "tb", "docs")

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
                Step("evisa", "Set up your eVisa account", "See and prove your status online", Stage.BEFORE_YOU_FLY, -14, hard = true),
                Step("cas", "Accept your place and keep the CAS letter", "The university reference your visa rests on", Stage.BEFORE_YOU_FLY, -21, hard = true),
                Step("docs", "Pack your key documents", "Passport, visa decision, CAS, award letters", Stage.BEFORE_YOU_FLY, -2),
                Step("tb", "Tuberculosis test certificate", "Needed from some countries before you fly", Stage.BEFORE_YOU_FLY, -30, hard = true),
                Step("sim", "Get a UK SIM card", "A UK number unlocks almost everything else", Stage.FIRST_DAYS, 2),
                Step("enrol", "Enrol at your university", "Brings the student letters you will need", Stage.FIRST_DAYS, 5, hard = true),
                Step("gp", "Register with a GP", "Free. No proof of address needed.", Stage.FIRST_MONTH, 14),
                Step("bank", "Open a UK bank account", "For rent, wages and card payments", Stage.FIRST_MONTH, 12),
                Step("ctax", "Council tax student exemption", "Ask the university for a certificate, send it to the council", Stage.FIRST_MONTH, 25, hard = true),
                Step("brp", "Check your eVisa shows the right status", "Fix mistakes early, not at the border", Stage.FIRST_MONTH, 21, hard = true),
                Step("ni", "National Insurance number", "Needed when you start a job", Stage.FIRST_MONTH, null, "unlocks with a job"),
                Step("travel", "Student travel card", "A third off trains and buses", Stage.FIRST_MONTH, 30),
                Step("dentist", "Find an NHS dentist", "Waiting lists are long, so join one early", Stage.SETTLING_IN, 60),
                Step("contents", "Insure your things", "Laptops and phones, not the building", Stage.SETTLING_IN, 45),
                Step("tax", "Check you are not overpaying tax", "Students on part-time work often are", Stage.SETTLING_IN, null, "unlocks with a job"),
                Step("renew", "Diary your visa expiry", "Renewals start months before the date", Stage.SETTLING_IN, 90, hard = true),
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
