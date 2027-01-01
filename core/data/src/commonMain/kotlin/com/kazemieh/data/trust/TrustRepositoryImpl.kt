package com.kazemieh.data.trust

import com.kazemieh.common.AppResult
import com.kazemieh.domain.trust.ActivityItem
import com.kazemieh.domain.trust.ReportReason
import com.kazemieh.domain.trust.ReportTargetType
import com.kazemieh.domain.trust.ReservationCreated
import com.kazemieh.domain.trust.ReservationStatus
import com.kazemieh.domain.trust.SavedItem
import com.kazemieh.domain.trust.SavedTargetType
import com.kazemieh.domain.trust.ShopFollow
import com.kazemieh.domain.trust.TrustRepository
import com.kazemieh.network.common.safeApiCall
import com.kazemieh.network.trust.CreateReservationDto
import com.kazemieh.network.trust.FollowShopDto
import com.kazemieh.network.trust.HighIntentEventDto
import com.kazemieh.network.trust.SaveItemDto
import com.kazemieh.network.trust.SubmitReportDto
import com.kazemieh.network.trust.TrustApi

class TrustRepositoryImpl(private val api: TrustApi) : TrustRepository {
    override suspend fun saveItem(targetType: SavedTargetType, targetId: String): AppResult<SavedItem> = safeApiCall {
        val dto = api.saveItem(SaveItemDto(targetType.name, targetId))
        SavedItem(dto.id, SavedTargetType.valueOf(dto.targetType), dto.targetId, dto.createdAt)
    }

    override suspend fun unsaveItem(targetType: SavedTargetType, targetId: String): AppResult<Unit> = safeApiCall {
        api.unsaveItem(targetType.name, targetId)
    }

    override suspend fun listSaved(): AppResult<List<SavedItem>> = safeApiCall {
        api.listSaved().map { SavedItem(it.id, SavedTargetType.valueOf(it.targetType), it.targetId, it.createdAt) }
    }

    override suspend fun listFollows(): AppResult<List<ShopFollow>> = safeApiCall {
        api.listFollows().map { ShopFollow(it.id, it.shopLocationId, it.notifyPriceDrop, it.notifyRestock, it.shopName) }
    }

    override suspend fun followShop(shopLocationId: String, notifyPriceDrop: Boolean, notifyRestock: Boolean): AppResult<ShopFollow> = safeApiCall {
        val dto = api.followShop(FollowShopDto(shopLocationId, notifyPriceDrop, notifyRestock))
        ShopFollow(dto.id, dto.shopLocationId, dto.notifyPriceDrop, dto.notifyRestock)
    }

    override suspend fun unfollowShop(shopLocationId: String): AppResult<Unit> = safeApiCall {
        api.unfollowShop(shopLocationId)
    }

    override suspend fun createReservation(offerId: String, quantity: Int, idempotencyKey: String): AppResult<ReservationCreated> = safeApiCall {
        val dto = api.createReservation(CreateReservationDto(offerId, quantity, idempotencyKey))
        ReservationCreated(
            id = dto.reservation.id,
            offerId = dto.reservation.offerId,
            shopLocationId = dto.reservation.shopLocationId,
            status = runCatching { ReservationStatus.valueOf(dto.reservation.status) }.getOrDefault(ReservationStatus.REQUESTED),
            quantity = dto.reservation.quantity,
            expiresAt = dto.reservation.expiresAt,
            visitCode = dto.visitCode,
        )
    }

    override suspend fun submitReport(targetType: ReportTargetType, targetId: String, reason: ReportReason, detail: String?): AppResult<Unit> = safeApiCall {
        api.submitReport(SubmitReportDto(targetType.name, targetId, reason.name, detail))
    }

    override suspend fun recordHighIntentEvent(eventType: String, shopLocationId: String?): AppResult<Unit> = safeApiCall {
        api.recordHighIntentEvent(HighIntentEventDto(eventType, shopLocationId))
    }

    override suspend fun getActivity(page: Int, size: Int, kind: String?): AppResult<List<ActivityItem>> = safeApiCall {
        api.getActivity(page, size, kind).map {
            ActivityItem(it.id, it.kind, it.status, it.title, it.shopLocationId, it.createdAt, it.reviewText, it.merchantReply, it.shopName)
        }
    }
}
