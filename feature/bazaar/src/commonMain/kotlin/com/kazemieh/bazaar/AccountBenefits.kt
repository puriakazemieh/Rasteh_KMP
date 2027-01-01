package com.kazemieh.bazaar

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import com.kazemieh.domain.marketplace.ShopProfile
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import com.kazemieh.common.AppResult
import com.kazemieh.common.services.CustomerDiscount
import com.kazemieh.domain.services.ServicesRepository
import com.kazemieh.designsystem.RastehPriceFormatter
import com.kazemieh.domain.cart.ApplyDiscountUseCase
import com.kazemieh.common.util.toFaDigits
import com.kazemieh.common.util.toFaPrice
import com.kazemieh.designsystem.Resources
import com.kazemieh.designsystem.StatusMessage
import com.kazemieh.domain.cart.Cart
import com.kazemieh.domain.cart.GetCartUseCase
import com.kazemieh.domain.loyalty.*
import com.kazemieh.domain.marketplace.MarketplaceRepository
import com.kazemieh.domain.marketplace.Shop
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

class AccountBenefitsViewModel(
    val loyalty: LoyaltyRepository,
    val cart: GetCartUseCase,
    val shops: MarketplaceRepository,
    val services: ServicesRepository,
    val applyDiscount: ApplyDiscountUseCase,
) : ViewModel()

// Requests and results live only as long as the account sheet that requested them.
@Composable
private fun <T> AccountResult(request: suspend () -> AppResult<T>, body: @Composable (T) -> Unit) {
    var retry by remember { mutableIntStateOf(0) }
    val result by produceState<AppResult<T>>(AppResult.Loading, retry) {
        value = AppResult.Loading
        value = request()
    }
    when (val response = result) {
        is AppResult.Loading -> CircularProgressIndicator()
        is AppResult.Error -> StatusMessage(stringResource(Resources.String.VendorError)) { retry++ }
        is AppResult.Success -> body(response.data)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccountModal(title: String, close: () -> Unit, body: @Composable ColumnScope.() -> Unit) {
    ModalBottomSheet(onDismissRequest = close, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            body()
        }
    }
}

@Composable
fun AccountBenefits(close: () -> Unit) {
    val vm = koinViewModel<AccountBenefitsViewModel>()
    AccountModal(stringResource(Resources.String.CustomerSavings), close) {
        var retry by remember { mutableIntStateOf(0) }
        key(retry) {
            val cart by remember { vm.cart() }.collectAsState(AppResult.Loading)
            when (val result = cart) {
                is AppResult.Success -> AppliedCode(result.data)
                is AppResult.Loading -> CircularProgressIndicator()
                is AppResult.Error -> StatusMessage(stringResource(Resources.String.VendorError)) { retry++ }
            }
        }
        HorizontalDivider()
        CustomerDiscountsPanel(vm.services, vm.applyDiscount) { retry++ }
        HorizontalDivider()
        Text(stringResource(Resources.String.CapLoyaltyTitle), style = MaterialTheme.typography.titleMedium)
        AccountResult({ vm.loyalty.listMyCards() }) { cards ->
            if (cards.isEmpty()) Text(stringResource(Resources.String.CapCommonEmpty))
            var selected by remember { mutableStateOf<Long?>(null) }
            cards.forEach { card ->
                OutlinedCard(onClick = { selected = card.id.takeUnless { selected == it } }, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(Resources.String.CapLoyaltyShopFormat, card.shopLocationId.toFaDigits()))
                        Text(stringResource(Resources.String.CapLoyaltyStampsBadge, card.stampsEarned.toFaDigits()))
                        if (selected == card.id) key(card.id) {
                            AccountResult({ vm.loyalty.listPrograms(card.shopLocationId) }) { programs ->
                                val program = programs.find { it.id == card.programId && it.shopLocationId == card.shopLocationId }
                                if (program == null) Text(stringResource(Resources.String.CapCommonEmpty))
                                else RewardProgress(card, program)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomerDiscountsPanel(repository: ServicesRepository, apply: ApplyDiscountUseCase, onApplied: () -> Unit) {
    val scope = rememberCoroutineScope()
    var reload by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf<Long?>(null) }
    var failed by remember { mutableStateOf<Long?>(null) }
    var updates by remember { mutableStateOf(emptyMap<Long, CustomerDiscount>()) }
    Text(stringResource(Resources.String.CustomerDiscountsTitle), style = MaterialTheme.typography.titleMedium)
    key(reload) {
        AccountResult({ repository.customerDiscounts() }) { discounts ->
            if (discounts.isEmpty()) Text(stringResource(Resources.String.CapCommonEmpty))
            discounts.forEach { original ->
                val discount = updates[original.id] ?: original
                CustomerDiscountCard(
                    discount = discount,
                    enabled = busy == null,
                    claim = {
                        busy = discount.id
                        failed = null
                        scope.launch {
                            try {
                                when (val response = repository.claimDiscount(discount.id)) {
                                    is AppResult.Success -> updates = updates + (discount.id to response.data)
                                    else -> failed = discount.id
                                }
                            } finally { busy = null }
                        }
                    },
                    apply = { code ->
                        busy = discount.id
                        failed = null
                        scope.launch {
                            try {
                                when (apply(code)) {
                                    is AppResult.Success -> onApplied()
                                    else -> failed = discount.id
                                }
                            } finally { busy = null }
                        }
                    },
                )
                if (busy == discount.id) LinearProgressIndicator(Modifier.fillMaxWidth())
                if (failed == discount.id) StatusMessage(stringResource(Resources.String.UnknownError)) {
                    failed = null
                    updates = emptyMap()
                    reload++
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CustomerDiscountCard(
    discount: CustomerDiscount,
    enabled: Boolean,
    claim: () -> Unit,
    apply: (String) -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val value = if (discount.type == "PERCENTAGE") {
                discount.value.toString().removeSuffix(".0").toFaDigits() + "٪"
            } else RastehPriceFormatter.checkoutIrr(discount.value.toLong())
            Text(value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
            Text(stringResource(when (discount.status) {
                "AVAILABLE" -> Resources.String.CustomerDiscountAvailable
                "CLAIMED" -> Resources.String.CustomerDiscountClaimed
                "EXPIRED" -> Resources.String.CustomerDiscountExpired
                "UPCOMING" -> Resources.String.CustomerDiscountUpcoming
                else -> Resources.String.CustomerDiscountUnavailable
            }))
            discount.startsAt?.let { Text(stringResource(Resources.String.CustomerDiscountFrom, numericRun(it.take(10)))) }
            Text(discount.endsAt?.let { stringResource(Resources.String.CustomerDiscountUntil, numericRun(it.take(10))) }
                ?: stringResource(Resources.String.CustomerDiscountNoExpiry))
            discount.minOrderRial?.let { Text(stringResource(Resources.String.CustomerDiscountMin,
                RastehPriceFormatter.checkoutIrr(it.toLong()))) }
            discount.maxDiscountRial?.let { Text(stringResource(Resources.String.CustomerDiscountCap,
                RastehPriceFormatter.checkoutIrr(it.toLong()))) }
            if (discount.status == "AVAILABLE") {
                Button(onClick = claim, enabled = enabled) { Text(stringResource(Resources.String.CustomerDiscountClaim)) }
            }
            discount.code?.let { code ->
                Text("\u2066$code\u2069", style = MaterialTheme.typography.titleMedium)
                if (discount.status == "CLAIMED") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { clipboard.setText(AnnotatedString(code)) }) {
                            Text(stringResource(Resources.String.Copy))
                        }
                        Button(onClick = { apply(code) }, enabled = enabled) {
                            Text(stringResource(Resources.String.CustomerDiscountApply))
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun RewardProgress(card: UserStampCard, program: ShopStampProgram) {
    Text(program.titleFa, style = MaterialTheme.typography.titleMedium)
    if (program.requiredStamps > 0) {
        LinearProgressIndicator(progress = { (card.stampsEarned.toFloat() / program.requiredStamps).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth())
        Text(stringResource(Resources.String.CapLoyaltyRequiredFormat, program.requiredStamps.toFaDigits()))
    }
    Text(program.rewardDescriptionFa)
}

@Composable
internal fun AppliedCode(cart: Cart) {
    val code = cart.appliedDiscountCode
    if (code.isNullOrBlank()) {
        Text(stringResource(Resources.String.NoAppliedSavings))
        return
    }
    val clipboard = LocalClipboardManager.current
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(Resources.String.DiscountCodeApplied))
            Text(code, style = MaterialTheme.typography.headlineSmall)
            Text(stringResource(Resources.String.DiscountAmount) + " " + stringResource(Resources.String.PriceFormat, cart.discountAmount.toLong().toFaPrice()))
            OutlinedButton(onClick = { clipboard.setText(AnnotatedString(code)) }) { Text(stringResource(Resources.String.Copy)) }
        }
    }
}

typealias UnsentShop = ShopProfile

@Composable
fun EditShopSheet(drafts: MutableMap<Long, UnsentShop>, close: () -> Unit) {
    val vm = koinViewModel<AccountBenefitsViewModel>()
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var reload by remember { mutableIntStateOf(0) }
    var selected by remember { mutableStateOf<Long?>(null) }
    var error by remember { mutableStateOf<Int?>(null) }
    var saved by remember { mutableStateOf(false) }
    AccountModal(stringResource(Resources.String.MoreEditShop), { if (!busy) close() }) {
        key(reload) {
            AccountResult({ vm.shops.getMyShops() }) { shops ->
                val current = shops.firstOrNull { it.id == selected } ?: shops.firstOrNull()
                if (current == null) Text(stringResource(Resources.String.CapCommonEmpty))
                if (shops.size > 1) shops.forEach { shop ->
                    FilterChip(selected = shop == current, enabled = !busy, onClick = {
                        selected = shop.id
                        error = null
                        saved = false
                    }, label = { Text(shop.name) })
                }
                if (current != null) key(current.id) {
                    var original by remember { mutableStateOf(ShopProfile(current)) }
                    val draft = drafts[current.id] ?: original
                    val approved = current.status.equals("APPROVED", ignoreCase = true)
                    ShopDraftFields(draft, enabled = !busy) {
                        drafts[current.id] = it
                        saved = false
                    }
                    if (!approved) Text(stringResource(Resources.String.ShopDraftNotice))
                    if (error != null) {
                        val message = if (error == 409) Resources.String.ShopProfileConflict else Resources.String.VendorError
                        Text(stringResource(message), color = MaterialTheme.colorScheme.error)
                        if (error == 409) TextButton(onClick = { reload++; error = null }) {
                            Text(stringResource(Resources.String.VwRetry))
                        }
                    }
                    if (saved) Text(stringResource(Resources.String.ShopProfileSaved))
                    if (draft != original) TextButton(enabled = !busy, onClick = {
                        drafts.remove(current.id)
                        error = null
                    }) { Text(stringResource(Resources.String.RestoreShop)) }
                    Button(onClick = {
                        busy = true
                        error = null
                        scope.launch {
                            try {
                                when (val result = vm.shops.updateShopProfile(current.id, original, draft)) {
                                    is AppResult.Success -> {
                                        original = ShopProfile(result.data)
                                        drafts.remove(current.id)
                                        saved = true
                                    }
                                    is AppResult.Error -> error = result.code ?: 0
                                    else -> error = 0
                                }
                            } finally {
                                busy = false
                            }
                        }
                    }, enabled = approved && draft != original && draft.valid && !busy,
                        modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(if (busy) Resources.String.Loading else Resources.String.ShopProfileSave))
                    }
                }
            }
        }
    }
}

@Composable
internal fun ShopDraftFields(draft: UnsentShop, enabled: Boolean = true, change: (UnsentShop) -> Unit) {
    OutlinedTextField(draft.name, { change(draft.copy(name = it)) }, Modifier.fillMaxWidth(), enabled = enabled,
        isError = draft.name.isBlank(), singleLine = true, label = { Text(stringResource(Resources.String.ObShopName)) })
    OutlinedTextField(draft.category, { change(draft.copy(category = it)) }, Modifier.fillMaxWidth(), enabled = enabled,
        label = { Text(stringResource(Resources.String.ApCategory)) })
    OutlinedTextField(draft.address, { change(draft.copy(address = it)) }, Modifier.fillMaxWidth(), enabled = enabled,
        label = { Text(stringResource(Resources.String.StoreApplicationAddress)) })
    OutlinedTextField(draft.hours, { change(draft.copy(hours = it)) }, Modifier.fillMaxWidth(), enabled = enabled,
        label = { Text(stringResource(Resources.String.LegacyWorkingHours)) })
    OutlinedTextField(draft.phone, { change(draft.copy(phone = it)) }, Modifier.fillMaxWidth(), enabled = enabled,
        singleLine = true, label = { Text(stringResource(Resources.String.ObPhone)) })
}
