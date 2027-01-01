package com.kazemieh.bazaar

import com.kazemieh.domain.rfq.RfqQuoteStatus
import com.kazemieh.domain.rfq.RfqStatus
import com.kazemieh.domain.rfq.RfqWithQuotes
import kotlin.time.Clock
import kotlin.time.Instant

/** Local preflight only. The repository must still confirm acceptance atomically. */
internal fun RfqWithQuotes.canAcceptQuote(quoteId: String, now: Instant = Clock.System.now()): Boolean {
    val quote = quotes.singleOrNull { it.id == quoteId && it.rfqId == rfq.id } ?: return false
    if (rfq.status !in listOf(RfqStatus.OPEN, RfqStatus.QUOTED) || rfq.acceptedQuoteId != null) return false
    if (quote.status != RfqQuoteStatus.SUBMITTED || quote.priceMinorUnits <= 0 || rfq.quantity <= 0) return false
    return listOf(rfq.expiresAt, quote.validUntil).all { timestamp ->
        timestamp.isBlank() || runCatching { Instant.parse(timestamp) > now }.getOrDefault(false)
    }
}
