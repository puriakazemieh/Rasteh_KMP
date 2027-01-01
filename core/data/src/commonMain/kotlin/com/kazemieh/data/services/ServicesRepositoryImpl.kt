package com.kazemieh.data.services

import com.kazemieh.common.AppResult
import com.kazemieh.common.services.*
import com.kazemieh.domain.services.Appointment
import com.kazemieh.domain.services.GiftCard
import com.kazemieh.domain.services.ReturnRequest
import com.kazemieh.domain.services.ServicesRepository
import com.kazemieh.network.common.safeApiCall
import com.kazemieh.network.services.ServicesApi
import com.kazemieh.network.services.dto.CreateAppointmentRequest
import com.kazemieh.network.services.dto.GiftCardResponse
import com.kazemieh.network.services.dto.CreateReturnRequest
import com.kazemieh.network.services.dto.RedeemGiftCardRequest

class ServicesRepositoryImpl(private val api: ServicesApi) : ServicesRepository {
    override suspend fun listTickets(offset: Int, staff: Boolean): AppResult<List<SupportTicket>> =
        safeApiCall { api.listTickets(offset, staff) }

    override suspend fun openTicket(request: OpenTicket): AppResult<SupportThread> =
        safeApiCall { api.openTicket(request) }

    override suspend fun ticket(id: String, staff: Boolean): AppResult<SupportThread> =
        safeApiCall { api.ticket(id, staff) }

    override suspend fun replyTicket(id: String, staff: Boolean, request: ReplyTicket): AppResult<SupportThread> =
        safeApiCall { api.replyTicket(id, staff, request) }

    override suspend fun customerDiscounts(): AppResult<List<CustomerDiscount>> =
        safeApiCall { api.customerDiscounts() }

    override suspend fun claimDiscount(id: Long): AppResult<CustomerDiscount> =
        safeApiCall { api.claimDiscount(id) }

    override suspend fun issueGiftCard(purchase: GiftPurchase): AppResult<GiftCard> =
        safeApiCall { api.issueGiftCard(purchase).domain() }

    override suspend fun redeemGiftCard(code: String): AppResult<GiftCard> =
        safeApiCall { api.redeemGiftCard(RedeemGiftCardRequest(code)).domain() }

    override suspend fun getGiftCards(): AppResult<List<GiftCard>> =
        safeApiCall { api.getGiftCards().map { it.domain() } }

    private fun GiftCardResponse.domain() = GiftCard(id, code, initialAmount, balance, ownerUserId, createdAt,
        chargedAmount, debitId, smsStatus, redeemed, walletCreditedAmount)

    override suspend fun getAppointments(): AppResult<List<Appointment>> = safeApiCall {
        api.getAppointments().map { Appointment(it.id, it.shopId, it.shopName, it.scheduledAt, it.note, it.status) }
    }
    override suspend fun bookAppointment(shopId: Long, scheduledAt: String, note: String?): AppResult<Appointment> = safeApiCall {
        api.bookAppointment(CreateAppointmentRequest(shopId, scheduledAt, note)).let { Appointment(it.id, it.shopId, it.shopName, it.scheduledAt, it.note, it.status) }
    }
    override suspend fun getReturns(): AppResult<List<ReturnRequest>> = safeApiCall {
        api.getReturns().map { ReturnRequest(it.id, it.orderId, it.reason, it.status, it.createdAt) }
    }
    override suspend fun createReturn(orderId: Long, reason: String?): AppResult<ReturnRequest> = safeApiCall {
        api.createReturn(CreateReturnRequest(orderId, reason)).let { ReturnRequest(it.id, it.orderId, it.reason, it.status, it.createdAt) }
    }
}
