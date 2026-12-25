package com.pracely.courier.live

import com.pracely.domain.result.DomainError
import com.pracely.domain.result.Outcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class CourierFormatCheckTest {

    private val expected = Regex("\"errorMessage\"")
    private val notFound = Outcome.Failure(DomainError.NotFound())

    @Test
    fun knownNotFoundAnswer_isHealthy() {
        assertEquals(Health.OK, judge(notFound, Reply(200, """{"errorMessage":"none"}""")))
    }

    @Test
    fun notFoundReadFromAnUnfamiliarAnswer_isAChange() {
        assertEquals(Health.CHANGED, judge(notFound, Reply(200, """{"result":{}}""")))
    }

    @Test
    fun webPageInsteadOfData_isAChange() {
        val outcome = Outcome.Failure(DomainError.Parse())
        assertEquals(Health.CHANGED, judge(outcome, Reply(200, "<html></html>")))
    }

    @Test
    fun missingAddress_isAChange() {
        val outcome = Outcome.Failure(DomainError.Network())
        assertEquals(Health.CHANGED, judge(outcome, Reply(failure = UnknownHostException())))
    }

    @Test
    fun refusedOrOffline_saysNothingAboutTheFormat() {
        val outcome = Outcome.Failure(DomainError.Network())
        listOf(Reply(403), Reply(429), Reply(503), Reply(failure = SocketTimeoutException())).forEach {
            assertEquals(Health.NOT_CHECKED, judge(outcome, it))
        }
    }

    @Test
    fun puzzle_needsEveryKnownField() {
        val known = """{"algorithm":"SHA-256","challenge":"c","salt":"s","signature":"x","maxnumber":1}"""
        assertEquals(Health.OK, CourierFormatCheck.judgePuzzle(Reply(200, known)).health)
        assertEquals(Health.CHANGED, CourierFormatCheck.judgePuzzle(Reply(200, """{"challenge":"c"}""")).health)
        assertEquals(Health.CHANGED, CourierFormatCheck.judgePuzzle(Reply(200, "<html>")).health)
    }

    @Test
    fun reportedShape_leavesOutEveryValue() {
        val shape = CourierFormatCheck.shapeOf("""{"name":"Asha","scans":[{"pin":560001}],"eta":null}""")
        assertEquals("JSON {name: text, scans: [{pin: value}], eta: null}", shape)
        assertFalse(CourierFormatCheck.shapeOf("Asha, 560001").contains("Asha"))
    }

    private fun judge(outcome: Outcome.Failure, reply: Reply) =
        CourierFormatCheck.judge(outcome, reply, expected).health
}
