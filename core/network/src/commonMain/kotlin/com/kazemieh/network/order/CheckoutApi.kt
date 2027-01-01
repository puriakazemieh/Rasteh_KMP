package com.kazemieh.network.order

import com.kazemieh.common.checkout.*
import com.kazemieh.network.common.safeApiCallRaw
import io.ktor.client.HttpClient
import io.ktor.client.request.*
import io.ktor.http.ContentType
import io.ktor.http.contentType

class CheckoutApi(private val client: HttpClient) {
    suspend fun quote(request: CheckoutRequest): CheckoutQuote = safeApiCallRaw {
        client.post("/api/shop-orders/quote") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }
    }

    suspend fun place(request: CheckoutRequest): CheckoutOrder = safeApiCallRaw {
        client.post("/api/shop-orders") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }
    }

    suspend fun receipt(id: String): CheckoutReceipt = safeApiCallRaw {
        require(id.matches(Regex("(order|payment)-[0-9]+")))
        client.get("/api/payment/receipt/$id")
    }

    suspend fun wholesaleQuote(rfqId: String, quoteId: String): WholesaleCheckoutQuote = safeApiCallRaw {
        client.get("/api/v1/rfqs/$rfqId/quotes/$quoteId/checkout")
    }

    suspend fun wholesalePay(rfqId: String, quoteId: String, request: ConfirmWholesaleQuote): CheckoutPaymentLink = safeApiCallRaw {
        client.post("/api/v1/rfqs/$rfqId/quotes/$quoteId/checkout") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }
    }
}
