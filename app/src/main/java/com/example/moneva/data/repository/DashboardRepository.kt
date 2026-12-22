package com.example.moneva.data.repository

import com.example.moneva.core.network.ApiErrorParser
import com.example.moneva.core.network.ApiResult
import com.example.moneva.data.remote.MonevaApiService
import com.example.moneva.data.remote.dto.DashboardDto

class DashboardRepository(
    private val apiService: MonevaApiService
) {
    suspend fun getDashboard(): ApiResult<DashboardDto> {
        return try {
            val response = apiService.getDashboard()
            val data = response.data
            if (response.success && data != null) {
                ApiResult.Success(data, response.message)
            } else {
                ApiResult.Error(message = response.message.ifBlank { "Gagal memuat ringkasan dashboard." })
            }
        } catch (e: Exception) {
            ApiErrorParser.fromThrowable(e)
        }
    }
}
