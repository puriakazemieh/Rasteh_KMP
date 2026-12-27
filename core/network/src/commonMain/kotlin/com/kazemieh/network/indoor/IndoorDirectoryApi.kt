package com.kazemieh.network.indoor

import com.kazemieh.common.AppResult
import com.kazemieh.network.common.safeApiCall
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import kotlinx.serialization.Serializable

@Serializable
data class IndoorBuildingDto(val id: Long = 0, val clusterId: Long = 0, val nameFa: String = "", val floorsCount: Int = 1, val packVersion: Int = 1)
@Serializable
data class IndoorUnitLocationDto(val shopLocationId: Long = 0, val floorNumber: Int = 0, val corridorNameFa: String = "", val unitNumber: String = "", val nearestEntranceFa: String = "", val hasElevatorAccess: Boolean = false, val notesFa: String = "")
@Serializable
data class OfflineBuildingPackDto(val buildingId: Long = 0, val nameFa: String = "", val floorsCount: Int = 1, val entrancesJson: String = "[]", val packVersion: Int = 1, val sha256Checksum: String = "", val units: List<IndoorUnitLocationDto> = emptyList())

interface IndoorDirectoryApi {
    suspend fun listBuildings(clusterId: Long): AppResult<List<IndoorBuildingDto>>
    suspend fun getOfflinePack(buildingId: Long): AppResult<OfflineBuildingPackDto>
}

class IndoorDirectoryApiImpl(private val client: HttpClient) : IndoorDirectoryApi {
    override suspend fun listBuildings(clusterId: Long): AppResult<List<IndoorBuildingDto>> =
        safeApiCall { client.get("/api/v1/indoor/clusters/$clusterId/buildings").body() }
    override suspend fun getOfflinePack(buildingId: Long): AppResult<OfflineBuildingPackDto> =
        safeApiCall { client.get("/api/v1/indoor/buildings/$buildingId/offline-pack").body() }
}
