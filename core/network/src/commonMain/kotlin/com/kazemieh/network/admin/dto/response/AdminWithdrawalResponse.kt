package com.kazemieh.network.admin.dto.response

import kotlinx.serialization.Serializable

@Serializable
data class AdminWithdrawalResponse(
    val id: Long,
    val userId: Long,
    val userFullName: String? = null,
    val userEmail: String? = null,
    val amount: Double,
    val iban: String,
    val status: String,
    val adminNote: String? = null,
    val createdAt: String,
    val settlementOrderIds: List<Long> = emptyList(),
    val payoutChecks: AdminPayoutChecksResponse? = null
)

@Serializable
data class AdminPayoutChecksResponse(
    val ownership: String,
    val bankName: String? = null,
    val checkedAt: String? = null,
    val ledgerShortfall: Double,
    val ledgerConsistent: Boolean,
    val openCases: List<AdminPayoutCaseResponse> = emptyList(),
    val receiptReference: String? = null,
    val sellerVerification: Boolean = false,
)

@Serializable
data class AdminPayoutCaseResponse(val id: Long, val orderId: Long, val reason: String)
