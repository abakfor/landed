package landed

import landed.model.Guide
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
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
        val plan = landed.model.Journey.studentUk(landed.model.CalendarDay(2026, 11, 26))
        Guide.entries.forEach { entry ->
            entry.stepId?.let { id ->
                assertTrue(plan.step(id) != null, "${entry.question} points at a missing step: $id")
            }
        }
    }
}
