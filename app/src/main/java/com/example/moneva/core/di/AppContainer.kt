package com.example.moneva.core.di

import android.content.Context
import com.example.moneva.core.network.DataRefreshBus
import com.example.moneva.core.network.RetrofitClient
import com.example.moneva.core.network.SessionEventBus
import com.example.moneva.core.session.SessionManager
import com.example.moneva.core.storage.LocalReportStorage
import com.example.moneva.data.remote.MonevaApiService
import com.example.moneva.data.repository.AuthRepository
import com.example.moneva.data.repository.BudgetRepository
import com.example.moneva.data.repository.CategoryRepository
import com.example.moneva.data.repository.DashboardRepository
import com.example.moneva.data.repository.ReportRepository
import com.example.moneva.data.repository.SavingsRepository
import com.example.moneva.data.repository.SourceRepository
import com.example.moneva.data.repository.TransactionRepository
import com.example.moneva.data.repository.TransferRepository

class AppContainer(context: Context) {
    val sessionManager: SessionManager = SessionManager(context.applicationContext)
    val sessionEventBus: SessionEventBus = SessionEventBus()
    val dataRefreshBus: DataRefreshBus = DataRefreshBus()
    val localReportStorage: LocalReportStorage = LocalReportStorage(context.applicationContext)
    val apiService: MonevaApiService = RetrofitClient.createApiService(sessionManager, sessionEventBus)
    val authRepository: AuthRepository = AuthRepository(apiService, sessionManager)
    val dashboardRepository: DashboardRepository = DashboardRepository(apiService)
    val sourceRepository: SourceRepository = SourceRepository(apiService, dataRefreshBus)
    val categoryRepository: CategoryRepository = CategoryRepository(apiService, dataRefreshBus)
    val transactionRepository: TransactionRepository = TransactionRepository(apiService, dataRefreshBus)
    val transferRepository: TransferRepository = TransferRepository(apiService, dataRefreshBus)
    val budgetRepository: BudgetRepository = BudgetRepository(apiService, dataRefreshBus)
    val reportRepository: ReportRepository = ReportRepository(apiService)
    val savingsRepository: SavingsRepository = SavingsRepository(apiService, dataRefreshBus)
}
