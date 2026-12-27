package com.kazemieh.data.loyalty

import com.kazemieh.common.AppResult
import com.kazemieh.common.map
import com.kazemieh.domain.loyalty.*
import com.kazemieh.network.loyalty.LoyaltyApi

class LoyaltyRepositoryImpl(private val api: LoyaltyApi) : LoyaltyRepository {
    override suspend fun listPrograms(shopLocationId: Long): AppResult<List<ShopStampProgram>> =
        api.listPrograms(shopLocationId).map { list -> list.map { ShopStampProgram(it.id, it.shopLocationId, it.titleFa, it.requiredStamps, it.rewardDescriptionFa) } }
    override suspend fun listMyCards(): AppResult<List<UserStampCard>> =
        api.listMyCards().map { list -> list.map { UserStampCard(it.id, it.programId, it.shopLocationId, it.stampsEarned, it.redeemedCount) } }
}
