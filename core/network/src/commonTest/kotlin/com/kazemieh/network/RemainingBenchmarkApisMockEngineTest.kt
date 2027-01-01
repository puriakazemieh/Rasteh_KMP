package com.kazemieh.network

import com.kazemieh.common.AppResult
import com.kazemieh.network.basket.BasketDemandItemDto
import com.kazemieh.network.basket.BasketOptimizerApiImpl
import com.kazemieh.network.basket.CandidateShopOfferDto
import com.kazemieh.network.basket.EvaluateBasketRequestDto
import com.kazemieh.network.ecosystem.EcosystemPromotionApiImpl
import com.kazemieh.network.insights.BenchmarkPriceRequestDto
import com.kazemieh.network.insights.DemandRadarApiImpl
import com.kazemieh.network.logistics.LocalLogisticsApiImpl
import com.kazemieh.network.loyalty.LoyaltyApiImpl
import com.kazemieh.network.neighborhood.NeighborhoodApiImpl
import com.kazemieh.network.reviews.VerifiedReviewApiImpl
import com.kazemieh.network.safety.ChatSafetyApiImpl
import com.kazemieh.network.storefront.StorefrontFeedApiImpl
import com.kazemieh.network.substitution.SubstitutionApiImpl
import com.kazemieh.network.waitlist.WaitlistApiImpl
import com.kazemieh.network.wholesale.WholesaleApiImpl
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class RemainingBenchmarkApisMockEngineTest {

    private val jsonHeaders = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())

    private fun jsonClient(
        handler: MockRequestHandleScope.(HttpRequestData) -> HttpResponseData,
    ): HttpClient = HttpClient(MockEngine(handler)) {
        expectSuccess = false
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
    }

    @Test
    fun accountFollowsAndSellerQuotesUseServerIdentifiers() = runTest {
        val client = jsonClient { request ->
            when (request.url.encodedPath) {
                "/api/v1/trust/follows" -> {
                    assertEquals(HttpMethod.Get, request.method)
                    respond("""[{"id":"f","shopLocationId":"location","notifyRestock":false,"userId":1}]""", HttpStatusCode.OK, jsonHeaders)
                }
                "/api/v1/rfqs/inbox" -> {
                    assertEquals(HttpMethod.Get, request.method)
                    assertEquals("cluster", request.url.parameters["clusterId"])
                    respond("""[{"id":"request","title":"کفش","quantity":6}]""", HttpStatusCode.OK, jsonHeaders)
                }
                "/api/v1/rfqs/request/quotes" -> {
                    assertEquals(HttpMethod.Post, request.method)
                    respond("""{"id":"q","rfqId":"request","shopLocationId":"location","priceMinorUnits":20}""", HttpStatusCode.OK, jsonHeaders)
                }
                else -> error(request.url.toString())
            }
        }
        try {
            val follows = com.kazemieh.network.trust.TrustApiImpl(client).listFollows()
            assertEquals(false, follows.single().notifyRestock)
            val api = com.kazemieh.network.rfq.RfqApiImpl(client)
            val request = api.clusterInbox("cluster").single()
            assertEquals(6, request.quantity)
            val body = com.kazemieh.network.rfq.SubmitQuoteDto("location", 20, null, 24)
            assertEquals(20L, api.submitQuote(request.id, body).priceMinorUnits)
        } finally {
            client.close()
        }
    }

    @Test
    fun `basket optimizer decodes specs and evaluation and propagates 400 error`() = runTest {
        val paths = mutableListOf<String>()
        val client = jsonClient { req ->
            paths.add("${req.method.value} ${req.url.encodedPath}")
            when (req.url.encodedPath) {
                "/api/v1/categories/3/specs" -> respond(
                    content = """[{"id":1,"categoryId":3,"specKey":"watt","labelFa":"توان","dataType":"ENUM","unitFa":"W","filterable":true}]""",
                    status = HttpStatusCode.OK,
                    headers = jsonHeaders,
                )
                "/api/v1/basket-optimizer/evaluate" -> respond(
                    content = """{"bestSingleShop":{"shopLocationIds":[5],"totalMinorUnits":250000,"currency":"IRR","coveredAllItems":true,"missingProductKeys":[],"allocations":[]},"warnings":[]}""",
                    status = HttpStatusCode.OK,
                    headers = jsonHeaders,
                )
                else -> respond("""{"message":"Bad request"}""", HttpStatusCode.BadRequest, jsonHeaders)
            }
        }
        val api = BasketOptimizerApiImpl(client)
        val specs = assertIs<AppResult.Success<*>>(api.listCategorySpecs(3L))
        val eval = assertIs<AppResult.Success<*>>(
            api.evaluateBasket(
                EvaluateBasketRequestDto(
                    demand = listOf(BasketDemandItemDto("lamp-12w", 2)),
                    candidates = listOf(CandidateShopOfferDto(5L, 1L, 9L, "lamp-12w", 125000L, 10)),
                    targetClusterId = 1L,
                ),
            ),
        )
        val listsErr = assertIs<AppResult.Error>(api.listMyShoppingLists())

        assertTrue(paths.contains("GET /api/v1/categories/3/specs"))
        assertTrue(paths.contains("POST /api/v1/basket-optimizer/evaluate"))
        assertEquals(400, listsErr.code)
        assertEquals(250000L, (eval.data as com.kazemieh.network.basket.BasketOptimizationResultDto).bestSingleShop?.totalMinorUnits)
        assertEquals(1, (specs.data as List<*>).size)
        client.close()
    }

    @Test
    fun `ecosystem promotion lists flash deals and revokes plugin with 403 handling`() = runTest {
        var revokeMethod: HttpMethod? = null
        val client = jsonClient { req ->
            when (req.url.encodedPath) {
                "/api/v1/flash-deals/today" -> respond(
                    content = """[{"id":2,"shopLocationId":5,"offerId":8,"referenceBasePriceMinorUnits":100000,"dealPriceMinorUnits":80000,"discountPercent":20,"startsAt":"","endsAt":"","active":true}]""",
                    status = HttpStatusCode.OK,
                    headers = jsonHeaders,
                )
                else -> {
                    revokeMethod = req.method
                    respond("""{"message":"Forbidden"}""", HttpStatusCode.Forbidden, jsonHeaders)
                }
            }
        }
        val api = EcosystemPromotionApiImpl(client)
        val deals = assertIs<AppResult.Success<List<com.kazemieh.network.ecosystem.LocalFlashDealDto>>>(api.listTodayFlashDeals()).data
        val err = assertIs<AppResult.Error>(api.revokeShopPlugin(5L, 9L))

        assertEquals(20, deals.single().discountPercent)
        assertEquals(HttpMethod.Delete, revokeMethod)
        assertEquals(403, err.code)
        client.close()
    }

    @Test
    fun `demand radar fetches items and posts price benchmark`() = runTest {
        val client = jsonClient { req ->
            if (req.method == HttpMethod.Get) {
                respond("""[{"normalizedQuery":"سیم برق","searchCount":25,"zeroResultCount":3,"windowDate":"2026-12-28"}]""", HttpStatusCode.OK, jsonHeaders)
            } else {
                respond("""{"myPriceMinorUnits":100,"localMedianMinorUnits":120,"localMinMinorUnits":95,"diffFromMedianMinorUnits":-20,"diffPercent":-16,"position":"BELOW_MEDIAN"}""", HttpStatusCode.OK, jsonHeaders)
            }
        }
        val api = DemandRadarApiImpl(client)
        val radar = assertIs<AppResult.Success<List<com.kazemieh.network.insights.DemandRadarItemDto>>>(api.getClusterDemandRadar(2L)).data
        val report = assertIs<AppResult.Success<com.kazemieh.network.insights.PriceCompetitivenessReportDto>>(
            api.benchmarkPrice(BenchmarkPriceRequestDto(100L, listOf(95L, 120L, 150L))),
        ).data

        assertEquals(25, radar.single().searchCount)
        assertEquals("BELOW_MEDIAN", report.position)
        client.close()
    }

    @Test
    fun `local logistics sends query params and handles POD 409 conflict`() = runTest {
        var capturedMode: String? = null
        var capturedDist: String? = null
        val client = jsonClient { req ->
            when (req.url.encodedPath) {
                "/api/v1/shops/5/delivery-quote" -> {
                    capturedMode = req.url.parameters["mode"]
                    capturedDist = req.url.parameters["distanceKm"]
                    respond("""{"shopLocationId":5,"mode":"LOCAL_COURIER","deliveryFeeMinorUnits":45000,"currency":"IRR","sameDayAvailable":true}""", HttpStatusCode.OK, jsonHeaders)
                }
                else -> respond("""{"message":"Invalid POD"}""", HttpStatusCode.Conflict, jsonHeaders)
            }
        }
        val api = LocalLogisticsApiImpl(client)
        val quote = assertIs<AppResult.Success<com.kazemieh.network.logistics.DeliveryQuoteDto>>(api.quoteDelivery(5L, "LOCAL_COURIER", 4)).data
        val podErr = assertIs<AppResult.Error>(api.verifyPod(12L, "0000"))

        assertEquals("LOCAL_COURIER", capturedMode)
        assertEquals("4", capturedDist)
        assertEquals(45000L, quote.deliveryFeeMinorUnits)
        assertEquals(409, podErr.code)
        client.close()
    }

    @Test
    fun `loyalty neighborhood and waitlist APIs decode list payloads`() = runTest {
        val client = jsonClient { req ->
            when (req.url.encodedPath) {
                "/api/v1/loyalty/shops/5/programs" -> respond("""[{"id":1,"shopLocationId":5,"titleFa":"کارت وفاداری","requiredStamps":5,"rewardDescriptionFa":"۱۰٪ تخفیف"}]""", HttpStatusCode.OK, jsonHeaders)
                "/api/v1/loyalty/cards/mine" -> respond("""[{"id":3,"programId":1,"shopLocationId":5,"stampsEarned":4,"redeemedCount":0}]""", HttpStatusCode.OK, jsonHeaders)
                "/api/v1/neighborhoods/cities/1/circles" -> respond("""[{"id":4,"cityId":1,"districtSlug":"lalehzar","nameFa":"لاله‌زار"}]""", HttpStatusCode.OK, jsonHeaders)
                "/api/v1/neighborhoods/4/faves/leaderboard" -> respond("""[{"shopLocationId":5,"voteCount":19}]""", HttpStatusCode.OK, jsonHeaders)
                "/api/v1/waitlist/mine" -> respond("""[{"id":7,"shopLocationId":5,"queueNumber":3,"estimatedWaitMinutes":12,"status":"WAITING"}]""", HttpStatusCode.OK, jsonHeaders)
                else -> respond("""[{"id":8,"shopLocationId":5,"titleFa":"هدیه حضور","rewardDescriptionFa":"ارسال رایگان","maxRedemptionsPerUser":1}]""", HttpStatusCode.OK, jsonHeaders)
            }
        }
        val loyalty = LoyaltyApiImpl(client)
        val neighborhood = NeighborhoodApiImpl(client)
        val waitlist = WaitlistApiImpl(client)

        assertEquals(4, assertIs<AppResult.Success<List<com.kazemieh.network.loyalty.UserStampCardDto>>>(loyalty.listMyCards()).data.single().stampsEarned)
        assertEquals(5, assertIs<AppResult.Success<List<com.kazemieh.network.loyalty.ShopStampProgramDto>>>(loyalty.listPrograms(5L)).data.single().requiredStamps)
        assertEquals("lalehzar", assertIs<AppResult.Success<List<com.kazemieh.network.neighborhood.NeighborhoodCircleDto>>>(neighborhood.listCircles(1L)).data.single().districtSlug)
        assertEquals(19, assertIs<AppResult.Success<List<com.kazemieh.network.neighborhood.NeighborhoodFaveRankDto>>>(neighborhood.getLeaderboard(4L, "lighting", "2026-W52")).data.single().voteCount)
        assertEquals(3, assertIs<AppResult.Success<List<com.kazemieh.network.waitlist.WaitlistTicketDto>>>(waitlist.listMyTickets()).data.single().queueNumber)
        assertEquals(8L, assertIs<AppResult.Success<List<com.kazemieh.network.waitlist.CheckInOfferDto>>>(waitlist.listCheckInOffers(5L)).data.single().id)
        client.close()
    }

    @Test
    fun `verified review storefront and wholesale APIs decode nested payloads`() = runTest {
        val client = jsonClient { req ->
            when (req.url.encodedPath) {
                "/api/v1/shops/5/verified-reviews" -> respond("""{"shopLocationId":5,"summary":{"totalCount":4,"verifiedCount":3,"unverifiedCount":1,"verifiedSharePercent":75,"weightedAverageScore":4.7},"reviews":[]}""", HttpStatusCode.OK, jsonHeaders)
                "/api/v1/shops/5/qa" -> respond("""[{"question":{"id":1,"shopLocationId":5,"questionText":"موجود است؟"},"answers":[]}]""", HttpStatusCode.OK, jsonHeaders)
                "/api/v1/shops/5/storefront" -> respond("""{"shopLocationId":5,"tagline":"تخصصی برق","storyMarkdown":"","qrPublicPath":"/s/5","portfolios":[],"collections":[]}""", HttpStatusCode.OK, jsonHeaders)
                "/api/v1/shops/5/feed-runs" -> respond("""[{"id":9,"connectionId":2,"shopLocationId":5,"status":"COMPLETED","processedCount":50,"succeededCount":49,"failedCount":1,"rowErrorsJson":"[]"}]""", HttpStatusCode.OK, jsonHeaders)
                "/api/v1/wholesale/offers/14/tiers" -> respond("""[{"id":1,"offerId":14,"minQuantity":10,"unitPriceMinorUnits":90000}]""", HttpStatusCode.OK, jsonHeaders)
                else -> respond("""[{"id":2,"invoiceNumber":"PF-100","shopLocationId":5,"buyerBusinessName":"شرکت نور","subtotalMinorUnits":900000,"taxMinorUnits":81000,"totalMinorUnits":981000,"status":"ISSUED","validUntil":"2027-01-10"}]""", HttpStatusCode.OK, jsonHeaders)
            }
        }
        val reviews = VerifiedReviewApiImpl(client)
        val storefront = StorefrontFeedApiImpl(client)
        val wholesale = WholesaleApiImpl(client)

        assertEquals(75, assertIs<AppResult.Success<com.kazemieh.network.reviews.ShopReviewsOverviewDto>>(reviews.getShopReviews(5L)).data.summary.verifiedSharePercent)
        assertEquals(1, assertIs<AppResult.Success<List<*>>>(reviews.listShopQa(5L)).data.size)
        assertEquals("/s/5", assertIs<AppResult.Success<com.kazemieh.network.storefront.PublicStorefrontDto>>(storefront.getPublicStorefront(5L)).data.qrPublicPath)
        assertEquals(49, assertIs<AppResult.Success<List<com.kazemieh.network.storefront.FeedSyncRunDto>>>(storefront.listSyncRuns(5L)).data.single().succeededCount)
        assertEquals(10, assertIs<AppResult.Success<List<com.kazemieh.network.wholesale.WholesalePriceTierDto>>>(wholesale.listTiers(14L)).data.single().minQuantity)
        assertEquals(981000L, assertIs<AppResult.Success<List<com.kazemieh.network.wholesale.ProformaInvoiceDto>>>(wholesale.listMyProformas()).data.single().totalMinorUnits)
        client.close()
    }

    @Test
    fun `chat safety and substitution propagate HTTP errors via safeHttpCall`() = runTest {
        val client = jsonClient { req ->
            when (req.url.encodedPath) {
                "/api/v1/chat/safety/scan" -> respond("""{"flagged":true,"highestSeverity":"HIGH","findings":[{"ruleCode":"CARD_PHISHING","severity":"HIGH","warningBannerFa":"هشدار"}],"primaryWarningBannerFa":"هشدار"}""", HttpStatusCode.OK, jsonHeaders)
                "/api/v1/chat/blocks/8" -> respond("""{"message":"Forbidden"}""", HttpStatusCode.Forbidden, jsonHeaders)
                "/api/v1/orders/11/substitutions" -> respond("""[{"id":7,"orderId":11,"shopLocationId":5,"originalOfferId":1,"proposedOfferId":2,"proposedTitleFa":"جایگزین","originalPriceMinorUnits":100,"proposedPriceMinorUnits":110,"priceDeltaMinorUnits":10,"status":"PENDING","expiresAt":""}]""", HttpStatusCode.OK, jsonHeaders)
                else -> respond("""{"message":"Not found"}""", HttpStatusCode.NotFound, jsonHeaders)
            }
        }
        val safety = ChatSafetyApiImpl(client)
        val sub = SubstitutionApiImpl(client)

        val scan = assertIs<AppResult.Success<com.kazemieh.network.safety.ChatSafetyScanResultDto>>(safety.scanMessage(1L, "شماره کارت")).data
        val unblockErr = assertIs<AppResult.Error>(safety.unblockUser(8L))
        val list = assertIs<AppResult.Success<List<com.kazemieh.network.substitution.SubstitutionProposalDto>>>(sub.listByOrder(11L)).data
        val decideErr = assertIs<AppResult.Error>(sub.decide(7L, true))

        assertTrue(scan.flagged)
        assertEquals(403, unblockErr.code)
        assertEquals(10L, list.single().priceDeltaMinorUnits)
        assertEquals(404, decideErr.code)
        client.close()
    }
}
