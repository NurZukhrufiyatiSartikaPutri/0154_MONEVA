package com.example.moneva.ui.savings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.moneva.core.network.ApiResult
import com.example.moneva.core.network.DataRefreshBus
import com.example.moneva.core.util.CurrencyFormatter
import com.example.moneva.core.util.DateFormatter
import com.example.moneva.data.remote.dto.SavingsGoalDto
import com.example.moneva.data.repository.SavingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SavingsGoalsUiState(
    val isLoading: Boolean = true,
    val isSubmitting: Boolean = false,
    val filterLabel: String = "Semua", // Semua, Berjalan, Tercapai, Terlambat
    val searchQuery: String = "",
    val goals: List<SavingsGoalDto> = emptyList(),
    val errorMessage: String? = null,
    val message: String? = null,
    val formNameError: String? = null,
    val formTargetError: String? = null,
    val formInitialError: String? = null,
    val formDateError: String? = null,
    val formGeneralError: String? = null,
    val closeFormSignal: Int = 0
) {
    val filteredGoals: List<SavingsGoalDto>
        get() {
            val byStatus = when (filterLabel) {
                "Berjalan" -> goals.filter { it.status == "Berjalan" && !it.isOverdue && it.statusLabel != "Terlambat" }
                "Tercapai" -> goals.filter { it.status == "Tercapai" }
                "Terlambat" -> goals.filter { it.isOverdue || it.statusLabel == "Terlambat" }
                else -> goals
            }
            val q = searchQuery.trim().lowercase()
            return if (q.isEmpty()) byStatus else byStatus.filter { it.name.lowercase().contains(q) }
        }
}

class SavingsGoalsViewModel(
    private val savingsRepository: SavingsRepository,
    private val dataRefreshBus: DataRefreshBus
) : ViewModel() {

    private val _uiState = MutableStateFlow(SavingsGoalsUiState())
    val uiState: StateFlow<SavingsGoalsUiState> = _uiState.asStateFlow()

    init {
        loadGoals(initial = true)
        viewModelScope.launch {
            dataRefreshBus.events.collect { loadGoals(initial = false) }
        }
    }

    fun loadGoals(initial: Boolean = false) {
        viewModelScope.launch {
            _uiState.update {
                if (initial && it.goals.isEmpty()) {
                    it.copy(isLoading = true, errorMessage = null)
                } else {
                    it.copy(errorMessage = null)
                }
            }
            when (val result = savingsRepository.getGoals()) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isLoading = false, goals = result.data, errorMessage = null) }
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isLoading = false, errorMessage = result.message) }
                }
            }
        }
    }

    fun selectFilter(label: String) {
        _uiState.update { it.copy(filterLabel = label) }
    }

    fun onSearchChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun clearFormErrors() {
        _uiState.update {
            it.copy(
                formNameError = null,
                formTargetError = null,
                formInitialError = null,
                formDateError = null,
                formGeneralError = null
            )
        }
    }

    fun consumeMessage() {
        _uiState.update { it.copy(message = null) }
    }

    fun saveGoal(
        editingId: String?,
        name: String,
        targetAmountText: String,
        targetDate: String?,
        initialAmountText: String
    ) {
        val trimmedName = name.trim()
        val targetAmount = CurrencyFormatter.parseAmount(targetAmountText)
        val initialAmount = if (initialAmountText.trim().isEmpty()) {
            0.0
        } else {
            CurrencyFormatter.parseAmount(initialAmountText)
        }

        var nameErr: String? = null
        var targetErr: String? = null
        var initialErr: String? = null
        var dateErr: String? = null

        if (trimmedName.isEmpty()) nameErr = "Nama target wajib diisi"
        else if (trimmedName.length > 100) nameErr = "Nama maksimal 100 karakter"

        if (targetAmount == null || targetAmount <= 0) {
            targetErr = "Nominal target harus lebih dari 0"
        }

        if (editingId == null) {
            if (initialAmount == null) initialErr = "Jumlah awal harus berupa angka"
            else if (initialAmount < 0) initialErr = "Jumlah awal tidak boleh negatif"
        }

        val cleanedDate = targetDate?.trim()?.ifBlank { null }
        if (cleanedDate != null && !DateFormatter.isValidIsoDate(cleanedDate)) {
            dateErr = "Tanggal target tidak valid"
        }

        if (nameErr != null || targetErr != null || initialErr != null || dateErr != null) {
            _uiState.update {
                it.copy(
                    formNameError = nameErr,
                    formTargetError = targetErr,
                    formInitialError = initialErr,
                    formDateError = dateErr,
                    formGeneralError = null
                )
            }
            return
        }

        val validTarget = targetAmount ?: return
        val validInitial = initialAmount ?: 0.0

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSubmitting = true,
                    formNameError = null,
                    formTargetError = null,
                    formInitialError = null,
                    formDateError = null,
                    formGeneralError = null
                )
            }

            val result = if (editingId == null) {
                savingsRepository.createGoal(trimmedName, validTarget, cleanedDate, validInitial)
            } else {
                savingsRepository.updateGoal(editingId, trimmedName, validTarget, cleanedDate)
            }

            when (result) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            message = if (editingId == null) "Target tabungan berhasil dibuat" else "Target tabungan berhasil diperbarui",
                            closeFormSignal = it.closeFormSignal + 1
                        )
                    }
                    loadGoals(initial = false)
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            formNameError = result.fieldErrors["name"],
                            formTargetError = result.fieldErrors["targetAmount"],
                            formInitialError = result.fieldErrors["initialAmount"],
                            formDateError = result.fieldErrors["targetDate"],
                            formGeneralError = result.message
                        )
                    }
                }
            }
        }
    }

    fun deleteGoal(goal: SavingsGoalDto) {
        viewModelScope.launch {
            when (val result = savingsRepository.deleteGoal(goal.id)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(message = "Target tabungan beserta setorannya berhasil dihapus") }
                    loadGoals(initial = false)
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(message = result.message) }
                }
            }
        }
    }

    class Factory(
        private val savingsRepository: SavingsRepository,
        private val dataRefreshBus: DataRefreshBus
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SavingsGoalsViewModel(savingsRepository, dataRefreshBus) as T
        }
    }
}
