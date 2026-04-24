package com.cobranzapro.util

import android.content.Context
import android.content.SharedPreferences

class SessionManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("cobranza_session", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_TOKEN = "auth_token"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_USERNAME = "username"
        private const val KEY_IS_LOGGED = "is_logged_in"
        private const val KEY_ROLE = "user_role"

        const val ROLE_ADMIN = "admin"
        const val ROLE_OWNER = "owner"
    }

    fun saveSession(token: String, userId: Int, username: String, role: String = ROLE_ADMIN) {
        prefs.edit()
            .putString(KEY_TOKEN, token)
            .putInt(KEY_USER_ID, userId)
            .putString(KEY_USERNAME, username)
            .putString(KEY_ROLE, role)
            .putBoolean(KEY_IS_LOGGED, true)
            .apply()
    }

    fun getToken(): String? = prefs.getString(KEY_TOKEN, null)
    fun getUserId(): Int = prefs.getInt(KEY_USER_ID, -1)
    fun getUsername(): String = prefs.getString(KEY_USERNAME, "Admin") ?: "Admin"
    fun getRole(): String = prefs.getString(KEY_ROLE, ROLE_ADMIN) ?: ROLE_ADMIN
    fun isLoggedIn(): Boolean = prefs.getBoolean(KEY_IS_LOGGED, false)
    fun isOwner(): Boolean = getRole() == ROLE_OWNER

    fun clearSession() {
        prefs.edit().clear().apply()
    }

    fun saveOfflineCredentials(username: String, passwordHash: String) {
        prefs.edit()
            .putString("offline_user", username)
            .putString("offline_pass_hash", passwordHash)
            .apply()
    }

    fun getOfflineUser(): String? = prefs.getString("offline_user", null)
    fun getOfflinePassHash(): String? = prefs.getString("offline_pass_hash", null)
}
