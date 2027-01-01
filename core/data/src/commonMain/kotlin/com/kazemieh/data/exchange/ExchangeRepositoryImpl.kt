package com.kazemieh.data.exchange

import com.kazemieh.common.exchange.*
import com.kazemieh.common.AppResult
import com.kazemieh.domain.exchange.ExchangeRepository
import com.kazemieh.network.common.safeApiCall
import com.kazemieh.network.exchange.ExchangeApi

class ExchangeRepositoryImpl(private val api: ExchangeApi) : ExchangeRepository {
    override suspend fun contacted(): AppResult<List<Listing>> =
        safeApiCall { api.contacted() }

    override suspend fun messages(id: String): AppResult<List<AdMessage>> =
        safeApiCall { api.messages(id) }

    override suspend fun send(id: String, input: SendAdMessage): AppResult<List<AdMessage>> =
        safeApiCall { api.send(id, input) }

    override suspend fun grant(id: Long, input: CreditLimit): AppResult<CreditLimit> =
        safeApiCall { api.grant(id, input) }

    override suspend fun browse(neighborhoodIds: List<String>): AppResult<List<Listing>> =
        safeApiCall { api.browse(neighborhoodIds) }

    override suspend fun mine(): AppResult<List<Listing>> =
        safeApiCall { api.mine() }

    override suspend fun create(input: ListingInput): AppResult<Listing> =
        safeApiCall { api.create(input) }

    override suspend fun detail(id: String): AppResult<Listing> =
        safeApiCall { api.detail(id) }

    override suspend fun view(id: String): AppResult<Listing> =
        safeApiCall { api.view(id) }

    override suspend fun action(id: String, input: AdAction): AppResult<Listing> =
        safeApiCall { api.action(id, input) }

    override suspend fun queue(): AppResult<List<Listing>> =
        safeApiCall { api.queue() }

    override suspend fun moderationPage(query: String, state: String?, after: String?): AppResult<ModerationPage> =
        safeApiCall { api.moderationPage(query, state, after) }

    override suspend fun moderate(id: String): AppResult<Listing> =
        safeApiCall { api.moderate(id) }

    override suspend fun review(id: String, input: AdAction): AppResult<Listing> =
        safeApiCall { api.review(id, input) }

    override suspend fun quote(id: Long): AppResult<CreditPlan> =
        safeApiCall { api.quote(id) }

    override suspend fun quote(id: Long, quantity: Int, delivery: String, addressId: Long?): AppResult<CreditPlan> =
        safeApiCall { api.quote(id, quantity, delivery, addressId) }

    override suspend fun resumeCredit(id: Long): AppResult<CreditPlan> = safeApiCall { api.resumeCredit(id) }

    override suspend fun purchase(input: Purchase): AppResult<CreditPlan> =
        safeApiCall { api.purchase(input) }

    override suspend fun plans(): AppResult<List<CreditPlan>> =
        safeApiCall { api.plans() }

    override suspend fun pay(id: Long, input: PayDue): AppResult<CreditPlan> =
        safeApiCall { api.pay(id, input) }

    override suspend fun verifyPayoutOwnership(shop: Long, id: Long, input: VerifyPayoutOwnership): AppResult<SellerBalance> =
        safeApiCall { api.verifyPayoutOwnership(shop, id, input) }

    override suspend fun balances(): AppResult<List<SellerBalance>> =
        safeApiCall { api.balances() }

    override suspend fun payout(id: Long, input: Payout): AppResult<SellerBalance> =
        safeApiCall { api.payout(id, input) }
}
