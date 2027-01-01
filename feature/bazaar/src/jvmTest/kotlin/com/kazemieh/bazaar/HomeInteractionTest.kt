package com.kazemieh.bazaar

import com.kazemieh.domain.authorization.*
import com.kazemieh.common.AppResult
import com.kazemieh.domain.interaction.Bookmark
import com.kazemieh.domain.interaction.InteractionRepository
import com.kazemieh.domain.marketplace.MarketplaceRepository
import com.kazemieh.domain.marketplace.RecentlyViewedMarketRepository
import java.lang.reflect.Proxy
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class HomeInteractionTest {
    private inline fun <reified T> repository(crossinline call: (String, List<Any?>) -> Any): T =
        Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, method, args ->
            call(method.name, args?.toList().orEmpty())
        } as T

    @Test
    fun applicationReviewRequiresGlobalScopeAndIgnoresDoubleTap() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            var scope: Long? = 9L
            var reviews = 0
            var loads = 0
            val record = StoreApplication("request", "SUBMITTED", "فروشگاه", null, null, null)
            val management = repository<StoreManagementRepository> { method, _ ->
                when (method) {
                    "access" -> AppResult.Success(CapabilitySnapshot(scope, setOf(Capability.SHOP_APPLICATION_REVIEW)))
                    "queue" -> {
                        loads++
                        AppResult.Success(listOf(record))
                    }
                    "review" -> {
                        reviews++
                        AppResult.Success(record.copy(status = "CLAIM_PENDING"))
                    }
                    else -> error(method)
                }
            }
            val vm = StoreAccessViewModel(management, repository<MarketplaceRepository> { method, _ -> error(method) })
            vm.start(true)
            runCurrent()
            assertEquals(0, loads)
            scope = null
            vm.start(true)
            runCurrent()
            assertEquals(1, loads)
            vm.review(record, ApplicationDecision.REJECTED, " ")
            vm.review(record.copy(id = "foreign"), ApplicationDecision.APPROVED, "")
            assertTrue(!vm.busy)
            repeat(2) { vm.review(record, ApplicationDecision.APPROVED, "") }
            assertTrue(vm.busy)
            runCurrent()
            assertEquals(1, reviews)
            assertEquals(1, vm.revision)
            assertTrue((vm.applications as AppResult.Success).data.isEmpty())
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun retryFiltersAndBookmarksUseRepositoryState() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            var offline = true
            var query = emptyList<Any?>()
            val market = repository<MarketplaceRepository> { method, args ->
                if (method == "searchProducts") query = args.take(6)
                if (offline) AppResult.Error("offline") else AppResult.Success(emptyList<Any>())
            }
            var adds = 0
            val interactions = repository<InteractionRepository> { method, args ->
                when (method) {
                    "getBookmarkChanges" -> emptyFlow<Unit>()
                    "getBookmarks" -> AppResult.Success(emptyList<Bookmark>())
                    "addBookmark" -> {
                        adds++
                        AppResult.Success(Bookmark(71, null, null, null, args[1] as Long, null, null))
                    }
                    "removeBookmark" -> {
                        assertEquals(71L, args.first())
                        AppResult.Error("offline")
                    }
                    else -> error(method)
                }
            }
            val recent = repository<RecentlyViewedMarketRepository> { _, _ -> emptyFlow<Unit>() }
            val vm = RastehHomeViewModel(market, interactions, recent)
            runCurrent()
            assertTrue(vm.state.value.newestProducts is AppResult.Error)
            offline = false
            vm.handleIntent(RastehHomeIntent.FilterProducts(ProductFilters(10, 90, ProductSort.Cheapest)))
            runCurrent()
            assertEquals(listOf<Any?>(null, null, null, 10L, 90L, "cheapest"), query)
            assertTrue(vm.state.value.newestProducts is AppResult.Success)
            repeat(2) { vm.handleIntent(RastehHomeIntent.ToggleProductBookmark(5)) }
            runCurrent()
            assertEquals(1, adds)
            vm.handleIntent(RastehHomeIntent.ToggleProductBookmark(5))
            runCurrent()
            assertTrue(vm.state.value.bookmarkFailed)
            assertEquals(5L, vm.state.value.bookmarks.single().productId)
            assertTrue(vm.state.value.bookmarkPending.isEmpty())
        } finally {
            Dispatchers.resetMain()
        }
    }
}
