package com.app.tudoayuda.utils

import android.content.Context
import android.content.SharedPreferences


object PrefUtils {

    private lateinit var preferences: SharedPreferences
    private const val PREFERENCE_NAME = "APP_PREF"
    private const val PRIVATE_MODE = 0

    fun init(context: Context) {
        preferences =
            context.getSharedPreferences(PREFERENCE_NAME, PRIVATE_MODE)
    }

    fun save(key: String, value: Boolean) {
        preferences.edit().putBoolean(key, value).apply()
    }

    fun save(key: String, value: Float) {
        preferences.edit().putFloat(key, value).apply()
    }

    fun save(key: String, value: Int) {
        preferences.edit().putInt(key, value).apply()
    }

    fun save(key: String, value: Long) {
        preferences.edit().putLong(key, value).apply()
    }

    fun save(key: String, value: String) {
        preferences.edit().putString(key, value).apply()
    }

    fun save(key: String, value: Set<String>) {
        preferences.edit().putStringSet(key, value).apply()
    }

    fun getBoolean(key: String, defValue: Boolean): Boolean {
        return preferences.getBoolean(key, defValue)
    }

    fun getFloat(key: String, defValue: Float): Float {
        return try {
            preferences.getFloat(key, defValue)
        } catch (ex: ClassCastException) {
            preferences.getString(key, defValue.toString())!!.toFloat()
        }
    }

    fun getInt(key: String, defValue: Int): Int {
        return try {
            preferences.getInt(key, defValue)
        } catch (ex: ClassCastException) {
            preferences.getString(key, defValue.toString())!!.toInt()
        }
    }

    fun getLong(key: String, defValue: Long): Long {
        return try {
            preferences.getLong(key, defValue)
        } catch (ex: ClassCastException) {
            preferences.getString(key, defValue.toString())!!.toLong()
        }
    }

    public fun getString(key: String, defValue: String): String? {
        return preferences.getString(key, defValue)
    }

    fun getStringSet(key: String, defValue: Set<String>): Set<String>? {
        return preferences.getStringSet(key, defValue)
    }

    fun getAll(): MutableMap<String, *>? {
        return preferences.all
    }

    fun remove(key: String) {
        preferences.edit().remove(key).apply()
    }

    fun clear() {
        preferences.edit().clear().apply()
    }

}