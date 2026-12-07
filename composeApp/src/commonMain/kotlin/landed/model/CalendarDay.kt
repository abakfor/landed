package landed.model

/**
 * A day on the civil calendar: no time, no time zone, no platform date library.
 *
 * Deadlines are the whole point of this app, so the arithmetic behind them is shared code and
 * runs identically on a phone, a laptop and in a browser. Conversion to and from a day number
 * uses Howard Hinnant's `days_from_civil`, which is exact for any proleptic Gregorian date.
 */
data class CalendarDay(val year: Int, val month: Int, val day: Int) : Comparable<CalendarDay> {

    init {
        require(month in 1..12) { "month out of range: $month" }
        require(day in 1..31) { "day out of range: $day" }
    }

    /** Days since 1970-01-01. */
    fun toEpochDay(): Long {
        val shiftedYear = if (month <= 2) year - 1 else year
        val era = (if (shiftedYear >= 0) shiftedYear else shiftedYear - 399) / 400
        val yearOfEra = shiftedYear - era * 400
        val monthIndex = (month + 9) % 12
        val dayOfYear = (153 * monthIndex + 2) / 5 + day - 1
        val dayOfEra = yearOfEra * 365 + yearOfEra / 4 - yearOfEra / 100 + dayOfYear
        return era.toLong() * 146097 + dayOfEra - 719468
    }

    fun plusDays(days: Int): CalendarDay = fromEpochDay(toEpochDay() + days)

    fun daysUntil(other: CalendarDay): Int = (other.toEpochDay() - toEpochDay()).toInt()

    override fun compareTo(other: CalendarDay): Int = toEpochDay().compareTo(other.toEpochDay())

    /** "18 Dec" — the form a deadline badge uses. */
    fun shortLabel(): String = "$day ${MONTHS[month - 1]}"

    /** "18 Dec 2026" — the form Letter Lens uses, where the year matters. */
    fun fullLabel(): String = "$day ${MONTHS[month - 1]} $year"

    companion object {
        val MONTHS = listOf(
            "Jan", "Feb", "Mar", "Apr", "May", "Jun",
            "Jul", "Aug", "Sep", "Oct", "Nov", "Dec",
        )

        fun fromEpochDay(epochDay: Long): CalendarDay {
            val shifted = epochDay + 719468
            val era = (if (shifted >= 0) shifted else shifted - 146096) / 146097
            val dayOfEra = shifted - era * 146097
            val yearOfEra =
                (dayOfEra - dayOfEra / 1460 + dayOfEra / 36524 - dayOfEra / 146096) / 365
            val shiftedYear = yearOfEra + era * 400
            val dayOfYear = dayOfEra - (365 * yearOfEra + yearOfEra / 4 - yearOfEra / 100)
            val monthIndex = (5 * dayOfYear + 2) / 153
            val day = dayOfYear - (153 * monthIndex + 2) / 5 + 1
            val month = if (monthIndex < 10) monthIndex + 3 else monthIndex - 9
            val year = if (month <= 2) shiftedYear + 1 else shiftedYear
            return CalendarDay(year.toInt(), month.toInt(), day.toInt())
        }

        /**
         * A day, or null when those three numbers are not one.
         *
         * Letter Lens reads dates out of text people paste, where "31/02/2026" and "45 Dec" both
         * turn up, so the check has to be real: the numbers are converted to a day number and
         * back, and only a date that survives the round trip exists.
         */
        fun of(year: Int, month: Int, day: Int): CalendarDay? {
            if (month !in 1..12 || day !in 1..31) return null
            val candidate = CalendarDay(year, month, day)
            return if (fromEpochDay(candidate.toEpochDay()) == candidate) candidate else null
        }

        /** Month number for a name written out in a letter, long or short, any case. */
        fun monthFromName(name: String): Int? {
            val head = name.trim().lowercase().take(3)
            val index = MONTHS.indexOfFirst { it.lowercase() == head }
            return if (index < 0) null else index + 1
        }
    }
}
