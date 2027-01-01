package com.kazemieh.bazaar

import com.kazemieh.domain.marketplace.City
import com.kazemieh.domain.marketplace.Rasteh
import kotlin.test.*

class ExchangePolicyTest {
    @Test
    fun listingNeedsCompleteDetailsAndPersianPrice() {
        val form = PersonalListingDraft(3, Rasteh(7, "test", null, null, 0), "  تست ", "کالا", true, "۲۵۰۰",
            City(2, "test", null), "بهار")
        val body = assertNotNull(form.submission("request"))
        assertTrue(form.copy(step = 2).canAdvance)
        val restored = assertNotNull(restoreListing(3, form.copy(picture = "photo").snapshot(3)))
        assertEquals(form.requestKey, restored.requestKey)
        assertNull(restored.picture)
        assertEquals(2500L, body.price)
        assertEquals(7L, body.categoryId)
        assertEquals("تست", body.title)
        assertNull(form.copy(city = null).submission("request"))
        assertNull(form.copy(price = "۰").submission("request"))
        assertNull(form.copy(price = "1e9").submission("request"))
        assertNull(form.copy(step = 1).submission("request"))
    }

    @Test
    fun payoutAmountChecksPartialWithdrawalAndCap() {
        assertEquals(230L, payoutAmount("۲۳۰", 500))
        assertEquals(500L, payoutAmount("500", 500))
        listOf("0", "501", "-1", "1.5").forEach { assertNull(payoutAmount(it, 500)) }
        assertNull(payoutAmount("10000000000", 10000000001))
    }

    @Test
    fun isoDatesAndCountsRemainLeftToRightInPersian() {
        assertEquals("\u2066۲۰۲۷-۰۲-۰۱\u2069", numericRun("2027-02-01"))
        assertEquals("\u2066۱ / ۴\u2069", numericRun("1 / 4"))
    }

    @Test
    fun payoutAccountMustMatchChecksum() {
        val iban = normalizeIban("ir۰۶ ۲۹۶۰ ۰۰۰۰ ۰۰۱۰ ۰۳۲۴ ۲۰۰۰ ۰۱")
        assertTrue(validPayoutIban(iban))
        assertFalse(validPayoutIban(iban.dropLast(1) + "2"))
        assertFalse(validPayoutIban(iban.drop(2)))
    }
}
