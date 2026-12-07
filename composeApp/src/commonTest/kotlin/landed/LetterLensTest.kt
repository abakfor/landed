package landed

import landed.model.CalendarDay
import landed.model.LetterKind
import landed.model.LetterLens
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LetterLensTest {

    private val today = CalendarDay(2026, 12, 7)

    @Test
    fun the_sample_bill_is_read_whole() {
        val reading = LetterLens.read(LetterLens.SAMPLE, today)
        assertEquals(LetterKind.COUNCIL_TAX, reading.kind)
        assertEquals(CalendarDay(2026, 12, 18), reading.deadline)
        assertEquals(11, reading.daysLeft)
        assertEquals(listOf("£1,720.00", "£172.00"), reading.amounts)
        assertEquals("ctax", reading.stepId)
        assertFalse(reading.scam)
        assertTrue(reading.whatToDo.isNotEmpty())
    }

    @Test
    fun dates_are_read_in_the_four_ways_letters_write_them() {
        val expected = CalendarDay(2026, 12, 18)
        listOf(
            "Payment is due by 18 December 2026.",
            "Payment is due by 18 Dec 2026.",
            "Payment is due by December 18, 2026.",
            "Payment is due by 18/12/2026.",
            "Payment is due by 2026-12-18.",
            "Payment is due by the 18th of December 2026.",
        ).forEach { line ->
            assertEquals(expected, LetterLens.deadlineIn(line, today), "failed on: $line")
        }
    }

    @Test
    fun a_date_that_does_not_exist_is_not_read_as_one() {
        assertNull(LetterLens.deadlineIn("Due by 31/02/2026.", today))
        assertNull(LetterLens.deadlineIn("Due by 45 December 2026.", today))
    }

    @Test
    fun the_deadline_beats_the_date_the_letter_was_written() {
        val letter = """
            Date of this notice: 1 December 2026
            Reference 88211
            The balance must be paid by 18 December 2026.
        """.trimIndent()
        assertEquals(CalendarDay(2026, 12, 18), LetterLens.deadlineIn(letter, today))
    }

    @Test
    fun the_soonest_deadline_still_ahead_is_the_one_that_matters() {
        val letter = "Instalments are due by 18 December 2026, by 18 January 2027 and by 18 February 2027."
        assertEquals(CalendarDay(2026, 12, 18), LetterLens.deadlineIn(letter, today))
    }

    @Test
    fun amounts_come_back_largest_first_and_without_repeats() {
        val found = LetterLens.amountsIn("£172.00 now, £1,720.00 for the year, or £172.00 monthly.")
        assertEquals(listOf("£1,720.00", "£172.00"), found)
    }

    @Test
    fun letters_are_sorted_by_what_they_are_about() {
        assertEquals(LetterKind.HEALTH, LetterLens.read("Your GP surgery has booked an NHS appointment for you.", today).kind)
        assertEquals(LetterKind.VISA, LetterLens.read("UKVI: your eVisa and share code are ready. Home Office reference.", today).kind)
        assertEquals(LetterKind.TAX, LetterLens.read("HMRC has changed your tax code. Your National Insurance number is on this letter.", today).kind)
        assertEquals(LetterKind.UNKNOWN, LetterLens.read("The window cleaner will come on Tuesday.", today).kind)
    }

    @Test
    fun the_classic_scam_is_named_as_one() {
        val call = "This is the Home Office. Your visa will be cancelled today unless you pay a fine. Press 1 now."
        assertTrue(LetterLens.looksLikeScam(call))
        val reading = LetterLens.read(call, today)
        assertTrue(reading.scam)
        assertTrue(reading.whatToDo.any { it.contains("Action Fraud") })
        assertNull(reading.deadline)
    }

    @Test
    fun a_real_bill_is_not_called_a_scam() {
        assertFalse(LetterLens.looksLikeScam(LetterLens.SAMPLE))
    }

    @Test
    fun an_empty_box_explains_itself_rather_than_guessing() {
        val reading = LetterLens.read("   ", today)
        assertEquals(LetterKind.UNKNOWN, reading.kind)
        assertNull(reading.deadline)
        assertTrue(reading.amounts.isEmpty())
        assertTrue(reading.whatToDo.isEmpty())
    }

    @Test
    fun a_letter_whose_deadline_has_passed_still_reports_it() {
        val reading = LetterLens.read("Council tax: the instalment was due by 1 December 2026.", today)
        assertEquals(CalendarDay(2026, 12, 1), reading.deadline)
        assertEquals(-6, reading.daysLeft)
    }
}
