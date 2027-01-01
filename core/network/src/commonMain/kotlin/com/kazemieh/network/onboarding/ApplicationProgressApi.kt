package com.kazemieh.network.onboarding

import com.kazemieh.network.common.safeApiCallRaw
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.isSuccess
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.Serializable
import kotlin.io.encoding.Base64

@Serializable
data class SellerDocumentResponse(val id: String, val available: Boolean)

@Serializable
data class ApplicationProgressResponse(
    val application: ShopApplicationResponse,
    val documents: List<SellerDocumentResponse>,
    val claimStatus: String?,
)

@Serializable
data class SellerClaimResponse(val status: String, val sent: Boolean, val retryAfterSeconds: Int)

class ApplicationProgressApi(private val http: HttpClient) {
    suspend fun mine(): List<ShopApplicationResponse> = safeApiCallRaw { http.get("/api/shop-applications/mine") }
    suspend fun reviewClaims(): List<ShopApplicationResponse> = safeApiCallRaw {
        http.get("/api/admin/shop-applications") { parameter("status", "CLAIM_PENDING") }
    }
    suspend fun detail(id: String): ApplicationProgressResponse = safeApiCallRaw {
        http.get("/api/shop-applications/$id/progress")
    }
    suspend fun upload(id: String, photo: String): SellerDocumentResponse = safeApiCallRaw {
        http.post("/api/shop-applications/$id/evidence/upload") { contentType(ContentType.Application.Json); setBody(mapOf("photo" to photo)) }
    }
    suspend fun document(id: String, doc: String): String {
        val response = http.get("/api/shop-applications/$id/evidence/$doc/file")
        if (!response.status.isSuccess()) safeApiCallRaw<Unit> { response }
        return Base64.encode(response.body<ByteArray>())
    }
    suspend fun sendCode(id: String): SellerClaimResponse = safeApiCallRaw {
        http.post("/api/shop-applications/$id/claim")
    }
    suspend fun verify(id: String, otp: String): Unit = safeApiCallRaw {
        http.post("/api/shop-applications/$id/claim/verify") { contentType(ContentType.Application.Json); setBody(mapOf("otp" to otp)) }
    }
    suspend fun approve(id: String): Unit = safeApiCallRaw {
        http.post("/api/admin/shop-applications/$id/claim/approve")
    }
}
