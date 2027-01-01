package com.kazemieh.domain.services

import com.kazemieh.common.AppResult
import com.kazemieh.common.services.*

interface ServicesRepository {
    suspend fun listTickets(offset: Int, staff: Boolean): AppResult<List<SupportTicket>>
    suspend fun openTicket(request: OpenTicket): AppResult<SupportThread>
    suspend fun ticket(id: String, staff: Boolean): AppResult<SupportThread>
    suspend fun replyTicket(id: String, staff: Boolean, request: ReplyTicket): AppResult<SupportThread>
    suspend fun customerDiscounts(): AppResult<List<CustomerDiscount>>
    suspend fun claimDiscount(id: Long): AppResult<CustomerDiscount>
    suspend fun issueGiftCard(purchase: GiftPurchase): AppResult<GiftCard>
    suspend fun redeemGiftCard(code: String): AppResult<GiftCard>
    suspend fun getGiftCards(): AppResult<List<GiftCard>>
    suspend fun getAppointments(): AppResult<List<Appointment>>
    suspend fun bookAppointment(shopId: Long, scheduledAt: String, note: String?): AppResult<Appointment>
    suspend fun getReturns(): AppResult<List<ReturnRequest>>
    suspend fun createReturn(orderId: Long, reason: String?): AppResult<ReturnRequest>
}
