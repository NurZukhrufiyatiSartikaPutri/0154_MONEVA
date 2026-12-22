package com.example.moneva.core.session

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.sessionDataStore: DataStore<Preferences> by preferencesDataStore(name = "moneva_session")

data class UserSession(
    val token: String,
    val userId: String,
    val userName: String,
    val userEmail: String
)

class SessionManager(private val context: Context) {

    @Volatile
    private var cachedToken: String? = null

    val sessionFlow: Flow<UserSession?> = context.sessionDataStore.data.map { prefs ->
        val token = prefs[KEY_TOKEN]
        if (token.isNullOrBlank()) {
            null
        } else {
            cachedToken = token
            UserSession(
                token = token,
                userId = prefs[KEY_USER_ID].orEmpty(),
                userName = prefs[KEY_USER_NAME].orEmpty(),
                userEmail = prefs[KEY_USER_EMAIL].orEmpty()
            )
        }
    }

    fun getCachedToken(): String? = cachedToken

    suspend fun getToken(): String? {
        val token = sessionFlow.first()?.token
        cachedToken = token
        return token
    }

    suspend fun saveSession(session: UserSession) {
        cachedToken = session.token
        context.sessionDataStore.edit { prefs ->
            prefs[KEY_TOKEN] = session.token
            prefs[KEY_USER_ID] = session.userId
            prefs[KEY_USER_NAME] = session.userName
            prefs[KEY_USER_EMAIL] = session.userEmail
        }
    }

    suspend fun clearSession() {
        cachedToken = null
        context.sessionDataStore.edit { prefs ->
            prefs.remove(KEY_TOKEN)
            prefs.remove(KEY_USER_ID)
            prefs.remove(KEY_USER_NAME)
            prefs.remove(KEY_USER_EMAIL)
        }
    }

    fun clearCachedTokenImmediate() {
        cachedToken = null
    }

    private companion object {
        val KEY_TOKEN = stringPreferencesKey("jwt_token")
        val KEY_USER_ID = stringPreferencesKey("user_id")
        val KEY_USER_NAME = stringPreferencesKey("user_name")
        val KEY_USER_EMAIL = stringPreferencesKey("user_email")
    }
}
