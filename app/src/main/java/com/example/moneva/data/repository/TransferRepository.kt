package com.example.moneva.data.repository

import com.example.moneva.core.network.ApiErrorParser
import com.example.moneva.core.network.ApiResult
import com.example.moneva.core.network.DataRefreshBus
import com.example.moneva.data.remote.MonevaApiService
import com.example.moneva.data.remote.dto.CreateTransferRequest
import com.example.moneva.data.remote.dto.PaginationDto
import com.example.moneva.data.remote.dto.TransferDto
import com.example.moneva.data.remote.dto.UpdateTransferRequest
import java.util.concurrent.ConcurrentHashMap

data class TransferPage(
    val items: List<TransferDto>,
    val pagination: PaginationDto
)

class TransferRepository(
    private val apiService: MonevaApiService,
    private val dataRefreshBus: DataRefreshBus
) {
    private val cache = ConcurrentHashMap<String, TransferDto>()

    fun cacheTransfer(item: TransferDto) {
        cache[item.id] = item
    }

    fun getCachedTransfer(id: String): TransferDto? = cache[id]

    suspend fun getTransfers(
        from: String? = null,
        to: String? = null,
        sourceId: String? = null,
        page: Int = 1,
        limit: Int = 20
    ): ApiResult<TransferPage> {
        return try {
            val response = apiService.getTransfers(
                from = from?.takeIf { it.isNotBlank() },
                to = to?.takeIf { it.isNotBlank() },
                sourceId = sourceId?.takeIf { it.isNotBlank() },
                page = page,
                limit = limit
            )
            if (response.success) {
                response.data.forEach { cache[it.id] = it }
                ApiResult.Success(TransferPage(response.data, response.pagination), response.message)
            } else {
                ApiResult.Error(message = response.message.ifBlank { "Gagal memuat riwayat transfer." })
            }
        } catch (e: Exception) {
            ApiErrorParser.fromThrowable(e)
        }
    }

    suspend fun createTransfer(request: CreateTransferRequest): ApiResult<TransferDto> {
        return try {
            val response = apiService.createTransfer(request)
            val data = response.data
            if (response.success && data != null) {
                cache[data.id] = data
                dataRefreshBus.notifyDataChanged()
                ApiResult.Success(data, response.message)
            } else {
                ApiResult.Error(message = response.message.ifBlank { "Gagal mencatat transfer." })
            }
        } catch (e: Exception) {
            ApiErrorParser.fromThrowable(e)
        }
    }

    suspend fun updateTransfer(id: String, request: UpdateTransferRequest): ApiResult<TransferDto> {
        return try {
            val response = apiService.updateTransfer(id, request)
            val data = response.data
            if (response.success && data != null) {
                cache[data.id] = data
                dataRefreshBus.notifyDataChanged()
                ApiResult.Success(data, response.message)
            } else {
                ApiResult.Error(message = response.message.ifBlank { "Gagal memperbarui transfer." })
            }
        } catch (e: Exception) {
            ApiErrorParser.fromThrowable(e)
        }
    }

    suspend fun deleteTransfer(id: String): ApiResult<Unit> {
        return try {
            val response = apiService.deleteTransfer(id)
            if (response.success) {
                cache.remove(id)
                dataRefreshBus.notifyDataChanged()
                ApiResult.Success(Unit, response.message)
            } else {
                ApiResult.Error(message = response.message.ifBlank { "Gagal menghapus transfer." })
            }
        } catch (e: Exception) {
            ApiErrorParser.fromThrowable(e)
        }
    }
}
