package landed

import landed.model.CalendarDay
import landed.model.DueState
import landed.model.Journey
import landed.model.JourneyProgress
import landed.model.Route
import landed.model.Stage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class JourneyTest {

    private val arrival = CalendarDay(2026, 11, 26)
    private val journey = Journey.forRoute(Route.STUDENT, arrival)
    private val worker = Journey.forRoute(Route.WORKER, arrival)
    private fun today(day: Int) = arrival.plusDays(day - 1)

    @Test
    fun the_header_counts_the_day_you_are_on_not_the_days_since() {
        assertEquals(1, journey.dayInCountry(arrival))
        assertEquals(12, journey.dayInCountry(today(12)))
    }

    @Test
    fun before_you_land_the_header_counts_down_instead_of_up() {
        val future = Journey.forRoute(Route.STUDENT, CalendarDay(2026, 12, 21))
        assertEquals("14 days until you land", future.headline(CalendarDay(2026, 12, 7)))
        assertEquals("Day 1 in the United Kingdom", future.headline(CalendarDay(2026, 12, 21)))
    }

    @Test
    fun a_ticked_step_says_done_and_nothing_about_its_date() {
        val view = journey.view(journey.step("gp")!!, today(12), setOf("gp"))
        assertTrue(view.done)
        assertEquals(DueState.DONE, view.state)
        assertEquals("done", view.badge)
    }

    @Test
    fun a_missed_deadline_counts_the_days_it_is_late() {
        // Enrolling is a real deadline, due 5 days after arrival: on day 8 it is two days late.
        val view = journey.view(journey.step("enrol")!!, today(8), emptySet())
        assertEquals(DueState.LATE, view.state)
        assertEquals("2 days late", view.badge)
    }

    @Test
    fun one_day_late_is_singular() {
        assertEquals("1 day late", journey.view(journey.step("enrol")!!, today(7), emptySet()).badge)
    }

    @Test
    fun a_suggestion_that_has_drifted_past_its_day_is_not_called_late() {
        // Opening a bank account is the app's own suggestion, not somebody else's deadline.
        val view = journey.view(journey.step("bank")!!, today(20), emptySet())
        assertFalse(journey.step("bank")!!.hard)
        assertEquals(DueState.OPEN, view.state)
        assertEquals("when you can", view.badge)
    }

    @Test
    fun a_real_deadline_outranks_a_drifted_suggestion_in_up_next() {
        // Day 20: the bank suggestion and the enrolment deadline have both gone by.
        val next = journey.upNext(today(20), Journey.ASSUMED_ON_ARRIVAL, limit = 8)
        val enrolAt = next.indexOfFirst { it.step.id == "enrol" }
        val bankAt = next.indexOfFirst { it.step.id == "bank" }
        assertTrue(enrolAt >= 0 && bankAt >= 0)
        assertTrue(enrolAt < bankAt, "a passed deadline must come above a passed suggestion")
    }

    @Test
    fun arriving_ticks_only_what_arriving_proves() {
        // The eVisa account is deliberately not assumed: plenty of people land without one.
        assertFalse("evisa" in Journey.ASSUMED_ON_ARRIVAL)
        val everyStep = (journey.steps + worker.steps).map { it.id }.toSet()
        Journey.ASSUMED_ON_ARRIVAL.forEach { id ->
            assertTrue(id in everyStep, "assumed step is missing from both routes: $id")
        }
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
        // Pre-flight deadlines are long gone by day 15, so they lead.
        assertTrue(next.all { it.state == DueState.LATE })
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
        assertEquals(3, progress.getValue(Stage.FIRST_DAYS).total)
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
    fun each_route_is_shown_only_its_own_paperwork() {
        val studentIds = journey.steps.map { it.id }
        val workerIds = worker.steps.map { it.id }

        assertTrue("cas" in studentIds, "a student needs their CAS")
        assertFalse("cas" in workerIds, "a worker has no CAS")
        assertTrue("right_to_work" in workerIds, "a worker needs a right-to-work check")
        assertFalse("right_to_work" in studentIds)
        assertTrue("enrol" in studentIds && "enrol" !in workerIds)
        assertTrue("payroll" in workerIds && "payroll" !in studentIds)

        // Council tax is written twice, because the exemption only applies to one of them.
        assertTrue("ctax" in studentIds && "ctax_worker" in workerIds)
        assertFalse("ctax_worker" in studentIds)

        // And the paperwork that has nothing to do with why you came is on both.
        listOf("evisa", "tb", "docs", "sim", "bank", "gp", "brp", "ni", "dentist", "renew")
            .forEach {
                assertTrue(it in studentIds && it in workerIds, "$it should be on both routes")
            }
    }

    @Test
    fun the_shipped_plan_has_every_stage_and_no_duplicate_ids() {
        assertEquals(21, Journey.UNITED_KINGDOM.size)
        assertEquals(16, journey.steps.size)
        assertEquals(16, worker.steps.size)
        assertEquals(
            Journey.UNITED_KINGDOM.size,
            Journey.UNITED_KINGDOM.map { it.id }.distinct().size,
        )
        Stage.entries.forEach { stage ->
            assertTrue(journey.steps.any { it.stage == stage }, "no student steps in $stage")
            assertTrue(worker.steps.any { it.stage == stage }, "no worker steps in $stage")
        }
    }

    @Test
    fun every_step_can_answer_why_it_matters_and_how_to_do_it() {
        Journey.UNITED_KINGDOM.forEach { step ->
            assertTrue(step.why.isNotBlank(), "${step.id} does not say why it matters")
            assertTrue(step.howTo.isNotEmpty(), "${step.id} does not say how to do it")
            assertTrue(step.source.startsWith("https://"), "${step.id} has no official link")
            assertTrue(step.sourceName.isNotBlank(), "${step.id} does not name its source")
        }
    }
}
