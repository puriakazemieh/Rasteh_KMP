package com.kazemieh.domain.surplus

import com.kazemieh.common.AppResult
import kotlinx.serialization.Serializable

@Serializable
data class SurplusLocalBag(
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
data class SurplusBagReservation(
    val id: Long = 0,
    val bagId: Long = 0,
    val quantity: Int = 1,
    val status: String = "RESERVED",
)

interface SurplusBagRepository {
    suspend fun listToday(): AppResult<List<SurplusLocalBag>>
    suspend fun reserveBag(bagId: Long, quantity: Int = 1): AppResult<SurplusBagReservation>
}
