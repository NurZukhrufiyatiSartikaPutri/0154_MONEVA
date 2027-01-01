package com.example.moneva.ui.categories

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.moneva.core.network.ApiResult
import com.example.moneva.core.network.DataRefreshBus
import com.example.moneva.data.remote.dto.CategoryDto
import com.example.moneva.data.repository.CategoryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CategoryInUsePrompt(
    val category: CategoryDto,
    val transactionCount: Int,
    val budgetCount: Int,
    val message: String
)

enum class CategorySourceFilter {
    ALL,
    CUSTOM,
    DEFAULT
}

data class CategoriesUiState(
    val isLoading: Boolean = true,
    val isSubmitting: Boolean = false,
    val searchQuery: String = "",
    val sourceFilter: CategorySourceFilter = CategorySourceFilter.ALL,
    val expenseCategories: List<CategoryDto> = emptyList(),
    val incomeCategories: List<CategoryDto> = emptyList(),
    val errorMessage: String? = null,
    val message: String? = null,
    val formNameError: String? = null,
    val formGeneralError: String? = null,
    val closeFormSignal: Int = 0,
    val inUsePrompt: CategoryInUsePrompt? = null
) {
    val filteredExpenseCategories: List<CategoryDto>
        get() = applyFilters(expenseCategories)

    val filteredIncomeCategories: List<CategoryDto>
        get() = applyFilters(incomeCategories)

    private fun applyFilters(items: List<CategoryDto>): List<CategoryDto> {
        val bySource = when (sourceFilter) {
            CategorySourceFilter.ALL -> items
            CategorySourceFilter.CUSTOM -> items.filter { !it.isDefault }
            CategorySourceFilter.DEFAULT -> items.filter { it.isDefault }
        }
        val q = searchQuery.trim().lowercase()
        return if (q.isEmpty()) bySource else bySource.filter { it.name.lowercase().contains(q) }
    }
}

class CategoriesViewModel(
    private val categoryRepository: CategoryRepository,
    private val dataRefreshBus: DataRefreshBus
) : ViewModel() {

    private val _uiState = MutableStateFlow(CategoriesUiState())
    val uiState: StateFlow<CategoriesUiState> = _uiState.asStateFlow()

    init {
        loadCategories(initial = true)
        viewModelScope.launch {
            dataRefreshBus.events.collect { loadCategories(initial = false) }
        }
    }

    fun loadCategories(initial: Boolean = false) {
        viewModelScope.launch {
            _uiState.update {
                if (initial && it.expenseCategories.isEmpty() && it.incomeCategories.isEmpty()) {
                    it.copy(isLoading = true, errorMessage = null)
                } else {
                    it.copy(errorMessage = null)
                }
            }
            when (val result = categoryRepository.getCategories()) {
                is ApiResult.Success -> {
                    val all = result.data
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            expenseCategories = all.filter { c -> c.type == "EXPENSE" },
                            incomeCategories = all.filter { c -> c.type == "INCOME" },
                            errorMessage = null
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isLoading = false, errorMessage = result.message) }
                }
            }
        }
    }

    fun onSearchChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun selectSourceFilter(filter: CategorySourceFilter) {
        _uiState.update { it.copy(sourceFilter = filter) }
    }

    fun clearFormErrors() {
        _uiState.update { it.copy(formNameError = null, formGeneralError = null) }
    }

    fun consumeMessage() {
        _uiState.update { it.copy(message = null) }
    }

    fun dismissInUsePrompt() {
        _uiState.update { it.copy(inUsePrompt = null) }
    }

    fun saveCategory(editingId: String?, name: String, type: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) {
            _uiState.update { it.copy(formNameError = "Nama kategori wajib diisi", formGeneralError = null) }
            return
        }
        if (trimmed.length > 100) {
            _uiState.update { it.copy(formNameError = "Nama maksimal 100 karakter", formGeneralError = null) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, formNameError = null, formGeneralError = null) }
            val result = if (editingId == null) {
                categoryRepository.createCategory(trimmed, type)
            } else {
                categoryRepository.updateCategory(editingId, trimmed)
            }

            when (result) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            message = if (editingId == null) "Kategori berhasil ditambahkan" else "Kategori berhasil diperbarui",
                            closeFormSignal = it.closeFormSignal + 1
                        )
                    }
                    loadCategories(initial = false)
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            formNameError = result.fieldErrors["name"],
                            formGeneralError = result.message
                        )
                    }
                }
            }
        }
    }

    fun deleteCategory(category: CategoryDto, moveToCategoryId: String? = null) {
        viewModelScope.launch {
            when (val result = categoryRepository.deleteCategory(category.id, moveToCategoryId)) {
                is ApiResult.Success -> {
                    val data = result.data
                    val moved = data.movedTransactions > 0 || data.movedBudgets > 0
                    val msg = if (moved) {
                        "Kategori dihapus dan ${data.movedTransactions} transaksi serta ${data.movedBudgets} anggaran dipindahkan"
                    } else {
                        "Kategori berhasil dihapus"
                    }
                    _uiState.update { it.copy(inUsePrompt = null, message = msg) }
                    loadCategories(initial = false)
                }
                is ApiResult.Error -> {
                    if (result.statusCode == 409 && result.code == "CATEGORY_IN_USE" && moveToCategoryId == null) {
                        _uiState.update {
                            it.copy(
                                inUsePrompt = CategoryInUsePrompt(
                                    category = category,
                                    transactionCount = result.details?.transactionCount ?: 0,
                                    budgetCount = result.details?.budgetCount ?: 0,
                                    message = result.message
                                )
                            )
                        }
                    } else {
                        _uiState.update { it.copy(inUsePrompt = null, message = result.message) }
                    }
                }
            }
        }
    }

    class Factory(
        private val categoryRepository: CategoryRepository,
        private val dataRefreshBus: DataRefreshBus
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CategoriesViewModel(categoryRepository, dataRefreshBus) as T
        }
    }
}
