package com.kazemieh.bazaar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.produceState
import kotlin.io.encoding.Base64
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.text.style.TextOverflow
import com.kazemieh.domain.marketplace.Product
import com.kazemieh.bazaar.component.MarketImage
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.foundation.clickable
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import com.kazemieh.designsystem.AppTheme
import androidx.compose.foundation.layout.imePadding
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kazemieh.common.AppResult
import com.kazemieh.designsystem.FontSize
import com.kazemieh.designsystem.Resources
import com.kazemieh.domain.interaction.Message
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatThreadScreen(
    conversationId: Long,
    shopId: Long,
    title: String,
    navigateBack: () -> Unit,
    navigateToSafeMeetup: (conversationId: Long) -> Unit = {},
    navigateToChatTools: (shopId: Long, conversationId: Long) -> Unit = { _, _ -> },
    productId: Long? = null,
    openProduct: (Long) -> Unit = {},
    embedded: Boolean = false,
    viewModel: ChatThreadViewModel = koinViewModel(),
) {
    LaunchedEffect(conversationId, shopId) { viewModel.start(conversationId, shopId) }
    val state by viewModel.state.collectAsState()

    val currentProductId = productId ?: state.lastProductId
    LaunchedEffect(currentProductId, state.shopId) { viewModel.resolveProduct(currentProductId, state.shopId) }
    val product = state.product?.takeIf { it.id == currentProductId && it.shopId == state.shopId }
    val picker = remember { ListingMediaPicker() }
    var pickingFor by remember { mutableStateOf<Long?>(null) }
    var invalidPhoto by remember(state.conversationId) { mutableStateOf(false) }
    picker.InitializeListingMediaPicker { bytes, video ->
        val requestedConversation = pickingFor
        pickingFor = null
        if (requestedConversation == state.conversationId) {
            invalidPhoto = video || !bytes.supportedPhoto()
            if (!invalidPhoto) viewModel.attach(Base64.encode(bytes))
        }
    }
    var openedPhoto by remember(state.conversationId) { mutableStateOf<Long?>(null) }
    openedPhoto?.let { messageId ->
        val id = state.conversationId
        ChatPhotoDialog({ viewModel.photo(id, messageId) }, { openedPhoto = null })
    }
    val dial = com.kazemieh.bazaar.util.rememberPhoneDialer()
    var makingOffer by remember(productId, conversationId) { mutableStateOf(false) }
    if (makingOffer && product?.acceptsOffers == true) OfferDialogPd({ makingOffer = false }) { amount, note ->
        makingOffer = false
        viewModel.offer(amount, note)
    }
    var target by remember(state.conversationId) { mutableStateOf<Message?>(null) }
    val notices = remember { SnackbarHostState() }
    LaunchedEffect(state.safetyResult) {
        state.safetyResult?.let {
            notices.showSnackbar(it)
            viewModel.clearSafetyResult()
        }
    }
    target?.let { message ->
        MessageSafetySheet(message, dismiss = { target = null }) { report ->
            target = null
            viewModel.moderate(message.id, report)
        }
    }
    ThreadContent(
        state, product, title, embedded, notices, navigateBack, navigateToSafeMeetup, navigateToChatTools,
        openProduct, dial, { viewModel.start(conversationId, shopId) }, { target = it },
        { makingOffer = true }, viewModel::onInput, viewModel::send,
        attach = {
            pickingFor = state.conversationId
            picker.open()
        },
        removePhoto = { viewModel.attach(null); invalidPhoto = false },
        onPhoto = { openedPhoto = it }, invalidPhoto = invalidPhoto, loadOlder = viewModel::loadOlder,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ThreadContent(
    state: ChatThreadState,
    product: Product?,
    title: String,
    embedded: Boolean,
    notices: SnackbarHostState,
    navigateBack: () -> Unit,
    navigateToSafeMeetup: (Long) -> Unit,
    navigateToChatTools: (Long, Long) -> Unit,
    openProduct: (Long) -> Unit,
    dial: (String) -> Unit,
    retry: () -> Unit,
    moderate: (Message) -> Unit,
    offer: () -> Unit,
    onInput: (String) -> Unit,
    send: () -> Unit,
    attach: () -> Unit = {},
    removePhoto: () -> Unit = {},
    onPhoto: (Long) -> Unit = {},
    invalidPhoto: Boolean = false,
    loadOlder: () -> Unit = {},
) {
    Scaffold(
        snackbarHost = { SnackbarHost(notices) },
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            androidx.compose.material3.TopAppBar(
                title = { Text(maxLines = 1, overflow = TextOverflow.Ellipsis, text = title.ifBlank { stringResource(Resources.String.ChatFallbackTitle) }, fontSize = FontSize.EXTRA_REGULAR, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    if (!embedded) {
                        IconButton(onClick = navigateBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(Resources.String.LegacyBack))
                        }
                    }
                },
                actions = {
                    product?.shopPhone?.takeIf { it.isNotBlank() }?.let { phone ->
                        IconButton(onClick = { dial(phone) }) {
                            Icon(Icons.Default.Call, stringResource(Resources.String.LegacyCall))
                        }
                    }
                    if (state.conversationId > 0L) {
                        IconButton(onClick = { navigateToSafeMeetup(state.conversationId) }) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = stringResource(Resources.String.CapChatToolsMeetupCd),
                            )
                        }
                        IconButton(onClick = { navigateToChatTools(state.shopId, state.conversationId) }) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = stringResource(Resources.String.CapChatToolsQuickCd),
                            )
                        }
                    }
                },
            )
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (product != null) {
                ThreadProduct(product) { openProduct(product.id) }
                androidx.compose.material3.HorizontalDivider(
                    Modifier.padding(horizontal = 18.dp), color = AppTheme.colors.palette.line,
                )
            }
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (val msgs = state.messages) {
                    is AppResult.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
                    is AppResult.Error -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                        com.kazemieh.designsystem.StatusMessage(stringResource(Resources.String.CtLoadError)) { retry() }
                    }
                    is AppResult.Success -> {
                        if (msgs.data.isEmpty()) {
                            Box(Modifier.fillMaxSize(), Alignment.Center) {
                                Text(stringResource(Resources.String.CtEmpty), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = FontSize.REGULAR)
                            }
                        } else {
                            val scroll = rememberLazyListState()
                            val showNotice = state.myUserId > 0 && msgs.data.any { it.senderUserId != state.myUserId }
                            LaunchedEffect(state.conversationId, msgs.data.last().id) {
                                if (msgs.data.size > 2) {
                                    val extra = if (state.canLoadOlder) 1 else 0
                                    scroll.scrollToItem(msgs.data.lastIndex + extra + if (showNotice) 1 else 0)
                                }
                            }
                            LazyColumn(
                                state = scroll,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(18.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                if (state.canLoadOlder) item(key = "older") {
                                    TextButton(onClick = loadOlder, enabled = !state.loadingOlder) {
                                        Text(stringResource(if (state.loadingOlder) Resources.String.Loading else Resources.String.ChatOlderMessages))
                                    }
                                }
                                items(msgs.data, key = { it.id }) { message ->
                                    MessageBubble(
                                        message, message.senderUserId == state.myUserId,
                                        if (state.myUserId > 0 && message.senderUserId != state.myUserId && !state.safetyBusy) {
                                            { moderate(message) }
                                        } else null,
                                        openPhoto = { onPhoto(message.id) },
                                    )
                                }
                                if (showNotice) item(key = "safety") { ChatSafetyNotice() }
                            }
                        }
                    }
                }
            }
            if (product?.acceptsOffers == true && state.conversationId > 0) {
                ThreadOffer(state.offering) { offer() }
            }
            if (state.sendFailed) Text(stringResource(Resources.String.MessageNotSent), color = MaterialTheme.colorScheme.error)
            if (invalidPhoto) Text(stringResource(Resources.String.ExchangePhotoError),
                modifier = Modifier.padding(horizontal = 18.dp), color = MaterialTheme.colorScheme.error)
            state.photo?.let { photo ->
                Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(64.dp)) { ListingImage(photo) }
                    TextButton(onClick = removePhoto, enabled = !state.sending) {
                        Text(stringResource(Resources.String.ExchangeRemove))
                    }
                }
            }
            InputBar(
                value = state.input,
                sending = state.sending,
                onValueChange = onInput,
                onSend = send,
                attach = attach.takeIf { state.conversationId > 0 },
                hasPhoto = state.photo != null,
                ready = state.conversationId > 0,
            )
        }
    }
}

@Composable
internal fun ThreadProduct(item: Product, open: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = open).padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        MarketImage(item.imageUrl, Modifier.size(54.dp).clip(RoundedCornerShape(12.dp)))
        Column(Modifier.weight(1f)) {
            Text(item.name, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall)
            item.shopName?.let { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall) }
        }
        item.price.takeIf { it > 0 }?.let {
            Text(money(it.toLong()), modifier = Modifier.weight(0.9f), color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
internal fun ThreadOffer(busy: Boolean, offer: () -> Unit) {
    OutlinedButton(offer, Modifier.fillMaxWidth().padding(horizontal = 18.dp).heightIn(min = 52.dp),
        enabled = !busy, shape = RoundedCornerShape(14.dp), border = null,
        colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
            containerColor = AppTheme.colors.palette.light, contentColor = AppTheme.colors.palette.brand,
        )) {
        Icon(Icons.Default.Sell, null, Modifier.size(18.dp))
        Spacer(Modifier.size(8.dp))
        Text(stringResource(Resources.String.LegacyMakeOffer))
    }
}

@Composable
internal fun ChatSafetyNotice() {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
        .background(AppTheme.colors.palette.light).padding(14.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(Icons.Outlined.Shield, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(Resources.String.CapSafetyTitle), style = MaterialTheme.typography.titleSmall)
            Text(stringResource(Resources.String.ChatSafetyHint), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
internal fun MessageBubble(
    message: Message, mine: Boolean, onSafety: (() -> Unit)?, openPhoto: () -> Unit = {},
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (mine) Arrangement.Start else Arrangement.End,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .widthIn(max = 256.dp).heightIn(min = 48.dp)
                .then(if (onSafety != null) Modifier.clickable(onClickLabel = stringResource(Resources.String.CapSafetyTitle), onClick = onSafety) else Modifier)
                .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp,
                    bottomStart = if (mine) 4.dp else 18.dp, bottomEnd = if (mine) 18.dp else 4.dp))
                .background(if (mine) AppTheme.colors.palette.action else AppTheme.colors.palette.bubble)
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            if (message.safetyWarning && !mine) {
                Text(
                    stringResource(Resources.String.CapSafetyWarningBadge),
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.errorContainer).padding(8.dp),
                )
            }
            if (message.hasPhoto) TextButton(onClick = openPhoto) {
                Icon(Icons.Default.AttachFile, null,
                    tint = if (mine) AppTheme.colors.palette.onAction else MaterialTheme.colorScheme.primary)
                Text(stringResource(Resources.String.ExchangePhoto),
                    color = if (mine) AppTheme.colors.palette.onAction else MaterialTheme.colorScheme.primary)
            }
            if (message.body.isNotBlank()) Text(
                text = message.body,
                fontSize = FontSize.REGULAR,
                color = if (mine) AppTheme.colors.palette.onAction else MaterialTheme.colorScheme.onSurface,
            )
            message.createdAt?.substringAfter('T', "")?.take(5)?.takeIf {
                it.length == 5 && it[2] == ':'
            }?.let {
                Text(numericRun(it), fontSize = FontSize.EXTRA_SMALL,
                    color = if (mine) AppTheme.colors.palette.onAction else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
internal fun InputBar(
    value: String,
    sending: Boolean,
    onValueChange: (String) -> Unit,
    onSend: () -> Unit,
    attach: (() -> Unit)? = null,
    hasPhoto: Boolean = false,
    ready: Boolean = true,
) {
    Row(
        modifier = Modifier.fillMaxWidth().imePadding().padding(horizontal = 18.dp, vertical = 10.dp)
            .border(1.dp, AppTheme.colors.palette.line, RoundedCornerShape(18.dp)).padding(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (attach != null) {
            IconButton(attach, enabled = !sending) {
                Icon(Icons.Default.AttachFile, stringResource(Resources.String.ExchangePick))
            }
        }
        TextField(
            enabled = !sending,
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.weight(1f).clip(RoundedCornerShape(24.dp)),
            placeholder = { Text(stringResource(Resources.String.CtInputPlaceholder), fontSize = FontSize.REGULAR) },
            singleLine = true,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
            ),
        )
        Spacer(Modifier.size(8.dp))
        IconButton(onClick = onSend, enabled = ready && !sending && (value.isNotBlank() || hasPhoto),
            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(AppTheme.colors.palette.action)) {
            Icon(
                Icons.AutoMirrored.Filled.Send,
                contentDescription = stringResource(Resources.String.LegacySend),
                tint = AppTheme.colors.palette.onAction,
            )
        }
    }
}

@Composable
private fun ChatPhotoDialog(load: suspend () -> AppResult<String>, dismiss: () -> Unit) {
    var attempt by remember { mutableStateOf(0) }
    val result by produceState<AppResult<String>>(AppResult.Loading, attempt) {
        value = AppResult.Loading
        value = load()
    }
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text(stringResource(Resources.String.ExchangePhoto)) },
        text = {
            when (val photo = result) {
                is AppResult.Loading -> CircularProgressIndicator()
                is AppResult.Error -> com.kazemieh.designsystem.StatusMessage(
                    stringResource(Resources.String.ExchangePhotoError),
                ) { attempt++ }
                is AppResult.Success -> ListingImage(photo.data)
            }
        },
        confirmButton = {
            TextButton(onClick = dismiss) { Text(stringResource(Resources.String.LegacyBack)) }
        },
    )
}
