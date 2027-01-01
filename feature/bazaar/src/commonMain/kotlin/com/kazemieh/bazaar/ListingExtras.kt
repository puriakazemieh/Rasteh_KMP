package com.kazemieh.bazaar

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kazemieh.common.AppResult
import com.kazemieh.common.exchange.*
import com.kazemieh.common.util.toFaDigits
import com.kazemieh.common.util.toFaPrice
import com.kazemieh.designsystem.Resources.String as S
import com.kazemieh.designsystem.StatusMessage
import com.kazemieh.domain.exchange.ExchangeRepository
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.ui.layout.ContentScale
import kotlin.io.encoding.Base64
import org.jetbrains.compose.resources.decodeToImageBitmap

@Composable
internal fun ListingImage(photo: String?) {
    if (photo == null) return
    val image = remember(photo) { runCatching { Base64.decode(photo).decodeToImageBitmap() }.getOrNull() }
    if (image != null) Image(image, stringResource(S.ExchangePhoto), Modifier.fillMaxWidth().heightIn(max = 240.dp),
        contentScale = ContentScale.Fit)
    else Text(stringResource(S.ExchangePhotoError), color = MaterialTheme.colorScheme.error)
}

@Composable
internal fun ListingPicker(photo: String?, enabled: Boolean = true, select: (String?) -> Unit) {
    val picker = remember { ListingMediaPicker() }
    var failed by remember { mutableStateOf(false) }
    picker.InitializeListingMediaPicker { bytes, video ->
        failed = video || !bytes.supportedPhoto()
        if (!failed) select(Base64.encode(bytes))
    }
    if (photo != null) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Box(Modifier.size(88.dp)) { ListingImage(photo) }
            Column(Modifier.weight(1f)) {
                Text(stringResource(S.ApMainPhoto), style = MaterialTheme.typography.titleSmall)
                TextButton(onClick = { select(null) }, enabled = enabled) { Text(stringResource(S.ExchangeRemove)) }
            }
        }
    }
    if (failed) Text(stringResource(S.ExchangePhotoError), color = MaterialTheme.colorScheme.error)
    OutlinedButton(onClick = picker::open, modifier = Modifier.fillMaxWidth(), enabled = enabled) { Text(stringResource(S.ExchangePick)) }
}

@Composable
internal fun ListingGallery(photos: List<String>) {
    if (photos.isEmpty()) return
    var current by rememberSaveable { mutableIntStateOf(0) }
    val index = current.coerceIn(photos.indices)
    ListingImage(photos[index])
    if (photos.size > 1) Row(horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = { current = index - 1 }, enabled = index > 0) { Text(stringResource(S.MarketRoutePrevious)) }
        Text(stringResource(S.AdGalleryPosition, (index + 1).toFaDigits(), photos.size.toFaDigits()))
        TextButton(onClick = { current = index + 1 }, enabled = index < photos.lastIndex) { Text(stringResource(S.MarketRouteNext)) }
    }
}

@Composable
internal fun ListingDraftGallery(photos: List<String>, enabled: Boolean, change: (List<String>) -> Unit) {
    var selected by rememberSaveable { mutableIntStateOf(0) }
    var full by remember { mutableStateOf(false) }
    val total = photos.sumOf { it.length }
    Text(stringResource(S.AdGalleryPosition, photos.size.toFaDigits(), 8.toFaDigits()),
        style = MaterialTheme.typography.titleSmall)
    if (photos.isNotEmpty()) {
        val index = selected.coerceIn(photos.indices)
        ListingImage(photos[index])
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(photos.size) { item ->
                FilterChip(index == item, { selected = item }, { Text((item + 1).toFaDigits()) }, enabled = enabled)
            }
        }
        TextButton(onClick = {
            change(photos.filterIndexed { item, _ -> item != index })
            selected = (index - 1).coerceAtLeast(0)
            full = false
        }, enabled = enabled) { Text(stringResource(S.ExchangeRemove)) }
    }
    if (photos.size < 8) ListingPicker(null, enabled) { photo ->
        if (photo != null) {
            full = total + photo.length > 16_777_216
            if (!full) {
                selected = photos.size
                change(photos + photo)
            }
        }
    }
    if (full) Text(stringResource(S.AdGalleryTooLarge), color = MaterialTheme.colorScheme.error)
}

@Composable
internal fun ListingStats(ad: Listing) {
    ExchangeCard {
        ExchangeMetric(S.ExchangeViews, ad.views.toFaDigits())
        ExchangeMetric(S.ExchangeOffers, ad.offers.toFaDigits())
        ExchangeMetric(S.ExchangeChat, ad.messages.toFaDigits())
        if (ad.week.size == 7) {
            val peak = ad.week.max().coerceAtLeast(1)
            Text(stringResource(S.ExchangeWeek), style = MaterialTheme.typography.labelLarge)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.Bottom) {
                ad.week.forEach { value ->
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(value.toFaDigits(), style = MaterialTheme.typography.labelSmall)
                        Box(Modifier.fillMaxWidth().height((2 + 52 * value.toFloat() / peak).dp)
                            .background(MaterialTheme.colorScheme.primary, MaterialTheme.shapes.small))
                    }
                }
            }
        }
    }
}

@Composable
internal fun ListingChat(session: ExchangeSession, ad: Listing, owner: Boolean, back: () -> Unit) {
    TextButton(enabled = !session.busy, onClick = back) { Text(stringResource(S.LegacyBack)) }
    Text(ad.title, style = MaterialTheme.typography.titleMedium)
    ExchangeLoad(session, { session.api.messages(ad.id) }) { records ->
        var messages by remember { mutableStateOf(records) }
        val buyers = messages.map { it.thread }.distinct()
        var selected by remember { mutableStateOf(buyers.firstOrNull()) }
        if (owner) LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(buyers) { id ->
                FilterChip(selected == id, { selected = id }, enabled = !session.busy, label = {
                    Text(stringResource(S.ExchangeBuyer) + " " + id.toFaDigits())
                })
            }
        }
        if (messages.isEmpty()) Text(stringResource(S.CapCommonEmpty))
        key(selected) {
            var body by remember { mutableStateOf("") }
            var offer by remember { mutableStateOf("") }
            var messageId by remember(body, offer) { mutableStateOf(exchangeKey()) }
            val visible = messages.filter { !owner || it.thread == selected }
            LazyColumn(Modifier.fillMaxWidth().imePadding(), verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp)) {
                items(visible, key = { it.id }) { message ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (message.sentByMe) Arrangement.Start else Arrangement.End) {
                        Column(Modifier.fillMaxWidth(0.84f).background(
                            if (message.sentByMe) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            MaterialTheme.shapes.medium).padding(12.dp)) {
                            Text(message.body)
                            message.offer?.let { Text(money(it), style = MaterialTheme.typography.titleSmall) }
                            Text(numericRun(message.at.take(16).replace('T', ' ')), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                if (ad.state == "ACTIVE" && (!owner || selected != null)) item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(body, { body = it.take(1000) }, Modifier.fillMaxWidth(),
                            enabled = !session.busy, label = { Text(stringResource(S.ExchangeMessage)) })
                        if (!owner) OutlinedTextField(offer, { if (it.all(Char::isDigit)) offer = it.take(15) },
                            Modifier.fillMaxWidth(), enabled = !session.busy, label = { Text(stringResource(S.ExchangeOffer)) })
                        Button(enabled = !session.busy && body.isNotBlank() && (offer.isEmpty() || offer.positiveNumber() != null),
                            onClick = {
                                val input = SendAdMessage(messageId, if (owner) selected else null, body, offer.positiveNumber())
                                session.execute({ session.api.send(ad.id, input) }) {
                                    messages = it
                                    body = ""
                                    offer = ""
                                    messageId = exchangeKey()
                                }
                            }) { Text(stringResource(S.ExchangeSend)) }
                    }
                }
            }
        }
    }
}
