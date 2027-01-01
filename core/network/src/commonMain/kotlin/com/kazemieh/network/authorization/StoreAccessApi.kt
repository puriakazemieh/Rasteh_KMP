package com.kazemieh.network.authorization

import com.kazemieh.network.common.safeApiCallRaw
import io.ktor.client.HttpClient
import io.ktor.client.request.*
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.Serializable

@Serializable
data class MemberDto(val id: String, val shopId: Long, val userId: Long, val role: String, val status: String)

@Serializable
data class InviteDto(val userId: Long, val role: String)

@Serializable
data class PlatformManagerDto(val id: String, val userId: Long, val displayName: String, val role: String, val grantedAt: String)

class StoreAccessApi(private val client: HttpClient) {
    suspend fun platformManagers(): List<PlatformManagerDto> = safeApiCallRaw {
        client.get("/api/admin/roles")
    }

    suspend fun access(shopId: Long?): CapabilityResponse = safeApiCallRaw {
        client.get("/api/me/capabilities") { shopId?.let { parameter("shopId", it) } }
    }

    suspend fun members(shopId: Long): List<MemberDto> = safeApiCallRaw {
        client.get("/api/shops/$shopId/memberships")
    }

    suspend fun invite(shopId: Long, invite: InviteDto): MemberDto = safeApiCallRaw {
        client.post("/api/shops/$shopId/memberships") {
            contentType(ContentType.Application.Json)
            setBody(invite)
        }
    }

    suspend fun revoke(shopId: Long, id: String): Unit = safeApiCallRaw {
        client.delete("/api/shops/$shopId/memberships/$id")
    }
}
