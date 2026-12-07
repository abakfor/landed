package landed

import landed.model.CalendarDay
import landed.model.Hello
import landed.model.HellosLog
import landed.model.HellosStatus
import landed.model.Ladder
import landed.model.Rank
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HellosTest {

    private val today = CalendarDay(2026, 12, 7)

    private fun log(vararg entries: Hello) = HellosStatus(HellosLog(entries.toList()), today)

    private fun hello(id: String, expected: Int = 2, actual: Int = 4, daysAgo: Int = 0) =
        Hello(id, expected, actual, today.toEpochDay() - daysAgo)

    @Test
    fun level_one_is_open_and_the_rest_are_not() {
        val fresh = log()
        assertTrue(fresh.isUnlocked(1))
        assertFalse(fresh.isUnlocked(2))
        assertFalse(fresh.isUnlocked(3))
    }

    @Test
    fun two_hellos_on_a_level_open_the_next_one() {
        assertFalse(log(hello("cashier")).isUnlocked(2))
        assertTrue(log(hello("cashier"), hello("neighbour")).isUnlocked(2))
    }

    @Test
    fun a_level_is_not_opened_by_repeating_the_same_challenge() {
        val repeated = log(hello("cashier"), hello("cashier"), hello("cashier"))
        assertFalse(repeated.isUnlocked(2))
        assertEquals(3, repeated.total)
    }

    @Test
    fun every_hello_earns_its_points_repeats_included() {
        // Doing it again is the point of the thing: the second hello to a cashier is worth as
        // much as the first, even though it does not open anything new.
        val status = log(hello("cashier"), hello("cashier"), hello("neighbour"))
        assertEquals(30, status.points)
        assertEquals(3, status.total)
        assertEquals(2, status.timesDone("cashier"))
    }

    @Test
    fun a_challenge_is_worth_its_level_and_a_monthly_one_is_worth_more() {
        assertEquals(10, Ladder.challenge("cashier")!!.points)
        assertEquals(20, Ladder.challenge("classmate")!!.points)
        assertEquals(100, Ladder.challenge("dinner")!!.points)
        assertTrue(Ladder.challenge("barista")!!.monthly)
        assertEquals(60, Ladder.challenge("barista")!!.points)
    }

    @Test
    fun writing_down_what_happened_is_worth_a_few_points_on_its_own() {
        val bare = log(hello("cashier"))
        val written = log(hello("cashier").copy(note = "She asked where I was from."))
        assertEquals(bare.points + 5, written.points)
    }

    @Test
    fun an_if_then_plan_is_kept_with_the_hello_that_was_planned() {
        val planned = hello("neighbour").copy(plan = "If I meet someone in the lift, I say hello.")
        assertEquals("If I meet someone in the lift, I say hello.", planned.plan)
    }

    @Test
    fun ranks_arrive_at_their_thresholds() {
        assertEquals(Rank.NEWCOMER, log().rank)
        assertEquals(Rank.EXPLORER, log(hello("cashier"), hello("neighbour"), hello("classmate")).rank)
        assertEquals(Rank.REGULAR, log(hello("barista"), hello("cashier"), hello("neighbour"), hello("classmate")).rank)
    }

    @Test
    fun the_bar_fills_towards_the_next_rank_and_stops_at_the_top() {
        val fresh = log()
        assertEquals(Rank.EXPLORER, fresh.nextRank)
        assertEquals(30, fresh.pointsToNext)
        assertEquals(0f, fresh.rankProgress)

        val halfway = log(hello("cashier")) // 10 of the 30 points to Explorer
        assertTrue(halfway.rankProgress > 0.33f && halfway.rankProgress < 0.34f)

        val top = HellosStatus(HellosLog(Ladder.all.map { hello(it.id) }), today)
        assertEquals(Rank.COMMUNITY_BUILDER, top.rank)
        assertNull(top.nextRank)
        assertEquals(1f, top.rankProgress)
    }

    @Test
    fun the_gap_between_fear_and_reality_is_the_average_of_the_surprises() {
        val status = log(hello("cashier", expected = 2, actual = 4), hello("neighbour", expected = 1, actual = 4))
        assertEquals(2.5, status.surprise)
        assertEquals(
            "Across 2 hellos, things went 2.5 points better than you expected.",
            status.surpriseSentence(),
        )
    }

    @Test
    fun a_week_that_went_badly_is_reported_as_it_was() {
        val status = log(hello("cashier", expected = 4, actual = 2))
        assertEquals(-2.0, status.surprise)
        assertTrue(status.surpriseSentence()!!.contains("worse than you expected"))
    }

    @Test
    fun with_nothing_logged_there_is_nothing_to_claim() {
        assertNull(log().surprise)
        assertNull(log().surpriseSentence())
    }

    @Test
    fun a_small_difference_is_not_dressed_up_as_a_result() {
        val status = log(hello("cashier", expected = 3, actual = 3))
        assertNotNull(status.surpriseSentence())
        assertTrue(status.surpriseSentence()!!.contains("about as you expected"))
    }

    @Test
    fun this_weeks_count_only_counts_this_week() {
        // Weeks start on Monday. This one is read on Wednesday 9 December 2026, so Monday the
        // 7th is in it and the hello from thirty days ago is not.
        val wednesday = CalendarDay(2026, 12, 9)
        val status = HellosStatus(
            HellosLog(
                listOf(
                    Hello("cashier", 2, 4, wednesday.toEpochDay()),
                    Hello("neighbour", 2, 4, wednesday.toEpochDay() - 2),
                    Hello("classmate", 2, 4, wednesday.toEpochDay() - 30),
                ),
            ),
            wednesday,
        )
        assertEquals(2, status.doneThisWeek)
        assertEquals(3, status.total)
    }

    @Test
    fun a_sunday_belongs_to_the_week_that_is_ending_not_the_one_starting() {
        // Monday 7 December 2026; the Sunday before it closes the previous week.
        val monday = log(hello("cashier", daysAgo = 1))
        assertEquals(0, monday.doneThisWeek)
        assertEquals(1, monday.streakWeeks)
    }

    @Test
    fun a_streak_runs_back_through_consecutive_weeks_and_stops_at_a_gap() {
        val status = log(hello("cashier"), hello("neighbour", daysAgo = 7), hello("classmate", daysAgo = 14))
        assertEquals(3, status.streakWeeks)

        val broken = log(hello("cashier"), hello("neighbour", daysAgo = 21))
        assertEquals(1, broken.streakWeeks)

        assertEquals(0, log().streakWeeks)
    }

    @Test
    fun a_quiet_week_does_not_break_a_streak_until_it_has_passed() {
        // Nothing yet this week, but Friday of last week counts: a streak is not broken by the
        // fact that it is Monday morning.
        val status = log(hello("cashier", daysAgo = 3))
        assertEquals(0, status.doneThisWeek)
        assertEquals(1, status.streakWeeks)
    }

    @Test
    fun a_rating_outside_the_scale_is_refused() {
        assertFailsWith<IllegalArgumentException> { Hello("cashier", 0, 3, 0) }
        assertFailsWith<IllegalArgumentException> { Hello("cashier", 3, 6, 0) }
    }

    @Test
    fun the_ladder_is_well_formed() {
        assertEquals(5, Ladder.levels.size)
        assertEquals(20, Ladder.all.size)
        assertEquals(6, Rank.entries.size)
        assertEquals(Ladder.all.size, Ladder.all.map { it.id }.distinct().size)
        Ladder.levels.forEach { level ->
            assertTrue(level.challenges.isNotEmpty(), "level ${level.number} is empty")
            assertTrue(level.challenges.all { it.level == level.number })
            assertEquals(
                1,
                level.challenges.count { it.monthly },
                "level ${level.number} needs one monthly challenge",
            )
        }
        assertTrue(Ladder.all.all { it.tiny.isNotBlank() && it.tip.isNotBlank() })
    }

    @Test
    fun one_quiet_week_is_forgiven_and_two_in_a_row_are_not() {
        // Never miss twice: the week someone goes quiet is usually the week they needed this
        // most, so a single gap keeps the streak and a second one ends it.
        val forgiven = log(hello("cashier"), hello("neighbour", daysAgo = 14))
        assertEquals(2, forgiven.streakWeeks)

        val ended = log(hello("cashier"), hello("neighbour", daysAgo = 21))
        assertEquals(1, ended.streakWeeks)
    }

    @Test
    fun a_streak_standing_on_its_forgiveness_says_so() {
        // Friday of last week, nothing yet this week: still standing, on its one forgiveness.
        assertTrue(log(hello("cashier", daysAgo = 3)).streakIsOnItsLastLife)
        assertFalse(log(hello("cashier")).streakIsOnItsLastLife)
        assertFalse(log().streakIsOnItsLastLife)
    }

    @Test
    fun the_weekly_goal_is_the_persons_own_and_is_kept_inside_the_scale() {
        assertEquals(2, HellosLog().weeklyGoal)
        assertEquals(5, HellosLog().withGoal(5).weeklyGoal)
        assertEquals(1, HellosLog().withGoal(0).weeklyGoal)
        assertEquals(7, HellosLog().withGoal(99).weeklyGoal)
    }

    @Test
    fun meeting_the_weekly_goal_is_read_against_the_goal_that_was_set() {
        val wednesday = CalendarDay(2026, 12, 9)
        val twice = HellosLog(
            listOf(
                Hello("cashier", 2, 4, wednesday.toEpochDay()),
                Hello("neighbour", 2, 4, wednesday.toEpochDay() - 1),
            ),
        )
        assertTrue(HellosStatus(twice, wednesday).metGoalThisWeek)
        assertFalse(HellosStatus(twice.withGoal(3), wednesday).metGoalThisWeek)
    }

    @Test
    fun after_a_bad_run_the_app_points_down_the_ladder_rather_than_arguing() {
        val rough = log(hello("cashier", expected = 4, actual = 2))
        assertTrue(rough.surpriseAdvice()!!.contains("smaller challenge"))
        val good = log(hello("cashier", expected = 2, actual = 4))
        assertTrue(good.surpriseAdvice()!!.contains("cheaper"))
    }

    @Test
    fun a_locked_level_says_what_would_open_it() {
        assertTrue(log().lockedReason(2).contains("2 more hellos"))
        assertTrue(log(hello("cashier")).lockedReason(2).contains("one more hello"))
    }
}
