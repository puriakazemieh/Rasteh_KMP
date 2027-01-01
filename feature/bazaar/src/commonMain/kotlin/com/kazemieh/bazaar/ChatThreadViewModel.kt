package com.kazemieh.bazaar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kazemieh.common.AppResult
import com.kazemieh.designsystem.Resources
import com.kazemieh.domain.interaction.InteractionRepository
import com.kazemieh.domain.marketplace.MarketplaceRepository
import com.kazemieh.domain.marketplace.Product
import com.kazemieh.domain.interaction.Message
import com.kazemieh.domain.profile.ProfileRepository
import com.kazemieh.domain.safety.ChatSafetyRepository
import com.kazemieh.domain.trust.TrustRepository
import com.kazemieh.domain.trust.ReportTargetType
import com.kazemieh.domain.trust.ReportReason
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString

data class ChatThreadState(
    val messages: AppResult<List<Message>> = AppResult.Loading,
    val input: String = "",
    val photo: String? = null,
    val photoRequestId: String? = null,
    val lastProductId: Long? = null,
    val canLoadOlder: Boolean = false,
    val loadingOlder: Boolean = false,
    val sendFailed: Boolean = false,
    val sending: Boolean = false,
    val conversationId: Long = 0,
    val shopId: Long = 0,
    val myUserId: Long = 0,
    val product: Product? = null,
    val offering: Boolean = false,
    val safetyBusy: Boolean = false,
    val safetyResult: String? = null,
)

class ChatThreadViewModel(
    private val market: MarketplaceRepository,
    private val interaction: InteractionRepository,
    private val profileRepository: ProfileRepository,
    private val safety: ChatSafetyRepository,
    private val trust: TrustRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(ChatThreadState())
    val state = _state.asStateFlow()

    private var started = false

    init {
        viewModelScope.launch {
            val res = profileRepository.getProfile()
            if (res is AppResult.Success) _state.update { it.copy(myUserId = res.data.id) }
        }
    }

    /** یا conversationId مستقیم، یا shopId برای ساخت/گرفتنِ گفت‌وگو. */
    fun start(conversationId: Long, shopId: Long) {
        val sameConvo = conversationId > 0 && _state.value.conversationId == conversationId
        val sameShop = shopId > 0 && conversationId <= 0 && _state.value.shopId == shopId
        if (started && (sameConvo || sameShop) && _state.value.messages !is AppResult.Error) return
        started = true
        nextPage = 1
        _state.update {
            it.copy(
                messages = AppResult.Loading,
                safetyResult = null,
                safetyBusy = false,
                input = if (sameConvo || sameShop) it.input else "",
                photo = if (sameConvo || sameShop) it.photo else null,
                photoRequestId = if (sameConvo || sameShop) it.photoRequestId else null,
                lastProductId = if (sameConvo || sameShop) it.lastProductId else null,
                canLoadOlder = false,
                loadingOlder = false,
                sendFailed = false,
                sending = false,
                conversationId = if (conversationId > 0) conversationId else 0,
                shopId = if (shopId > 0) shopId else 0,
            )
        }
        if (conversationId > 0) {
            viewModelScope.launch {
                val conversation = (interaction.getConversation(conversationId) as? AppResult.Success)?.data
                if (conversation != null) _state.update {
                    if (it.conversationId != conversationId) it else it.copy(
                        shopId = conversation.shopId ?: 0, lastProductId = conversation.lastProductId,
                    )
                }
            }
            loadMessages()
        } else if (shopId > 0) {
            viewModelScope.launch {
                when (val res = interaction.startConversation(shopId)) {
                    is AppResult.Success -> {
                        _state.update { it.copy(conversationId = res.data.id, shopId = res.data.shopId ?: shopId) }
                        loadMessages()
                    }
                    else -> _state.update { it.copy(messages = AppResult.Error(getString(Resources.String.VmChatStartFailed))) }
                }
            }
        }
    }

    suspend fun resolveProduct(id: Long?, shopId: Long) {
        _state.update { it.copy(product = null) }
        if (id == null || shopId <= 0) return
        val item = (market.getProduct(id) as? AppResult.Success)?.data ?: return
        if (item.id != id || item.shopId != shopId || !item.active) return
        _state.update { if (it.shopId == shopId) it.copy(product = item) else it }
    }

    fun offer(amount: Double, message: String?) {
        val thread = _state.value
        val product = thread.product ?: return
        if (!product.acceptsOffers || thread.offering || thread.shopId != product.shopId ||
            thread.conversationId <= 0 || !amount.isFinite() || amount <= 0) return
        _state.update { it.copy(offering = true) }
        viewModelScope.launch {
            val result = interaction.createOffer(thread.shopId, product.id, amount, message)
            val notice = getString(if (result is AppResult.Success) Resources.String.VmOfferSubmitted else Resources.String.VmOfferFailed)
            _state.update {
                it.copy(offering = false, safetyResult = if (it.conversationId == thread.conversationId) notice else it.safetyResult)
            }
        }
    }

    fun onInput(value: String) = _state.update {
        if (it.sending || value.length > 2000) it else it.copy(
            input = value, photoRequestId = if (value.trim() == it.input.trim()) it.photoRequestId else null,
            sendFailed = false,
        )
    }

    fun attach(photo: String?) = _state.update {
        if (it.sending) it else it.copy(photo = photo, photoRequestId = null, sendFailed = false)
    }

    suspend fun photo(conversationId: Long, messageId: Long): AppResult<String> {
        if (_state.value.conversationId != conversationId) return AppResult.Error("conversation")
        return interaction.getPhoto(conversationId, messageId)
    }

    private var nextPage = 1

    fun loadOlder() {
        val current = _state.value
        if (!current.canLoadOlder || current.loadingOlder) return
        _state.update { it.copy(loadingOlder = true) }
        viewModelScope.launch {
            val page = interaction.getLatestMessages(current.conversationId, nextPage)
            if (_state.value.conversationId != current.conversationId) return@launch
            if (page is AppResult.Success) {
                nextPage++
                _state.update {
                    val loaded = (it.messages as? AppResult.Success)?.data.orEmpty()
                    it.copy(messages = AppResult.Success((page.data + loaded).distinctBy(Message::id)),
                        canLoadOlder = page.data.size == 50, loadingOlder = false)
                }
            } else {
                val error = getString(Resources.String.CtLoadError)
                _state.update {
                    if (it.conversationId != current.conversationId) it else it.copy(
                        loadingOlder = false, safetyResult = error,
                    )
                }
            }
        }
    }

    fun refresh() = loadMessages()

    private fun loadMessages() {
        val id = _state.value.conversationId
        if (id <= 0) return
        viewModelScope.launch {
            val result = interaction.getLatestMessages(id, 0)
            _state.update {
                if (it.conversationId != id) it
                else if (result is AppResult.Success) {
                    val loaded = (it.messages as? AppResult.Success)?.data.orEmpty()
                    it.copy(messages = AppResult.Success((loaded + result.data).distinctBy(Message::id).sortedBy(Message::id)),
                        canLoadOlder = if (loaded.isEmpty()) result.data.size == 50 else it.canLoadOlder)
                } else if (it.messages is AppResult.Success) it else it.copy(messages = result)
            }
        }
    }

    fun clearSafetyResult() = _state.update { it.copy(safetyResult = null) }

    fun moderate(messageId: Long, report: String?) {
        val current = _state.value
        if (current.safetyBusy || current.myUserId <= 0 || current.conversationId <= 0) return
        val message = (current.messages as? AppResult.Success)?.data?.singleOrNull { it.id == messageId } ?: return
        if (message.senderUserId <= 0 || message.senderUserId == current.myUserId) return
        if (message.conversationId != null && message.conversationId != current.conversationId) return
        if (report != null && report.isBlank()) return
        _state.update { it.copy(safetyBusy = true) }
        viewModelScope.launch {
            val result = if (report == null) {
                safety.blockUser(message.senderUserId)
            } else {
                trust.submitReport(
                    ReportTargetType.USER, message.senderUserId.toString(), ReportReason.OTHER,
                    "conversation=${current.conversationId} message=$messageId " + report.trim(),
                )
            }
            val notice = getString(when {
                result !is AppResult.Success -> Resources.String.UnknownError
                report == null -> Resources.String.ChatBlocked
                else -> Resources.String.VmReportSubmitted
            })
            _state.update {
                if (it.conversationId == current.conversationId) it.copy(safetyBusy = false, safetyResult = notice) else it
            }
        }
    }

    fun send() {
        val draft = _state.value
        val body = draft.input.trim()
        val id = draft.conversationId
        if ((body.isEmpty() && draft.photo == null) || id <= 0 || draft.sending) return
        val key = draft.photo?.let { draft.photoRequestId ?: exchangeKey() }
        _state.update { it.copy(sending = true, sendFailed = false, photoRequestId = key) }
        viewModelScope.launch {
            val result = if (draft.photo != null && key != null) interaction.sendPhoto(id, body, draft.photo, key)
                else interaction.sendMessage(id, body)
            val sent = result is AppResult.Success
            _state.update {
                if (it.conversationId != id) it else it.copy(
                    sending = false, sendFailed = !sent,
                    input = if (sent) "" else it.input,
                    photo = if (sent) null else it.photo,
                    photoRequestId = if (sent) null else it.photoRequestId,
                )
            }
            if (sent && _state.value.conversationId == id) loadMessages()
        }
    }
}
