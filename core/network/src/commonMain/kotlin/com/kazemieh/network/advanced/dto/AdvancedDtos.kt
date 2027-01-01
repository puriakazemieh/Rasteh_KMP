package com.kazemieh.network.advanced.dto

import kotlinx.serialization.Serializable

@Serializable data class PostResponse(val id: Long, val userId: Long, val authorName: String?, val body: String, val commentCount: Int, val createdAt: String?)
@Serializable data class CommentResponse(val id: Long, val postId: Long, val userId: Long, val authorName: String?, val body: String, val createdAt: String?)
@Serializable data class CreatePostRequest(val body: String)
@Serializable data class CreateCommentRequest(val body: String)
@Serializable data class SubscriptionResponse(val plan: String, val active: Boolean, val expiresAt: String?)
@Serializable data class NotificationResponse(val id: Long, val title: String, val body: String?, val read: Boolean, val createdAt: String?)
@Serializable data class VendorAnalyticsResponse(val shopId: Long, val productCount: Int, val orderCount: Int, val revenue: Double, val pendingOffers: Int, val reviewsCount: Int, val rating: Double, val week: List<ShopDayResponse> = emptyList())
@Serializable data class ShopDayResponse(val date: String, val sales: Long, val visits: Long)
@Serializable data class EventResponse(val id: Long, val locationId: Long?, val title: String, val description: String?, val eventDate: String, val createdAt: String?)
@Serializable data class ReferralResponse(val code: String, val invitedCount: Long, val rewardStatus: String)
@Serializable data class RedeemReferralRequest(val code: String)
@Serializable data class WarrantyResponse(val id: Long, val title: String, val serial: String?, val validUntil: String?, val createdAt: String?)
@Serializable data class CreateWarrantyRequest(val title: String, val serial: String? = null, val validUntil: String? = null)
@Serializable data class ActivityItemResponse(val type: String, val title: String, val subtitle: String?, val createdAt: String?)
@Serializable data class ParkingResponse(val id: Long, val spot: String, val enteredAt: String, val exitedAt: String?, val fee: Double, val paid: Boolean)
@Serializable data class CheckinParkingRequest(val spot: String)
@Serializable data class LiveSessionResponse(val id: Long, val shopId: Long?, val shopName: String?, val title: String, val status: String, val pinnedProductId: Long?, val viewerCount: Int)
@Serializable data class EscrowResponse(val id: Long, val orderId: Long?, val amount: Double, val status: String, val releasedAt: String?, val createdAt: String?)
@Serializable data class CreateEscrowRequest(val amount: Double, val orderId: Long? = null)
