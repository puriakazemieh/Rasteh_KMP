package local.exchange

import com.kazemieh.common.AppResult
import com.kazemieh.data.exchange.ExchangeRepositoryImpl
import com.kazemieh.data.wallet.repository.WalletRepositoryImpl
import com.kazemieh.domain.wallet.AdminWithdrawalAction
import com.kazemieh.network.admin.AdminApiImpl
import com.kazemieh.network.wallet.WalletApiImpl
import com.kazemieh.common.exchange.VerifyPayoutOwnership
import com.kazemieh.network.auth.AuthApiImpl
import com.kazemieh.network.auth.dto.request.LoginWithOtpRequest
import com.kazemieh.network.auth.dto.request.RefreshTokenRequest
import com.kazemieh.network.auth.dto.request.SendLoginOtpRequest
import com.kazemieh.network.auth.dto.response.AuthResponse
import com.kazemieh.network.exchange.ExchangeApi
import io.ktor.client.HttpClient
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.call.body
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

suspend fun checkPayoutReview(customer: HttpClient, manager: HttpClient, seller: ExchangeRepositoryImpl, id: Long, order: Long) {
    val admin = WalletRepositoryImpl(WalletApiImpl(manager), AdminApiImpl(manager))
    val unauthorised = WalletRepositoryImpl(WalletApiImpl(customer), AdminApiImpl(customer))
    suspend fun lookup(payoutId: Long = id) =
        (admin.listWithdrawals(null) as AppResult.Success).data.single { it.id == payoutId }

    suspend fun approve(payoutId: Long = id) =
        admin.processWithdrawal(payoutId, AdminWithdrawalAction.Decide("APPROVED", null))

    suspend fun record(payoutId: Long) =
        admin.processWithdrawal(payoutId, AdminWithdrawalAction.Decide("PAID", null, "probe-receipt-01"))

    suspend fun verify(payoutId: Long = id) {
        check(admin.processWithdrawal(payoutId, AdminWithdrawalAction.VerifyOwnership) is AppResult.Success)
    }

    val initial = requireNotNull(lookup().payoutChecks)
    check(initial.ownership == "UNCHECKED" && initial.ledgerConsistent && initial.ledgerShortfall == 0.0)
    check((unauthorised.processWithdrawal(id, AdminWithdrawalAction.VerifyOwnership) as AppResult.Error).code == 403)
    check((approve() as AppResult.Error).code == 409)
    verify()
    check(lookup().payoutChecks?.ownership == "UNAVAILABLE")
    check((approve() as AppResult.Error).code == 409)
    println("PAYOUT_CHECKS")
    val second = readln().toLong()
    println("PAYOUT_MISMATCH")
    check(readln() == "PAYOUT_READY")
    verify()
    check(lookup().payoutChecks?.ownership == "MISMATCH")
    check((approve() as AppResult.Error).code == 409)
    println("PAYOUT_VERIFIED")
    check(readln() == "PAYOUT_READY")
    verify()
    val underfunded = requireNotNull(lookup().payoutChecks)
    check(underfunded.ownership == "VERIFIED" && !underfunded.ledgerConsistent && underfunded.ledgerShortfall == 1.0)
    check((approve() as AppResult.Error).code == 409)
    println("PAYOUT_RESTORE_HOLD")
    check(readln() == "PAYOUT_READY")
    check(lookup().payoutChecks?.ownership == "EXPIRED")
    check((approve() as AppResult.Error).code == 409)
    verify()
    check((record(id) as AppResult.Error).code == 409)
    val wrongOrder = AdminWithdrawalAction.OpenCase(order + 1, "Different payout")
    check((admin.processWithdrawal(id, wrongOrder) as AppResult.Error).code == 404)
    val reason = "اختلاف مبلغ سفارش"
    check(admin.processWithdrawal(id, AdminWithdrawalAction.OpenCase(order, reason)) is AppResult.Success)
    val dispute = requireNotNull(lookup().payoutChecks).openCases.single()
    check(dispute.orderId == order && dispute.reason == reason)
    check((approve() as AppResult.Error).code == 409)
    val close = AdminWithdrawalAction.CloseCase(dispute.id, "رسید و مبلغ تطبیق داده شد")
    check((admin.processWithdrawal(second, close) as AppResult.Error).code == 404)
    check(admin.processWithdrawal(id, close) is AppResult.Success)
    check(approve() is AppResult.Success)
    check(lookup().status == "APPROVED" && lookup().payoutChecks?.receiptReference == null)
    check(record(id) is AppResult.Success)
    check(record(id) is AppResult.Success)
    check(lookup().status == "PAID" && lookup().payoutChecks?.receiptReference == "PROBE-RECEIPT-01")
    verify(second)
    check(approve(second) is AppResult.Success)
    check((record(second) as AppResult.Error).code == 409)
    val secondRow = lookup(second)
    check(secondRow.status == "APPROVED")
    check(admin.processWithdrawal(second, AdminWithdrawalAction.OpenCase(secondRow.settlementOrderIds.single(), reason))
        is AppResult.Success)
    val rejectedCase = requireNotNull(lookup(second).payoutChecks).openCases.single()
    val reject = AdminWithdrawalAction.Decide("REJECTED", "test refund")
    check(admin.processWithdrawal(second, reject) is AppResult.Success)
    check(lookup(second).payoutChecks?.openCases?.single()?.id == rejectedCase.id)
    check(admin.processWithdrawal(second, AdminWithdrawalAction.CloseCase(rejectedCase.id, "پرونده پس از استرداد بررسی شد"))
        is AppResult.Success)
    val sellerView = (seller.balances() as AppResult.Success).data.flatMap { it.withdrawals }.single { it.id == id }
    check(sellerView.ownership == "VERIFIED" && sellerView.bankName == "ملت" && sellerView.suffix == "0001")
}

suspend fun checkDirectPayout(port: Long, shopId: Long, payout: Long, other: ExchangeRepositoryImpl, seller: ExchangeRepositoryImpl) {
    val input = VerifyPayoutOwnership("0010007700")
    check((seller.verifyPayoutOwnership(shopId, payout, input) as AppResult.Error).code == 409)
    check((other.verifyPayoutOwnership(shopId, payout, input) as AppResult.Error).code in setOf(403, 404))
    val phone = "09120000678"
    fun client(token: String? = null) = HttpClient {
        install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
        defaultRequest {
            url("http://127.0.0.1:$port/")
            contentType(ContentType.Application.Json)
            token?.let { bearerAuth(it) }
        }
    }
    client().use { public ->
        val auth = AuthApiImpl(public)
        check(auth.sendLoginOtp(SendLoginOtpRequest(phone)).sent)
        println("DIRECT_PAYOUT_CODE")
        val loggedIn = auth.loginWithOtp(LoginWithOtpRequest(phone, readln()))
        val session = public.post("api/auth/refresh") { setBody(RefreshTokenRequest(loggedIn.refreshToken)) }.body<AuthResponse>()
        client(session.accessToken).use { authenticated ->
            val verified = ExchangeRepositoryImpl(ExchangeApi(authenticated))
            val balance = (verified.verifyPayoutOwnership(shopId, payout, input) as AppResult.Success).data
            check(balance.withdrawals.single { it.id == payout }.ownership == "VERIFIED")
            check((verified.verifyPayoutOwnership(shopId, payout, input) as AppResult.Error).code == 429)
            println("DIRECT_PAYOUT_PHONE_CHANGE")
            check(readln() == "PHONE_CHANGED")
            val refreshed = (verified.balances() as AppResult.Success).data.single { it.shopId == shopId }
            check(refreshed.withdrawals.single { it.id == payout }.ownership == "EXPIRED")
        }
    }
}
