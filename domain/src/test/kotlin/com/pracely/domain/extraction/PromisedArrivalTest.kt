package com.pracely.domain.extraction

import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

class PromisedArrivalTest {

    private val zone = ZoneId.of("Asia/Kolkata")
    private val now = LocalDateTime.parse("2026-12-26T14:00")

    private fun find(text: String): LocalDateTime? =
        PromisedArrival.find(text, now.atZone(zone).toInstant().toEpochMilli(), zone)
            ?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDateTime() }

    @Test
    fun readsTheDayAndTimeTheMessageStates() {
        mapOf(
            "Ekart Update : Sample Cotton Shirt:B... with tracking ID MYEP0000000001 from Myntra, " +
                "will be delivered by 11pm today by agent (08000000000, PIN 000)" to "2026-12-26T23:00",
            "Your package will be delivered today by 9:30 PM." to "2026-12-26T21:30",
            "Your order is arriving tomorrow" to "2026-12-27T23:59",
            "Your parcel is out for delivery today." to "2026-12-26T23:59",
            "Shipped! Expected delivery: Mon, 28 Dec" to "2026-12-28T23:59",
            "Shipped. Delivery by December 29th, 2026" to "2026-12-29T23:59",
            "Arriving on 2 Jan" to "2027-01-02T23:59",
            "It will be delivered to you by 8 p.m. tomorrow. Thanks" to "2026-12-27T20:00",
        ).forEach { (text, expected) ->
            assertWithMessage(text).that(find(text)).isEqualTo(LocalDateTime.parse(expected))
        }
    }

    @Test
    fun saysNothingWithoutOneClearPromiseStillAhead() {
        listOf(
            "Your order was delivered today",
            "We could not complete the delivery today",
            "Delivery today couldn't be completed",
            "Free delivery on orders placed today",
            "Your return pickup: arriving tomorrow",
            "Will be delivered by 9 PM",
            "Will be delivered by 11am today",
            "Will be delivered by 12am today",
            "Delivery by 24 Dec",
            "Delivery by 31 Feb",
            "Delivery by 27 Dec. Now arriving 29 Dec",
            "MYEP0000000001",
        ).forEach { text -> assertWithMessage(text).that(find(text)).isNull() }
    }
}
