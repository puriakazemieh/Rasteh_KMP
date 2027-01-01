package com.kazemieh.domain.wallet

data class WalletBalance(
    val balance: Double,
    val userId: Long
)

data class WalletTransaction(
    val id: Long,
    val amount: Double,
    val type: String,
    val description: String?,
    val referenceId: String?,
    val createdAt: String
)

data class AdminWalletUser(
    val userId: Long,
    val email: String,
    val fullName: String,
    val balance: Double
)

data class AdminWithdrawal(
    val id: Long,
    val userId: Long,
    val userFullName: String?,
    val userEmail: String?,
    val amount: Double,
    val iban: String,
    val status: String,
    val adminNote: String?,
    val createdAt: String,
    val settlementOrderIds: List<Long> = emptyList(),
    val payoutChecks: AdminPayoutChecks? = null
)

data class AdminPayoutChecks(
    val ownership: String,
    val bankName: String?,
    val checkedAt: String?,
    val ledgerShortfall: Double,
    val ledgerConsistent: Boolean,
    val openCases: List<AdminPayoutCase>,
    val receiptReference: String?,
    val sellerVerification: Boolean = false,
) {
    val clear: Boolean get() = ownership == "VERIFIED" && ledgerConsistent && ledgerShortfall == 0.0 && openCases.isEmpty()
}

data class AdminPayoutCase(val id: Long, val orderId: Long, val reason: String)

sealed interface AdminWithdrawalAction {
    data class Decide(val status: String, val note: String?, val receiptReference: String? = null) : AdminWithdrawalAction
    data object VerifyOwnership : AdminWithdrawalAction
    data class OpenCase(val orderId: Long, val reason: String) : AdminWithdrawalAction
    data class CloseCase(val caseId: Long, val resolution: String) : AdminWithdrawalAction
}
