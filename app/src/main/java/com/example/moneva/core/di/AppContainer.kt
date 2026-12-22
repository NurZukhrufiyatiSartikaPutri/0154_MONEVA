package com.example.moneva.core.di

import android.content.Context
import com.example.moneva.core.network.RetrofitClient
import com.example.moneva.core.network.SessionEventBus
import com.example.moneva.core.session.SessionManager
import com.example.moneva.data.remote.MonevaApiService
import com.example.moneva.data.repository.AuthRepository
import com.example.moneva.data.repository.DashboardRepository

class AppContainer(context: Context) {
    val sessionManager: SessionManager = SessionManager(context.applicationContext)
    val sessionEventBus: SessionEventBus = SessionEventBus()
    val apiService: MonevaApiService = RetrofitClient.createApiService(sessionManager, sessionEventBus)
    val authRepository: AuthRepository = AuthRepository(apiService, sessionManager)
    val dashboardRepository: DashboardRepository = DashboardRepository(apiService)
}
