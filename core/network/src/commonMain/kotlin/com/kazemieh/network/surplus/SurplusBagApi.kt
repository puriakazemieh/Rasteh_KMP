package com.kazemieh.network.surplus

import com.kazemieh.common.AppResult
import com.kazemieh.network.common.safeApiCall
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import kotlinx.serialization.Serializable

@Serializable
data class SurplusLocalBagDto(
    val id: Long = 0,
    val shopLocationId: Long = 0,
    val titleFa: String = "",
    val conditionType: String = "FRESH_SURPLUS",
    val conditionDisclosureFa: String = "",
    val originalValueMinorUnits: Long = 0,
    val bagPriceMinorUnits: Long = 0,
    val quantityRemaining: Int = 0,
    val pickupWindowStart: String = "",
    val pickupWindowEnd: String = "",
)

interface SurplusBagApi {
    suspend fun listToday(): AppResult<List<SurplusLocalBagDto>>
}

class SurplusBagApiImpl(private val client: HttpClient) : SurplusBagApi {
    override suspend fun listToday(): AppResult<List<SurplusLocalBagDto>> =
        safeApiCall { client.get("/api/v1/surplus-bags/today").body() }
}
