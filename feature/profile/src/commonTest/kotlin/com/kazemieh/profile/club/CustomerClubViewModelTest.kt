package com.kazemieh.profile.club

import com.kazemieh.common.AppResult
import com.kazemieh.domain.order.GetMyOrdersUseCase
import com.kazemieh.domain.order.Order
import com.kazemieh.domain.order.OrderDetail
import com.kazemieh.domain.order.OrderRepository
import com.kazemieh.domain.order.OrderTracking
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

@OptIn(ExperimentalCoroutinesApi::class)
class CustomerClubViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun fakeRepo(orders: List<Order>) = object : OrderRepository {
        override fun getMyOrders(): Flow<AppResult<List<Order>>> = flowOf(AppResult.Success(orders))
        override suspend fun getOrder(id: Long): AppResult<OrderDetail> = error("unused")
        override suspend fun createOrder(items: List<Pair<Long, Int>>, addressId: Long?, useWallet: Boolean): AppResult<OrderDetail> = error("unused")
        override suspend fun cancelOrder(id: Long): AppResult<Unit> = error("unused")
        override suspend fun trackOrder(id: Long): AppResult<OrderTracking> = error("unused")
    }

    @Test
    fun computesPointsIgnoringCancelledOrdersAndAssignsGoldTier() = runTest(testDispatcher) {
        val orders = listOf(
            Order(1L, "COMPLETED", 50_000_000.0, 0.0, 50_000_000.0, "2026-12-01T10:00:00Z"),
            Order(2L, "CANCELLED", 90_000_000.0, 0.0, 90_000_000.0, "2026-12-02T10:00:00Z"),
        )
        val vm = CustomerClubViewModel(GetMyOrdersUseCase(fakeRepo(orders)))
        advanceUntilIdle()

        assertFalse(vm.state.value.isLoading)
        assertEquals(5_000L, vm.state.value.points)
        assertEquals(ClubTier.GOLD, vm.state.value.tier)
    }

    @Test
    fun assignsBronzeAndPlatinumTiersCorrectly() = runTest(testDispatcher) {
        val bronzeVm = CustomerClubViewModel(GetMyOrdersUseCase(fakeRepo(emptyList())))
        advanceUntilIdle()
        assertEquals(ClubTier.BRONZE, bronzeVm.state.value.tier)
        assertEquals(0L, bronzeVm.state.value.points)

        val platinumVm = CustomerClubViewModel(
            GetMyOrdersUseCase(
                fakeRepo(listOf(Order(1L, "COMPLETED", 160_000_000.0, 0.0, 160_000_000.0, "2026-12-01T10:00:00Z"))),
            ),
        )
        advanceUntilIdle()
        assertEquals(ClubTier.PLATINUM, platinumVm.state.value.tier)
        assertEquals(16_000L, platinumVm.state.value.points)
    }
}
