package com.kazemieh.network.exchange

import com.kazemieh.common.exchange.*
import com.kazemieh.network.common.safeApiCallRaw
import io.ktor.client.HttpClient
import io.ktor.client.request.*
import io.ktor.http.*

class ExchangeApi(private val client: HttpClient) {
    suspend fun contacted(): List<Listing> = safeApiCallRaw {
        client.get("/api/v1/exchange/ads/contacted")
    }

    suspend fun messages(id: String): List<AdMessage> = safeApiCallRaw {
        client.get("/api/v1/exchange/ads/$id/messages")
    }

    suspend fun send(id: String, input: SendAdMessage): List<AdMessage> = safeApiCallRaw {
        client.post("/api/v1/exchange/ads/$id/messages") {
            contentType(ContentType.Application.Json)
            setBody(input)
        }
    }

    suspend fun grant(id: Long, input: CreditLimit): CreditLimit = safeApiCallRaw {
        client.put("/api/admin/exchange/credit/$id") {
            contentType(ContentType.Application.Json)
            setBody(input)
        }
    }

    suspend fun browse(neighborhoodIds: List<String> = emptyList()): List<Listing> = safeApiCallRaw {
        client.get("/api/v1/exchange/ads") {
            neighborhoodIds.forEach { parameter("neighborhoodId", it) }
        }
    }

    suspend fun mine(): List<Listing> = safeApiCallRaw {
        client.get("/api/v1/exchange/ads/mine")
    }

    suspend fun create(input: ListingInput): Listing = safeApiCallRaw {
        client.post("/api/v1/exchange/ads") {
            contentType(ContentType.Application.Json)
            setBody(input)
        }
    }

    suspend fun detail(id: String): Listing = safeApiCallRaw {
        client.get("/api/v1/exchange/ads/$id")
    }

    suspend fun view(id: String): Listing = safeApiCallRaw {
        client.post("/api/v1/exchange/ads/$id/view")
    }

    suspend fun action(id: String, input: AdAction): Listing = safeApiCallRaw {
        client.post("/api/v1/exchange/ads/$id/actions") {
            contentType(ContentType.Application.Json)
            setBody(input)
        }
    }

    suspend fun queue(): List<Listing> = safeApiCallRaw {
        client.get("/api/admin/exchange/ads")
    }

    suspend fun moderationPage(query: String, state: String?, after: String?, size: Int = 30): ModerationPage = safeApiCallRaw {
        client.get("/api/admin/exchange/ads/page") {
            parameter("query", query)
            state?.let { parameter("state", it) }
            after?.let { parameter("after", it) }
            parameter("size", size)
        }
    }

    suspend fun moderate(id: String): Listing = safeApiCallRaw {
        client.get("/api/admin/exchange/ads/$id")
    }

    suspend fun review(id: String, input: AdAction): Listing = safeApiCallRaw {
        client.post("/api/admin/exchange/ads/$id/review") {
            contentType(ContentType.Application.Json)
            setBody(input)
        }
    }

    suspend fun quote(id: Long, quantity: Int = 1, delivery: String = "PICKUP", addressId: Long? = null): CreditPlan = safeApiCallRaw {
        client.get("/api/v1/exchange/credit/products/$id") {
            parameter("quantity", quantity)
            parameter("delivery", delivery)
            addressId?.let { parameter("addressId", it) }
        }
    }

    suspend fun resumeCredit(id: Long): CreditPlan = safeApiCallRaw {
        client.post("/api/v1/exchange/credit/orders/$id/payment")
    }

    suspend fun purchase(input: Purchase): CreditPlan = safeApiCallRaw {
        client.post("/api/v1/exchange/credit/orders") {
            contentType(ContentType.Application.Json)
            setBody(input)
        }
    }

    suspend fun plans(): List<CreditPlan> = safeApiCallRaw {
        client.get("/api/v1/exchange/credit/orders")
    }

    suspend fun pay(id: Long, input: PayDue): CreditPlan = safeApiCallRaw {
        client.post("/api/v1/exchange/credit/orders/$id/pay") {
            contentType(ContentType.Application.Json)
            setBody(input)
        }
    }

    suspend fun balances(): List<SellerBalance> = safeApiCallRaw {
        client.get("/api/v1/exchange/payouts")
    }

    suspend fun payout(id: Long, input: Payout): SellerBalance = safeApiCallRaw {
        client.post("/api/v1/exchange/payouts/$id") {
            contentType(ContentType.Application.Json)
            setBody(input)
        }
    }

    suspend fun verifyPayoutOwnership(shop: Long, id: Long, input: VerifyPayoutOwnership): SellerBalance = safeApiCallRaw {
        client.post("/api/v1/exchange/payouts/$shop/withdrawals/$id/ownership") {
            contentType(ContentType.Application.Json)
            setBody(input)
        }
    }
}
