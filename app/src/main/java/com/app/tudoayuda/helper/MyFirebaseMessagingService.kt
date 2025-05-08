package com.app.tudoayuda.helper

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.TaskStackBuilder
import com.app.tudoayuda.R
import com.app.tudoayuda.api.ApiClient
import com.app.tudoayuda.api.ApiConstants
import com.app.tudoayuda.api.ApiInterface
import com.app.tudoayuda.app.App
import com.app.tudoayuda.eventbus.AdminMessageEvent
import com.app.tudoayuda.eventbus.NewMessageEvent
import com.app.tudoayuda.model.ProfileResponse
import com.app.tudoayuda.ui.booking.BookingDetailsActivity
import com.app.tudoayuda.ui.booking.TaskerBookingDetailsActivity
import com.app.tudoayuda.ui.home.chat.ChatActivity
import com.app.tudoayuda.ui.home.profile.SettingsActivity
import com.app.tudoayuda.ui.notification.NotificationActivity
import com.app.tudoayuda.ui.review.ReviewsActivity
import com.app.tudoayuda.utils.*
import com.google.android.gms.tasks.OnCompleteListener
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.google.gson.Gson
import org.greenrobot.eventbus.EventBus
import org.json.JSONObject
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import timber.log.Timber


class MyFirebaseMessagingService : FirebaseMessagingService() {
    companion object {
        val TAG = MyFirebaseMessagingService::class.java.simpleName
    }

    lateinit var CHANNEL_ID: String
    lateinit var mContext: Context
    lateinit var apiInterface: ApiInterface
    lateinit var refreshedToken:String

    override fun onNewToken(deviceToken: String) {
        super.onNewToken(deviceToken)
        Timber.tag(TAG).d("onNewToken: %s", deviceToken)
        AppPref.save(Constants.TAG_DEVICE_TOKEN, deviceToken)
    }

   /* private fun storeToken(token: String) {
        //saving the token on shared preferences
        SharedPrefManager.getInstance(applicationContext).saveDeviceToken(token)

        //get the logined user details from preference
        ApplicationClass.pref = applicationContext.getSharedPreferences("SavedPref", MODE_PRIVATE)
        ApplicationClass.editor = ApplicationClass.pref.edit()

        if (ApplicationClass.pref.getBoolean("isLogged", false)) {
            GetSet.setLogged(true)
            GetSet.setUserId(ApplicationClass.pref.getString("userId", null))
            addDeviceId()
        }
    }*/
    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)

        Timber.tag(TAG).d("onMessageReceived1: %s", Gson().toJson(remoteMessage.data))
        Timber.tag(TAG).d("onMessageReceived2: %s", Gson().toJson(remoteMessage.notification))
        CHANNEL_ID = resources.getString(R.string.notification_channel_id)
        mContext = this
        if (remoteMessage.data.containsKey("notification_data") && remoteMessage.data["notification_data"] != null) {
            buildNotification(remoteMessage.data["notification_data"].toString())
        }
    }

    private fun buildNotification(notificationString: String) {
        val notificationData = JSONObject(notificationString)
        val messageData = JSONObject(notificationData.getString(Constants.TAG_MESSAGE))
        if (notificationData.getString(Constants.TAG_SCOPE) != null) {
            val builder: NotificationCompat.Builder
            when {
                notificationData.getString(Constants.TAG_SCOPE) == Constants.TAG_ADMIN -> {
                    val messageObject =
                        JSONObject(notificationData.getString(Constants.TAG_MESSAGE))
                    EventBus.getDefault().post(
                        AdminMessageEvent(
                            messageObject.optString(Constants.TAG_MESSAGE, ""),
                            DateUtils.getInUTCFormat(System.currentTimeMillis()),
                            messageObject.optString(Constants.TAG_TYPE, "")
                        )
                    )
                    if (App.getCurrentActivity() is ChatActivity) {
                        val activity = App.getCurrentActivity() as ChatActivity
                        if (activity.chatId != null) { //chatId != null Admin chat
                            val pendingIntent = getAdminIntent()
                            builder =
                                getAdminNotificationBuilder(
                                    notificationData,
                                    pendingIntent,
                                    CHANNEL_ID
                                )
                            createNotificationChannel(builder)
                        }
                    } else {
                        val pendingIntent = getAdminIntent()
                        builder =
                            getAdminNotificationBuilder(notificationData, pendingIntent, CHANNEL_ID)
                        createNotificationChannel(builder)
                    }
                }
                notificationData.getString(Constants.TAG_SCOPE) == Constants.TAG_CHAT -> {
                    EventBus.getDefault().post(NewMessageEvent(true))
                    if (App.getCurrentActivity() is ChatActivity) {
                        val activity = App.getCurrentActivity() as ChatActivity
                        if (messageData.getString(Constants.TAG_CHAT_ID) != activity.chatId) {
                            val pendingIntent = getChatIntent(notificationData)
                            builder =
                                getChatNotificationBuilder(
                                    notificationData,
                                    pendingIntent,
                                    CHANNEL_ID
                                )
                            createNotificationChannel(builder)
                        }
                    } else {
                        val pendingIntent = getChatIntent(notificationData)
                        builder =
                            getChatNotificationBuilder(notificationData, pendingIntent, CHANNEL_ID)
                        createNotificationChannel(builder)
                    }
                }

                notificationData.getString(Constants.TAG_SCOPE) == Constants.TAG_SETTLEMENT -> {
                    val uniqueInt = (System.currentTimeMillis() and 0xfffffff).toInt()
                    val intent =
                        Intent(this, NotificationActivity::class.java)
                    intent.putExtra(Constants.TAG_FROM,"")
                    intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or
                            Intent.FLAG_ACTIVITY_SINGLE_TOP
                    val stackBuilder = TaskStackBuilder.create(this)
                    stackBuilder.addNextIntentWithParentStack(intent)

                    val resultPendingIntent: PendingIntent? = PendingIntent.getActivity(
                        this, uniqueInt, intent,
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_ONE_SHOT
                        } else {
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_ONE_SHOT
                        }
                    )
                    builder =
                        getSettlementNotificationBuilder(notificationData, resultPendingIntent, CHANNEL_ID)
                    createNotificationChannel(builder)
                }

                notificationData.getString(Constants.TAG_SCOPE) == Constants.TAG_BOOKING -> {
                    val pendingIntent = getBookingIntent(notificationData)
                    builder =
                        getBookingNotificationBuilder(notificationData, pendingIntent, CHANNEL_ID)
                    createNotificationChannel(builder)
                }
                notificationData.getString(Constants.TAG_SCOPE) == Constants.TAG_REVIEW -> {
                    val uniqueInt = (System.currentTimeMillis() and 0xfffffff).toInt()
                    val intent =
                        Intent(this, ReviewsActivity::class.java)
                    intent.putExtra(Constants.TAG_FROM, Constants.TAG_NOTIFICATION)
                    intent.putExtra(Constants.TAG_ID, GetSet.getUserId())
                    // set intent so it does not start a new activity
                    intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or
                            Intent.FLAG_ACTIVITY_SINGLE_TOP
                    val stackBuilder = TaskStackBuilder.create(this)
                    stackBuilder.addNextIntentWithParentStack(intent)
                    // Create the TaskStackBuilder
                    val resultPendingIntent: PendingIntent? = PendingIntent.getActivity(
                        this, uniqueInt, intent,
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_ONE_SHOT
                        } else {
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_ONE_SHOT
                        }

                    )
                    val messageObject =
                        JSONObject(notificationData.getString(Constants.TAG_MESSAGE))
                    val reviewBuilder = NotificationCompat.Builder(this, CHANNEL_ID)
                        .setSmallIcon(R.mipmap.ic_notification)
                        .setContentTitle(messageObject.getString(Constants.TAG_NAME))
                        .setContentText(
                            messageObject.getJSONObject(Constants.TAG_MESSAGE)
                                .getString(Constants.TAG_MESSAGE)
                        )
                        .setPriority(NotificationCompat.PRIORITY_HIGH)
                        .setContentIntent(resultPendingIntent)
                    createNotificationChannel(reviewBuilder)
                }
                notificationData.getString(Constants.TAG_SCOPE) == Constants.TAG_STRIPE -> {
                    getUserProfile()
                    val pendingIntent = getPaymentIntent(notificationData)
                    builder =
                        getPaymentNotificationBuilder(notificationData, pendingIntent, CHANNEL_ID)
                    createNotificationChannel(builder)
                }
                else -> {
                    buildDefaultNotification(notificationData)
                }
            }
        }
    }

    private fun getAdminNotificationBuilder(
        dataObject: JSONObject,
        pendingIntent: PendingIntent?,
        CHANNEL_ID: String
    ): NotificationCompat.Builder {
        val messageObject = JSONObject(dataObject.getString(Constants.TAG_MESSAGE))
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_notification)
            .setContentTitle(
                dataObject.optString(
                    Constants.TAG_TITLE,
                    getString(R.string.admin_team)
                )
            )
            .setContentText(
                messageObject.getString(Constants.TAG_MESSAGE)
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
        return builder
    }

    private fun getChatNotificationBuilder(
        dataObject: JSONObject,
        pendingIntent: PendingIntent?,
        CHANNEL_ID: String
    ): NotificationCompat.Builder {
        val messageObject = JSONObject(dataObject.getString(Constants.TAG_MESSAGE))
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_notification)
            .setContentTitle(messageObject.getString(Constants.TAG_USER_NAME))
            .setContentText(
                messageObject.getJSONObject(Constants.TAG_MESSAGE).getString(Constants.TAG_MESSAGE)
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
        return builder
    }

    private fun getBookingNotificationBuilder(
        dataObject: JSONObject,
        pendingIntent: PendingIntent?,
        CHANNEL_ID: String
    ): NotificationCompat.Builder {
        val messageObject = JSONObject(dataObject.getString(Constants.TAG_MESSAGE))
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_notification)
            .setContentTitle(messageObject.getString(Constants.TAG_NAME))
            .setContentText(
                messageObject.getJSONObject(Constants.TAG_MESSAGE).getString(Constants.TAG_MESSAGE)
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
        return builder
    }

    private fun getSettlementNotificationBuilder(
        dataObject: JSONObject,
        pendingIntent: PendingIntent?,
        CHANNEL_ID: String
    ): NotificationCompat.Builder {
        val messageObject = dataObject.getJSONObject(Constants.TAG_MESSAGE)
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_notification)
            .setContentTitle(dataObject.getString(Constants.TAG_TITLE))
            .setContentText(
                messageObject.getString(Constants.TAG_MESSAGE)
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
        return builder
    }

    private fun getPaymentNotificationBuilder(
        dataObject: JSONObject,
        pendingIntent: PendingIntent?,
        CHANNEL_ID: String
    ): NotificationCompat.Builder {
        val messageObject = JSONObject(dataObject.getString(Constants.TAG_MESSAGE))
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_notification)
            .setContentTitle(messageObject.getString(Constants.TAG_NAME))
            .setContentText(
                messageObject.getJSONObject(Constants.TAG_MESSAGE).getString(Constants.TAG_MESSAGE)
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
        return builder
    }

    private fun getAdminIntent(): PendingIntent? {
        val uniqueInt = (System.currentTimeMillis() and 0xfffffff).toInt()
        // Create an Intent for the activity you want to start
        val intent = Intent(this, ChatActivity::class.java)
        intent.putExtra(Constants.TAG_FROM, Constants.TAG_ADMIN)
        intent.flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        /*val stackBuilder = TaskStackBuilder.create(this)
        stackBuilder.addNextIntentWithParentStack(intent)
        // Create the TaskStackBuilder
        val resultPendingIntent: PendingIntent? = PendingIntent.getActivity(
            this, uniqueInt, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_ONE_SHOT
        )*/
        val resultPendingIntent =
            PendingIntent.getActivity(
                this,
                uniqueInt,
                intent,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_ONE_SHOT
                } else {
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_ONE_SHOT
                }
            )
        // set intent so it does not start a new activity
        /*intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        val stackBuilder = TaskStackBuilder.create(this)
        stackBuilder.addNextIntentWithParentStack(intent)
        // Create the TaskStackBuilder
        val resultPendingIntent: PendingIntent? = PendingIntent.getActivity(
            this, uniqueInt, intent,
            PendingIntent.FLAG_UPDATE_CURRENT
        )*/
        return resultPendingIntent
    }

    private fun getChatIntent(dataObject: JSONObject): PendingIntent? {
        // Create an Intent for the activity you want to start
        val dataMessage = JSONObject(dataObject.getString(Constants.TAG_MESSAGE))
        val messageObject = JSONObject(dataMessage.getString(Constants.TAG_MESSAGE))
        val intent = Intent(this, ChatActivity::class.java)
        intent.putExtra(Constants.TAG_FROM, Constants.TAG_NOTIFICATION)
        intent.putExtra(Constants.TAG_SCOPE, dataObject.getString(Constants.TAG_SCOPE))
        intent.putExtra(Constants.TAG_CHAT_ID, dataMessage.optString(Constants.TAG_CHAT_ID))
        intent.putExtra(
            Constants.TAG_BOOKING_ID,
            messageObject.optString(Constants.TAG_BOOKING_ID)
        )
        intent.putExtra(
            Constants.TAG_RECEIVER_ID,
            dataMessage.optString(Constants.TAG_USER_ID)
        )
        intent.putExtra(
            Constants.TAG_RECEIVER_NAME,
            dataMessage.optString(Constants.TAG_USER_NAME)
        )
        intent.putExtra(
            Constants.TAG_RECEIVER_IMAGE,
            dataMessage.optString(Constants.TAG_USER_IMAGE)
        )
        val uniqueInt = (System.currentTimeMillis() and 0xfffffff).toInt()
        // Create an Intent for the activity you want to start
        // set intent so it does not start a new activity
        intent.flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        /*val stackBuilder = TaskStackBuilder.create(this)
        stackBuilder.addNextIntentWithParentStack(intent)
        // Create the TaskStackBuilder
        val resultPendingIntent: PendingIntent? = PendingIntent.getActivity(
            this, uniqueInt, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_ONE_SHOT
        )*/
        val resultPendingIntent =
            PendingIntent.getActivity(
                this,
                uniqueInt,
                intent,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_ONE_SHOT
                } else {
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_ONE_SHOT
                }
            )
        return resultPendingIntent
    }

    private fun getBookingIntent(dataObject: JSONObject): PendingIntent? {
        // Create an Intent for the activity you want to start
        val dataMessage = JSONObject(dataObject.getString(Constants.TAG_MESSAGE))
        val messageObject = JSONObject(dataMessage.getString(Constants.TAG_MESSAGE))
        val intent =
            if (PrefUtils.getString(Constants.TAG_USER_TYPE, "") == Constants.TAG_USER)
                Intent(this, BookingDetailsActivity::class.java)
            else Intent(this, TaskerBookingDetailsActivity::class.java)
        intent.putExtra(Constants.TAG_FROM, Constants.TAG_NOTIFICATION)
        intent.putExtra(
            Constants.TAG_BOOKING_ID,
            messageObject.optString(Constants.TAG_BOOKING_ID)
        )
        // Create the TaskStackBuilder
        val resultPendingIntent: PendingIntent? = TaskStackBuilder.create(this).run {
            // Add the intent, which inflates the back stack
            addNextIntentWithParentStack(intent)
            // Get the PendingIntent containing the entire back stack
            getPendingIntent(0, if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_ONE_SHOT
            } else {
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_ONE_SHOT
            })
        }
        return resultPendingIntent
    }

    private fun getPaymentIntent(dataObject: JSONObject): PendingIntent? {
        // Create an Intent for the activity you want to start
        val dataMessage = JSONObject(dataObject.getString(Constants.TAG_MESSAGE))
        val messageObject = JSONObject(dataMessage.getString(Constants.TAG_MESSAGE))
        val intent = Intent(this, SettingsActivity::class.java)
        intent.putExtra(Constants.TAG_FROM, Constants.TAG_NOTIFICATION)
        intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        val uniqueInt = (System.currentTimeMillis() and 0xfffffff).toInt()
        val resultPendingIntent =
            PendingIntent.getActivity(
                this,
                uniqueInt,
                intent,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_ONE_SHOT
                } else {
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_ONE_SHOT
                }
            )
        return resultPendingIntent
    }

    fun buildDefaultNotification(dataObject: JSONObject) {
        if (dataObject.getString(Constants.TAG_MESSAGE) != null) {
            Timber.tag(TAG).d("buildNotification: %s", dataObject.getString(Constants.TAG_MESSAGE))
            val messageObject = JSONObject(dataObject.getString(Constants.TAG_MESSAGE))
            var builder = NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_notification)
                .setContentTitle(dataObject.getString(Constants.TAG_TITLE))
                .setContentText(messageObject.getString(Constants.TAG_MESSAGE))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
            createNotificationChannel(builder)
        }
    }

    private fun createNotificationChannel(builder: NotificationCompat.Builder) {
        // Create the NotificationChannel, but only on API 26+ because
        // the NotificationChannel class is new and not in the support library
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = getString(R.string.app_name)
            val descriptionText = getString(R.string.app_name)
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(
                CHANNEL_ID,
                name,
                importance
            ).apply {
                description = descriptionText
            }
            // Register the channel with the system
            val notificationManager: NotificationManager =
                getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
            showNotification(builder.build(), 0)
        }
    }

    fun showNotification(notification: Notification, id: Int) {
        var manager: NotificationManager =
            getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(id, notification)
    }

    private fun getUserProfile() {
        apiInterface = com.app.tudoayuda.api.ApiClient.createService(ApiInterface::class.java)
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
                            if (com.app.tudoayuda.api.AdminData.LIVE_TRACKING) {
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
                                Constants.TAG_PAYMENT_VERIFIED,
                                profileResponse.paymentVerified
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
                            GetSet.setPaymentVerified(
                                PrefUtils.getBoolean(
                                    Constants.TAG_PAYMENT_VERIFIED,
                                    false
                                )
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
}