package landed.model

/** The kinds of letter the shipped rules know, and the journey step each one belongs to. */
enum class LetterKind(val label: String, val stepId: String?) {
    COUNCIL_TAX("Council tax", "ctax"),
    HEALTH("Health and the NHS", "gp"),
    VISA("Visa and immigration", "evisa"),
    TAX("Tax and National Insurance", "ni"),
    BANK("Banking", "bank"),
    UNKNOWN("Not sure", null),
}

/**
 * What Letter Lens makes of a letter: the gist in plain words, the date that matters, the money
 * it mentions, and the step in your plan it belongs to.
 */
data class LetterReading(
    val kind: LetterKind,
    val plainWords: String,
    val whatToDo: List<String>,
    val deadline: CalendarDay?,
    val daysLeft: Int?,
    val amounts: List<String>,
    val stepId: String?,
    val scam: Boolean,
)

/**
 * Reads an official letter without sending it anywhere.
 *
 * This is rules, not a model: a dozen regular expressions and some keyword counting, all of it
 * shared Kotlin that runs the same on a phone with no signal as it does on a laptop. That is the
 * point — the letters people need explained are the ones they are least willing to upload.
 */
object LetterLens {

    /** Words that mark the date beside them as the one the letter is about. */
    private val DEADLINE_CUES = listOf(
        "due", "by ", "before", "deadline", "instalment", "installment", "no later than",
        "within", "expires", "expiry", "pay by", "reply by", "respond by", "appointment",
    )

    private val DATE_PATTERNS: List<Pair<Regex, (MatchResult) -> CalendarDay?>> = listOf(
        // 2026-12-18
        Regex("""(\d{4})-(\d{1,2})-(\d{1,2})""") to { m ->
            CalendarDay.of(m.groupValues[1].toInt(), m.groupValues[2].toInt(), m.groupValues[3].toInt())
        },
        // 18 December 2026 · 18th of Dec. 2026
        Regex("""(\d{1,2})(?:st|nd|rd|th)?\s+(?:of\s+)?([A-Za-z]{3,9})\.?,?\s+(\d{4})""") to { m ->
            CalendarDay.monthFromName(m.groupValues[2])?.let { month ->
                CalendarDay.of(m.groupValues[3].toInt(), month, m.groupValues[1].toInt())
            }
        },
        // December 18, 2026
        Regex("""([A-Za-z]{3,9})\.?\s+(\d{1,2})(?:st|nd|rd|th)?,?\s+(\d{4})""") to { m ->
            CalendarDay.monthFromName(m.groupValues[1])?.let { month ->
                CalendarDay.of(m.groupValues[3].toInt(), month, m.groupValues[2].toInt())
            }
        },
        // 18/12/2026 — day first, as the United Kingdom writes it
        Regex("""(\d{1,2})[/.](\d{1,2})[/.](\d{4})""") to { m ->
            CalendarDay.of(m.groupValues[3].toInt(), m.groupValues[2].toInt(), m.groupValues[1].toInt())
        },
    )

    private val AMOUNT = Regex("""£\s?\d{1,3}(?:,\d{3})*(?:\.\d{1,2})?|\d{1,3}(?:,\d{3})*(?:\.\d{2})?\s?(?:GBP|pounds)""", RegexOption.IGNORE_CASE)

    private val KEYWORDS: Map<LetterKind, List<String>> = mapOf(
        LetterKind.COUNCIL_TAX to listOf("council tax", "council", "band ", "instalment", "local authority", "exemption"),
        LetterKind.HEALTH to listOf("nhs", "gp ", "surgery", "patient", "vaccination", "dentist", "appointment", "clinic"),
        LetterKind.VISA to listOf("visa", "ukvi", "home office", "biometric", "evisa", "leave to remain", "immigration", "share code"),
        LetterKind.TAX to listOf("hmrc", "national insurance", "tax code", "paye", "self assessment", "p60", "p45", "revenue and customs"),
        LetterKind.BANK to listOf("sort code", "account number", "overdraft", "direct debit", "statement", "bank"),
    )

    /** Phrases that belong to a scam rather than to any real department. */
    private val SCAM_PHRASES = listOf(
        "will be cancelled", "will be deported", "press 1", "arrest", "warrant",
        "gift card", "bitcoin", "crypto", "do not tell", "transfer the money",
        "account has been suspended", "immediately to avoid", "within 24 hours",
        "verify your identity now", "pay a fine today",
    )

    fun datesIn(text: String): List<Pair<Int, CalendarDay>> {
        val found = mutableListOf<Pair<Int, CalendarDay>>()
        val claimed = mutableListOf<IntRange>()
        for ((pattern, build) in DATE_PATTERNS) {
            for (match in pattern.findAll(text)) {
                if (claimed.any { match.range.first in it }) continue
                val day = build(match) ?: continue
                claimed += match.range
                found += match.range.first to day
            }
        }
        return found.sortedBy { it.first }
    }

    fun amountsIn(text: String): List<String> =
        AMOUNT.findAll(text)
            .map { it.value.trim() }
            .distinct()
            .sortedByDescending { numericValue(it) }
            .toList()

    private fun numericValue(amount: String): Double =
        amount.filter { it.isDigit() || it == '.' }.toDoubleOrNull() ?: 0.0

    /**
     * The date the letter is actually asking about.
     *
     * A date with a deadline word just before it wins over one without. Among the candidates the
     * earliest one still ahead of [today] wins, because that is the one you can still miss.
     */
    fun deadlineIn(text: String, today: CalendarDay): CalendarDay? {
        val lower = text.lowercase()
        val dates = datesIn(text)
        if (dates.isEmpty()) return null
        val cued = dates.filter { (at, _) ->
            val window = lower.substring(maxOf(0, at - 60), at)
            DEADLINE_CUES.any { it in window }
        }
        val pool = (if (cued.isNotEmpty()) cued else dates).map { it.second }
        return pool.filter { it >= today }.minOrNull() ?: pool.maxOrNull()
    }

    fun classify(text: String): LetterKind {
        val lower = text.lowercase()
        val scores = KEYWORDS.mapValues { (_, words) ->
            words.sumOf { word ->
                val hits = lower.windowedCount(word)
                // A two-word phrase is far better evidence than a single common word.
                hits * (if (word.trim().contains(' ')) 3 else 1)
            }
        }
        val best = scores.maxByOrNull { it.value } ?: return LetterKind.UNKNOWN
        return if (best.value == 0) LetterKind.UNKNOWN else best.key
    }

    private fun String.windowedCount(needle: String): Int {
        if (needle.isEmpty()) return 0
        var from = 0
        var count = 0
        while (true) {
            val at = indexOf(needle, from)
            if (at < 0) return count
            count++
            from = at + needle.length
        }
    }

    fun looksLikeScam(text: String): Boolean {
        val lower = text.lowercase()
        return SCAM_PHRASES.count { it in lower } >= 1 &&
            (lower.contains("visa") || lower.contains("tax") || lower.contains("police") ||
                lower.contains("bank") || lower.contains("pay") || lower.contains("account"))
    }

    fun read(text: String, today: CalendarDay): LetterReading {
        if (text.isBlank()) {
            return LetterReading(
                kind = LetterKind.UNKNOWN,
                plainWords = "Nothing to read yet. Paste a letter, an email or a text message.",
                whatToDo = emptyList(),
                deadline = null,
                daysLeft = null,
                amounts = emptyList(),
                stepId = null,
                scam = false,
            )
        }
        if (looksLikeScam(text)) {
            return LetterReading(
                kind = LetterKind.VISA,
                plainWords = "This reads like a scam, not a letter from any department. Real " +
                    "departments write to you, give you weeks, and never ask for payment by " +
                    "gift card, transfer or crypto.",
                whatToDo = listOf(
                    "Do not reply, pay, or press any number.",
                    "Check your status yourself by signing in to your own UKVI account.",
                    "Report it to Action Fraud, and tell one person you know. Scams rely on you keeping it quiet.",
                ),
                deadline = null,
                daysLeft = null,
                amounts = amountsIn(text),
                stepId = "evisa",
                scam = true,
            )
        }
        val kind = classify(text)
        val deadline = deadlineIn(text, today)
        return LetterReading(
            kind = kind,
            plainWords = plainWordsFor(kind),
            whatToDo = whatToDoFor(kind),
            deadline = deadline,
            daysLeft = deadline?.let { today.daysUntil(it) },
            amounts = amountsIn(text),
            stepId = kind.stepId,
            scam = false,
        )
    }

    private fun plainWordsFor(kind: LetterKind): String = when (kind) {
        LetterKind.COUNCIL_TAX ->
            "This is about council tax, the tax your local council charges for your home. " +
                "Full-time students are usually exempt from it, but the exemption is not automatic: " +
                "the council keeps billing until you send proof that you are a student."
        LetterKind.HEALTH ->
            "This is from the NHS, the public health service. NHS letters are about appointments " +
                "and registration, and they do not ask you for money."
        LetterKind.VISA ->
            "This is about your immigration status. These letters are the ones worth reading " +
                "twice and keeping: your right to study, work and rent all rest on them."
        LetterKind.TAX ->
            "This is from HMRC, the tax office. Most of their letters are about your tax code or " +
                "your National Insurance number, and most need no payment from you."
        LetterKind.BANK ->
            "This is from a bank. Banks write about accounts and payments, and they never ask " +
                "you to move money to keep it safe."
        LetterKind.UNKNOWN ->
            "Not sure what this one is. Nothing here matched the letters this version knows, so " +
                "read it with someone, or bring it to a university adviser."
    }

    private fun whatToDoFor(kind: LetterKind): List<String> = when (kind) {
        LetterKind.COUNCIL_TAX -> listOf(
            "Ask your university for a council tax exemption certificate.",
            "Send it to the council before the date on the letter.",
            "Do not pay before you have asked: students usually owe nothing.",
        )
        LetterKind.HEALTH -> listOf(
            "Put the appointment in your calendar now.",
            "Call the number on the letter if you cannot make it; missed appointments cost the next patient their slot.",
        )
        LetterKind.VISA -> listOf(
            "Keep this letter. Photograph it and keep the copy somewhere you can reach from anywhere.",
            "Check every detail against your passport: one wrong letter is easier to fix now than at a border.",
        )
        LetterKind.TAX -> listOf(
            "Check the tax code against your payslip if you are working.",
            "Keep the letter: your National Insurance number lives on it.",
        )
        LetterKind.BANK -> listOf(
            "If it asks you to move money or share a code, it is a scam. Phone the bank on the number on your card.",
        )
        LetterKind.UNKNOWN -> listOf(
            "Look for a date and an amount, and ask someone before either passes.",
        )
    }

    /** The letter the Try a sample button pastes, so the feature can be tried with nothing to hand. */
    const val SAMPLE = """Council Tax Bill 2026/27
Property band C.
Amount due for the year: £1,720.00
The first instalment of £172.00 is due on 18 December 2026.
If you are a full-time student you may be exempt. Contact us before this date with your exemption certificate."""
}
