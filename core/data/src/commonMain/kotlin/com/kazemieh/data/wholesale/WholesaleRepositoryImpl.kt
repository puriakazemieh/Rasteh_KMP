package com.kazemieh.data.wholesale

import com.kazemieh.common.AppResult
import com.kazemieh.common.map
import com.kazemieh.domain.wholesale.*
import com.kazemieh.network.wholesale.WholesaleApi

class WholesaleRepositoryImpl(private val api: WholesaleApi) : WholesaleRepository {
    override suspend fun listTiers(offerId: Long): AppResult<List<WholesalePriceTier>> =
        api.listTiers(offerId).map { list -> list.map { WholesalePriceTier(it.id, it.offerId, it.minQuantity, it.unitPriceMinorUnits) } }

    override suspend fun listMyProformas(): AppResult<List<ProformaInvoice>> =
        api.listMyProformas().map { list ->
            list.map { ProformaInvoice(it.id, it.invoiceNumber, it.shopLocationId, it.buyerBusinessName, it.subtotalMinorUnits, it.taxMinorUnits, it.totalMinorUnits, it.status, it.validUntil) }
        }
}
