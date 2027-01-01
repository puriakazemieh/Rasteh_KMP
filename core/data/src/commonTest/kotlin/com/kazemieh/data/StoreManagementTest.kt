package com.kazemieh.data

import com.kazemieh.common.AppResult
import com.kazemieh.data.marketplace.repository.StoreManagementRepositoryImpl
import com.kazemieh.domain.authorization.*
import com.kazemieh.network.authorization.StoreAccessApi
import com.kazemieh.network.marketplace.MarketplaceApiImpl
import com.kazemieh.network.marketplace.dto.request.CreateRastehRequest
import com.kazemieh.network.onboarding.OnboardingApiImpl
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.*
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpRequestData
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlin.test.*

class StoreManagementTest {
    private val draft = StoreDraft("بازار", null, "خیابان اول")
    private val id = "46c7a6bf-6dc9-4cce-b71a-c53a398327a6"

    private fun client(handler: (HttpRequestData) -> String) = HttpClient(MockEngine { request ->
        respond(handler(request), HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()))
    }) { install(ContentNegotiation) { json() } }

    private fun repository(client: HttpClient) = StoreManagementRepositoryImpl(OnboardingApiImpl(client), StoreAccessApi(client))

    @Test
    fun lostSubmitResponseDoesNotRepeatConsentOrSubmit() = runTest {
        val calls = mutableListOf<String>()
        val client = client {
            calls.add(it.url.encodedPath)
            val state = listOf("DRAFT", "CONSENTED", "SUBMITTED", "SUBMITTED")[calls.lastIndex]
            """{"id":"$id","status":"$state"}"""
        }
        try {
            val repo = repository(client)
            assertIs<AppResult.Error>(repo.submit(draft, "stable-key", false))
            assertTrue(calls.isEmpty())
            repeat(2) {
                val result = assertIs<AppResult.Success<StoreApplication>>(repo.submit(draft, "stable-key", true))
                assertEquals("SUBMITTED", result.data.status)
            }
            val base = "/api/shop-applications"
            assertEquals(listOf(base, "$base/$id/consent", "$base/$id/submit", base), calls)
        } finally { client.close() }
    }

    @Test
    fun mismatchedConsentStopsBeforeSubmission() = runTest {
        var count = 0
        val client = client {
            if (++count == 1) """{"id":"$id","status":"DRAFT"}"""
            else """{"id":"another","status":"CONSENTED"}"""
        }
        try {
            assertIs<AppResult.Error>(repository(client).submit(draft, "key", true))
            assertEquals(2, count)
        } finally { client.close() }
    }

    @Test
    fun rejectForeignShopAndOwnerRevocation() = runTest {
        val calls = mutableListOf<String>()
        val client = client {
            calls.add(it.method.value + " " + it.url.encodedPath)
            """{"id":"$id","shopId":4,"userId":7,"role":"SUPPORT","status":"INVITED"}"""
        }
        try {
            val repo = repository(client)
            assertIs<AppResult.Error>(repo.revoke(StoreMember(id, 3, 7, "OWNER", "ACTIVE")))
            assertIs<AppResult.Error>(repo.invite(3, 7, InviteRole.SUPPORT))
            assertIs<AppResult.Success<StoreMember>>(repo.invite(4, 7, InviteRole.SUPPORT))
            assertIs<AppResult.Success<Unit>>(repo.revoke(StoreMember(id, 4, 7, "SUPPORT", "INVITED")))
            assertEquals(listOf("POST /api/shops/3/memberships", "POST /api/shops/4/memberships",
                "DELETE /api/shops/4/memberships/$id"), calls)
        } finally { client.close() }
    }

    @Test
    fun reviewRequiresReasonAndDoesNotClaimOwnership() = runTest {
        var count = 0
        val client = client {
            count++
            assertEquals("/api/admin/shop-applications/$id/review", it.url.encodedPath)
            """{"id":"$id","status":"CLAIM_PENDING"}"""
        }
        try {
            val repo = repository(client)
            assertIs<AppResult.Error>(repo.review(id, ApplicationDecision.REJECTED, " "))
            val result = assertIs<AppResult.Success<StoreApplication>>(repo.review(id, ApplicationDecision.APPROVED, null))
            assertEquals("CLAIM_PENDING", result.data.status)
            assertEquals(1, count)
        } finally { client.close() }
    }

    @Test
    fun editUsesExistingMarketId() = runTest {
        val client = client {
            assertEquals(HttpMethod.Put, it.method)
            assertEquals("/api/admin/rastehs/4", it.url.encodedPath)
            """{"id":4,"label":"بازار","colorOklch":null,"iconKey":"bag","sortOrder":2}"""
        }
        try {
            val result = MarketplaceApiImpl(client).adminUpdateRasteh(4, CreateRastehRequest("بازار", null, "bag", 2))
            assertEquals(4L, result.id)
        } finally { client.close() }
    }
}
