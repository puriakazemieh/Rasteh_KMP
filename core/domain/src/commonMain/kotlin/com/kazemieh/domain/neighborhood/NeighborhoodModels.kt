package com.kazemieh.domain.neighborhood

import com.kazemieh.common.AppResult
import kotlinx.serialization.Serializable

@Serializable
data class NeighborhoodCircle(val id: Long = 0, val cityId: Long = 0, val districtSlug: String = "", val nameFa: String = "")

@Serializable
data class NeighborhoodFaveRank(val shopLocationId: Long = 0, val voteCount: Int = 0)

@Serializable
data class NeighborhoodBulletin(val id: Long = 0, val circleId: Long = 0, val titleFa: String = "", val bodyFa: String = "", val bulletinType: String = "")

interface NeighborhoodRepository {
    suspend fun listCircles(cityId: Long): AppResult<List<NeighborhoodCircle>>
    suspend fun getLeaderboard(circleId: Long, categorySlug: String, seasonKey: String): AppResult<List<NeighborhoodFaveRank>>
    suspend fun listBulletins(circleId: Long): AppResult<List<NeighborhoodBulletin>>
}
