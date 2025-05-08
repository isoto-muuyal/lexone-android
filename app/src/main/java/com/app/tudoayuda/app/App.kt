package com.app.tudoayuda.app

import android.app.Activity
import android.app.Application
import android.content.Context
import android.graphics.Typeface
import android.os.Build
import androidx.core.content.res.ResourcesCompat
import androidx.lifecycle.*
import com.app.tudoayuda.R
import com.app.tudoayuda.helper.LocaleManager
import com.app.tudoayuda.helper.SocketIO
import com.app.tudoayuda.helper.ThemeHelper
import com.app.tudoayuda.ui.splash.SplashActivity
import com.app.tudoayuda.utils.*
import com.stripe.android.PaymentConfiguration
import timber.log.Timber
import java.util.*


class App : Application(), LifecycleEventObserver {

    private var locale: Locale? = null

    companion object {
        val TAG = App::class.java.simpleName
        private var onAppForegrounded = false
        private var mCurrentActivity: Activity? = null
        private var isAppOpened: Boolean = false

        @Volatile
        private var mInstance: App? = null
        lateinit var mContext: Context

        @Synchronized
        fun getInstance(mContext: Context): App? {
            mInstance ?: synchronized(this) {
                this.mContext = mContext
                if (mInstance == null) {
                    mInstance = App()
                } else {
                    mInstance as App
                }
            }
            return mInstance
        }

        fun setCurrentActivity(activity: Activity?) {
            mCurrentActivity = activity
        }

        fun getCurrentActivity(): Activity? {
            return mCurrentActivity
        }
    }

    override fun onCreate() {
        super.onCreate()
        mContext = applicationContext
        mInstance = this
        isAppOpened = true
        ProcessLifecycleOwner.get().lifecycle.addObserver(this);
        Timber.plant(Timber.DebugTree())
        AppUtils.getInstance(mContext)
        AppPref.init(mContext)
        PrefUtils.init(mContext)
        StorageUtils.init(mContext)
        initTheme()  //uncomment to add Dark theme
        initGetSet()
        PaymentConfiguration.init(
            mContext,
            "pk_test_TYooMQauvdEDq54NiTphI7jx"
        )
    }

    private fun initTheme() {
        val themePref = AppUtils.getThemePref(applicationContext)
        ThemeHelper.applyTheme(themePref.getString(AppPref.TAG_THEME_PREF, "").toString())
    }

    private fun initGetSet() {
        if (PrefUtils.getBoolean(Constants.TAG_IS_LOGGED_IN, false)) {
            GetSet.setUserId(PrefUtils.getString(Constants.TAG_USER_ID, "").toString())
            GetSet.setName(PrefUtils.getString(Constants.TAG_NAME, "").toString())
            GetSet.setEmail(PrefUtils.getString(Constants.TAG_EMAIL, "").toString())
            GetSet.setMobile(PrefUtils.getString(Constants.TAG_MOBILE, "").toString())
            GetSet.setUserImage(
                PrefUtils.getString(Constants.TAG_USER_IMAGE, "").toString()
            )
            GetSet.setLocation(
                PrefUtils.getString(Constants.TAG_LOCATION, "").toString()
            )
            GetSet.setLoggedIn(PrefUtils.getBoolean(Constants.TAG_IS_LOGGED_IN, false))
        }
    }

    override fun attachBaseContext(base: Context) {
        AppPref.init(base)
        PrefUtils.init(base)
        StorageUtils.init(base)
        super.attachBaseContext(LocaleManager.setLocale(base));
    }

    override fun onStateChanged(source: LifecycleOwner, event: Lifecycle.Event) {
        if (event == Lifecycle.Event.ON_START) {
            onAppForegrounded = true
            if (getCurrentActivity() !is SplashActivity && GetSet.getLoggedIn()) {
                SocketIO.getInstance(this)
            }
        } else if (event == Lifecycle.Event.ON_STOP) {
            onAppForegrounded = false
            /*val socketIO = SocketIO.getInstance(this)
            Handler().postDelayed(Runnable {
                socketIO?.disconnect()
            }, 1000)*/
        } else if (event == Lifecycle.Event.ON_DESTROY) {

        }
    }

    fun isOnAppForegrounded(): Boolean {
        return onAppForegrounded
    }

    public fun getRegularFont(): Typeface? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            mContext.resources.getFont(R.font.font_regular)
        } else {
            mContext.let { ResourcesCompat.getFont(it, R.font.font_regular) }
        }
    }

    public fun getBoldFont(): Typeface? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            mContext.resources.getFont(R.font.font_bold)
        } else {
            mContext.let { ResourcesCompat.getFont(it, R.font.font_bold) }
        }
    }

    public fun getItalicFont(): Typeface? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            mContext.resources.getFont(R.font.font_italic)
        } else {
            mContext.let { ResourcesCompat.getFont(it, R.font.font_italic) }
        }
    }
}