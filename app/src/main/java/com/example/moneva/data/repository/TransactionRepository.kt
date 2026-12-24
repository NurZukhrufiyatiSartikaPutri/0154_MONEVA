package com.example.moneva.data.repository

import com.example.moneva.core.network.ApiErrorParser
import com.example.moneva.core.network.ApiResult
import com.example.moneva.core.network.DataRefreshBus
import com.example.moneva.data.remote.MonevaApiService
import com.example.moneva.data.remote.dto.BudgetAlertDto
import com.example.moneva.data.remote.dto.CreateTransactionRequest
import com.example.moneva.data.remote.dto.PaginationDto
import com.example.moneva.data.remote.dto.TransactionDto
import com.example.moneva.data.remote.dto.UpdateTransactionRequest
import java.util.concurrent.ConcurrentHashMap

data class TransactionPage(
    val items: List<TransactionDto>,
    val pagination: PaginationDto
)

data class TransactionMutationResult(
    val transaction: TransactionDto?,
    val budgetAlert: BudgetAlertDto?
)

class TransactionRepository(
    private val apiService: MonevaApiService,
    private val dataRefreshBus: DataRefreshBus
) {
    // Cache ringan agar layar Edit dapat langsung menampilkan data item yang dipilih
    private val cache = ConcurrentHashMap<String, TransactionDto>()

    fun cacheTransaction(item: TransactionDto) {
        cache[item.id] = item
    }

    fun getCachedTransaction(id: String): TransactionDto? = cache[id]

    suspend fun getTransactions(
        from: String? = null,
        to: String? = null,
        sourceId: String? = null,
        categoryId: String? = null,
        type: String? = null,
        search: String? = null,
        page: Int = 1,
        limit: Int = 20
    ): ApiResult<TransactionPage> {
        return try {
            val response = apiService.getTransactions(
                from = from?.takeIf { it.isNotBlank() },
                to = to?.takeIf { it.isNotBlank() },
                sourceId = sourceId?.takeIf { it.isNotBlank() },
                categoryId = categoryId?.takeIf { it.isNotBlank() },
                type = type?.takeIf { it.isNotBlank() },
                search = search?.trim()?.takeIf { it.isNotBlank() },
                page = page,
                limit = limit
            )
            if (response.success) {
                response.data.forEach { cache[it.id] = it }
                ApiResult.Success(TransactionPage(response.data, response.pagination), response.message)
            } else {
                ApiResult.Error(message = response.message.ifBlank { "Gagal memuat riwayat transaksi." })
            }
        } catch (e: Exception) {
            ApiErrorParser.fromThrowable(e)
        }
    }

    suspend fun createTransaction(request: CreateTransactionRequest): ApiResult<TransactionMutationResult> {
        return try {
            val response = apiService.createTransaction(request)
            if (response.success) {
                response.data?.let { cache[it.id] = it }
                dataRefreshBus.notifyDataChanged()
                ApiResult.Success(
                    TransactionMutationResult(response.data, response.budgetAlert),
                    response.message
                )
            } else {
                ApiResult.Error(message = response.message.ifBlank { "Gagal menyimpan transaksi." })
            }
        } catch (e: Exception) {
            ApiErrorParser.fromThrowable(e)
        }
    }

    suspend fun updateTransaction(
        id: String,
        request: UpdateTransactionRequest
    ): ApiResult<TransactionMutationResult> {
        return try {
            val response = apiService.updateTransaction(id, request)
            if (response.success) {
                response.data?.let { cache[it.id] = it }
                dataRefreshBus.notifyDataChanged()
                ApiResult.Success(
                    TransactionMutationResult(response.data, response.budgetAlert),
                    response.message
                )
            } else {
                ApiResult.Error(message = response.message.ifBlank { "Gagal memperbarui transaksi." })
            }
        } catch (e: Exception) {
            ApiErrorParser.fromThrowable(e)
        }
    }

    suspend fun deleteTransaction(id: String): ApiResult<TransactionMutationResult> {
        return try {
            val response = apiService.deleteTransaction(id)
            if (response.success) {
                cache.remove(id)
                dataRefreshBus.notifyDataChanged()
                ApiResult.Success(
                    TransactionMutationResult(null, response.budgetAlert),
                    response.message
                )
            } else {
                ApiResult.Error(message = response.message.ifBlank { "Gagal menghapus transaksi." })
            }
        } catch (e: Exception) {
            ApiErrorParser.fromThrowable(e)
        }
    }
}
