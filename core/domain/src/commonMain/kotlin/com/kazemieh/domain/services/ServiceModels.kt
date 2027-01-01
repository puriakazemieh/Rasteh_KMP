package com.kazemieh.domain.services

data class GiftCard(val id: Long, val code: String, val initialAmount: Double, val balance: Double, val ownerUserId: Long?, val createdAt: String?,
    val chargedAmount: Long? = null, val debitId: Long? = null, val smsStatus: String = "NOT_REQUESTED",
    val redeemed: Boolean = false, val walletCreditedAmount: Long? = null,
)
data class Appointment(val id: Long, val shopId: Long?, val shopName: String?, val scheduledAt: String, val note: String?, val status: String)
data class ReturnRequest(val id: Long, val orderId: Long, val reason: String?, val status: String, val createdAt: String?)
