package com.example.moneva.data.repository

import com.example.moneva.core.network.ApiErrorParser
import com.example.moneva.core.network.ApiResult
import com.example.moneva.core.network.DataRefreshBus
import com.example.moneva.data.remote.MonevaApiService
import com.example.moneva.data.remote.dto.BudgetDto
import com.example.moneva.data.remote.dto.BudgetsListDataDto
import com.example.moneva.data.remote.dto.CreateBudgetRequest
import com.example.moneva.data.remote.dto.UpdateBudgetRequest

class BudgetRepository(
    private val apiService: MonevaApiService,
    private val dataRefreshBus: DataRefreshBus
) {
    suspend fun getBudgets(month: String? = null): ApiResult<BudgetsListDataDto> {
        return try {
            val response = apiService.getBudgets(month)
            val data = response.data
            if (response.success && data != null) {
                ApiResult.Success(data, response.message)
            } else {
                ApiResult.Error(message = response.message.ifBlank { "Gagal memuat daftar anggaran." })
            }
        } catch (e: Exception) {
            ApiErrorParser.fromThrowable(e)
        }
    }

    suspend fun createBudget(
        categoryId: String,
        limitAmount: Double,
        periodMonth: String,
        alertThreshold: Int
    ): ApiResult<BudgetDto> {
        return try {
            val response = apiService.createBudget(
                CreateBudgetRequest(categoryId, limitAmount, periodMonth, alertThreshold)
            )
            val data = response.data
            if (response.success && data != null) {
                dataRefreshBus.notifyDataChanged()
                ApiResult.Success(data, response.message)
            } else {
                ApiResult.Error(message = response.message.ifBlank { "Gagal membuat anggaran." })
            }
        } catch (e: Exception) {
            ApiErrorParser.fromThrowable(e)
        }
    }

    suspend fun updateBudget(
        id: String,
        limitAmount: Double,
        alertThreshold: Int
    ): ApiResult<BudgetDto> {
        return try {
            val response = apiService.updateBudget(id, UpdateBudgetRequest(limitAmount, alertThreshold))
            val data = response.data
            if (response.success && data != null) {
                dataRefreshBus.notifyDataChanged()
                ApiResult.Success(data, response.message)
            } else {
                ApiResult.Error(message = response.message.ifBlank { "Gagal memperbarui anggaran." })
            }
        } catch (e: Exception) {
            ApiErrorParser.fromThrowable(e)
        }
    }

    suspend fun deleteBudget(id: String): ApiResult<Unit> {
        return try {
            val response = apiService.deleteBudget(id)
            if (response.success) {
                dataRefreshBus.notifyDataChanged()
                ApiResult.Success(Unit, response.message)
            } else {
                ApiResult.Error(message = response.message.ifBlank { "Gagal menghapus anggaran." })
            }
        } catch (e: Exception) {
            ApiErrorParser.fromThrowable(e)
        }
    }
}
