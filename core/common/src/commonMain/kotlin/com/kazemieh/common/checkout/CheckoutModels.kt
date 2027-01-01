package com.kazemieh.common.checkout

import kotlinx.serialization.Serializable

@Serializable
data class CartLine(val variantId: Long, val qty: Int)

@Serializable
data class CheckoutLine(val variantId: Long, val quantity: Int, val unitPrice: Long, val available: Int)

@Serializable
data class CheckoutQuote(
    val lines: List<CheckoutLine>,
    val addressId: Long,
    val delivery: String,
    val paymentMode: String,
    val subtotal: Long,
    val shipping: Long,
    val total: Long,
    val wallet: Long,
    val payable: Long,
    val gatewayEnabled: Boolean,
    val discount: Long = 0,
    val pickupDestination: String? = null,
) {
    val available: Boolean get() = lines.isNotEmpty() && lines.all { it.available >= it.quantity }
}

@Serializable
data class CheckoutRequest(
    val items: List<CartLine>,
    val addressId: Long,
    val useWallet: Boolean,
    val delivery: String,
    val paymentMode: String,
    val checkoutKey: String? = null,
    val expected: CheckoutQuote? = null,
)

@Serializable
data class CheckoutOrder(val id: Long, val status: String, val gatewayPaidAmount: Double)

@Serializable
data class ReceiptLine(val title: String, val quantity: Int, val unitPrice: Long)

@Serializable
data class CheckoutReceipt(
    val status: String,
    val amount: Long?,
    val reference: String?,
    val orderId: Long? = null,
    val lines: List<ReceiptLine> = emptyList(),
    val total: Long? = null,
    val shipping: Long? = null,
    val wallet: Long? = null,
    val canResume: Boolean = false,
    val kind: String = "CART",
    val target: String? = null,
)

@Serializable
data class CheckoutPaymentLink(val url: String?, val receiptId: String)

@Serializable
data class WholesaleCheckoutQuote(
    val quantity: Int, val subtotal: Long, val shipping: Long, val total: Long, val validUntil: String,
)

@Serializable
data class ConfirmWholesaleQuote(val expected: WholesaleCheckoutQuote, val invoiceDetails: String? = null)
