package com.example.moneva.data.repository

import com.example.moneva.core.network.ApiErrorParser
import com.example.moneva.core.network.ApiResult
import com.example.moneva.data.remote.MonevaApiService
import com.example.moneva.data.remote.dto.CategoryDto

class CategoryRepository(
    private val apiService: MonevaApiService
) {
    suspend fun getCategories(type: String? = null): ApiResult<List<CategoryDto>> {
        return try {
            val response = apiService.getCategories(type)
            val data = response.data
            if (response.success && data != null) {
                ApiResult.Success(data.categories, response.message)
            } else {
                ApiResult.Error(message = response.message.ifBlank { "Gagal memuat daftar kategori." })
            }
        } catch (e: Exception) {
            ApiErrorParser.fromThrowable(e)
        }
    }
}
