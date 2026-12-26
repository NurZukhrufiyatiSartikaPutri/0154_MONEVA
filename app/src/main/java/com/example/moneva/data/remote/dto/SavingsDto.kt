package com.example.moneva.data.remote.dto

data class SavingsGoalsListDataDto(
    val goals: List<SavingsGoalDto> = emptyList()
)

data class SavingsContributionDto(
    val id: String,
    val goalId: String,
    val amount: Double = 0.0,
    val contributionDate: String = "",
    val note: String? = null,
    val createdAt: String? = null,
    val updatedAt: String? = null
)

data class SavingsGoalDetailDto(
    val id: String,
    val name: String,
    val targetAmount: Double = 0.0,
    val collectedAmount: Double = 0.0,
    val remainingAmount: Double = 0.0,
    val progressPercent: Int = 0,
    val targetDate: String? = null,
    val daysRemaining: Int? = null,
    val status: String = "Berjalan",
    val isOverdue: Boolean = false,
    val statusLabel: String = "Berjalan",
    val contributions: List<SavingsContributionDto> = emptyList()
) {
    fun toSummary(): SavingsGoalDto = SavingsGoalDto(
        id = id,
        name = name,
        targetAmount = targetAmount,
        collectedAmount = collectedAmount,
        remainingAmount = remainingAmount,
        progressPercent = progressPercent,
        targetDate = targetDate,
        daysRemaining = daysRemaining,
        status = status,
        isOverdue = isOverdue,
        statusLabel = statusLabel
    )
}

data class CreateSavingsGoalRequest(
    val name: String,
    val targetAmount: Double,
    val targetDate: String? = null,
    val initialAmount: Double = 0.0
)

data class UpdateSavingsGoalRequest(
    val name: String? = null,
    val targetAmount: Double? = null,
    // Kirim "" saat pengguna menghapus tanggal target agar dikonversi menjadi null oleh backend
    val targetDate: String? = null
)

data class CreateContributionRequest(
    val amount: Double,
    val contributionDate: String? = null,
    val note: String? = null
)

data class UpdateContributionRequest(
    val amount: Double? = null,
    val contributionDate: String? = null,
    val note: String? = null
)

data class ContributionMutationDataDto(
    val contribution: SavingsContributionDto? = null,
    val goal: SavingsGoalDto? = null
)
