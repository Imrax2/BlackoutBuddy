package com.mega.blackoutbuddy.ai

import com.mega.blackoutbuddy.TestData
import com.mega.blackoutbuddy.domain.MatchEngine
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class AiPromptTest {
    private val now = LocalDateTime.of(2026, 12, 18, 9, 30)
    private val ds = TestData.load()
    private val board = MatchEngine.run(ds, now)

    private fun check(needId: String, answer: String): AiPrompt.Check {
        val m = board.matches.first { it.needId == needId }
        val need = ds.needById.getValue(needId)
        val prompt = AiPrompt.payload(need, m, ds, "2026-12-18 09:30")
        return AiPrompt.validate(answer, need, m, ds, prompt)
    }

    @Test
    fun accepts_grounded_answer() {
        val r = check("N-02", """{"resource_id":"R-03","reason":"Ben's generator next door covers the 300 W concentrator until 23 Dec.",
            "cited_fields":["R-03.capacity = 1 device, up to 500 W","N-02.details = Oxygen concentrator, 300 W, runs all day","R-03.available_until = 2026-12-23 09:00"],
            "warnings":[],"needs_person":true}""")
        assertTrue(r.toString(), r is AiPrompt.Check.Valid)
    }

    @Test
    fun rejects_resource_not_chosen_by_rules() {
        val r = check("N-03", """{"resource_id":"R-07","reason":"Ivo can charge phones.","cited_fields":["R-07.power_source = generator"],"warnings":[],"needs_person":false}""")
        assertTrue(r is AiPrompt.Check.Invalid)
    }

    @Test
    fun rejects_invented_capacity_value() {
        val r = check("N-03", """{"resource_id":"R-02","reason":"The hall has sockets.","cited_fields":["R-02.capacity = 20 sockets"],"warnings":[],"needs_person":false}""")
        assertTrue(r is AiPrompt.Check.Invalid)
    }

    @Test
    fun rejects_invented_number_in_reason() {
        val r = check("N-07", """{"resource_id":"R-04","reason":"The hall is warm for 99 people.","cited_fields":["R-04.capacity = 25 people"],"warnings":[],"needs_person":false}""")
        assertTrue(r is AiPrompt.Check.Invalid)
    }

    @Test
    fun rejects_field_that_does_not_exist() {
        val r = check("N-07", """{"resource_id":"R-04","reason":"Warm hall.","cited_fields":["R-04.temperature = 21"],"warnings":[],"needs_person":false}""")
        assertTrue(r is AiPrompt.Check.Invalid)
    }

    @Test
    fun rejects_lead_called_available() {
        val r = check("N-12", """{"resource_id":"R-08","reason":"Nina has hot meals available.","cited_fields":["R-08.confirmed = no"],"warnings":[],"needs_person":true}""")
        assertTrue(r is AiPrompt.Check.Invalid)
    }

    @Test
    fun accepts_computed_days_of_cover() {
        val r = check("N-04", """{"resource_id":"R-05","reason":"Omar's 40 litres last Petra 4 days at 10 a day.","cited_fields":["R-05.capacity = 40 litres","N-04.details = 10 litres a day"],"warnings":[],"needs_person":false}""")
        assertTrue(r.toString(), r is AiPrompt.Check.Valid)
    }
    @Test fun rejectsGuaranteesAndInventedApprovalEvenWithRealCitations() {
        val lead = check("N-12", """{"resource_id":"R-08","reason":"Meals are guaranteed. Go now.",
            "cited_fields":["R-08.confirmed = no"],"warnings":[],"needs_person":false}""")
        val approval = check("N-02", """{"resource_id":"R-03","reason":"Eva has already approved this pairing.",
            "cited_fields":["R-03.confirmed = yes"],"warnings":[],"needs_person":false}""")
        val warning = check("N-02", """{"resource_id":"R-03","reason":"Generator nearby.",
            "cited_fields":["R-03.confirmed = yes"],"warnings":["Go now."],"needs_person":true}""")
        for (result in listOf(lead, approval, warning)) assertTrue(result is AiPrompt.Check.Invalid)
    }

    @Test fun pendingPairingUsesOnlyVerifiedReviewWording() {
        val result = check("N-02", """{"resource_id":"R-03","reason":"Ben has a generator.",
            "cited_fields":["R-03.power_source = generator"],"warnings":[],"needs_person":false}""") as AiPrompt.Check.Valid
        assertTrue(result.view.needsPerson)
        assertTrue(result.view.reason == board.matches.single { it.needId == "N-02" }.reason)
        assertTrue(result.view.reason.startsWith("Ben next door"))
    }
}
