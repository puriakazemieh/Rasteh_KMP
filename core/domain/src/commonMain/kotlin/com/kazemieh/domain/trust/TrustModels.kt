package com.kazemieh.domain.trust

import com.kazemieh.common.AppResult

enum class SavedTargetType { SHOP, PRODUCT, OFFER }

enum class ReservationStatus {
    REQUESTED, QUOTED, CONFIRMED, VISITED, CANCELLED, EXPIRED, REJECTED
}

enum class TrustReviewType(val labelFa: String) {
    VERIFIED_PURCHASE("خرید تأییدشده"),
    VERIFIED_RESERVATION_OR_VISIT("رزرو یا بازدید تأییدشده"),
    GENERAL("نظر عمومی"),
}

enum class ReportTargetType { SHOP, PRODUCT, OFFER, REVIEW, USER }
enum class ReportReason { SPAM, SCAM, WRONG_PRICE, OUT_OF_STOCK, ABUSIVE, OTHER }

data class SavedItem(
    val id: String,
    val targetType: SavedTargetType,
    val targetId: String,
    val createdAt: String? = null,
)

data class ShopFollow(
    val id: String,
    val shopLocationId: String,
    val notifyPriceDrop: Boolean = true,
    val notifyRestock: Boolean = true,
    val shopName: String? = null,
)

data class ReservationCreated(
    val id: String,
    val offerId: String,
    val shopLocationId: String,
    val status: ReservationStatus,
    val quantity: Int,
    val expiresAt: String,
    val visitCode: String? = null,
)

data class ActivityItem(
    val id: String,
    val kind: String,
    val status: String,
    val title: String,
    val shopLocationId: String? = null,
    val createdAt: String? = null,
    val reviewText: String? = null,
    val merchantReply: String? = null,
    val shopName: String? = null,
)

interface TrustRepository {
    suspend fun saveItem(targetType: SavedTargetType, targetId: String): AppResult<SavedItem>
    suspend fun unsaveItem(targetType: SavedTargetType, targetId: String): AppResult<Unit>
    suspend fun listSaved(): AppResult<List<SavedItem>>
    suspend fun listFollows(): AppResult<List<ShopFollow>>
    suspend fun followShop(shopLocationId: String, notifyPriceDrop: Boolean = true, notifyRestock: Boolean = true): AppResult<ShopFollow>
    suspend fun unfollowShop(shopLocationId: String): AppResult<Unit>
    suspend fun createReservation(offerId: String, quantity: Int, idempotencyKey: String): AppResult<ReservationCreated>
    suspend fun submitReport(targetType: ReportTargetType, targetId: String, reason: ReportReason, detail: String? = null): AppResult<Unit>
    suspend fun recordHighIntentEvent(eventType: String, shopLocationId: String? = null): AppResult<Unit>
    suspend fun getActivity(page: Int = 0, size: Int = 20, kind: String? = null): AppResult<List<ActivityItem>>
}
