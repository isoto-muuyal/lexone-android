package com.app.tudoayuda.ui.webview

import android.annotation.SuppressLint
import android.app.Dialog
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.util.DisplayMetrics
import android.util.Log
import android.view.View
import android.view.Window
import android.view.WindowManager
import android.webkit.*
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewFeature
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.app.tudoayuda.R
import com.app.tudoayuda.api.ApiConstants
import com.app.tudoayuda.api.ApiInterface
import com.app.tudoayuda.app.BaseActivity
import com.app.tudoayuda.databinding.ActivityWebViewBinding
import com.app.tudoayuda.databinding.BottomAlertDialogBinding
import com.app.tudoayuda.helper.LocaleManager
import com.app.tudoayuda.helper.ThemeHelper
import com.app.tudoayuda.helper.connectivity.NetworkStatus
import com.app.tudoayuda.model.AppDefaultResponse
import com.app.tudoayuda.model.ProfileResponse
import com.app.tudoayuda.ui.home.profile.SettingsActivity
import com.app.tudoayuda.utils.*
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import timber.log.Timber
import java.util.*


class WebViewActivity : BaseActivity() {
    companion object {
        private val TAG = WebViewActivity::class.simpleName
    }

    private lateinit var binding: ActivityWebViewBinding
    lateinit var mContext: Context
    lateinit var apiInterface: ApiInterface
    var from: String? = null
    var stripeUrl: String? = null
    var webViewContent: String? = null
    private lateinit var exitDialog: BottomSheetDialog

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val inflate: ActivityWebViewBinding = ActivityWebViewBinding.inflate(layoutInflater)
        binding = inflate;
        setContentView(inflate.root)
        mContext = this
        apiInterface = com.app.tudoayuda.api.ApiClient.createService(ApiInterface::class.java)
        getFromIntent()
        initView()
        Log.e("checkterms","-"+GetSet.getUserId()+" auth "+PrefUtils.getString(ApiConstants.TAG_AUTHORIZATION, "").toString());
    }

    private fun getFromIntent() {
        if (intent.hasExtra(Constants.TAG_FROM))
            from = intent.getStringExtra(Constants.TAG_FROM)
        if (intent.hasExtra(Constants.TAG_STRIPE_URL))
            stripeUrl = intent.getStringExtra(Constants.TAG_STRIPE_URL)

    }

    private fun initView() {
        if (LocaleManager.isRTL()) {
            binding.toolBar.btnBack.rotation = 180F
        } else {
            binding.toolBar.btnBack.rotation = 0F
        }
        initDeactivateDialog()
        binding.toolBar.btnBack.setOnClickListener(View.OnClickListener {
            onBackPressed()
        })
        initWebView()

        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().flush()

        if (from != null && from.equals(Constants.TAG_USER_TERMS) && com.app.tudoayuda.api.AdminData.userTerms != null) {
            binding.toolBar.txtTitle.visibility = View.VISIBLE
            if(com.app.tudoayuda.api.AdminData.userTerms?.name.equals("Terms And Conditions"))
            binding.toolBar.txtTitle.text = getString(R.string.termscondition)
            else binding.toolBar.txtTitle.text = com.app.tudoayuda.api.AdminData.userTerms?.name
            getAppDefaults()
            //webViewContent = AdminData.userTerms?.description
            //loadHtmlContent()
        } else if (from != null && from.equals(Constants.TAG_TASKER_TERMS) && com.app.tudoayuda.api.AdminData.userTerms != null) {
            try {
                binding.toolBar.txtTitle.visibility = View.VISIBLE
                if(com.app.tudoayuda.api.AdminData.taskerTerms?.name.equals("Terms And Conditions"))
                    binding.toolBar.txtTitle.text = getString(R.string.termscondition)
                else binding.toolBar.txtTitle.text = com.app.tudoayuda.api.AdminData.taskerTerms?.name
                //webViewContent = AdminData.taskerTerms?.description
                //loadHtmlContent()
                getAppDefaults()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        } else if (from.equals(Constants.TAG_PAYMENT)) {
            Log.d(TAG, "initView: "+stripeUrl)
            loadUrl(stripeUrl)
        } else if (from != null) {
            // from == Constants.TAG_HELP
            // from == Constants.TAG_SUBCATEGORY
            binding.toolBar.txtTitle.visibility = View.VISIBLE
            if(intent.getStringExtra(Constants.TAG_TITLE).equals("Privacy Policy"))
                binding.toolBar.txtTitle.text = mContext.getString(R.string.privacypolicy)
            else if(intent.getStringExtra(Constants.TAG_TITLE).equals("Terms And Conditions"))
                binding.toolBar.txtTitle.text = mContext.getString(R.string.termscondition)
            else binding.toolBar.txtTitle.text = intent.getStringExtra(Constants.TAG_TITLE)
            webViewContent = intent.getStringExtra(Constants.TAG_DESCRIPTION)
            loadHtmlContent()
        }

    }

    @SuppressLint("SetJavaScriptEnabled", "RequiresFeature")
    private fun initWebView() {
//After Login
        //After Login

        val webSetting: WebSettings = binding.webView.settings
        webSetting.builtInZoomControls = true
        webSetting.javaScriptEnabled = true
        webSetting.useWideViewPort = true
        webSetting.loadWithOverviewMode = true
        webSetting.domStorageEnabled = true
        webSetting.allowUniversalAccessFromFileURLs = true

        binding.webView.webViewClient = WebViewClient()
        webSetting.defaultTextEncodingName = "utf-8"

        val themePref = AppUtils.getThemePref(mContext)
        val theme = themePref.getString(AppPref.TAG_THEME_PREF, ThemeHelper.DEFAULT_MODE).toString()
        if (theme == ThemeHelper.LIGHT_MODE) {
            if (WebViewFeature.isFeatureSupported(WebViewFeature.FORCE_DARK)) {
                WebSettingsCompat.setForceDark(
                    binding.webView.settings,
                    WebSettingsCompat.FORCE_DARK_OFF
                )
            }
        } else if (theme == ThemeHelper.DARK_MODE) {
            if (WebViewFeature.isFeatureSupported(WebViewFeature.FORCE_DARK)) {
                WebSettingsCompat.setForceDark(
                    binding.webView.settings,
                    WebSettingsCompat.FORCE_DARK_ON
                )
            }
        } else {
            if (WebViewFeature.isFeatureSupported(WebViewFeature.FORCE_DARK)) {
                if (AppCompatDelegate.getDefaultNightMode() == AppCompatDelegate.MODE_NIGHT_YES) {
                    WebSettingsCompat.setForceDark(
                        binding.webView.settings,
                        WebSettingsCompat.FORCE_DARK_ON
                    )

                } else {
                    WebSettingsCompat.setForceDark(
                        binding.webView.settings,
                        WebSettingsCompat.FORCE_DARK_OFF
                    )
                }
            }
        }
        //webSetting.javaScriptEnabled = true


        binding.webView.clearCache(true)
    }

    @SuppressLint("SetTextI18n")
    private fun initDeactivateDialog() {
        val dialogBinding = BottomAlertDialogBinding.inflate(layoutInflater)
        exitDialog = BottomSheetDialog(this, R.style.BottomSheetDialog)
        exitDialog.setContentView(dialogBinding.root)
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

        dialogBinding.txtTitle.text = getString(R.string.alert)
        dialogBinding.txtMessage.text = getString(R.string.payment_details_not_done_yet)
        dialogBinding.btnCancel.text = getString(R.string.no)
        dialogBinding.btnCancel.setOnClickListener(View.OnClickListener {
            exitDialog.dismiss()
        })

        dialogBinding.btnYes.setOnClickListener(View.OnClickListener {
            exitDialog.dismiss()
            WebStorage.getInstance().deleteAllData();

            // Clear all the cookies
            CookieManager.getInstance().removeAllCookies(null);
            CookieManager.getInstance().flush();

            binding.webView.clearCache(true);
            binding.webView.clearFormData();
            binding.webView.clearHistory();
            binding.webView.clearSslPreferences();
            finish()
        })

        exitDialog.setOnShowListener { dialogInterface ->
            val dialog = dialogInterface as BottomSheetDialog
            val bottomSheet = dialog.findViewById<View>(R.id.design_bottom_sheet)
            if (bottomSheet != null) {
                BottomSheetBehavior.from(bottomSheet).state =
                    BottomSheetBehavior.STATE_EXPANDED
                BottomSheetBehavior.from(bottomSheet).skipCollapsed = true
                BottomSheetBehavior.from(bottomSheet).isHideable = true
            }
        }

        exitDialog.setOnDismissListener { dialogInterface ->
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


    private fun getAppDefaults() {
        val call: Call<AppDefaultResponse> = apiInterface.getAppDefaults()
        call.enqueue(object : Callback<AppDefaultResponse> {
            override fun onResponse(
                call: Call<AppDefaultResponse>,
                response: Response<AppDefaultResponse>
            ) {
                if (response.isSuccessful) {
                    if (response.body()?.statusCode == ApiConstants.OK) {
                        com.app.tudoayuda.api.AdminData.userTerms = response.body()?.userTerms
                        com.app.tudoayuda.api.AdminData.taskerTerms = response.body()?.taskerTerms



                        if (from != null && from.equals(Constants.TAG_USER_TERMS) && com.app.tudoayuda.api.AdminData.userTerms != null) {
                            binding.toolBar.txtTitle.visibility = View.VISIBLE
                            if(com.app.tudoayuda.api.AdminData.userTerms?.name.equals("Terms And Conditions"))
                                binding.toolBar.txtTitle.text = getString(R.string.termscondition)
                            else binding.toolBar.txtTitle.text = com.app.tudoayuda.api.AdminData.userTerms?.name
                            webViewContent = com.app.tudoayuda.api.AdminData.userTerms?.description
                            loadHtmlContent()
                        } else if (from != null && from.equals(Constants.TAG_TASKER_TERMS) && com.app.tudoayuda.api.AdminData.userTerms != null) {
                            try {
                                binding.toolBar.txtTitle.visibility = View.VISIBLE
                                if(com.app.tudoayuda.api.AdminData.taskerTerms?.name.equals("Terms And Conditions"))
                                    binding.toolBar.txtTitle.text = getString(R.string.termscondition)
                                else binding.toolBar.txtTitle.text = com.app.tudoayuda.api.AdminData.taskerTerms?.name
                                webViewContent = com.app.tudoayuda.api.AdminData.taskerTerms?.description
                                loadHtmlContent()
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                        }
                    } else {

                    }
                }
            }

            override fun onFailure(call: Call<AppDefaultResponse>, t: Throwable) {
                call.cancel()
                t.printStackTrace()

            }

        })
    }

    private fun loadHtmlContent() {
        val res = resources
        val fontSize = res.getDimension(R.dimen.text_normal)
        binding.webView.settings.setDefaultFontSize(fontSize.toInt())
        if (LocaleManager.isRTL()) {
            binding.webView.loadDataWithBaseURL(
                null,
                "<html dir=\"rtl\" lang=\"\"><body>$webViewContent</body></html>",
                "text/html; charset=utf-8",
                "utf-8",
                null
            )
        } else {
            binding.webView.loadDataWithBaseURL(
                null,
                webViewContent.toString(),
                "text/html; charset=utf-8",
                "utf-8",
                null
            )
        }

    }

    private fun loadUrl(url: String?) {
        if (LocaleManager.isRTL()) {
            binding.webView.loadUrl(
                url.toString()
            )
        } else {
            binding.webView.loadUrl(
                url.toString()
            )
        }
        //binding.webView.clearHistory()
    }

    inner class WebViewClient : android.webkit.WebViewClient() {
        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
            super.onPageStarted(view, url, favicon)
            Timber.tag(TAG).d("onPageStarted: %s", url)
            binding.progressBar.visibility = View.VISIBLE
        }


        override fun shouldOverrideUrlLoading(view: WebView, url: String): Boolean {
            //Toast.makeText(applicationContext,url,Toast.LENGTH_LONG).show()
            Timber.tag(TAG).d("shouldOverrideUrlLoading: %s", url)
            view.loadUrl(url)
            proceedUrl(view, url)
            return true
        }

        override fun onPageFinished(view: WebView, url: String) {
            super.onPageFinished(view, url)
            var code:String = ""
            /*if (from.equals(Constants.TAG_PAYMENT)) {
                val sanitizer: UrlQuerySanitizer = UrlQuerySanitizer()
                sanitizer.allowUnregisteredParamaters = true
                sanitizer.parseUrl(url)
                if (sanitizer.hasParameter("stripe_status")) {
                    val status: String = sanitizer.getValue("stripe_status")
                    if (status == "success") {
                        Timer().schedule(object : TimerTask() {
                            override fun run() {
                                runOnUiThread(Runnable {
                                    getStripeStatus()
                                })
                            }
                        }, 0)
                    }
                }
            }*/
            Timber.tag(TAG).d("onPageFinished0: %s", url)
            Timber.tag(TAG).d("onPageFinished1: %s", from)

            if(from.equals(Constants.TAG_PAYMENT)){
                Log.e(TAG, "onPageFinished: "+url)
                if(url.contains("tasker-login")) {
//                    code = url.split("code=")[1];
                    Log.e(TAG,"TAG_PAYMENT3: "+code);
                    if(GetSet.getPaymentVerified())
                        mapConnectAccount()
//                        mapConnectAccount(code)
                    else accountConnection(code)
                }
                else if(url.startsWith("https://connect.stripe.com/")){

                }
                else
                    mapConnectAccount()
            } else {
                if (webViewContent.isNullOrEmpty()) {
                    binding.nullLay.parentLay.visibility = View.VISIBLE
                    binding.nullLay.txtNull.text = getString(R.string.no_data_found)
                } else {
                    binding.nullLay.parentLay.visibility = View.GONE
                }
            }
            binding.progressBar.visibility = View.GONE
        }
    }
    private fun mapConnectAccount() {
        if (NetworkStatus.isConnected) {
            binding.progressBar.visibility = View.VISIBLE
            Log.e("accountParam","mapAccount -"+/*token*/" takserid "+GetSet.getUserId())
            val call: Call<HashMap<String, String>> =
                apiInterface.mapConnectAccount1(GetSet.getUserId())
            call.enqueue(object : Callback<HashMap<String, String>> {
                override fun onResponse(
                    call: Call<HashMap<String, String>>,
                    response: Response<HashMap<String, String>>
                ) {
                    binding.progressBar.visibility = View.GONE
                    Log.e("response","accont "+response.errorBody()+" "+response.isSuccessful)
                    if (response.isSuccessful) {
                        val responseMap = response.body()
                        Log.e("response"," "+responseMap?.get(ApiConstants.TAG_STATUS_CODE)+" msg "+response.body()?.get(ApiConstants.TAG_MESSAGE))
                        when {
                            responseMap?.get(ApiConstants.TAG_STATUS_CODE)
                                ?.toInt() == ApiConstants.OK -> {
                                getStripeStatus()
                            }
                            responseMap?.get(ApiConstants.TAG_STATUS_CODE)
                                ?.toInt() == ApiConstants.INVALID_REQUEST -> {
                                showAlertDialog(
                                    response.body()?.get(ApiConstants.TAG_MESSAGE).toString()+" mapconnectAccount400"
                                )
                            }
                            else -> {
                                AppUtils.makeToast(
                                    responseMap?.get(Constants.TAG_MESSAGE).toString()+" mapconnectAccountElserror"
                                )
                            }
                        }
                    }else Toast.makeText(applicationContext,"responsefalse",Toast.LENGTH_LONG)
//                    hideLoading()
                }

                override fun onFailure(call: Call<HashMap<String, String>>, t: Throwable) {
                    call.cancel()
                    Toast.makeText(applicationContext,"onFailure",Toast.LENGTH_LONG)
                    Timber.tag(SettingsActivity.TAG).e("getStripeStatus: %s", t.message)
                    binding.progressBar.visibility = View.GONE
                    finish()
                }
            })
        }
    }
    fun proceedUrl(view: WebView, url: String) {
        when {
            url.startsWith("mailto:") -> {
                startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse(url)))
            }
            url.startsWith("tel:") -> {
                startActivity(Intent(Intent.ACTION_DIAL, Uri.parse(url)))
            }
            else -> {
                view.loadUrl(url)
            }
        }
    }

    private fun getUserProfile() {
        val requestMap: HashMap<String, String> = HashMap()
        requestMap[Constants.TAG_USER_ID] = GetSet.getUserId()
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
                        if (PrefUtils.getString(Constants.TAG_USER_TYPE, "")
                                .equals(Constants.TAG_TASKER)
                        ) {
                            PrefUtils.save(
                                Constants.TAG_PROFILE_VERIFIED,
                                profileResponse.profileVerified
                            )
                            GetSet.setProfileVerified(
                                PrefUtils.getBoolean(Constants.TAG_PROFILE_VERIFIED, false)
                            )
                            PrefUtils.save(
                                Constants.TAG_PAYMENT_VERIFIED,
                                profileResponse.paymentVerified
                            )
                            GetSet.setPaymentVerified(
                                PrefUtils.getBoolean(Constants.TAG_PAYMENT_VERIFIED, false)
                            )
                            PrefUtils.save(
                                Constants.TAG_WORK_MODE,
                                profileResponse.workMode
                            )
                            GetSet.setWorkMode(
                                PrefUtils.getBoolean(Constants.TAG_WORK_MODE, false)
                            )
                        }
                    } else if (profileResponse?.statusCode == ApiConstants.UNAUTHORIZED) {
                        AppUtils.makeToast(profileResponse.message)
                        GetSet.logout(this@WebViewActivity)
                    }
                }
            }

            override fun onFailure(call: Call<ProfileResponse>, t: Throwable) {
                call.cancel()
                t.printStackTrace()
            }

        })
    }

    override fun onBackPressed() {
        if (from.equals(Constants.TAG_PAYMENT)) {
            if (!exitDialog.isShowing) exitDialog.show()
        } else {
            super.onBackPressed()
        }
    }

    override fun onNetworkStateChanged(isConnected: Boolean) {
        AppUtils.showNoInternetSnack(
            this@WebViewActivity,
            binding.parentLay,
            isConnected
        )
    }

    private fun accountConnection(token:String) {
        if (NetworkStatus.isConnected) {
            binding.progressBar.visibility = View.VISIBLE
            Log.e("accountParam","-"+token+" takserid "+GetSet.getUserId())
            val call: Call<HashMap<String, String>> =
                apiInterface.accountConnection(GetSet.getUserId(),token)
            call.enqueue(object : Callback<HashMap<String, String>> {
                override fun onResponse(
                    call: Call<HashMap<String, String>>,
                    response: Response<HashMap<String, String>>
                ) {
                    binding.progressBar.visibility = View.GONE
                    Log.e("response","accont "+response.errorBody()+" "+response.isSuccessful)
                    if (response.isSuccessful) {
                        val responseMap = response.body()
                        Log.e("response"," "+responseMap?.get(ApiConstants.TAG_STATUS_CODE)+" msg "+response.body()?.get(ApiConstants.TAG_MESSAGE))
                        when {
                            responseMap?.get(ApiConstants.TAG_STATUS_CODE)
                                ?.toInt() == ApiConstants.OK -> {
                                getStripeStatus()
                            }
                            responseMap?.get(ApiConstants.TAG_STATUS_CODE)
                                ?.toInt() == ApiConstants.INVALID_REQUEST -> {
                                showAlertDialog(
                                    response.body()?.get(ApiConstants.TAG_MESSAGE).toString()+" accountconnection400"
                                )
                            }
                            else -> {
                                AppUtils.makeToast(
                                    responseMap?.get(Constants.TAG_MESSAGE).toString()+" accountConnectionElseerror"
                                )
                            }
                        }
                    }else Toast.makeText(applicationContext,"responsefalse",Toast.LENGTH_LONG)
//                    hideLoading()
                }

                override fun onFailure(call: Call<HashMap<String, String>>, t: Throwable) {
                    call.cancel()
                    Toast.makeText(applicationContext,"onFailure",Toast.LENGTH_LONG)
                    Timber.tag(SettingsActivity.TAG).e("getStripeStatus: %s", t.message)
                    binding.progressBar.visibility = View.GONE
                    finish()
                }
            })
        }
    }

    private fun mapConnectAccount(token:String) {
        if (NetworkStatus.isConnected) {
            binding.progressBar.visibility = View.VISIBLE
            Log.e("accountParam","mapAccount -"+token+" takserid "+GetSet.getUserId())
            val call: Call<HashMap<String, String>> =
                apiInterface.mapConnectAccount(GetSet.getUserId(),token)
            call.enqueue(object : Callback<HashMap<String, String>> {
                override fun onResponse(
                    call: Call<HashMap<String, String>>,
                    response: Response<HashMap<String, String>>
                ) {
                    binding.progressBar.visibility = View.GONE
                    Log.e("response","accont "+response.errorBody()+" "+response.isSuccessful)
                    if (response.isSuccessful) {
                        val responseMap = response.body()
                        Log.e("response"," "+responseMap?.get(ApiConstants.TAG_STATUS_CODE)+" msg "+response.body()?.get(ApiConstants.TAG_MESSAGE))
                        when {
                            responseMap?.get(ApiConstants.TAG_STATUS_CODE)
                                ?.toInt() == ApiConstants.OK -> {
                                getStripeStatus()
                            }
                            responseMap?.get(ApiConstants.TAG_STATUS_CODE)
                                ?.toInt() == ApiConstants.INVALID_REQUEST -> {
                                showAlertDialog(
                                    response.body()?.get(ApiConstants.TAG_MESSAGE).toString()+" mapconnectAccount400"
                                )
                            }
                            else -> {
                                AppUtils.makeToast(
                                    responseMap?.get(Constants.TAG_MESSAGE).toString()+" mapconnectAccountElserror"
                                )
                            }
                        }
                    }else Toast.makeText(applicationContext,"responsefalse",Toast.LENGTH_LONG)
//                    hideLoading()
                }

                override fun onFailure(call: Call<HashMap<String, String>>, t: Throwable) {
                    call.cancel()
                    Toast.makeText(applicationContext,"onFailure",Toast.LENGTH_LONG)
                    Timber.tag(SettingsActivity.TAG).e("getStripeStatus: %s", t.message)
                    binding.progressBar.visibility = View.GONE
                    finish()
                }
            })
        }
    }


    private fun getStripeStatus() {
        if (NetworkStatus.isConnected) {
            binding.progressBar.visibility = View.VISIBLE
            val call: Call<HashMap<String, String>> =
                apiInterface.getStripeStatus(GetSet.getUserId())
            call.enqueue(object : Callback<HashMap<String, String>> {
                override fun onResponse(
                    call: Call<HashMap<String, String>>,
                    response: Response<HashMap<String, String>>
                ) {
                    binding.progressBar.visibility = View.GONE
                    if (response.isSuccessful) {
                        val responseMap = response.body()
                        when {
                            responseMap?.get(ApiConstants.TAG_STATUS_CODE)
                                ?.toInt() == ApiConstants.OK -> {
                                PrefUtils.save(
                                    Constants.TAG_PROFILE_VERIFIED,
                                    true
                                )
                                GetSet.setProfileVerified(
                                    PrefUtils.getBoolean(Constants.TAG_PROFILE_VERIFIED, false)
                                )
                                showAlertDialog(
                                    response.body()?.get(ApiConstants.TAG_MESSAGE).toString()
                                )
                            }
                            responseMap?.get(ApiConstants.TAG_STATUS_CODE)
                                ?.toInt() == ApiConstants.INVALID_REQUEST -> {
                                showAlertDialog(
                                    response.body()?.get(ApiConstants.TAG_MESSAGE).toString()+" stipestatus 400"
                                )
                            }
                            else -> {
                                AppUtils.makeToast(
                                    responseMap?.get(Constants.TAG_MESSAGE).toString()+" stripeStatus elseerror"
                                )
                            }
                        }
                    }
//                    hideLoading()
                }

                override fun onFailure(call: Call<HashMap<String, String>>, t: Throwable) {
                    call.cancel()
                    Timber.tag(SettingsActivity.TAG).e("getStripeStatus: %s", t.message)
                    binding.progressBar.visibility = View.GONE
                    finish()
                }
            })
        }
    }

    private fun showAlertDialog(message: String) {
        val dialog =
            Dialog(this, com.stripe.android.R.style.Theme_MaterialComponents_Light_Dialog_Alert_Bridge)
        dialog.setCancelable(false)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(R.layout.dialog_permission_alert)
        val displayMetrics = DisplayMetrics()
        windowManager.defaultDisplay.getMetrics(displayMetrics)
        dialog.window?.setLayout(
            displayMetrics.widthPixels * 90 / 100,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )

        dialog.window?.setBackgroundDrawable(
            ContextCompat.getDrawable(
                mContext, R.drawable.rounded_square_white_bg
            )
        )
        dialog.window?.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
        dialog.window?.addFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS)
        val txtTitle = dialog.findViewById(R.id.txtTitle) as TextView
        val txtMessage = dialog.findViewById(R.id.txtMessage) as TextView
        val btnOk = dialog.findViewById(R.id.btnOk) as Button
        val btnCancel = dialog.findViewById(R.id.btnCancel) as Button
        txtTitle.visibility = View.GONE
        btnCancel.visibility = View.GONE
        txtMessage.text = message
        btnOk.setOnClickListener {
            dialog.dismiss()
            finish()
        }
        btnCancel.setOnClickListener {
            dialog.dismiss()
        }


        if ((this as AppCompatActivity).isFinishing) {

            return
        }

        runOnUiThread(Runnable {

                try {
                    dialog.show()
                }catch (e:WindowManager.BadTokenException ) {
                //use a log message
         }
       })
    }
}