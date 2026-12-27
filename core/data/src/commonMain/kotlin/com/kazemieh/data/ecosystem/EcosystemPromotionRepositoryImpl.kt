package com.kazemieh.data.ecosystem

import com.kazemieh.common.AppResult
import com.kazemieh.common.map
import com.kazemieh.domain.ecosystem.EcosystemPromotionRepository
import com.kazemieh.domain.ecosystem.LocalFlashDeal
import com.kazemieh.domain.ecosystem.PartnerInstallation
import com.kazemieh.domain.ecosystem.SponsoredPlacement
import com.kazemieh.network.ecosystem.EcosystemPromotionApi
import com.kazemieh.network.ecosystem.PartnerInstallationDto

class EcosystemPromotionRepositoryImpl(
    private val api: EcosystemPromotionApi,
) : EcosystemPromotionRepository {
    override suspend fun listTodayFlashDeals(): AppResult<List<LocalFlashDeal>> =
        api.listTodayFlashDeals().map { list ->
            list.map {
                LocalFlashDeal(
                    id = it.id,
                    shopLocationId = it.shopLocationId,
                    offerId = it.offerId,
                    referenceBasePriceMinorUnits = it.referenceBasePriceMinorUnits,
                    dealPriceMinorUnits = it.dealPriceMinorUnits,
                    discountPercent = it.discountPercent,
                    startsAt = it.startsAt,
                    endsAt = it.endsAt,
                    active = it.active,
                )
            }
        }

    override suspend fun listShopPlacements(shopLocationId: Long): AppResult<List<SponsoredPlacement>> =
        api.listShopPlacements(shopLocationId).map { list ->
            list.map {
                SponsoredPlacement(
                    id = it.id,
                    shopLocationId = it.shopLocationId,
                    offerId = it.offerId,
                    placementType = it.placementType,
                    active = it.active,
                    impressionsCount = it.impressionsCount,
                    validClicksCount = it.validClicksCount,
                )
            }
        }

    override suspend fun listShopPlugins(shopLocationId: Long): AppResult<List<PartnerInstallation>> =
        api.listShopPlugins(shopLocationId).map { list -> list.map { it.toDomain() } }

    override suspend fun revokeShopPlugin(
        shopLocationId: Long,
        installationId: Long,
    ): AppResult<PartnerInstallation> =
        api.revokeShopPlugin(shopLocationId, installationId).map { it.toDomain() }

    private fun PartnerInstallationDto.toDomain() = PartnerInstallation(
        id = id,
        partnerId = partnerId,
        shopLocationId = shopLocationId,
        grantedScopesJson = grantedScopesJson,
        consentedByUserId = consentedByUserId,
        revokedAt = revokedAt,
    )
}
