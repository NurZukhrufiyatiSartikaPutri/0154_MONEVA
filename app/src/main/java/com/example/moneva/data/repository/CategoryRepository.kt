package com.example.moneva.data.repository

import com.example.moneva.core.network.ApiErrorParser
import com.example.moneva.core.network.ApiResult
import com.example.moneva.core.network.DataRefreshBus
import com.example.moneva.data.remote.MonevaApiService
import com.example.moneva.data.remote.dto.CategoryDto
import com.example.moneva.data.remote.dto.CreateCategoryRequest
import com.example.moneva.data.remote.dto.DeleteCategoryResultDto
import com.example.moneva.data.remote.dto.UpdateCategoryRequest

class CategoryRepository(
    private val apiService: MonevaApiService,
    private val dataRefreshBus: DataRefreshBus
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

    suspend fun createCategory(name: String, type: String): ApiResult<CategoryDto> {
        return try {
            val response = apiService.createCategory(CreateCategoryRequest(name = name.trim(), type = type))
            val data = response.data
            if (response.success && data != null) {
                dataRefreshBus.notifyDataChanged()
                ApiResult.Success(data, response.message)
            } else {
                ApiResult.Error(message = response.message.ifBlank { "Gagal menambahkan kategori." })
            }
        } catch (e: Exception) {
            ApiErrorParser.fromThrowable(e)
        }
    }

    suspend fun updateCategory(id: String, name: String): ApiResult<CategoryDto> {
        return try {
            val response = apiService.updateCategory(id, UpdateCategoryRequest(name = name.trim()))
            val data = response.data
            if (response.success && data != null) {
                dataRefreshBus.notifyDataChanged()
                ApiResult.Success(data, response.message)
            } else {
                ApiResult.Error(message = response.message.ifBlank { "Gagal memperbarui kategori." })
            }
        } catch (e: Exception) {
            ApiErrorParser.fromThrowable(e)
        }
    }

    suspend fun deleteCategory(
        id: String,
        moveToCategoryId: String? = null
    ): ApiResult<DeleteCategoryResultDto> {
        return try {
            val response = apiService.deleteCategory(id, moveToCategoryId)
            if (response.success) {
                dataRefreshBus.notifyDataChanged()
                ApiResult.Success(response.data ?: DeleteCategoryResultDto(), response.message)
            } else {
                ApiResult.Error(message = response.message.ifBlank { "Gagal menghapus kategori." })
            }
        } catch (e: Exception) {
            ApiErrorParser.fromThrowable(e)
        }
    }
}
