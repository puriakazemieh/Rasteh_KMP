package com.kazemieh.domain.ecosystem

import com.kazemieh.common.AppResult
import kotlinx.serialization.Serializable

@Serializable
data class LocalFlashDeal(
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
data class SponsoredPlacement(
    val id: Long = 0,
    val shopLocationId: Long = 0,
    val offerId: Long = 0,
    val placementType: String = "LADDER",
    val active: Boolean = true,
    val impressionsCount: Long = 0,
    val validClicksCount: Long = 0,
)

@Serializable
data class PartnerInstallation(
    val id: Long = 0,
    val partnerId: Long = 0,
    val shopLocationId: Long = 0,
    val grantedScopesJson: String = "[]",
    val consentedByUserId: Long = 0,
    val revokedAt: String? = null,
)

interface EcosystemPromotionRepository {
    suspend fun listTodayFlashDeals(): AppResult<List<LocalFlashDeal>>
    suspend fun listShopPlacements(shopLocationId: Long): AppResult<List<SponsoredPlacement>>
    suspend fun listShopPlugins(shopLocationId: Long): AppResult<List<PartnerInstallation>>
    suspend fun revokeShopPlugin(shopLocationId: Long, installationId: Long): AppResult<PartnerInstallation>
}
