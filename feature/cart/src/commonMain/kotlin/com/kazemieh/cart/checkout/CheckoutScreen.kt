package com.kazemieh.cart.checkout

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.kazemieh.designsystem.AppTheme
import com.kazemieh.designsystem.FontSize
import com.kazemieh.designsystem.Radius
import com.kazemieh.designsystem.Resources
import com.kazemieh.designsystem.component.AddressBottomSheet
import com.kazemieh.designsystem.component.PrimaryButton
import com.kazemieh.designsystem.messagebar.ContentWithMessageBar
import com.kazemieh.designsystem.messagebar.rememberMessageBarState
import com.kazemieh.domain.address.Address
import kotlinx.coroutines.flow.collectLatest
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlin.math.min

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckoutScreen(
    totalAmount: Double,
    navigateBack: () -> Unit,
    navigateToPaymentCompleted: (Boolean?, String?) -> Unit,
    navigateToReceipt: (String) -> Unit = {},
) {
    val viewModel = koinViewModel<CheckoutViewModel>()
    val state by viewModel.state.collectAsState()
    CheckoutContent(totalAmount, navigateBack, navigateToPaymentCompleted, state, viewModel.effect, viewModel::handleIntent, navigateToReceipt)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckoutContent(
    totalAmount: Double,
    navigateBack: () -> Unit,
    navigateToPaymentCompleted: (Boolean?, String?) -> Unit,
    state: CheckoutState,
    effects: kotlinx.coroutines.flow.Flow<CheckoutEffect>,
    onIntent: (CheckoutIntent) -> Unit,
    navigateToReceipt: (String) -> Unit = {},
) {
    val messageBarState = rememberMessageBarState()
    val colors = AppTheme.colors
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val uriHandler = LocalUriHandler.current

    var showAddressBottomSheet by remember { mutableStateOf(false) }
    val addressAddedSuccessMessage = stringResource(Resources.String.AddressAddedSuccessfully)

    LaunchedEffect(Unit) {
        effects.collectLatest { effect ->
            when (effect) {
                is CheckoutEffect.AddressAdded -> {
                    showAddressBottomSheet = false
                    messageBarState.addSuccess(addressAddedSuccessMessage)
                }
                is CheckoutEffect.NavigateToPaymentCompleted -> navigateToPaymentCompleted(effect.success, effect.error)
                is CheckoutEffect.VerifyReceipt -> navigateToReceipt(effect.id)
                is CheckoutEffect.OpenZarinpal -> {
                    if (runCatching { uriHandler.openUri(effect.url) }.isFailure) {
                        messageBarState.addError(Resources.String.PendingPaymentCheck)
                    }
                }
                is CheckoutEffect.ShowError -> messageBarState.addError(effect.message)
            }
        }
    }

    val quote = (state.quote as? com.kazemieh.common.AppResult.Success)?.data
    val formatter = com.kazemieh.designsystem.RastehPriceFormatter::checkoutIrr
    val editable = state.placedOrderId == null && !state.isLoading

    Scaffold(containerColor = colors.background) { padding ->
        ContentWithMessageBar(
            contentBackgroundColor = colors.background,
            modifier = Modifier.padding(top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding()),
            messageBarState = messageBarState,
            errorMaxLines = 2,
            errorContainerColor = colors.error,
            errorContentColor = colors.onError,
            successContainerColor = colors.primary,
            successContentColor = colors.onPrimary
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp)
                        .padding(top = 16.dp, bottom = 24.dp)
                ) {
                    // ---- هدر ----
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(Radius.button))
                                .background(colors.surface)
                                .border(1.dp, colors.line, RoundedCornerShape(Radius.button))
                                .clickable { navigateBack() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                modifier = Modifier.size(20.dp).graphicsLayer { rotationY = if (isRtl) 180f else 0f },
                                painter = painterResource(Resources.Icon.BackArrow),
                                contentDescription = stringResource(Resources.String.BackArrowDesc),
                                tint = colors.onSurface
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = stringResource(Resources.String.Checkout),
                            fontSize = FontSize.EXTRA_MEDIUM,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.onBackground
                        )
                    }

                    Spacer(Modifier.height(24.dp))

                    // ---- آدرس تحویل ----
                    SectionTitle(stringResource(Resources.String.CoDeliveryAddress))
                    Spacer(Modifier.height(11.dp))
                    if (state.addresses.isNotEmpty()) {
                        state.addresses.forEach { address ->
                            AddressItem(
                                address = address,
                                isSelected = state.selectedAddressId == address.id,
                                onClick = { onIntent(CheckoutIntent.SelectAddress(address.id)) }
                            )
                            Spacer(Modifier.height(10.dp))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { showAddressBottomSheet = true }.padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Add, null, tint = colors.primary, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(Resources.String.AddNewAddress),
                                color = colors.primary,
                                fontSize = FontSize.REGULAR,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    } else if (!state.isLoading) {
                        PrimaryButton(
                            text = stringResource(Resources.String.AddYourFirstAddress),
                            icon = Resources.Icon.Plus,
                            onClick = { showAddressBottomSheet = true }
                        )
                    }

                    Spacer(Modifier.height(22.dp))

                    // ---- پرداخت از کیف پول ----
                    SectionTitle(stringResource(Resources.String.UseWalletBalance))
                    Spacer(Modifier.height(11.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(Radius.md))
                            .background(colors.surface)
                            .border(1.dp, colors.line, RoundedCornerShape(Radius.md))
                            .padding(15.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(Resources.String.UseWalletBalance),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = FontSize.REGULAR,
                                    color = colors.onSurface
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = stringResource(Resources.String.WalletBalance) + ": " + stringResource(Resources.String.PriceFormat, state.walletBalance),
                                    fontSize = FontSize.SMALL,
                                    color = colors.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = state.useWallet,
                                onCheckedChange = { onIntent(CheckoutIntent.ToggleUseWallet(it)) }
                            )
                        }
                        if (state.useWallet && quote != null) {
                            Spacer(Modifier.height(14.dp))
                            Box(Modifier.fillMaxWidth().height(1.dp).background(colors.line))
                            Spacer(Modifier.height(12.dp))
                            SummaryRow(stringResource(Resources.String.CoFromWallet), formatter(quote.wallet), colors.ok)
                            Spacer(Modifier.height(7.dp))
                            SummaryRow(stringResource(Resources.String.CoRemainingGateway), formatter(quote.payable), colors.onSurface)
                        }
                    }

                    Spacer(Modifier.height(22.dp))

                    SectionTitle(stringResource(Resources.String.CheckoutDeliveryMethod))
                    PaymentOption(stringResource(Resources.String.CheckoutStandard), state.delivery == "STANDARD") {
                        if (editable) onIntent(CheckoutIntent.SelectDelivery("STANDARD"))
                    }
                    PaymentOption(stringResource(Resources.String.CheckoutCourier), state.delivery == "COURIER") {
                        if (editable) onIntent(CheckoutIntent.SelectDelivery("COURIER"))
                    }
                    val pickup = quote?.pickupDestination
                    if (pickup != null || state.delivery == "PICKUP") {
                        PaymentOption(stringResource(Resources.String.CheckoutPickup), state.delivery == "PICKUP") {
                            if (editable) onIntent(CheckoutIntent.SelectDelivery("PICKUP"))
                        }
                        if (state.delivery == "PICKUP" && pickup != null) Text(pickup)
                    }
                    Spacer(Modifier.height(14.dp))
                    // ---- شیوه پرداخت ----
                    SectionTitle(stringResource(Resources.String.CoPaymentMethod))
                    Spacer(Modifier.height(11.dp))
                    PaymentOption(
                        label = stringResource(Resources.String.PayWithZarinpal),
                        selected = state.paymentMode == "GATEWAY",
                        onClick = { if (editable) onIntent(CheckoutIntent.SelectPayment("GATEWAY")) }
                    )
                    Spacer(Modifier.height(10.dp))
                    PaymentOption(
                        label = stringResource(Resources.String.PayOnDelivery),
                        selected = state.paymentMode == "COD",
                        onClick = { if (editable) onIntent(CheckoutIntent.SelectPayment("COD")) }
                    )

                    Spacer(Modifier.height(22.dp))

                    Text(stringResource(Resources.String.ExchangeCreditRoute), color = colors.onSurfaceVariant,
                        fontSize = FontSize.SMALL, modifier = Modifier.padding(bottom = 16.dp))

                    // ---- خلاصه ----
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(Radius.md))
                            .background(colors.surface)
                            .border(1.dp, colors.line, RoundedCornerShape(Radius.md))
                            .padding(18.dp)
                    ) {
                        when {
                            quote != null -> {
                                SummaryRow(stringResource(Resources.String.SubtotalLabel), formatter(quote.subtotal), colors.onSurface)
                                SummaryRow(stringResource(Resources.String.ShippingLabel), formatter(quote.shipping), colors.onSurface)
                                if (quote.discount > 0) SummaryRow(stringResource(Resources.String.DiscountAmount), formatter(quote.discount), colors.ok)
                                SummaryRow(stringResource(Resources.String.CoPayable), formatter(quote.payable), colors.primary)
                                if (!quote.available) Text(stringResource(Resources.String.OutOfStock), color = colors.sale)
                                if (quote.paymentMode == "GATEWAY" && quote.payable > 0 && !quote.gatewayEnabled) {
                                    Text(stringResource(Resources.String.CheckoutGatewayUnavailable), color = colors.sale)
                                }
                            }
                            state.quote is com.kazemieh.common.AppResult.Error -> {
                                Text(stringResource(Resources.String.CheckoutQuoteError), color = colors.sale)
                                androidx.compose.material3.TextButton(onClick = { onIntent(CheckoutIntent.RefreshQuote) }) {
                                    Text(stringResource(Resources.String.CapCommonRetry))
                                }
                            }
                            state.quote == com.kazemieh.common.AppResult.Loading -> CircularProgressIndicator()
                            else -> Text(stringResource(Resources.String.CheckoutQuote))
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    PrimaryButton(
                        text = stringResource(if (state.placedOrderId != null) Resources.String.CheckoutResume
                            else if (state.paymentMode == "COD") Resources.String.PayOnDelivery else Resources.String.CoPayAndSubmit),
                        enabled = !state.isLoading && (state.placedOrderId != null ||
                            state.isFormValid && quote?.available == true &&
                                (quote.paymentMode == "COD" || quote.payable == 0L || quote.gatewayEnabled)),
                        onClick = { onIntent(CheckoutIntent.PayWithZarinpal) }
                    )
                    if (state.placedOrderId != null) androidx.compose.material3.TextButton(
                        onClick = { onIntent(CheckoutIntent.CheckPlacedOrder) },
                    ) { Text(stringResource(Resources.String.CheckoutReceiptAction)) }
                }

                if (state.isLoading) {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
            }
        }
    }

    if (showAddressBottomSheet) {
        AddressBottomSheet(
            onDismiss = { showAddressBottomSheet = false },
            onConfirm = { receiverName, receiverPhone, province, city, addressLine1, addressLine2, postalCode ->
                onIntent(
                    CheckoutIntent.AddNewAddress(
                        receiverName = receiverName,
                        receiverPhone = receiverPhone,
                        province = province,
                        city = city,
                        addressLine1 = addressLine1,
                        addressLine2 = addressLine2,
                        postalCode = postalCode
                    )
                )
            }
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        fontSize = FontSize.REGULAR,
        fontWeight = FontWeight.Bold,
        color = AppTheme.colors.onBackground
    )
}

@Composable
private fun SummaryRow(label: String, value: String, valueColor: Color) {
    val colors = AppTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = FontSize.SMALL, color = colors.onSurfaceVariant)
        Text(value, fontSize = FontSize.SMALL, fontWeight = FontWeight.Bold, color = valueColor)
    }
}

@Composable
private fun PaymentOption(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = AppTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.button))
            .background(if (selected) colors.accentSoft else colors.surface)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) colors.primary else colors.line,
                shape = RoundedCornerShape(Radius.button)
            )
            .selectable(selected, role = Role.RadioButton, onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(Modifier.width(6.dp))
        Text(label, fontSize = FontSize.REGULAR, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
    }
}

@Composable
fun AddressItem(
    address: Address,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val colors = AppTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.md))
            .background(if (isSelected) colors.accentSoft else colors.surface)
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) colors.primary else colors.line,
                shape = RoundedCornerShape(Radius.md)
            )
            .selectable(isSelected, role = Role.RadioButton, onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = isSelected, onClick = null)
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(
                text = address.receiverName,
                fontWeight = FontWeight.Bold,
                fontSize = FontSize.REGULAR,
                color = colors.onSurface
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = stringResource(Resources.String.CityProvinceFormat, address.province, address.city),
                fontSize = FontSize.SMALL,
                color = colors.onSurfaceVariant
            )
            Text(
                text = address.addressLine1,
                fontSize = FontSize.SMALL,
                color = colors.onSurfaceVariant
            )
        }
    }
}
