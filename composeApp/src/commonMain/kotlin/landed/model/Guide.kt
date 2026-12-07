package landed.model

import kotlin.math.ln

/** One entry in the shipped guide: a question people ask, and the answer in plain words. */
data class GuideEntry(
    val question: String,
    val keywords: List<String>,
    val answer: String,
    val stepId: String? = null,
) {
    /** What the search actually reads. */
    val text: String get() = question + " " + keywords.joinToString(" ") + " " + answer
}

/** A question put to the guide, and what came back. */
data class GuideReply(
    val question: String,
    val answer: String,
    val stepId: String?,
    val matched: Boolean,
    /** A line about this person's own plan, when the question touches a step they have. */
    val fromYourPlan: String? = null,
)

/**
 * The Ask tab: a guide that ships inside the app and answers with no network.
 *
 * It is a search, not a chatbot, and the app says so on screen. The reason is not modesty: an
 * answer about somebody's visa has to be the same answer tomorrow, on a train, with no signal,
 * and it must never be invented.
 *
 * The ranking is Okapi BM25 over the entries, with a small synonym table in front of it, because
 * the word a newcomer reaches for is almost never the word the system uses — they ask for a
 * doctor and the country calls it a GP.
 */
object Guide {

    private val STOP_WORDS = setOf(
        "a", "an", "the", "i", "my", "me", "do", "does", "how", "what", "when", "where", "to",
        "is", "are", "can", "should", "of", "in", "on", "for", "and", "it", "this", "that",
        "if", "be", "with", "about", "get", "got", "need", "have", "has", "will", "am", "at",
        "you", "your", "they", "them", "there", "here", "from", "but", "so", "any", "all",
    )

    /** The word people arrive with, mapped to the word this country uses. */
    private val SYNONYMS: Map<String, List<String>> = mapOf(
        "doctor" to listOf("gp", "surgery", "nhs"),
        "physician" to listOf("gp", "nhs"),
        "hospital" to listOf("nhs", "gp"),
        "brp" to listOf("evisa", "status", "share", "code"),
        "card" to listOf("evisa", "bank"),
        "tube" to listOf("transport", "travel", "railcard"),
        "metro" to listOf("transport", "travel"),
        "subway" to listOf("transport", "travel"),
        "rent" to listOf("council", "tax", "landlord"),
        "flat" to listOf("council", "tax", "landlord"),
        "lonely" to listOf("alone", "friends", "people", "hellos"),
        "lonely." to listOf("alone", "friends"),
        "shy" to listOf("alone", "friends", "people", "hellos"),
        "introvert" to listOf("alone", "friends", "people", "hellos"),
        "insurance" to listOf("nhs", "contents"),
        "money" to listOf("bank", "account"),
        "salary" to listOf("work", "job", "tax", "payslip"),
        "wages" to listOf("work", "job", "tax", "payslip"),
        "fine" to listOf("scam", "fraud", "police"),
        "arrested" to listOf("scam", "fraud", "police"),
        "nino" to listOf("national", "insurance", "ni"),
    )

    val entries: List<GuideEntry> = listOf(
        GuideEntry(
            question = "What should I do next?",
            keywords = listOf("next", "now", "first", "priority", "order", "todo"),
            answer = "Your Journey tab is sorted so the thing you can still miss is at the top: anything past a real deadline first, then whatever is due within a week.",
        ),
        GuideEntry(
            question = "How do I see a doctor?",
            keywords = listOf("doctor", "gp", "ill", "sick", "nhs", "hospital", "medicine", "prescription", "surgery"),
            answer = "Register with a GP, which is a local family doctor. It is free, you do not need proof of address, and you should do it before you are ill rather than after. For something urgent that is not an emergency, call 111. For an emergency, 999.",
            stepId = "gp",
        ),
        GuideEntry(
            question = "Do students pay council tax?",
            keywords = listOf("council", "tax", "exempt", "exemption", "bill", "rates", "landlord"),
            answer = "Full-time students are usually exempt, but the council keeps billing until you prove it. Ask your university for an exemption certificate and send it to the council. If a bill has already arrived, Letter Lens will read it for you.",
            stepId = "ctax",
        ),
        GuideEntry(
            question = "How do I open a bank account?",
            keywords = listOf("bank", "account", "money", "card", "sort", "salary", "wages", "transfer"),
            answer = "You need proof of identity and usually a letter from your university or employer with your address on it. Enrol or start work first: that letter is what the bank is waiting for. App-only banks accept fewer documents and open faster.",
            stepId = "bank",
        ),
        GuideEntry(
            question = "What is a National Insurance number for?",
            keywords = listOf("national", "insurance", "ni", "number", "work", "job", "employ", "payslip"),
            answer = "It is the number your tax and pension are recorded against, and you need one to be paid properly. You can start a job before it arrives: tell your employer it is on its way.",
            stepId = "ni",
        ),
        GuideEntry(
            question = "Someone called and said my visa will be cancelled",
            keywords = listOf("scam", "called", "phone", "cancelled", "fraud", "police", "arrest", "fine", "deport", "immediately"),
            answer = "Hang up. This is the most common scam aimed at people who have just moved. No department cancels a visa by phone, and none asks for payment by transfer, gift card or crypto. Check your status yourself in your own UKVI account, then report the call to Action Fraud on 0300 123 2040.",
            stepId = "evisa",
        ),
        GuideEntry(
            question = "How do I meet people here?",
            keywords = listOf("lonely", "alone", "friends", "people", "meet", "talk", "shy", "nobody", "homesick", "hellos", "introvert"),
            answer = "Open the Hellos tab. It is the other half of this app and the half nobody hands you a checklist for: one small hello at a time, starting almost unreasonably small. Loneliness after a move is not a character flaw, it is arithmetic — you left a hundred small daily contacts behind and have not replaced them yet.",
        ),
        GuideEntry(
            question = "Can I work on a student visa?",
            keywords = listOf("work", "job", "hours", "part", "time", "allowed", "earn", "student"),
            answer = "Usually yes, with a limit on hours during term time, and the limit is printed on your visa decision. Going over it is treated seriously, so count the hours yourself rather than trusting an employer to.",
        ),
        GuideEntry(
            question = "What is an eVisa?",
            keywords = listOf("evisa", "status", "share", "code", "ukvi", "prove", "proof", "brp", "biometric"),
            answer = "Your immigration status now lives in an online account rather than on a card. You prove it by signing in and generating a share code for a landlord or an employer. Set the account up before you need it: the day you need it is always a day you are in a hurry.",
            stepId = "evisa",
        ),
        GuideEntry(
            question = "How do I register with a dentist?",
            keywords = listOf("dentist", "dental", "teeth", "toothache"),
            answer = "NHS dentists are scarce and the waiting lists are long, so join one in your first weeks rather than when something hurts. Students and people on low incomes get help with the cost through the NHS Low Income Scheme.",
            stepId = "dentist",
        ),
        GuideEntry(
            question = "Why is my first payslip so small?",
            keywords = listOf("tax", "code", "emergency", "payslip", "hmrc", "paye", "deducted", "salary"),
            answer = "New arrivals are often put on an emergency tax code, which takes too much. It is refundable: check the code on your payslip against your personal tax account and tell HMRC if it is wrong. They correct it through your payroll.",
            stepId = "tax_code",
        ),
        GuideEntry(
            question = "How do I get cheaper travel?",
            keywords = listOf("travel", "train", "bus", "railcard", "transport", "tube", "cheap", "discount"),
            answer = "A 16-25 railcard takes a third off train fares and pays for itself quickly. Local transport usually has its own student or young-person photocard on top of that.",
            stepId = "travel",
        ),
    )

    val suggested: List<String> = listOf(
        "What should I do next?",
        "How do I see a doctor?",
        "Do students pay council tax?",
        "How do I meet people here?",
        "Someone called and said my visa will be cancelled",
    )

    // --- the search ---------------------------------------------------------

    private fun tokenise(text: String): List<String> =
        text.lowercase()
            .split(Regex("[^a-z0-9]+"))
            .filter { it.length > 1 && it !in STOP_WORDS }

    /** The question's own words, plus the words this country would have used. */
    internal fun expand(question: String): List<String> {
        val asked = tokenise(question)
        return asked + asked.flatMap { SYNONYMS[it].orEmpty() }
    }

    private val documents: List<List<String>> = entries.map { tokenise(it.text) }
    private val averageLength: Double =
        if (documents.isEmpty()) 0.0 else documents.sumOf { it.size }.toDouble() / documents.size

    private const val K1 = 1.5
    private const val B = 0.75

    private fun documentFrequency(term: String): Int = documents.count { term in it }

    /**
     * Okapi BM25.
     *
     * Term frequency saturates, so an entry does not win by repeating a word, and a rare word
     * counts for more than a common one — which is what makes "dentist" find the dentist entry
     * while "how" finds nothing.
     */
    internal fun score(question: String): List<Pair<GuideEntry, Double>> {
        val terms = expand(question)
        if (terms.isEmpty()) return emptyList()
        val total = documents.size
        return entries.mapIndexed { index, entry ->
            val document = documents[index]
            val length = document.size.toDouble()
            var score = 0.0
            for (term in terms.distinct()) {
                val frequency = document.count { it == term }.toDouble()
                if (frequency == 0.0) continue
                val df = documentFrequency(term)
                val idf = ln(1 + (total - df + 0.5) / (df + 0.5))
                score += idf * (frequency * (K1 + 1)) /
                    (frequency + K1 * (1 - B + B * length / averageLength))
            }
            entry to score
        }.sortedByDescending { it.second }
    }

    /** Below this, the guide would be guessing, and it would rather say so. */
    private const val ENOUGH = 0.6

    /**
     * Answers from the guide, and from this person's own plan where the question touches it.
     *
     * [journey] is optional so the search can be tested on its own.
     */
    fun ask(
        question: String,
        journey: Journey? = null,
        today: CalendarDay? = null,
        ticked: Set<String> = emptySet(),
    ): GuideReply {
        if (question.isBlank()) return miss(question)

        if (asksWhatIsNext(question) && journey != null && today != null) {
            return GuideReply(
                question = question,
                answer = whatIsNext(journey, today, ticked),
                stepId = journey.upNext(today, ticked, limit = 1).firstOrNull()?.step?.id,
                matched = true,
            )
        }

        val best = score(question).firstOrNull() ?: return miss(question)
        if (best.second < ENOUGH) return miss(question)
        val entry = best.first
        return GuideReply(
            question = entry.question,
            answer = entry.answer,
            stepId = entry.stepId,
            matched = true,
            fromYourPlan = entry.stepId?.let { planLine(it, journey, today, ticked) },
        )
    }

    private fun asksWhatIsNext(question: String): Boolean {
        val words = tokenise(question).toSet()
        return "next" in words || ("now" in words && words.size <= 3) || "priority" in words
    }

    private fun whatIsNext(journey: Journey, today: CalendarDay, ticked: Set<String>): String {
        val next = journey.upNext(today, ticked)
        if (next.isEmpty()) return "Nothing is outstanding. Every step in your plan is ticked."
        return "Here is what is next in your plan:\n" +
            next.mapIndexed { index, view -> "${index + 1}. ${view.step.title} (${view.badge})" }
                .joinToString("\n")
    }

    /** "In your plan: in 2 days" — the answer, told about this person rather than in general. */
    private fun planLine(
        stepId: String,
        journey: Journey?,
        today: CalendarDay?,
        ticked: Set<String>,
    ): String? {
        if (journey == null || today == null) return null
        val step = journey.step(stepId) ?: return null
        val view = journey.view(step, today, ticked)
        return if (view.done) "In your plan: done." else "In your plan: ${view.badge}."
    }

    private fun miss(question: String): GuideReply = GuideReply(
        question = question,
        answer = "The guide in this app does not cover that one, and it will not guess at an " +
            "answer about your status. Try plainer words, or ask your university's " +
            "international student adviser — free, trained, and they have heard it before.",
        stepId = null,
        matched = false,
    )
}
