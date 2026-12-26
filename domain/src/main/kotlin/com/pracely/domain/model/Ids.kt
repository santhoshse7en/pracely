package com.pracely.domain.model

/**
 * Stable local identity for a tracked shipment.
 */
@JvmInline
value class ShipmentId(val value: String)

/** Always trimmed and in capitals, however it was typed, pasted, shared or imported. */
@JvmInline
value class TrackingNumber private constructor(val value: String) {
    companion object {
        fun of(raw: String): TrackingNumber = TrackingNumber(raw.trim().uppercase())

        operator fun invoke(raw: String): TrackingNumber = of(raw)
    }
}

@JvmInline
value class CourierId(val value: String) {
    companion object {
        val Delhivery = CourierId("delhivery")
        val Ekart = CourierId("ekart")
        val BlueDart = CourierId("bluedart")
        val Dtdc = CourierId("dtdc")
        val Xpressbees = CourierId("xpressbees")
        val EcomExpress = CourierId("ecomexpress")
        val IndiaPost = CourierId("indiapost")
        val AmazonLogistics = CourierId("amazon")
        val FlipkartLogistics = CourierId("flipkart")
        val Shadowfax = CourierId("shadowfax")
        val Valmo = CourierId("valmo")
        val Trackon = CourierId("trackon")
        val Gati = CourierId("gati")
        val Allcargo = CourierId("allcargo")
        val ShreeMaruti = CourierId("shreemaruti")
        val StCourier = CourierId("stcourier")
        val Zopoxo = CourierId("zopoxo")
        val Professional = CourierId("professional")
        val Unknown = CourierId("unknown")
    }
}
