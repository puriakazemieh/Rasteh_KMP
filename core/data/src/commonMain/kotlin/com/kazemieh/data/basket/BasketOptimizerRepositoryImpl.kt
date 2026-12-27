package com.kazemieh.data.basket

import com.kazemieh.common.AppResult
import com.kazemieh.common.map
import com.kazemieh.domain.basket.*
import com.kazemieh.network.basket.*

class BasketOptimizerRepositoryImpl(
    private val api: BasketOptimizerApi,
) : BasketOptimizerRepository {
    override suspend fun listCategorySpecs(categoryId: Long): AppResult<List<CategorySpecDefinition>> =
        api.listCategorySpecs(categoryId).map { list ->
            list.map { CategorySpecDefinition(it.id, it.categoryId, it.specKey, it.labelFa, it.dataType, it.unitFa, it.filterable) }
        }

    override suspend fun evaluateBasket(
        demand: List<BasketDemandItem>,
        candidates: List<CandidateShopOffer>,
        targetClusterId: Long?,
    ): AppResult<BasketOptimizationResult> =
        api.evaluateBasket(
            EvaluateBasketRequestDto(
                demand = demand.map { BasketDemandItemDto(it.productKey, it.quantity) },
                candidates = candidates.map {
                    CandidateShopOfferDto(
                        it.shopLocationId, it.clusterId, it.offerId, it.productKey,
                        it.unitPriceMinorUnits, it.stockCount, it.stale, it.active,
                    )
                },
                targetClusterId = targetClusterId,
            ),
        ).map { dto ->
            BasketOptimizationResult(
                bestSingleShop = dto.bestSingleShop?.toDomain(),
                bestTwoShopInCluster = dto.bestTwoShopInCluster?.toDomain(),
                warnings = dto.warnings,
            )
        }

    override suspend fun listMyShoppingLists(): AppResult<List<ShoppingListSummary>> =
        api.listMyShoppingLists().map { list ->
            list.map { ShoppingListSummary(it.id, it.userId, it.title, it.itemsJson, it.updatedAt) }
        }

    private fun BasketPlanOptionDto.toDomain() = BasketPlanOption(
        shopLocationIds = shopLocationIds,
        totalMinorUnits = totalMinorUnits,
        currency = currency,
        coveredAllItems = coveredAllItems,
        missingProductKeys = missingProductKeys,
        allocations = allocations.map {
            BasketLineAllocation(it.productKey, it.quantity, it.shopLocationId, it.offerId, it.unitPriceMinorUnits, it.lineTotalMinorUnits)
        },
    )
}
