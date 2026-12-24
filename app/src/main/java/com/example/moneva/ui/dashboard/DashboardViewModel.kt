package com.example.moneva.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.moneva.core.network.ApiResult
import com.example.moneva.core.network.DataRefreshBus
import com.example.moneva.core.session.SessionManager
import com.example.moneva.data.remote.dto.DashboardDto
import com.example.moneva.data.repository.DashboardRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DashboardUiState(
    val userName: String = "",
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
    val dashboard: DashboardDto? = null
)

class DashboardViewModel(
    private val dashboardRepository: DashboardRepository,
    private val sessionManager: SessionManager,
    private val dataRefreshBus: DataRefreshBus
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    init {
        loadUserName()
        loadDashboard(initial = true)
        viewModelScope.launch {
            dataRefreshBus.events.collect { loadDashboard(initial = false) }
        }
    }

    private fun loadUserName() {
        viewModelScope.launch {
            val session = sessionManager.sessionFlow.first()
            _uiState.update { it.copy(userName = session?.userName.orEmpty()) }
        }
    }

    fun loadDashboard(initial: Boolean = false) {
        viewModelScope.launch {
            _uiState.update {
                if (initial && it.dashboard == null) {
                    it.copy(isLoading = true, errorMessage = null)
                } else {
                    it.copy(isRefreshing = true, errorMessage = null)
                }
            }

            when (val result = dashboardRepository.getDashboard()) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            errorMessage = null,
                            dashboard = result.data
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            errorMessage = result.message
                        )
                    }
                }
            }
        }
    }

    class Factory(
        private val dashboardRepository: DashboardRepository,
        private val sessionManager: SessionManager,
        private val dataRefreshBus: DataRefreshBus
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DashboardViewModel(dashboardRepository, sessionManager, dataRefreshBus) as T
        }
    }
}
