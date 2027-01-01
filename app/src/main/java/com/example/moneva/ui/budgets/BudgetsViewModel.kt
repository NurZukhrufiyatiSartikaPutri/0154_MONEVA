package com.example.moneva.ui.budgets

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.moneva.core.network.ApiResult
import com.example.moneva.core.network.DataRefreshBus
import com.example.moneva.core.util.CurrencyFormatter
import com.example.moneva.core.util.DateFormatter
import com.example.moneva.data.remote.dto.BudgetDto
import com.example.moneva.data.remote.dto.CategoryDto
import com.example.moneva.data.repository.BudgetRepository
import com.example.moneva.data.repository.CategoryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BudgetsUiState(
    val selectedMonth: String = DateFormatter.currentMonthIso(),
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isSubmitting: Boolean = false,
    val searchQuery: String = "",
    val budgets: List<BudgetDto> = emptyList(),
    val expenseCategories: List<CategoryDto> = emptyList(),
    val errorMessage: String? = null,
    val message: String? = null,
    val formCategoryError: String? = null,
    val formCustomCategoryError: String? = null,
    val formLimitError: String? = null,
    val formThresholdError: String? = null,
    val formGeneralError: String? = null,
    val closeFormSignal: Int = 0
) {
    val filteredBudgets: List<BudgetDto>
        get() {
            val q = searchQuery.trim().lowercase()
            return if (q.isEmpty()) budgets else budgets.filter {
                it.category?.name.orEmpty().lowercase().contains(q)
            }
        }
}

class BudgetsViewModel(
    private val budgetRepository: BudgetRepository,
    private val categoryRepository: CategoryRepository,
    private val dataRefreshBus: DataRefreshBus
) : ViewModel() {

    private val _uiState = MutableStateFlow(BudgetsUiState())
    val uiState: StateFlow<BudgetsUiState> = _uiState.asStateFlow()

    init {
        loadExpenseCategories()
        loadBudgets(initial = true)
        viewModelScope.launch {
            dataRefreshBus.events.collect {
                loadExpenseCategories()
                loadBudgets(initial = false)
            }
        }
    }

    private fun loadExpenseCategories() {
        viewModelScope.launch {
            val result = categoryRepository.getCategories(type = "EXPENSE")
            if (result is ApiResult.Success) {
                _uiState.update { it.copy(expenseCategories = result.data) }
            }
        }
    }

    fun loadBudgets(initial: Boolean = false) {
        val month = _uiState.value.selectedMonth
        viewModelScope.launch {
            _uiState.update {
                if (initial && it.budgets.isEmpty()) {
                    it.copy(isLoading = true, isRefreshing = false, errorMessage = null)
                } else {
                    it.copy(isRefreshing = true, errorMessage = null)
                }
            }
            when (val result = budgetRepository.getBudgets(month)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            budgets = result.data.budgets,
                            errorMessage = null
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(isLoading = false, isRefreshing = false, errorMessage = result.message)
                    }
                }
            }
        }
    }

    fun previousMonth() {
        _uiState.update { it.copy(selectedMonth = DateFormatter.shiftMonth(it.selectedMonth, -1)) }
        loadBudgets(initial = false)
    }

    fun nextMonth() {
        _uiState.update { it.copy(selectedMonth = DateFormatter.shiftMonth(it.selectedMonth, 1)) }
        loadBudgets(initial = false)
    }

    fun jumpToCurrentMonth() {
        val current = DateFormatter.currentMonthIso()
        if (_uiState.value.selectedMonth != current) {
            _uiState.update { it.copy(selectedMonth = current) }
            loadBudgets(initial = false)
        }
    }

    fun onSearchChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun clearFormErrors() {
        _uiState.update {
            it.copy(
                formCategoryError = null,
                formCustomCategoryError = null,
                formLimitError = null,
                formThresholdError = null,
                formGeneralError = null
            )
        }
    }

    fun consumeMessage() {
        _uiState.update { it.copy(message = null) }
    }

    fun saveBudget(
        editingId: String?,
        category: CategoryDto?,
        customCategoryName: String,
        limitText: String,
        thresholdText: String
    ) {
        val limit = CurrencyFormatter.parseAmount(limitText)
        val threshold = thresholdText.trim().toIntOrNull()
        val isOtherSelected = editingId == null && category?.name?.trim().equals("Lainnya", ignoreCase = true)
        val trimmedCustom = if (isOtherSelected) customCategoryName.trim() else ""

        var catErr: String? = null
        var customCatErr: String? = null
        var limitErr: String? = null
        var thrErr: String? = null

        if (editingId == null && category == null) {
            catErr = "Kategori pengeluaran wajib dipilih"
        }
        if (trimmedCustom.length > 100) {
            customCatErr = "Nama kategori maksimal 100 karakter"
        }
        if (limit == null || limit <= 0) {
            limitErr = "Batas anggaran harus lebih dari 0"
        }
        if (threshold == null || threshold !in 1..100) {
            thrErr = "Ambang peringatan harus antara 1 sampai 100"
        }

        if (catErr != null || customCatErr != null || limitErr != null || thrErr != null) {
            _uiState.update {
                it.copy(
                    formCategoryError = catErr,
                    formCustomCategoryError = customCatErr,
                    formLimitError = limitErr,
                    formThresholdError = thrErr,
                    formGeneralError = null
                )
            }
            return
        }

        val validLimit = limit ?: return
        val validThreshold = threshold ?: return
        val month = _uiState.value.selectedMonth

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSubmitting = true,
                    formCategoryError = null,
                    formCustomCategoryError = null,
                    formLimitError = null,
                    formThresholdError = null,
                    formGeneralError = null
                )
            }

            val resolvedCategory: CategoryDto? = if (editingId == null && isOtherSelected && trimmedCustom.isNotEmpty()) {
                val existingSame = _uiState.value.expenseCategories.firstOrNull {
                    it.name.trim().equals(trimmedCustom, ignoreCase = true)
                }
                if (existingSame != null) {
                    existingSame
                } else {
                    when (val catResult = categoryRepository.createCategory(trimmedCustom, "EXPENSE")) {
                        is ApiResult.Success -> {
                            val created = catResult.data
                            _uiState.update { current ->
                                current.copy(expenseCategories = current.expenseCategories + created)
                            }
                            created
                        }
                        is ApiResult.Error -> {
                            _uiState.update {
                                it.copy(
                                    isSubmitting = false,
                                    formCustomCategoryError = catResult.fieldErrors["name"] ?: catResult.message,
                                    formGeneralError = catResult.message
                                )
                            }
                            return@launch
                        }
                    }
                }
            } else {
                category
            }

            val result = if (editingId == null) {
                budgetRepository.createBudget(resolvedCategory!!.id, validLimit, month, validThreshold)
            } else {
                budgetRepository.updateBudget(editingId, validLimit, validThreshold)
            }

            when (result) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            message = if (editingId == null) "Anggaran berhasil dibuat" else "Anggaran berhasil diperbarui",
                            closeFormSignal = it.closeFormSignal + 1
                        )
                    }
                    loadExpenseCategories()
                    loadBudgets(initial = false)
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            formCategoryError = result.fieldErrors["categoryId"],
                            formLimitError = result.fieldErrors["limitAmount"],
                            formThresholdError = result.fieldErrors["alertThreshold"],
                            formGeneralError = result.message
                        )
                    }
                }
            }
        }
    }

    fun deleteBudget(budget: BudgetDto) {
        viewModelScope.launch {
            when (val result = budgetRepository.deleteBudget(budget.id)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(message = "Anggaran berhasil dihapus") }
                    loadBudgets(initial = false)
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(message = result.message) }
                }
            }
        }
    }

    class Factory(
        private val budgetRepository: BudgetRepository,
        private val categoryRepository: CategoryRepository,
        private val dataRefreshBus: DataRefreshBus
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return BudgetsViewModel(budgetRepository, categoryRepository, dataRefreshBus) as T
        }
    }
}
