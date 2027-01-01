package com.kazemieh.bazaar

import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.Call
import androidx.compose.material3.AlertDialog
import com.kazemieh.designsystem.ActionButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import com.kazemieh.designsystem.StatusMessage
import com.kazemieh.bazaar.component.MarketImage
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import com.kazemieh.common.AppResult
import com.kazemieh.common.util.toFaDigits
import com.kazemieh.common.util.toFaPrice
import com.kazemieh.designsystem.FontSize
import com.kazemieh.designsystem.Resources
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import com.kazemieh.domain.marketplace.Product
import kotlinx.coroutines.flow.collectLatest
import org.koin.compose.viewmodel.koinViewModel

/**
 * صفحهٔ محصول (`listing` v3): گالری/عنوان/قیمت + کارتِ فروشنده + «دیدن در فروشگاه‌های دیگر»
 * + نوارِ اکشنِ چسبان (خرید/پیشنهاد/چت یا چت/تماس).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductDetailScreen(
    productId: Long,
    navigateBack: () -> Unit,
    navigateToShop: (Long) -> Unit,
    navigateToReviews: (Long) -> Unit,
    navigateToCompare: (Long) -> Unit,
    navigateToChat: (conversationId: Long, title: String) -> Unit,
    navigateToWholesale: (offerId: Long) -> Unit = {},
    navigateToTrustCard: (shopLocationId: Long) -> Unit = {},
    viewModel: ProductDetailViewModel = koinViewModel(),
) {
    LaunchedEffect(productId) { viewModel.load(productId) }
    val state by viewModel.state.collectAsState()
    val dial = com.kazemieh.bazaar.util.rememberPhoneDialer()
    val snackbar = remember { SnackbarHostState() }
    var showCredit by remember(productId) { mutableStateOf(false) }
    if (showCredit) ExchangeSheet(ExchangePage.Credit, productId) { showCredit = false }
    var order by remember(productId) { androidx.compose.runtime.mutableStateOf<Product?>(null) }
    order?.let { selected ->
        DirectOrderDialog(selected, onDismiss = { order = null }) {
            order = null
            viewModel.buy(selected)
        }
    }
    var showOffer by remember { mutableStateOf(false) }
    var showReport by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.effect.collectLatest { eff ->
            when (eff) { is ProductDetailEffect.OpenChat -> navigateToChat(eff.conversationId, eff.title) }
        }
    }
    LaunchedEffect(state.message) { state.message?.let { snackbar.showSnackbar(it); viewModel.consumeMessage() } }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = {
                    val product = (state.product as? AppResult.Success)?.data
                    Text(product?.categoryName?.takeIf { it.isNotBlank() } ?: stringResource(Resources.String.PdTitle),
                        style = MaterialTheme.typography.titleLarge)
                },
                navigationIcon = { IconButton(onClick = navigateBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(Resources.String.LegacyBack)) } },
            )
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (val p = state.product) {
                is AppResult.Loading -> Center { CircularProgressIndicator() }
                is AppResult.Error -> Center { StatusMessage(stringResource(Resources.String.PdLoadError)) { viewModel.load(productId) } }
                is AppResult.Success -> {
                    val product = p.data
                    Column(modifier = Modifier.fillMaxSize()) {
                        LazyColumn(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentPadding = PaddingValues(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            item {
                                ProductOverview(product, state.bookmarkId != null, state.bookmarkBusy,
                                    state.otherSellers, viewModel::toggleBookmark, navigateToShop, navigateToReviews, navigateToCompare)
                            }
                            if (product.catalogVariantId != null && product.availableForOrder) item {
                                OutlinedButton(onClick = { order = product }, enabled = !state.busy, modifier = Modifier.fillMaxWidth()) {
                                    Text(stringResource(Resources.String.QuickOrderSubmit))
                                }
                            }
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    OutlinedButton(
                                        onClick = { navigateToWholesale(product.id) },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(15.dp),
                                    ) {
                                        Text(stringResource(Resources.String.CapHub13RTitle), fontSize = FontSize.SMALL, maxLines = 1)
                                    }
                                    product.shopId?.let { shopId ->
                                        OutlinedButton(
                                            onClick = { navigateToTrustCard(shopId) },
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(15.dp),
                                        ) {
                                            Text(stringResource(Resources.String.CapHub13HTitle), fontSize = FontSize.SMALL, maxLines = 1)
                                        }
                                    }
                                }
                            }
                            if (product.availableForOrder) item {
                                OutlinedButton(onClick = { showCredit = true }, modifier = Modifier.fillMaxWidth(), enabled = !state.busy) {
                                    Text(stringResource(Resources.String.ExchangeCredit))
                                }
                            }
                            item {
                                Spacer(Modifier.height(4.dp))
                                OutlinedButton(onClick = { showReport = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(15.dp)) {
                                    Text(stringResource(Resources.String.LegacyReportViolation), color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                        val fallbackShopName = stringResource(Resources.String.LegacyShopTitle)
                        StickyBar(
                            product = product,
                            busy = state.busy,
                            onBuy = { if (product.catalogVariantId == null) order = product else viewModel.addToCart(product) },
                            onOffer = { showOffer = true },
                            onChat = { viewModel.startChat(product.shopName ?: fallbackShopName) },
                            onCall = {
                                val phone = product.shopPhone
                                if (!phone.isNullOrBlank()) dial(phone) else product.shopId?.let(navigateToShop)
                            },
                        )
                    }
                }
            }
        }
    }

    if (showOffer) {
        OfferDialogPd(onDismiss = { showOffer = false }) { amount, msg -> viewModel.submitOffer(amount, msg, productId); showOffer = false }
    }
    if (showReport) {
        ReportDialogPd(onDismiss = { showReport = false }) { reason -> viewModel.report(reason, productId); showReport = false }
    }
}

@Composable
internal fun ProductOverview(
    product: Product, marked: Boolean, bookmarkBusy: Boolean, others: List<Product>,
    bookmark: () -> Unit, shop: (Long) -> Unit, reviews: (Long) -> Unit, compare: (Long) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Hero(product)
        Row(verticalAlignment = Alignment.Top) {
            Box(Modifier.weight(1f)) { PriceBlock(product) }
            IconButton(onClick = bookmark, enabled = !bookmarkBusy) {
                Icon(if (marked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                    stringResource(Resources.String.LegacyBookmark),
                    tint = if (marked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
            }
        }
        product.shopId?.let { id ->
            Row(Modifier.fillMaxWidth().clickable { shop(id) }, verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MarketImage(product.shopLogo, Modifier.size(54.dp), store = true)
                Column(Modifier.weight(1f)) {
                    Text(product.shopName ?: stringResource(Resources.String.LegacyShopTitle), style = MaterialTheme.typography.titleSmall)
                    val location = listOfNotNull(product.categoryName, product.shopLocation).joinToString(" • ")
                    Text(location.ifBlank { stringResource(Resources.String.PdViewShop) },
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                product.shopRating?.let { Text(it.toString().toFaDigits() + " ★", color = MaterialTheme.colorScheme.primary) }
            }
        }
        product.description?.takeIf(String::isNotBlank)?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (!product.isBuyable && !product.purchasable) {
            Text(stringResource(Resources.String.MarketCollect),
                Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(14.dp)).padding(14.dp))
        }
        product.shopId?.let { id ->
            ProductLink(stringResource(Resources.String.MarketShopReviews), product.shopReviews) { reviews(id) }
        }
        if (others.isNotEmpty()) {
            ProductLink(stringResource(Resources.String.MarketCompare), (others + product).mapNotNull { it.shopId }.distinct().size) {
                compare(product.id)
            }
        }
    }
}

@Composable
private fun ProductLink(label: String, count: Int, open: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(onClick = open),
        verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        if (count > 0) Text(count.toFaDigits(), color = MaterialTheme.colorScheme.primary)
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.primary)
    }
}

@Composable
internal fun Hero(product: Product) {
    MarketImage(product.imageUrl, Modifier.fillMaxWidth().aspectRatio(1.38f))
}

@Composable
internal fun PriceBlock(product: Product) {
    Column {
        Text(product.name, fontSize = FontSize.MEDIUM, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.height(8.dp))
        if (product.price > 0) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(Resources.String.VendorPriceTomanFormat, product.price.toLong().toFaPrice()), fontSize = FontSize.MEDIUM, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                product.oldPrice?.let { Text(it.toLong().toFaPrice(), fontSize = FontSize.SMALL, color = MaterialTheme.colorScheme.onSurfaceVariant, textDecoration = TextDecoration.LineThrough) }
            }
        } else {
            Text(stringResource(Resources.String.PdShowcaseCallForPrice), fontSize = FontSize.SMALL, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(
                when (product.condition) {
                    "USED" -> Resources.String.VendorConditionUsed
                    "REFURBISHED" -> Resources.String.PdConditionRefurbished
                    else -> Resources.String.VendorConditionNew
                },
            ),
            fontSize = FontSize.EXTRA_SMALL,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
internal fun StickyBar(product: Product, busy: Boolean, onBuy: () -> Unit, onOffer: () -> Unit, onChat: () -> Unit, onCall: () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).padding(12.dp)) {
        val stack = maxWidth < 318.dp * LocalDensity.current.fontScale
        val buyable = product.isBuyable || product.purchasable
        val primary: @Composable (Modifier) -> Unit = { modifier ->
            ActionButton(
                onClick = if (buyable) onBuy else if (product.hasChat) onChat else onCall,
                enabled = !busy && product.shopId != null && (!buyable || product.availableForOrder),
                modifier = modifier,
            ) {
                if (busy) CircularProgressIndicator(modifier = Modifier.size(16.dp), color = com.kazemieh.designsystem.AppTheme.colors.palette.onAction)
                else Text(stringResource(when {
                    !buyable -> if (product.hasChat) Resources.String.PdChatWithShop else Resources.String.LegacyCall
                    product.catalogVariantId != null -> Resources.String.PdAddToCart
                    else -> Resources.String.QuickOrderSubmit
                }))
            }
        }
        val secondary: @Composable () -> Unit = {
            if (buyable) {
                if (product.shopId != null) {
                    if (product.acceptsOffers) OutlinedButton(onClick = onOffer, enabled = !busy, shape = RoundedCornerShape(15.dp)) {
                        Text(stringResource(Resources.String.MarketOfferPrice))
                    }
                    if (product.hasChat) IconButton(onClick = onChat, enabled = !busy) {
                        Icon(Icons.AutoMirrored.Filled.Message, contentDescription = stringResource(Resources.String.PdChatShort), tint = MaterialTheme.colorScheme.primary)
                    }
                }
            } else if (product.hasChat) {
                OutlinedButton(onClick = onCall, enabled = !product.shopPhone.isNullOrBlank() || product.shopId != null, shape = RoundedCornerShape(15.dp)) {
                    Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(stringResource(Resources.String.LegacyCall))
                }
            }
        }
        if (stack) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                primary(Modifier.fillMaxWidth())
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    secondary()
                }
            }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                primary(Modifier.weight(1f))
                secondary()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun OfferDialogPd(onDismiss: () -> Unit, onSubmit: (Double, String?) -> Unit) {
    var amount by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    val amountValue = wholeAmount(amount)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Resources.String.LegacyMakeOffer), fontWeight = FontWeight.Bold) },
        text = {
            OfferFields(amount, { amount = it }, message, { message = it })
        },
        confirmButton = { TextButton(onClick = { amountValue?.let { onSubmit(it, message.ifBlank { null }) } }, enabled = amountValue != null && amountValue > 0) { Text(stringResource(Resources.String.LegacySubmit)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Resources.String.LegacyCancel)) } },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReportDialogPd(onDismiss: () -> Unit, onSubmit: (String?) -> Unit) {
    var reason by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Resources.String.LegacyReportViolation), fontWeight = FontWeight.Bold) },
        text = { TextField(value = reason, onValueChange = { reason = it }, placeholder = { Text(stringResource(Resources.String.LegacyReportReasonPlaceholder)) }) },
        confirmButton = { TextButton(onClick = { onSubmit(reason.ifBlank { null }) }) { Text(stringResource(Resources.String.LegacySend)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Resources.String.LegacyCancel)) } },
    )
}

@Composable
private fun Center(content: @Composable () -> Unit) {
    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) { content() }
}

@Composable
internal fun DirectOrderDialog(product: Product, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Resources.String.QuickOrderReview)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                product.shopName?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                PriceBlock(product)
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = product.availableForOrder) {
                Text(stringResource(Resources.String.QuickOrderSubmit))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Resources.String.Cancel)) } },
    )
}


@Composable
internal fun OfferFields(amount: String, setAmount: (String) -> Unit, message: String, setMessage: (String) -> Unit) {
    Column(Modifier.verticalScroll(rememberScrollState())) {
        TextField(value = amount, onValueChange = { if (it.all { c -> c.isDigit() }) setAmount(it) }, placeholder = { Text(stringResource(Resources.String.LegacyOfferAmountPlaceholder)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        Spacer(Modifier.height(10.dp))
        TextField(value = message, onValueChange = setMessage, placeholder = { Text(stringResource(Resources.String.LegacyNoteOptional)) })
    }
}
