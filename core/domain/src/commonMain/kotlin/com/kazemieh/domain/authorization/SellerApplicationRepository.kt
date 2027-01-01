package com.kazemieh.domain.authorization

import com.kazemieh.common.AppResult

data class SellerDocument(val id: String, val available: Boolean)
data class SellerApplicationProgress(
    val application: StoreApplication,
    val phone: String?,
    val documents: List<SellerDocument>,
    val claimStatus: String?,
)
data class SellerClaimDelivery(val status: String, val sent: Boolean, val retryAfterSeconds: Int)

interface SellerApplicationRepository {
    suspend fun mine(): AppResult<List<StoreApplication>>
    suspend fun reviewClaims(): AppResult<List<StoreApplication>>
    suspend fun detail(id: String): AppResult<SellerApplicationProgress>
    suspend fun draft(draft: StoreDraft, key: String): AppResult<StoreApplication>
    suspend fun submit(id: String, consented: Boolean): AppResult<StoreApplication>
    suspend fun upload(id: String, photo: String): AppResult<SellerDocument>
    suspend fun document(id: String, document: String): AppResult<String>
    suspend fun sendCode(id: String): AppResult<SellerClaimDelivery>
    suspend fun verify(id: String, otp: String): AppResult<Unit>
    suspend fun approve(id: String): AppResult<Unit>
}
