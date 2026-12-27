package com.kazemieh.network.neighborhood

import com.kazemieh.common.AppResult
import com.kazemieh.network.common.safeApiCall
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import kotlinx.serialization.Serializable

@Serializable
data class NeighborhoodCircleDto(val id: Long = 0, val cityId: Long = 0, val districtSlug: String = "", val nameFa: String = "")
@Serializable
data class NeighborhoodFaveRankDto(val shopLocationId: Long = 0, val voteCount: Int = 0)
@Serializable
data class NeighborhoodBulletinDto(val id: Long = 0, val circleId: Long = 0, val titleFa: String = "", val bodyFa: String = "", val bulletinType: String = "")

interface NeighborhoodApi {
    suspend fun listCircles(cityId: Long): AppResult<List<NeighborhoodCircleDto>>
    suspend fun getLeaderboard(circleId: Long, categorySlug: String, seasonKey: String): AppResult<List<NeighborhoodFaveRankDto>>
    suspend fun listBulletins(circleId: Long): AppResult<List<NeighborhoodBulletinDto>>
}

class NeighborhoodApiImpl(private val client: HttpClient) : NeighborhoodApi {
    override suspend fun listCircles(cityId: Long): AppResult<List<NeighborhoodCircleDto>> =
        safeApiCall { client.get("/api/v1/neighborhoods/cities/$cityId/circles").body() }

    override suspend fun getLeaderboard(circleId: Long, categorySlug: String, seasonKey: String): AppResult<List<NeighborhoodFaveRankDto>> =
        safeApiCall {
            client.get("/api/v1/neighborhoods/$circleId/faves/leaderboard") {
                parameter("categorySlug", categorySlug)
                parameter("seasonKey", seasonKey)
            }.body()
        }

    override suspend fun listBulletins(circleId: Long): AppResult<List<NeighborhoodBulletinDto>> =
        safeApiCall { client.get("/api/v1/neighborhoods/$circleId/bulletins").body() }
}
