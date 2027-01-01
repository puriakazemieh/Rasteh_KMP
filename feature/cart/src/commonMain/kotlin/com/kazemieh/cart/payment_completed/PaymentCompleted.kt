package com.kazemieh.cart.payment_completed

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import com.kazemieh.common.util.toFaDigits
import com.kazemieh.common.AppResult
import com.kazemieh.common.checkout.CheckoutReceipt
import com.kazemieh.designsystem.RastehPriceFormatter
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.kazemieh.designsystem.StatusMessage
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kazemieh.designsystem.Resources
import com.kazemieh.designsystem.component.InfoCard
import com.kazemieh.designsystem.component.PrimaryButton
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun PaymentCompleted(
    success: Boolean,
    error: String?,
    navigateToOrders: () -> Unit,
    navigateBack: () -> Unit,
    receiptId: String? = null,
    navigateToOrder: (Long) -> Unit = {},
    navigateToWholesale: (String) -> Unit = {},
    showInstallments: () -> Unit = {},
) {
    val viewModel = koinViewModel<PaymentViewModel>()
    val requestPayment = org.koin.compose.koinInject<com.kazemieh.domain.payment.RequestPaymentUseCase>()
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val uri = androidx.compose.ui.platform.LocalUriHandler.current
    var opening by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    val result by viewModel.receipt.collectAsState()
    val receipt = result?.takeIf { it.first == receiptId }?.second
    LaunchedEffect(receiptId) { receiptId?.let(viewModel::loadReceipt) }
    val verified = (receipt as? AppResult.Success)?.data
    val verifiedCartOrder = verified?.orderId?.takeIf { receiptId?.startsWith("order-") == true }
    PaymentCompletedContent(
        verified?.status == "PAID", error, navigateToOrders, navigateBack, viewModel.effect, viewModel::handleIntent,
        outcome = verified?.status, amount = verified?.amount, reference = verified?.reference,
        pending = receiptId != null && (receipt == null || receipt == AppResult.Loading),
        retry = receiptId?.let { id -> { viewModel.loadReceipt(id) } },
        openOrder = when (verified?.kind) {
            "WHOLESALE" -> verified.target?.let { id -> { navigateToWholesale(id) } }
            "CREDIT_FIRST" -> showInstallments
            else -> verifiedCartOrder?.let { id -> { navigateToOrder(id) } }
        },
        details = verified,
        resume = verifiedCartOrder?.takeIf { verified?.canResume == true && !opening }?.let { id ->
            {
                opening = true
                scope.launch {
                    try {
                        when (val result = requestPayment(id, "quoted-order-$id")) {
                            is AppResult.Success -> {
                                if (runCatching { uri.openUri(result.data) }.isFailure) receiptId?.let(viewModel::loadReceipt)
                            }
                            else -> receiptId?.let(viewModel::loadReceipt)
                        }
                    } finally {
                        opening = false
                    }
                }
            }
        },
    )
}

@Composable
fun PaymentCompletedContent(
    success: Boolean,
    error: String?,
    navigateToOrders: () -> Unit,
    navigateBack: () -> Unit,
    effects: kotlinx.coroutines.flow.Flow<PaymentEffect>,
    onIntent: (PaymentIntent) -> Unit,
    outcome: String? = null,
    amount: Long? = null,
    reference: String? = null,
    pending: Boolean = false,
    retry: (() -> Unit)? = null,
    openOrder: (() -> Unit)? = null,
    details: CheckoutReceipt? = null,
    resume: (() -> Unit)? = null,
) {
    LaunchedEffect(Unit) {
        effects.collect { effect ->
            when (effect) {
                is PaymentEffect.NavigateBack -> navigateBack()
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding()
            .padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.weight(1f).verticalScroll(rememberScrollState()), contentAlignment = Alignment.Center) {
            Column {
                if (success) {
                    InfoCard(
                        title = stringResource(Resources.String.CheckoutPaid),
                        subtitle = listOfNotNull(amount?.let(RastehPriceFormatter::checkoutIrr),
                            reference?.let { stringResource(Resources.String.CheckoutRef, it) }).joinToString(" · "),
                        image = Resources.Image.Checkmark,
                    )
                } else if (pending) {
                    androidx.compose.material3.CircularProgressIndicator()
                } else {
                    val message = when (outcome) {
                        "COD_PLACED" -> Resources.String.CheckoutOrderPlaced
                        "FREE_ORDER" -> Resources.String.CheckoutFreeOrder
                        "FAILED", "CANCELLED" -> Resources.String.CheckoutPaymentFailed
                        else -> Resources.String.PendingPaymentCheck
                    }
                    StatusMessage(error ?: stringResource(message))
                }
                if (details?.status in setOf("PAID", "COD_PLACED", "FREE_ORDER")) {
                    details?.lines?.forEach { line ->
                        Text(line.title + " · " + line.quantity.toString().toFaDigits() + " × " +
                            RastehPriceFormatter.checkoutIrr(line.unitPrice), Modifier.padding(vertical = 6.dp))
                    }
                    details?.shipping?.let { Text(stringResource(Resources.String.ShippingLabel) + " " + RastehPriceFormatter.checkoutIrr(it)) }
                    details?.total?.let { Text(stringResource(Resources.String.TotalPayable) + " " + RastehPriceFormatter.checkoutIrr(it)) }
                }
            }
        }
        if (retry != null && !success && outcome !in setOf("COD_PLACED", "FREE_ORDER")) {
            TextButton(onClick = retry, enabled = !pending) { Text(stringResource(Resources.String.CheckoutReceiptAction)) }
        }
        if (resume != null) TextButton(onClick = resume) { Text(stringResource(Resources.String.CheckoutResume)) }
        val nextLabel = when (details?.kind?.takeIf { openOrder != null }) {
            "CART" -> Resources.String.TrackOrder
            "WHOLESALE" -> Resources.String.RfqDetails
            "CREDIT_FIRST" -> Resources.String.ExchangePlans
            else -> Resources.String.MoreMyOrders
        }
        PrimaryButton(text = stringResource(nextLabel), onClick = openOrder ?: navigateToOrders)
        TextButton(onClick = { onIntent(PaymentIntent.OnBackClick) }) {
            Text(stringResource(Resources.String.GoBack))
        }
    }
}
