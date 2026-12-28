package com.kazemieh.details

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DetailsContractTest {

    @Test
    fun defaultsStartWithQuantityOneAndCounterMode() {
        val state = DetailsState()
        assertEquals(1, state.quantity)
        assertTrue(state.isCounterMode)
        assertFalse(state.isAddedToCart)
        assertEquals(emptyMap(), state.selectedOptions)
    }

    @Test
    fun optionSelectionAndQuantityUpdatesWorkAsExpected() {
        val updated = DetailsState().copy(
            quantity = 3,
            selectedOptions = mapOf("color" to "black", "size" to "L"),
            isAddedToCart = true,
        )
        assertEquals(3, updated.quantity)
        assertEquals("black", updated.selectedOptions["color"])
        assertTrue(updated.isAddedToCart)
    }
}
