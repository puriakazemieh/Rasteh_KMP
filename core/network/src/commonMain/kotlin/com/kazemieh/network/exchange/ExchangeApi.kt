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

    suspend fun browse(): List<Listing> = safeApiCallRaw {
        client.get("/api/v1/exchange/ads")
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

    suspend fun moderate(id: String): Listing = safeApiCallRaw {
        client.get("/api/admin/exchange/ads/$id")
    }

    suspend fun review(id: String, input: AdAction): Listing = safeApiCallRaw {
        client.post("/api/admin/exchange/ads/$id/review") {
            contentType(ContentType.Application.Json)
            setBody(input)
        }
    }

    suspend fun quote(id: Long): CreditPlan = safeApiCallRaw {
        client.get("/api/v1/exchange/credit/products/$id")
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
}
