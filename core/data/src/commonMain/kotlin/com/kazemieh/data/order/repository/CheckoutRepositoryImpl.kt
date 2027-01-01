package com.kazemieh.data.order.repository

import com.kazemieh.common.checkout.*
import com.kazemieh.domain.order.CheckoutRepository
import com.kazemieh.network.common.safeApiCall
import com.kazemieh.network.order.CheckoutApi

class CheckoutRepositoryImpl(private val api: CheckoutApi) : CheckoutRepository {
    override suspend fun quote(request: CheckoutRequest) = safeApiCall { api.quote(request) }
    override suspend fun place(request: CheckoutRequest) = safeApiCall { api.place(request) }
    override suspend fun receipt(id: String) = safeApiCall { api.receipt(id) }
    override suspend fun wholesaleQuote(rfqId: String, quoteId: String) = safeApiCall { api.wholesaleQuote(rfqId, quoteId) }
    override suspend fun wholesalePay(rfqId: String, quoteId: String, request: ConfirmWholesaleQuote) =
        safeApiCall { api.wholesalePay(rfqId, quoteId, request) }
}
