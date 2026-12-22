package com.example.moneva.data.remote.dto

data class ApiResponse<T>(
    val success: Boolean,
    val message: String = "",
    val data: T? = null
)

data class ApiErrorResponse(
    val success: Boolean = false,
    val message: String = "",
    val code: String? = null,
    val errors: List<FieldError>? = null
)

data class FieldError(
    val field: String,
    val message: String
)
