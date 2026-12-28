package com.example.moneva.core.network

import com.example.moneva.core.session.SessionManager
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Handler global 401: hapus token lokal dan beri tahu UI untuk auto-logout ke halaman Login (REQ-AUTH-6).
 * Endpoint login/register dikecualikan karena 401 di sana berarti kredensial salah.
 */
class UnauthorizedInterceptor(
    private val sessionManager: SessionManager,
    private val sessionEventBus: SessionEventBus
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val response = chain.proceed(request)
        val path = request.url.encodedPath
        val isAuthEndpoint = path.endsWith("/auth/login") ||
            path.endsWith("/auth/register") ||
            path.endsWith("/auth/refresh")

        if (response.code == 401 && !isAuthEndpoint) {
            sessionManager.clearCachedTokenImmediate()
            runBlocking { sessionManager.clearSession() }
            sessionEventBus.emitUnauthorized()
        }

        return response
    }
}
