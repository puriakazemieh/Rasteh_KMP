package com.kazemieh.network.ecosystem

import com.kazemieh.common.AppResult
import com.kazemieh.network.common.safeApiCall
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import kotlinx.serialization.Serializable

@Serializable
data class LocalFlashDealDto(
    val id: Long = 0,
    val shopLocationId: Long = 0,
    val offerId: Long = 0,
    val referenceBasePriceMinorUnits: Long = 0,
    val dealPriceMinorUnits: Long = 0,
    val discountPercent: Int = 0,
    val startsAt: String = "",
    val endsAt: String = "",
    val active: Boolean = true,
)

@Serializable
data class SponsoredPlacementDto(
    val id: Long = 0,
    val shopLocationId: Long = 0,
    val offerId: Long = 0,
    val placementType: String = "LADDER",
    val active: Boolean = true,
    val impressionsCount: Long = 0,
    val validClicksCount: Long = 0,
)

@Serializable
data class PartnerInstallationDto(
    val id: Long = 0,
    val partnerId: Long = 0,
    val shopLocationId: Long = 0,
    val grantedScopesJson: String = "[]",
    val consentedByUserId: Long = 0,
    val revokedAt: String? = null,
)

interface EcosystemPromotionApi {
    suspend fun listTodayFlashDeals(): AppResult<List<LocalFlashDealDto>>
    suspend fun listShopPlacements(shopLocationId: Long): AppResult<List<SponsoredPlacementDto>>
    suspend fun listShopPlugins(shopLocationId: Long): AppResult<List<PartnerInstallationDto>>
    suspend fun revokeShopPlugin(shopLocationId: Long, installationId: Long): AppResult<PartnerInstallationDto>
}

class EcosystemPromotionApiImpl(
    private val client: HttpClient,
) : EcosystemPromotionApi {
    override suspend fun listTodayFlashDeals(): AppResult<List<LocalFlashDealDto>> =
        safeApiCall {
            client.get("/api/v1/flash-deals/today").body()
        }

    override suspend fun listShopPlacements(shopLocationId: Long): AppResult<List<SponsoredPlacementDto>> =
        safeApiCall {
            client.get("/api/v1/shops/$shopLocationId/sponsored-placements").body()
        }

    override suspend fun listShopPlugins(shopLocationId: Long): AppResult<List<PartnerInstallationDto>> =
        safeApiCall {
            client.get("/api/v1/shops/$shopLocationId/plugins").body()
        }

    override suspend fun revokeShopPlugin(
        shopLocationId: Long,
        installationId: Long,
    ): AppResult<PartnerInstallationDto> =
        safeApiCall {
            client.delete("/api/v1/shops/$shopLocationId/plugins/$installationId").body()
        }
}
