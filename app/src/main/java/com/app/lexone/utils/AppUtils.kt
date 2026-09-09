package com.app.lexone.utils

import android.annotation.SuppressLint
import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.database.Cursor
import android.graphics.drawable.Drawable
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.StrictMode
import android.provider.MediaStore
import android.provider.Settings
import android.text.InputFilter
import android.text.Spanned
import android.text.TextUtils
import android.util.DisplayMetrics
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.datatransport.runtime.logging.Logging
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdView
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.snackbar.Snackbar
import com.app.lexone.R
import com.app.lexone.databinding.BottomAlertDialogBinding
import com.app.lexone.helper.LocaleManager
import com.app.lexone.helper.SocketIO
import com.app.lexone.helper.callback.OnOkayCancelClicked
import com.app.lexone.model.BookingStatus
import com.app.lexone.model.LanguageModel
import com.app.lexone.ui.home.HomeActivity
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.LoadAdError
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import timber.log.Timber
import java.io.*
import java.math.RoundingMode
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import java.text.DecimalFormat
import java.text.NumberFormat
import java.util.*
import java.util.regex.Matcher
import java.util.regex.Pattern


class AppUtils {

    @SuppressLint("CommitPrefEdits")
    constructor(context: Context) {
        mContext = context
    }

    companion object {
        private val TAG: String = AppUtils::class.java.simpleName
        lateinit var mContext: Context
        var instance: AppUtils? = null
        private var numberFormat: NumberFormat? = null
        private const val blockCharacterSet = "~#^|$%&*!"

        //        var EMAIL_PATTERN =
//            "[\\u0621-\\u064A\\u0660-\\u0669a-zA-Z0-9\\+\\.\\_\\%\\-\\+]{1,256}\\@[\\u0621-\\u064A\\u0660-\\u0669a-zA-Z0-9][\\u0621-\\u064A\\u0660-\\u0669a-zA-Z0-9\\-]{0,64}(\\.[\\u0621-\\u064A\\u0660-\\u0669a-zA-Z0-9][\\u0621-\\u064A\\u0660-\\u0669a-zA-Z0-9\\-]{0,25})+"
        private const val EMAIL_PATTERN = ("^[_A-Za-z0-9-\\+]+(\\.[_A-Za-z0-9-]+)*@"
                + "[A-Za-z0-9-]+(\\.[A-Za-z0-9]+)*(\\.[A-Za-z]{2,})$")
        var snackbar: Snackbar? = null
        var isExternalPlay = false

        fun getInstance(context: Context): AppUtils {
            if (null == instance)
                instance = AppUtils(context)
            return instance as AppUtils
        }

        var EMAIL_FILTER = InputFilter { source, start, end, dest, dstart, dend ->
            for (index in start until end) {
                if (Character.isSpaceChar(source[index])) {
                    return@InputFilter ""
                }
            }
            null
        }

        var EMOJI_FILTER = InputFilter { source, start, end, dest, dstart, dend ->
            for (index in start until end) {
                val type = Character.getType(source[index])
                if (type == Character.SURROGATE.toInt() || type == Character.NON_SPACING_MARK.toInt()
                    || type == Character.OTHER_SYMBOL.toInt() || type == Character.OTHER_PUNCTUATION.toInt()
                ) {
                    return@InputFilter ""
                } else if (!Character.isSpaceChar(source[index])) {
                    if (!Character.isLetterOrDigit(source[index])) {
                        return@InputFilter ""
                    }
                }
            }
            null
        }

        public fun makeToast(message: String) {
            Toast.makeText(mContext.applicationContext, message, Toast.LENGTH_SHORT).show()
        }

        public fun isValidEmail(email: String): Boolean {
            return email.matches(EMAIL_PATTERN.toRegex())
        }

        public fun formatPrice(price: Double): String {
            val decimalFormat = DecimalFormat("0.00")
            return decimalFormat.format(price)
        }

        fun showNoInternetSnack(activity: Activity, parentLay: View, isConnected: Boolean) {
            if (snackbar != null) {
                snackbar?.dismiss()
                snackbar = null
            }
            if (!isConnected) {
                snackbar = Snackbar.make(
                    parentLay,
                    activity.getString(R.string.no_internet_connection),
                    Snackbar.LENGTH_INDEFINITE
                )
                snackbar?.show()
            }
        }

        fun showSoftKeyBoard(activity: Activity) {
            val imm: InputMethodManager =
                activity.getSystemService(Activity.INPUT_METHOD_SERVICE) as InputMethodManager
            var view = activity.currentFocus
            if (view == null) {
                view = View(activity)
            }
            imm.showSoftInput(view, InputMethodManager.SHOW_IMPLICIT)
        }

        fun showKeyboard(context: Context, view: View) {
            val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            imm.showSoftInput(view, InputMethodManager.SHOW_IMPLICIT)
        }

        fun hideSoftKeyBoard(activity: Activity) {
            val imm: InputMethodManager =
                activity.getSystemService(Activity.INPUT_METHOD_SERVICE) as InputMethodManager
            //Find the currently focused view, so we can grab the correct window token from it.
            var view = activity.currentFocus
            //If no view currently has focus, create a new one, just so we can grab a window token from it
            if (view == null) {
                view = View(activity)
            }
            imm.hideSoftInputFromWindow(view.windowToken, 0)
        }

        /**
         * Returns the consumer friendly device name
         */
        fun getDeviceName(): String? {
            val manufacturer = Build.MANUFACTURER
            val model = Build.MODEL
            Logging.i(TAG, "getDeviceName: $manufacturer $model","")
            return "$manufacturer $model"
        }

        /**
         * Returns the Profile Placeholder drawable
         */
        fun getProfilePlaceHolder(): Drawable? {
            return ContextCompat.getDrawable(mContext, R.drawable.default_user_image)
        }

        /**
         * Returns the Item image Placeholder drawable
         */
        fun getPlaceHolderImage(): Drawable? {
            return ContextCompat.getDrawable(mContext, R.drawable.placeholder_image)
        }

        /**
         * Returns the Map image Placeholder drawable
         */
        fun getMapPlaceHolderImage(): Drawable? {
            return ContextCompat.getDrawable(mContext, R.drawable.location_color)
        }

        /**
         * Returns the Item image error drawable
         */
        fun getErrorImage(): Drawable? {
            return ContextCompat.getDrawable(mContext, R.drawable.error_image)
        }

        /**
         * Returns the Item image error drawable
         */
        fun getGifErrorImage(): Drawable? {
            return ContextCompat.getDrawable(mContext, R.drawable.gif)
        }

        fun getBytes(filePath: Uri): ByteArray {
            val baos = ByteArrayOutputStream()
            val fis: FileInputStream
            try {
                fis = FileInputStream(File(filePath.path.toString()))
                val buf = ByteArray(1024)
                var n: Int
                while (-1 != fis.read(buf).also { n = it }) baos.write(buf, 0, n)
            } catch (e: Exception) {
                e.printStackTrace()
            }
            val bytes: ByteArray = baos.toByteArray()
            return bytes
        }

        public fun showPermissionAlert(
            activity: AppCompatActivity,
            rationaleTitle: String,
            rationaleMessage: String
        ) {

            val dialog =
                Dialog(activity, com.stripe.android.R.style.Theme_MaterialComponents_Light_Dialog_Alert_Bridge)
            dialog.setCancelable(true)
            dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
            dialog.setContentView(R.layout.dialog_permission_alert)
            val displayMetrics = DisplayMetrics()
            activity.windowManager.defaultDisplay.getMetrics(displayMetrics)
            dialog.window?.setLayout(
                displayMetrics.widthPixels * 90 / 100,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )

            dialog.window?.setBackgroundDrawable(
                ContextCompat.getDrawable(
                    mContext, R.drawable.rounded_square_white_bg
                )
            )
            dialog.window?.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
            dialog.window?.addFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS);
            val txtTitle = dialog.findViewById(R.id.txtTitle) as TextView
            val txtMessage = dialog.findViewById(R.id.txtMessage) as TextView
            val btnOk = dialog.findViewById(R.id.btnOk) as Button
            val btnCancel = dialog.findViewById(R.id.btnCancel) as Button
            txtTitle.text = rationaleTitle
            txtMessage.text = rationaleMessage
            btnOk.setOnClickListener {
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                val uri: Uri = Uri.fromParts("package", activity.packageName, null)
                intent.data = uri
                activity.startActivityForResult(intent, PermissionUtils.SETTINGS_PERMISSION_CODE)
                dialog.dismiss()
            }
            btnCancel.setOnClickListener {
                dialog.dismiss()
            }
            dialog.show()
        }

        public fun showPermissionAlert(
            activity: AppCompatActivity,
            rationaleTitle: String,
            rationaleMessage: String,
            listener: OnOkayCancelClicked
        ) {

            val dialog =
                Dialog(activity, com.stripe.android.R.style.Theme_MaterialComponents_Light_Dialog_Alert_Bridge)
            dialog.setCancelable(false)
            dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
            dialog.setContentView(R.layout.dialog_permission_alert)
            val displayMetrics = DisplayMetrics()
            activity.windowManager.defaultDisplay.getMetrics(displayMetrics)
            dialog.window?.setLayout(
                displayMetrics.widthPixels * 90 / 100,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )

            dialog.window?.setBackgroundDrawable(
                ContextCompat.getDrawable(
                    mContext, R.drawable.rounded_square_white_bg
                )
            )
            dialog.window?.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
            dialog.window?.addFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS);
            val txtTitle = dialog.findViewById(R.id.txtTitle) as TextView
            val txtMessage = dialog.findViewById(R.id.txtMessage) as TextView
            val btnOk = dialog.findViewById(R.id.btnOk) as Button
            val btnCancel = dialog.findViewById(R.id.btnCancel) as Button
            btnCancel.visibility = View.GONE
            txtTitle.text = rationaleTitle
            txtMessage.text = rationaleMessage
            btnOk.setOnClickListener {
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                val uri: Uri = Uri.fromParts("package", activity.packageName, null)
                intent.data = uri
                activity.startActivityForResult(intent, PermissionUtils.SETTINGS_PERMISSION_CODE)
                dialog.dismiss()
                listener.onOkayClicked("")
            }
            btnCancel.setOnClickListener {
                dialog.dismiss()
                listener.onCancelClicked("")
            }
            dialog.show()
        }

        public fun showSignupAlertDialog(activity: AppCompatActivity) {
            val dialogBinding = BottomAlertDialogBinding.inflate(activity.layoutInflater)
            val deactivateDialog: BottomSheetDialog =
                BottomSheetDialog(activity, R.style.BottomSheetDialog)
            deactivateDialog.setContentView(dialogBinding.root)
            dialogBinding.txtTitle.text = activity.getString(R.string.alert)
            dialogBinding.txtMessage.text = activity.getString(R.string.tasker_signup_description)

            dialogBinding.btnCancel.setOnClickListener(View.OnClickListener {
                deactivateDialog.dismiss()
            })

            dialogBinding.btnYes.setOnClickListener(View.OnClickListener {
                val intent: Intent =
                    Intent(activity, HomeActivity::class.java)
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK)
                activity.startActivity(intent)
                activity.finish()
            })

            deactivateDialog.setOnShowListener { dialogInterface ->
                val dialog = dialogInterface as BottomSheetDialog
                val bottomSheet = dialog.findViewById<View>(R.id.design_bottom_sheet)
                if (bottomSheet != null) {
                    BottomSheetBehavior.from(bottomSheet).state =
                        BottomSheetBehavior.STATE_EXPANDED
                    BottomSheetBehavior.from(bottomSheet).skipCollapsed = true
                    BottomSheetBehavior.from(bottomSheet).isHideable = true
                }
            }

            deactivateDialog.setOnDismissListener { dialogInterface ->
                val dialog = dialogInterface as BottomSheetDialog
                val bottomSheet = dialog.findViewById<View>(R.id.design_bottom_sheet)
                if (bottomSheet != null) {
                    BottomSheetBehavior.from(bottomSheet).state =
                        BottomSheetBehavior.STATE_COLLAPSED
                    BottomSheetBehavior.from(bottomSheet).skipCollapsed = true
                    BottomSheetBehavior.from(bottomSheet).isHideable = true
                }
            }

            if (!deactivateDialog.isShowing) {
                deactivateDialog.show()
            }
        }

        fun getBookingStatusList(mContext: Context, status: String): String {
            return when (status) {
                BookingStatus.TAG_REQUESTED -> {
                    mContext.getString(R.string.pre_booking)
                }
                BookingStatus.TAG_ACCEPTED -> {
                    mContext.getString(R.string.accepted)
                }
                BookingStatus.TAG_COMPLETED -> {
                    mContext.getString(R.string.completed)
                }
                BookingStatus.TAG_STARTED -> {
                    mContext.getString(R.string.started)
                }
                BookingStatus.TAG_PAID -> {
                    mContext.getString(R.string.paid)
                }
                BookingStatus.TAG_CANCELLED -> {
                    mContext.getString(R.string.cancelled)
                }
                BookingStatus.TAG_REFUNDED -> {
                    if (PrefUtils.getString(Constants.TAG_USER_TYPE, "").toString()
                            .equals(Constants.TAG_USER)
                    ) {
                        mContext.getString(R.string.refunded)
                    } else {
                        mContext.getString(R.string.cancelled)
                    }
                }
                else -> status
            }
        }

        fun getNumberFormat(): NumberFormat? {
            if (numberFormat == null) {
                numberFormat = NumberFormat.getInstance(Locale.ENGLISH)
                numberFormat?.isGroupingUsed = false
                numberFormat?.roundingMode = RoundingMode.HALF_EVEN
                numberFormat?.maximumFractionDigits = com.app.lexone.api.AdminData.afterDecimal.toInt()
                numberFormat?.maximumIntegerDigits = com.app.lexone.api.AdminData.beforeDecimal.toInt()
            }
            return numberFormat
        }
        public fun getImagePathFromUri(context: Context, uri: Uri): String? {
            var imagePath: String? = null
            val projection = arrayOf(MediaStore.Images.Media.DATA)
            val cursor: Cursor? = context.contentResolver.query(uri, projection, null, null, null)
            cursor?.use {
                if (it.moveToFirst()) {
                    val columnIndex = it.getColumnIndexOrThrow(MediaStore.Images.Media.DATA)
                    imagePath = it.getString(columnIndex)
                }
            }
            return imagePath
        }
        fun preventMultiClick(view: View) {
            view.isEnabled = false
            Handler().postDelayed(Runnable { view.isEnabled = true }, 500)
        }

        fun showMaintenanceDialog(activity: Activity) {
            if (activity.isFinishing || activity.isDestroyed) return
            
            val display: android.view.Display = activity.windowManager.defaultDisplay
            val dialog = Dialog(activity)
            dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
            dialog.window!!.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT))
            dialog.setContentView(R.layout.default_popup)
            dialog.window!!.setLayout(display.width * 90 / 100, ViewGroup.LayoutParams.WRAP_CONTENT)
            dialog.setCancelable(false)
            
            val title = dialog.findViewById<TextView>(R.id.title)
            val yes = dialog.findViewById<TextView>(R.id.yes)
            val no = dialog.findViewById<TextView>(R.id.no)
            
            title.text = activity.getString(R.string.maintenance_message)
            no.text = activity.getString(R.string.ok)
            yes.visibility = View.GONE
            
            no.setOnClickListener { 
                dialog.dismiss()
                activity.finishAffinity()
            }
            
            if (!dialog.isShowing) {
                dialog.show()
            }
        }

        fun getFormattedPhoneNumber(phoneNumber: String): String {
            var phone = phoneNumber
            if (phone.contains("+")) {
                phone = phone.replace("+", "")
            }
            val builder = StringBuilder()
            if (LocaleManager.isRTL()) {
                builder.append(phone)
                builder.append("+")
            } else {
                builder.append("+")
                builder.append(phone)
            }
            return builder.toString()
        }

        fun getApiPhoneNumber(phoneNumber: String): String {
            var phone = phoneNumber
            val builder = StringBuilder()
            if (phone.contains("+")) {
                phone = phone.replace("+", "")
                builder.append("+")
            }
            builder.append(phone)
            return builder.toString()
        }

        public fun getBookingObject(
            context: Context,
            chatId: String?, bookingId: String, receiverId: String,
            messageType: String,
            message: String,
            servicePrice: String,
            isActive: String
        ): JSONObject {
            val jsonObject = JSONObject()
            jsonObject.put(Constants.TAG_TYPE, SocketIO.BOOKING_CHAT)
            jsonObject.put(Constants.TAG_USER_ID, GetSet.getUserId())
            jsonObject.put(Constants.TAG_USER_NAME, GetSet.getName())
            jsonObject.put(Constants.TAG_USER_IMAGE, GetSet.getUserImage())
            jsonObject.put(Constants.TAG_RECEIVER_ID, receiverId)
            jsonObject.put(Constants.TAG_CHAT_ID, chatId)
            jsonObject.put(
                Constants.TAG_MESSAGE_ID,
                GetSet.getUserId() + System.currentTimeMillis().toString()
            )
            jsonObject.put(Constants.TAG_DATE, DateUtils.getInUTCFormat(System.currentTimeMillis()))
            jsonObject.put(Constants.TAG_MESSAGE_TYPE, messageType)
            val messageObject = JSONObject()
            messageObject.put(Constants.TAG_TYPE, messageType)
            messageObject.put(Constants.TAG_MESSAGE, message)
            messageObject.put(Constants.TAG_ATTACHMENT, "")
            messageObject.put(Constants.TAG_LAT, "")
            messageObject.put(Constants.TAG_LON, "")
            messageObject.put(Constants.TAG_BOOKING_ID, bookingId)
            messageObject.put(Constants.TAG_QUOTE_PRICE, servicePrice)
            messageObject.put(Constants.TAG_IS_ACTIVE, isActive)
            jsonObject.put(Constants.TAG_MESSAGE, messageObject)
            Timber.tag(TAG).d("getBookingObject: %s", jsonObject.toString())
            return jsonObject
        }

        fun getTaskerQuoteObject(
            context: Context,
            chatId: String,
            bookingId: String,
            receiverId: String,
            messageType: String,
            message: String,
            description: String,
            isActive: String,
            quotePrice: String,
        ): JSONObject {
            val jsonObject = JSONObject()
            jsonObject.put(Constants.TAG_TYPE, SocketIO.BOOKING_CHAT)
            jsonObject.put(Constants.TAG_USER_ID, GetSet.getUserId())
            jsonObject.put(Constants.TAG_USER_NAME, GetSet.getName())
            jsonObject.put(Constants.TAG_USER_IMAGE, GetSet.getUserImage())
            jsonObject.put(Constants.TAG_RECEIVER_ID, receiverId)
            jsonObject.put(Constants.TAG_CHAT_ID, chatId)
            jsonObject.put(
                Constants.TAG_MESSAGE_ID,
                GetSet.getUserId() + System.currentTimeMillis().toString()
            )
            jsonObject.put(Constants.TAG_DATE, DateUtils.getInUTCFormat(System.currentTimeMillis()))
            jsonObject.put(Constants.TAG_MESSAGE_TYPE, messageType)
            val messageObject = JSONObject()
            messageObject.put(Constants.TAG_TYPE, messageType)
            messageObject.put(Constants.TAG_MESSAGE, message)
            messageObject.put(Constants.TAG_DESCRIPTION, description)
            messageObject.put(Constants.TAG_ATTACHMENT, "")
            messageObject.put(Constants.TAG_LAT, "")
            messageObject.put(Constants.TAG_LON, "")
            messageObject.put(Constants.TAG_BOOKING_ID, bookingId)
            messageObject.put(Constants.TAG_QUOTE_PRICE, quotePrice)
            messageObject.put(Constants.TAG_PRICE, com.app.lexone.api.AdminData.currencySymbol + quotePrice)
            messageObject.put(Constants.TAG_IS_ACTIVE, isActive)
            jsonObject.put(Constants.TAG_MESSAGE, messageObject)
            return jsonObject
        }

        public fun getPricingType(
            context: Context,
            currencySymbol: String,
            servicePrice: String,
            servicePricing: String
        ): String {
            return if (servicePricing == Constants.TAG_UNIT) {
                String.format(
                    context.getString(R.string.price_format), currencySymbol,
                    servicePrice, context.getString(R.string.unit)
                )
            } else {
                String.format(
                    context.getString(R.string.price_format), currencySymbol,
                    servicePrice, context.getString(R.string.hr)
                )
            }
        }

        public fun getBookingPricingType(
            context: Context,
            currencySymbol: String,
            servicePrice: String,
            servicePricing: String,
            serviceQuantity: String
        ): String {
            val formattedPrice = if (servicePricing == Constants.TAG_UNIT) {
                /*String.format(
                    context.getString(R.string.booking_price_format), currencySymbol,
                    servicePrice, context.getString(R.string.unit), "x", serviceQuantity
                )*/
                if (LocaleManager.isRTL()) {
                    currencySymbol + " " + servicePrice + "/" + context.getString(R.string.unit) + " " +
                            serviceQuantity + "x"
                } else {
                    currencySymbol + " " + servicePrice + "/" + context.getString(R.string.unit) +
                            " x " + serviceQuantity
                }
            } else {
                String.format(
                    context.getString(R.string.booking_price_format), currencySymbol,
                    servicePrice, context.getString(R.string.hr), "x", serviceQuantity
                )
                /*if (LocaleManager.isRTL()) {
                    currencySymbol + " " + servicePrice + "/" + context.getString(R.string.hr) +
                            " x $serviceQuantity"
                } else {
                    currencySymbol + " " + servicePrice + "/" + context.getString(R.string.hr) +
                            " x " + serviceQuantity
                }*/
            }
            Timber.tag(TAG).d("getBookingPricingType: %s", formattedPrice)
            return formattedPrice.toString()
        }

        public fun getLanguages(mContext: Context): MutableList<LanguageModel> {
            val policy = StrictMode.ThreadPolicy.Builder().permitAll().build()
            StrictMode.setThreadPolicy(policy)
            val languageList = ArrayList<LanguageModel>()
            var conn: HttpURLConnection? = null
            val sb =
                StringBuilder("https://translation.googleapis.com/language/translate/v2/languages")
            sb.append("?key=").append("AIzaSyChPMMlt1-gVYJd_UMjQTea2rYUXRssn_k")
            Timber.tag(TAG).d("getLanguages: %s", sb.toString())
            try {
                val url = URL(sb.toString())
                conn = url.openConnection() as HttpURLConnection
                conn.doOutput = true
                conn.requestMethod = "POST"
                conn.useCaches = false
                conn.connectTimeout = 10000
                conn.readTimeout = 10000
                conn.setRequestProperty("Content-Type", "application/json")

                //Create JSONObject here
                val jsonParam = JSONObject()
                jsonParam.put("target", Constants.DEFAULT_LANGUAGE_CODE)
                val out = OutputStreamWriter(conn.outputStream)
                out.write(jsonParam.toString())
                out.close()
                val httpResult: Int = conn.responseCode
                if (httpResult == HttpURLConnection.HTTP_OK) {
                    val resultBuilder = java.lang.StringBuilder()
                    val br = BufferedReader(
                        InputStreamReader(
                            conn.inputStream, StandardCharsets.UTF_8
                        )
                    )
                    var line: String? = null
                    while (br.readLine().also { line = it } != null) {
                        resultBuilder.append(line).append("\n")
                    }
                    br.close()
                    Timber.tag(TAG).i("doInBackgroundResult: $resultBuilder")
                    val resultObject = JSONObject(resultBuilder.toString())
                    val dataObject = resultObject.getJSONObject("data")
                    val languageArray: JSONArray = dataObject.getJSONArray("languages")
                    for (i in 0 until languageArray.length()) {
                        val model = LanguageModel(
                            languageArray.getJSONObject(i).getString("name"),
                            languageArray.getJSONObject(i).getString("language")
                        )
                        languageList.add(model)
                    }
                } else {
                    Timber.tag(TAG).e("doInBackground: %s", conn.responseMessage)
                }
            } catch (e: IOException) {
                e.printStackTrace()
            } catch (e: JSONException) {
                e.printStackTrace()
            }
            return languageList
        }

        public fun getTranslatedMessage(mContext: Context, message: String): String {
            val policy = StrictMode.ThreadPolicy.Builder().permitAll().build()
            StrictMode.setThreadPolicy(policy)
            var conn: HttpURLConnection? = null
            val sb =
                StringBuilder("https://translation.googleapis.com/language/translate/v2?target=")

            sb.append(
                PrefUtils.getString(
                    Constants.TAG_TRANSLATE_LANGUAGE_CODE,
                    Constants.DEFAULT_LANGUAGE_CODE
                )
            )
            sb.append("&q=")
            sb.append(message.trim())
            sb.append("&key=").append("AIzaSyChPMMlt1-gVYJd_UMjQTea2rYUXRssn_k")
            try {
                val url = URL(sb.toString())
                conn = url.openConnection() as HttpURLConnection
                conn.doOutput = true
                conn.requestMethod = "GET"
                conn.setRequestProperty("Accept-Charset", "UTF-8")
                val resultBuilder = java.lang.StringBuilder()
                val reader = BufferedReader(
                    InputStreamReader(
                        conn.inputStream
                    )
                )
                var line: String? = null
                while ((reader.readLine().also { line = it }) != null) {
                    resultBuilder.append(line + "\n")
                }
                return parseTranslatedMsg(resultBuilder.toString())
            } catch (e: IOException) {
                e.printStackTrace()
            } catch (e: NullPointerException) {
                e.printStackTrace()
            } catch (e: JSONException) {
                e.printStackTrace()
            }
            return message
        }

        private fun parseTranslatedMsg(message: String): String {
            var translatedMsg: String = message
            var jsonObject: JSONObject? = null
            try {
                jsonObject = JSONObject(translatedMsg)
                val dataObject = jsonObject.getJSONObject("data")
                val translationArray = dataObject.getJSONArray("translations")
                if (translationArray.length() > 0) {
                    val translatedText = translationArray.getJSONObject(0)
                    translatedMsg = translatedText.optString("translatedText")
                }
            } catch (e: JSONException) {
                e.printStackTrace()
            }
            return translatedMsg
        }

        public fun initAd(adView: AdView?) {
            /*if (Constants.GOOGLE_AD_ENABLED && adView != null) {
                Log.d(TAG, "initAd11111111111111111111: ")
                adView.visibility = View.VISIBLE
                val adRequest = AdRequest.Builder().build()
                adView.loadAd(adRequest)
            } else {
                adView?.visibility = View.GONE
            }*/
            if (Constants.GOOGLE_AD_ENABLED && adView != null) {
                Log.d(TAG, "Initializing Ad...")

                // Make the ad view visible
                adView.visibility = View.VISIBLE

                // Create an ad request
                val adRequest = AdRequest.Builder().build()

                // Set an ad listener to handle ad loading events
                adView.adListener = object : AdListener() {
                    override fun onAdFailedToLoad(adError: LoadAdError) {
                        // Log the error message to the console
                        Log.e(TAG, "Ad failed to load: ${adError.message}")
                    }

                    override fun onAdLoaded() {
                        // Ad successfully loaded
                        Log.d(TAG, "Ad successfully loaded")
                    }

                    override fun onAdClosed() {
                        Log.d(TAG, "Ad closed by user")
                    }

                    override fun onAdClicked() {
                        Log.d(TAG, "Ad clicked")
                    }

                    override fun onAdOpened() {
                        Log.d(TAG, "Ad opened")
                    }
                }

                // Load the ad
                adView.loadAd(adRequest)

            } else {
                // Hide the ad view if ads are disabled or adView is null
                adView?.visibility = View.GONE
                Log.d(TAG, "Ads are disabled or AdView is null")
            }
        }

        public fun getThemePref(mContext: Context): SharedPreferences {
            val themePref = mContext.getSharedPreferences(
                AppPref.TAG_THEME_PREF,
                AppPref.PRIVATE_MODE
            )
            return themePref
        }

        fun pauseExternalAudio(context: Context) {
            val manager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            if (manager.isMusicActive) {
                isExternalPlay = true
                val i = Intent("com.android.music.musicservicecommand")
                i.putExtra("command", "pause")
                context.sendBroadcast(i)
            }
        }

        fun resumeExternalAudio(context: Context) {
            if (isExternalPlay) {
                isExternalPlay = false
                val i = Intent("com.android.music.musicservicecommand")
                i.putExtra("command", "play")
                context.sendBroadcast(i)
            }
        }
    }

    /**
     * Class for Price Decimal Filter
     */
    public class DecimalDigitsInputFilter internal constructor(
        digitsBeforeZero: Long,
        digitsAfterZero: Long
    ) :
        InputFilter {
        var mDigitsBeforeZero: Long = digitsBeforeZero
        var mDigitsAfterZero: Long = digitsAfterZero
        var mPattern: Pattern

        init {
            mPattern = Pattern.compile(
                "-?[0-9]{0," + mDigitsBeforeZero + "}+((\\.[0-9]{0," + mDigitsAfterZero
                        + "})?)||(\\.)?"
            )
        }

        override fun filter(
            source: CharSequence,
            start: Int,
            end: Int,
            dest: Spanned,
            dstart: Int,
            dend: Int
        ): CharSequence? {
            val replacement = source.subSequence(start, end).toString()
            val newVal: String =
                (dest.subSequence(0, dstart).toString().toString() + replacement
                        + dest.subSequence(dend, dest.length).toString())
            val matcher: Matcher = mPattern.matcher(newVal)
            if (matcher.matches()) {
                return null
            }
            return if (TextUtils.isEmpty(source)) {
                dest.subSequence(dstart, dend)
            } else {
                ""
            }
        }
    }
}