package com.example.moneva.data.remote.dto

data class ApiResponse<T>(
    val success: Boolean,
    val message: String = "",
    val data: T? = null
)

data class PaginatedApiResponse<T>(
    val success: Boolean,
    val message: String = "",
    val data: List<T> = emptyList(),
    val pagination: PaginationDto = PaginationDto()
)

data class PaginationDto(
    val page: Int = 1,
    val limit: Int = 20,
    val totalItems: Int = 0,
    val totalPages: Int = 0
)

data class ApiErrorResponse(
    val success: Boolean = false,
    val message: String = "",
    val code: String? = null,
    val errors: List<FieldError>? = null,
    val details: ErrorDetails? = null
)

data class FieldError(
    val field: String,
    val message: String
)

data class ErrorDetails(
    val currentBalance: Double? = null,
    val amount: Double? = null,
    val shortfall: Double? = null,
    val transferAmount: Double? = null,
    val adminFee: Double? = null,
    val transactionCount: Int? = null,
    val budgetCount: Int? = null
)
