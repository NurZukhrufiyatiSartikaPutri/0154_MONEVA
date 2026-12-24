package com.example.moneva.data.remote.dto

data class BudgetAlertDto(
    val budgetId: String? = null,
    val categoryId: String? = null,
    val categoryName: String? = null,
    val periodMonth: String? = null,
    val status: String? = null, // NEAR_LIMIT, EXCEEDED
    val usedPercent: Int = 0,
    val alertThreshold: Int = 80,
    val limitAmount: Double = 0.0,
    val usedAmount: Double = 0.0
)

data class TransactionMutationResponse(
    val success: Boolean,
    val message: String = "",
    val data: TransactionDto? = null,
    val budgetAlert: BudgetAlertDto? = null
)

data class CreateTransactionRequest(
    val type: String, // INCOME, EXPENSE
    val amount: Double,
    val sourceId: String,
    val categoryId: String,
    val trxDate: String,
    val note: String? = null,
    val confirmOverdraft: Boolean? = null
)

data class UpdateTransactionRequest(
    val type: String? = null,
    val amount: Double? = null,
    val sourceId: String? = null,
    val categoryId: String? = null,
    val trxDate: String? = null,
    val note: String? = null,
    val confirmOverdraft: Boolean? = null
)
