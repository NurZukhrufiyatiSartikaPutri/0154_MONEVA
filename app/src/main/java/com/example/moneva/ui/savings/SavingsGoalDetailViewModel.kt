package com.example.moneva.ui.savings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.moneva.core.network.ApiResult
import com.example.moneva.core.network.DataRefreshBus
import com.example.moneva.core.util.CurrencyFormatter
import com.example.moneva.core.util.DateFormatter
import com.example.moneva.data.remote.dto.SavingsContributionDto
import com.example.moneva.data.remote.dto.SavingsGoalDetailDto
import com.example.moneva.data.repository.SavingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SavingsGoalDetailUiState(
    val isLoading: Boolean = true,
    val isSubmitting: Boolean = false,
    val detail: SavingsGoalDetailDto? = null,
    val errorMessage: String? = null,
    val message: String? = null,
    val contribAmountError: String? = null,
    val contribDateError: String? = null,
    val contribNoteError: String? = null,
    val contribGeneralError: String? = null,
    val closeContribFormSignal: Int = 0,
    val goalNameError: String? = null,
    val goalTargetError: String? = null,
    val goalDateError: String? = null,
    val goalGeneralError: String? = null,
    val closeGoalFormSignal: Int = 0,
    val isGoalDeleted: Boolean = false
)

class SavingsGoalDetailViewModel(
    private val goalId: String,
    private val savingsRepository: SavingsRepository,
    private val dataRefreshBus: DataRefreshBus
) : ViewModel() {

    private val _uiState = MutableStateFlow(SavingsGoalDetailUiState())
    val uiState: StateFlow<SavingsGoalDetailUiState> = _uiState.asStateFlow()

    init {
        loadDetail(initial = true)
        viewModelScope.launch {
            dataRefreshBus.events.collect {
                if (!_uiState.value.isGoalDeleted) loadDetail(initial = false)
            }
        }
    }

    fun loadDetail(initial: Boolean = false) {
        viewModelScope.launch {
            _uiState.update {
                if (initial && it.detail == null) it.copy(isLoading = true, errorMessage = null)
                else it.copy(errorMessage = null)
            }
            when (val result = savingsRepository.getGoalDetail(goalId)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isLoading = false, detail = result.data, errorMessage = null) }
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isLoading = false, errorMessage = result.message) }
                }
            }
        }
    }

    fun clearContribErrors() {
        _uiState.update {
            it.copy(
                contribAmountError = null,
                contribDateError = null,
                contribNoteError = null,
                contribGeneralError = null
            )
        }
    }

    fun clearGoalErrors() {
        _uiState.update {
            it.copy(
                goalNameError = null,
                goalTargetError = null,
                goalDateError = null,
                goalGeneralError = null
            )
        }
    }

    fun consumeMessage() {
        _uiState.update { it.copy(message = null) }
    }

    fun saveContribution(
        editingId: String?,
        amountText: String,
        dateIso: String,
        note: String
    ) {
        val amount = CurrencyFormatter.parseAmount(amountText)
        var amountErr: String? = null
        var dateErr: String? = null
        var noteErr: String? = null

        if (amount == null || amount <= 0) amountErr = "Nominal setoran harus lebih dari 0"
        if (!DateFormatter.isValidIsoDate(dateIso)) dateErr = "Tanggal setoran tidak valid"
        if (note.trim().length > 255) noteErr = "Catatan maksimal 255 karakter"

        if (amountErr != null || dateErr != null || noteErr != null) {
            _uiState.update {
                it.copy(
                    contribAmountError = amountErr,
                    contribDateError = dateErr,
                    contribNoteError = noteErr,
                    contribGeneralError = null
                )
            }
            return
        }

        val validAmount = amount ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, contribGeneralError = null) }
            val result = if (editingId == null) {
                savingsRepository.addContribution(goalId, validAmount, dateIso, note)
            } else {
                savingsRepository.updateContribution(goalId, editingId, validAmount, dateIso, note)
            }

            when (result) {
                is ApiResult.Success -> {
                    val achieved = result.data.goal?.status == "Tercapai"
                    val msg = when {
                        achieved && editingId == null -> "Setoran ditambahkan. Selamat, target telah tercapai!"
                        editingId == null -> "Setoran berhasil ditambahkan"
                        else -> "Setoran berhasil diperbarui"
                    }
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            message = msg,
                            closeContribFormSignal = it.closeContribFormSignal + 1
                        )
                    }
                    loadDetail(initial = false)
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            contribAmountError = result.fieldErrors["amount"],
                            contribDateError = result.fieldErrors["contributionDate"],
                            contribNoteError = result.fieldErrors["note"],
                            contribGeneralError = result.message
                        )
                    }
                }
            }
        }
    }

    fun deleteContribution(item: SavingsContributionDto) {
        viewModelScope.launch {
            when (val result = savingsRepository.deleteContribution(goalId, item.id)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(message = "Setoran berhasil dihapus") }
                    loadDetail(initial = false)
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(message = result.message) }
                }
            }
        }
    }

    fun updateGoal(name: String, targetAmountText: String, targetDate: String?) {
        val trimmed = name.trim()
        val target = CurrencyFormatter.parseAmount(targetAmountText)
        var nameErr: String? = null
        var targetErr: String? = null
        var dateErr: String? = null

        if (trimmed.isEmpty()) nameErr = "Nama target wajib diisi"
        if (target == null || target <= 0) targetErr = "Nominal target harus lebih dari 0"
        val cleanedDate = targetDate?.trim()?.ifBlank { null }
        if (cleanedDate != null && !DateFormatter.isValidIsoDate(cleanedDate)) {
            dateErr = "Tanggal target tidak valid"
        }

        if (nameErr != null || targetErr != null || dateErr != null) {
            _uiState.update {
                it.copy(goalNameError = nameErr, goalTargetError = targetErr, goalDateError = dateErr)
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, goalGeneralError = null) }
            when (val result = savingsRepository.updateGoal(goalId, trimmed, target!!, cleanedDate)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            message = "Target tabungan berhasil diperbarui",
                            closeGoalFormSignal = it.closeGoalFormSignal + 1
                        )
                    }
                    loadDetail(initial = false)
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            goalNameError = result.fieldErrors["name"],
                            goalTargetError = result.fieldErrors["targetAmount"],
                            goalDateError = result.fieldErrors["targetDate"],
                            goalGeneralError = result.message
                        )
                    }
                }
            }
        }
    }

    fun deleteGoal() {
        viewModelScope.launch {
            when (val result = savingsRepository.deleteGoal(goalId)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isGoalDeleted = true) }
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(message = result.message) }
                }
            }
        }
    }

    class Factory(
        private val goalId: String,
        private val savingsRepository: SavingsRepository,
        private val dataRefreshBus: DataRefreshBus
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SavingsGoalDetailViewModel(goalId, savingsRepository, dataRefreshBus) as T
        }
    }
}
