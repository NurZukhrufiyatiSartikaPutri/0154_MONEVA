package com.example.moneva.core.network

import com.example.moneva.data.remote.dto.ErrorDetails

sealed interface ApiResult<out T> {
    data class Success<T>(val data: T, val message: String = "") : ApiResult<T>
    data class Error(
        val statusCode: Int? = null,
        val message: String,
        val code: String? = null,
        val fieldErrors: Map<String, String> = emptyMap(),
        val details: ErrorDetails? = null
    ) : ApiResult<Nothing>
}
