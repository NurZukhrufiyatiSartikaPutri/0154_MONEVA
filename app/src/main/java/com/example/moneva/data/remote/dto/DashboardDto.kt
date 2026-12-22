package com.example.moneva.data.remote.dto

data class DashboardDto(
    val totalBalance: Double = 0.0,
    val sources: List<MoneySourceDto> = emptyList(),
    val monthlySummary: MonthlySummaryDto = MonthlySummaryDto(),
    val budgetAlerts: List<BudgetDto> = emptyList(),
    val recentTransactions: List<TransactionDto> = emptyList(),
    val activeSavingsGoals: List<SavingsGoalDto> = emptyList()
)

data class MoneySourceDto(
    val id: String,
    val name: String,
    val type: String, // BANK, EWALLET, CASH
    val initialBalance: Double = 0.0,
    val currentBalance: Double = 0.0,
    val isActive: Boolean = true
)

data class MonthlySummaryDto(
    val month: String = "",
    val totalIncome: Double = 0.0,
    val totalExpense: Double = 0.0,
    val netCashflow: Double = 0.0
)

data class CategoryBriefDto(
    val id: String,
    val name: String,
    val type: String
)

data class SourceBriefDto(
    val id: String,
    val name: String,
    val type: String
)

data class BudgetDto(
    val id: String,
    val categoryId: String,
    val category: CategoryBriefDto? = null,
    val limitAmount: Double = 0.0,
    val periodMonth: String = "",
    val month: String = "",
    val alertThreshold: Int = 80,
    val usedAmount: Double = 0.0,
    val remainingAmount: Double = 0.0,
    val usedPercent: Int = 0,
    val status: String = "SAFE" // SAFE, NEAR_LIMIT, EXCEEDED
)

data class TransactionDto(
    val id: String,
    val type: String, // INCOME, EXPENSE
    val amount: Double = 0.0,
    val trxDate: String = "",
    val note: String? = null,
    val sourceId: String = "",
    val categoryId: String = "",
    val transferId: String? = null,
    val source: SourceBriefDto? = null,
    val category: CategoryBriefDto? = null
)

data class SavingsGoalDto(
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
    val statusLabel: String = "Berjalan"
)
