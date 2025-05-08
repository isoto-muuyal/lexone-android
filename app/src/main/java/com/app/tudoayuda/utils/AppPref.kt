package com.app.tudoayuda.utils

import android.content.Context
import android.content.SharedPreferences

object AppPref {
    private val TAG: String = AppPref::class.java.simpleName
    private lateinit var preferences: SharedPreferences
    const val PREFERENCE_NAME = "LANGUAGE_PREF"
    const val TAG_THEME_PREF = "THEME_PREF"
    const val PRIVATE_MODE = 0

    fun init(context: Context) {
        preferences =
            context.getSharedPreferences(PREFERENCE_NAME, PRIVATE_MODE)
    }

    fun save(key: String, value: String) {
        preferences.edit().putString(key, value).apply()
    }

    fun getString(key: String, defValue: String): String? {
        return preferences.getString(key, defValue)
    }
}