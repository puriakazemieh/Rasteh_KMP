package com.kazemieh.network

import com.kazemieh.common.AppResult
import com.kazemieh.network.chattools.ChatToolsApiImpl
import com.kazemieh.network.indoor.IndoorDirectoryApiImpl
import com.kazemieh.network.meetup.ProposeHandoverRequestDto
import com.kazemieh.network.meetup.SafeMeetupApiImpl
import com.kazemieh.network.scorecard.OpenGuaranteeClaimRequestDto
import com.kazemieh.network.scorecard.SellerScorecardApiImpl
import com.kazemieh.network.surplus.SurplusBagApiImpl
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class BenchmarkWriteApisMockEngineTest {

    private fun jsonClient(
        handler: io.ktor.client.engine.mock.MockRequestHandleScope.(io.ktor.client.request.HttpRequestData) -> io.ktor.client.request.HttpResponseData,
    ): HttpClient = HttpClient(MockEngine(handler)) {
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
    }

    private val jsonHeaders = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())

    @Test
    fun `safe meetup proposeAppointment posts to handovers and decodes response`() = runTest {
        var capturedMethod: HttpMethod? = null
        var capturedPath: String? = null
        val client = jsonClient { req ->
            capturedMethod = req.method
            capturedPath = req.url.encodedPath
            respond(
                content = """{"id":55,"conversationId":12,"spotId":9,"scheduledAt":"2026-12-30T10:00:00Z","status":"PROPOSED"}""",
                status = HttpStatusCode.OK,
                headers = jsonHeaders,
            )
        }

        val api = SafeMeetupApiImpl(client)
        val res = api.proposeAppointment(
            ProposeHandoverRequestDto(
                conversationId = 12L,
                spotId = 9L,
                sellerUserId = 4L,
                scheduledAt = "2026-12-30T10:00:00Z",
            ),
        )

        assertEquals(HttpMethod.Post, capturedMethod)
        assertEquals("/api/v1/handovers", capturedPath)
        val dto = assertIs<AppResult.Success<*>>(res).data
        assertEquals(55L, (dto as com.kazemieh.network.meetup.HandoverAppointmentDto).id)
        assertEquals("PROPOSED", dto.status)
        client.close()
    }

    @Test
    fun `safe meetup proposeAppointment maps server error to AppResult Error`() = runTest {
        val client = jsonClient {
            respond(
                content = """{"message":"Forbidden"}""",
                status = HttpStatusCode.Forbidden,
                headers = jsonHeaders,
            )
        }
        val api = SafeMeetupApiImpl(client)
        val res = api.proposeAppointment(
            ProposeHandoverRequestDto(1L, null, 2L, 3L, "2026-12-30T10:00:00Z"),
        )
        assertIs<AppResult.Error>(res)
        assertEquals(403, res.code)
        client.close()
    }

    @Test
    fun `surplus bag reserveBag posts to bag endpoint and decodes reservation`() = runTest {
        var capturedPath: String? = null
        var capturedMethod: HttpMethod? = null
        val client = jsonClient { req ->
            capturedMethod = req.method
            capturedPath = req.url.encodedPath
            respond(
                content = """{"id":71,"bagId":19,"quantity":2,"status":"RESERVED"}""",
                status = HttpStatusCode.OK,
                headers = jsonHeaders,
            )
        }
        val api = SurplusBagApiImpl(client)
        val res = api.reserveBag(bagId = 19L, quantity = 2)

        assertEquals(HttpMethod.Post, capturedMethod)
        assertEquals("/api/v1/surplus-bags/19/reserve", capturedPath)
        val dto = assertIs<AppResult.Success<com.kazemieh.network.surplus.SurplusBagReservationDto>>(res).data
        assertEquals(71L, dto.id)
        assertEquals(2, dto.quantity)
        client.close()
    }

    @Test
    fun `surplus bag reserveBag returns 409 error when sold out`() = runTest {
        val client = jsonClient {
            respond(content = """{"message":"Sold out"}""", status = HttpStatusCode.Conflict, headers = jsonHeaders)
        }
        val res = SurplusBagApiImpl(client).reserveBag(19L, 1)
        assertIs<AppResult.Error>(res)
        assertEquals(409, res.code)
        client.close()
    }

    @Test
    fun `chat tools acceptOfferCard posts to offer-card accept endpoint`() = runTest {
        var capturedPath: String? = null
        var capturedMethod: HttpMethod? = null
        val client = jsonClient { req ->
            capturedMethod = req.method
            capturedPath = req.url.encodedPath
            respond(
                content = """{"id":33,"conversationId":8,"shopLocationId":5,"titleFa":"Cable","quotedPriceMinorUnits":120000,"quantity":1,"status":"ACCEPTED"}""",
                status = HttpStatusCode.OK,
                headers = jsonHeaders,
            )
        }
        val res = ChatToolsApiImpl(client).acceptOfferCard(33L)
        assertEquals(HttpMethod.Post, capturedMethod)
        assertEquals("/api/v1/chat-tools/offer-cards/33/accept", capturedPath)
        val dto = assertIs<AppResult.Success<com.kazemieh.network.chattools.ChatOfferCardDto>>(res).data
        assertEquals("ACCEPTED", dto.status)
        client.close()
    }

    @Test
    fun `indoor directory getOfflinePack decodes checksum and units`() = runTest {
        val client = jsonClient {
            respond(
                content = """{"buildingId":4,"nameFa":"Passage A","floorsCount":3,"entrancesJson":"[]","packVersion":2,"sha256Checksum":"abc123def","units":[{"shopLocationId":10,"floorNumber":1,"corridorNameFa":"East","unitNumber":"102","nearestEntranceFa":"Main","hasElevatorAccess":true,"notesFa":""}]}""",
                status = HttpStatusCode.OK,
                headers = jsonHeaders,
            )
        }
        val res = IndoorDirectoryApiImpl(client).getOfflinePack(4L)
        val dto = assertIs<AppResult.Success<com.kazemieh.network.indoor.OfflineBuildingPackDto>>(res).data
        assertEquals("abc123def", dto.sha256Checksum)
        assertEquals(1, dto.units.size)
        assertEquals("102", dto.units.first().unitNumber)
        client.close()
    }

    @Test
    fun `seller scorecard openGuaranteeClaim posts to guarantee-claims endpoint`() = runTest {
        var capturedPath: String? = null
        var capturedMethod: HttpMethod? = null
        val client = jsonClient { req ->
            capturedMethod = req.method
            capturedPath = req.url.encodedPath
            respond(
                content = """{"id":99,"userId":3,"shopLocationId":7,"referenceType":"ORDER","referenceId":44,"reason":"Wrong item","status":"OPEN","resolutionNote":"","createdAt":"2026-12-28T10:00:00Z"}""",
                status = HttpStatusCode.OK,
                headers = jsonHeaders,
            )
        }
        val res = SellerScorecardApiImpl(client).openGuaranteeClaim(
            OpenGuaranteeClaimRequestDto(
                shopLocationId = 7L,
                referenceType = "ORDER",
                referenceId = 44L,
                reason = "Wrong item",
            ),
        )
        assertEquals(HttpMethod.Post, capturedMethod)
        assertEquals("/api/v1/guarantee-claims", capturedPath)
        val dto = assertIs<AppResult.Success<com.kazemieh.network.scorecard.GuaranteeClaimDto>>(res).data
        assertEquals(99L, dto.id)
        assertEquals("ORDER", dto.referenceType)
        assertEquals(44L, dto.referenceId)
        client.close()
    }
}
