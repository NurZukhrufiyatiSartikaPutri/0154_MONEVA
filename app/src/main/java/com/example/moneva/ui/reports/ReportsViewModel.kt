package com.example.moneva.ui.reports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.moneva.core.network.ApiResult
import com.example.moneva.core.network.DataRefreshBus
import com.example.moneva.core.storage.LocalReportStorage
import com.example.moneva.core.storage.SavedReportFile
import com.example.moneva.core.util.DateFormatter
import com.example.moneva.data.remote.dto.MoneySourceDto
import com.example.moneva.data.remote.dto.ReportByCategoryDto
import com.example.moneva.data.remote.dto.ReportSummaryDto
import com.example.moneva.data.remote.dto.ReportTrendDto
import com.example.moneva.data.repository.ReportRepository
import com.example.moneva.data.repository.SourceRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ReportPeriodPreset(val label: String) {
    THIS_MONTH("Bulan Ini"),
    LAST_7_DAYS("7 Hari"),
    LAST_6_MONTHS("6 Bulan"),
    CUSTOM("Kustom")
}

data class ReportsUiState(
    val preset: ReportPeriodPreset = ReportPeriodPreset.THIS_MONTH,
    val fromDate: String = DateFormatter.firstOfMonthIso(DateFormatter.currentMonthIso()),
    val toDate: String = DateFormatter.lastOfMonthIso(DateFormatter.currentMonthIso()),
    val groupBy: String = "day", // day, week, month
    val categoryChartType: String = "EXPENSE", // EXPENSE, INCOME
    val selectedSource: MoneySourceDto? = null,
    val availableSources: List<MoneySourceDto> = emptyList(),
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
    val summary: ReportSummaryDto? = null,
    val byCategory: ReportByCategoryDto? = null,
    val trend: ReportTrendDto? = null,
    val savedFiles: List<SavedReportFile> = emptyList(),
    val previewFileName: String? = null,
    val previewContent: String? = null,
    val fileMessage: String? = null
)

class ReportsViewModel(
    private val reportRepository: ReportRepository,
    private val sourceRepository: SourceRepository,
    private val dataRefreshBus: DataRefreshBus,
    private val localReportStorage: LocalReportStorage
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReportsUiState())
    val uiState: StateFlow<ReportsUiState> = _uiState.asStateFlow()

    init {
        loadSources()
        loadReports()
        loadSavedFiles()
        viewModelScope.launch {
            dataRefreshBus.events.collect {
                loadSources()
                loadReports()
            }
        }
    }

    fun loadSavedFiles() {
        _uiState.update { it.copy(savedFiles = localReportStorage.listReportFiles()) }
    }

    fun exportCurrentReportCsv() {
        val state = _uiState.value
        val summary = state.summary ?: run {
            _uiState.update { it.copy(fileMessage = "Belum ada data laporan untuk disimpan.") }
            return
        }
        try {
            val saved = localReportStorage.saveReportCsv(
                summary = summary,
                byCategory = state.byCategory,
                trend = state.trend,
                sourceLabel = state.selectedSource?.name ?: "Semua Sumber Uang"
            )
            _uiState.update {
                it.copy(
                    savedFiles = localReportStorage.listReportFiles(),
                    fileMessage = "Laporan tersimpan ke file lokal: ${saved.fileName}"
                )
            }
        } catch (_: Exception) {
            _uiState.update { it.copy(fileMessage = "Gagal menyimpan file laporan lokal.") }
        }
    }

    fun openSavedFile(fileName: String) {
        try {
            val content = localReportStorage.readReportFile(fileName)
            _uiState.update { it.copy(previewFileName = fileName, previewContent = content) }
        } catch (e: Exception) {
            _uiState.update { it.copy(fileMessage = e.message ?: "Gagal membaca file laporan.") }
        }
    }

    fun closePreview() {
        _uiState.update { it.copy(previewFileName = null, previewContent = null) }
    }

    fun deleteSavedFile(fileName: String) {
        val deleted = localReportStorage.deleteReportFile(fileName)
        _uiState.update {
            it.copy(
                savedFiles = localReportStorage.listReportFiles(),
                fileMessage = if (deleted) "File laporan dihapus." else "File laporan tidak ditemukan.",
                previewFileName = if (it.previewFileName == fileName) null else it.previewFileName,
                previewContent = if (it.previewFileName == fileName) null else it.previewContent
            )
        }
    }

    fun consumeFileMessage() {
        _uiState.update { it.copy(fileMessage = null) }
    }

    private fun loadSources() {
        viewModelScope.launch {
            val res = sourceRepository.getSources(includeInactive = true)
            if (res is ApiResult.Success) {
                _uiState.update { it.copy(availableSources = res.data.sources) }
            }
        }
    }

    fun selectPreset(preset: ReportPeriodPreset) {
        val today = DateFormatter.todayIso()
        val currentMonth = DateFormatter.currentMonthIso()
        _uiState.update { state ->
            when (preset) {
                ReportPeriodPreset.THIS_MONTH -> state.copy(
                    preset = preset,
                    fromDate = DateFormatter.firstOfMonthIso(currentMonth),
                    toDate = DateFormatter.lastOfMonthIso(currentMonth),
                    groupBy = "day"
                )
                ReportPeriodPreset.LAST_7_DAYS -> state.copy(
                    preset = preset,
                    fromDate = DateFormatter.daysAgoIso(6),
                    toDate = today,
                    groupBy = "day"
                )
                ReportPeriodPreset.LAST_6_MONTHS -> state.copy(
                    preset = preset,
                    fromDate = DateFormatter.firstOfMonthIso(DateFormatter.shiftMonth(currentMonth, -5)),
                    toDate = DateFormatter.lastOfMonthIso(currentMonth),
                    groupBy = "month"
                )
                ReportPeriodPreset.CUSTOM -> state.copy(preset = preset)
            }
        }
        loadReports()
    }

    fun onCustomRangeChange(from: String, to: String) {
        if (from > to) {
            _uiState.update { it.copy(errorMessage = "Tanggal awal tidak boleh setelah tanggal akhir") }
            return
        }
        _uiState.update { it.copy(fromDate = from, toDate = to, errorMessage = null) }
        loadReports()
    }

    fun selectGroupBy(groupBy: String) {
        _uiState.update { it.copy(groupBy = groupBy) }
        loadReports()
    }

    fun selectSource(source: MoneySourceDto?) {
        _uiState.update { it.copy(selectedSource = source) }
        loadReports()
    }

    fun selectCategoryChartType(type: String) {
        _uiState.update { it.copy(categoryChartType = type) }
        loadCategoryOnly()
    }

    private fun loadCategoryOnly() {
        val state = _uiState.value
        viewModelScope.launch {
            val result = reportRepository.getByCategory(
                from = state.fromDate,
                to = state.toDate,
                sourceId = state.selectedSource?.id,
                type = state.categoryChartType
            )
            if (result is ApiResult.Success) {
                _uiState.update { it.copy(byCategory = result.data) }
            }
        }
    }

    fun loadReports() {
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.update {
                if (it.summary == null) {
                    it.copy(isLoading = true, isRefreshing = false, errorMessage = null)
                } else {
                    it.copy(isRefreshing = true, errorMessage = null)
                }
            }
            try {
                val (sumRes, catRes, trendRes) = coroutineScope {
                    val s = async { reportRepository.getSummary(state.fromDate, state.toDate, state.selectedSource?.id) }
                    val c = async {
                        reportRepository.getByCategory(
                            state.fromDate,
                            state.toDate,
                            state.selectedSource?.id,
                            state.categoryChartType
                        )
                    }
                    val t = async {
                        reportRepository.getTrend(
                            state.fromDate,
                            state.toDate,
                            state.selectedSource?.id,
                            state.groupBy
                        )
                    }
                    Triple(s.await(), c.await(), t.await())
                }

                val firstError = listOf(sumRes, catRes, trendRes)
                    .filterIsInstance<ApiResult.Error>()
                    .firstOrNull()

                if (firstError != null) {
                    _uiState.update {
                        it.copy(isLoading = false, isRefreshing = false, errorMessage = firstError.message)
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            errorMessage = null,
                            summary = (sumRes as ApiResult.Success).data,
                            byCategory = (catRes as ApiResult.Success).data,
                            trend = (trendRes as ApiResult.Success).data
                        )
                    }
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        errorMessage = "Gagal memuat laporan keuangan."
                    )
                }
            }
        }
    }

    class Factory(
        private val reportRepository: ReportRepository,
        private val sourceRepository: SourceRepository,
        private val dataRefreshBus: DataRefreshBus,
        private val localReportStorage: LocalReportStorage
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ReportsViewModel(reportRepository, sourceRepository, dataRefreshBus, localReportStorage) as T
        }
    }
}
