@file:Suppress("MatchingDeclarationName")

package com.pracely.android.feature.shipmentdetail

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.pracely.android.ui.format.failedRefreshLine
import com.pracely.core.ui.PracelyBrowser
import com.pracely.core.ui.component.Notice
import com.pracely.core.ui.component.NoticeLink
import com.pracely.core.ui.theme.PracelyThemeTokens
import com.pracely.core.ui.theme.withEvenFigures
import com.pracely.domain.intelligence.EventSignal
import com.pracely.domain.intelligence.ReturnInsight
import com.pracely.domain.intelligence.ReturnInsightBuilder

/** Things to know or do about this package, most pressing first. */
internal enum class PackageNotice { NEW_NUMBER, ONLY_ON_WEBSITE, RETURN, NUMBER_NOT_FOUND, REFRESH_FAILED }

internal fun PackageFacts.notices(): List<PackageNotice> = buildList {
    if (newNumber != null) add(PackageNotice.NEW_NUMBER)
    if (isSwitchingNumber) return@buildList
    if (returnInsight()?.isWorthSaying() == true) add(PackageNotice.RETURN)
    when {
        onlyOnWebsite || shipment.lastErrorCode == ERROR_UNSUPPORTED -> add(PackageNotice.ONLY_ON_WEBSITE)
        failedRefreshLine(shipment) == null -> Unit
        shipment.lastErrorCode == ERROR_NOT_FOUND -> add(PackageNotice.NUMBER_NOT_FOUND)
        else -> add(PackageNotice.REFRESH_FAILED)
    }
}

private fun PackageFacts.returnInsight(): ReturnInsight? = ReturnInsightBuilder.build(
    status = shipment.status,
    events = eventsChronological.map { EventSignal(it.status, it.description) },
    etaEpochMillis = shipment.etaEpochMillis,
)

/** The board already says it is going back; only the reason or the date adds to that. */
private fun ReturnInsight.isWorthSaying(): Boolean = reasonProvided || estimatedReturn != null

@Composable
internal fun PackageNoticeCard(
    notice: PackageNotice,
    facts: PackageFacts,
    onContinue: () -> Unit,
    onReport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    when (notice) {
        PackageNotice.NEW_NUMBER -> NewNumberNotice(facts, onContinue, modifier)
        PackageNotice.ONLY_ON_WEBSITE -> WebsiteNotice(facts, modifier)
        PackageNotice.RETURN -> ReturnNotice(facts, modifier)
        PackageNotice.NUMBER_NOT_FOUND -> Notice(
            icon = Icons.Outlined.SearchOff,
            title = "${facts.courierName} can't find this number",
            message = numberNotFoundMessage(
                updatedBefore = facts.shipment.lastRefreshedAtEpochMillis != null,
                dateFromMessage = facts.shipment.etaEpochMillis != null,
                askTheShop = facts.courierName.takeIf { facts.websiteHasNothing },
            ),
            modifier = modifier,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        ) {
            facts.websiteUrl?.takeUnless { facts.websiteHasNothing }?.let { url ->
                Button(onClick = {
                    PracelyBrowser.openUrl(context, url)
                }) { Text("Track on ${facts.courierName}'s website") }
            }
            NoticeLink("Report a problem", onReport)
        }
        PackageNotice.REFRESH_FAILED -> Notice(
            icon = Icons.Outlined.CloudOff,
            title = "Couldn't get an update from ${facts.courierName}",
            message = "Pracely tries again by itself. You can also check again in a few minutes.",
            modifier = modifier,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        ) { NoticeLink("Report a problem", onReport) }
    }
}

/**
 * A number that worked before isn't mistyped, so only a new one is worth checking. Before the
 * courier's first answer, a date can only have come from the delivery message. [askTheShop] names
 * a courier whose website has nothing more to say.
 */
internal fun numberNotFoundMessage(
    updatedBefore: Boolean,
    dateFromMessage: Boolean = false,
    askTheShop: String? = null,
): String {
    if (askTheShop != null) {
        val shop = "$askTheShop isn't sharing updates for this number. Check the app you ordered from."
        return when {
            updatedBefore -> "$shop What you see here is the last update Pracely got."
            dateFromMessage -> "$shop The arrival date is from your delivery message."
            else -> "$shop If you typed the number, make sure it's right."
        }
    }
    return when {
        updatedBefore -> "It worked before, so what you see here is the last update Pracely got."
        dateFromMessage -> "The arrival date is from your delivery message. Pracely keeps checking for updates."
        else -> "Check that the number and the courier are right. A new package can take a while to show up."
    }
}

@Composable
private fun NewNumberNotice(facts: PackageFacts, onContinue: () -> Unit, modifier: Modifier) {
    val phase = facts.redirectPhase
    Notice(
        icon = Icons.Outlined.SwapHoriz,
        title = "New tracking number",
        message = when (phase) {
            RedirectHandoffPhase.None ->
                "${facts.courierName} moved this package to a new number. Follow it there to keep getting updates."
            RedirectHandoffPhase.Connecting -> "Getting the latest from ${facts.courierName}…"
            RedirectHandoffPhase.Waiting ->
                "${facts.courierName} hasn't switched the new number on yet. Pracely keeps trying while this is open."
        },
        modifier = modifier,
        content = {
            Text(facts.newNumber.orEmpty(), style = MaterialTheme.typography.titleMedium.withEvenFigures())
        },
        actions = when (phase) {
            RedirectHandoffPhase.None -> {
                { Button(onClick = onContinue) { Text("Follow new number") } }
            }
            RedirectHandoffPhase.Connecting -> null
            RedirectHandoffPhase.Waiting -> {
                { NoticeLink("Try again", onContinue) }
            }
        },
    )
}

@Composable
private fun WebsiteNotice(facts: PackageFacts, modifier: Modifier) {
    val context = LocalContext.current
    val url = facts.websiteUrl
    Notice(
        icon = Icons.AutoMirrored.Outlined.OpenInNew,
        title = "See where it is without leaving Pracely",
        message = "${facts.courierName}'s page opens over Pracely. Close it to come back.",
        modifier = modifier,
        actions = url?.let {
            {
                Button(onClick = { PracelyBrowser.openUrl(context, it) }) { Text("Track package") }
            }
        },
    )
}

@Composable
private fun ReturnNotice(facts: PackageFacts, modifier: Modifier) {
    val insight = remember(facts) { facts.returnInsight() } ?: return
    val reason = insight.reason?.takeIf { insight.reasonProvided }?.replaceFirstChar(Char::lowercase)
    val arrival = insight.estimatedReturn?.let { "Expected to reach the sender: $it" }
    Notice(
        icon = Icons.AutoMirrored.Outlined.Undo,
        title = reason?.let { "Reason: $it" } ?: arrival ?: return,
        message = arrival.takeIf { reason != null },
        modifier = modifier,
        tint = PracelyThemeTokens.status.returned,
    )
}
