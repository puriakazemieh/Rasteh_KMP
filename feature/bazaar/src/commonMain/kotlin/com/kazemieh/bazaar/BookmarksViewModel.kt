package com.kazemieh.bazaar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kazemieh.common.AppResult
import com.kazemieh.domain.interaction.Bookmark
import com.kazemieh.domain.interaction.InteractionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class BookmarksViewModel(
    private val interaction: InteractionRepository,
) : ViewModel() {
    private val _state = MutableStateFlow<AppResult<List<Bookmark>>>(AppResult.Loading)
    val state = _state.asStateFlow()

    private var loading: kotlinx.coroutines.Job? = null
    private val removing = mutableSetOf<Long>()

    init {
        viewModelScope.launch { interaction.bookmarkChanges.collect { load() } }
        load()
    }

    fun load() {
        loading?.cancel()
        if (_state.value !is AppResult.Success) _state.value = AppResult.Loading
        loading = viewModelScope.launch { _state.value = interaction.getBookmarks() }
    }

    fun remove(id: Long) {
        if (!removing.add(id)) return
        viewModelScope.launch {
            try {
                when (val result = interaction.removeBookmark(id)) {
                    is AppResult.Success -> {
                        val current = _state.value as? AppResult.Success ?: return@launch
                        _state.value = AppResult.Success(current.data.filterNot { it.id == id })
                    }
                    is AppResult.Error -> _state.value = result
                    AppResult.Loading -> Unit
                }
            } finally {
                removing.remove(id)
            }
        }
    }
}
