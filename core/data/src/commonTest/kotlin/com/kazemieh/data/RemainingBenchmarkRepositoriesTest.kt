package com.kazemieh.data

import com.kazemieh.common.AppResult
import com.kazemieh.data.basket.BasketOptimizerRepositoryImpl
import com.kazemieh.data.ecosystem.EcosystemPromotionRepositoryImpl
import com.kazemieh.data.insights.DemandRadarRepositoryImpl
import com.kazemieh.data.logistics.LocalLogisticsRepositoryImpl
import com.kazemieh.data.loyalty.LoyaltyRepositoryImpl
import com.kazemieh.data.neighborhood.NeighborhoodRepositoryImpl
import com.kazemieh.data.reviews.VerifiedReviewRepositoryImpl
import com.kazemieh.data.safety.ChatSafetyRepositoryImpl
import com.kazemieh.data.storefront.StorefrontFeedRepositoryImpl
import com.kazemieh.data.substitution.SubstitutionRepositoryImpl
import com.kazemieh.data.waitlist.WaitlistRepositoryImpl
import com.kazemieh.data.wholesale.WholesaleRepositoryImpl
import com.kazemieh.domain.basket.BasketDemandItem
import com.kazemieh.domain.basket.CandidateShopOffer
import com.kazemieh.network.basket.*
import com.kazemieh.network.ecosystem.*
import com.kazemieh.network.insights.*
import com.kazemieh.network.logistics.*
import com.kazemieh.network.loyalty.*
import com.kazemieh.network.neighborhood.*
import com.kazemieh.network.reviews.*
import com.kazemieh.network.safety.*
import com.kazemieh.network.storefront.*
import com.kazemieh.network.substitution.*
import com.kazemieh.network.waitlist.*
import com.kazemieh.network.wholesale.*
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class RemainingBenchmarkRepositoriesTest {

    @Test
    fun basketOptimizerRepositoryMapsSpecsEvaluationAndErrors() = runTest {
        val repo = BasketOptimizerRepositoryImpl(object : BasketOptimizerApi {
            override suspend fun listCategorySpecs(categoryId: Long) = AppResult.Success(
                listOf(CategorySpecDefinitionDto(id = 1L, categoryId = categoryId, specKey = "voltage", labelFa = "ولتاژ")),
            )
            override suspend fun evaluateBasket(request: EvaluateBasketRequestDto) = AppResult.Success(
                BasketOptimizationResultDto(
                    bestSingleShop = BasketPlanOptionDto(shopLocationIds = listOf(5L), totalMinorUnits = 200_000L, coveredAllItems = true),
                ),
            )
            override suspend fun listMyShoppingLists() = AppResult.Error("Unauthorized", code = 401)
        })

        val specs = assertIs<AppResult.Success<List<com.kazemieh.domain.basket.CategorySpecDefinition>>>(repo.listCategorySpecs(3L)).data
        val eval = assertIs<AppResult.Success<com.kazemieh.domain.basket.BasketOptimizationResult>>(
            repo.evaluateBasket(listOf(BasketDemandItem("lamp", 2)), listOf(CandidateShopOffer(5L, 1L, 9L, "lamp", 100_000L, 4)), 1L),
        ).data
        val err = assertIs<AppResult.Error>(repo.listMyShoppingLists())

        assertEquals("voltage", specs.single().specKey)
        assertEquals(200_000L, eval.bestSingleShop?.totalMinorUnits)
        assertEquals(401, err.code)
    }

    @Test
    fun ecosystemPromotionAndDemandRadarRepositoriesMapData() = runTest {
        val ecoRepo = EcosystemPromotionRepositoryImpl(object : EcosystemPromotionApi {
            override suspend fun listTodayFlashDeals() = AppResult.Success(listOf(LocalFlashDealDto(id = 2L, discountPercent = 25)))
            override suspend fun listShopPlacements(shopLocationId: Long) = AppResult.Success(listOf(SponsoredPlacementDto(id = 3L, shopLocationId = shopLocationId)))
            override suspend fun listShopPlugins(shopLocationId: Long) = AppResult.Success(emptyList<PartnerInstallationDto>())
            override suspend fun revokeShopPlugin(shopLocationId: Long, installationId: Long) = AppResult.Error("Forbidden", code = 403)
        })
        val radarRepo = DemandRadarRepositoryImpl(object : DemandRadarApi {
            override suspend fun getClusterDemandRadar(clusterId: Long) = AppResult.Success(listOf(DemandRadarItemDto(normalizedQuery = "کابل", searchCount = 18)))
            override suspend fun benchmarkPrice(req: BenchmarkPriceRequestDto) = AppResult.Success(PriceCompetitivenessReportDto(position = "BELOW_MEDIAN", diffPercent = -12))
        })

        assertEquals(25, assertIs<AppResult.Success<List<com.kazemieh.domain.ecosystem.LocalFlashDeal>>>(ecoRepo.listTodayFlashDeals()).data.single().discountPercent)
        assertEquals(403, assertIs<AppResult.Error>(ecoRepo.revokeShopPlugin(1L, 2L)).code)
        assertEquals(18, assertIs<AppResult.Success<List<com.kazemieh.domain.insights.DemandRadarItem>>>(radarRepo.getClusterDemandRadar(1L)).data.single().searchCount)
        assertEquals("BELOW_MEDIAN", assertIs<AppResult.Success<com.kazemieh.domain.insights.PriceCompetitivenessReport>>(radarRepo.benchmarkPrice(100L, listOf(120L))).data.position)
    }

    @Test
    fun logisticsLoyaltyNeighborhoodAndWaitlistRepositoriesMapData() = runTest {
        val logistics = LocalLogisticsRepositoryImpl(object : LocalLogisticsApi {
            override suspend fun quoteDelivery(shopLocationId: Long, mode: String, distanceKm: Int) = AppResult.Success(DeliveryQuoteDto(shopLocationId, mode, 45_000L))
            override suspend fun verifyPod(shipmentId: Long, podCode: String) = AppResult.Error("Conflict", code = 409)
            override suspend fun listShipmentsForOrder(orderId: Long) = AppResult.Success(listOf(ShipmentSummaryDto(id = 4L, orderId = orderId, status = "DELIVERED")))
        })
        val loyalty = LoyaltyRepositoryImpl(object : LoyaltyApi {
            override suspend fun listPrograms(shopLocationId: Long) = AppResult.Success(listOf(ShopStampProgramDto(id = 1L, requiredStamps = 6)))
            override suspend fun listMyCards() = AppResult.Success(listOf(UserStampCardDto(id = 2L, stampsEarned = 3)))
        })
        val neighborhood = NeighborhoodRepositoryImpl(object : NeighborhoodApi {
            override suspend fun listCircles(cityId: Long) = AppResult.Success(listOf(NeighborhoodCircleDto(id = 5L, districtSlug = "lalehzar")))
            override suspend fun getLeaderboard(circleId: Long, categorySlug: String, seasonKey: String) = AppResult.Success(listOf(NeighborhoodFaveRankDto(shopLocationId = 9L, voteCount = 14)))
            override suspend fun listBulletins(circleId: Long) = AppResult.Success(listOf(NeighborhoodBulletinDto(id = 8L, titleFa = "اطلاعیه")))
        })
        val waitlist = WaitlistRepositoryImpl(object : WaitlistApi {
            override suspend fun listMyTickets() = AppResult.Success(listOf(WaitlistTicketDto(id = 3L, queueNumber = 7)))
            override suspend fun listCheckInOffers(shopLocationId: Long) = AppResult.Success(listOf(CheckInOfferDto(id = 6L, titleFa = "تخفیف حضور")))
        })

        assertEquals(45_000L, assertIs<AppResult.Success<com.kazemieh.domain.logistics.DeliveryQuote>>(logistics.quoteDelivery(1L, "LOCAL_COURIER", 3)).data.deliveryFeeMinorUnits)
        assertEquals(409, assertIs<AppResult.Error>(logistics.verifyPod(1L, "0000")).code)
        assertEquals(6, assertIs<AppResult.Success<List<com.kazemieh.domain.loyalty.ShopStampProgram>>>(loyalty.listPrograms(1L)).data.single().requiredStamps)
        assertEquals(14, assertIs<AppResult.Success<List<com.kazemieh.domain.neighborhood.NeighborhoodFaveRank>>>(neighborhood.getLeaderboard(5L, "lighting", "2026-W52")).data.single().voteCount)
        assertEquals(7, assertIs<AppResult.Success<List<com.kazemieh.domain.waitlist.WaitlistTicket>>>(waitlist.listMyTickets()).data.single().queueNumber)
    }

    @Test
    fun reviewsChatSafetyStorefrontSubstitutionAndWholesaleMapData() = runTest {
        val reviews = VerifiedReviewRepositoryImpl(object : VerifiedReviewApi {
            override suspend fun getShopReviews(shopLocationId: Long) = AppResult.Success(ShopReviewsOverviewDto(shopLocationId, ReviewSummaryDto(totalCount = 5, verifiedCount = 4, verifiedSharePercent = 80)))
            override suspend fun listShopQa(shopLocationId: Long) = AppResult.Success(listOf(PublicQaThreadDto(PublicQaQuestionDto(id = 1L, questionText = "سوال"), emptyList())))
        })
        val safety = ChatSafetyRepositoryImpl(object : ChatSafetyApi {
            override suspend fun scanMessage(conversationId: Long, body: String) = AppResult.Success(ChatSafetyScanResultDto(flagged = true, highestSeverity = "HIGH"))
            override suspend fun blockUser(blockedUserId: Long, reason: String) = AppResult.Success(ChatUserBlockDto(id = 1L, blockedUserId = blockedUserId))
            override suspend fun unblockUser(blockedUserId: Long) = AppResult.Success(Unit)
            override suspend fun listBlockedUsers() = AppResult.Success(emptyList<ChatUserBlockDto>())
            override suspend fun requestPhoneReveal(shopLocationId: Long, phone: String) = AppResult.Success(PhoneRevealDecisionDto(allowed = true, maskedOrPhone = phone))
            override suspend fun listMySafeDeals() = AppResult.Success(emptyList<SafeDealIntentDto>())
        })
        val storefront = StorefrontFeedRepositoryImpl(object : StorefrontFeedApi {
            override suspend fun getPublicStorefront(shopLocationId: Long) = AppResult.Success(PublicStorefrontDto(shopLocationId, qrPublicPath = "/s/$shopLocationId"))
            override suspend fun listSyncRuns(shopLocationId: Long) = AppResult.Success(listOf(FeedSyncRunDto(id = 2L, succeededCount = 15)))
        })
        val substitution = SubstitutionRepositoryImpl(object : SubstitutionApi {
            override suspend fun listByOrder(orderId: Long) = AppResult.Success(listOf(SubstitutionProposalDto(id = 4L, orderId = orderId, status = "PENDING")))
            override suspend fun decide(proposalId: Long, approve: Boolean) = AppResult.Success(SubstitutionProposalDto(id = proposalId, status = if (approve) "APPROVED" else "REJECTED"))
        })
        val wholesale = WholesaleRepositoryImpl(object : WholesaleApi {
            override suspend fun listTiers(offerId: Long) = AppResult.Success(listOf(WholesalePriceTierDto(id = 1L, offerId = offerId, minQuantity = 10, unitPriceMinorUnits = 50_000L)))
            override suspend fun listMyProformas() = AppResult.Success(listOf(ProformaInvoiceDto(id = 2L, invoiceNumber = "PF-200", totalMinorUnits = 500_000L)))
        })

        assertEquals(80, assertIs<AppResult.Success<com.kazemieh.domain.reviews.ShopReviewsOverview>>(reviews.getShopReviews(5L)).data.summary.verifiedSharePercent)
        assertTrue(assertIs<AppResult.Success<com.kazemieh.domain.safety.ChatSafetyScanResult>>(safety.scanMessage(1L, "test")).data.flagged)
        assertEquals("/s/5", assertIs<AppResult.Success<com.kazemieh.domain.storefront.PublicStorefront>>(storefront.getPublicStorefront(5L)).data.qrPublicPath)
        assertEquals("APPROVED", assertIs<AppResult.Success<com.kazemieh.domain.substitution.SubstitutionProposal>>(substitution.decide(4L, true)).data.status)
        assertEquals(10, assertIs<AppResult.Success<List<com.kazemieh.domain.wholesale.WholesalePriceTier>>>(wholesale.listTiers(9L)).data.single().minQuantity)
    }
}
