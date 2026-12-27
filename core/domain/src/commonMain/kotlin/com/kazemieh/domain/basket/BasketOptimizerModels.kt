package com.kazemieh.domain.basket

import com.kazemieh.common.AppResult
import kotlinx.serialization.Serializable

@Serializable
data class CategorySpecDefinition(
    val id: Long = 0,
    val categoryId: Long = 0,
    val specKey: String = "",
    val labelFa: String = "",
    val dataType: String = "ENUM",
    val unitFa: String = "",
    val filterable: Boolean = true,
)

@Serializable
data class BasketDemandItem(
    val productKey: String,
    val quantity: Int,
)

@Serializable
data class CandidateShopOffer(
    val shopLocationId: Long,
    val clusterId: Long,
    val offerId: Long,
    val productKey: String,
    val unitPriceMinorUnits: Long,
    val stockCount: Int,
    val stale: Boolean = false,
    val active: Boolean = true,
)

@Serializable
data class BasketLineAllocation(
    val productKey: String = "",
    val quantity: Int = 0,
    val shopLocationId: Long = 0,
    val offerId: Long = 0,
    val unitPriceMinorUnits: Long = 0,
    val lineTotalMinorUnits: Long = 0,
)

@Serializable
data class BasketPlanOption(
    val shopLocationIds: List<Long> = emptyList(),
    val totalMinorUnits: Long = 0,
    val currency: String = "IRR",
    val coveredAllItems: Boolean = false,
    val missingProductKeys: List<String> = emptyList(),
    val allocations: List<BasketLineAllocation> = emptyList(),
)

@Serializable
data class BasketOptimizationResult(
    val bestSingleShop: BasketPlanOption? = null,
    val bestTwoShopInCluster: BasketPlanOption? = null,
    val warnings: List<String> = emptyList(),
)

@Serializable
data class ShoppingListSummary(
    val id: Long = 0,
    val userId: Long = 0,
    val title: String = "",
    val itemsJson: String = "[]",
    val updatedAt: String = "",
)

interface BasketOptimizerRepository {
    suspend fun listCategorySpecs(categoryId: Long): AppResult<List<CategorySpecDefinition>>
    suspend fun evaluateBasket(
        demand: List<BasketDemandItem>,
        candidates: List<CandidateShopOffer>,
        targetClusterId: Long? = null,
    ): AppResult<BasketOptimizationResult>
    suspend fun listMyShoppingLists(): AppResult<List<ShoppingListSummary>>
}
