package com.kazemieh.network.services

import com.kazemieh.common.services.*
import com.kazemieh.network.common.safeApiCallRaw
import com.kazemieh.network.services.dto.*
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.parameter
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType

interface ServicesApi {
    suspend fun listTickets(offset: Int, staff: Boolean): List<SupportTicket>
    suspend fun openTicket(request: OpenTicket): SupportThread
    suspend fun ticket(id: String, staff: Boolean): SupportThread
    suspend fun replyTicket(id: String, staff: Boolean, request: ReplyTicket): SupportThread
    suspend fun customerDiscounts(): List<CustomerDiscount>
    suspend fun claimDiscount(id: Long): CustomerDiscount
    suspend fun issueGiftCard(request: GiftPurchase): GiftCardResponse
    suspend fun redeemGiftCard(request: RedeemGiftCardRequest): GiftCardResponse
    suspend fun getGiftCards(): List<GiftCardResponse>
    suspend fun getAppointments(): List<AppointmentResponse>
    suspend fun bookAppointment(request: CreateAppointmentRequest): AppointmentResponse
    suspend fun getReturns(): List<ReturnResponse>
    suspend fun createReturn(request: CreateReturnRequest): ReturnResponse
}

class ServicesApiImpl(private val client: HttpClient) : ServicesApi {
    private fun ticketPath(staff: Boolean) = if (staff) "/api/admin/support/tickets" else "/api/support/tickets"

    override suspend fun listTickets(offset: Int, staff: Boolean): List<SupportTicket> = safeApiCallRaw {
        client.get(ticketPath(staff)) { parameter("offset", offset) }
    }

    override suspend fun openTicket(request: OpenTicket): SupportThread = safeApiCallRaw {
        client.post(ticketPath(false)) { contentType(ContentType.Application.Json); setBody(request) }
    }

    override suspend fun ticket(id: String, staff: Boolean): SupportThread = safeApiCallRaw {
        client.get("${ticketPath(staff)}/$id")
    }

    override suspend fun replyTicket(id: String, staff: Boolean, request: ReplyTicket): SupportThread = safeApiCallRaw {
        client.post("${ticketPath(staff)}/$id/messages") { contentType(ContentType.Application.Json); setBody(request) }
    }

    override suspend fun customerDiscounts(): List<CustomerDiscount> = safeApiCallRaw {
        client.get("/api/customer/discounts")
    }

    override suspend fun claimDiscount(id: Long): CustomerDiscount = safeApiCallRaw {
        client.post("/api/customer/discounts/$id/claim")
    }

    override suspend fun issueGiftCard(request: GiftPurchase): GiftCardResponse = safeApiCallRaw {
        client.post("/api/giftcards") { contentType(ContentType.Application.Json); setBody(request) }
    }
    override suspend fun redeemGiftCard(request: RedeemGiftCardRequest): GiftCardResponse = safeApiCallRaw {
        client.post("/api/giftcards/redeem") { contentType(ContentType.Application.Json); setBody(request) }
    }
    override suspend fun getGiftCards(): List<GiftCardResponse> = safeApiCallRaw { client.get("/api/giftcards/mine") }
    override suspend fun getAppointments(): List<AppointmentResponse> = safeApiCallRaw { client.get("/api/appointments/mine") }
    override suspend fun bookAppointment(request: CreateAppointmentRequest): AppointmentResponse = safeApiCallRaw {
        client.post("/api/appointments") { contentType(ContentType.Application.Json); setBody(request) }
    }
    override suspend fun getReturns(): List<ReturnResponse> = safeApiCallRaw { client.get("/api/returns/mine") }
    override suspend fun createReturn(request: CreateReturnRequest): ReturnResponse = safeApiCallRaw {
        client.post("/api/returns") { contentType(ContentType.Application.Json); setBody(request) }
    }
}
