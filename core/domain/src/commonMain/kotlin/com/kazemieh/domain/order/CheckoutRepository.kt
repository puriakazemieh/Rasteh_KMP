package com.kazemieh.domain.order

import com.kazemieh.common.AppResult
import com.kazemieh.common.checkout.*

interface CheckoutRepository {
    suspend fun quote(request: CheckoutRequest): AppResult<CheckoutQuote>
    suspend fun place(request: CheckoutRequest): AppResult<CheckoutOrder>
    suspend fun receipt(id: String): AppResult<CheckoutReceipt>
    suspend fun wholesaleQuote(rfqId: String, quoteId: String): AppResult<WholesaleCheckoutQuote>
    suspend fun wholesalePay(rfqId: String, quoteId: String, request: ConfirmWholesaleQuote): AppResult<CheckoutPaymentLink>
}
