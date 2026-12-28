package com.kazemieh.network.loyalty

import com.kazemieh.common.AppResult
import com.kazemieh.network.common.safeHttpCall
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import kotlinx.serialization.Serializable

@Serializable
data class ShopStampProgramDto(val id: Long = 0, val shopLocationId: Long = 0, val titleFa: String = "", val requiredStamps: Int = 5, val rewardDescriptionFa: String = "")
@Serializable
data class UserStampCardDto(val id: Long = 0, val programId: Long = 0, val shopLocationId: Long = 0, val stampsEarned: Int = 0, val redeemedCount: Int = 0)

interface LoyaltyApi {
    suspend fun listPrograms(shopLocationId: Long): AppResult<List<ShopStampProgramDto>>
    suspend fun listMyCards(): AppResult<List<UserStampCardDto>>
}

class LoyaltyApiImpl(private val client: HttpClient) : LoyaltyApi {
    override suspend fun listPrograms(shopLocationId: Long): AppResult<List<ShopStampProgramDto>> =
        safeHttpCall { client.get("/api/v1/loyalty/shops/$shopLocationId/programs") }
    override suspend fun listMyCards(): AppResult<List<UserStampCardDto>> =
        safeHttpCall { client.get("/api/v1/loyalty/cards/mine") }
}
