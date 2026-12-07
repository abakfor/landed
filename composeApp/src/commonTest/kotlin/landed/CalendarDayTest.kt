package landed

import landed.model.CalendarDay
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CalendarDayTest {

    @Test
    fun day_zero_is_the_first_of_january_1970() {
        assertEquals(0L, CalendarDay(1970, 1, 1).toEpochDay())
        assertEquals(CalendarDay(1970, 1, 1), CalendarDay.fromEpochDay(0))
    }

    @Test
    fun every_day_across_eight_years_survives_the_round_trip() {
        var day = CalendarDay(2022, 1, 1).toEpochDay()
        val last = CalendarDay(2030, 1, 1).toEpochDay()
        while (day <= last) {
            val date = CalendarDay.fromEpochDay(day)
            assertEquals(day, date.toEpochDay(), "round trip failed at $date")
            day++
        }
    }

    @Test
    fun a_day_that_does_not_exist_is_not_a_day() {
        assertNull(CalendarDay.of(2026, 2, 31))
        assertNull(CalendarDay.of(2026, 2, 29))
        assertNull(CalendarDay.of(2026, 13, 1))
        assertNull(CalendarDay.of(2026, 4, 31))
        assertEquals(CalendarDay(2024, 2, 29), CalendarDay.of(2024, 2, 29))
    }

    @Test
    fun arithmetic_crosses_months_and_years() {
        assertEquals(CalendarDay(2027, 1, 2), CalendarDay(2026, 12, 28).plusDays(5))
        assertEquals(5, CalendarDay(2026, 12, 28).daysUntil(CalendarDay(2027, 1, 2)))
        assertEquals(-5, CalendarDay(2027, 1, 2).daysUntil(CalendarDay(2026, 12, 28)))
        assertEquals(0, CalendarDay(2026, 12, 7).daysUntil(CalendarDay(2026, 12, 7)))
    }

    @Test
    fun labels_read_the_way_a_letter_writes_a_date() {
        assertEquals("18 Dec", CalendarDay(2026, 12, 18).shortLabel())
        assertEquals("18 Dec 2026", CalendarDay(2026, 12, 18).fullLabel())
    }

    @Test
    fun month_names_are_read_long_short_and_in_any_case() {
        assertEquals(12, CalendarDay.monthFromName("December"))
        assertEquals(12, CalendarDay.monthFromName("dec"))
        assertEquals(12, CalendarDay.monthFromName("DEC"))
        assertEquals(1, CalendarDay.monthFromName(" January "))
        assertNull(CalendarDay.monthFromName("Smarch"))
    }

    @Test
    fun days_are_ordered() {
        assertTrue(CalendarDay(2026, 12, 7) < CalendarDay(2026, 12, 18))
        assertTrue(CalendarDay(2027, 1, 1) > CalendarDay(2026, 12, 31))
    }
}
