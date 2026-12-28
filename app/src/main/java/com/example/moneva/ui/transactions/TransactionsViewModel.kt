package com.example.moneva.ui.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.moneva.core.network.ApiResult
import com.example.moneva.core.network.DataRefreshBus
import com.example.moneva.core.util.DateFormatter
import com.example.moneva.data.remote.dto.BudgetAlertDto
import com.example.moneva.data.remote.dto.CategoryDto
import com.example.moneva.data.remote.dto.MoneySourceDto
import com.example.moneva.data.remote.dto.TransactionDto
import com.example.moneva.data.repository.CategoryRepository
import com.example.moneva.data.repository.SourceRepository
import com.example.moneva.data.repository.TransactionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class TransactionDatePreset(val label: String) {
    ALL("Semua Tanggal"),
    LAST_7_DAYS("7 Hari"),
    THIS_MONTH("Bulan Ini"),
    CUSTOM("Kustom")
}

data class TransactionsUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val items: List<TransactionDto> = emptyList(),
    val page: Int = 1,
    val totalPages: Int = 1,
    val totalItems: Int = 0,
    val searchQuery: String = "",
    val selectedType: String? = null, // null = Semua, INCOME, EXPENSE
    val selectedSource: MoneySourceDto? = null,
    val selectedCategory: CategoryDto? = null,
    val datePreset: TransactionDatePreset = TransactionDatePreset.ALL,
    val fromDate: String? = null,
    val toDate: String? = null,
    val availableSources: List<MoneySourceDto> = emptyList(),
    val availableCategories: List<CategoryDto> = emptyList(),
    val errorMessage: String? = null,
    val message: String? = null,
    val budgetAlert: BudgetAlertDto? = null
) {
    val hasActiveFilter: Boolean
        get() = selectedType != null ||
            selectedSource != null ||
            selectedCategory != null ||
            searchQuery.isNotBlank() ||
            datePreset != TransactionDatePreset.ALL ||
            fromDate != null ||
            toDate != null
}

class TransactionsViewModel(
    private val transactionRepository: TransactionRepository,
    private val sourceRepository: SourceRepository,
    private val categoryRepository: CategoryRepository,
    private val dataRefreshBus: DataRefreshBus
) : ViewModel() {

    private val _uiState = MutableStateFlow(TransactionsUiState())
    val uiState: StateFlow<TransactionsUiState> = _uiState.asStateFlow()

    init {
        loadFilterOptions()
        loadTransactions(resetPage = true)
        viewModelScope.launch {
            dataRefreshBus.events.collect {
                loadFilterOptions()
                loadTransactions(resetPage = true)
            }
        }
    }

    private fun loadFilterOptions() {
        viewModelScope.launch {
            val sourcesResult = sourceRepository.getSources(includeInactive = true)
            val categoriesResult = categoryRepository.getCategories()
            _uiState.update { state ->
                state.copy(
                    availableSources = (sourcesResult as? ApiResult.Success)?.data?.sources ?: state.availableSources,
                    availableCategories = (categoriesResult as? ApiResult.Success)?.data ?: state.availableCategories
                )
            }
        }
    }

    fun loadTransactions(resetPage: Boolean = true) {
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
                val result = transactionRepository.getTransactions(
                    from = state.fromDate,
                    to = state.toDate,
                    sourceId = state.selectedSource?.id,
                    categoryId = state.selectedCategory?.id,
                    type = state.selectedType,
                    search = state.searchQuery,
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

    fun onSearchChange(value: String) {
        _uiState.update { it.copy(searchQuery = value) }
    }

    fun applySearch() {
        loadTransactions(resetPage = true)
    }

    fun selectType(type: String?) {
        _uiState.update {
            val keepCat = it.selectedCategory?.takeIf { cat -> type == null || cat.type == type }
            it.copy(selectedType = type, selectedCategory = keepCat)
        }
        loadTransactions(resetPage = true)
    }

    fun selectSource(source: MoneySourceDto?) {
        _uiState.update { it.copy(selectedSource = source) }
        loadTransactions(resetPage = true)
    }

    fun selectCategory(category: CategoryDto?) {
        _uiState.update { it.copy(selectedCategory = category) }
        loadTransactions(resetPage = true)
    }

    fun selectDatePreset(preset: TransactionDatePreset) {
        val currentMonth = DateFormatter.currentMonthIso()
        _uiState.update { state ->
            when (preset) {
                TransactionDatePreset.ALL -> state.copy(
                    datePreset = preset,
                    fromDate = null,
                    toDate = null
                )
                TransactionDatePreset.LAST_7_DAYS -> state.copy(
                    datePreset = preset,
                    fromDate = DateFormatter.daysAgoIso(6),
                    toDate = DateFormatter.todayIso()
                )
                TransactionDatePreset.THIS_MONTH -> state.copy(
                    datePreset = preset,
                    fromDate = DateFormatter.firstOfMonthIso(currentMonth),
                    toDate = DateFormatter.lastOfMonthIso(currentMonth)
                )
                TransactionDatePreset.CUSTOM -> state.copy(
                    datePreset = preset,
                    fromDate = state.fromDate ?: DateFormatter.firstOfMonthIso(currentMonth),
                    toDate = state.toDate ?: DateFormatter.todayIso()
                )
            }
        }
        loadTransactions(resetPage = true)
    }

    fun applyCustomDateRange(from: String, to: String) {
        if (from > to) {
            _uiState.update { it.copy(message = "Tanggal awal tidak boleh setelah tanggal akhir") }
            return
        }
        _uiState.update {
            it.copy(
                datePreset = TransactionDatePreset.CUSTOM,
                fromDate = from,
                toDate = to
            )
        }
        loadTransactions(resetPage = true)
    }

    fun resetFilters() {
        _uiState.update {
            it.copy(
                searchQuery = "",
                selectedType = null,
                selectedSource = null,
                selectedCategory = null,
                datePreset = TransactionDatePreset.ALL,
                fromDate = null,
                toDate = null
            )
        }
        loadTransactions(resetPage = true)
    }

    fun cacheForEdit(item: TransactionDto) {
        transactionRepository.cacheTransaction(item)
    }

    fun deleteTransaction(item: TransactionDto) {
        viewModelScope.launch {
            when (val result = transactionRepository.deleteTransaction(item.id)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            message = "Transaksi berhasil dihapus",
                            budgetAlert = result.data.budgetAlert
                        )
                    }
                    loadTransactions(resetPage = true)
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

    fun dismissBudgetAlert() {
        _uiState.update { it.copy(budgetAlert = null) }
    }

    class Factory(
        private val transactionRepository: TransactionRepository,
        private val sourceRepository: SourceRepository,
        private val categoryRepository: CategoryRepository,
        private val dataRefreshBus: DataRefreshBus
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TransactionsViewModel(
                transactionRepository,
                sourceRepository,
                categoryRepository,
                dataRefreshBus
            ) as T
        }
    }
}
