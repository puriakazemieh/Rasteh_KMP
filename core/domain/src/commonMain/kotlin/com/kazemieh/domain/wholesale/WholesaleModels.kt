package com.kazemieh.domain.wholesale

import com.kazemieh.common.AppResult
import kotlinx.serialization.Serializable

@Serializable
data class WholesalePriceTier(val id: Long = 0, val offerId: Long = 0, val minQuantity: Int = 2, val unitPriceMinorUnits: Long = 0)

@Serializable
data class ProformaInvoice(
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

interface WholesaleRepository {
    suspend fun listTiers(offerId: Long): AppResult<List<WholesalePriceTier>>
    suspend fun listMyProformas(): AppResult<List<ProformaInvoice>>
}
