package com.kazemieh.admin.orders

import com.kazemieh.common.AppResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull

class AdminOrderContractTest {

    @Test
    fun defaultsAreLoadingAndUnfiltered() {
        val state = AdminOrderState()
        assertIs<AppResult.Loading>(state.ordersState)
        assertNull(state.orderDetailState)
        assertNull(state.selectedStatus)
        assertFalse(state.isUpdatingStatus)
        assertFalse(state.showDetailDialog)
    }

    @Test
    fun filterAndUpdateIntentsPreserveValues() {
        val filter = AdminOrderIntent.FilterByStatus("SHIPPING")
        val show = AdminOrderIntent.ShowOrderDetail(42L)
        val update = AdminOrderIntent.UpdateStatus(42L, "COMPLETED")
        assertEquals("SHIPPING", filter.status)
        assertEquals(42L, show.orderId)
        assertEquals("COMPLETED", update.status)
    }
}
