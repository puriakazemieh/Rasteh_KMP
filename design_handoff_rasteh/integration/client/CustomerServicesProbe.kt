package local.exchange

import com.kazemieh.common.services.GiftPurchase
import com.kazemieh.common.services.OpenTicket
import com.kazemieh.common.services.ReplyTicket
import com.kazemieh.network.cart.CartApiImpl
import com.kazemieh.network.cart.dto.request.AddCartItemRequest
import com.kazemieh.network.cart.dto.request.ApplyDiscountRequest
import com.kazemieh.network.common.ApiException
import com.kazemieh.network.services.ServicesApiImpl
import com.kazemieh.network.services.dto.RedeemGiftCardRequest
import com.kazemieh.network.wallet.WalletApiImpl
import io.ktor.client.HttpClient
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import java.util.UUID

internal var customerServicesStep = ""

private fun key() = UUID.randomUUID().toString()
private suspend fun denied(status: Int, operation: suspend () -> Any?) {
    val failure = runCatching { operation() }.exceptionOrNull()
    check(failure is ApiException && failure.code == status) {
        "Expected HTTP $status, got ${(failure as? ApiException)?.code ?: failure?.javaClass?.simpleName}"
    }
}

internal suspend fun checkCustomerServices(
    buyer: HttpClient, seller: HttpClient, manager: HttpClient, variant: Long, discountId: Long,
) {
    val customer = ServicesApiImpl(buyer)
    val staff = ServicesApiImpl(manager)
    val other = ServicesApiImpl(seller)

    customerServicesStep = "support conversation"
    val request = OpenTicket(key(), "پیگیری سفارش", "می‌خواهم وضعیت سفارش را بررسی کنم.")
    val opened = customer.openTicket(request)
    check(opened.ticket.status == "AWAITING_SUPPORT" && opened.messages.single().sender == "CUSTOMER")
    check(customer.openTicket(request) == opened)
    denied(409) { customer.openTicket(request.copy(body = "درخواست متفاوت")) }
    denied(404) { other.ticket(request.id, false) }
    denied(403) { customer.listTickets(0, true) }
    denied(403) { customer.replyTicket(request.id, true, ReplyTicket(key(), "پاسخ غیرمجاز")) }
    check(staff.listTickets(0, true).any { it.id == request.id })
    val reply = ReplyTicket(key(), "درخواست شما بررسی شد.")
    check(staff.replyTicket(request.id, true, reply).messages.last().sender == "SUPPORT")
    check(staff.replyTicket(request.id, true, reply).messages.size == 2)
    check(customer.listTickets(0, false).single().status == "ANSWERED")
    val followUp = customer.replyTicket(request.id, false, ReplyTicket(key(), "سپاس، سؤال دیگری دارم."))
    check(followUp.ticket.status == "AWAITING_SUPPORT" && followUp.messages.size == 3)

    customerServicesStep = "claim and apply discounts"
    val catalog = customer.customerDiscounts()
    val available = catalog.single { it.id == discountId }
    check(available.code == null && available.status == "AVAILABLE" && available.endsAt != null)
    check(available.minOrderRial == 400000.0 && available.maxDiscountRial == 50000.0)
    val cart = CartApiImpl(buyer)
    denied(404) { cart.applyDiscount(ApplyDiscountRequest("SERVICES15")) }
    val claimed = coroutineScope {
        val calls = List(2) { async { customer.claimDiscount(discountId) } }.map { it.await() }
        check(calls.distinct().size == 1)
        calls.first()
    }
    check(claimed.code == "SERVICES15" && claimed.status == "CLAIMED")
    check(other.customerDiscounts().single { it.id == discountId }.code == null)
    denied(400) { cart.applyDiscount(ApplyDiscountRequest("SERVICES15")) }
    val line = cart.addItem(AddCartItemRequest(variantId = variant, qty = 1)).items.single()
    val discounted = cart.applyDiscount(ApplyDiscountRequest(requireNotNull(claimed.code)))
    check(discounted.appliedDiscountCode == claimed.code && discounted.discountAmount == 50000.0)
    println("EXPIRE_DISCOUNT")
    check(readln() == "DISCOUNT_EXPIRED")
    check(customer.customerDiscounts().single { it.id == discountId }.status == "EXPIRED")
    check(cart.getCart().discountAmount == 0.0)
    cart.removeDiscount()
    cart.remove(line.id)

    customerServicesStep = "paid gift and SMS receipt"
    val buyerWallet = WalletApiImpl(buyer)
    val sellerWallet = WalletApiImpl(seller)
    val startingBalance = buyerWallet.getBalance().balance
    val invalid = GiftPurchase(10_000_000, key())
    denied(400) { customer.issueGiftCard(invalid) }
    check(buyerWallet.getBalance().balance == startingBalance)
    val purchase = GiftPurchase(900, key(), "مریم", "۰۹۱۲ ۰۰۰ ۰۶۳۸", "تولدت مبارک", true)
    val receipts = coroutineScope {
        List(2) { async { customer.issueGiftCard(purchase) } }.map { it.await() }
    }
    val issued = customer.issueGiftCard(purchase)
    check(receipts.all { it.debitId == issued.debitId && it.code == issued.code })
    check(issued.code.length == 16 && issued.chargedAmount == 900L && issued.debitId != null && issued.smsStatus == "SENT")
    check(buyerWallet.getBalance().balance == startingBalance - 900)
    denied(409) { customer.issueGiftCard(purchase.copy(amount = 901)) }
    check(other.getGiftCards().none { it.id == issued.id })
    val recipientBalance = sellerWallet.getBalance().balance
    val claim = other.redeemGiftCard(RedeemGiftCardRequest(issued.code))
    check(claim.redeemed && claim.walletCreditedAmount == 900L && claim.balance == 0.0)
    check(other.redeemGiftCard(RedeemGiftCardRequest(issued.code)) == claim)
    denied(409) { customer.redeemGiftCard(RedeemGiftCardRequest(issued.code)) }
    check(sellerWallet.getBalance().balance == recipientBalance + 900)
    check(customer.getGiftCards().single { it.id == issued.id }.redeemed)
    val unsure = customer.issueGiftCard(GiftPurchase(100, key(), recipientPhone = "09120000639", sendSms = true))
    check(unsure.smsStatus == "UNCONFIRMED" && unsure.chargedAmount == 100L && unsure.code.isNotEmpty())
    val noSms = customer.issueGiftCard(GiftPurchase(200, key()))
    check(noSms.smsStatus == "NOT_REQUESTED" && noSms.chargedAmount == 200L)
    check(buyerWallet.getBalance().balance == startingBalance - 1200)
}
