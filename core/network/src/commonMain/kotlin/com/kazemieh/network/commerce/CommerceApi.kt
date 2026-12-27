package com.kazemieh.network.commerce

import com.kazemieh.network.common.safeApiCallRaw
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.Serializable

@Serializable data class CommerceCheckoutLineDto(val offerId: String, val quantity: Int)
@Serializable data class PlaceOrderDto(val items: List<CommerceCheckoutLineDto>, val walletPaidMinorUnits: Long = 0L, val idempotencyKey: String)
@Serializable data class CommerceOrderDto(val id: String, val shopLocationId: String, val status: String, val payableTotalMinorUnits: Long, val walletPaidMinorUnits: Long = 0L, val gatewayPaidMinorUnits: Long = 0L, val currency: String = "IRR")
@Serializable data class CheckoutOrderResponseDto(val order: CommerceOrderDto, val pickupCode: String? = null)

interface CommerceApi {
    suspend fun placeOrder(body: PlaceOrderDto): CheckoutOrderResponseDto
    suspend fun getOrder(orderId: String): CommerceOrderDto
}

class CommerceApiImpl(private val client: HttpClient) : CommerceApi {
    override suspend fun placeOrder(body: PlaceOrderDto): CheckoutOrderResponseDto = safeApiCallRaw {
        client.post("api/v1/commerce/orders") { contentType(ContentType.Application.Json); setBody(body) }
    }
    override suspend fun getOrder(orderId: String): CommerceOrderDto = safeApiCallRaw {
        client.get("api/v1/commerce/orders/$orderId")
    }
}
