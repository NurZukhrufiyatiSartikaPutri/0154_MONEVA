package com.example.moneva.ui.transfers

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.moneva.core.network.ApiResult
import com.example.moneva.core.network.DataRefreshBus
import com.example.moneva.data.remote.dto.MoneySourceDto
import com.example.moneva.data.remote.dto.TransferDto
import com.example.moneva.data.repository.SourceRepository
import com.example.moneva.data.repository.TransferRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TransfersUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val items: List<TransferDto> = emptyList(),
    val page: Int = 1,
    val totalPages: Int = 1,
    val totalItems: Int = 0,
    val searchQuery: String = "",
    val selectedSource: MoneySourceDto? = null,
    val availableSources: List<MoneySourceDto> = emptyList(),
    val errorMessage: String? = null,
    val message: String? = null
) {
    val filteredItems: List<TransferDto>
        get() {
            val q = searchQuery.trim().lowercase()
            if (q.isEmpty()) return items
            return items.filter { trf ->
                trf.fromSource?.name.orEmpty().lowercase().contains(q) ||
                    trf.toSource?.name.orEmpty().lowercase().contains(q) ||
                    trf.note.orEmpty().lowercase().contains(q)
            }
        }
}

class TransfersViewModel(
    private val transferRepository: TransferRepository,
    private val sourceRepository: SourceRepository,
    private val dataRefreshBus: DataRefreshBus
) : ViewModel() {

    private val _uiState = MutableStateFlow(TransfersUiState())
    val uiState: StateFlow<TransfersUiState> = _uiState.asStateFlow()

    init {
        loadSources()
        loadTransfers(resetPage = true)
        viewModelScope.launch {
            dataRefreshBus.events.collect {
                loadSources()
                loadTransfers(resetPage = true)
            }
        }
    }

    private fun loadSources() {
        viewModelScope.launch {
            val result = sourceRepository.getSources(includeInactive = true)
            if (result is ApiResult.Success) {
                _uiState.update { it.copy(availableSources = result.data.sources) }
            }
        }
    }

    fun loadTransfers(resetPage: Boolean = true) {
        val state = _uiState.value
        val targetPage = if (resetPage) 1 else state.page + 1

        viewModelScope.launch {
            _uiState.update {
                if (resetPage) {
                    it.copy(
                        isLoading = it.items.isEmpty(),
                        isRefreshing = it.items.isNotEmpty(),
                        errorMessage = null
                    )
                } else {
                    it.copy(isLoadingMore = true, errorMessage = null)
                }
            }
            when (
                val result = transferRepository.getTransfers(
                    sourceId = state.selectedSource?.id,
                    page = targetPage,
                    limit = 20
                )
            ) {
                is ApiResult.Success -> {
                    val pageData = result.data
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            isLoadingMore = false,
                            items = if (resetPage) pageData.items else it.items + pageData.items,
                            page = pageData.pagination.page,
                            totalPages = pageData.pagination.totalPages.coerceAtLeast(1),
                            totalItems = pageData.pagination.totalItems,
                            errorMessage = null
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            isLoadingMore = false,
                            errorMessage = result.message
                        )
                    }
                }
            }
        }
    }

    fun selectSource(source: MoneySourceDto?) {
        _uiState.update { it.copy(selectedSource = source) }
        loadTransfers(resetPage = true)
    }

    fun onSearchChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun cacheForEdit(item: TransferDto) {
        transferRepository.cacheTransfer(item)
    }

    fun deleteTransfer(item: TransferDto) {
        viewModelScope.launch {
            when (val result = transferRepository.deleteTransfer(item.id)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(message = "Transfer berhasil dihapus") }
                    loadTransfers(resetPage = true)
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(message = result.message) }
                }
            }
        }
    }

    fun consumeMessage() {
        _uiState.update { it.copy(message = null) }
    }

    class Factory(
        private val transferRepository: TransferRepository,
        private val sourceRepository: SourceRepository,
        private val dataRefreshBus: DataRefreshBus
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TransfersViewModel(transferRepository, sourceRepository, dataRefreshBus) as T
        }
    }
}
