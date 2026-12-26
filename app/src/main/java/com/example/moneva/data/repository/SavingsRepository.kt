package com.example.moneva.data.repository

import com.example.moneva.core.network.ApiErrorParser
import com.example.moneva.core.network.ApiResult
import com.example.moneva.core.network.DataRefreshBus
import com.example.moneva.data.remote.MonevaApiService
import com.example.moneva.data.remote.dto.ContributionMutationDataDto
import com.example.moneva.data.remote.dto.CreateContributionRequest
import com.example.moneva.data.remote.dto.CreateSavingsGoalRequest
import com.example.moneva.data.remote.dto.SavingsGoalDetailDto
import com.example.moneva.data.remote.dto.SavingsGoalDto
import com.example.moneva.data.remote.dto.UpdateContributionRequest
import com.example.moneva.data.remote.dto.UpdateSavingsGoalRequest

class SavingsRepository(
    private val apiService: MonevaApiService,
    private val dataRefreshBus: DataRefreshBus
) {
    suspend fun getGoals(): ApiResult<List<SavingsGoalDto>> {
        return try {
            val response = apiService.getSavingsGoals()
            val data = response.data
            if (response.success && data != null) {
                ApiResult.Success(data.goals, response.message)
            } else {
                ApiResult.Error(message = response.message.ifBlank { "Gagal memuat daftar target tabungan." })
            }
        } catch (e: Exception) {
            ApiErrorParser.fromThrowable(e)
        }
    }

    suspend fun getGoalDetail(id: String): ApiResult<SavingsGoalDetailDto> {
        return try {
            val response = apiService.getSavingsGoalDetail(id)
            val data = response.data
            if (response.success && data != null) {
                ApiResult.Success(data, response.message)
            } else {
                ApiResult.Error(message = response.message.ifBlank { "Gagal memuat detail target tabungan." })
            }
        } catch (e: Exception) {
            ApiErrorParser.fromThrowable(e)
        }
    }

    suspend fun createGoal(
        name: String,
        targetAmount: Double,
        targetDate: String?,
        initialAmount: Double
    ): ApiResult<SavingsGoalDto> {
        return try {
            val response = apiService.createSavingsGoal(
                CreateSavingsGoalRequest(
                    name = name.trim(),
                    targetAmount = targetAmount,
                    targetDate = targetDate?.ifBlank { null },
                    initialAmount = initialAmount
                )
            )
            val data = response.data
            if (response.success && data != null) {
                dataRefreshBus.notifyDataChanged()
                ApiResult.Success(data, response.message)
            } else {
                ApiResult.Error(message = response.message.ifBlank { "Gagal membuat target tabungan." })
            }
        } catch (e: Exception) {
            ApiErrorParser.fromThrowable(e)
        }
    }

    suspend fun updateGoal(
        id: String,
        name: String,
        targetAmount: Double,
        targetDate: String?
    ): ApiResult<SavingsGoalDto> {
        return try {
            val response = apiService.updateSavingsGoal(
                id,
                UpdateSavingsGoalRequest(
                    name = name.trim(),
                    targetAmount = targetAmount,
                    // "" dihapus menjadi null di server (bila null akan dihilangkan oleh Gson)
                    targetDate = targetDate ?: ""
                )
            )
            val data = response.data
            if (response.success && data != null) {
                dataRefreshBus.notifyDataChanged()
                ApiResult.Success(data, response.message)
            } else {
                ApiResult.Error(message = response.message.ifBlank { "Gagal memperbarui target tabungan." })
            }
        } catch (e: Exception) {
            ApiErrorParser.fromThrowable(e)
        }
    }

    suspend fun deleteGoal(id: String): ApiResult<Unit> {
        return try {
            val response = apiService.deleteSavingsGoal(id)
            if (response.success) {
                dataRefreshBus.notifyDataChanged()
                ApiResult.Success(Unit, response.message)
            } else {
                ApiResult.Error(message = response.message.ifBlank { "Gagal menghapus target tabungan." })
            }
        } catch (e: Exception) {
            ApiErrorParser.fromThrowable(e)
        }
    }

    suspend fun addContribution(
        goalId: String,
        amount: Double,
        contributionDate: String,
        note: String?
    ): ApiResult<ContributionMutationDataDto> {
        return try {
            val response = apiService.addSavingsContribution(
                goalId,
                CreateContributionRequest(
                    amount = amount,
                    contributionDate = contributionDate,
                    note = note?.trim()?.ifBlank { null }
                )
            )
            val data = response.data
            if (response.success && data != null) {
                dataRefreshBus.notifyDataChanged()
                ApiResult.Success(data, response.message)
            } else {
                ApiResult.Error(message = response.message.ifBlank { "Gagal menambahkan setoran." })
            }
        } catch (e: Exception) {
            ApiErrorParser.fromThrowable(e)
        }
    }

    suspend fun updateContribution(
        goalId: String,
        contributionId: String,
        amount: Double,
        contributionDate: String,
        note: String?
    ): ApiResult<ContributionMutationDataDto> {
        return try {
            val response = apiService.updateSavingsContribution(
                goalId,
                contributionId,
                UpdateContributionRequest(
                    amount = amount,
                    contributionDate = contributionDate,
                    note = note?.trim().orEmpty()
                )
            )
            val data = response.data
            if (response.success && data != null) {
                dataRefreshBus.notifyDataChanged()
                ApiResult.Success(data, response.message)
            } else {
                ApiResult.Error(message = response.message.ifBlank { "Gagal memperbarui setoran." })
            }
        } catch (e: Exception) {
            ApiErrorParser.fromThrowable(e)
        }
    }

    suspend fun deleteContribution(
        goalId: String,
        contributionId: String
    ): ApiResult<ContributionMutationDataDto> {
        return try {
            val response = apiService.deleteSavingsContribution(goalId, contributionId)
            val data = response.data
            if (response.success && data != null) {
                dataRefreshBus.notifyDataChanged()
                ApiResult.Success(data, response.message)
            } else {
                ApiResult.Error(message = response.message.ifBlank { "Gagal menghapus setoran." })
            }
        } catch (e: Exception) {
            ApiErrorParser.fromThrowable(e)
        }
    }
}
