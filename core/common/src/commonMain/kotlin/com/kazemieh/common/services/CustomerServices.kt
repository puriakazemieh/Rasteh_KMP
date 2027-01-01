package com.kazemieh.common.services

import kotlinx.serialization.Serializable

@Serializable
data class SupportTicket(val id: String, val subject: String, val status: String, val updatedAt: String)

@Serializable
data class SupportMessage(val id: Long, val sender: String, val body: String, val sentAt: String)

@Serializable
data class SupportThread(val ticket: SupportTicket, val messages: List<SupportMessage>)

@Serializable
data class OpenTicket(val id: String, val subject: String, val body: String)

@Serializable
data class ReplyTicket(val requestId: String, val body: String)

@Serializable
data class CustomerDiscount(
    val id: Long, val code: String?, val type: String, val value: Double,
    val minOrderRial: Double?, val maxDiscountRial: Double?,
    val startsAt: String?, val endsAt: String?, val status: String,
)

@Serializable
data class GiftPurchase(
    val amount: Long, val key: String, val recipientName: String? = null,
    val recipientPhone: String? = null, val note: String? = null, val sendSms: Boolean = false,
)
