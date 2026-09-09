package com.app.lexone.ui.splash

import android.annotation.SuppressLint
import android.app.Activity
import android.app.Dialog
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.util.Base64
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import android.widget.TextView
import androidx.core.content.ContextCompat

import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.snackbar.Snackbar
import com.google.android.play.core.*
/*import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.ActivityResult
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import com.google.android.play.core.tasks.Task*/
import com.google.gson.Gson
import com.app.lexone.R
import com.app.lexone.api.ApiConstants
import com.app.lexone.api.ApiInterface
import com.app.lexone.app.BaseActivity
import com.app.lexone.databinding.ActivitySplashBinding
import com.app.lexone.databinding.BottomDialogAppUpdateBinding
import com.app.lexone.helper.LocaleManager
import com.app.lexone.model.AppDefaultResponse
import com.app.lexone.model.ProfileResponse
import com.app.lexone.ui.account.LoginActivity
import com.app.lexone.ui.splash.RoleSelectionActivity
import com.app.lexone.ui.booking.BookingDetailsActivity
import com.app.lexone.ui.booking.TaskerBookingDetailsActivity
import com.app.lexone.ui.home.HomeActivity
import com.app.lexone.ui.home.chat.ChatActivity
import com.app.lexone.ui.home.profile.SettingsActivity
import com.app.lexone.ui.notification.NotificationActivity
import com.app.lexone.ui.review.ReviewsActivity
import com.app.lexone.utils.*
import com.google.android.gms.tasks.Task
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.ActivityResult
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
//import kotlinx.android.synthetic.main.bottom_dialog_app_update.*
import org.json.JSONObject
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

import timber.log.Timber
import java.security.MessageDigest
import java.security.NoSuchAlgorithmException


class SplashActivity : BaseActivity() {

    companion object {
        val TAG = SplashActivity::class.java.simpleName
    }

    lateinit var mContext: Context
    lateinit var apiInterface: ApiInterface
    var isForceUpdate: Boolean = true
    var versionCode: Int = 0
    private var updateAvailable: Boolean = false
    private lateinit var binding: ActivitySplashBinding
    private lateinit var appUpdateManager: AppUpdateManager
    private lateinit var appUpdateInfoTask: Task<AppUpdateInfo>
    private lateinit var appUpdateInfo: AppUpdateInfo
    private var updateListener: InstallStateUpdatedListener? = null
    private lateinit var updateDialogBinding: BottomDialogAppUpdateBinding
    private lateinit var updateDialog: BottomSheetDialog
    var dialog: Dialog? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        val w: Window = window
        w.setFlags(
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        )
        super.onCreate(savedInstanceState)
        binding = ActivitySplashBinding.inflate(layoutInflater)
        setContentView(binding.root)
        printHashKey(this)
        val notificationManager: NotificationManager =
            getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.cancelAll()
        mContext = this
        apiInterface = com.app.lexone.api.ApiClient.createService(ApiInterface::class.java)
        appUpdateManager = AppUpdateManagerFactory.create(applicationContext)
        appUpdateInfoTask = appUpdateManager.appUpdateInfo
        initUpdateDialog()
 Log.e("Token check"," - "+AppPref.getString(Constants.TAG_DEVICE_TOKEN,""))
        if (PrefUtils.getBoolean(Constants.TAG_IS_LOGGED_IN, false)) {
            GetSet.setUserId(PrefUtils.getString(Constants.TAG_USER_ID, "").toString())
            GetSet.setName(PrefUtils.getString(Constants.TAG_NAME, "").toString())
            GetSet.setEmail(PrefUtils.getString(Constants.TAG_EMAIL, "").toString())
            GetSet.setMobile(PrefUtils.getString(Constants.TAG_MOBILE, "").toString())
            GetSet.setUserImage(
                PrefUtils.getString(Constants.TAG_USER_IMAGE, "").toString()
            )
            GetSet.setRating(PrefUtils.getFloat(Constants.TAG_RATING, 0F))
            GetSet.setLoggedIn(PrefUtils.getBoolean(Constants.TAG_IS_LOGGED_IN, false))
            if (PrefUtils.getString(Constants.TAG_USER_TYPE, "")
                    .equals(Constants.TAG_TASKER)
            ) {
                GetSet.setAbout(
                    PrefUtils.getString(Constants.TAG_ABOUT, "").toString()
                )
                GetSet.setLocation(
                    PrefUtils.getString(Constants.TAG_LOCATION, "").toString()
                )
                GetSet.setProfileVerified(
                    PrefUtils.getBoolean(Constants.TAG_PROFILE_VERIFIED, false)
                )
            }
            getUserProfile()
        }

        Handler().postDelayed(Runnable {
            getAppDefaults()
        }, 1000)
//        val key = BuildConfig.API_KEY
        val key ="AIzaSyCzjAg3-EaZC9AUwmfn1uxJ2rptBHBYhIU"
        Log.e("checkKey","-"+key)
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
                        if (response.body()?.appUpdate?.status.equals(true.toString())) {
                            try {
                                isForceUpdate = response.body()?.appUpdate?.androidForceUpdate!!
                                if (!response.body()?.appUpdate?.androidVersion!!.equals(""))
                                    versionCode =
                                        Integer.parseInt(response.body()?.appUpdate?.androidVersion!!)
                            } catch (e: Exception) {
                            }
                            checkForAppUpdates()
                        } else {
                            checkedLoggedIn()
                        }
                    } else {
                        if (response.code() == 502) {
                            AppUtils.showMaintenanceDialog(this@SplashActivity)
                        } else {
                            AppUtils.makeToast(getString(R.string.something_went_wrong))
                            checkedLoggedIn()
                        }
                    }
                }
            }

            override fun onFailure(call: Call<AppDefaultResponse>, t: Throwable) {
                call.cancel()
                t.printStackTrace()
                AppUtils.showMaintenanceDialog(this@SplashActivity)
            }

        })
    }


    private fun getUserProfile() {
        val requestMap: HashMap<String, String> = HashMap()
        requestMap[Constants.TAG_USER_ID] = GetSet.getUserId().toString()
        requestMap[Constants.TAG_DEVICE_TOKEN] =
            AppPref.getString(Constants.TAG_DEVICE_TOKEN, "").toString()
        requestMap[Constants.TAG_LANGUAGE_TYPE] =
            LocaleManager.getLanguageCode(mContext).toString()
        val call: Call<ProfileResponse> =
            if (PrefUtils.getString(Constants.TAG_USER_TYPE, "")
                    .equals(Constants.TAG_USER)
            ) {
                apiInterface.userProfile(requestMap)
            } else {
                apiInterface.getTaskerProfile(requestMap)
            }
        call.enqueue(object : Callback<ProfileResponse> {
            override fun onResponse(
                call: Call<ProfileResponse>,
                response: Response<ProfileResponse>
            ) {
                if (response.isSuccessful) {
                    val profileResponse: ProfileResponse? = response.body()
                    if (profileResponse?.statusCode == ApiConstants.OK) {
                        PrefUtils.save(Constants.TAG_USER_ID, profileResponse.userId)
                        PrefUtils.save(Constants.TAG_NAME, profileResponse.name)
                        PrefUtils.save(Constants.TAG_EMAIL, profileResponse.email)
                        PrefUtils.save(
                            Constants.TAG_MOBILE,
                            if (profileResponse.mobile != null) profileResponse.mobile.toString() else ""
                        )
                        PrefUtils.save(
                            Constants.TAG_USER_IMAGE,
                            if (profileResponse.userImage != null) profileResponse.userImage.toString() else ""
                        )
                        PrefUtils.save(Constants.TAG_IS_LOGGED_IN, true)
                        PrefUtils.save(Constants.TAG_RATING, profileResponse.rating)

                        GetSet.setUserId(PrefUtils.getString(Constants.TAG_USER_ID, "").toString())
                        GetSet.setName(PrefUtils.getString(Constants.TAG_NAME, "").toString())
                        GetSet.setEmail(PrefUtils.getString(Constants.TAG_EMAIL, "").toString())
                        GetSet.setMobile(PrefUtils.getString(Constants.TAG_MOBILE, "").toString())
                        GetSet.setUserImage(
                            PrefUtils.getString(Constants.TAG_USER_IMAGE, "").toString()
                        )
                        GetSet.setRating(PrefUtils.getFloat(Constants.TAG_RATING, 0F))
                        GetSet.setLoggedIn(PrefUtils.getBoolean(Constants.TAG_IS_LOGGED_IN, false))
                        if (profileResponse.passwordlessLogin != null) {
                            PrefUtils.save(
                                Constants.TAG_PASSWORDLESS_LOGIN,
                                profileResponse.passwordlessLogin
                            )
                            GetSet.setPasswordlessLogin(
                                PrefUtils.getBoolean(
                                    Constants.TAG_PASSWORDLESS_LOGIN,
                                    false
                                )
                            )
                        } else {
                            PrefUtils.save(Constants.TAG_PASSWORDLESS_LOGIN, false)
                            GetSet.setPasswordlessLogin(false)
                        }
                        if (PrefUtils.getString(Constants.TAG_USER_TYPE, "")
                                .equals(Constants.TAG_TASKER)
                        ) {
                            GetSet.setLocation(
                                PrefUtils.getString(Constants.TAG_LOCATION, "").toString()
                            )
                            if (com.app.lexone.api.AdminData.LIVE_TRACKING) {
                                profileResponse.lat?.toDouble()?.let { GetSet.setLat(it) }
                                profileResponse.lng?.toDouble()?.let { GetSet.setLng(it) }
                            }
                            PrefUtils.save(
                                Constants.TAG_ABOUT,
                                if (profileResponse.about != null) profileResponse.about else ""
                            )
                            PrefUtils.save(
                                Constants.TAG_PROFILE_VERIFIED,
                                profileResponse.profileVerified
                            )
                            PrefUtils.save(
                                Constants.TAG_PROFILE_VERIFIED,
                                profileResponse.profileVerified
                            )
                            /*PrefUtils.save(
                                Constants.TAG_PAYMENT_VERIFIED,
                                profileResponse.paymentVerified
                            )*/
                            PrefUtils.save(
                                Constants.TAG_PLAN,
                                profileResponse.plan ?: ""
                            )
                            PrefUtils.save(
                                Constants.TAG_WORK_MODE,
                                profileResponse.workMode
                            )
                            GetSet.setAbout(PrefUtils.getString(Constants.TAG_ABOUT, "").toString())
                            GetSet.setProfileVerified(
                                PrefUtils.getBoolean(
                                    Constants.TAG_PROFILE_VERIFIED,
                                    false
                                )
                            )
                            /*GetSet.setPaymentVerified(
                                PrefUtils.getBoolean(
                                    Constants.TAG_PAYMENT_VERIFIED,
                                    false
                                )
                            )*/
                            GetSet.setPlan(
                                PrefUtils.getString(
                                    Constants.TAG_PLAN,
                                    ""
                                ).toString()
                            )
                            GetSet.setWorkMode(
                                PrefUtils.getBoolean(Constants.TAG_WORK_MODE, false)
                            )
                            PrefUtils.save(
                                Constants.TAG_STRIPE_URL,
                                profileResponse.stripeUrl.toString()
                            )
                            GetSet.setStripeUrl(profileResponse.stripeUrl.toString())
                        }
                    }
                }
            }

            override fun onFailure(call: Call<ProfileResponse>, t: Throwable) {
                call.cancel()
                t.printStackTrace()
            }
        })
    }

    private fun checkedLoggedIn() {
        Handler().postDelayed(Runnable {
            if (PrefUtils.getBoolean(Constants.TAG_IS_LOGGED_IN, false)) {
                val extras = intent.extras
                if (extras != null) {
                    // possible launched from notification
                    // check if desired notification data present in extras then its
                    // confirmed that launched from notification
                    if (extras.containsKey("notification_data")) {
                        var hasNotification = false
                        for (key in extras.keySet()) {
                            if (key == "notification_data") {
                                hasNotification = true
                                val notificationData = JSONObject(extras.getString(key).toString())
                                checkNotification(notificationData)
                                break
                            }
                        }
                        if (!hasNotification) {
                            goToHome()
                        }
                    } else {
                        goToHome()
                    }
                } else {
                    goToHome()
                }
            } else {
                if (!updateDialog.isShowing) {
                    val intent: Intent = Intent(this, RoleSelectionActivity::class.java)
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                    startActivity(intent)
                    finish()
                }
            }
        }, Constants.SPLASH_TIME_OUT)
    }

    private fun goToHome() {
        //if (!updateDialog.isShowing) {
        if (!updateAvailable) {
            val intent: Intent = Intent(this, HomeActivity::class.java)
            startActivity(intent)
            finish()
            overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
        }
    }

    private fun checkNotification(notificationData: JSONObject) {
        if (notificationData.has(Constants.TAG_SCOPE)) {
            val scope = notificationData.optString(Constants.TAG_SCOPE, "")
            when (scope) {
                Constants.TAG_ADMIN -> {
                    checkAdminNotification()
                }
                Constants.TAG_CHAT -> {
                    checkChatNotification(notificationData)
                }
                Constants.TAG_BOOKING -> {
                    checkBookingNotification(notificationData)
                }
                Constants.TAG_REVIEW -> {
                    checkReviewNotification(notificationData)
                }
                Constants.TAG_STRIPE -> {
                    checkPaymentNotification(notificationData)
                }
                Constants.TAG_SETTLEMENT -> {
                    checkSettlementNotification(notificationData)
                }
            }
        }
    }

    private fun checkAdminNotification() {
        val chatIntent = Intent(this, ChatActivity::class.java)
        chatIntent.putExtra(Constants.TAG_FROM, Constants.TAG_ADMIN)
        chatIntent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        startActivity(chatIntent)
        finish()
    }

    private fun checkChatNotification(notificationData: JSONObject) {
        val dataMessage = JSONObject(notificationData.getString(Constants.TAG_MESSAGE))
        val messageObject = JSONObject(dataMessage.getString(Constants.TAG_MESSAGE))
        val chatIntent = Intent(this, ChatActivity::class.java)
        chatIntent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        chatIntent.putExtra(Constants.TAG_FROM, Constants.TAG_NOTIFICATION)
        chatIntent.putExtra(Constants.TAG_CHAT_ID, dataMessage.optString(Constants.TAG_CHAT_ID))
        chatIntent.putExtra(
            Constants.TAG_BOOKING_ID,
            messageObject.optString(Constants.TAG_BOOKING_ID)
        )
        chatIntent.putExtra(
            Constants.TAG_RECEIVER_ID,
            dataMessage.optString(Constants.TAG_USER_ID)
        )
        chatIntent.putExtra(
            Constants.TAG_RECEIVER_NAME,
            dataMessage.optString(Constants.TAG_USER_NAME)
        )
        chatIntent.putExtra(
            Constants.TAG_RECEIVER_IMAGE,
            dataMessage.optString(Constants.TAG_USER_IMAGE)
        )
        startActivity(chatIntent)
        finish()
    }

    private fun checkBookingNotification(notificationData: JSONObject) {
        val dataMessage = JSONObject(notificationData.getString(Constants.TAG_MESSAGE))
        val messageObject = JSONObject(dataMessage.getString(Constants.TAG_MESSAGE))
        val bookingIntent =
            if (PrefUtils.getString(Constants.TAG_USER_TYPE, "") == Constants.TAG_USER)
                Intent(this, BookingDetailsActivity::class.java)
            else Intent(this, TaskerBookingDetailsActivity::class.java)
        bookingIntent.putExtra(Constants.TAG_FROM, Constants.TAG_NOTIFICATION)
        bookingIntent.putExtra(
            Constants.TAG_BOOKING_ID, messageObject.optString(Constants.TAG_BOOKING_ID)
        )
        startActivity(bookingIntent)
        finish()
    }

    private fun checkReviewNotification(notificationData: JSONObject) {
        val reviewIntent = Intent(this, ReviewsActivity::class.java)
        reviewIntent.putExtra(Constants.TAG_FROM, Constants.TAG_NOTIFICATION)
        reviewIntent.putExtra(Constants.TAG_ID, GetSet.getUserId())
        startActivity(reviewIntent)
        finish()
    }

    private fun checkPaymentNotification(notificationData: JSONObject) {
        val paymentIntent = Intent(this, SettingsActivity::class.java)
        paymentIntent.putExtra(Constants.TAG_FROM, Constants.TAG_NOTIFICATION)
        paymentIntent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        paymentIntent.putExtra(Constants.TAG_ID, GetSet.getUserId())
        startActivity(paymentIntent)
        finish()
    }

    private fun checkSettlementNotification(notificationData: JSONObject) {
        val paymentIntent = Intent(this, NotificationActivity::class.java)
        paymentIntent.putExtra(Constants.TAG_FROM, Constants.TAG_NOTIFICATION)
        paymentIntent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        paymentIntent.putExtra(Constants.TAG_ID, GetSet.getUserId())
        startActivity(paymentIntent)
        finish()
    }

    private fun checkForAppUpdates() {
        /** InAppUpdate - Test */
        /*if (BuildConfig.DEBUG) {
            appUpdateManager = FakeAppUpdateManager(baseContext)
            appUpdateManager.setUpdateAvailable(2)
        } else {
            appUpdateManager = AppUpdateManagerFactory.create(baseContext)
        }
        testImmediateUpdate(appUpdateManager)
        testFlexibleUpdate(appUpdateManager)*/

        //uncomment to inappupdate below code
        /** InAppUpdate - Live *//*
        appUpdateInfoTask.addOnSuccessListener {
            appUpdateInfo = it
            handleUpdate()
        }.addOnFailureListener { exception ->
            Timber.tag(TAG).e("checkForAppUpdates %s", exception.message)
            checkedLoggedIn()
        }*/

        var packageInfo: PackageInfo? = null
        try {
            packageInfo = packageManager.getPackageInfo(packageName, 0)
            val currentVersion = packageInfo.versionCode
            if (versionCode > currentVersion
            ) {
                updateAvailable = true
                updateConfirmDialog()
            } else checkedLoggedIn()
        } catch (e: PackageManager.NameNotFoundException) {
            e.printStackTrace()
        }
    }


    private fun updateConfirmDialog() {
        dialog = Dialog(this@SplashActivity)
        dialog!!.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog!!.window!!.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dialog!!.setContentView(R.layout.default_popup)
        dialog!!.window!!
            .setLayout(
                resources.displayMetrics.widthPixels * 85 / 100,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        dialog!!.setCancelable(false)
        dialog!!.setCanceledOnTouchOutside(false)
        val title = dialog!!.findViewById<TextView>(R.id.title)
        val yes = dialog!!.findViewById<TextView>(R.id.yes)
        val no = dialog!!.findViewById<TextView>(R.id.no)
        yes.text = getString(R.string.yes)
        no.text = getString(R.string.no)
        title.setText(R.string.update_des)
        if (isForceUpdate) {
            no.visibility = View.GONE
        } else {
            no.visibility = View.VISIBLE
        }
        yes.setOnClickListener {
            dialog!!.dismiss()
            startActivity(
                Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("market://details?id=$packageName")
                )
            )
        }
        no.setOnClickListener {
            dialog!!.dismiss()
            if (!isForceUpdate) updateAvailable = false
            checkedLoggedIn()
        }
        if (!this@SplashActivity.isDestroyed && !dialog!!.isShowing) dialog!!.show()
    }


    private fun handleUpdate() {
        Timber.tag(TAG).d(
            "handleUpdate: %s",
            Gson().toJson(appUpdateInfoTask.result.updateAvailability())
        )
        if (appUpdateInfoTask.result.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE) {
            if (isForceUpdate) {
                handleImmediateUpdate()
            } else {
                handleFlexibleUpdate()
            }
        } else {
            checkedLoggedIn()
        }
    }

    private fun handleImmediateUpdate() {
        if ((appUpdateInfo.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE ||
                    appUpdateInfo.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS) &&
            appUpdateInfo.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)
        ) {
            appUpdateManager.startUpdateFlowForResult(
                appUpdateInfo,
                AppUpdateType.IMMEDIATE,
                this,
                Constants.REQUEST_UPDATE
            )
        }
    }

    private fun handleFlexibleUpdate() {
        if (((appUpdateInfo.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE ||
                    appUpdateInfo.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS)) &&
            appUpdateInfo.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE)
        ) {
            setUpdateAction()
        }
    }

    private fun setUpdateAction() {
        updateListener = InstallStateUpdatedListener {
            when (it.installStatus()) {
                InstallStatus.FAILED -> {
                    Timber.tag(TAG).d("setUpdateAction: %s", getString(R.string.app_update_failed))
                }
                InstallStatus.PENDING -> {
                    Timber.tag(TAG).d("setUpdateAction: %s", getString(R.string.app_update_pending))
                }
                InstallStatus.CANCELED -> {
                    Timber.tag(TAG).d(
                        "setUpdateAction: %s",
                        getString(R.string.app_update_canceled)
                    )
                    checkedLoggedIn()
                }
                InstallStatus.DOWNLOADING -> {
                    if (!updateDialog.isShowing) {
                        updateDialog.show()
                        updateDialogBinding.txtTitle.text = getString(R.string.updating)
                        updateDialogBinding.btnRestart.visibility = View.GONE
                    }
                    val bytesDownloaded = it.bytesDownloaded()
                    val totalBytesToDownload = it.totalBytesToDownload()
                    updateProgress(bytesDownloaded, totalBytesToDownload)
                }
                InstallStatus.DOWNLOADED -> {
                    updateListener?.let { it1 -> appUpdateManager.unregisterListener(it1) }
                    launchRestartDialog()
                }
                InstallStatus.INSTALLING -> {
                    Timber.tag(TAG).d(
                        "setUpdateAction: %s",
                        getString(R.string.app_update_installing)
                    )
                }
                //6
                InstallStatus.INSTALLED -> {
                    Timber.tag(TAG).d(
                        "setUpdateAction: %s",
                        getString(R.string.app_update_installed)
                    )
                    updateListener?.let { it1 -> appUpdateManager.unregisterListener(it1) }
                }
            }
        }
        appUpdateManager.registerListener(updateListener!!)
        appUpdateManager.startUpdateFlowForResult(
            appUpdateInfo,
            AppUpdateType.FLEXIBLE,
            this,
            Constants.REQUEST_UPDATE
        )
    }

    /*fun onStateUpdate(state: InstallState) {
        if (state.installStatus() == InstallStatus.DOWNLOADED) {
            // After the update is downloaded, show a notification
            // and request user confirmation to restart the app.
            popupSnackbarForCompleteUpdate()
        }
    }*/

    private fun updateProgress(bytesDownloaded: Long, totalBytesToDownload: Long) {
        val progress: Double =
            100.0 * bytesDownloaded / totalBytesToDownload
        updateDialogBinding.txtPercentage.text = "${progress.toInt()}%"
        updateDialogBinding.txtTitle.text = getString(R.string.updating)
        updateDialogBinding.updateBar.progress = progress.toInt()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (Constants.REQUEST_UPDATE == requestCode) {
            when (resultCode) {
                Activity.RESULT_OK -> {
                    Timber.tag(TAG).d(
                        "onActivityResult: %s",
                        getString(R.string.app_update_updated)
                    )
                }
                Activity.RESULT_CANCELED -> {
                    checkedLoggedIn()
                    Timber.tag(TAG).d(
                        "onActivityResult: %s",
                        getString(R.string.app_update_canceled)
                    )
                }
                ActivityResult.RESULT_IN_APP_UPDATE_FAILED -> {
                    AppUtils.makeToast(getString(R.string.app_update_failed))
                }
            }
        }
    }

    private fun initUpdateDialog() {
        updateDialogBinding = BottomDialogAppUpdateBinding.inflate(layoutInflater)
        updateDialog = BottomSheetDialog(this, R.style.BottomSheetDialog)
        updateDialog.setContentView(updateDialogBinding.root)
        updateDialog.setCancelable(false)
        updateDialogBinding.btnRestart.visibility = View.GONE

        updateDialogBinding.btnRestart.setOnClickListener(View.OnClickListener {
            appUpdateManager.completeUpdate()
            updateDialog.dismiss()
        })

        updateDialog.setOnShowListener { dialogInterface ->
            val dialog = dialogInterface as BottomSheetDialog
            val bottomSheet = dialog.findViewById<View>(R.id.design_bottom_sheet)
            if (bottomSheet != null) {
                BottomSheetBehavior.from(bottomSheet).state =
                    BottomSheetBehavior.STATE_EXPANDED
                BottomSheetBehavior.from(bottomSheet).skipCollapsed = true
                BottomSheetBehavior.from(bottomSheet).isHideable = true
            }
        }

        updateDialog.setOnDismissListener { dialogInterface ->
            val dialog = dialogInterface as BottomSheetDialog
            val bottomSheet = dialog.findViewById<View>(R.id.design_bottom_sheet)
            if (bottomSheet != null) {
                BottomSheetBehavior.from(bottomSheet).state =
                    BottomSheetBehavior.STATE_COLLAPSED
                BottomSheetBehavior.from(bottomSheet).skipCollapsed = true
                BottomSheetBehavior.from(bottomSheet).isHideable = true
            }
        }
    }

    private fun launchRestartDialog() {
//        updateDialogBinding.updateBar.progress = updateDialog.updateBar.max
//        updateDialogBinding.updateBar.progress = updateDialog.updateBar.max
        updateDialogBinding.txtPercentage.text = 100.toString() + "%"
        updateDialogBinding.txtTitle.text = getString(R.string.upated)
        updateDialogBinding.btnRestart.visibility =
            View.VISIBLE
        if (!updateDialog.isShowing) {
            updateDialog.show()
        }
    }

    override fun onResume() {
        super.onResume()
        appUpdateManager
            .appUpdateInfo
            .addOnSuccessListener { appUpdateInfo ->
                // If the update is downloaded but not installed,
                // notify the user to complete the update.
                if (appUpdateInfo.installStatus() == InstallStatus.DOWNLOADED) {
                    launchRestartDialog()
                }
            }
        if (updateAvailable) {
            if (dialog != null) {
                if (!dialog!!.isShowing)
                    updateConfirmDialog()
            }
        }
    }

    override fun onStop() {
        super.onStop()
    }

    override fun onDestroy() {
        super.onDestroy()
    }

    /* Displays the snackbar notification and call to action. */
    fun popupSnackbarForCompleteUpdate() {
        Snackbar.make(
            binding.parentLay,
            "An update has just been downloaded.",
            Snackbar.LENGTH_INDEFINITE
        ).apply {
            setAction(getString(R.string.restart).toUpperCase()) { appUpdateManager.completeUpdate() }
            setActionTextColor(ContextCompat.getColor(mContext, R.color.colorPrimaryText))
            show()
        }
    }

    override fun onNetworkStateChanged(isConnected: Boolean) {
        if (!isConnected) AppUtils.makeToast(getString(R.string.no_internet_connection))
    }

    fun printHashKey(pContext: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                @SuppressLint("WrongConstant") val packageInfo: PackageInfo =
                    packageManager.getPackageInfo(
                        packageName, PackageManager.GET_SIGNING_CERTIFICATES
                    )
                val signatures: Array<Signature> = packageInfo.signingInfo?.apkContentsSigners ?: emptyArray()
                val md = MessageDigest.getInstance("SHA")
                for (signature in signatures) {
                    md.update(signature.toByteArray())
                    val signatureBase64 = String(Base64.encode(md.digest(), Base64.DEFAULT))
                    println("printHashKey: " + signatureBase64)
                }
            } catch (e: NoSuchAlgorithmException) {
                Timber.tag(TAG).e("printHashKey() %s", e.message)
            } catch (e: Exception) {
                Timber.tag(TAG).e("printHashKey() %s", e.message)
            }
        } else {
            try {
                val info = pContext.packageManager.getPackageInfo(
                    pContext.packageName,
                    PackageManager.GET_SIGNATURES
                )
                for (signature in info.signatures!!) {
                    val md: MessageDigest = MessageDigest.getInstance("SHA")
                    md.update(signature.toByteArray())
                    val hashKey: String = String(Base64.encode(md.digest(), 0))
                    println("printHashKey: " + hashKey)
                }
            } catch (e: NoSuchAlgorithmException) {
                Timber.tag(TAG).e("printHashKey() %s", e.message)
            } catch (e: Exception) {
                Timber.tag(TAG).e("printHashKey() %s", e.message)
            }
        }
    }
}