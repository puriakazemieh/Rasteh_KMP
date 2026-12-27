package com.kazemieh.data.waitlist

import com.kazemieh.common.AppResult
import com.kazemieh.common.map
import com.kazemieh.domain.waitlist.*
import com.kazemieh.network.waitlist.WaitlistApi

class WaitlistRepositoryImpl(private val api: WaitlistApi) : WaitlistRepository {
    override suspend fun listMyTickets(): AppResult<List<WaitlistTicket>> =
        api.listMyTickets().map { list ->
            list.map { WaitlistTicket(it.id, it.shopLocationId, it.queueNumber, it.estimatedWaitMinutes, it.status) }
        }

    override suspend fun listCheckInOffers(shopLocationId: Long): AppResult<List<CheckInOffer>> =
        api.listCheckInOffers(shopLocationId).map { list ->
            list.map { CheckInOffer(it.id, it.shopLocationId, it.titleFa, it.rewardDescriptionFa, it.maxRedemptionsPerUser, it.expiresAt) }
        }
}
