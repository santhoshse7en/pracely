package com.pracely.courier.live

import com.pracely.courier.allcargo.AllcargoCourierProvider
import com.pracely.courier.bluedart.BlueDartCourierProvider
import com.pracely.courier.delhivery.DelhiveryCourierProvider
import com.pracely.courier.ekart.EkartCourierProvider
import com.pracely.courier.gati.GatiCourierProvider
import com.pracely.courier.shadowfax.ShadowfaxCourierProvider
import com.pracely.courier.shreemaruti.ShreeMarutiCourierProvider
import com.pracely.courier.trackon.TrackonCourierProvider
import com.pracely.courier.valmo.ValmoCourierProvider
import com.pracely.courier.xpressbees.XpressbeesCourierProvider
import com.pracely.domain.courier.CourierProvider
import com.pracely.domain.model.TrackingNumber
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Asks each courier's real server about a made-up number, to notice when one changes
 * its answers. Skipped unless PRACELY_LIVE_COURIER_CHECK is "true": the daily
 * "Courier formats" workflow sets it, and normal test runs never touch the network.
 *
 * It can't see a change that only affects real packages, because no real tracking
 * number may be used here.
 */
class LiveCourierFormatTest {

    private class Probe(
        val number: String,
        /** Found in the raw reply for as long as the format is the one Pracely knows. */
        val expected: Regex,
        val provider: (OkHttpClient) -> CourierProvider,
    )

    @Test
    fun couriersStillAnswerInAKnownFormat() {
        assumeTrue(System.getenv("PRACELY_LIVE_COURIER_CHECK") == "true")

        val verdicts = PROBES.map(::check) + ("Xpressbees" to checkXpressbees())

        val report = verdicts.joinToString("\n") { (name, verdict) ->
            "| $name | ${LABELS.getValue(verdict.health)} | ${verdict.reason} |"
        }
        File("build/reports/courier-formats.md").apply {
            parentFile.mkdirs()
            writeText("| Courier | Result | Detail |\n| --- | --- | --- |\n$report\n")
        }
        val changed = verdicts.filter { (_, verdict) -> verdict.health == Health.CHANGED }
        assertTrue("Courier formats that need a look:\n$report", changed.isEmpty())
        // A run that reached nobody must not look like a healthy one.
        assertTrue(
            "No courier could be checked:\n$report",
            verdicts.any { (_, verdict) -> verdict.health == Health.OK },
        )
    }

    private fun check(probe: Probe): Pair<String, Verdict> {
        val recorder = ReplyRecorder()
        val provider = probe.provider(client(recorder))
        val outcome = runBlocking { provider.track(TrackingNumber(probe.number)) }
        return provider.displayName to CourierFormatCheck.judge(outcome, recorder.last, probe.expected)
    }

    /**
     * Xpressbees asks for a solved puzzle before every lookup. That puzzle is there to
     * stop automated lookups, so this only checks that it is still offered in the known form.
     */
    private fun checkXpressbees(): Verdict {
        val recorder = ReplyRecorder()
        val request = Request.Builder().url(XpressbeesCourierProvider.DEFAULT_CHALLENGE_URL).build()
        try {
            client(recorder).newCall(request).execute().close()
        } catch (_: IOException) {
            // The recorder keeps the reason.
        }
        return CourierFormatCheck.judgePuzzle(recorder.last)
    }

    private fun client(recorder: ReplyRecorder) = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .addInterceptor(recorder)
        .build()

    private companion object {
        val LABELS = mapOf(
            Health.OK to "OK",
            Health.CHANGED to "**Changed**",
            Health.NOT_CHECKED to "Not checked",
        )

        val PROBES = listOf(
            Probe("000000000000", Regex("\"statusCode\"|\"success\"")) { DelhiveryCourierProvider(it) },
            Probe("FMPC0000000000", Regex("""^\s*\{\s*\}\s*$""")) { EkartCourierProvider(it) },
            Probe("00000000000", Regex("Records Not Found")) { BlueDartCourierProvider(it) },
            Probe("SF0000000000SIN", Regex("\"message\"")) { ShadowfaxCourierProvider(it) },
            Probe("VL0000000000000", Regex("\"remarks\"")) { ValmoCourierProvider(it) },
            Probe("000000000", Regex("\"dktInfo\"")) { GatiCourierProvider(it) },
            Probe("000000000", Regex("\"dktInfo\"")) { AllcargoCourierProvider(it) },
            Probe("SM0000000000ZZ", Regex("""^\s*\[\s*]\s*$""")) { ShreeMarutiCourierProvider(it) },
            Probe("100000000001", Regex("data-awb=\"100000000001\"")) { TrackonCourierProvider(it) },
        )
    }
}
