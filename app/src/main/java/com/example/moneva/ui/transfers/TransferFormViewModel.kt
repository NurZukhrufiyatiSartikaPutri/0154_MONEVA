package com.example.moneva.ui.transfers

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.moneva.core.network.ApiResult
import com.example.moneva.core.util.CurrencyFormatter
import com.example.moneva.core.util.DateFormatter
import com.example.moneva.data.remote.dto.CreateTransferRequest
import com.example.moneva.data.remote.dto.MoneySourceDto
import com.example.moneva.data.remote.dto.UpdateTransferRequest
import com.example.moneva.data.repository.SourceRepository
import com.example.moneva.data.repository.TransferRepository
import com.example.moneva.ui.transactions.OverdraftPrompt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TransferFormUiState(
    val isEdit: Boolean = false,
    val isLoadingOptions: Boolean = true,
    val isSubmitting: Boolean = false,
    val fromSource: MoneySourceDto? = null,
    val toSource: MoneySourceDto? = null,
    val amountText: String = "",
    val adminFeeText: String = "0",
    val transferDate: String = DateFormatter.todayIso(),
    val note: String = "",
    val sources: List<MoneySourceDto> = emptyList(),
    val fromSourceError: String? = null,
    val toSourceError: String? = null,
    val amountError: String? = null,
    val adminFeeError: String? = null,
    val dateError: String? = null,
    val noteError: String? = null,
    val generalError: String? = null,
    val loadError: String? = null,
    val overdraftPrompt: OverdraftPrompt? = null,
    val isSaved: Boolean = false
)

class TransferFormViewModel(
    private val editingId: String?,
    private val transferRepository: TransferRepository,
    private val sourceRepository: SourceRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(TransferFormUiState(isEdit = editingId != null))
    val uiState: StateFlow<TransferFormUiState> = _uiState.asStateFlow()

    init {
        loadOptions()
    }

    fun loadOptions() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingOptions = true, loadError = null) }
            val result = sourceRepository.getSources(includeInactive = true)
            if (result is ApiResult.Error) {
                _uiState.update { it.copy(isLoadingOptions = false, loadError = result.message) }
                return@launch
            }

            val allSources = (result as ApiResult.Success).data.sources
            val activeSources = allSources.filter { it.isActive }
            val existing = editingId?.let { transferRepository.getCachedTransfer(it) }

            if (existing != null) {
                val chosenFrom = allSources.find { it.id == existing.fromSourceId }
                val chosenTo = allSources.find { it.id == existing.toSourceId }
                val mergedList = (activeSources + listOfNotNull(chosenFrom, chosenTo)).distinctBy { it.id }
                _uiState.update {
                    it.copy(
                        isLoadingOptions = false,
                        sources = mergedList,
                        fromSource = chosenFrom,
                        toSource = chosenTo,
                        amountText = CurrencyFormatter.formatInputNumber(existing.amount),
                        adminFeeText = CurrencyFormatter.formatInputNumber(existing.adminFee),
                        transferDate = existing.transferDate.ifBlank { DateFormatter.todayIso() },
                        note = existing.note.orEmpty()
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isLoadingOptions = false,
                        sources = activeSources,
                        fromSource = it.fromSource ?: activeSources.getOrNull(0),
                        toSource = it.toSource ?: activeSources.getOrNull(1)
                    )
                }
            }
        }
    }

    fun onFromSourceSelect(source: MoneySourceDto) {
        _uiState.update { it.copy(fromSource = source, fromSourceError = null, toSourceError = null, generalError = null) }
    }

    fun onToSourceSelect(source: MoneySourceDto) {
        _uiState.update { it.copy(toSource = source, toSourceError = null, generalError = null) }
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

    fun onAdminFeeChange(value: String) {
        _uiState.update {
            it.copy(
                adminFeeText = CurrencyFormatter.sanitizeMoneyInput(value),
                adminFeeError = null,
                generalError = null
            )
        }
    }

    fun onDateChange(dateIso: String) {
        _uiState.update { it.copy(transferDate = dateIso, dateError = null, generalError = null) }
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

    fun submit(confirmOverdraft: Boolean = false) {
        val state = _uiState.value
        val amount = CurrencyFormatter.parseAmount(state.amountText)
        val adminFee = if (state.adminFeeText.trim().isEmpty()) {
            0.0
        } else {
            CurrencyFormatter.parseAmount(state.adminFeeText)
        }

        var fromError: String? = null
        var toError: String? = null
        var amountError: String? = null
        var feeError: String? = null
        var dateError: String? = null
        var noteError: String? = null

        if (state.fromSource == null) fromError = "Sumber asal wajib dipilih"
        if (state.toSource == null) {
            toError = "Sumber tujuan wajib dipilih"
        } else if (state.fromSource != null && state.fromSource.id == state.toSource.id) {
            toError = "Sumber asal dan tujuan harus berbeda"
        }

        if (amount == null) {
            amountError = "Nominal transfer harus berupa angka"
        } else if (amount <= 0) {
            amountError = "Nominal transfer harus lebih dari 0"
        }

        if (adminFee == null) {
            feeError = "Biaya admin harus berupa angka"
        } else if (adminFee < 0) {
            feeError = "Biaya admin tidak boleh negatif"
        }

        if (!DateFormatter.isValidIsoDate(state.transferDate)) {
            dateError = "Tanggal tidak valid (YYYY-MM-DD)"
        }
        if (state.note.trim().length > 255) {
            noteError = "Catatan maksimal 255 karakter"
        }

        if (fromError != null || toError != null || amountError != null || feeError != null || dateError != null || noteError != null) {
            _uiState.update {
                it.copy(
                    fromSourceError = fromError,
                    toSourceError = toError,
                    amountError = amountError,
                    adminFeeError = feeError,
                    dateError = dateError,
                    noteError = noteError,
                    generalError = null
                )
            }
            return
        }

        val validFrom = state.fromSource ?: return
        val validTo = state.toSource ?: return
        val validAmount = amount ?: return
        val validFee = adminFee ?: 0.0
        val noteValue = state.note.trim().ifBlank { null }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, generalError = null) }
            val result = if (editingId == null) {
                transferRepository.createTransfer(
                    CreateTransferRequest(
                        fromSourceId = validFrom.id,
                        toSourceId = validTo.id,
                        amount = validAmount,
                        adminFee = validFee,
                        transferDate = state.transferDate,
                        note = noteValue,
                        confirmOverdraft = if (confirmOverdraft) true else null
                    )
                )
            } else {
                transferRepository.updateTransfer(
                    editingId,
                    UpdateTransferRequest(
                        fromSourceId = validFrom.id,
                        toSourceId = validTo.id,
                        amount = validAmount,
                        adminFee = validFee,
                        transferDate = state.transferDate,
                        note = noteValue,
                        confirmOverdraft = if (confirmOverdraft) true else null
                    )
                )
            }

            when (result) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isSubmitting = false, isSaved = true) }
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
                                fromSourceError = result.fieldErrors["fromSourceId"],
                                toSourceError = result.fieldErrors["toSourceId"],
                                amountError = result.fieldErrors["amount"],
                                adminFeeError = result.fieldErrors["adminFee"],
                                dateError = result.fieldErrors["transferDate"],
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
        private val transferRepository: TransferRepository,
        private val sourceRepository: SourceRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TransferFormViewModel(editingId, transferRepository, sourceRepository) as T
        }
    }
}
