package com.kazemieh.catalog

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

class ProductsOverviewContractTest {

    @Test
    fun initialOverviewStateIsEmptyAndIdle() {
        val state = ProductsOverviewState()
        assertFalse(state.isLoading)
        assertFalse(state.isRefreshing)
        assertNull(state.campaign)
        assertEquals(emptyList(), state.products)
        assertEquals(emptyList(), state.categories)
        assertEquals(emptyList(), state.recentlyViewed)
    }

    @Test
    fun navigationEffectsPreservePayload() {
        val details = ProductsOverviewEffect.NavigateToDetails("lamp-pro")
        val category = ProductsOverviewEffect.NavigateToCategory(12L, "Lighting")
        val story = ProductsOverviewEffect.NavigateToStory(2)
        assertEquals("lamp-pro", details.slug)
        assertEquals(12L, category.id)
        assertEquals("Lighting", category.name)
        assertEquals(2, story.initialIndex)
    }
}
