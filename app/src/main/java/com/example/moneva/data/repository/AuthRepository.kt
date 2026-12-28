package com.example.moneva.data.repository

import com.example.moneva.core.network.ApiErrorParser
import com.example.moneva.core.network.ApiResult
import com.example.moneva.core.session.SessionManager
import com.example.moneva.core.session.UserSession
import com.example.moneva.data.remote.MonevaApiService
import com.example.moneva.data.remote.dto.ChangePasswordRequest
import com.example.moneva.data.remote.dto.LoginRequest
import com.example.moneva.data.remote.dto.RefreshTokenRequest
import com.example.moneva.data.remote.dto.RegisterRequest
import com.example.moneva.data.remote.dto.UserDto
import kotlinx.coroutines.flow.Flow

class AuthRepository(
    private val apiService: MonevaApiService,
    private val sessionManager: SessionManager
) {
    val sessionFlow: Flow<UserSession?> = sessionManager.sessionFlow

    suspend fun hasActiveSession(): Boolean = !sessionManager.getToken().isNullOrBlank()

    suspend fun register(name: String, email: String, password: String): ApiResult<UserDto> {
        return try {
            val response = apiService.register(
                RegisterRequest(name = name.trim(), email = email.trim(), password = password)
            )
            val user = response.data?.user
            if (response.success && user != null) {
                ApiResult.Success(user, response.message)
            } else {
                ApiResult.Error(message = response.message.ifBlank { "Registrasi gagal." })
            }
        } catch (e: Exception) {
            ApiErrorParser.fromThrowable(e)
        }
    }

    suspend fun login(email: String, password: String): ApiResult<UserSession> {
        return try {
            val response = apiService.login(
                LoginRequest(email = email.trim(), password = password)
            )
            val data = response.data
            if (response.success && data != null) {
                val session = UserSession(
                    token = data.token,
                    refreshToken = data.refreshToken,
                    userId = data.user.id,
                    userName = data.user.name,
                    userEmail = data.user.email
                )
                sessionManager.saveSession(session)
                ApiResult.Success(session, response.message)
            } else {
                ApiResult.Error(message = response.message.ifBlank { "Email atau kata sandi salah." })
            }
        } catch (e: Exception) {
            ApiErrorParser.fromThrowable(e)
        }
    }

    suspend fun changePassword(oldPassword: String, newPassword: String): ApiResult<Unit> {
        return try {
            val response = apiService.changePassword(
                ChangePasswordRequest(oldPassword = oldPassword, newPassword = newPassword)
            )
            if (response.success) {
                ApiResult.Success(Unit, response.message)
            } else {
                ApiResult.Error(message = response.message.ifBlank { "Gagal mengubah kata sandi." })
            }
        } catch (e: Exception) {
            ApiErrorParser.fromThrowable(e)
        }
    }

    suspend fun refreshSession(): ApiResult<UserSession> {
        val currentRefresh = sessionManager.getRefreshToken()
            ?: return ApiResult.Error(statusCode = 401, message = "Sesi berakhir, silakan masuk kembali.")
        return try {
            val response = apiService.refreshToken(RefreshTokenRequest(currentRefresh))
            val data = response.data
            if (response.success && data != null) {
                val session = UserSession(
                    token = data.token,
                    refreshToken = data.refreshToken,
                    userId = data.user.id,
                    userName = data.user.name,
                    userEmail = data.user.email
                )
                sessionManager.saveSession(session)
                ApiResult.Success(session, response.message)
            } else {
                ApiResult.Error(statusCode = 401, message = response.message.ifBlank { "Gagal memperbarui sesi." })
            }
        } catch (e: Exception) {
            ApiErrorParser.fromThrowable(e)
        }
    }

    suspend fun logout() {
        runCatching { apiService.logout() }
        sessionManager.clearSession()
    }
}
