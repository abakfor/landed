package landed.model

import kotlinx.serialization.Serializable

/** Why you moved. It decides which paperwork is yours. */
@Serializable
enum class Route(val label: String, val blurb: String) {
    STUDENT("Student", "You are here to study."),
    WORKER("Worker", "You are here for a job."),
}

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
 *
 * [source] is the official page. Everything the app says about a rule is a summary of that page,
 * and the app says so: it is guidance, not advice, and the page is what counts.
 */
data class Step(
    val id: String,
    val title: String,
    val summary: String,
    val stage: Stage,
    val dueAfterDays: Int? = null,
    val waitsFor: String? = null,
    val hard: Boolean = false,
    val routes: Set<Route> = setOf(Route.STUDENT, Route.WORKER),
    val why: String = "",
    val documents: List<String> = emptyList(),
    val howTo: List<String> = emptyList(),
    val sourceName: String = "",
    val source: String = "",
)

/**
 * [pressure] is the order Up next reads in: what you can still miss, then what is nearly here,
 * then what is simply waiting on you, then the diary, then what cannot be done yet.
 */
enum class DueState(val pressure: Int) {
    /** A real deadline, already passed. */
    LATE(0),

    /** Due within a week. */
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
 * The plan for one person: the steps their route asks for, pinned to the day they landed.
 *
 * Everything here is a pure function of (arrival, today, ticked ids), so the Journey tab has no
 * state of its own and the tests need no clock.
 */
class Journey(
    val route: Route,
    val country: String,
    val arrival: CalendarDay,
    val steps: List<Step>,
) {

    /** Day 1 is the day you landed. Before that the count runs the other way. */
    fun dayInCountry(today: CalendarDay): Int = arrival.daysUntil(today) + 1

    val arrivedYet: (CalendarDay) -> Boolean = { today -> today >= arrival }

    /** The line at the top of the Journey tab, which works before the flight as well as after. */
    fun headline(today: CalendarDay): String {
        val days = today.daysUntil(arrival)
        return when {
            days > 1 -> "$days days until you land"
            days == 1 -> "You land tomorrow"
            else -> "Day ${dayInCountry(today)} in the $country"
        }
    }

    fun dueDate(step: Step): CalendarDay? = step.dueAfterDays?.let { arrival.plusDays(it) }

    fun view(step: Step, today: CalendarDay, ticked: Set<String>): StepView {
        val due = dueDate(step)
        val done = step.id in ticked
        val state = when {
            done -> DueState.DONE
            due == null -> DueState.WAITING
            today.daysUntil(due) < 0 -> if (step.hard) DueState.LATE else DueState.OPEN
            today.daysUntil(due) <= DAYS_THAT_COUNT_AS_SOON -> DueState.SOON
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
        DueState.SOON -> when (val days = today.daysUntil(due!!)) {
            0 -> "today"
            1 -> "tomorrow"
            else -> "in $days days"
        }
        DueState.OPEN -> "when you can"
        DueState.SCHEDULED -> due!!.shortLabel()
    }

    /**
     * Up next: the three nearest unfinished steps.
     *
     * The order is [DueState.pressure]: a passed deadline, then whatever is nearly here, then the
     * suggestions that have drifted past their day, then the diary. A suggestion never crowds out
     * a deadline, and a deadline six weeks away never crowds out either.
     */
    fun upNext(today: CalendarDay, ticked: Set<String>, limit: Int = 3): List<StepView> =
        steps.asSequence()
            .map { view(it, today, ticked) }
            .filter { !it.done }
            .sortedWith(compareBy({ it.state.pressure }, { it.due?.toEpochDay() ?: Long.MAX_VALUE }))
            .take(limit)
            .toList()

    fun progress(ticked: Set<String>): List<StageProgress> = Stage.entries.map { stage ->
        val inStage = steps.filter { it.stage == stage }
        StageProgress(stage, inStage.count { it.id in ticked }, inStage.size)
    }

    fun doneCount(ticked: Set<String>): Int = steps.count { it.id in ticked }

    /** A step Letter Lens or Ask can point at, by id. */
    fun step(id: String): Step? = steps.firstOrNull { it.id == id }

    companion object {

        /** A week. Anything closer than this is worth a warmer badge than a date. */
        const val DAYS_THAT_COUNT_AS_SOON = 7

        /**
         * What having arrived already proves.
         *
         * You cannot be issued a student visa without the university's letter, nor fly from some
         * countries without the tuberculosis certificate, and nobody lands without their papers.
         * Presenting those as outstanding to somebody who is already here is just wrong, so
         * arriving ticks them. Setting up the eVisa account is not on this list: plenty of people
         * land without having done it, and it is the one that matters most.
         */
        val ASSUMED_ON_ARRIVAL = setOf("cas", "tb", "docs", "right_to_work")

        private val BOTH = setOf(Route.STUDENT, Route.WORKER)
        private val STUDENT_ONLY = setOf(Route.STUDENT)
        private val WORKER_ONLY = setOf(Route.WORKER)

        /**
         * The United Kingdom pack.
         *
         * A second country is a second list like this one and nothing else: the planner, the
         * badges and every screen are already general.
         */
        val UNITED_KINGDOM: List<Step> = listOf(
            Step(
                id = "evisa",
                title = "Set up your eVisa account",
                summary = "See and prove your status online",
                stage = Stage.BEFORE_YOU_FLY,
                dueAfterDays = -14,
                hard = true,
                why = "Your immigration status is online now, not on a card. Landlords, employers and the border all check it through this account, and the day you need it is always a day you are in a hurry.",
                documents = listOf("Passport", "Your visa decision letter or email", "A phone that can scan the passport chip"),
                howTo = listOf(
                    "Create a UKVI account with the same passport you applied with.",
                    "Link it to your immigration status and check every detail against the passport.",
                    "Generate one share code now, just to see that it works.",
                ),
                sourceName = "gov.uk — UKVI account and eVisa",
                source = "https://www.gov.uk/evisa",
            ),
            Step(
                id = "cas",
                title = "Accept your place and keep the CAS letter",
                summary = "The university reference your visa rests on",
                stage = Stage.BEFORE_YOU_FLY,
                dueAfterDays = -21,
                hard = true,
                routes = STUDENT_ONLY,
                why = "The CAS number is what your student visa was granted against. Enrolment, council tax exemption and any visa question later all trace back to it.",
                documents = listOf("Offer letter", "CAS statement"),
                howTo = listOf("Accept the offer.", "Save the CAS statement as a file and a photo.", "Check your name matches your passport exactly."),
                sourceName = "gov.uk — Student visa",
                source = "https://www.gov.uk/student-visa",
            ),
            Step(
                id = "right_to_work",
                title = "Get your right-to-work share code",
                summary = "What a UK employer has to see before your first day",
                stage = Stage.BEFORE_YOU_FLY,
                dueAfterDays = -7,
                hard = true,
                routes = WORKER_ONLY,
                why = "An employer cannot legally put you on payroll until they have checked your right to work. The check is a code you generate yourself, and it expires, so generate it close to the day they ask.",
                documents = listOf("UKVI account sign-in", "Passport"),
                howTo = listOf("Sign in to your UKVI account.", "Choose 'prove your right to work to an employer'.", "Send the code and your date of birth to HR."),
                sourceName = "gov.uk — Prove your right to work",
                source = "https://www.gov.uk/prove-right-to-work",
            ),
            Step(
                id = "tb",
                title = "Tuberculosis test certificate",
                summary = "Needed from some countries before you fly",
                stage = Stage.BEFORE_YOU_FLY,
                dueAfterDays = -30,
                hard = true,
                why = "If your country is on the list, a visa is refused without this certificate. It is only valid for six months, so it is one of the few things you can do too early.",
                documents = listOf("Passport", "The clinic's certificate"),
                howTo = listOf("Check whether your country is on the list.", "Book at a clinic the Home Office approves — no other clinic counts.", "Keep the certificate with your passport."),
                sourceName = "gov.uk — Tuberculosis tests for visa applicants",
                source = "https://www.gov.uk/tb-test-visa",
            ),
            Step(
                id = "docs",
                title = "Pack your key documents",
                summary = "Passport, visa decision, letters, award letters",
                stage = Stage.BEFORE_YOU_FLY,
                dueAfterDays = -2,
                why = "Every office you deal with in the first month asks for a document from a different one of them. Carrying the set is cheaper than going home for it.",
                documents = listOf("Passport", "Visa decision", "University or employer letter", "Proof of address from home", "Bank statements"),
                howTo = listOf("Put the originals in one folder in your hand luggage.", "Photograph all of them.", "Keep the photos somewhere you can reach without your laptop."),
                sourceName = "gov.uk — Coming to the UK",
                source = "https://www.gov.uk/browse/visas-immigration",
            ),
            Step(
                id = "sim",
                title = "Get a UK SIM card",
                summary = "A UK number unlocks almost everything else",
                stage = Stage.FIRST_DAYS,
                dueAfterDays = 2,
                why = "Banks, the NHS and your university all want to text you a code. Until you have a UK number you are locked out of the things that need one.",
                documents = listOf("Passport, for some providers"),
                howTo = listOf("A pay-as-you-go SIM from a supermarket is enough to start.", "Switch to a contract once you have a bank account."),
                sourceName = "Ofcom — switching and mobile advice",
                source = "https://www.ofcom.org.uk/phones-and-broadband",
            ),
            Step(
                id = "enrol",
                title = "Enrol at your university",
                summary = "Brings the student letters you will need",
                stage = Stage.FIRST_DAYS,
                dueAfterDays = 5,
                hard = true,
                routes = STUDENT_ONLY,
                why = "Enrolment is a visa condition and it is also the source of the letters that open a bank account and remove a council tax bill.",
                documents = listOf("Passport and visa", "CAS", "Qualification certificates"),
                howTo = listOf("Enrol at the time your department gives you.", "Ask the same day for a bank letter and a council tax exemption certificate."),
                sourceName = "UKCISA — new students",
                source = "https://www.ukcisa.org.uk/",
            ),
            Step(
                id = "adviser",
                title = "Find your international student adviser",
                summary = "Free, trained, and they have heard it before",
                stage = Stage.FIRST_DAYS,
                dueAfterDays = 7,
                routes = STUDENT_ONLY,
                why = "Every university has one, almost nobody visits in their first term, and they answer exactly the questions this app cannot: your visa, your particular letter, your particular mess. Knowing where their office is before you need it is the whole step.",
                documents = listOf("Nothing"),
                howTo = listOf(
                    "Find the international student office on your university site.",
                    "Note the drop-in hours somewhere you will find them again.",
                    "If you already have a question, go now rather than waiting until it is urgent.",
                ),
                sourceName = "UKCISA — student advice",
                source = "https://www.ukcisa.org.uk/",
            ),
            Step(
                id = "payroll",
                title = "Give your employer your payroll details",
                summary = "Starter checklist, bank details, right-to-work code",
                stage = Stage.FIRST_DAYS,
                dueAfterDays = 5,
                routes = WORKER_ONLY,
                why = "Getting the starter checklist right is what stops HMRC putting you on an emergency tax code and taking too much from your first payslips.",
                documents = listOf("Right-to-work share code", "Bank account details", "National Insurance number, if you have one"),
                howTo = listOf("Fill in the starter checklist honestly — especially whether this is your only job.", "Check your first payslip against the tax code you expected."),
                sourceName = "gov.uk — Starting a new job",
                source = "https://www.gov.uk/new-employee",
            ),
            Step(
                id = "bank",
                title = "Open a UK bank account",
                summary = "For rent, wages and card payments",
                stage = Stage.FIRST_MONTH,
                dueAfterDays = 12,
                why = "Rent, wages and most bills assume a UK account. App-only banks accept fewer documents and open in a day, which is often the fastest way through.",
                documents = listOf("Passport", "Visa or share code", "A letter with your UK address from your university or employer"),
                howTo = listOf("Try an app-only bank first if a letter is slow to arrive.", "Keep the account open even if you later move to another."),
                sourceName = "MoneyHelper — bank accounts",
                source = "https://www.moneyhelper.org.uk/en/everyday-money/banking",
            ),
            Step(
                id = "gp",
                title = "Register with a GP",
                summary = "Free. No proof of address needed.",
                stage = Stage.FIRST_MONTH,
                dueAfterDays = 14,
                why = "A GP is the door to the whole health service, and registering takes days. Do it while you are well: being ill and unregistered is a bad combination in a new country.",
                documents = listOf("Nothing is strictly required — not even proof of address"),
                howTo = listOf("Find a practice near where you live.", "Fill in the GMS1 form.", "If you are refused for lack of documents, say that NHS England does not require them."),
                sourceName = "NHS — how to register with a GP surgery",
                source = "https://www.nhs.uk/nhs-services/gps/how-to-register-with-a-gp-surgery/",
            ),
            Step(
                id = "ctax",
                title = "Council tax student exemption",
                summary = "Ask the university for a certificate, send it to the council",
                stage = Stage.FIRST_MONTH,
                dueAfterDays = 25,
                hard = true,
                routes = STUDENT_ONLY,
                why = "Full-time students are exempt, but the council does not know you exist until you tell them. Bills keep arriving, and unpaid council tax escalates quickly.",
                documents = listOf("Council tax exemption certificate from your university", "Your tenancy agreement"),
                howTo = listOf("Ask the university for the certificate.", "Send it to the council for your address.", "Keep the confirmation."),
                sourceName = "gov.uk — Council tax discounts",
                source = "https://www.gov.uk/council-tax/discounts-for-full-time-students",
            ),
            Step(
                id = "ctax_worker",
                title = "Register for council tax",
                summary = "Tell the council you have moved in",
                stage = Stage.FIRST_MONTH,
                dueAfterDays = 25,
                hard = true,
                routes = WORKER_ONLY,
                why = "Council tax is yours from the day you move in, not from the day they find you. Registering late means a backdated bill arriving in one piece.",
                documents = listOf("Tenancy agreement", "Move-in date"),
                howTo = listOf("Find your council from your postcode.", "Register and set up a direct debit over ten months.", "Ask about a single-person discount if you live alone."),
                sourceName = "gov.uk — Council tax",
                source = "https://www.gov.uk/council-tax",
            ),
            Step(
                id = "brp",
                title = "Check your status shows the right details",
                summary = "Fix mistakes early, not at a border",
                stage = Stage.FIRST_MONTH,
                dueAfterDays = 21,
                hard = true,
                why = "A wrong date or a misspelled name in your online status is a small job now and a serious problem at a border or a right-to-rent check.",
                documents = listOf("UKVI account", "Passport"),
                howTo = listOf("Sign in and read every field against your passport.", "Report any error through the account immediately."),
                sourceName = "gov.uk — Report a problem with your eVisa",
                source = "https://www.gov.uk/evisa",
            ),
            Step(
                id = "ni",
                title = "National Insurance number",
                summary = "Needed when you start a job",
                stage = Stage.FIRST_MONTH,
                waitsFor = "unlocks with a job",
                why = "It is the number your tax and pension are recorded against. You can start work before it arrives — tell your employer it is on its way.",
                documents = listOf("Passport", "Visa or share code", "UK address"),
                howTo = listOf("Apply online.", "Keep the reference.", "Give the number to your employer when it arrives."),
                sourceName = "gov.uk — Apply for a National Insurance number",
                source = "https://www.gov.uk/apply-national-insurance-number",
            ),
            Step(
                id = "tax_code",
                title = "Check your tax code",
                summary = "Emergency codes take too much and are easy to fix",
                stage = Stage.FIRST_MONTH,
                dueAfterDays = 35,
                routes = WORKER_ONLY,
                why = "New arrivals are routinely put on an emergency tax code. It is refundable, but only if somebody notices, and that somebody is you.",
                documents = listOf("Your payslip", "Personal tax account"),
                howTo = listOf("Compare the code on your payslip with your tax account.", "Tell HMRC if it is wrong — they correct it and refund through payroll."),
                sourceName = "gov.uk — Tax codes",
                source = "https://www.gov.uk/tax-codes",
            ),
            Step(
                id = "travel",
                title = "Student travel card",
                summary = "A third off trains and buses",
                stage = Stage.FIRST_MONTH,
                dueAfterDays = 30,
                routes = STUDENT_ONLY,
                why = "If you travel at all, it pays for itself in a few journeys, and most people only discover it in their second year.",
                documents = listOf("Student status", "A photo"),
                howTo = listOf("Get a 16-25 railcard, and the student photocard for local transport."),
                sourceName = "National Rail — 16-25 Railcard",
                source = "https://www.railcard.co.uk/",
            ),
            Step(
                id = "pension",
                title = "Check you were enrolled in a pension",
                summary = "Your employer must, above a salary threshold",
                stage = Stage.SETTLING_IN,
                dueAfterDays = 60,
                routes = WORKER_ONLY,
                why = "Automatic enrolment means your employer pays in alongside you. Opting out is giving up money, and some people opt out by accident.",
                documents = listOf("Payslip", "Pension provider letter"),
                howTo = listOf("Look for the pension line on your payslip.", "Ask HR which scheme and what they contribute."),
                sourceName = "gov.uk — Workplace pensions",
                source = "https://www.gov.uk/workplace-pensions",
            ),
            Step(
                id = "dentist",
                title = "Find an NHS dentist",
                summary = "Waiting lists are long, so join one early",
                stage = Stage.SETTLING_IN,
                dueAfterDays = 60,
                why = "NHS dental places are scarce. Joining a list while nothing hurts is the only version of this that works.",
                documents = listOf("Nothing, usually"),
                howTo = listOf("Search for practices taking NHS patients.", "Join a waiting list even if it is long.", "Ask about the Low Income Scheme if cost is a problem."),
                sourceName = "NHS — find a dentist",
                source = "https://www.nhs.uk/service-search/find-a-dentist",
            ),
            Step(
                id = "contents",
                title = "Insure your things",
                summary = "Laptops and phones, not the building",
                stage = Stage.SETTLING_IN,
                dueAfterDays = 45,
                why = "A stolen laptop in your first term is the kind of expense that derails a year. Contents cover is usually a few pounds a month.",
                documents = listOf("Tenancy agreement", "A list of what you own and what it cost"),
                howTo = listOf("Check whether your tenancy already includes cover.", "Insure the laptop and the phone, at minimum."),
                sourceName = "MoneyHelper — contents insurance",
                source = "https://www.moneyhelper.org.uk/en/everyday-money/insurance",
            ),
            Step(
                id = "renew",
                title = "Diary your visa expiry",
                summary = "Renewals start months before the date",
                stage = Stage.SETTLING_IN,
                dueAfterDays = 90,
                hard = true,
                why = "Overstaying by even a day has consequences that last years. Applications take weeks, and the time to start is long before the date on the visa.",
                documents = listOf("Visa decision", "UKVI account"),
                howTo = listOf("Put the expiry date in your calendar.", "Put a second reminder three months before it.", "Read the renewal route for your visa now, so it holds no surprises."),
                sourceName = "gov.uk — Visas and immigration",
                source = "https://www.gov.uk/browse/visas-immigration",
            ),
        )

        /** The plan for one route: the United Kingdom pack, filtered to what is yours. */
        fun forRoute(route: Route, arrival: CalendarDay): Journey = Journey(
            route = route,
            country = "United Kingdom",
            arrival = arrival,
            steps = UNITED_KINGDOM.filter { route in it.routes },
        )
    }
}

/** What the app remembers about the paperwork: the ids you have ticked. */
@Serializable
data class JourneyProgress(val ticked: Set<String> = emptySet()) {
    fun toggle(id: String): JourneyProgress =
        if (id in ticked) copy(ticked = ticked - id) else copy(ticked = ticked + id)
}
