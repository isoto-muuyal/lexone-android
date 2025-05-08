package com.app.tudoayuda.helper

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import com.app.tudoayuda.utils.AppPref
import com.app.tudoayuda.utils.Constants
import java.util.*


/*
Thanks to this Kotlin class you can force the Locale in any activity in your application
Example of call from an activity : LocaleManager.setNewLocale(this@YourActivityName, "en")
Don't forget to override attachBaseContext() and onConfigurationChanged() in App.kt class
Original work : https://gist.github.com/Jasonlhy/f6d1211c4f848a3f685bd2d28c6e2eb5
*/

object LocaleManager {

    val TAG = LocaleManager::class.java.simpleName

    fun setLocale(c: Context): Context {
        val savedLanguage = getLanguageCode(c)
        return savedLanguage?.let { updateResources(c, it) } ?: c
    }

    fun setNewLocale(c: Context, langCode: String): Context {
        persistLanguage(c, langCode)
        return updateResources(c, langCode)
    }

    fun setNewLocale(c: Context, newLocale: Locale): Context {
        persistLanguage(c, newLocale.toString())
        return updateResources(c, newLocale)
    }

    fun getLanguageCode(c: Context): String? {
        return AppPref.getString(Constants.TAG_LANGUAGE_CODE, Constants.DEFAULT_LANGUAGE_CODE)
    }

    @SuppressLint("ApplySharedPref")
    private fun persistLanguage(c: Context, langCode: String) {
        AppPref.save(Constants.TAG_LANGUAGE_CODE, langCode)
    }

    private fun updateResources(context: Context, language: String): Context {
        val locale = Locale(language)
        Locale.setDefault(locale)
        return updateResources(context, locale)
    }

    @Suppress("DEPRECATION")
    private fun updateResources(context: Context, locale: Locale): Context {
        var mContext = context
        val res = mContext.resources
        val config = Configuration(res.configuration)
        config.setLocale(locale)
        mContext = mContext.createConfigurationContext(config)
        return mContext
    }

    fun getLocale(res: Resources): Locale {
        val config = res.configuration
        return if (Build.VERSION.SDK_INT >= 24) config.locales.get(0) else config.locale
    }

    fun isRTL(): Boolean {
        return Locale.getDefault().language == "ar"
    }

}