package com.example.moneva.data.repository

import com.example.moneva.core.network.ApiErrorParser
import com.example.moneva.core.network.ApiResult
import com.example.moneva.data.remote.MonevaApiService
import com.example.moneva.data.remote.dto.ReportByCategoryDto
import com.example.moneva.data.remote.dto.ReportSummaryDto
import com.example.moneva.data.remote.dto.ReportTrendDto

class ReportRepository(
    private val apiService: MonevaApiService
) {
    suspend fun getSummary(
        from: String,
        to: String,
        sourceId: String? = null
    ): ApiResult<ReportSummaryDto> {
        return try {
            val response = apiService.getReportSummary(from, to, sourceId)
            val data = response.data
            if (response.success && data != null) {
                ApiResult.Success(data, response.message)
            } else {
                ApiResult.Error(message = response.message.ifBlank { "Gagal memuat ringkasan laporan." })
            }
        } catch (e: Exception) {
            ApiErrorParser.fromThrowable(e)
        }
    }

    suspend fun getByCategory(
        from: String,
        to: String,
        sourceId: String? = null,
        type: String = "EXPENSE"
    ): ApiResult<ReportByCategoryDto> {
        return try {
            val response = apiService.getReportByCategory(from, to, sourceId, type)
            val data = response.data
            if (response.success && data != null) {
                ApiResult.Success(data, response.message)
            } else {
                ApiResult.Error(message = response.message.ifBlank { "Gagal memuat laporan per kategori." })
            }
        } catch (e: Exception) {
            ApiErrorParser.fromThrowable(e)
        }
    }

    suspend fun getTrend(
        from: String,
        to: String,
        sourceId: String? = null,
        groupBy: String = "day"
    ): ApiResult<ReportTrendDto> {
        return try {
            val response = apiService.getReportTrend(from, to, sourceId, groupBy)
            val data = response.data
            if (response.success && data != null) {
                ApiResult.Success(data, response.message)
            } else {
                ApiResult.Error(message = response.message.ifBlank { "Gagal memuat tren laporan." })
            }
        } catch (e: Exception) {
            ApiErrorParser.fromThrowable(e)
        }
    }
}
