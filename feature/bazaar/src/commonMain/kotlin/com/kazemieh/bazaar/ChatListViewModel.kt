package com.kazemieh.bazaar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kazemieh.common.AppResult
import com.kazemieh.domain.interaction.Conversation
import com.kazemieh.domain.interaction.InteractionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ChatListViewModel(
    private val interaction: InteractionRepository,
    private val profile: com.kazemieh.domain.profile.ProfileRepository? = null,
) : ViewModel() {
    private val _state = MutableStateFlow<AppResult<List<Conversation>>>(AppResult.Loading)
    val state = _state.asStateFlow()

    private val _userId = MutableStateFlow<Long?>(null)
    val userId = _userId.asStateFlow()

    init {
        load()
        viewModelScope.launch {
            _userId.value = (profile?.getProfile() as? AppResult.Success)?.data?.id
        }
    }

    fun load() {
        viewModelScope.launch {
            _state.value = interaction.getConversations()
        }
    }
}
