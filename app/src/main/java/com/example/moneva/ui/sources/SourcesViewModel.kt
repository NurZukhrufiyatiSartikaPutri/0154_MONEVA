package com.example.moneva.ui.sources

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.moneva.core.network.ApiResult
import com.example.moneva.core.network.DataRefreshBus
import com.example.moneva.core.util.CurrencyFormatter
import com.example.moneva.data.remote.dto.MoneySourceDto
import com.example.moneva.data.repository.SourceRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SourcesUiState(
    val isLoading: Boolean = true,
    val isSubmitting: Boolean = false,
    val includeInactive: Boolean = false,
    val searchQuery: String = "",
    val sources: List<MoneySourceDto> = emptyList(),
    val totalBalance: Double = 0.0,
    val errorMessage: String? = null,
    val message: String? = null,
    val formNameError: String? = null,
    val formBalanceError: String? = null,
    val formGeneralError: String? = null,
    val closeFormSignal: Int = 0
) {
    val filteredSources: List<MoneySourceDto>
        get() {
            val q = searchQuery.trim().lowercase()
            if (q.isEmpty()) return sources
            return sources.filter { source ->
                val typeLabel = when (source.type) {
                    "BANK" -> "rekening bank"
                    "EWALLET" -> "e-wallet"
                    else -> "uang tunai"
                }
                source.name.lowercase().contains(q) || typeLabel.contains(q)
            }
        }
}

class SourcesViewModel(
    private val sourceRepository: SourceRepository,
    private val dataRefreshBus: DataRefreshBus
) : ViewModel() {

    private val _uiState = MutableStateFlow(SourcesUiState())
    val uiState: StateFlow<SourcesUiState> = _uiState.asStateFlow()

    init {
        loadSources(initial = true)
        viewModelScope.launch {
            dataRefreshBus.events.collect { loadSources(initial = false) }
        }
    }

    fun loadSources(initial: Boolean = false) {
        viewModelScope.launch {
            _uiState.update {
                if (initial && it.sources.isEmpty()) {
                    it.copy(isLoading = true, errorMessage = null)
                } else {
                    it.copy(errorMessage = null)
                }
            }
            when (val result = sourceRepository.getSources(_uiState.value.includeInactive)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            sources = result.data.sources,
                            totalBalance = result.data.totalBalance,
                            errorMessage = null
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(isLoading = false, errorMessage = result.message)
                    }
                }
            }
        }
    }

    fun toggleIncludeInactive() {
        _uiState.update { it.copy(includeInactive = !it.includeInactive) }
        loadSources(initial = false)
    }

    fun onSearchChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun clearFormErrors() {
        _uiState.update {
            it.copy(formNameError = null, formBalanceError = null, formGeneralError = null)
        }
    }

    fun consumeMessage() {
        _uiState.update { it.copy(message = null) }
    }

    fun saveSource(
        editingId: String?,
        name: String,
        type: String,
        initialBalanceText: String
    ) {
        val trimmedName = name.trim()
        var nameError: String? = null
        var balanceError: String? = null

        if (trimmedName.isEmpty()) {
            nameError = "Nama sumber uang wajib diisi"
        } else if (trimmedName.length > 100) {
            nameError = "Nama maksimal 100 karakter"
        }

        val parsedBalance = if (initialBalanceText.trim().isEmpty()) {
            0.0
        } else {
            CurrencyFormatter.parseAmount(initialBalanceText)
        }

        if (parsedBalance == null) {
            balanceError = "Saldo awal harus berupa angka yang valid"
        } else if (parsedBalance < 0) {
            balanceError = "Saldo awal tidak boleh negatif"
        }

        if (nameError != null || balanceError != null) {
            _uiState.update {
                it.copy(formNameError = nameError, formBalanceError = balanceError, formGeneralError = null)
            }
            return
        }

        val finalBalance = parsedBalance ?: 0.0

        viewModelScope.launch {
            _uiState.update {
                it.copy(isSubmitting = true, formNameError = null, formBalanceError = null, formGeneralError = null)
            }
            val result = if (editingId == null) {
                sourceRepository.createSource(trimmedName, type, finalBalance)
            } else {
                sourceRepository.updateSource(editingId, trimmedName, type, finalBalance)
            }

            when (result) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            message = result.message.ifBlank {
                                if (editingId == null) "Sumber uang berhasil ditambahkan" else "Sumber uang berhasil diperbarui"
                            },
                            closeFormSignal = it.closeFormSignal + 1
                        )
                    }
                    loadSources(initial = false)
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            formNameError = result.fieldErrors["name"],
                            formBalanceError = result.fieldErrors["initialBalance"],
                            formGeneralError = result.message
                        )
                    }
                }
            }
        }
    }

    fun reactivateSource(source: MoneySourceDto) {
        viewModelScope.launch {
            when (val result = sourceRepository.updateSource(source.id, isActive = true)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(message = "Sumber uang berhasil diaktifkan kembali") }
                    loadSources(initial = false)
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(message = result.message) }
                }
            }
        }
    }

    fun deleteSource(source: MoneySourceDto) {
        viewModelScope.launch {
            when (val result = sourceRepository.deleteSource(source.id)) {
                is ApiResult.Success -> {
                    val info = if (result.data == "ARCHIVED") {
                        "Sumber uang diarsipkan karena sudah memiliki riwayat transaksi atau transfer"
                    } else {
                        "Sumber uang berhasil dihapus"
                    }
                    _uiState.update { it.copy(message = info) }
                    loadSources(initial = false)
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(message = result.message) }
                }
            }
        }
    }

    class Factory(
        private val sourceRepository: SourceRepository,
        private val dataRefreshBus: DataRefreshBus
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SourcesViewModel(sourceRepository, dataRefreshBus) as T
        }
    }
}
