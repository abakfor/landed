package landed

import landed.model.Guide
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GuideTest {

    @Test
    fun a_suggested_question_comes_back_word_for_word() {
        val reply = Guide.ask("How do I see a doctor?")
        assertTrue(reply.matched)
        assertEquals("gp", reply.stepId)
        assertTrue(reply.answer.contains("GP"))
    }

    @Test
    fun a_question_asked_in_the_persons_own_words_still_finds_its_answer() {
        assertEquals("gp", Guide.ask("I am ill, where do I find a doctor").stepId)
        assertEquals("ctax", Guide.ask("do I have to pay the council tax bill").stepId)
        assertEquals("evisa", Guide.ask("someone phoned about my visa and a fine").stepId)
    }

    @Test
    fun loneliness_is_answered_by_the_other_half_of_the_app() {
        val reply = Guide.ask("I don't know anybody here and I feel alone")
        assertTrue(reply.matched)
        assertTrue(reply.answer.contains("Hellos"))
    }

    @Test
    fun what_the_guide_does_not_know_it_says_it_does_not_know() {
        val reply = Guide.ask("what will the weather be in March")
        assertFalse(reply.matched)
        assertTrue(reply.answer.contains("adviser"))
    }

    @Test
    fun an_empty_question_is_a_miss_not_a_crash() {
        assertFalse(Guide.ask("").matched)
        assertFalse(Guide.ask("   ?  ").matched)
    }

    @Test
    fun every_suggested_question_is_one_the_guide_can_answer() {
        Guide.suggested.forEach { question ->
            assertTrue(Guide.ask(question).matched, "the guide cannot answer: $question")
        }
    }

    @Test
    fun every_entry_points_at_a_step_that_exists_or_at_none() {
        val everyStep = landed.model.Journey.UNITED_KINGDOM.map { it.id }.toSet()
        Guide.entries.forEach { entry ->
            entry.stepId?.let { id ->
                assertTrue(id in everyStep, "${entry.question} points at a missing step: $id")
            }
        }
    }

    @Test
    fun asking_what_is_next_is_answered_from_the_persons_own_plan() {
        val arrival = landed.model.CalendarDay(2026, 11, 26)
        val plan = landed.model.Journey.forRoute(landed.model.Route.STUDENT, arrival)
        val reply = Guide.ask(
            question = "what should I do next?",
            journey = plan,
            today = arrival.plusDays(11),
            ticked = landed.model.Journey.ASSUMED_ON_ARRIVAL,
        )
        assertTrue(reply.matched)
        assertTrue(reply.answer.contains("next in your plan"))
        assertEquals("evisa", reply.stepId)
    }

    @Test
    fun the_same_question_without_a_plan_falls_back_to_the_leaflet() {
        val reply = Guide.ask("what should I do next?")
        assertFalse(reply.answer.contains("your plan"))
    }

    @Test
    fun an_answer_about_a_step_you_have_says_where_that_step_sits() {
        val arrival = landed.model.CalendarDay(2026, 11, 26)
        val plan = landed.model.Journey.forRoute(landed.model.Route.STUDENT, arrival)
        val reply = Guide.ask("How do I see a doctor?", plan, arrival.plusDays(12))
        assertEquals("In your plan: in 2 days.", reply.fromYourPlan)

        // Asked with no plan behind it, the same answer makes no claim about anyone.
        assertNull(Guide.ask("How do I see a doctor?").fromYourPlan)
    }

    @Test
    fun ranking_prefers_the_rarer_word_in_the_question() {
        // "tax" appears in several answers; "dentist" in one. The rarer word has to win, which is
        // what the inverse-document-frequency half of BM25 is for.
        assertEquals("dentist", Guide.ask("how do I register with a dentist").stepId)
        val scores = Guide.score("dentist")
        assertTrue(scores.first().second > 0.0)
        assertTrue(scores.first().first.stepId == "dentist")
    }

    @Test
    fun words_people_actually_use_reach_the_words_the_answers_use() {
        // Nobody types "general practitioner", and a BRP is now an eVisa.
        assertEquals("gp", Guide.ask("I need a surgery near me").stepId)
        assertEquals("evisa", Guide.ask("where is my share code").stepId)
    }
}
