package com.example.moneva.ui.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.moneva.core.network.ApiResult
import com.example.moneva.core.util.CurrencyFormatter
import com.example.moneva.core.util.DateFormatter
import com.example.moneva.data.remote.dto.BudgetAlertDto
import com.example.moneva.data.remote.dto.CategoryDto
import com.example.moneva.data.remote.dto.CreateTransactionRequest
import com.example.moneva.data.remote.dto.ErrorDetails
import com.example.moneva.data.remote.dto.MoneySourceDto
import com.example.moneva.data.remote.dto.UpdateTransactionRequest
import com.example.moneva.data.repository.CategoryRepository
import com.example.moneva.data.repository.SourceRepository
import com.example.moneva.data.repository.TransactionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OverdraftPrompt(
    val message: String,
    val details: ErrorDetails?
)

data class TransactionFormUiState(
    val isEdit: Boolean = false,
    val isLoadingOptions: Boolean = true,
    val isSubmitting: Boolean = false,
    val type: String = "EXPENSE",
    val amountText: String = "",
    val selectedSource: MoneySourceDto? = null,
    val selectedCategory: CategoryDto? = null,
    val customCategoryName: String = "",
    val trxDate: String = DateFormatter.todayIso(),
    val note: String = "",
    val sources: List<MoneySourceDto> = emptyList(),
    val allCategories: List<CategoryDto> = emptyList(),
    val amountError: String? = null,
    val sourceError: String? = null,
    val categoryError: String? = null,
    val customCategoryError: String? = null,
    val dateError: String? = null,
    val noteError: String? = null,
    val generalError: String? = null,
    val loadError: String? = null,
    val overdraftPrompt: OverdraftPrompt? = null,
    val budgetAlert: BudgetAlertDto? = null,
    val isSaved: Boolean = false
) {
    val filteredCategories: List<CategoryDto>
        get() = allCategories.filter { it.type == type }

    val isOtherCategorySelected: Boolean
        get() = selectedCategory?.name?.trim().equals("Lainnya", ignoreCase = true)
}

class TransactionFormViewModel(
    private val editingId: String?,
    private val transactionRepository: TransactionRepository,
    private val sourceRepository: SourceRepository,
    private val categoryRepository: CategoryRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(TransactionFormUiState(isEdit = editingId != null))
    val uiState: StateFlow<TransactionFormUiState> = _uiState.asStateFlow()

    init {
        loadOptions()
    }

    fun loadOptions() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingOptions = true, loadError = null) }
            val sourcesResult = sourceRepository.getSources(includeInactive = true)
            val categoriesResult = categoryRepository.getCategories()

            if (sourcesResult is ApiResult.Error) {
                _uiState.update { it.copy(isLoadingOptions = false, loadError = sourcesResult.message) }
                return@launch
            }
            if (categoriesResult is ApiResult.Error) {
                _uiState.update { it.copy(isLoadingOptions = false, loadError = categoriesResult.message) }
                return@launch
            }

            val allSources = (sourcesResult as ApiResult.Success).data.sources
            val activeSources = allSources.filter { it.isActive }
            val allCategories = (categoriesResult as ApiResult.Success).data
            val existing = editingId?.let { transactionRepository.getCachedTransaction(it) }

            if (existing != null) {
                val chosenSource = allSources.find { it.id == existing.sourceId }
                val sourceList = if (chosenSource != null && !chosenSource.isActive) {
                    activeSources + chosenSource
                } else {
                    activeSources
                }
                val chosenCategory = allCategories.find { it.id == existing.categoryId }
                _uiState.update {
                    it.copy(
                        isLoadingOptions = false,
                        type = existing.type,
                        amountText = CurrencyFormatter.formatInputNumber(existing.amount),
                        selectedSource = chosenSource,
                        selectedCategory = chosenCategory,
                        trxDate = existing.trxDate.ifBlank { DateFormatter.todayIso() },
                        note = existing.note.orEmpty(),
                        sources = sourceList,
                        allCategories = allCategories
                    )
                }
            } else {
                _uiState.update {
                    val defaultSource = activeSources.firstOrNull()
                    val defaultCategory = allCategories.firstOrNull { c -> c.type == it.type }
                    it.copy(
                        isLoadingOptions = false,
                        sources = activeSources,
                        allCategories = allCategories,
                        selectedSource = it.selectedSource ?: defaultSource,
                        selectedCategory = it.selectedCategory ?: defaultCategory
                    )
                }
            }
        }
    }

    fun onTypeChange(newType: String) {
        _uiState.update { state ->
            val nextCategory = state.allCategories.firstOrNull { it.type == newType }
            val keepsSelection = state.selectedCategory?.type == newType
            val resolvedCategory = if (keepsSelection) state.selectedCategory else nextCategory
            state.copy(
                type = newType,
                selectedCategory = resolvedCategory,
                customCategoryName = if (keepsSelection) state.customCategoryName else "",
                categoryError = null,
                customCategoryError = null,
                generalError = null
            )
        }
    }

    fun onAmountChange(value: String) {
        _uiState.update {
            it.copy(
                amountText = CurrencyFormatter.sanitizeMoneyInput(value),
                amountError = null,
                generalError = null
            )
        }
    }

    fun onSourceSelect(source: MoneySourceDto) {
        _uiState.update { it.copy(selectedSource = source, sourceError = null, generalError = null) }
    }

    fun onCategorySelect(category: CategoryDto) {
        val isOther = category.name.trim().equals("Lainnya", ignoreCase = true)
        _uiState.update {
            it.copy(
                selectedCategory = category,
                customCategoryName = if (isOther) it.customCategoryName else "",
                categoryError = null,
                customCategoryError = null,
                generalError = null
            )
        }
    }

    fun onCustomCategoryNameChange(value: String) {
        _uiState.update {
            it.copy(
                customCategoryName = value,
                customCategoryError = null,
                generalError = null
            )
        }
    }

    fun onDateChange(dateIso: String) {
        _uiState.update { it.copy(trxDate = dateIso, dateError = null, generalError = null) }
    }

    fun onNoteChange(value: String) {
        _uiState.update { it.copy(note = value, noteError = null, generalError = null) }
    }

    fun dismissOverdraftPrompt() {
        _uiState.update { it.copy(overdraftPrompt = null) }
    }

    fun confirmOverdraftAndSubmit() {
        _uiState.update { it.copy(overdraftPrompt = null) }
        submit(confirmOverdraft = true)
    }

    fun finishAfterBudgetAlert() {
        _uiState.update { it.copy(budgetAlert = null, isSaved = true) }
    }

    fun submit(confirmOverdraft: Boolean = false) {
        val state = _uiState.value
        val amount = CurrencyFormatter.parseAmount(state.amountText)

        var amountError: String? = null
        var sourceError: String? = null
        var categoryError: String? = null
        var customCategoryError: String? = null
        var dateError: String? = null
        var noteError: String? = null
        val trimmedCustomCategory = if (state.isOtherCategorySelected) {
            state.customCategoryName.trim()
        } else {
            ""
        }

        if (amount == null) {
            amountError = "Nominal harus berupa angka"
        } else if (amount <= 0) {
            amountError = "Nominal harus lebih dari 0"
        }

        if (state.selectedSource == null) {
            sourceError = "Sumber uang wajib dipilih"
        }
        if (state.selectedCategory == null) {
            categoryError = "Kategori wajib dipilih"
        }
        if (trimmedCustomCategory.length > 100) {
            customCategoryError = "Nama kategori maksimal 100 karakter"
        }
        if (!DateFormatter.isValidIsoDate(state.trxDate)) {
            dateError = "Tanggal tidak valid (YYYY-MM-DD)"
        }
        if (state.note.trim().length > 255) {
            noteError = "Catatan maksimal 255 karakter"
        }

        if (
            amountError != null ||
            sourceError != null ||
            categoryError != null ||
            customCategoryError != null ||
            dateError != null ||
            noteError != null
        ) {
            _uiState.update {
                it.copy(
                    amountError = amountError,
                    sourceError = sourceError,
                    categoryError = categoryError,
                    customCategoryError = customCategoryError,
                    dateError = dateError,
                    noteError = noteError,
                    generalError = null
                )
            }
            return
        }

        val validAmount = amount ?: return
        val validSource = state.selectedSource ?: return
        val initialCategory = state.selectedCategory ?: return
        val noteValue = state.note.trim().ifBlank { null }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, generalError = null, customCategoryError = null) }

            val resolvedCategory: CategoryDto = if (state.isOtherCategorySelected && trimmedCustomCategory.isNotEmpty()) {
                val existingSame = state.filteredCategories.firstOrNull {
                    it.name.trim().equals(trimmedCustomCategory, ignoreCase = true)
                }
                if (existingSame != null) {
                    _uiState.update { it.copy(selectedCategory = existingSame, customCategoryName = "") }
                    existingSame
                } else {
                    when (val catResult = categoryRepository.createCategory(trimmedCustomCategory, state.type)) {
                        is ApiResult.Success -> {
                            val created = catResult.data
                            _uiState.update { current ->
                                current.copy(
                                    allCategories = current.allCategories + created,
                                    selectedCategory = created,
                                    customCategoryName = ""
                                )
                            }
                            created
                        }
                        is ApiResult.Error -> {
                            _uiState.update {
                                it.copy(
                                    isSubmitting = false,
                                    customCategoryError = catResult.fieldErrors["name"] ?: catResult.message,
                                    generalError = catResult.message
                                )
                            }
                            return@launch
                        }
                    }
                }
            } else {
                initialCategory
            }

            val result = if (editingId == null) {
                transactionRepository.createTransaction(
                    CreateTransactionRequest(
                        type = state.type,
                        amount = validAmount,
                        sourceId = validSource.id,
                        categoryId = resolvedCategory.id,
                        trxDate = state.trxDate,
                        note = noteValue,
                        confirmOverdraft = if (confirmOverdraft) true else null
                    )
                )
            } else {
                transactionRepository.updateTransaction(
                    editingId,
                    UpdateTransactionRequest(
                        type = state.type,
                        amount = validAmount,
                        sourceId = validSource.id,
                        categoryId = resolvedCategory.id,
                        trxDate = state.trxDate,
                        note = noteValue,
                        confirmOverdraft = if (confirmOverdraft) true else null
                    )
                )
            }

            when (result) {
                is ApiResult.Success -> {
                    val alert = result.data.budgetAlert
                    _uiState.update {
                        if (alert != null) {
                            it.copy(isSubmitting = false, budgetAlert = alert)
                        } else {
                            it.copy(isSubmitting = false, isSaved = true)
                        }
                    }
                }
                is ApiResult.Error -> {
                    if (result.statusCode == 409 && result.code == "INSUFFICIENT_BALANCE") {
                        _uiState.update {
                            it.copy(
                                isSubmitting = false,
                                overdraftPrompt = OverdraftPrompt(result.message, result.details)
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                isSubmitting = false,
                                amountError = result.fieldErrors["amount"],
                                sourceError = result.fieldErrors["sourceId"],
                                categoryError = result.fieldErrors["categoryId"],
                                dateError = result.fieldErrors["trxDate"],
                                noteError = result.fieldErrors["note"],
                                generalError = result.message
                            )
                        }
                    }
                }
            }
        }
    }

    class Factory(
        private val editingId: String?,
        private val transactionRepository: TransactionRepository,
        private val sourceRepository: SourceRepository,
        private val categoryRepository: CategoryRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TransactionFormViewModel(
                editingId,
                transactionRepository,
                sourceRepository,
                categoryRepository
            ) as T
        }
    }
}
