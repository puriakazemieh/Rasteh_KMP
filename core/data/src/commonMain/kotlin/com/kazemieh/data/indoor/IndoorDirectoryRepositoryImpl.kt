package com.kazemieh.data.indoor

import com.kazemieh.common.AppResult
import com.kazemieh.common.map
import com.kazemieh.domain.indoor.*
import com.kazemieh.network.indoor.IndoorDirectoryApi

class IndoorDirectoryRepositoryImpl(private val api: IndoorDirectoryApi) : IndoorDirectoryRepository {
    override suspend fun listBuildings(clusterId: Long): AppResult<List<IndoorBuilding>> =
        api.listBuildings(clusterId).map { list -> list.map { IndoorBuilding(it.id, it.clusterId, it.nameFa, it.floorsCount, it.packVersion) } }
    override suspend fun getOfflinePack(buildingId: Long): AppResult<OfflineBuildingPack> =
        api.getOfflinePack(buildingId).map { dto ->
            OfflineBuildingPack(
                dto.buildingId, dto.nameFa, dto.floorsCount, dto.entrancesJson, dto.packVersion, dto.sha256Checksum,
                dto.units.map { IndoorUnitLocation(it.shopLocationId, it.floorNumber, it.corridorNameFa, it.unitNumber, it.nearestEntranceFa, it.hasElevatorAccess, it.notesFa) },
            )
        }
}
