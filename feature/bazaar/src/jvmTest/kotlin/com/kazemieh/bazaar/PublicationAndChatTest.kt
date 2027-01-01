package com.kazemieh.bazaar

import com.kazemieh.common.AppResult
import com.kazemieh.domain.interaction.Conversation
import com.kazemieh.domain.interaction.Message
import com.kazemieh.domain.marketplace.MarketplaceRepository
import com.kazemieh.domain.marketplace.Product
import com.kazemieh.domain.marketplace.Shop
import java.lang.reflect.Proxy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class PublicationAndChatTest {
    private val shop = Shop(1, null, "بازار", null, "کیف", null, "فروشگاه", null, null, "BUYABLE",
        true, 4.5, 1, 0, null, true, true, null, null, null, null, null, null, null, "APPROVED")
    private val product = Product(7, 1, shop.name, name = "کیف", description = null, price = 5000.0,
        oldPrice = null, discountPercent = null, condition = "NEW", stock = 2, categoryName = null, emoji = null,
        imageUrl = null, active = true, purchasable = true)

    private inline fun <reified T> fake(crossinline call: (String, Array<out Any?>) -> AppResult<*>): T =
        Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, method, args ->
            call(method.name, args.orEmpty())
        } as T

    @BeforeTest fun setup() = Dispatchers.setMain(Dispatchers.Unconfined)
    @AfterTest fun cleanup() = Dispatchers.resetMain()

    @Test
    fun reopeningPreservesMediaAndThePendingPublicationKey() {
        val requests = mutableListOf<Pair<String?, String>>()
        val market = fake<MarketplaceRepository> { name, args ->
            when (name) {
                "getMyShops" -> AppResult.Success(listOf(shop.copy(id = 2, status = "PENDING"), shop))
                "createProduct" -> {
                    requests += (args[args.lastIndex - 2] as String?) to (args[args.lastIndex - 1] as String)
                    if (requests.size == 1) AppResult.Error("offline") else AppResult.Error("rejected", 400)
                }
                else -> error(name)
            }
        }
        val store = object : com.kazemieh.domain.marketplace.ProductDraftStore {
            private var draft: com.kazemieh.domain.marketplace.ProductDraft? = null
            override fun load() = draft
            override fun save(draft: com.kazemieh.domain.marketplace.ProductDraft) { this.draft = draft }
            override fun clear() { draft = null }
        }
        val model = AddProductViewModel(market, store)
        model.selectShop(2)
        assertEquals(1L, model.state.value.shopId)
        model.onTitle(product.name)
        model.onPrice("۵۰۰۰")
        model.photo("fixture-photo")
        model.submit()
        val reopened = AddProductViewModel(market, store)
        assertEquals("fixture-photo", reopened.state.value.photo)
        assertEquals(product.name, reopened.state.value.title)
        reopened.onTitle("ignored while the original request is unresolved")
        reopened.submit()
        reopened.onTitle("کیف دستی")
        reopened.submit()
        assertEquals(3, requests.size)
        assertEquals(requests[0], requests[1])
        assertNotEquals(requests[1].second, requests[2].second)
        assertFalse(reopened.state.value.added)
    }

    @Test
    fun mismatchedOrInactiveProductCannotBeOfferedInThread() = runBlocking {
        var candidate = product
        val model = ChatThreadViewModel(
            market = fake { name, _ -> check(name == "getProduct"); AppResult.Success(candidate) },
            interaction = fake { name, _ -> when (name) {
                "getLatestMessages" -> AppResult.Success(emptyList<Message>())
                "getConversation" -> AppResult.Success(Conversation(9, 1, shop.name, null, 4, "buyer", null, null))
                else -> error(name)
            } },
            profileRepository = fake { _, _ -> AppResult.Error("offline") },
            safety = fake { name, _ -> error(name) },
            trust = fake { name, _ -> error(name) },
        )
        model.start(9, 0)
        model.resolveProduct(7, 1)
        assertEquals(product, model.state.value.product)
        for (other in listOf(product.copy(shopId = 8), product.copy(id = 10), product.copy(active = false))) {
            candidate = other
            model.resolveProduct(7, 1)
            assertNull(model.state.value.product)
            model.offer(3200.0, null)
        }
    }
}
