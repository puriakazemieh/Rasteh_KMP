package com.kazemieh.bazaar

import com.kazemieh.domain.marketplace.City
import kotlin.test.*

class CityAndApplicationTest {
    @Test
    fun restoresOnlyForTheDraftOwner() {
        val draft = PersonalListingDraft(step = 2, title = "کیف", description = "کیف دستی", used = true,
            price = "500", city = com.kazemieh.domain.marketplace.City(12, "تهران", null), neighborhood = "بهار")
        val saved = draft.snapshot(42)
        kotlin.test.assertEquals(draft, restoreListing(42, saved))
        kotlin.test.assertNull(restoreListing(7, saved))
        kotlin.test.assertNull(restoreListing(42, emptyList()))
    }

    @Test
    fun cityFilterAndSortMatchServer() {
        val city = City(91, "کرج", "البرز")
        assertEquals(listOf(city), matchingCities(listOf(city), "كرج"))
        assertEquals(listOf(city), matchingCities(listOf(city), "البرز"))
        assertTrue(matchingCities(listOf(city), "اصفهان").isEmpty())
        assertEquals("cheapest", ProductSort.Cheapest.api)
        assertEquals("expensive", ProductSort.MostExpensive.api)
    }

    @Test
    fun vendorConsentIsExplicitAndCorrectionsNeedText() {
        val state = BecomeVendorState(name = "shop", address = "market")
        assertFalse(state.canSubmit)
        assertTrue(state.copy(consent = true).canSubmit)
        assertFalse(state.copy(consent = true, isSubmitting = true).canSubmit)
        assertFalse(state.copy(consent = true, correctionId = "id").canSubmit)
        assertTrue(state.copy(consent = true, correctionId = "id", explanation = "correction").canSubmit)
    }
}
