package com.kazemieh.network.wholesale

import com.kazemieh.common.AppResult
import com.kazemieh.network.common.safeApiCall
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import kotlinx.serialization.Serializable

@Serializable
data class WholesalePriceTierDto(val id: Long = 0, val offerId: Long = 0, val minQuantity: Int = 2, val unitPriceMinorUnits: Long = 0)

@Serializable
data class ProformaInvoiceDto(
    val id: Long = 0,
    val invoiceNumber: String = "",
    val shopLocationId: Long = 0,
    val buyerBusinessName: String = "",
    val subtotalMinorUnits: Long = 0,
    val taxMinorUnits: Long = 0,
    val totalMinorUnits: Long = 0,
    val status: String = "ISSUED",
    val validUntil: String = "",
)

interface WholesaleApi {
    suspend fun listTiers(offerId: Long): AppResult<List<WholesalePriceTierDto>>
    suspend fun listMyProformas(): AppResult<List<ProformaInvoiceDto>>
}

class WholesaleApiImpl(private val client: HttpClient) : WholesaleApi {
    override suspend fun listTiers(offerId: Long): AppResult<List<WholesalePriceTierDto>> =
        safeApiCall { client.get("/api/v1/wholesale/offers/$offerId/tiers").body() }

    override suspend fun listMyProformas(): AppResult<List<ProformaInvoiceDto>> =
        safeApiCall { client.get("/api/v1/wholesale/proformas/mine").body() }
}
