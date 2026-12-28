package com.kazemieh.network.surplus

import com.kazemieh.common.AppResult
import com.kazemieh.network.common.safeHttpCall
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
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

@Serializable
data class ReserveSurplusBagRequestDto(val quantity: Int = 1)

@Serializable
data class SurplusBagReservationDto(
    val id: Long = 0,
    val bagId: Long = 0,
    val quantity: Int = 1,
    val status: String = "RESERVED",
)

interface SurplusBagApi {
    suspend fun listToday(): AppResult<List<SurplusLocalBagDto>>
    suspend fun reserveBag(bagId: Long, quantity: Int = 1): AppResult<SurplusBagReservationDto>
}

class SurplusBagApiImpl(private val client: HttpClient) : SurplusBagApi {
    override suspend fun listToday(): AppResult<List<SurplusLocalBagDto>> =
        safeHttpCall { client.get("/api/v1/surplus-bags/today") }

    override suspend fun reserveBag(bagId: Long, quantity: Int): AppResult<SurplusBagReservationDto> =
        safeHttpCall {
            client.post("/api/v1/surplus-bags/$bagId/reserve") {
                contentType(ContentType.Application.Json)
                setBody(ReserveSurplusBagRequestDto(quantity))
            }
        }
}
