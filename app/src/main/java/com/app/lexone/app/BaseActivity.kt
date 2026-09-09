package com.app.lexone.app

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.app.lexone.BuildConfig
import com.app.lexone.api.ApiConstants
import com.app.lexone.api.ApiInterface
import com.app.lexone.helper.LocaleManager
import com.app.lexone.helper.SocketIO
import com.app.lexone.helper.connectivity.base.ConnectivityProvider
import com.app.lexone.model.AppDefaultResponse
import com.app.lexone.ui.splash.SplashActivity
import com.app.lexone.utils.AppUtils
import com.app.lexone.utils.GetSet
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import timber.log.Timber
import java.io.PrintWriter
import java.io.StringWriter
import java.io.Writer


abstract class BaseActivity : AppCompatActivity(),
    ConnectivityProvider.ConnectivityStateListener {

    companion object {
        private val TAG = BaseActivity::class.java.simpleName
    }

    private var apiInterface: ApiInterface = com.app.lexone.api.ApiClient.createService(ApiInterface::class.java)
        private val provider: ConnectivityProvider by lazy { ConnectivityProvider.createProvider(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        overridePendingTransition(0, 0)
        super.onCreate(savedInstanceState)
        // Setup handler for uncaught exceptions.
        Thread.setDefaultUncaughtExceptionHandler { thread, e ->
            handleUncaughtException(
                thread,
                e
            )
        }
    }

    override fun onStart() {
        super.onStart()
        provider.addListener(this)
    }

    override fun onResume() {
        super.onResume()
        App.setCurrentActivity(this)
    }

    override fun onStop() {
        super.onStop()
        provider.removeListener(this)
        clearReferences();
    }

    override fun onDestroy() {
        clearReferences()
        super.onDestroy()
    }

    override fun onStateChange(state: ConnectivityProvider.NetworkState) {
        if (state.hasInternet()) {
            if (GetSet.getLoggedIn()) {
                SocketIO.getInstance(this)
            }
            if (com.app.lexone.api.AdminData.currencyCode == null && App.getCurrentActivity() !is SplashActivity) {
                getAppDefaults()
            }
        } else {
            SocketIO.getInstance(this)?.disconnect();
        }
        onNetworkStateChanged(state.hasInternet())
    }

    abstract fun onNetworkStateChanged(isConnected: Boolean)

    private fun ConnectivityProvider.NetworkState.hasInternet(): Boolean {
        return (this as? ConnectivityProvider.NetworkState.ConnectedState)?.hasInternet == true
    }

    private fun handleUncaughtException(thread: Thread?, e: Throwable) {
        val result: Writer = StringWriter()
        val printWriter = PrintWriter(result)
        e.printStackTrace(printWriter)
        printWriter.close()
        var arr = e.stackTrace
        val report = StringBuilder(
            """$e""".trimIndent()
        )
        report.append("--------- Stack trace ---------\n\n")
        for (stackTraceElement in arr) {
            report.append("    ").append(stackTraceElement.toString()).append("\n")
        }
        report.append("-------------------------------\n\n")
        report.append("--------- Cause ---------\n\n")
        val cause: Throwable? = e.cause
        if (cause != null) {
            report.append(cause.toString()).append("\n\n")
            arr = cause.stackTrace
            for (stackTraceElement in arr) {
                report.append("    ").append(stackTraceElement.toString()).append("\n")
            }
        }
        report.append("-------------------------------\n\n")
        sendEmail(report.toString())
    }

    private fun sendEmail(crash: String) {
        try {
            val reportContent = """
            DEVICE OS VERSION CODE: ${Build.VERSION.SDK_INT}
            DEVICE VERSION CODE NAME: ${Build.VERSION.CODENAME}
            DEVICE NAME: ${AppUtils.getDeviceName()}
            VERSION CODE: ${BuildConfig.VERSION_CODE}
            VERSION NAME: ${BuildConfig.VERSION_NAME}
            PACKAGE NAME: ${BuildConfig.APPLICATION_ID}
            BUILD TYPE: ${BuildConfig.BUILD_TYPE}

            $crash
            """.trimIndent()
            val emailIntent = Intent(Intent.ACTION_SENDTO)
            emailIntent.data = Uri.parse("mailto:") // only email apps should handle this
            emailIntent.putExtra(Intent.EXTRA_EMAIL, arrayOf("crashlog@hitasoft.com"))
            emailIntent.putExtra(Intent.EXTRA_SUBJECT, "Crash Report")
            emailIntent.putExtra(Intent.EXTRA_TEXT, reportContent)

            try {
                //start email intent
                startActivity(Intent.createChooser(emailIntent, "Email"))
            } catch (e: Exception) {
                //if any thing goes wrong for example no email client application or any exception
                //get and show exception message
                e.printStackTrace()
            }
        } catch (e: Exception) {
            Timber.tag(TAG).e(TAG, "sendEmail: %s", e.message)
        }
    }

    private fun getAppDefaults() {
        val call: Call<AppDefaultResponse> = apiInterface.getAppDefaults()
        call.enqueue(object : Callback<AppDefaultResponse> {
            override fun onResponse(
                call: Call<AppDefaultResponse>,
                response: Response<AppDefaultResponse>
            ) {
                if (response.isSuccessful) {
                    if (response.body()?.statusCode == ApiConstants.OK) {
                        com.app.lexone.api.AdminData.currencyCode = response.body()?.currencyCode.toString()
                        com.app.lexone.api.AdminData.currencySymbol = response.body()?.currencySymbol.toString()
                        com.app.lexone.api.AdminData.userTerms = response.body()?.userTerms
                        com.app.lexone.api.AdminData.taskerTerms = response.body()?.taskerTerms
                        com.app.lexone.api.AdminData.cityList = response.body()?.cityList as MutableList<String>
                        com.app.lexone.api.AdminData.taskerVerification = response.body()?.taskerVerification
                        com.app.lexone.api.AdminData.stripePublicKey = response.body()?.stripePublicKey
                        com.app.lexone.api.AdminData.inviteLink = response.body()?.inviteLink
                        try {
                            com.app.lexone.api.AdminData.LIVE_TRACKING = false
                            com.app.lexone.api.AdminData.siteCommission = response.body()?.siteCommission!!
                            com.app.lexone.api.AdminData.siteTax = response.body()?.siteTax!!
                            com.app.lexone.api.AdminData.taskerDocLimit = response.body()?.taskerDocLimit!!
                            com.app.lexone.api.AdminData.taskerPortfolioLimit = response.body()?.taskerPortFolioLimit!!
                            com.app.lexone.api.AdminData.minimumPaymentPrice = response.body()?.minimumPaymentPrice!!
                            com.app.lexone.api.AdminData.maxRideDistance = response.body()?.maxRideDistance!!
                        } catch (e: NullPointerException) {
                            Timber.tag(TAG).e("NullPointerException: %s", e.message)
                        }
                    }
                } else {
                    if (response.code() == 502) {
                        AppUtils.showMaintenanceDialog(this@BaseActivity)
                    }
                }
            }

            override fun onFailure(call: Call<AppDefaultResponse>, t: Throwable) {
                call.cancel()
                t.printStackTrace()
            }

        })
    }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleManager.setLocale(newBase))
    }

    override fun applyOverrideConfiguration(overrideConfiguration: Configuration?) {
        if (overrideConfiguration != null) {
            val uiMode: Int = overrideConfiguration.uiMode
            overrideConfiguration.setTo(baseContext.resources.configuration)
            overrideConfiguration.uiMode = uiMode
        }
        super.applyOverrideConfiguration(overrideConfiguration)
    }

    open fun clearReferences() {
        val currActivity = App.getCurrentActivity()
        if (currActivity != null && currActivity == this) App.setCurrentActivity(null)
    }
}