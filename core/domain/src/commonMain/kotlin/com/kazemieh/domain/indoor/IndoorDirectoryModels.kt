package com.kazemieh.domain.indoor

import com.kazemieh.common.AppResult
import kotlinx.serialization.Serializable

@Serializable
data class IndoorBuilding(val id: Long = 0, val clusterId: Long = 0, val nameFa: String = "", val floorsCount: Int = 1, val packVersion: Int = 1)
@Serializable
data class IndoorUnitLocation(val shopLocationId: Long = 0, val floorNumber: Int = 0, val corridorNameFa: String = "", val unitNumber: String = "", val nearestEntranceFa: String = "", val hasElevatorAccess: Boolean = false, val notesFa: String = "")
@Serializable
data class OfflineBuildingPack(val buildingId: Long = 0, val nameFa: String = "", val floorsCount: Int = 1, val entrancesJson: String = "[]", val packVersion: Int = 1, val sha256Checksum: String = "", val units: List<IndoorUnitLocation> = emptyList())

interface IndoorDirectoryRepository {
    suspend fun listBuildings(clusterId: Long): AppResult<List<IndoorBuilding>>
    suspend fun getOfflinePack(buildingId: Long): AppResult<OfflineBuildingPack>
}
