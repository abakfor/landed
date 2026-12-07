package landed

import landed.model.CalendarDay
import landed.model.DueState
import landed.model.Journey
import landed.model.JourneyProgress
import landed.model.Stage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class JourneyTest {

    private val arrival = CalendarDay(2026, 11, 26)
    private val journey = Journey.studentUk(arrival)
    private fun today(day: Int) = arrival.plusDays(day - 1)

    @Test
    fun the_header_counts_the_day_you_are_on_not_the_days_since() {
        assertEquals(1, journey.dayInCountry(arrival))
        assertEquals(12, journey.dayInCountry(today(12)))
    }

    @Test
    fun a_ticked_step_says_done_and_nothing_about_its_date() {
        val view = journey.view(journey.step("gp")!!, today(12), setOf("gp"))
        assertTrue(view.done)
        assertEquals(DueState.DONE, view.state)
        assertEquals("done", view.badge)
    }

    @Test
    fun a_missed_step_counts_the_days_it_is_late() {
        // bank is due 12 days after arrival, so on day 15 it is two days late.
        val view = journey.view(journey.step("bank")!!, today(15), emptySet())
        assertEquals(DueState.LATE, view.state)
        assertEquals("2 days late", view.badge)
    }

    @Test
    fun one_day_late_is_singular() {
        val view = journey.view(journey.step("bank")!!, today(14), emptySet())
        assertEquals("1 day late", view.badge)
    }

    @Test
    fun the_next_two_days_are_spelled_out() {
        // gp is due 14 days after arrival: day 15 of the plan.
        assertEquals("today", journey.view(journey.step("gp")!!, today(15), emptySet()).badge)
        assertEquals("tomorrow", journey.view(journey.step("gp")!!, today(14), emptySet()).badge)
        assertEquals("in 2 days", journey.view(journey.step("gp")!!, today(13), emptySet()).badge)
        assertEquals(DueState.SOON, journey.view(journey.step("gp")!!, today(13), emptySet()).state)
    }

    @Test
    fun anything_further_off_shows_its_date() {
        val view = journey.view(journey.step("ctax")!!, today(12), emptySet())
        assertEquals(DueState.SCHEDULED, view.state)
        assertEquals("21 Dec", view.badge)
    }

    @Test
    fun a_step_that_waits_on_something_says_what_it_waits_for() {
        val view = journey.view(journey.step("ni")!!, today(12), emptySet())
        assertEquals(DueState.WAITING, view.state)
        assertEquals("unlocks with a job", view.badge)
    }

    @Test
    fun up_next_puts_the_latest_first_and_leaves_out_what_is_done() {
        val next = journey.upNext(today(15), setOf("bank"), limit = 3)
        assertFalse(next.any { it.step.id == "bank" })
        // The pre-flight steps are long overdue by day 15, so they lead.
        assertTrue(next.first().state == DueState.LATE)
        assertEquals(3, next.size)
        val days = next.mapNotNull { it.due?.toEpochDay() }
        assertEquals(days.sorted(), days)
    }

    @Test
    fun progress_is_counted_stage_by_stage() {
        val ticked = setOf("evisa", "cas", "docs", "tb", "sim")
        val progress = journey.progress(ticked).associateBy { it.stage }
        assertTrue(progress.getValue(Stage.BEFORE_YOU_FLY).complete)
        assertEquals(1, progress.getValue(Stage.FIRST_DAYS).done)
        assertEquals(2, progress.getValue(Stage.FIRST_DAYS).total)
        assertFalse(progress.getValue(Stage.FIRST_MONTH).started)
        assertEquals(5, journey.doneCount(ticked))
    }

    @Test
    fun ticking_a_step_twice_leaves_it_unticked() {
        val once = JourneyProgress().toggle("gp")
        assertEquals(setOf("gp"), once.ticked)
        assertEquals(emptySet(), once.toggle("gp").ticked)
    }

    @Test
    fun the_shipped_plan_has_every_stage_and_no_duplicate_ids() {
        assertEquals(16, journey.steps.size)
        assertEquals(journey.steps.size, journey.steps.map { it.id }.distinct().size)
        Stage.entries.forEach { stage ->
            assertTrue(journey.steps.any { it.stage == stage }, "no steps in $stage")
        }
    }
}
