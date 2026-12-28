package com.kazemieh.orders.list

import com.kazemieh.common.AppResult
import com.kazemieh.domain.order.Order
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class OrderListContractTest {

    @Test
    fun initialStateIsLoading() {
        assertIs<AppResult.Loading>(OrderListState().ordersState)
    }

    @Test
    fun successStateAndEffectsHoldOrders() {
        val sample = Order(
            id = 101L,
            status = "SHIPPING",
            subtotalPrice = 200_000.0,
            shippingPrice = 20_000.0,
            totalPrice = 220_000.0,
            createdAt = "2026-12-28T10:00:00Z",
        )
        val state = OrderListState(ordersState = AppResult.Success(listOf(sample)))
        val res = assertIs<AppResult.Success<List<Order>>>(state.ordersState)
        assertEquals(101L, res.data.single().id)
        assertEquals(101L, OrderListEffect.NavigateToDetail(101L).orderId)
    }
}
