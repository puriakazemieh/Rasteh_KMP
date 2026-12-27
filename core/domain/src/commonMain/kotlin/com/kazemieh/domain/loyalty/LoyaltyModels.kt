package com.kazemieh.domain.loyalty

import com.kazemieh.common.AppResult
import kotlinx.serialization.Serializable

@Serializable
data class ShopStampProgram(val id: Long = 0, val shopLocationId: Long = 0, val titleFa: String = "", val requiredStamps: Int = 5, val rewardDescriptionFa: String = "")
@Serializable
data class UserStampCard(val id: Long = 0, val programId: Long = 0, val shopLocationId: Long = 0, val stampsEarned: Int = 0, val redeemedCount: Int = 0)

interface LoyaltyRepository {
    suspend fun listPrograms(shopLocationId: Long): AppResult<List<ShopStampProgram>>
    suspend fun listMyCards(): AppResult<List<UserStampCard>>
}
