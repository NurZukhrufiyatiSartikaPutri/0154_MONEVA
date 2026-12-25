package com.example.moneva.data.remote.dto

data class BudgetsListDataDto(
    val month: String = "",
    val periodMonth: String = "",
    val budgets: List<BudgetDto> = emptyList()
)

data class CreateBudgetRequest(
    val categoryId: String,
    val limitAmount: Double,
    val periodMonth: String,
    val alertThreshold: Int = 80
)

data class UpdateBudgetRequest(
    val limitAmount: Double? = null,
    val alertThreshold: Int? = null
)
