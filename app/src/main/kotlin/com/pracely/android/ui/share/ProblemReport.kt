package com.pracely.android.ui.share

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.pracely.domain.model.Shipment
import com.pracely.domain.model.displayLabel

const val SUPPORT_EMAIL = "santhoshse7en@gmail.com"

/** Opens a draft in the user's email app, which they still have to send. False when they have none. */
fun emailSupport(context: Context, subject: String, body: String? = null): Boolean {
    val draft = Intent(Intent.ACTION_SENDTO).apply {
        data = Uri.parse("mailto:$SUPPORT_EMAIL")
        putExtra(Intent.EXTRA_SUBJECT, subject)
        body?.let { putExtra(Intent.EXTRA_TEXT, it) }
    }
    return try {
        context.startActivity(draft)
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
}

/**
 * What a problem report says about a package. The tracking number, the package's name
 * and its notes stay out. Only the pattern of the number is there.
 */
fun problemReportDetails(
    shipment: Shipment,
    courierName: String,
    appVersion: String,
    androidVersion: String,
): String {
    val lastCheck = shipment.lastErrorCode?.let { code ->
        listOfNotNull("failed", code, shipment.lastErrorMessage?.let(::withoutNumbers)).joinToString(" · ")
    } ?: "worked"
    return """
        Courier: $courierName
        Number pattern: ${numberPattern(shipment.trackingNumber.value)}
        Status shown: ${shipment.status.displayLabel()}
        Last check: $lastCheck
        Pracely $appVersion, Android $androidVersion
    """.trimIndent()
}

/** "FMPC1234" becomes "AAAA0000". */
private fun numberPattern(trackingNumber: String): String = trackingNumber.map { char ->
    when {
        char.isDigit() -> '0'
        char.isLetter() -> 'A'
        else -> char
    }
}.joinToString("")

/** Couriers repeat the tracking number in their messages, and some add phone numbers. */
private fun withoutNumbers(message: String): String =
    message.replace(LONG_NUMBER, "[number removed]").replace('\n', ' ').take(MAX_MESSAGE_LENGTH)

/** Any word or spaced-out group holding four digits or more. "HTTP 503" stays. */
private val LONG_NUMBER = Regex("""[\p{L}\d+-]*\d(?:[ -]?\d){3,}[\p{L}\d-]*""")
private const val MAX_MESSAGE_LENGTH = 160
