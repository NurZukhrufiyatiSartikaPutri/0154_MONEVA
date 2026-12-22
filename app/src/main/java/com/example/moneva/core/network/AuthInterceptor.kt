package com.example.moneva.core.network

import com.example.moneva.core.session.SessionManager
import okhttp3.Interceptor
import okhttp3.Response

class AuthInterceptor(
    private val sessionManager: SessionManager
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val path = request.url.encodedPath
        val isPublicAuth = path.endsWith("/auth/login") || path.endsWith("/auth/register")
        val token = sessionManager.getCachedToken()

        val updatedRequest = if (!isPublicAuth && !token.isNullOrBlank()) {
            request.newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
        } else {
            request
        }

        return chain.proceed(updatedRequest)
    }
}
