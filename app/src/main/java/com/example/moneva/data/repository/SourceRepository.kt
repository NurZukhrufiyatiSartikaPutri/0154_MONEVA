package com.example.moneva.data.repository

import com.example.moneva.core.network.ApiErrorParser
import com.example.moneva.core.network.ApiResult
import com.example.moneva.core.network.DataRefreshBus
import com.example.moneva.data.remote.MonevaApiService
import com.example.moneva.data.remote.dto.CreateSourceRequest
import com.example.moneva.data.remote.dto.MoneySourceDto
import com.example.moneva.data.remote.dto.SourcesListDataDto
import com.example.moneva.data.remote.dto.UpdateSourceRequest

class SourceRepository(
    private val apiService: MonevaApiService,
    private val dataRefreshBus: DataRefreshBus
) {
    suspend fun getSources(includeInactive: Boolean = false): ApiResult<SourcesListDataDto> {
        return try {
            val response = apiService.getSources(if (includeInactive) true else null)
            val data = response.data
            if (response.success && data != null) {
                ApiResult.Success(data, response.message)
            } else {
                ApiResult.Error(message = response.message.ifBlank { "Gagal memuat daftar sumber uang." })
            }
        } catch (e: Exception) {
            ApiErrorParser.fromThrowable(e)
        }
    }

    suspend fun createSource(
        name: String,
        type: String,
        initialBalance: Double
    ): ApiResult<MoneySourceDto> {
        return try {
            val response = apiService.createSource(
                CreateSourceRequest(name = name.trim(), type = type, initialBalance = initialBalance)
            )
            val data = response.data
            if (response.success && data != null) {
                dataRefreshBus.notifyDataChanged()
                ApiResult.Success(data, response.message)
            } else {
                ApiResult.Error(message = response.message.ifBlank { "Gagal menambahkan sumber uang." })
            }
        } catch (e: Exception) {
            ApiErrorParser.fromThrowable(e)
        }
    }

    suspend fun updateSource(
        id: String,
        name: String? = null,
        type: String? = null,
        initialBalance: Double? = null,
        isActive: Boolean? = null
    ): ApiResult<MoneySourceDto> {
        return try {
            val response = apiService.updateSource(
                id,
                UpdateSourceRequest(
                    name = name?.trim(),
                    type = type,
                    initialBalance = initialBalance,
                    isActive = isActive
                )
            )
            val data = response.data
            if (response.success && data != null) {
                dataRefreshBus.notifyDataChanged()
                ApiResult.Success(data, response.message)
            } else {
                ApiResult.Error(message = response.message.ifBlank { "Gagal memperbarui sumber uang." })
            }
        } catch (e: Exception) {
            ApiErrorParser.fromThrowable(e)
        }
    }

    suspend fun deleteSource(id: String): ApiResult<String> {
        return try {
            val response = apiService.deleteSource(id)
            if (response.success) {
                dataRefreshBus.notifyDataChanged()
                ApiResult.Success(response.data?.action.orEmpty(), response.message)
            } else {
                ApiResult.Error(message = response.message.ifBlank { "Gagal menghapus sumber uang." })
            }
        } catch (e: Exception) {
            ApiErrorParser.fromThrowable(e)
        }
    }
}
