package com.kazemieh.bazaar

import com.kazemieh.domain.rfq.RfqQuote
import com.kazemieh.domain.rfq.RfqQuoteStatus
import com.kazemieh.domain.rfq.RfqRequest
import com.kazemieh.domain.rfq.RfqStatus
import com.kazemieh.domain.rfq.RfqWithQuotes
import kotlin.test.*
import kotlin.time.Instant

class RedesignContractTest {
    @Test
    fun sellerQuotesRequireAnOpenUnexpiredRequestAndExactPositiveInteger() {
        val now = Instant.parse("2026-04-02T18:00:00Z")
        val request = RfqRequest("request", "title", expiresAt = "2026-04-02T18:00:01Z")
        assertTrue(request.acceptsProposals(now))
        assertFalse(request.copy(expiresAt = now.toString()).acceptsProposals(now))
        assertFalse(request.copy(status = RfqStatus.ACCEPTED).acceptsProposals(now))
        assertFalse(request.copy(expiresAt = "").acceptsProposals(now))
        assertEquals(72L, "۷۲".positiveNumber())
        assertNull("-2".positiveNumber())
        assertNull("۰".positiveNumber())
        assertNull("1".repeat(42).positiveNumber())
    }

    @Test
    fun amountsAcceptLocalizedIntegersWithoutRoundingOrChangingSigns() {
        assertEquals(123.0, wholeAmount("۱۲۳"))
        assertEquals(123.0, wholeAmount("١٢٣"))
        assertEquals(0.0, wholeAmount("۰", allowZero = true))
        listOf("", "۰", "-10", "1.5", "۱٬۲۳", "NaN", "9007199254740993", "9".repeat(60))
            .forEach { assertNull(wholeAmount(it)) }
    }

    @Test
    fun priceRangeSupportsPersianDigitsAndRejectsOverflow() {
        val sort = ProductSort.Cheapest
        assertEquals(ProductFilters(150, 500, sort), parsePriceRange("۱۵۰", "۵۰۰", sort))
        assertEquals(ProductFilters(null, null, sort), parsePriceRange("", "", sort))
        assertNull(parsePriceRange("500", "499", sort))
        assertNull(parsePriceRange("123456789012345678901234567", "", sort))
        assertNull(parsePriceRange("-1", "", sort))
        assertNull(parsePriceRange("NaN", "", sort))
    }

    @Test
    fun quoteMustMatchOpenRequestAndBeValidAtConfirmation() {
        val now = Instant.parse("2026-01-01T00:00:00Z")
        val request = RfqRequest("request", "title", expiresAt = "2026-01-02T00:00:00Z")
        val quote = RfqQuote("quote", request.id, "shop", 12000, validUntil = "2026-01-01T00:00:01Z")
        fun eligible(r: RfqRequest = request, q: RfqQuote = quote) = RfqWithQuotes(r, listOf(q)).canAcceptQuote(q.id, now)
        assertTrue(eligible())
        assertFalse(eligible(request.copy(status = RfqStatus.CANCELLED)))
        assertFalse(eligible(request.copy(acceptedQuoteId = "other")))
        assertFalse(eligible(request.copy(expiresAt = now.toString())))
        assertFalse(eligible(q = quote.copy(rfqId = "other")))
        assertFalse(eligible(q = quote.copy(validUntil = now.toString())))
        assertFalse(eligible(q = quote.copy(validUntil = "invalid")))
        assertFalse(eligible(q = quote.copy(status = RfqQuoteStatus.EXPIRED)))
        assertFalse(eligible(q = quote.copy(priceMinorUnits = 0)))
    }

    @Test
    fun draftRequiresPositiveWholeQuantityAndTitle() {
        assertFalse(QuoteRequestDraft("", "2").valid)
        assertFalse(QuoteRequestDraft("test", "0").valid)
        assertFalse(QuoteRequestDraft("test", "0.5").valid)
        assertTrue(QuoteRequestDraft("test", "۲").valid)
    }

    @Test
    fun draftRetainsFieldsAcrossStepsAndCannotPublish() {
        val draft = PersonalListingDraft()
        assertFalse(draft.canAdvance)
        val category = com.kazemieh.domain.marketplace.Rasteh(1, "test", null, null, 0)
        val item = draft.copy(category = category, step = 1, title = "title", description = "details")
        assertTrue(item.canAdvance)
        val pricing = item.copy(step = 2, price = "۳۲۰۰۰", neighborhood = "test")
        assertFalse(pricing.canAdvance)
        val ready = pricing.copy(city = com.kazemieh.domain.marketplace.City(1, "city", null))
        assertTrue(ready.canAdvance)
        assertFalse(ready.copy(step = 3).canAdvance)
        assertEquals(item.title, ready.copy(step = 1).title)
    }
}
