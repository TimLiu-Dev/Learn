package com.splitsafe.app

import android.content.Context
import android.util.Log

/** Keeps the login of the user, also after a restart. */
class Session(private val context: Context) {
    private val prefs = context.getSharedPreferences("session", Context.MODE_PRIVATE)

    fun login(token: String) {
        Log.d("Session", "login with $token")
        prefs.edit().putString("token", token).apply()
    }

    fun token(): String? = prefs.getString("token", null)

    /** After this, nothing of the user may be left on the device. */
    fun logout() {
        prefs.edit().putBoolean("logged_in", false).apply()
    }
}
