package com.kazemieh.bazaar

import com.kazemieh.common.AppResult
import com.kazemieh.domain.basket.BasketDemandItem
import com.kazemieh.domain.basket.BasketOptimizationResult
import com.kazemieh.domain.basket.BasketOptimizerRepository
import com.kazemieh.domain.basket.CandidateShopOffer
import com.kazemieh.domain.basket.CategorySpecDefinition
import com.kazemieh.domain.basket.ShoppingListSummary
import com.kazemieh.domain.chattools.ChatOfferCard
import com.kazemieh.domain.chattools.ChatToolsRepository
import com.kazemieh.domain.chattools.MerchantQuickReply
import com.kazemieh.domain.indoor.IndoorBuilding
import com.kazemieh.domain.indoor.IndoorDirectoryRepository
import com.kazemieh.domain.indoor.OfflineBuildingPack
import com.kazemieh.domain.insights.DemandRadarItem
import com.kazemieh.domain.insights.DemandRadarRepository
import com.kazemieh.domain.insights.PriceCompetitivenessReport
import com.kazemieh.domain.interaction.Bookmark
import com.kazemieh.domain.interaction.Conversation
import com.kazemieh.domain.interaction.InteractionRepository
import com.kazemieh.domain.interaction.Message
import com.kazemieh.domain.interaction.Offer
import com.kazemieh.domain.marketplace.City
import com.kazemieh.domain.marketplace.MarketplaceLocation
import com.kazemieh.domain.marketplace.MarketplaceRepository
import com.kazemieh.domain.marketplace.Order
import com.kazemieh.domain.marketplace.Product
import com.kazemieh.domain.marketplace.Rasteh
import com.kazemieh.domain.marketplace.Report
import com.kazemieh.domain.marketplace.Review
import com.kazemieh.domain.marketplace.Shop
import com.kazemieh.domain.meetup.HandoverAppointment
import com.kazemieh.domain.meetup.SafeMeetupRepository
import com.kazemieh.domain.meetup.SafeMeetupSpot
import com.kazemieh.domain.reviews.PublicQaThread
import com.kazemieh.domain.reviews.ReviewSummary
import com.kazemieh.domain.reviews.ShopReviewsOverview
import com.kazemieh.domain.reviews.VerifiedReviewRepository
import com.kazemieh.domain.scorecard.GuaranteeClaim
import com.kazemieh.domain.scorecard.PublicTrustCard
import com.kazemieh.domain.scorecard.SellerScorecardRepository
import com.kazemieh.domain.substitution.SubstitutionProposal
import com.kazemieh.domain.substitution.SubstitutionRepository
import com.kazemieh.domain.surplus.SurplusBagRepository
import com.kazemieh.domain.surplus.SurplusBagReservation
import com.kazemieh.domain.surplus.SurplusLocalBag
import com.kazemieh.domain.wholesale.ProformaInvoice
import com.kazemieh.domain.wholesale.WholesalePriceTier
import com.kazemieh.domain.wholesale.WholesaleRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
import kotlin.test.assertIs
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class CapabilitiesViewModelsTest {

    private val testDispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun sampleRasteh(id: Long = 10L) = Rasteh(
        id = id,
        label = "لوازم برقی",
        colorOklch = null,
        iconKey = null,
        sortOrder = 1,
    )

    private fun sampleLocation(id: Long = 20L, name: String = "لاله‌زار") = MarketplaceLocation(
        id = id,
        cityId = 1L,
        cityName = "تهران",
        name = name,
        kind = "BAZAAR",
        address = "خیابان لاله‌زار",
        floorCount = 3,
        mapImageUrl = null,
        lat = null,
        lng = null,
    )

    private fun sampleShop(
        id: Long = 30L,
        locationId: Long? = 20L,
        ownerUserId: Long? = 40L,
        name: String = "فروشگاه نور",
    ) = Shop(
        id = id,
        locationId = locationId,
        locationName = "لاله‌زار",
        rastehId = 10L,
        rastehLabel = "لوازم برقی",
        ownerUserId = ownerUserId,
        name = name,
        category = "روشنایی",
        floor = "1",
        type = "BUYABLE",
        verified = true,
        rating = 4.8,
        reviewsCount = 12,
        salesCount = 90,
        phone = "02112345678",
        hasChat = true,
        acceptsOffers = true,
        about = null,
        workingHoursJson = "10:00 - 20:00",
        address = "پلاک ۷",
        emoji = null,
        coverStyle = null,
        coverUrl = null,
        logoUrl = null,
        status = "APPROVED",
    )

    private fun sampleOrder(id: Long = 50L, shopId: Long = 30L) = Order(
        id = id,
        shopId = shopId,
        shopName = "فروشگاه نور",
        customerUserId = 99L,
        customerName = "خریدار",
        status = "PENDING",
        totalAmount = 150000.0,
        note = null,
        createdAt = "2026-12-28T10:00:00Z",
        items = emptyList(),
    )

    private fun sampleProduct(id: Long = 60L, shopId: Long = 30L) = Product(
        id = id,
        shopId = shopId,
        shopName = "فروشگاه نور",
        name = "کلید پریز",
        description = null,
        price = 85000.0,
        oldPrice = null,
        discountPercent = null,
        condition = "NEW",
        stock = 5,
        categoryName = "برقی",
        emoji = null,
        imageUrl = null,
        active = true,
        purchasable = true,
    )

    private fun sampleConversation(id: Long = 70L, shopId: Long? = 30L) = Conversation(
        id = id,
        shopId = shopId,
        shopName = "فروشگاه نور",
        shopEmoji = null,
        customerUserId = 99L,
        customerName = "خریدار",
        lastMessageAt = "2026-12-28T11:00:00Z",
        lastMessagePreview = "سلام",
    )

    private open class FakeMarketplaceRepository(
        private val rastehs: List<Rasteh> = emptyList(),
        private val locations: Map<Long, List<MarketplaceLocation>> = emptyMap(),
        private val shops: List<Shop> = emptyList(),
        private val orders: List<Order> = emptyList(),
        private val products: List<Product> = emptyList(),
    ) : MarketplaceRepository {
        override suspend fun updateShopProfile(id: Long, expected: com.kazemieh.domain.marketplace.ShopProfile,
            profile: com.kazemieh.domain.marketplace.ShopProfile): AppResult<Shop> = error("unused")
        override suspend fun getRastehs() = AppResult.Success(rastehs)
        override suspend fun getLocationsByRasteh(rastehId: Long) = AppResult.Success(locations[rastehId].orEmpty())
        override suspend fun getLocation(id: Long) = error("unused")
        override suspend fun getCities(query: String?) = error("unused")
        override suspend fun registerShop(name: String, rastehId: Long?, locationId: Long?, category: String?, floor: String?, type: String, phone: String?, address: String?, workingHoursJson: String?, about: String?, hasChat: Boolean, acceptsOffers: Boolean, emoji: String?, coverStyle: String?) = error("unused")
        override suspend fun getMyShops() = error("unused")
        override suspend fun getShop(id: Long): AppResult<Shop> =
            shops.firstOrNull { it.id == id }?.let { AppResult.Success(it) } ?: AppResult.Error(message = "Not found", code = 404)
        override suspend fun getShopsByLocation(locationId: Long, rastehId: Long?) = error("unused")
        override suspend fun getProductsByShop(shopId: Long) = error("unused")
        override suspend fun getProductsByLocation(locationId: Long) = error("unused")
        override suspend fun getProduct(id: Long) = error("unused")
        override suspend fun compareProducts(id: Long, point: com.kazemieh.common.discovery.MarketPoint?) =
            AppResult.Success(products)

        override suspend fun getOtherSellers(id: Long) = error("unused")
        override suspend fun getMyShopProducts(shopId: Long) = error("unused")
        override suspend fun createProduct(shopId: Long, name: String, description: String?, price: Double, oldPrice: Double?, discountPercent: Int?, condition: String, stock: Int, categoryName: String?, emoji: String?, imageUrl: String?, photo: String?, publicationId: String?) = error("unused")
        override suspend fun updateProduct(id: Long, name: String?, description: String?, price: Double?, oldPrice: Double?, discountPercent: Int?, condition: String?, stock: Int?, categoryName: String?, emoji: String?, imageUrl: String?, active: Boolean?) = error("unused")
        override suspend fun deleteProduct(id: Long) = error("unused")
        override suspend fun getReviews(shopId: Long) = error("unused")
        override suspend fun createReview(shopId: Long, rating: Int, comment: String?) = error("unused")
        override suspend fun searchShops(query: String?, rastehId: Long?, locationId: Long?, type: String?, sort: String?) = AppResult.Success(shops)
        override suspend fun searchProducts(query: String?, shopId: Long?, condition: String?, minPrice: Long?, maxPrice: Long?, sort: String?, cityId: Long?, categoryId: Long?, freshOnly: Boolean, neighborhoodIds: List<String>) = AppResult.Success(products)
        override suspend fun createOrder(shopId: Long, items: List<Pair<Long, Int>>, note: String?) = error("unused")
        override suspend fun getMyOrders() = AppResult.Success(orders)
        override suspend fun getOrder(id: Long) = error("unused")
        override suspend fun getVendorOrders(shopId: Long) = error("unused")
        override suspend fun updateOrderStatus(id: Long, status: String) = error("unused")
        override suspend fun createReport(targetType: String, targetId: Long, reason: String?) = error("unused")
        override suspend fun getAdminShops(status: String) = error("unused")
        override suspend fun getAdminReports(status: String?) = error("unused")
        override suspend fun getAdminReport(id: Long) = error("unused")
        override suspend fun resolveReport(id: Long, status: String, reason: String?, expectedRevision: Long?) = error("unused")
        override suspend fun adminUpdateRasteh(id: Long, label: String, colorOklch: String?, iconKey: String?, sortOrder: Int) = error("unused")
        override suspend fun adminCreateRasteh(label: String, colorOklch: String?, iconKey: String?, sortOrder: Int) = error("unused")
        override suspend fun adminCreateLocation(cityId: Long, name: String, kind: String, address: String?, floorCount: Int) = error("unused")
        override suspend fun adminMapLocation(rastehId: Long, locationId: Long) = error("unused")
        override suspend fun approveShop(id: Long, expectedRevision: Long?) = error("unused")
        override suspend fun rejectShop(id: Long, reason: String, expectedRevision: Long?) = error("unused")
        override suspend fun suspendShop(id: Long, expectedRevision: Long?) = error("unused")
    }

    private class FakeInteractionRepository(
        private val conversations: List<Conversation> = emptyList(),
    ) : InteractionRepository {
        override suspend fun startConversation(shopId: Long): AppResult<Conversation> = error("unused")
        override suspend fun getConversations(): AppResult<List<Conversation>> = AppResult.Success(conversations)
        override suspend fun getMessages(conversationId: Long): AppResult<List<Message>> = error("unused")
        override suspend fun startProductConversation(shopId: Long, productId: Long): AppResult<Conversation> = error("unused")
        override suspend fun getConversation(id: Long): AppResult<Conversation> = error("unused")
        override suspend fun getLatestMessages(id: Long, page: Int): AppResult<List<Message>> = error("unused")
        override suspend fun getPhoto(id: Long, messageId: Long): AppResult<String> = error("unused")
        override suspend fun sendPhoto(id: Long, body: String, photo: String, requestId: String): AppResult<Message> = error("unused")
        override suspend fun sendMessage(conversationId: Long, body: String): AppResult<Message> = error("unused")
        override suspend fun createOffer(shopId: Long, productId: Long?, amount: Double, message: String?): AppResult<Offer> = error("unused")
        override suspend fun getMyOffers(): AppResult<List<Offer>> = error("unused")
        override suspend fun getShopOffers(shopId: Long): AppResult<List<Offer>> = error("unused")
        override suspend fun acceptOffer(id: Long): AppResult<Offer> = error("unused")
        override suspend fun rejectOffer(id: Long): AppResult<Offer> = error("unused")
        override suspend fun getBookmarks(): AppResult<List<Bookmark>> = error("unused")
        override suspend fun addBookmark(shopId: Long?, productId: Long?): AppResult<Bookmark> = error("unused")
        override suspend fun removeBookmark(id: Long): AppResult<Unit> = error("unused")
    }

    @Test
    fun safeMeetupSpotsViewModel_resolvesRealTargetsAndValidatesProposal() = runTest(testDispatcher) {
        val proposeCalls = mutableListOf<Triple<Long, Long, String>>()
        val meetupRepo = object : SafeMeetupRepository {
            override suspend fun listVerifiedSpots(clusterId: Long) = AppResult.Success(
                listOf(SafeMeetupSpot(id = 5L, clusterId = clusterId, titleFa = "کیوسک نگهبانی")),
            )
            override suspend fun listByConversation(conversationId: Long) = AppResult.Success(emptyList<HandoverAppointment>())
            override suspend fun proposeAppointment(conversationId: Long, spotId: Long, sellerUserId: Long, scheduledAt: String): AppResult<HandoverAppointment> {
                proposeCalls.add(Triple(conversationId, sellerUserId, scheduledAt))
                return AppResult.Success(HandoverAppointment(id = 1L, conversationId = conversationId, spotId = spotId, scheduledAt = scheduledAt))
            }
        }
        val marketplace = FakeMarketplaceRepository(
            rastehs = listOf(sampleRasteh(10L)),
            locations = mapOf(10L to listOf(sampleLocation(20L))),
            shops = listOf(sampleShop(id = 30L, locationId = 20L, ownerUserId = 40L)),
        )
        val interaction = FakeInteractionRepository(listOf(sampleConversation(id = 70L, shopId = 30L)))
        val vm = SafeMeetupSpotsViewModel(meetupRepo, marketplace, interaction)

        vm.load()
        advanceUntilIdle()

        assertEquals(20L, vm.selectedContextId.value)
        assertEquals(1, vm.handoverTargets.value.size)
        assertEquals(40L, vm.handoverTargets.value.first().secondaryId)
        assertIs<CapabilityUiState.Ready<List<SafeMeetupSpot>>>(vm.state.value)

        var invalidResult: Boolean? = null
        vm.proposeHandover(0L, 5L, 40L, "2026-12-30T10:00:00Z") { invalidResult = it }
        assertEquals(false, invalidResult)
        vm.proposeHandover(70L, 5L, 40L, "   ") { invalidResult = it }
        assertEquals(false, invalidResult)
        assertTrue(proposeCalls.isEmpty())

        var validResult: Boolean? = null
        vm.proposeHandover(70L, 5L, 40L, " 2026-12-30T10:00:00Z ") { validResult = it }
        advanceUntilIdle()
        assertEquals(true, validResult)
        assertEquals(listOf(Triple(70L, 40L, "2026-12-30T10:00:00Z")), proposeCalls)
    }

    @Test
    fun sellerTrustCardViewModel_passesOrderVsShopReferenceAndRefreshes() = runTest(testDispatcher) {
        val claims = mutableListOf<Triple<String, Long, String>>()
        var cardLoads = 0
        val scorecardRepo = object : SellerScorecardRepository {
            override suspend fun getPublicTrustCard(shopLocationId: Long): AppResult<PublicTrustCard> {
                cardLoads++
                return AppResult.Success(PublicTrustCard(shopLocationId = shopLocationId, tier = "GOLD"))
            }
            override suspend fun openGuaranteeClaim(shopLocationId: Long, referenceType: String, referenceId: Long, reason: String): AppResult<GuaranteeClaim> {
                claims.add(Triple(referenceType, referenceId, reason))
                return AppResult.Success(GuaranteeClaim(id = 1L, shopLocationId = shopLocationId, referenceType = referenceType, referenceId = referenceId, reason = reason))
            }
            override suspend fun listMyClaims() = AppResult.Success(emptyList<GuaranteeClaim>())
        }
        val marketplace = FakeMarketplaceRepository(
            shops = listOf(sampleShop(id = 30L)),
            orders = listOf(sampleOrder(id = 50L, shopId = 30L)),
        )
        val vm = SellerTrustCardViewModel(scorecardRepo, marketplace)

        vm.load()
        advanceUntilIdle()
        assertEquals(30L, vm.selectedContextId.value)
        assertEquals(1, vm.claimOrders.value.size)
        assertIs<CapabilityUiState.Ready<PublicTrustCard>>(vm.state.value)

        var res1 = false
        vm.openGuaranteeClaim(30L, "تاخیر", orderId = 50L) { res1 = it }
        advanceUntilIdle()
        assertTrue(res1)

        var res2 = false
        vm.openGuaranteeClaim(30L, "عدم تطابق", orderId = 0L) { res2 = it }
        advanceUntilIdle()
        assertTrue(res2)

        var invalid = true
        vm.openGuaranteeClaim(0L, "نامعتبر") { invalid = it }
        assertFalse(invalid)

        assertEquals(
            listOf(Triple("ORDER", 50L, "تاخیر"), Triple("SHOP", 30L, "عدم تطابق")),
            claims,
        )
        assertEquals(3, cardLoads)
    }

    @Test
    fun commerceChatToolsViewModel_resolvesConversationAndAcceptsOfferCard() = runTest(testDispatcher) {
        var acceptShouldSucceed = true
        var loadCalls = 0
        val chatToolsRepo = object : ChatToolsRepository {
            override suspend fun listQuickReplies(shopLocationId: Long): AppResult<List<MerchantQuickReply>> {
                loadCalls++
                return AppResult.Success(listOf(MerchantQuickReply(id = 1L, shopLocationId = shopLocationId, titleFa = "ارسال امروز")))
            }
            override suspend fun listConversationOfferCards(conversationId: Long) = AppResult.Success(
                listOf(ChatOfferCard(id = 33L, conversationId = conversationId, titleFa = "پیشنهاد ویژه")),
            )
            override suspend fun acceptOfferCard(cardId: Long): AppResult<ChatOfferCard> =
                if (acceptShouldSucceed) AppResult.Success(ChatOfferCard(id = cardId, status = "ACCEPTED"))
                else AppResult.Error(message = "Conflict", code = 409)
        }
        val interaction = FakeInteractionRepository(listOf(sampleConversation(id = 70L, shopId = 30L)))
        val vm = CommerceChatToolsViewModel(chatToolsRepo, interaction)

        vm.load()
        advanceUntilIdle()
        assertEquals(70L, vm.selectedConversationId.value)
        assertEquals(30L, vm.selectedShopId.value)
        assertIs<CapabilityUiState.Ready<CommerceChatToolsUiData>>(vm.state.value)

        var accepted = false
        vm.acceptOfferCard(33L) { accepted = it }
        advanceUntilIdle()
        assertTrue(accepted)
        assertEquals(2, loadCalls)

        acceptShouldSucceed = false
        vm.acceptOfferCard(33L) { accepted = it }
        advanceUntilIdle()
        assertFalse(accepted)
        assertEquals(2, loadCalls)
    }

    @Test
    fun surplusBagsViewModel_handlesEmptyReserveAndFailure() = runTest(testDispatcher) {
        var bags = emptyList<SurplusLocalBag>()
        var reserveResult: AppResult<SurplusBagReservation> = AppResult.Success(SurplusBagReservation(id = 1L, bagId = 19L))
        val repo = object : SurplusBagRepository {
            override suspend fun listToday() = AppResult.Success(bags)
            override suspend fun reserveBag(bagId: Long, quantity: Int) = reserveResult
        }
        val vm = SurplusBagsViewModel(repo)

        vm.load()
        advanceUntilIdle()
        assertIs<CapabilityUiState.Empty>(vm.state.value)

        bags = listOf(SurplusLocalBag(id = 19L, titleFa = "بسته عصرانه"))
        var reserved = false
        vm.reserveBag(19L) { reserved = it }
        advanceUntilIdle()
        assertTrue(reserved)
        assertIs<CapabilityUiState.Ready<List<SurplusLocalBag>>>(vm.state.value)

        reserveResult = AppResult.Error(message = "Sold out", code = 409)
        vm.reserveBag(19L) { reserved = it }
        advanceUntilIdle()
        assertFalse(reserved)
    }

    @Test
    fun indoorDirectoryViewModel_verifiesOfflinePackChecksum() = runTest(testDispatcher) {
        var checksum = "sha256-abc"
        val repo = object : IndoorDirectoryRepository {
            override suspend fun listBuildings(clusterId: Long) = AppResult.Success(
                listOf(IndoorBuilding(id = 9L, clusterId = clusterId, nameFa = "پاساژ نور")),
            )
            override suspend fun getOfflinePack(buildingId: Long) = AppResult.Success(
                OfflineBuildingPack(buildingId = buildingId, nameFa = "پاساژ نور", sha256Checksum = checksum),
            )
        }
        val marketplace = FakeMarketplaceRepository(
            rastehs = listOf(sampleRasteh(10L)),
            locations = mapOf(10L to listOf(sampleLocation(20L))),
        )
        val vm = IndoorDirectoryViewModel(repo, marketplace)

        vm.load()
        advanceUntilIdle()
        assertEquals(20L, vm.selectedContextId.value)
        assertIs<CapabilityUiState.Ready<OfflineBuildingPack>>(vm.state.value)

        var verified = false
        vm.refreshAndVerifyOfflinePack(9L) { verified = it }
        advanceUntilIdle()
        assertTrue(verified)

        checksum = "   "
        vm.refreshAndVerifyOfflinePack(9L) { verified = it }
        advanceUntilIdle()
        assertFalse(verified)
    }

    @Test
    fun remainingCapabilityViewModels_autoSelectFirstRealContextOption() = runTest(testDispatcher) {
        val marketplace = FakeMarketplaceRepository(
            rastehs = listOf(sampleRasteh(10L)),
            locations = mapOf(10L to listOf(sampleLocation(20L))),
            shops = listOf(sampleShop(id = 30L)),
            orders = listOf(sampleOrder(id = 50L)),
            products = listOf(sampleProduct(id = 60L)),
        )

        val shopDirVm = ShopDirectoryViewModel(marketplace)
        shopDirVm.load()
        advanceUntilIdle()
        assertEquals(30L, shopDirVm.selectedContextId.value)
        assertIs<CapabilityUiState.Ready<Pair<Long, ShopDirectorySummaryUi>>>(shopDirVm.state.value)

        val basketVm = BasketOptimizerViewModel(
            object : BasketOptimizerRepository {
                override suspend fun listCategorySpecs(categoryId: Long) = AppResult.Success(listOf(CategorySpecDefinition(id = 1L, categoryId = categoryId, specKey = "watt")))
                override suspend fun evaluateBasket(demand: List<BasketDemandItem>, candidates: List<CandidateShopOffer>, targetClusterId: Long?) = AppResult.Success(BasketOptimizationResult())
                override suspend fun listMyShoppingLists() = AppResult.Success(emptyList<ShoppingListSummary>())
            },
            marketplace,
        )
        basketVm.load()
        advanceUntilIdle()
        assertEquals(10L, basketVm.selectedContextId.value)
        assertIs<CapabilityUiState.Ready<BasketOptimizerUiData>>(basketVm.state.value)

        val reviewsVm = VerifiedReviewsViewModel(
            object : VerifiedReviewRepository {
                override suspend fun getShopReviews(shopLocationId: Long) = AppResult.Success(ShopReviewsOverview(shopLocationId = shopLocationId, summary = ReviewSummary(totalCount = 3)))
                override suspend fun listShopQa(shopLocationId: Long) = AppResult.Success(emptyList<PublicQaThread>())
            },
            marketplace,
        )
        reviewsVm.load()
        advanceUntilIdle()
        assertEquals(30L, reviewsVm.selectedContextId.value)
        assertIs<CapabilityUiState.Ready<VerifiedReviewsUiData>>(reviewsVm.state.value)

        val subVm = SubstitutionProposalsViewModel(
            object : SubstitutionRepository {
                override suspend fun listByOrder(orderId: Long) = AppResult.Success(listOf(SubstitutionProposal(id = 1L, orderId = orderId)))
                override suspend fun decide(proposalId: Long, approve: Boolean) = AppResult.Success(SubstitutionProposal(id = proposalId, status = if (approve) "APPROVED" else "REJECTED"))
            },
            marketplace,
        )
        subVm.load()
        advanceUntilIdle()
        assertEquals(50L, subVm.selectedContextId.value)
        assertIs<CapabilityUiState.Ready<List<SubstitutionProposal>>>(subVm.state.value)

        val wholesaleVm = WholesaleB2bViewModel(
            object : WholesaleRepository {
                override suspend fun listTiers(offerId: Long) = AppResult.Success(listOf(WholesalePriceTier(id = 1L, offerId = offerId)))
                override suspend fun listMyProformas() = AppResult.Success(emptyList<ProformaInvoice>())
            },
            marketplace,
        )
        wholesaleVm.load()
        advanceUntilIdle()
        assertEquals(60L, wholesaleVm.selectedContextId.value)
        assertIs<CapabilityUiState.Ready<WholesaleB2bUiData>>(wholesaleVm.state.value)

        val demandVm = DemandRadarViewModel(
            object : DemandRadarRepository {
                override suspend fun getClusterDemandRadar(clusterId: Long) = AppResult.Success(listOf(DemandRadarItem(normalizedQuery = "لامپ", searchCount = 12)))
                override suspend fun benchmarkPrice(myPriceMinorUnits: Long, localPricesMinorUnits: List<Long>) = AppResult.Success(PriceCompetitivenessReport())
            },
            marketplace,
        )
        demandVm.load()
        advanceUntilIdle()
        assertEquals(20L, demandVm.selectedContextId.value)
        assertIs<CapabilityUiState.Ready<DemandRadarUiData>>(demandVm.state.value)
    }
}
