package com.kazemieh.data.surplus

import com.kazemieh.common.AppResult
import com.kazemieh.common.map
import com.kazemieh.domain.surplus.SurplusBagRepository
import com.kazemieh.domain.surplus.SurplusBagReservation
import com.kazemieh.domain.surplus.SurplusLocalBag
import com.kazemieh.network.surplus.SurplusBagApi

class SurplusBagRepositoryImpl(private val api: SurplusBagApi) : SurplusBagRepository {
    override suspend fun listToday(): AppResult<List<SurplusLocalBag>> =
        api.listToday().map { list ->
            list.map {
                SurplusLocalBag(it.id, it.shopLocationId, it.titleFa, it.conditionType, it.conditionDisclosureFa, it.originalValueMinorUnits, it.bagPriceMinorUnits, it.quantityRemaining, it.pickupWindowStart, it.pickupWindowEnd)
            }
        }

    override suspend fun reserveBag(bagId: Long, quantity: Int): AppResult<SurplusBagReservation> =
        api.reserveBag(bagId, quantity).map {
            SurplusBagReservation(it.id, it.bagId, it.quantity, it.status)
        }
}
