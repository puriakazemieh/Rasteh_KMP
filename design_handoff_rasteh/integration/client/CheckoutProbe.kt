package local.exchange

import com.kazemieh.common.AppResult
import com.kazemieh.common.checkout.*
import com.kazemieh.common.exchange.*
import com.kazemieh.data.exchange.ExchangeRepositoryImpl
import com.kazemieh.network.exchange.ExchangeApi
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.util.UUID

internal var checkoutStep = ""
    private set

private fun <T> AppResult<T>.ok(): T {
    check(this is AppResult.Success) { "Unexpected response " + (this as? AppResult.Error)?.code }
    return data
}

suspend fun callback(buyClient: HttpClient, url: String, signal: String = "OK"): String {
    val callback = buyClient.get("/api/payment/callback?Authority=${url.substringAfterLast('/')}&Status=$signal")
    check(callback.status.value in 300..399)
    return requireNotNull(callback.headers["Location"])
}

suspend fun checkCartCheckout(buyClient: HttpClient, sellerClient: HttpClient, variantId: Long, address: Long) {
    val checkout = com.kazemieh.network.order.CheckoutApi(buyClient)
    val foreignCheckout = com.kazemieh.network.order.CheckoutApi(sellerClient)
    val base = CheckoutRequest(listOf(CartLine(variantId, 2)), address, true, "COURIER", "GATEWAY")
    checkoutStep = "cart quote"
    val cartQuote = checkout.quote(base)
    check(cartQuote.subtotal == 840000L && cartQuote.shipping == 60000L && cartQuote.total == 890000L && cartQuote.discount == 10000L)
    check(cartQuote.lines.single().available == 3 && cartQuote.available)
    check(cartQuote.wallet > 0 && cartQuote.payable == cartQuote.total - cartQuote.wallet)
    check(cartQuote.wallet % 10L == 0L)
    check(runCatching { foreignCheckout.quote(base) }.isFailure)
    val orderRequest = base.copy(checkoutKey = UUID.randomUUID().toString(), expected = cartQuote)
    check(runCatching { checkout.place(orderRequest.copy(expected = cartQuote.copy(total = 1))) }.isFailure)
    checkoutStep = "place quote"
    val cartOrder = checkout.place(orderRequest)
    check(checkout.place(orderRequest).id == cartOrder.id)
    check(!checkout.quote(base).available)
    checkoutStep = "cart receipt before gateway"
    val orderReceipt = "order-${cartOrder.id}"
    check(checkout.receipt(orderReceipt).status == "PENDING")
    check(runCatching { foreignCheckout.receipt(orderReceipt) }.isFailure)
    val paymentRequest = com.kazemieh.network.payment.dto.request.PaymentRequest(cartOrder.id, "first")
    suspend fun gatewayFor(request: com.kazemieh.network.payment.dto.request.PaymentRequest): String {
        val response = buyClient.post("/api/payment/request") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }
        check(response.status.value == 200)
        return response.body<JsonObject>().getValue("paymentUrl").jsonPrimitive.content
    }
    checkoutStep = "cart gateway"
    val cartUrl = gatewayFor(paymentRequest)
    check(gatewayFor(paymentRequest.copy(idempotencyKey = "different")) == cartUrl)
    check(callback(buyClient, cartUrl, "NOK").contains("status=failed"))
    check(checkout.receipt(orderReceipt).status == "PENDING")
    repeat(2) { check(callback(buyClient, cartUrl).contains("orderId=$orderReceipt")) }
    check(checkout.receipt(orderReceipt).let { it.status == "PAID" && it.amount == cartQuote.payable && it.wallet == cartQuote.wallet && it.reference == "sandbox-receipt" &&
        it.total == 890000L && it.shipping == 60000L && it.lines.single().quantity == 2 })
    checkoutStep = "place COD"
    val pickupRequest = base.copy(items = listOf(CartLine(variantId, 1)), paymentMode = "COD", delivery = "STANDARD")
    val cod = checkout.place(pickupRequest.copy(checkoutKey = UUID.randomUUID().toString(), expected = checkout.quote(pickupRequest)))
    check(checkout.receipt("order-${cod.id}").status == "COD_PLACED")
    checkoutStep = "wallet top up amount"
    val topUp = buyClient.post("/api/wallet/top-up") {
        contentType(ContentType.Application.Json)
        headers.append("Idempotency-Key", UUID.randomUUID().toString())
        setBody(com.kazemieh.network.wallet.dto.request.TopUpRequest(1234.0))
    }
    check(topUp.status.value == 200)
    check(callback(buyClient, topUp.body<String>()).contains("status=success"))

}

suspend fun checkCreditCheckout(buyClient: HttpClient, product: Long, address: Long) {
    val checkout = com.kazemieh.network.order.CheckoutApi(buyClient)
    val exchange = ExchangeRepositoryImpl(ExchangeApi(buyClient))
    checkoutStep = "credit quote"
    val bankQuote = ExchangeApi(buyClient).quote(product, 2, "COURIER", address)
    check(bankQuote.quantity == 2 && bankQuote.shipping == 6000L && bankQuote.total == 206006L)
    val bankRequest = Purchase(UUID.randomUUID().toString(), product, bankQuote.total, bankQuote.dues, 2, "COURIER", address, "GATEWAY")
    checkoutStep = "credit bank purchase"
    val bank = exchange.purchase(bankRequest).ok()
    check(bank.status == "PENDING" && !bank.dues.first().paid)
    val bankUrl = requireNotNull(bank.paymentUrl)
    check(exchange.purchase(bankRequest).ok().paymentUrl == bankUrl)
    check(checkout.receipt(requireNotNull(bank.receiptId)).status == "PENDING")
    callback(buyClient, bankUrl)
    check(checkout.receipt(bank.receiptId!!).let { it.status == "PAID" && it.amount == bankQuote.dues.first().amount * 10 })
    check(exchange.plans().ok().first { it.orderId == bank.orderId }.let { it.status == "CONFIRMED" && it.dues.first().paid })
    checkoutStep = "credit full bank purchase"
    val fullQuote = ExchangeApi(buyClient).quote(product, 1, "PICKUP", null)
    val fullDue = requireNotNull(fullQuote.fullPayment)
    check(fullQuote.quantity == 1 && fullDue.amount == fullQuote.total)
    val full = exchange.purchase(Purchase(UUID.randomUUID().toString(), product, fullQuote.total, listOf(fullDue),
        1, "PICKUP", null, "GATEWAY_FULL")).ok()
    check(full.status == "PENDING" && !full.dues.single().paid)
    callback(buyClient, requireNotNull(full.paymentUrl))
    check(checkout.receipt(requireNotNull(full.receiptId)).let { it.status == "PAID" && it.amount == fullQuote.total * 10 })
    check(exchange.plans().ok().first { it.orderId == full.orderId }.let {
        it.status == "CONFIRMED" && it.dues.single().paid && it.available == fullQuote.available
    })
}

suspend fun checkWholesaleCheckout(buyClient: HttpClient, sellerClient: HttpClient, city: Long, shopLocation: String) {
    val checkout = com.kazemieh.network.order.CheckoutApi(buyClient)
    val foreignCheckout = com.kazemieh.network.order.CheckoutApi(sellerClient)
    val rfqs = com.kazemieh.network.rfq.RfqApiImpl(buyClient)
    val proposals = com.kazemieh.network.rfq.RfqApiImpl(sellerClient)
    checkoutStep = "create RFQ"
    val rfq = rfqs.createRfq(com.kazemieh.network.rfq.CreateRfqDto(city, null, "Wholesale fixture", null, 12, UUID.randomUUID().toString()))
    val wholesaleOffer = proposals.submitQuote(rfq.id,
        com.kazemieh.network.rfq.SubmitQuoteDto(shopLocation, 0, null, 24, 30000, 10000))
    checkoutStep = "wholesale quote"
    val invoice = checkout.wholesaleQuote(rfq.id, wholesaleOffer.id)
    check(invoice.quantity == 12 && invoice.subtotal == 120000L && invoice.shipping == 30000L && invoice.total == 150000L)
    check(runCatching { foreignCheckout.wholesaleQuote(rfq.id, wholesaleOffer.id) }.isFailure)
    val wholesalePay = ConfirmWholesaleQuote(invoice, "Company fixture ID 100")
    check(runCatching { checkout.wholesalePay(rfq.id, wholesaleOffer.id, wholesalePay.copy(expected = invoice.copy(shipping = 0))) }.isFailure)
    checkoutStep = "wholesale payment"
    val wholesale = checkout.wholesalePay(rfq.id, wholesaleOffer.id, wholesalePay)
    check(checkout.wholesalePay(rfq.id, wholesaleOffer.id, wholesalePay) == wholesale)
    val savedInvoice = checkout.wholesaleQuote(rfq.id, wholesaleOffer.id)
    check(checkout.wholesalePay(rfq.id, wholesaleOffer.id, ConfirmWholesaleQuote(savedInvoice)) == wholesale)
    check(checkout.receipt(wholesale.receiptId).status == "PENDING")
    repeat(2) { callback(buyClient, requireNotNull(wholesale.url)) }
    check(checkout.receipt(wholesale.receiptId).let { it.status == "PAID" && it.amount == 150000L && it.target == rfq.id })
    check(checkout.wholesalePay(rfq.id, wholesaleOffer.id, ConfirmWholesaleQuote(savedInvoice)).let {
        it.url == null && it.receiptId == wholesale.receiptId
    })
}
