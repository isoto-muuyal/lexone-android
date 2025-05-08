package com.app.tudoayuda.helper.location

import android.app.ActivityManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.google.android.gms.location.LocationResult
import com.app.tudoayuda.api.ApiInterface
import com.app.tudoayuda.helper.LocaleManager
import com.app.tudoayuda.helper.SocketIO
import com.app.tudoayuda.helper.callback.GetAddressListener
import com.app.tudoayuda.ui.location.LocationHelper
import com.app.tudoayuda.utils.Constants
import com.app.tudoayuda.utils.GetSet
import com.app.tudoayuda.utils.PrefUtils
import timber.log.Timber

/**
 * Receiver for handling location updates.
 *
 * For apps targeting API level O and above
 * {@link android.app.PendingIntent#getBroadcast(Context, int, Intent, int)} should be used when
 * requesting location updates in the background. Due to limits on background services,
 * {@link android.app.PendingIntent#getService(Context, int, Intent, int)} should NOT be used.
 *
 *  Note: Apps running on "O" devices (regardless of targetSdkVersion) may receive updates
 *  less frequently than the interval specified in the
 *  {@link com.google.android.gms.location.LocationRequest} when the app is no longer in the
 *  foreground.
 */
class LocationUpdatesBroadcastReceiver : BroadcastReceiver() {
    lateinit var apiInterface: ApiInterface

    val listener: GetAddressListener = object : GetAddressListener {
        override fun onGetAddress(mContext: Context, location: String, lat: Double, lng: Double) {
            Timber.tag(TAG).d("onGetAddress: %s", location)
            if (!GetSet.getUserId().isNullOrEmpty() && PrefUtils.getString(
                    Constants.TAG_USER_TYPE,
                    ""
                ).equals(Constants.TAG_TASKER) && com.app.tudoayuda.api.AdminData.LIVE_TRACKING
            ) {
                SocketIO.sendLocations(mContext, location, lat, lng)
            }
        }
    }

    override fun onReceive(mContext: Context, intent: Intent) {
        if (intent.action == ACTION_PROCESS_UPDATES && com.app.tudoayuda.api.AdminData.LIVE_TRACKING) {
            LocationResult.extractResult(intent)?.let { locationResult ->
                val location = locationResult.lastLocation
                if (location != null) {
                    LocationHelper.getAddressFromLatLng(
                        mContext,
                        location.latitude,
                        location.longitude,
                        listener,
                        LocaleManager.getLocale(mContext.resources)
                    )
                }
            }
        }
    }

    // Note: This function's implementation is only for debugging purposes. If you are going to do
    // this in a production app, you should instead track the state of all your activities in a
    // process via android.app.Application.ActivityLifecycleCallbacks's
    // unregisterActivityLifecycleCallbacks(). For more information, check out the link:
    // https://developer.android.com/reference/android/app/Application.html#unregisterActivityLifecycleCallbacks(android.app.Application.ActivityLifecycleCallbacks
    private fun isAppInForeground(context: Context): Boolean {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val appProcesses = activityManager.runningAppProcesses ?: return false

        appProcesses.forEach { appProcess ->
            if (appProcess.importance ==
                ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND &&
                appProcess.processName == context.packageName
            ) {
                return true
            }
        }
        return false
    }

    companion object {
        val TAG = LocationUpdatesBroadcastReceiver::class.java.simpleName

        const val ACTION_PROCESS_UPDATES =
            "com.app.tudoayuda.helper.location.action." +
                    "PROCESS_UPDATES"
    }
}