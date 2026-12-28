package com.example.moneva.core.network

import com.example.moneva.BuildConfig
import com.example.moneva.core.session.SessionManager
import com.example.moneva.data.remote.dto.ApiResponse
import com.example.moneva.data.remote.dto.LoginResponseData
import com.example.moneva.data.remote.dto.RefreshTokenRequest
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.Route
import java.util.concurrent.TimeUnit

/**
 * Authenticator OkHttp untuk memperbarui Access Token secara otomatis memakai Refresh Token saat menerima 401.
 */
class TokenAuthenticator(
    private val sessionManager: SessionManager
) : Authenticator {

    private val gson = Gson()
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val refreshClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    override fun authenticate(route: Route?, response: Response): Request? {
        val path = response.request.url.encodedPath
        if (
            path.endsWith("/auth/login") ||
            path.endsWith("/auth/register") ||
            path.endsWith("/auth/refresh") ||
            response.request.header(HEADER_REFRESHED) == "true"
        ) {
            return null
        }

        synchronized(this) {
            val requestToken = response.request.header("Authorization")?.removePrefix("Bearer ")?.trim()
            val latestToken = sessionManager.getCachedToken()
            if (!latestToken.isNullOrBlank() && latestToken != requestToken) {
                return response.request.newBuilder()
                    .header("Authorization", "Bearer $latestToken")
                    .header(HEADER_REFRESHED, "true")
                    .build()
            }

            val refreshToken = runBlocking { sessionManager.getRefreshToken() } ?: return null
            if (refreshToken.isBlank()) return null

            val payload = gson.toJson(RefreshTokenRequest(refreshToken))
            val refreshRequest = Request.Builder()
                .url("${BuildConfig.API_BASE_URL}auth/refresh")
                .post(payload.toRequestBody(jsonMediaType))
                .build()

            return try {
                refreshClient.newCall(refreshRequest).execute().use { refreshResponse ->
                    if (!refreshResponse.isSuccessful) return null
                    val bodyString = refreshResponse.body?.string() ?: return null
                    val type = object : TypeToken<ApiResponse<LoginResponseData>>() {}.type
                    val parsed: ApiResponse<LoginResponseData>? = gson.fromJson(bodyString, type)
                    val newData = parsed?.data ?: return null
                    if (newData.token.isBlank()) return null

                    runBlocking {
                        sessionManager.updateTokens(newData.token, newData.refreshToken)
                    }
                    response.request.newBuilder()
                        .header("Authorization", "Bearer ${newData.token}")
                        .header(HEADER_REFRESHED, "true")
                        .build()
                }
            } catch (_: Exception) {
                null
            }
        }
    }

    private companion object {
        const val HEADER_REFRESHED = "X-Token-Refreshed"
    }
}
