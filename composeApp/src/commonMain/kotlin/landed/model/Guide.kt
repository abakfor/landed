package landed.model

/** One entry in the shipped guide: a question people ask, and the answer in plain words. */
data class GuideEntry(
    val question: String,
    val keywords: List<String>,
    val answer: String,
    val stepId: String? = null,
)

/** A question put to the guide, and what came back. */
data class GuideReply(val question: String, val answer: String, val stepId: String?, val matched: Boolean)

/**
 * The Ask tab: a guide that ships inside the app and answers without a network.
 *
 * It is a search, not a chatbot, and the app says so on screen. The reason is not modesty: an
 * answer about your visa has to be the same answer tomorrow, on a train, with no signal, and it
 * must never be invented.
 */
object Guide {

    private val STOP_WORDS = setOf(
        "a", "an", "the", "i", "my", "me", "do", "does", "how", "what", "when", "where", "to",
        "is", "are", "can", "should", "of", "in", "on", "for", "and", "it", "this", "that",
        "if", "be", "with", "about", "get", "got", "need", "have", "has", "will", "am", "at",
    )

    val entries: List<GuideEntry> = listOf(
        GuideEntry(
            question = "What should I do next?",
            keywords = listOf("next", "now", "first", "priority", "order"),
            answer = "Open the Journey tab. It is sorted so the thing you can still miss is at the top: anything late first, then whatever is due within two days.",
        ),
        GuideEntry(
            question = "How do I see a doctor?",
            keywords = listOf("doctor", "gp", "ill", "sick", "nhs", "hospital", "medicine", "prescription"),
            answer = "Register with a GP, which is a local family doctor. It is free, you do not need proof of address, and you should do it before you are ill rather than after. For something urgent that is not an emergency, call 111. For an emergency, 999.",
            stepId = "gp",
        ),
        GuideEntry(
            question = "Do students pay council tax?",
            keywords = listOf("council", "tax", "exempt", "exemption", "bill", "rates"),
            answer = "Usually not. Full-time students are exempt, but the council keeps billing until you prove it. Ask your university for an exemption certificate and send it to the council. If a bill has already arrived, Letter Lens will read it for you.",
            stepId = "ctax",
        ),
        GuideEntry(
            question = "How do I open a bank account?",
            keywords = listOf("bank", "account", "money", "card", "sort", "salary", "wages"),
            answer = "You need proof of identity and usually a letter from your university with your address on it. Enrol first: that letter is what the bank is waiting for. App-only banks accept fewer documents and open faster.",
            stepId = "bank",
        ),
        GuideEntry(
            question = "What is a National Insurance number for?",
            keywords = listOf("national", "insurance", "ni", "number", "work", "job", "employ"),
            answer = "It is the number your tax and pension are recorded against, and you need one to be paid properly. You can start a job before it arrives: tell your employer it is on its way.",
            stepId = "ni",
        ),
        GuideEntry(
            question = "Someone called and said my visa will be cancelled",
            keywords = listOf("scam", "called", "phone", "cancelled", "fraud", "police", "arrest", "fine", "deport"),
            answer = "Hang up. This is the most common scam aimed at people who have just moved. No department cancels a visa by phone, and none asks for payment by transfer, gift card or crypto. Check your status yourself in your own UKVI account, then report the call to Action Fraud.",
            stepId = "evisa",
        ),
        GuideEntry(
            question = "How do I meet people here?",
            keywords = listOf("lonely", "alone", "friends", "people", "meet", "talk", "shy", "nobody", "homesick"),
            answer = "Open the Hellos tab. It is the other half of this app and the half nobody hands you a checklist for: one small hello at a time, in an order that starts almost unreasonably small. Loneliness after a move is not a character flaw, it is arithmetic — you left a hundred small daily contacts behind and have not replaced them yet.",
        ),
        GuideEntry(
            question = "Can I work on a student visa?",
            keywords = listOf("work", "job", "hours", "part", "time", "allowed", "earn"),
            answer = "Usually yes, with a limit on hours during term time, and the limit is printed on your visa decision. Going over it is treated seriously, so count the hours yourself rather than trusting an employer to.",
        ),
        GuideEntry(
            question = "What is an eVisa?",
            keywords = listOf("evisa", "status", "share", "code", "ukvi", "prove", "proof", "brp"),
            answer = "Your immigration status now lives in an online account rather than on a card. You prove it by signing in and generating a share code for a landlord or an employer. Set the account up before you need it: the day you need it is always a day you are in a hurry.",
            stepId = "evisa",
        ),
        GuideEntry(
            question = "How do I register with a dentist?",
            keywords = listOf("dentist", "dental", "teeth", "toothache"),
            answer = "NHS dentists are scarce and the waiting lists are long, so join one in your first weeks rather than when something hurts. Students get help with the cost through the NHS Low Income Scheme.",
            stepId = "dentist",
        ),
    )

    val suggested: List<String> = listOf(
        "What should I do next?",
        "How do I see a doctor?",
        "Do students pay council tax?",
        "How do I meet people here?",
        "Someone called and said my visa will be cancelled",
    )

    private fun tokens(text: String): List<String> =
        text.lowercase()
            .split(Regex("[^a-z0-9]+"))
            .filter { it.length > 1 && it !in STOP_WORDS }

    /**
     * Scores every entry against the question and returns the best, or an honest miss.
     *
     * A keyword hit is worth more than a word that merely appears in the entry's own question,
     * and the whole question matching exactly beats everything.
     */
    fun ask(question: String): GuideReply {
        val asked = tokens(question)
        if (asked.isEmpty()) return miss(question)

        var best: GuideEntry? = null
        var bestScore = 0
        for (entry in entries) {
            if (entry.question.equals(question.trim(), ignoreCase = true)) {
                return GuideReply(entry.question, entry.answer, entry.stepId, matched = true)
            }
            val keywordHits = asked.count { word -> entry.keywords.any { it.startsWith(word) || word.startsWith(it) } }
            val questionWords = tokens(entry.question)
            val questionHits = asked.count { it in questionWords }
            val score = keywordHits * 3 + questionHits
            if (score > bestScore) {
                bestScore = score
                best = entry
            }
        }
        val found = best
        return if (found != null && bestScore >= 3) {
            GuideReply(found.question, found.answer, found.stepId, matched = true)
        } else {
            miss(question)
        }
    }

    private fun miss(question: String): GuideReply = GuideReply(
        question = question,
        answer = "The guide in this app does not cover that one, and it will not guess at an " +
            "answer about your status. Your university's international student adviser answers " +
            "exactly this kind of question, free, and has heard it before.",
        stepId = null,
        matched = false,
    )
}
