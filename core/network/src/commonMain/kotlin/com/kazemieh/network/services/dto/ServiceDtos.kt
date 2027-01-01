package com.kazemieh.network.services.dto

import kotlinx.serialization.Serializable

@Serializable data class GiftCardResponse(val id: Long, val code: String, val initialAmount: Double, val balance: Double, val ownerUserId: Long?, val createdAt: String?,
    val chargedAmount: Long? = null, val debitId: Long? = null, val smsStatus: String = "NOT_REQUESTED",
    val redeemed: Boolean = false, val walletCreditedAmount: Long? = null,
)
@Serializable data class RedeemGiftCardRequest(val code: String)
@Serializable data class AppointmentResponse(val id: Long, val shopId: Long?, val shopName: String?, val userId: Long, val scheduledAt: String, val note: String?, val status: String, val createdAt: String?)
@Serializable data class CreateAppointmentRequest(val shopId: Long, val scheduledAt: String, val note: String? = null)
@Serializable data class ReturnResponse(val id: Long, val orderId: Long, val userId: Long, val reason: String?, val status: String, val createdAt: String?)
@Serializable data class CreateReturnRequest(val orderId: Long, val reason: String? = null)
