package com.kazemieh.network.basket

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
data class CategorySpecDefinitionDto(
    val id: Long = 0,
    val categoryId: Long = 0,
    val specKey: String = "",
    val labelFa: String = "",
    val dataType: String = "ENUM",
    val unitFa: String = "",
    val filterable: Boolean = true,
)

@Serializable
data class BasketDemandItemDto(
    val productKey: String,
    val quantity: Int,
)

@Serializable
data class CandidateShopOfferDto(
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
data class EvaluateBasketRequestDto(
    val demand: List<BasketDemandItemDto>,
    val candidates: List<CandidateShopOfferDto>,
    val targetClusterId: Long? = null,
)

@Serializable
data class BasketLineAllocationDto(
    val productKey: String = "",
    val quantity: Int = 0,
    val shopLocationId: Long = 0,
    val offerId: Long = 0,
    val unitPriceMinorUnits: Long = 0,
    val lineTotalMinorUnits: Long = 0,
)

@Serializable
data class BasketPlanOptionDto(
    val shopLocationIds: List<Long> = emptyList(),
    val totalMinorUnits: Long = 0,
    val currency: String = "IRR",
    val coveredAllItems: Boolean = false,
    val missingProductKeys: List<String> = emptyList(),
    val allocations: List<BasketLineAllocationDto> = emptyList(),
)

@Serializable
data class BasketOptimizationResultDto(
    val bestSingleShop: BasketPlanOptionDto? = null,
    val bestTwoShopInCluster: BasketPlanOptionDto? = null,
    val warnings: List<String> = emptyList(),
)

@Serializable
data class ShoppingListSummaryDto(
    val id: Long = 0,
    val userId: Long = 0,
    val title: String = "",
    val itemsJson: String = "[]",
    val updatedAt: String = "",
)

interface BasketOptimizerApi {
    suspend fun listCategorySpecs(categoryId: Long): AppResult<List<CategorySpecDefinitionDto>>
    suspend fun evaluateBasket(request: EvaluateBasketRequestDto): AppResult<BasketOptimizationResultDto>
    suspend fun listMyShoppingLists(): AppResult<List<ShoppingListSummaryDto>>
}

class BasketOptimizerApiImpl(
    private val client: HttpClient,
) : BasketOptimizerApi {
    override suspend fun listCategorySpecs(categoryId: Long): AppResult<List<CategorySpecDefinitionDto>> =
        safeHttpCall {
            client.get("/api/v1/categories/$categoryId/specs")
        }

    override suspend fun evaluateBasket(request: EvaluateBasketRequestDto): AppResult<BasketOptimizationResultDto> =
        safeHttpCall {
            client.post("/api/v1/basket-optimizer/evaluate") {
                contentType(ContentType.Application.Json)
                setBody(request)
            }
        }

    override suspend fun listMyShoppingLists(): AppResult<List<ShoppingListSummaryDto>> =
        safeHttpCall {
            client.get("/api/v1/shopping-lists/mine")
        }
}
