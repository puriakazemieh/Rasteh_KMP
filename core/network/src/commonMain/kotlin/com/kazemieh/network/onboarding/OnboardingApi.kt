package com.kazemieh.network.onboarding

import com.kazemieh.network.common.safeApiCallRaw
import io.ktor.client.HttpClient
import io.ktor.client.request.*
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.Serializable

@Serializable
data class ShopApplicationRequest(
    val idempotencyKey: String,
    val name: String,
    val phone: String? = null,
    val address: String? = null,
    val preciseLocationConsent: Boolean = false,
)

@Serializable
data class ShopApplicationResponse(
    val id: String,
    val status: String,
    val reviewReason: String? = null,
    val name: String = "",
    val address: String? = null,
    val appealText: String? = null,
    val phone: String? = null,
)

@Serializable
data class ReviewDecision(val decision: String, val reason: String?)

interface OnboardingApi {
    suspend fun createDraft(request: ShopApplicationRequest): ShopApplicationResponse
    suspend fun consent(id: String): ShopApplicationResponse
    suspend fun submit(id: String): ShopApplicationResponse
    suspend fun appeal(id: String, text: String): ShopApplicationResponse
    suspend fun queue(): List<ShopApplicationResponse>
    suspend fun review(id: String, decision: ReviewDecision): ShopApplicationResponse
}

class OnboardingApiImpl(private val client: HttpClient) : OnboardingApi {
    override suspend fun createDraft(request: ShopApplicationRequest): ShopApplicationResponse = safeApiCallRaw {
        client.post("/api/shop-applications") { contentType(ContentType.Application.Json); setBody(request) }
    }
    override suspend fun consent(id: String): ShopApplicationResponse = safeApiCallRaw {
        client.post("/api/shop-applications/$id/consent")
    }
    override suspend fun submit(id: String): ShopApplicationResponse = safeApiCallRaw {
        client.post("/api/shop-applications/$id/submit")
    }
    override suspend fun appeal(id: String, text: String): ShopApplicationResponse = safeApiCallRaw {
        client.post("/api/shop-applications/$id/appeal") {
            contentType(ContentType.Application.Json)
            setBody(mapOf("text" to text))
        }
    }
    override suspend fun queue(): List<ShopApplicationResponse> = safeApiCallRaw {
        client.get("/api/admin/shop-applications") { parameter("status", "SUBMITTED") }
    }
    override suspend fun review(id: String, decision: ReviewDecision): ShopApplicationResponse = safeApiCallRaw {
        client.post("/api/admin/shop-applications/$id/review") {
            contentType(ContentType.Application.Json)
            setBody(decision)
        }
    }
}
