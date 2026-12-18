package com.mega.blackoutbuddy.ai

import com.mega.blackoutbuddy.TestData
import com.mega.blackoutbuddy.data.Need
import com.mega.blackoutbuddy.data.ResourceTypes
import com.mega.blackoutbuddy.data.Trust
import com.mega.blackoutbuddy.domain.AppClock
import com.mega.blackoutbuddy.domain.MatchEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class NeedIntakeTest {
    private val insulin = "my insulin is warm since this morning"
    private val phone = "need to charge my phone"
    private val oxygen = "mama mi je na kiseoniku, aparat radi na struju"

    private fun reply(
        text: String, type: String?, risk: Boolean?, tq: String = text, rq: String = text, question: String? = null,
    ) = JSONObject()
        .put("need_type", type ?: JSONObject.NULL)
        .put("life_critical", risk ?: JSONObject.NULL)
        .put("details", text)
        .put("quotes", JSONObject().put("need_type", tq).put("life_critical", rq))
        .put("missing", JSONArray(listOfNotNull(if (type == null) "need_type" else null, if (risk == null) "life_critical" else null)))
        .put("question", question ?: JSONObject.NULL)

    @Test fun warmInsulin() {
        val r = NeedIntake.validate(insulin, reply(insulin, "medicine cooling", true, "INSULIN is warm", "insulin").toString())!!
        assertEquals("medicine cooling", r.needType)
        assertEquals("insulin is warm", r.typeQuote)
        assertEquals(true, r.lifeCritical)
        assertNull(r.question)
    }

    @Test fun ordinaryPhone() {
        val r = NeedIntake.validate(phone, reply(phone, "phone charging", false).toString())!!
        assertEquals("phone charging", r.needType)
        assertFalse(r.treatAsCritical)
        assertEquals(phone, r.riskQuote)
    }

    @Test fun bosnianOxygen() {
        val r = NeedIntake.validate(oxygen, reply(oxygen, "power for a medical device", true, "aparat radi na struju", "na kiseoniku").toString())!!
        assertEquals("power for a medical device", r.needType)
        assertEquals("aparat radi na struju", r.typeQuote)
        assertEquals(true, r.lifeCritical)
        assertEquals(oxygen, r.details)
    }

    @Test fun vagueNeedsKeepFollowUpInOriginalLanguage() {
        for ((text, q) in listOf("we need help" to "What do you need?", "treba nam pomoć" to "Kakva vam pomoć treba?")) {
            val r = NeedIntake.validate(text, reply(text, null, null, "", "", q).toString())!!
            assertNull(r.needType)
            assertNull(r.lifeCritical)
            assertTrue(r.treatAsCritical)
            assertEquals(q, r.question)
        }
    }

    @Test fun rejectsUnsupportedFieldsIndependently() {
        for (t in ResourceTypes) {
            assertEquals(t, NeedIntake.validate(t, reply(t, t, true).toString())!!.needType)
        }
        val r = NeedIntake.validate(phone, reply(phone, "electricity", false).toString())!!
        assertNull(r.needType)
        assertNull(r.typeQuote)
        assertEquals(false, r.lifeCritical)
        val bad = NeedIntake.validate(phone, reply(phone, "phone charging", false, " ", "no danger").toString())!!
        assertNull(bad.needType)
        assertNull(bad.lifeCritical)
        assertTrue(bad.treatAsCritical)
        assertNull(bad.riskQuote)
    }

    @Test fun unsafeNoOrMissingRiskRequiresEvaThroughTheEngine() {
        val ds = TestData.load()
        for (risk in listOf(false, null)) {
            val r = NeedIntake.validate(insulin, reply(insulin, "medicine cooling", risk).toString())!!
            assertNull(r.lifeCritical)
            val need = Need("N-new", "H-115", r.needType!!, r.treatAsCritical, r.details, "now", "2026-12-18 11:30")
            val result = MatchEngine.run(ds.copy(needs = ds.needs + need), AppClock.DEFAULT)
            assertEquals(Trust.EVA_MUST_CONFIRM, result.matches.single { it.needId == need.needId }.trust)
        }
    }

    @Test fun rejectsMalformedInventedOrExtraContent() {
        fun json() = reply(phone, "phone charging", false)
        for (bad in listOf(
            "{}", "not JSON", json().toString() + " extra", json().toString().replaceFirst("{", "{\"details\":\"foo\","),
            json().put("life_critical", "false"), json().put("trust", "CONFIRMED"), json().put("resource_id", "R-01"),
            json().put("details", "3 phones until 21 Dec"), json().put("question", "By 12:00?"),
            json().put("quotes", JSONObject()), json().put("missing", JSONArray().put(1)),
        )) assertNull(bad.toString(), NeedIntake.validate(phone, bad.toString()))
    }

    @Test fun everyAttemptIsLoggedOnceWithoutTranscript() = runBlocking {
        val entries = mutableListOf<AiLogEntry>()
        suspend fun call(result: () -> AnthropicClient.Result) = NeedIntake.request(phone, { _, text, _ ->
            assertEquals(phone, text)
            result()
        }, entries::add)
        call { AnthropicClient.Result.Text(reply(phone, "phone charging", false).toString(), "") }
        call { AnthropicClient.Result.Text("bad", "") }
        call { AnthropicClient.Result.Failed("timeout", phone) }
        call { error("connection lost") }
        try { call { throw CancellationException() }; fail() } catch (_: CancellationException) {}
        assertEquals(listOf("ok", "rejected", "error", "error", "cancelled"), entries.map { it.outcome })
        assertFalse(entries.toString().contains(phone))
    }
}
