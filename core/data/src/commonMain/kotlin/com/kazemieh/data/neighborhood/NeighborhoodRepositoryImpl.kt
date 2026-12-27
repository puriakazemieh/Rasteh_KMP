package com.kazemieh.data.neighborhood

import com.kazemieh.common.AppResult
import com.kazemieh.common.map
import com.kazemieh.domain.neighborhood.*
import com.kazemieh.network.neighborhood.NeighborhoodApi

class NeighborhoodRepositoryImpl(private val api: NeighborhoodApi) : NeighborhoodRepository {
    override suspend fun listCircles(cityId: Long): AppResult<List<NeighborhoodCircle>> =
        api.listCircles(cityId).map { list -> list.map { NeighborhoodCircle(it.id, it.cityId, it.districtSlug, it.nameFa) } }

    override suspend fun getLeaderboard(circleId: Long, categorySlug: String, seasonKey: String): AppResult<List<NeighborhoodFaveRank>> =
        api.getLeaderboard(circleId, categorySlug, seasonKey).map { list -> list.map { NeighborhoodFaveRank(it.shopLocationId, it.voteCount) } }

    override suspend fun listBulletins(circleId: Long): AppResult<List<NeighborhoodBulletin>> =
        api.listBulletins(circleId).map { list -> list.map { NeighborhoodBulletin(it.id, it.circleId, it.titleFa, it.bodyFa, it.bulletinType) } }
}
