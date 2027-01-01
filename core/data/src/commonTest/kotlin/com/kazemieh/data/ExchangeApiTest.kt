package com.kazemieh.data

import com.kazemieh.common.AppResult
import com.kazemieh.common.exchange.*
import com.kazemieh.data.exchange.ExchangeRepositoryImpl
import com.kazemieh.network.exchange.ExchangeApi
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.*
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlin.test.*

class ExchangeApiTest {
    @Test
    fun moderationAndCreditAreScopedAndRejectedMutationsAreErrors() = runTest {
        val calls = mutableListOf<String>()
        val client = HttpClient(MockEngine { req ->
            val path = req.url.encodedPath
            calls.add(req.method.value + " " + path)
            val reply = when (path) {
                "/api/v1/exchange/ads" -> """{"id":"id","category":"کالا","title":"آگهی","description":"شرح","city":"تهران","neighborhood":"بهار","price":3200,"used":true,"state":"PENDING","views":0,"revision":0,"submittedAt":"now"}"""
                "/api/v1/exchange/credit/products/8" -> """{"productId":8,"title":"کالا","total":5000,"ceiling":10000,"available":9800,"dues":[{"number":1,"date":"2026-12-31","amount":1250,"paid":false}]}"""
                else -> null
            }
            respond(reply ?: "{}", if (reply != null) HttpStatusCode.OK else HttpStatusCode.Forbidden,
                headersOf(HttpHeaders.ContentType, "application/json"))
        }) { install(ContentNegotiation) { json() } }
        try {
            val repo = ExchangeRepositoryImpl(ExchangeApi(client))
            val ad = assertIs<AppResult.Success<Listing>>(repo.create(ListingInput("id",1,2,"آگهی","شرح","بهار",true,3200)))
            assertEquals("PENDING", ad.data.state)
            assertIs<AppResult.Error>(repo.review(ad.data.id, AdAction(0,"APPROVE")))
            val quote = assertIs<AppResult.Success<CreditPlan>>(repo.quote(8)).data
            assertEquals(1250L, quote.dues.single().amount)
            assertIs<AppResult.Error>(repo.purchase(Purchase("abc", 8, quote.total, quote.dues)))
            assertIs<AppResult.Error>(repo.pay(7, PayDue(2,1250)))
            assertIs<AppResult.Error>(repo.payout(3, Payout("bad",5000,listOf(7))))
            assertEquals(listOf("POST /api/v1/exchange/ads", "POST /api/admin/exchange/ads/id/review",
                "GET /api/v1/exchange/credit/products/8", "POST /api/v1/exchange/credit/orders",
                "POST /api/v1/exchange/credit/orders/7/pay", "POST /api/v1/exchange/payouts/3"), calls)
        } finally { client.close() }
    }
}
