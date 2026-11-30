package com.zmjg.wages.data.manager

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class SessionManager(context: Context) {
    
    private val prefs: SharedPreferences = context.getSharedPreferences(
        PREFS_NAME, Context.MODE_PRIVATE
    )
    
    private val _isLoggedIn = MutableStateFlow(false)
    val isLoggedIn = _isLoggedIn.asStateFlow()

    init {
        _isLoggedIn.value = !prefs.getString(KEY_SESSION_TOKEN, null).isNullOrEmpty()
    }
    
    var userId: Int
        get() = prefs.getInt(KEY_USER_ID, 0)
        set(value) = prefs.edit { putInt(KEY_USER_ID, value) }
    
    var userName: String
        get() = prefs.getString(KEY_USER_NAME, "")!!
        set(value) = prefs.edit { putString(KEY_USER_NAME, value) }
    
    var sessionToken: String?
        get() = prefs.getString(KEY_SESSION_TOKEN, null)
        set(value) {
            prefs.edit { putString(KEY_SESSION_TOKEN, value) }
            updateLoginState()
        }
    
    fun saveUser(id: Int, name: String, token: String) {
        prefs.edit {
            putInt(KEY_USER_ID, id)
            putString(KEY_USER_NAME, name)
            putString(KEY_SESSION_TOKEN, token)
        }
        updateLoginState()
    }
    
    fun logout() {
        prefs.edit { clear() }
        updateLoginState()
    }
    
    private fun updateLoginState() {
        _isLoggedIn.value = !sessionToken.isNullOrEmpty()
    }
    
    companion object {
        private const val PREFS_NAME = "wages_prefs"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_USER_NAME = "user_name"
        private const val KEY_SESSION_TOKEN = "session_token"
    }
}
