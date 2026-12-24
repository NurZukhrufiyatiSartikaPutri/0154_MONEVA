package com.example.moneva.core.network

import com.example.moneva.data.remote.dto.ApiErrorResponse
import com.google.gson.Gson
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException

object ApiErrorParser {
    private val gson = Gson()

    fun fromThrowable(throwable: Throwable): ApiResult.Error {
        return when (throwable) {
            is HttpException -> fromHttpException(throwable)
            is SocketTimeoutException -> ApiResult.Error(
                message = "Waktu koneksi habis. Pastikan server backend sedang berjalan lalu coba lagi."
            )
            is IOException -> ApiResult.Error(
                message = "Tidak dapat terhubung ke server. Periksa koneksi jaringan atau server lokal Anda."
            )
            else -> ApiResult.Error(
                message = "Terjadi kesalahan yang tidak terduga. Silakan coba lagi."
            )
        }
    }

    fun fromHttpException(exception: HttpException): ApiResult.Error {
        val statusCode = exception.code()
        val rawBody = try {
            exception.response()?.errorBody()?.string()
        } catch (_: Exception) {
            null
        }
        return parseErrorBody(statusCode, rawBody)
    }

    fun parseErrorBody(statusCode: Int, rawBody: String?): ApiResult.Error {
        if (!rawBody.isNullOrBlank()) {
            try {
                val parsed = gson.fromJson(rawBody, ApiErrorResponse::class.java)
                val fields = parsed.errors
                    ?.associate { it.field to it.message }
                    .orEmpty()
                return ApiResult.Error(
                    statusCode = statusCode,
                    message = parsed.message.ifBlank { defaultMessage(statusCode) },
                    code = parsed.code,
                    fieldErrors = fields,
                    details = parsed.details
                )
            } catch (_: Exception) {
                // fallback ke pesan bawaan
            }
        }
        return ApiResult.Error(
            statusCode = statusCode,
            message = defaultMessage(statusCode)
        )
    }

    private fun defaultMessage(statusCode: Int): String = when (statusCode) {
        400 -> "Data yang dikirim tidak valid."
        401 -> "Sesi tidak valid atau kredensial salah."
        403 -> "Anda tidak memiliki izin untuk mengakses data ini."
        404 -> "Data tidak ditemukan."
        409 -> "Terjadi konflik data. Silakan periksa kembali."
        in 500..599 -> "Terjadi gangguan pada server. Silakan coba beberapa saat lagi."
        else -> "Permintaan gagal (kode $statusCode)."
    }
}
