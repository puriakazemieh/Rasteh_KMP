package com.kazemieh.network.admin.dto.request

import kotlinx.serialization.Serializable

@Serializable
data class AdminProcessWithdrawalRequest(
    val status: String,
    val adminNote: String?,
    val receiptReference: String? = null
)

@Serializable
data class AdminOpenPayoutCaseRequest(val orderId: Long, val reason: String)

@Serializable
data class AdminClosePayoutCaseRequest(val resolution: String)
