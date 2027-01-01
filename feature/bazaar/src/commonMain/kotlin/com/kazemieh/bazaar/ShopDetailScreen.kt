package com.kazemieh.bazaar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.AlertDialog
import com.kazemieh.designsystem.ActionButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import com.kazemieh.designsystem.SegmentedControl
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import com.kazemieh.bazaar.component.ProductCard
import com.kazemieh.common.AppResult
import com.kazemieh.common.util.toFaDigits
import com.kazemieh.designsystem.AppTheme
import com.kazemieh.designsystem.FontSize
import com.kazemieh.designsystem.Resources
import com.kazemieh.designsystem.responsiveMaxWidth
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import com.kazemieh.domain.marketplace.Product
import com.kazemieh.domain.marketplace.Review
import com.kazemieh.domain.marketplace.Shop
import kotlinx.coroutines.flow.collectLatest
import org.koin.compose.viewmodel.koinViewModel

private val SHOP_TAB_RES = listOf(
    Resources.String.LegacyTabProducts,
    Resources.String.LegacyTabSale,
    Resources.String.LegacyTabShowcase,
    Resources.String.LegacyTabReviews,
    Resources.String.LegacyTabInfo,
)

/**
 * صفحهٔ فروشگاه (shopDetail v3): کاور + بلوکِ هویت + اکشن‌ها + ۵ تب
 * (محصولات/حراجی/ویترینو/نظرات/اطلاعات).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShopDetailScreen(
    shopId: Long,
    navigateBack: () -> Unit,
    navigateToProduct: (Long) -> Unit,
    navigateToChat: (conversationId: Long, title: String) -> Unit,
    navigateToDirectory: (Long) -> Unit = {},
    navigateToTrustCard: (Long) -> Unit = {},
    navigateToVerifiedReviews: (Long) -> Unit = {},
    initialTab: Int = 0,
    viewModel: ShopDetailViewModel = koinViewModel(),
) {
    LaunchedEffect(shopId) { viewModel.load(shopId) }
    val state by viewModel.state.collectAsState()
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.effect.collectLatest { eff ->
            when (eff) {
                is ShopDetailEffect.OpenChat -> navigateToChat(eff.conversationId, eff.title)
            }
        }
    }
    LaunchedEffect(state.message) {
        state.message?.let { snackbar.showSnackbar(it); viewModel.consumeMessage() }
    }

    var order by remember(shopId) { mutableStateOf<Product?>(null) }
    order?.let { selected ->
        DirectOrderDialog(selected, onDismiss = { order = null }) {
            order = null
            viewModel.quickOrder(selected)
        }
    }
    var showOffer by remember { mutableStateOf(false) }
    var showReview by remember { mutableStateOf(false) }
    var showReport by remember { mutableStateOf(false) }
    var tab by androidx.compose.runtime.saveable.rememberSaveable(shopId) { mutableStateOf(initialTab) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Resources.String.LegacyShopTitle), style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = navigateBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(Resources.String.LegacyBack)) }
                },
                actions = {
                    IconButton(onClick = { viewModel.toggleBookmark() }, enabled = !state.bookmarkBusy) {
                        val marked = state.bookmarkId != null
                        Icon(
                            if (marked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = stringResource(Resources.String.LegacyBookmark),
                            tint = if (marked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
            )
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (val shop = state.shop) {
                is AppResult.Loading -> Center { CircularProgressIndicator() }
                is AppResult.Error -> Center { StatusMessage(stringResource(Resources.String.LegacyShopLoadError)) { viewModel.load(shopId) } }
                is AppResult.Success -> ShopContent(
                    saved = state.productBookmarks.keys, pending = state.productPending,
                    onBookmark = viewModel::toggleProduct, retry = viewModel::retryTab,
                    shop = shop.data,
                    products = state.products,
                    reviews = state.reviews,
                    tab = tab,
                    onTab = { tab = it },
                    orderBusyProductId = state.orderBusyProductId,
                    onMessage = { viewModel.startChat(shop.data.name) },
                    onOffer = { showOffer = true },
                    onBuy = { order = it },
                    onProduct = navigateToProduct,
                    onAddReview = { showReview = true },
                    onReport = { showReport = true },
                    onOpenDirectory = { navigateToDirectory(shopId) },
                    onOpenTrustCard = { navigateToTrustCard(shopId) },
                    onOpenVerifiedReviews = { navigateToVerifiedReviews(shopId) },
                )
            }
        }
    }

    if (showOffer) {
        OfferDialog(state.offerSubmitting, onDismiss = { showOffer = false }) { amount, msg ->
            viewModel.submitOffer(amount, msg); showOffer = false
        }
    }
    if (showReview) {
        ReviewDialog(state.reviewSubmitting, onDismiss = { showReview = false }) { rating, comment ->
            viewModel.submitReview(rating, comment); showReview = false
        }
    }
    if (showReport) {
        ReportDialog(onDismiss = { showReport = false }) { reason ->
            viewModel.reportShop(reason); showReport = false
        }
    }
}

@Composable
internal fun ShopContent(
    saved: Set<Long>, pending: Set<Long>, onBookmark: (Long) -> Unit, retry: (Boolean) -> Unit,
    shop: Shop,
    products: AppResult<List<Product>>,
    reviews: AppResult<List<Review>>,
    tab: Int,
    onTab: (Int) -> Unit,
    orderBusyProductId: Long?,
    onMessage: () -> Unit,
    onOffer: () -> Unit,
    onBuy: (Product) -> Unit,
    onProduct: (Long) -> Unit,
    onAddReview: () -> Unit,
    onReport: () -> Unit,
    onOpenDirectory: () -> Unit,
    onOpenTrustCard: () -> Unit,
    onOpenVerifiedReviews: () -> Unit,
) {
    var expanded by androidx.compose.runtime.saveable.rememberSaveable(shop.id) { mutableStateOf(false) }
    LazyColumn(
        modifier = Modifier.fillMaxSize().responsiveMaxWidth(),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        item {
            ShopHeader(
                shop = shop,
                onMessage = onMessage,
                compact = tab >= 3,
            )
        }
        item { ShopTabs(tab = tab, onTab = onTab) }

        when (tab) {
            0 -> {
                productItems(products, orderBusyProductId, onBuy, onProduct, saved, pending, onBookmark, retry, expanded) { true }
                if (!expanded && products is AppResult.Success && products.data.isNotEmpty()) item {
                    ActionButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth().padding(18.dp)) {
                        Text(stringResource(Resources.String.MarketAllProducts))
                    }
                }
            }
            1 -> productItems(products, orderBusyProductId, onBuy, onProduct, saved, pending, onBookmark, retry, true) { p -> p.oldPrice?.let { it > p.price } ?: false }
            2 -> productItems(products, orderBusyProductId, onBuy, onProduct, saved, pending, onBookmark, retry, true) { !it.purchasable }
            3 -> {
                item {
                    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(Resources.String.LegacyTabReviews), modifier = Modifier.weight(1f), fontSize = FontSize.EXTRA_REGULAR, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        TextButton(onClick = onAddReview) { Text(stringResource(Resources.String.LegacyAddReview)) }
                    }
                }
                reviewItems(reviews, retry)
            }
            else -> item { InfoTab(shop = shop, onReport = onReport) }
        }
        item {
            ShopActions(shop, onOffer, onOpenDirectory, onOpenTrustCard, onOpenVerifiedReviews)
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.productItems(
    products: AppResult<List<Product>>,
    orderBusyProductId: Long?,
    onBuy: (Product) -> Unit,
    onProduct: (Long) -> Unit,
    saved: Set<Long>, pending: Set<Long>, onBookmark: (Long) -> Unit, retry: (Boolean) -> Unit,
    expanded: Boolean, filter: (Product) -> Boolean,
) {
    when (products) {
        is AppResult.Loading -> item { Box(Modifier.fillMaxWidth().height(80.dp), Alignment.Center) { CircularProgressIndicator() } }
        is AppResult.Error -> item { StatusMessage(stringResource(Resources.String.LegacyProductsLoadError)) { retry(false) } }
        is AppResult.Success -> {
            val list = products.data.filter(filter).let { if (expanded) it else it.take(2) }
            if (list.isEmpty()) item { PadText(stringResource(Resources.String.LegacyNoItems)) }
            else items(list.chunked(2), key = { it.first().id }) { row ->
                Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { product ->
                        ProductCard(
                            product = product,
                            modifier = Modifier.weight(1f),
                            buying = orderBusyProductId == product.id,
                            onClick = { onProduct(product.id) },
                            onBuy = if (expanded) ({ onBuy(product) }) else null,
                            bookmarked = product.id in saved, bookmarkBusy = product.id in pending,
                            onBookmark = { onBookmark(product.id) },
                        )
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.reviewItems(reviews: AppResult<List<Review>>, retry: (Boolean) -> Unit) {
    when (reviews) {
        is AppResult.Loading -> item { Box(Modifier.fillMaxWidth().height(60.dp), Alignment.Center) { CircularProgressIndicator() } }
        is AppResult.Error -> item { StatusMessage(stringResource(Resources.String.LegacyReviewsLoadError)) { retry(true) } }
        is AppResult.Success -> {
            if (reviews.data.isEmpty()) item { PadText(stringResource(Resources.String.LegacyNoReviews)) }
            else items(reviews.data, key = { "r-${it.id}" }) { review ->
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surface).padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(review.authorName ?: stringResource(Resources.String.LegacyUser), modifier = Modifier.weight(1f), fontSize = FontSize.SMALL, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        Icon(Icons.Default.Star, contentDescription = null, tint = AppTheme.colors.star, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.size(3.dp))
                        Text(review.rating.toFaDigits(), fontSize = FontSize.SMALL, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    review.comment?.let {
                        Spacer(Modifier.height(4.dp))
                        Text(it, fontSize = FontSize.SMALL, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
internal fun ShopHeader(
    shop: Shop,
    onMessage: () -> Unit,
    compact: Boolean = false,
) {
    var showPhone by remember { mutableStateOf(false) }
    val dial = com.kazemieh.bazaar.util.rememberPhoneDialer()
    Column {
        if (!compact) MarketImage(shop.coverUrl, Modifier.padding(horizontal = 18.dp).fillMaxWidth().aspectRatio(1.96f), store = true)
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (compact || !shop.logoUrl.isNullOrBlank()) {
                    MarketImage(shop.logoUrl, Modifier.size(52.dp), store = true)
                    Spacer(Modifier.size(10.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(shop.name, fontSize = FontSize.MEDIUM, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        if (shop.verified) {
                            Spacer(Modifier.size(6.dp))
                            Icon(painterResource(Resources.Icon.Checkmark), contentDescription = stringResource(Resources.String.LegacyVerified), tint = AppTheme.colors.ok, modifier = Modifier.size(15.dp))
                        }
                    }
                    val loc = listOfNotNull(shop.rastehLabel, shop.locationName, shop.floor).joinToString(" · ")
                    if (loc.isNotBlank()) { Spacer(Modifier.height(4.dp)); Text(loc, fontSize = FontSize.SMALL, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
                if (shop.reviewsCount > 0) Text(shop.rating.toString().toFaDigits() + " ★",
                    color = AppTheme.colors.palette.goldInk, style = MaterialTheme.typography.titleSmall)
            }
            if (compact) return@Column
            Spacer(Modifier.height(14.dp))
            val stack = androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.15f
            val actions: @Composable (Modifier) -> Unit = { actionModifier ->
                if (shop.hasChat) {
                    ActionButton(onClick = onMessage, modifier = actionModifier) {
                        Icon(Icons.AutoMirrored.Filled.Message, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(8.dp)); Text(stringResource(Resources.String.LegacyMessageShop))
                    }
                }
                OutlinedButton(
                    enabled = !shop.phone.isNullOrBlank(),
                    onClick = {
                        showPhone = true
                        shop.phone?.let { dial(it) }
                    },
                    modifier = actionModifier,
                    shape = RoundedCornerShape(15.dp),
                ) {
                    Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp)); Spacer(Modifier.size(8.dp)); Text(stringResource(Resources.String.LegacyCall))
                }
            }
            if (stack) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { actions(Modifier.fillMaxWidth()) }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { actions(Modifier.weight(1f)) }
            }
            if (showPhone) {
                Spacer(Modifier.height(10.dp))
                Text(shop.phone?.let { stringResource(Resources.String.LegacyPhoneFormat, it.toFaDigits()) } ?: stringResource(Resources.String.LegacyNoPhone), fontSize = FontSize.SMALL, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Composable
private fun ShopActions(
    shop: Shop, onOffer: () -> Unit, onOpenDirectory: () -> Unit,
    onOpenTrustCard: () -> Unit, onOpenVerifiedReviews: () -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(onClick = onOpenDirectory, shape = RoundedCornerShape(15.dp)) {
                Text(stringResource(Resources.String.ShopDetailDirectoryChip), fontSize = FontSize.EXTRA_SMALL)
            }
            OutlinedButton(onClick = onOpenTrustCard, shape = RoundedCornerShape(15.dp)) {
                Text(stringResource(Resources.String.ShopDetailTrustCardChip), fontSize = FontSize.EXTRA_SMALL)
            }
            OutlinedButton(onClick = onOpenVerifiedReviews, shape = RoundedCornerShape(15.dp)) {
                Text(stringResource(Resources.String.ShopDetailVerifiedReviewsChip), fontSize = FontSize.EXTRA_SMALL)
            }
        }
        if (shop.acceptsOffers) {
            Spacer(Modifier.height(10.dp))
            OutlinedButton(onClick = onOffer, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(15.dp)) {
                Icon(Icons.Default.Sell, contentDescription = null, modifier = Modifier.size(16.dp)); Spacer(Modifier.size(8.dp)); Text(stringResource(Resources.String.LegacyMakeOffer))
            }
        }
    }
}

@Composable
internal fun ShopTabs(tab: Int, onTab: (Int) -> Unit) {
    SegmentedControl(
        options = SHOP_TAB_RES.indices.toList(),
        selected = tab,
        label = { stringResource(SHOP_TAB_RES[it]) },
        onSelect = onTab,
        modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
    )
}

@Composable
private fun InfoTab(shop: Shop, onReport: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
        shop.about?.let { InfoRow(stringResource(Resources.String.LegacyAbout), it) }
        shop.workingHoursJson?.let { InfoRow(stringResource(Resources.String.LegacyWorkingHours), it) }
        shop.address?.let { InfoRow(stringResource(Resources.String.LegacyAddress), it) }
        shop.phone?.let { InfoRow(stringResource(Resources.String.LegacyPhone), it.toFaDigits()) }
        Spacer(Modifier.height(12.dp))
        OutlinedButton(onClick = onReport, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(15.dp)) {
            Text(stringResource(Resources.String.LegacyReportViolation), color = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Column(modifier = Modifier.padding(vertical = 6.dp)) {
        Text(label, fontSize = FontSize.EXTRA_SMALL, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(2.dp))
        Text(value, fontSize = FontSize.REGULAR, color = MaterialTheme.colorScheme.onSurface)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OfferDialog(submitting: Boolean, onDismiss: () -> Unit, onSubmit: (Double, String?) -> Unit) {
    var amount by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    val amountValue = wholeAmount(amount)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Resources.String.LegacyMakeOffer), fontWeight = FontWeight.Bold) },
        text = {
            Column {
                TextField(value = amount, onValueChange = { if (it.all { c -> c.isDigit() }) amount = it }, placeholder = { Text(stringResource(Resources.String.LegacyOfferAmountPlaceholder)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                Spacer(Modifier.height(10.dp))
                TextField(value = message, onValueChange = { message = it }, placeholder = { Text(stringResource(Resources.String.LegacyNoteOptional)) })
            }
        },
        confirmButton = { TextButton(onClick = { amountValue?.let { onSubmit(it, message.ifBlank { null }) } }, enabled = !submitting && amountValue != null && amountValue > 0) { Text(stringResource(Resources.String.LegacySubmitOffer)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Resources.String.LegacyCancel)) } },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReviewDialog(submitting: Boolean, onDismiss: () -> Unit, onSubmit: (Int, String?) -> Unit) {
    var rating by remember { mutableStateOf(5) }
    var comment by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Resources.String.LegacySubmitReview), fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Row {
                    (1..5).forEach { star ->
                        IconButton(onClick = { rating = star }) {
                            Icon(if (star <= rating) Icons.Default.Star else Icons.Default.StarBorder, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                TextField(value = comment, onValueChange = { comment = it }, placeholder = { Text(stringResource(Resources.String.LegacyNoteOptional)) })
            }
        },
        confirmButton = { TextButton(onClick = { onSubmit(rating, comment.ifBlank { null }) }, enabled = !submitting) { Text(stringResource(Resources.String.LegacySubmit)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Resources.String.LegacyCancel)) } },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReportDialog(onDismiss: () -> Unit, onSubmit: (String?) -> Unit) {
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
private fun PadText(text: String) {
    Text(text, modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = FontSize.SMALL)
}

@Composable
private fun Center(content: @Composable () -> Unit) {
    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) { content() }
}
