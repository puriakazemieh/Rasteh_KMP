package com.kazemieh.admin.products

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

class AdminInteractionsContractTest {

    @Test
    fun initialStateTargetsReviewsTabWithoutFilters() {
        val state = AdminInteractionsState()
        assertFalse(state.isLoading)
        assertEquals(0, state.selectedTab)
        assertNull(state.isNewFilter)
        assertNull(state.productIdFilter)
        assertEquals(emptyList(), state.reviews)
        assertEquals(emptyList(), state.questions)
    }

    @Test
    fun stateCopyUpdatesTabAndFiltersIndependently() {
        val updated = AdminInteractionsState().copy(
            selectedTab = 1,
            isNewFilter = true,
            productIdFilter = 99L,
        )
        assertEquals(1, updated.selectedTab)
        assertEquals(true, updated.isNewFilter)
        assertEquals(99L, updated.productIdFilter)
    }
}
