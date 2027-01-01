package com.kazemieh.domain.exchange

import com.kazemieh.common.exchange.*
import com.kazemieh.common.AppResult

interface ExchangeRepository {
    suspend fun contacted(): AppResult<List<Listing>>
    suspend fun messages(id: String): AppResult<List<AdMessage>>
    suspend fun send(id: String, input: SendAdMessage): AppResult<List<AdMessage>>
    suspend fun grant(id: Long, input: CreditLimit): AppResult<CreditLimit>
    suspend fun browse(neighborhoodIds: List<String> = emptyList()): AppResult<List<Listing>>
    suspend fun mine(): AppResult<List<Listing>>
    suspend fun create(input: ListingInput): AppResult<Listing>
    suspend fun detail(id: String): AppResult<Listing>
    suspend fun view(id: String): AppResult<Listing>
    suspend fun action(id: String, input: AdAction): AppResult<Listing>
    suspend fun queue(): AppResult<List<Listing>>
    suspend fun moderationPage(query: String, state: String?, after: String?): AppResult<ModerationPage>
    suspend fun moderate(id: String): AppResult<Listing>
    suspend fun review(id: String, input: AdAction): AppResult<Listing>
    suspend fun quote(id: Long): AppResult<CreditPlan>
    suspend fun quote(id: Long, quantity: Int, delivery: String, addressId: Long?): AppResult<CreditPlan> =
        if (quantity == 1 && delivery == "PICKUP" && addressId == null) quote(id) else AppResult.Error("Quote unavailable")
    suspend fun resumeCredit(id: Long): AppResult<CreditPlan> = AppResult.Error("Payment unavailable")
    suspend fun purchase(input: Purchase): AppResult<CreditPlan>
    suspend fun plans(): AppResult<List<CreditPlan>>
    suspend fun pay(id: Long, input: PayDue): AppResult<CreditPlan>
    suspend fun verifyPayoutOwnership(shop: Long, id: Long, input: VerifyPayoutOwnership): AppResult<SellerBalance>
    suspend fun balances(): AppResult<List<SellerBalance>>
    suspend fun payout(id: Long, input: Payout): AppResult<SellerBalance>
}
