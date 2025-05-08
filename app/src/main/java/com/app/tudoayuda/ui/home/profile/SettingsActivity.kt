package com.app.tudoayuda.ui.home.profile

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.DialogInterface
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.gson.Gson
import com.app.tudoayuda.R
import com.app.tudoayuda.api.ApiConstants
import com.app.tudoayuda.api.ApiInterface
import com.app.tudoayuda.app.BaseActivity
import com.app.tudoayuda.databinding.ActivitySettingsBinding
import com.app.tudoayuda.databinding.BottomAlertDialogBinding
import com.app.tudoayuda.helper.LocaleManager
import com.app.tudoayuda.helper.ThemeHelper
import com.app.tudoayuda.helper.ThemeHelper.applyTheme
import com.app.tudoayuda.helper.connectivity.NetworkStatus
import com.app.tudoayuda.model.ProfileResponse
import com.app.tudoayuda.ui.DialogLoadingProgress
import com.app.tudoayuda.ui.home.HomeActivity
import com.app.tudoayuda.ui.webview.WebViewActivity
import com.app.tudoayuda.utils.*
import com.stripe.android.PaymentConfiguration
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import timber.log.Timber
import java.lang.ref.WeakReference


class SettingsActivity : BaseActivity() {

    companion object {
        val TAG = SettingsActivity::class.java.simpleName
    }

    private lateinit var mContext: Context
    private lateinit var apiInterface: ApiInterface
    private lateinit var apiInterfaceStripe: ApiInterface
    private lateinit var binding: ActivitySettingsBinding
    private lateinit var deactivateDialog: BottomSheetDialog
    private lateinit var dialogLoading: DialogLoadingProgress
    private var from: String? = null

    @SuppressLint("TimberArgCount")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.d(
            TAG,
            "Authorization: " + PrefUtils.getString(ApiConstants.TAG_AUTHORIZATION, "").toString()
        )
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        initValues()
        initView()
        Timber.tag(TAG).d("checkterms", "url")
    }

    private fun initValues() {
        mContext = this
        apiInterface = com.app.tudoayuda.api.ApiClient.createService(ApiInterface::class.java)
        PaymentConfiguration.init(applicationContext, com.app.tudoayuda.api.AdminData.stripePublicKey.toString())
        from = intent.getStringExtra(Constants.TAG_FROM)
    }

    private fun initView() {
        dialogLoading = DialogLoadingProgress()
        binding.toolBar.btnBack.rotation = if (LocaleManager.isRTL()) 180F else 0F
        binding.btnPayment.rotation = if (LocaleManager.isRTL()) 180F else 0F
        binding.toolBar.txtTitle.text = getString(R.string.my_account_settings)
        binding.btnAvailability.isChecked = PrefUtils.getBoolean(Constants.TAG_WORK_MODE, false)
        binding.btnChatNotification.isChecked =
            PrefUtils.getBoolean(Constants.TAG_CHAT_NOTIFICATION, false)
        binding.btnBookingNotification.isChecked =
            PrefUtils.getBoolean(Constants.TAG_BOOKING_NOTIFICATION, false)
        binding.btnBookingEmail.isChecked = PrefUtils.getBoolean(Constants.TAG_BOOKING_EMAIL, false)
        binding.btnPaymentEmail.isChecked = PrefUtils.getBoolean(Constants.TAG_PAYMENT_EMAIL, false)
        if (PrefUtils.getString(Constants.TAG_USER_TYPE, "") == Constants.TAG_TASKER) {
            binding.availabilityLay.visibility = View.VISIBLE
        } else {
            binding.availabilityLay.visibility = View.GONE
        }
        if (PrefUtils.getBoolean(Constants.TAG_PAYMENT_VERIFIED, false)) {
            binding.txtAddPayment.text = getString(R.string.modify_your_payment_settings)
        } else {
            binding.txtAddPayment.text = getString(R.string.add_your_payment_settings)
        }
        binding.themeLay.visibility = if (Constants.DARK_THEME_ENABLED) View.VISIBLE else View.GONE
        //binding.themeLay.visibility = View.GONE
        initDeactivateDialog()
        initClickListener()
        if (from.equals(Constants.TAG_HOME)) {
            binding.paymentLay.performClick()
        }
    }

    private fun initClickListener() {
        binding.toolBar.btnBack.setOnClickListener {
            onBackPressed()
        }
        binding.deactivateLay.setOnClickListener(View.OnClickListener {
            if (!deactivateDialog.isShowing) deactivateDialog.show()
        })

        if (PrefUtils.getString(Constants.TAG_USER_TYPE, "").equals(Constants.TAG_TASKER)) {
            binding.paymentLay.visibility = View.VISIBLE
        } else {
            binding.paymentLay.visibility = View.GONE
        }

        binding.paymentLay.setOnClickListener(View.OnClickListener {
            /*val intent = Intent(this, StripeKeyActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            startActivity(intent)*/
            /*val intent = Intent(this, ChooseCountryActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            startActivity(intent)*/
            getStripeUrl()
/*
            val stripeurl = "https://connect.stripe.com/express/oauth/authorize?redirect_uri=https://php8.hitasoft.in/idemandv1.2.1/web/&client_id=ca_IYcy30gRJSRll7LpVNQQ4oXgoryQHUUA"
*/
/*            val stripeurl = "https://connect.stripe.com/express/oauth/authorize?redirect_uri=https://tudoayuda.com/web/&client_id=ca_NzmCjmEXICZPw99A8KsdHRvdsrN77dRo"

            val weakActivity = WeakReference<Activity>(this@SettingsActivity)
            weakActivity.get()?.let {
                val intentOpenUri =
                    Intent(mContext, WebViewActivity::class.java)
                intentOpenUri.putExtra(
                    Constants.TAG_FROM,
                    Constants.TAG_PAYMENT
                )

                intentOpenUri.putExtra(Constants.TAG_STRIPE_URL, stripeurl)
                startActivity(intentOpenUri)
            }*/

        })
        binding.btnPayment.setOnClickListener {
            binding.paymentLay.performClick()
        }
        binding.languageLay.setOnClickListener(View.OnClickListener {
            val intent = Intent(this, LanguageActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            startActivity(intent)
        })
        binding.btnAvailability.setOnCheckedChangeListener { buttonView, isChecked ->
            val requestMap: HashMap<String, String> = HashMap()
            requestMap[Constants.TAG_USER_ID] = GetSet.getUserId()
            requestMap[Constants.TAG_WORK_MODE] = isChecked.toString()
            saveProfile(requestMap)
        }
        binding.btnChatNotification.setOnCheckedChangeListener { buttonView, isChecked ->
            val requestMap: HashMap<String, String> = HashMap()
            requestMap[Constants.TAG_USER_ID] = GetSet.getUserId()
            requestMap[Constants.TAG_CHAT_NOTIFICATION] = isChecked.toString()
            saveProfile(requestMap)
        }
        binding.btnBookingNotification.setOnCheckedChangeListener { buttonView, isChecked ->
            val requestMap: HashMap<String, String> = HashMap()
            requestMap[Constants.TAG_USER_ID] = GetSet.getUserId()
            requestMap[Constants.TAG_BOOKING_NOTIFICATION] = isChecked.toString()
            saveProfile(requestMap)
        }
        binding.btnBookingEmail.setOnCheckedChangeListener { buttonView, isChecked ->
            val requestMap: HashMap<String, String> = HashMap()
            requestMap[Constants.TAG_USER_ID] = GetSet.getUserId()
            requestMap[Constants.TAG_BOOKING_EMAIL] = isChecked.toString()
            saveProfile(requestMap)
        }
        binding.btnPaymentEmail.setOnCheckedChangeListener { buttonView, isChecked ->
            val requestMap: HashMap<String, String> = HashMap()
            requestMap[Constants.TAG_USER_ID] = GetSet.getUserId()
            requestMap[Constants.TAG_PAYMENT_EMAIL] = isChecked.toString()
            saveProfile(requestMap)
        }
        binding.themeLay.setOnClickListener(View.OnClickListener {
            showThemeDialog()
        })
    }

    private fun getStripeUrl() {
        if (NetworkStatus.isConnected) {
            showLoading()
            Log.e("stripeurlparam","-"+GetSet.getUserId()+" "+PrefUtils.getString(ApiConstants.TAG_AUTHORIZATION, "").toString())
            apiInterface = com.app.tudoayuda.api.ApiClient.createService(ApiInterface::class.java)
            val call: Call<HashMap<String, String>> = apiInterface.getStripeUrl(GetSet.getUserId()/*,PrefUtils.getString(ApiConstants.TAG_AUTHORIZATION, "").toString()*/)
            call.enqueue(object : Callback<HashMap<String, String>> {
                override fun onResponse(
                    call: Call<HashMap<String, String>>,
                    response: Response<HashMap<String, String>>
                ) {
                    Log.e("stripeurlparam","-"+response.toString())

                    if (response.isSuccessful) {
                        val responseMap = response.body()
                        if (responseMap?.get(ApiConstants.TAG_STATUS_CODE)
                                ?.toInt() == ApiConstants.OK
                        ) {
                            val stripeurl = responseMap.get(Constants.TAG_STRIPE_URL)
                            Log.e("stripeurlparam","-"+stripeurl)

                            //    val stripeurl = "https://connect.stripe.com/express/oauth/authorize?redirect_uri=https://idemand.appkodes.in/&client_id=ca_CsQol6P5WjAolKMIUFMosBYg1yoFEkXd"
                            val weakActivity = WeakReference<Activity>(this@SettingsActivity)
                            weakActivity.get()?.let {
                                val intentOpenUri =
                                    Intent(mContext, WebViewActivity::class.java)
                                intentOpenUri.putExtra(
                                    Constants.TAG_FROM,
                                    Constants.TAG_PAYMENT
                                )
                                Log.e("stripeurlparam","-"+stripeurl)

                                intentOpenUri.putExtra(Constants.TAG_STRIPE_URL, stripeurl)
                                startActivity(intentOpenUri)
                            }
                        } else {
                            AppUtils.makeToast(responseMap?.get(Constants.TAG_MESSAGE).toString())
                        }
                    }
                    hideLoading()
                }

                override fun onFailure(call: Call<HashMap<String, String>>, t: Throwable) {
                    call.cancel()
                    Timber.tag(TAG).e("stripeurlparamFailure" + ": %s", t.message)
                    hideLoading()
                }
            })
        }
    }

    private fun initDeactivateDialog() {
        val dialogBinding = BottomAlertDialogBinding.inflate(layoutInflater)
        deactivateDialog = BottomSheetDialog(this, R.style.BottomSheetDialog)
        deactivateDialog.setContentView(dialogBinding.root)
        if (LocaleManager.isRTL()) {
            dialogBinding.btnYes.background =
                ContextCompat.getDrawable(this, R.drawable.bottom_btn_left)
            dialogBinding.btnYes.backgroundTintList =
                ContextCompat.getColorStateList(
                    this,
                    R.color.colorPrimary
                )
            dialogBinding.btnCancel.background =
                ContextCompat.getDrawable(this, R.drawable.bottom_btn_right)
            dialogBinding.btnCancel.backgroundTintList =
                ContextCompat.getColorStateList(
                    this,
                    R.color.colorPrimaryDark
                )
        } else {
            dialogBinding.btnYes.background =
                ContextCompat.getDrawable(this, R.drawable.bottom_btn_right)
            dialogBinding.btnYes.backgroundTintList =
                ContextCompat.getColorStateList(
                    this,
                    R.color.colorPrimary
                )
            dialogBinding.btnCancel.background =
                ContextCompat.getDrawable(this, R.drawable.bottom_btn_left)
            dialogBinding.btnCancel.backgroundTintList =
                ContextCompat.getColorStateList(
                    this,
                    R.color.colorPrimaryDark
                )
        }
        dialogBinding.btnCancel.setOnClickListener(View.OnClickListener {
            deactivateDialog.dismiss()
        })

        dialogBinding.btnYes.setOnClickListener(View.OnClickListener {
            callDeactivate()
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
    }

    private fun saveProfile(requestMap: HashMap<String, String>) {
        if (NetworkStatus.isConnected) {
            Timber.tag(TAG).d("saveProfile: %s", Gson().toJson(requestMap))
            val call: Call<ProfileResponse> = if (PrefUtils.getString(Constants.TAG_USER_TYPE, "")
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
                        when (profileResponse?.statusCode) {
                            ApiConstants.OK -> {
                                PrefUtils.save(
                                    Constants.TAG_CHAT_NOTIFICATION,
                                    profileResponse.chatNotification
                                )
                                PrefUtils.save(
                                    Constants.TAG_BOOKING_NOTIFICATION,
                                    profileResponse.bookingNotification
                                )
                                PrefUtils.save(
                                    Constants.TAG_BOOKING_EMAIL,
                                    profileResponse.bookingEmail
                                )
                                PrefUtils.save(
                                    Constants.TAG_PAYMENT_EMAIL,
                                    profileResponse.paymentEmail
                                )
                                if (PrefUtils.getString(Constants.TAG_USER_TYPE, "")
                                        .equals(Constants.TAG_TASKER)
                                ) {
                                    PrefUtils.save(
                                        Constants.TAG_WORK_MODE,
                                        profileResponse.workMode
                                    )
                                }
                                AppUtils.makeToast(getString(R.string.settings_updated_successfully))
                            }
                            ApiConstants.UNAUTHORIZED -> {
                                AppUtils.makeToast(profileResponse.message)
                                GetSet.logout(this@SettingsActivity)
                            }
                            ApiConstants.INVALID_REQUEST -> {
                                AppUtils.makeToast(profileResponse.message)
                            }
                            else -> {
                                AppUtils.makeToast(getString(R.string.something_went_wrong))
                            }
                        }
                    }
                }

                override fun onFailure(call: Call<ProfileResponse>, t: Throwable) {
                    call.cancel()
                    Timber.tag(TAG).e("saveProfile: %s", t.message)
                }
            })
        } else {
            AppUtils.showNoInternetSnack(this@SettingsActivity, binding.parentLay, false)
        }
    }

    private fun callDeactivate() {
        if (NetworkStatus.isConnected) {
            val call: Call<HashMap<String, String>> =
                if (PrefUtils.getString(Constants.TAG_USER_TYPE, "").equals(Constants.TAG_USER))
                    apiInterface.userDeactivate(GetSet.getUserId()) else {
                    apiInterface.taskerDeactivate(GetSet.getUserId())
                }
            call.enqueue(object : Callback<HashMap<String, String>> {
                override fun onResponse(
                    call: Call<HashMap<String, String>>,
                    response: Response<HashMap<String, String>>
                ) {
                    if (response.isSuccessful) {
                        if (response.body()
                                ?.get(ApiConstants.TAG_STATUS_CODE)?.toInt() == ApiConstants.OK ||
                            response.body()
                                ?.get(ApiConstants.TAG_STATUS_CODE)
                                ?.toInt() == ApiConstants.UNAUTHORIZED
                        ) {
                            GetSet.logout(this@SettingsActivity)
                        } else {
                            AppUtils.makeToast(getString(R.string.something_went_wrong))
                        }
                    }
                }

                override fun onFailure(call: Call<HashMap<String, String>>, t: Throwable) {
                    Timber.tag(TAG).e("callDeactivate: %s", t.message)
                }

            })
        } else {
            onNetworkStateChanged(false)
        }
    }

    private fun showThemeDialog() {
        //Instantiate builder variable
        val builder = AlertDialog.Builder(mContext)
        builder.setTitle(getString(R.string.choose_theme))
        val items = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            arrayOf(
                getString(R.string.light),
                getString(R.string.dark),
                getString(R.string.system_default)
            )
        } else {
            arrayOf(
                getString(R.string.light),
                getString(R.string.dark)
            )
        }
        val themePref = AppUtils.getThemePref(mContext)
        val theme = themePref.getString(AppPref.TAG_THEME_PREF, ThemeHelper.DEFAULT_MODE).toString()
        var checkedItem = 0
        checkedItem = when (theme) {
            ThemeHelper.LIGHT_MODE -> {
                0
            }
            ThemeHelper.DARK_MODE -> {
                1
            }
            else -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    2
                } else {
                    0
                }
            }
        }

        val prefEditor = themePref.edit()
        builder.setSingleChoiceItems(items, checkedItem,
            DialogInterface.OnClickListener
            { dialog, which ->
                when (which) {
                    0 -> {
                        prefEditor.putString(AppPref.TAG_THEME_PREF, ThemeHelper.LIGHT_MODE)
                        prefEditor.commit()
                        dialog.dismiss()
                        applyTheme(ThemeHelper.LIGHT_MODE)
                    }
                    1 -> {
                        prefEditor.putString(AppPref.TAG_THEME_PREF, ThemeHelper.DARK_MODE)
                        prefEditor.commit()
                        dialog.dismiss()
                        applyTheme(ThemeHelper.DARK_MODE)
                    }
                    2 -> {
                        prefEditor.putString(AppPref.TAG_THEME_PREF, ThemeHelper.DEFAULT_MODE)
                        prefEditor.commit()
                        dialog.dismiss()
                        applyTheme(ThemeHelper.DEFAULT_MODE)
                    }
                }
            })
        builder.setCancelable(true)
        val dialog = builder.create()
        dialog.show()
    }

    override fun onNetworkStateChanged(isConnected: Boolean) {
        AppUtils.showNoInternetSnack(this, binding.parentLay, isConnected)
    }

    override fun onBackPressed() {
        if (isTaskRoot) {
            val i = Intent(this, HomeActivity::class.java)
            i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            startActivity(i)
            finish()
        } else super.onBackPressed()
    }

    private fun showLoading() {
        if (!dialogLoading.isAdded)
            dialogLoading.show(supportFragmentManager, TAG)
    }

    private fun hideLoading() {
        if (dialogLoading.isAdded)
            dialogLoading.dismissAllowingStateLoss()
    }
}