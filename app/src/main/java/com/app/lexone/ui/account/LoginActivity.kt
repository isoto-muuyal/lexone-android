package com.app.lexone.ui.account

import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Bundle
import android.text.InputFilter
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.TextUtils
import android.text.method.LinkMovementMethod
import android.text.style.ClickableSpan
import android.text.style.ForegroundColorSpan
import android.util.DisplayMetrics
import android.view.*
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.ActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.auth.api.signin.GoogleSignInStatusCodes
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.tasks.Task
import com.google.android.material.textfield.TextInputEditText
import com.google.gson.Gson
import com.app.lexone.R
import com.app.lexone.api.ApiClient
import com.app.lexone.api.ApiConstants
import com.app.lexone.api.ApiInterface
import com.app.lexone.api.WebApiInterface
import com.app.lexone.app.BaseActivity
import com.app.lexone.databinding.ActivityLoginBinding
import com.app.lexone.helper.LocaleManager
import com.app.lexone.helper.connectivity.NetworkStatus
import com.app.lexone.model.ProfileResponse
import com.app.lexone.ui.DialogLoadingProgress
import com.app.lexone.ui.home.HomeActivity
import com.app.lexone.ui.account.OfficeStaffActivity
import com.app.lexone.utils.*
import com.firebase.ui.auth.AuthUI
import com.firebase.ui.auth.IdpResponse
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.*
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import timber.log.Timber
import java.io.File
import java.io.IOException
import java.net.URL


class LoginActivity : BaseActivity() {

    companion object {
        val TAG = LoginActivity::class.simpleName
        private const val RC_SIGN_IN = 100
        public const val MOBILE_SIGN_IN = 120
    }

    private lateinit var binding: ActivityLoginBinding
    lateinit var mContext: Context
    private var previousSate = true

    private lateinit var mGoogleSignInClient: GoogleSignInClient
    private var socialIdToken: String? = null
    private var socialName: String? = null
    private var socialEmail: String? = null
    private var socialImage: String? = null
    private var loginPhoneStr: String? = null
    private var from: String? = null
    var loginType: String = Constants.TAG_EMAIL
    private lateinit var loginId: String
    lateinit var apiInterface: ApiInterface
    lateinit var uploadInterface: ApiInterface
    private lateinit var dialogLoading: DialogLoadingProgress
    private val googleResult =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result: ActivityResult ->
            if (result.resultCode == Activity.RESULT_OK) {
                val data = result.data
                // Handle the Intent
                //do stuff here
                val task: Task<GoogleSignInAccount> =
                    GoogleSignIn.getSignedInAccountFromIntent(data)
                handleSignInResult(task)
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val inflate: ActivityLoginBinding = ActivityLoginBinding.inflate(layoutInflater)
        binding = inflate;
        setContentView(inflate.root)
        mContext = this
        apiInterface = com.app.lexone.api.ApiClient.createService(ApiInterface::class.java)
        if (intent.hasExtra(Constants.TAG_FROM)) {
            from = intent.getStringExtra(Constants.TAG_FROM)
        }

        initView()
        initGoogleClient()
    }

    /**
     * Bottom buttons, each shown only when the admin configured its link (Admin → Configuración):
     * "Solicitar certificación" (#48) and "Solicitar Constancia de Situación Profesional" (#55).
     */
    private fun setupCertificationButton() {
        com.app.lexone.utils.AppLinks.loadLoginLinks { links ->
            if (isFinishing || isDestroyed) return@loadLoginLinks
            listOf(binding.btnCertification to links.certification, binding.btnConstancia to links.constancia)
                .forEach { (button, url) ->
                    button.visibility = if (url != null) View.VISIBLE else View.GONE
                    button.setOnClickListener { url?.let { com.app.lexone.utils.AppLinks.open(this, it) } }
                }
        }
    }

    private fun initView() {
        setupCertificationButton()
        if (from != null && from.equals(Constants.TAG_USER)) {
            binding.socialLay.visibility = View.VISIBLE
            binding.txtOr.visibility = View.VISIBLE
        } else {
            binding.socialLay.visibility = View.GONE
            binding.txtOr.visibility = View.GONE
        }
        if (LocaleManager.isRTL()) {
            binding.btnUserType.rotation = 180F
        } else {
            binding.btnUserType.rotation = 0F
        }
        binding.edtEmail.filters =
            arrayOf<InputFilter>(
                AppUtils.EMAIL_FILTER
            )
        initLoadingDialog()

        if (from == Constants.TAG_DESPACHO) {
            binding.edtPassword.hint = getString(R.string.password)
            binding.txtForgotPassword.visibility = View.GONE
        }

        binding.txtUserType.text = when (from) {
            Constants.TAG_USER -> getString(R.string.tasker_login)
            Constants.TAG_TASKER -> getString(R.string.user_login)
            Constants.TAG_DESPACHO -> getString(R.string.user_login)
            else -> getString(R.string.tasker_login)
        }

        binding.txtHeader.text = when (from) {
            Constants.TAG_USER -> getString(R.string.login_with_user)
            Constants.TAG_TASKER -> getString(R.string.login_with_tasker)
            Constants.TAG_DESPACHO -> getString(R.string.login_with_legal_office)
            else -> getString(R.string.login_with_user)
        }

        binding.txtUserType.setOnClickListener(View.OnClickListener {
            val nextFrom = if (from.equals(Constants.TAG_USER)) {
                Constants.TAG_TASKER
            } else {
                Constants.TAG_USER
            }
            val intent: Intent = Intent(mContext, LoginActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            intent.putExtra(Constants.TAG_FROM, nextFrom)
            startActivity(intent)
        })

        binding.btnUserType.setOnClickListener(View.OnClickListener {
            binding.txtUserType.performClick()
        })

        setSignupLink()

    }

    private fun initLoadingDialog() {
        dialogLoading = DialogLoadingProgress()
    }

    private fun setSignupLink() {
        val str = SpannableStringBuilder(getString(R.string.signup))
        val startIndex: Int = 0
        val endIndex: Int = str.length - 1
        val clickableSpan: ClickableSpan = object : ClickableSpan() {
            override fun onClick(view: View) {
                if (from != null && from.equals(Constants.TAG_USER)) {
                    val intent: Intent = Intent(mContext, SignupActivity::class.java)
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                    intent.putExtra(Constants.TAG_FROM, Constants.TAG_USER)
                    startActivity(intent)
                } else {
                    val intent: Intent = Intent(mContext, TaskerSignupActivity::class.java)
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                    intent.putExtra(Constants.TAG_FROM, Constants.TAG_TASKER)
                    startActivity(intent)
                }
            }
        }
        str.setSpan(
            ForegroundColorSpan(ContextCompat.getColor(mContext, R.color.colorPrimary)),
            startIndex, endIndex, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
        )
        str.setSpan(clickableSpan, startIndex, endIndex, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        binding.txtSignup.movementMethod = LinkMovementMethod.getInstance()
        binding.txtSignup.text = str
        binding.txtSignup.highlightColor = Color.TRANSPARENT
    }

    private fun initGoogleClient() {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(getString(R.string.default_web_client_id))
            .requestEmail()
            .build()
        mGoogleSignInClient = GoogleSignIn.getClient(this, gso)
    }

    override fun onNetworkStateChanged(isConnected: Boolean) {
        AppUtils.showNoInternetSnack(
            this@LoginActivity,
            binding.parentLay,
            isConnected
        )
    }

    fun onLoginClicked(btnLogin: View) {
        when {
            TextUtils.isEmpty(binding.edtEmail.text) -> {
                binding.edtEmail.error = getString(R.string.enter_email)
            }
            !AppUtils.isValidEmail(binding.edtEmail.text.toString()) -> {
                binding.edtEmail.error = getString(R.string.enter_valid_email)
            }
            TextUtils.isEmpty(binding.edtPassword.text) -> {
                binding.edtPassword.error = getString(R.string.enter_password)
            }

            else -> {
                callLogin(false)
            }
        }
    }

    private fun callLogin(isSocialLogin: Boolean) {
        if (NetworkStatus.isConnected) {
            showLoading()
            val requestMap = HashMap<String, String>()
            if (!isSocialLogin) {
                loginId = binding.edtEmail.text.toString()
                requestMap[Constants.TAG_EMAIL] = binding.edtEmail.text.toString()
                requestMap[Constants.TAG_PASSWORD] = binding.edtPassword.text.toString()
            } else {
                requestMap[Constants.TAG_EMAIL] =
                    if (socialEmail != null) socialEmail.toString() else ""
            }
            requestMap[Constants.TAG_LOGIN_TYPE] = loginType
            requestMap[Constants.TAG_LOGIN_ID] = loginId
            if (isSocialLogin && !socialIdToken.isNullOrEmpty()) {
                requestMap[Constants.TAG_ID_TOKEN] = socialIdToken!!
            }
            requestMap[Constants.TAG_DEVICE_TOKEN] =
                AppPref.getString(Constants.TAG_DEVICE_TOKEN, "").toString()
            requestMap[Constants.TAG_DEVICE_MODE] = Constants.ANDROID
            requestMap[Constants.TAG_DEVICE_PLATFORM] = Constants.TAG_ANDROID
            Timber.tag(TAG).d(
                "callLogin: %s",
                Gson().toJson(requestMap) + " " + PrefUtils.getString(
                    ApiConstants.TAG_AUTHORIZATION,
                    ""
                )
            )

            var call: Call<ProfileResponse> = when (from) {
                Constants.TAG_USER -> apiInterface.userSignIn(requestMap)
                Constants.TAG_TASKER -> apiInterface.taskerSignIn(requestMap)
                Constants.TAG_DESPACHO -> {
                    requestMap[Constants.TAG_EMAIL] = binding.edtEmail.text.toString()
                    requestMap[Constants.TAG_PASSWORD] = binding.edtPassword.text.toString()
                    ApiClient.createWebService(WebApiInterface::class.java).despachoSignIn(requestMap)
                }
                else -> apiInterface.userSignIn(requestMap)
            }
            call.enqueue(object : Callback<ProfileResponse> {
                override fun onResponse(
                    call: Call<ProfileResponse>,
                    response: Response<ProfileResponse>
                ) {
                    if (response.isSuccessful) {
                        val profileResponse: ProfileResponse? = response.body()
                        if (profileResponse?.statusCode == ApiConstants.OK) {
                            if (profileResponse.type == Constants.TAG_USER) {
                                PrefUtils.save(Constants.TAG_USER_TYPE, Constants.TAG_USER)
                            } else {
                                PrefUtils.save(Constants.TAG_USER_TYPE, Constants.TAG_TASKER)
                            }
                            PrefUtils.save(Constants.TAG_USER_ID, profileResponse.userId)
                            PrefUtils.save(Constants.TAG_NAME, profileResponse.name)
                            PrefUtils.save(Constants.TAG_EMAIL, profileResponse.email)
                            PrefUtils.save(
                                Constants.TAG_MOBILE,
                                if (profileResponse.mobile != null) profileResponse.mobile.toString() else ""
                            )
                            PrefUtils.save(
                                ApiConstants.TAG_AUTHORIZATION,
                                profileResponse.accessToken
                            )
                            PrefUtils.save(Constants.TAG_RATING, profileResponse.rating)
                            PrefUtils.save(
                                Constants.TAG_USER_IMAGE,
                                if (profileResponse.userImage != null) profileResponse.userImage.toString() else ""
                            )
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
                            PrefUtils.save(
                                Constants.TAG_LOCATION,
                                if (profileResponse.location != null) profileResponse.location else ""
                            )
                            PrefUtils.save(Constants.TAG_IS_LOGGED_IN, true)
                            PrefUtils.save(Constants.TAG_MUST_CHANGE_PASSWORD, profileResponse.mustChangePassword)

                            if (PrefUtils.getString(Constants.TAG_USER_TYPE, "")
                                    .equals(Constants.TAG_TASKER)
                            ) {
                                PrefUtils.save(Constants.TAG_WORK_MODE, profileResponse.workMode)
                                GetSet.setWorkMode(
                                    PrefUtils.getBoolean(
                                        Constants.TAG_WORK_MODE,
                                        false
                                    )
                                )
                                PrefUtils.save(
                                    Constants.TAG_ABOUT,
                                    if (profileResponse.about != null) profileResponse.about.toString() else ""
                                )
                                GetSet.setAbout(
                                    PrefUtils.getString(Constants.TAG_ABOUT, "").toString()
                                )
                                PrefUtils.save(
                                    Constants.TAG_PROFILE_VERIFIED,
                                    profileResponse.profileVerified
                                )
                                GetSet.setProfileVerified(
                                    PrefUtils.getBoolean(
                                        Constants.TAG_PROFILE_VERIFIED,
                                        false
                                    )
                                )
                                /*PrefUtils.save(
                                    Constants.TAG_PAYMENT_VERIFIED,
                                    profileResponse.paymentVerified
                                )*/
                                PrefUtils.save(
                                    Constants.TAG_PLAN,
                                    profileResponse.plan ?: ""
                                )
                                /*GetSet.setPaymentVerified(
                                    PrefUtils.getBoolean(
                                        Constants.TAG_PAYMENT_VERIFIED,
                                        false
                                    )
                                )*/
                                GetSet.setPlan(profileResponse.plan ?: "")
                            }

                            GetSet.setUserId(
                                PrefUtils.getString(Constants.TAG_USER_ID, "").toString()
                            )
                            GetSet.setName(PrefUtils.getString(Constants.TAG_NAME, "").toString())
                            GetSet.setEmail(PrefUtils.getString(Constants.TAG_EMAIL, "").toString())
                            GetSet.setAuthToken(
                                PrefUtils.getString(ApiConstants.TAG_AUTHORIZATION, "").toString()
                            )
                            GetSet.setMobile(
                                PrefUtils.getString(Constants.TAG_MOBILE, "").toString()
                            )
                            GetSet.setUserImage(
                                PrefUtils.getString(Constants.TAG_USER_IMAGE, "").toString()
                            )
                            GetSet.setLocation(
                                PrefUtils.getString(Constants.TAG_LOCATION, "").toString()
                            )
                            GetSet.setRating(PrefUtils.getFloat(Constants.TAG_RATING, 0F))
                            GetSet.setLoggedIn(
                                PrefUtils.getBoolean(
                                    Constants.TAG_IS_LOGGED_IN,
                                    false
                                )
                            )

                            if (from == Constants.TAG_DESPACHO) {
                                val intent = Intent(mContext, OfficeStaffActivity::class.java)
                                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK)
                                startActivity(intent)
                                finish()
                            } else {
                                val destination = if (profileResponse.mustChangePassword)
                                    com.app.lexone.ui.home.profile.ChangePasswordActivity::class.java
                                else HomeActivity::class.java
                                val intent: Intent = Intent(this@LoginActivity, destination)
                                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK)
                                startActivity(intent)
                                finish()
                            }
                        } else if (profileResponse?.statusCode == ApiConstants.INVALID_REQUEST) {
                            AppUtils.makeToast(profileResponse.message)
                        } else if (profileResponse?.statusCode == ApiConstants.UNAUTHORIZED) {
                            showErrorDialog(getString(R.string.your_account_was_disabled))
                        } else {
                            AppUtils.makeToast(profileResponse?.message.toString())
                        }
                    } else {
                        if (response.code() == 502) {
                            AppUtils.showMaintenanceDialog(this@LoginActivity)
                        } else {
                            AppUtils.makeToast(getString(R.string.something_went_wrong))
                        }
                    }
                    hideLoading()
                }

                override fun onFailure(call: Call<ProfileResponse>, t: Throwable) {
                    hideLoading()
                    AppUtils.showMaintenanceDialog(this@LoginActivity)
                }

            })
        } else {
            AppUtils.showNoInternetSnack(this@LoginActivity, binding.parentLay, false)
        }
    }

    private fun callSocialLogin() {
        if (NetworkStatus.isConnected) {
            showLoading()
            val requestMap = HashMap<String, String>()
            requestMap[Constants.TAG_EMAIL] =
                if (socialEmail != null) socialEmail.toString() else ""
            requestMap[Constants.TAG_NAME] = socialName.toString()
            requestMap[Constants.TAG_LOGIN_TYPE] = loginType
            requestMap[Constants.TAG_LOGIN_ID] = loginId.toString()
            if (!socialIdToken.isNullOrEmpty()) {
                requestMap[Constants.TAG_ID_TOKEN] = socialIdToken!!
            }
            requestMap[Constants.TAG_DEVICE_TOKEN] =
                AppPref.getString(Constants.TAG_DEVICE_TOKEN, "").toString()
            requestMap[Constants.TAG_DEVICE_MODE] = Constants.ANDROID
            requestMap[Constants.TAG_DEVICE_PLATFORM] = Constants.TAG_ANDROID
            requestMap[Constants.TAG_LANGUAGE_TYPE] =
                LocaleManager.getLanguageCode(mContext).toString()
            Timber.tag(TAG).d("callSocialLogin: %s", Gson().toJson(requestMap))
            val call: Call<ProfileResponse> = apiInterface.socialSignIn(requestMap)
            call.enqueue(object : Callback<ProfileResponse> {
                override fun onResponse(
                    call: Call<ProfileResponse>,
                    response: Response<ProfileResponse>
                ) {
                    if (response.isSuccessful) {
                        val profileResponse: ProfileResponse? = response.body()
                        if (profileResponse?.statusCode == ApiConstants.OK) {
                            PrefUtils.save(Constants.TAG_USER_ID, profileResponse.userId)
                            PrefUtils.save(Constants.TAG_USER_TYPE, Constants.TAG_USER)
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
                            PrefUtils.save(
                                ApiConstants.TAG_AUTHORIZATION,
                                profileResponse.accessToken
                            )
                            PrefUtils.save(Constants.TAG_RATING, profileResponse.rating)
                            PrefUtils.save(
                                Constants.TAG_LOCATION,
                                if (profileResponse.location != null) profileResponse.location else ""
                            )
                            PrefUtils.save(Constants.TAG_IS_LOGGED_IN, true)

                            GetSet.setUserId(
                                PrefUtils.getString(Constants.TAG_USER_ID, "").toString()
                            )
                            GetSet.setName(PrefUtils.getString(Constants.TAG_NAME, "").toString())
                            GetSet.setEmail(PrefUtils.getString(Constants.TAG_EMAIL, "").toString())
                            GetSet.setMobile(
                                PrefUtils.getString(Constants.TAG_MOBILE, "").toString()
                            )
                            GetSet.setAuthToken(
                                PrefUtils.getString(ApiConstants.TAG_AUTHORIZATION, "").toString()
                            )
                            GetSet.setUserImage(
                                PrefUtils.getString(Constants.TAG_USER_IMAGE, "").toString()
                            )
                            GetSet.setLocation(
                                PrefUtils.getString(Constants.TAG_LOCATION, "").toString()
                            )
                            GetSet.setRating(PrefUtils.getFloat(Constants.TAG_RATING, 0F))
                            GetSet.setLoggedIn(
                                PrefUtils.getBoolean(
                                    Constants.TAG_IS_LOGGED_IN,
                                    false
                                )
                            )
                            if (profileResponse.newAccount) {
                                showLoading()
                                getBitMapFromUrl(socialImage)
                            } else {
                                hideLoading()
                                goToUserHome()
                            }
                        } else if (profileResponse?.statusCode == ApiConstants.UNAUTHORIZED) {
                            hideLoading()
                            showErrorDialog(getString(R.string.deleted_dialog))
                        } else {
                            val msg: String = response.body()!!.message
                            Toast.makeText(applicationContext, msg, Toast.LENGTH_LONG).show()
                        }
                    } else {
                        if (response.code() == 502) {
                            AppUtils.showMaintenanceDialog(this@LoginActivity)
                        } else {
                            AppUtils.makeToast(getString(R.string.something_went_wrong))
                        }
                    }
                    hideLoading()
                }

                override fun onFailure(call: Call<ProfileResponse>, t: Throwable) {
                    hideLoading()
                    AppUtils.showMaintenanceDialog(this@LoginActivity)
                }

            })
        } else {
            AppUtils.showNoInternetSnack(this@LoginActivity, binding.parentLay, false)
        }
    }

    private fun goToUserHome() {
        val intent: Intent =
            Intent(this@LoginActivity, HomeActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)
        finish()
    }

    //uncomment to addons mobile login
    fun onMobileClicked(view: View){
        AppUtils.hideSoftKeyBoard(this)
        // Choose authentication providers
        val providers = arrayListOf(
            AuthUI.IdpConfig.PhoneBuilder().build()
        )
        // Create and launch sign-in intent
        startActivityForResult(
            AuthUI.getInstance()
                .createSignInIntentBuilder()
                .setAvailableProviders(providers)
                .build(),
            SignupActivity.MOBILE_SIGN_IN
        )
    }

    private fun getBitMapFromUrl(fileUrl: String?) {
        if (fileUrl != null && fileUrl.isNotEmpty()) {
            val urlImage: URL = URL(fileUrl)
            var file: File
            // async task to get bitmap from url
            val result: Deferred<Bitmap?> = GlobalScope.async {
                urlImage.toBitmap()
            }
            GlobalScope.launch(Dispatchers.Main) {
                val bitmap = result.await()
                try {
                    file = StorageUtils.saveBitmap(
                        bitmap!!,
                        StorageUtils.TAG_CACHE,
                        System.currentTimeMillis().toString() + StorageUtils.EXT_TYPE_PNG,
                        true
                    )
                    val fileURI: Uri = FileProvider.getUriForFile(
                        mContext, getString(R.string.file_provider),
                        file
                    )
                    uploadImage(fileURI)
                } catch (e: Exception) {
                    e.printStackTrace()
                    hideLoading()
                    goToUserHome()
                }
            }
        } else {
            hideLoading()
            goToUserHome()
        }
    }



    fun onGoogleClicked(btnGoogle: View) {
        if (!NetworkStatus.isConnected) {
            AppUtils.showNoInternetSnack(this@LoginActivity, binding.parentLay, false)
        } else {
            mGoogleSignInClient.signOut()
            val signInIntent: Intent = mGoogleSignInClient.signInIntent
//            startActivityForResult(signInIntent, RC_SIGN_IN)
            googleResult.launch(signInIntent)
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        //Uncomment to addons mobile login
        if (requestCode == MOBILE_SIGN_IN) {
            val response = IdpResponse.fromResultIntent(data)
            if (resultCode == Activity.RESULT_OK) {
                // Successfully signed in
                val user = FirebaseAuth.getInstance().currentUser

                loginPhoneStr = AppUtils.getFormattedPhoneNumber(user?.phoneNumber.toString())

                mobileLogin()

                AuthUI.getInstance()
                    .signOut(this)
                    .addOnCompleteListener {}
            } else {
                // Sign in failed. If response is null the user canceled the
                // sign-in flow using the back button. Otherwise check
                // response.getError().getErrorCode() and handle the error.
                // ...
            }
        }

    }

    private fun handleSignInResult(completedTask: Task<GoogleSignInAccount>) {
        try {
            val account = completedTask.getResult(ApiException::class.java)
            val idToken = account?.idToken
            if (idToken.isNullOrEmpty()) {
                AppUtils.makeToast(getString(R.string.something_went_wrong))
                return
            }
            socialIdToken = idToken
            socialEmail = account?.email.toString()
            socialName = account?.displayName.toString()
            if (account?.photoUrl != null) {
                socialImage = account.photoUrl.toString()
            }
            loginType = Constants.TAG_GOOGLE
            loginId = account?.id.toString()
            mGoogleSignInClient.signOut()
            callSocialLogin()
        } catch (e: ApiException) {
            Timber.tag(TAG).e("signInResult:failed code= %d", e.statusCode)
            if (e.statusCode != GoogleSignInStatusCodes.SIGN_IN_CANCELLED && e.statusCode != 12501) {
                val errorMsg = e.localizedMessage ?: getString(R.string.something_went_wrong)
                AppUtils.makeToast(errorMsg)
            }
        }
    }

    //use this method to addons mobile login
    private fun mobileLogin() {
        if (NetworkStatus.isConnected) {
            showLoading()
            val requestMap = HashMap<String, String>()
            requestMap[Constants.TAG_MOBILE] =
                AppUtils.getApiPhoneNumber(loginPhoneStr!!)

            requestMap[Constants.TAG_TYPE] = from!!
            requestMap[Constants.TAG_DEVICE_TOKEN] =
                AppPref.getString(Constants.TAG_DEVICE_TOKEN, "").toString()
            requestMap[Constants.TAG_DEVICE_MODE] = Constants.ANDROID
            requestMap[Constants.TAG_DEVICE_PLATFORM] = Constants.TAG_ANDROID
            requestMap[Constants.TAG_LANGUAGE_TYPE] =
                LocaleManager.getLanguageCode(mContext).toString()
            Timber.tag(LoginActivity.TAG).d("callMobileLogin: %s", Gson().toJson(requestMap))

            var call: Call<ProfileResponse> = if (from != null && from.equals(Constants.TAG_USER)) {
                apiInterface.usermobileLogin(requestMap)
            } else {
                apiInterface.taskermobileLogin(requestMap)
            }
            call.enqueue(object : Callback<ProfileResponse> {
                override fun onResponse(
                    call: Call<ProfileResponse>,
                    response: Response<ProfileResponse>
                ) {
                    if (response.isSuccessful) {
                        val profileResponse: ProfileResponse? = response.body()
                        if (profileResponse?.statusCode == ApiConstants.OK) {
                            if(from == profileResponse.type) {
                                if (profileResponse.type == Constants.TAG_USER) {
                                    PrefUtils.save(Constants.TAG_USER_TYPE, Constants.TAG_USER)
                                } else {
                                    PrefUtils.save(Constants.TAG_USER_TYPE, Constants.TAG_TASKER)
                                }
                                PrefUtils.save(Constants.TAG_USER_ID, profileResponse.userId)
                                PrefUtils.save(Constants.TAG_NAME, profileResponse.name)
                                PrefUtils.save(Constants.TAG_EMAIL, profileResponse.email)
                                PrefUtils.save(
                                    Constants.TAG_MOBILE,
                                    if (profileResponse.mobile != null) profileResponse.mobile.toString() else ""
                                )
                                PrefUtils.save(
                                    ApiConstants.TAG_AUTHORIZATION,
                                    profileResponse.accessToken
                                )
                                PrefUtils.save(Constants.TAG_RATING, profileResponse.rating)
                                PrefUtils.save(
                                    Constants.TAG_USER_IMAGE,
                                    if (profileResponse.userImage != null) profileResponse.userImage.toString() else ""
                                )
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
                                PrefUtils.save(
                                    Constants.TAG_LOCATION,
                                    if (profileResponse.location != null) profileResponse.location else ""
                                )
                                PrefUtils.save(Constants.TAG_IS_LOGGED_IN, true)

                                if (PrefUtils.getString(Constants.TAG_USER_TYPE, "")
                                        .equals(Constants.TAG_TASKER)
                                ) {
                                    PrefUtils.save(
                                        Constants.TAG_WORK_MODE,
                                        profileResponse.workMode
                                    )
                                    GetSet.setWorkMode(
                                        PrefUtils.getBoolean(
                                            Constants.TAG_WORK_MODE,
                                            false
                                        )
                                    )
                                    PrefUtils.save(
                                        Constants.TAG_ABOUT,
                                        if (profileResponse.about != null) profileResponse.about.toString() else ""
                                    )
                                    GetSet.setAbout(
                                        PrefUtils.getString(Constants.TAG_ABOUT, "").toString()
                                    )
                                    PrefUtils.save(
                                        Constants.TAG_PROFILE_VERIFIED,
                                        profileResponse.profileVerified
                                    )
                                    GetSet.setProfileVerified(
                                        PrefUtils.getBoolean(
                                            Constants.TAG_PROFILE_VERIFIED,
                                            false
                                        )
                                    )
                                    /*PrefUtils.save(
                                        Constants.TAG_PAYMENT_VERIFIED,
                                        profileResponse.paymentVerified
                                    )*/
                                    PrefUtils.save(
                                        Constants.TAG_PLAN,
                                        profileResponse.plan ?: ""
                                    )
                                    /*GetSet.setPaymentVerified(
                                        PrefUtils.getBoolean(
                                            Constants.TAG_PAYMENT_VERIFIED,
                                            false
                                        )
                                    )*/
                                    GetSet.setPlan(profileResponse.plan ?: "")
                                }

                                GetSet.setUserId(
                                    PrefUtils.getString(Constants.TAG_USER_ID, "").toString()
                                )
                                GetSet.setName(
                                    PrefUtils.getString(Constants.TAG_NAME, "").toString()
                                )
                                GetSet.setEmail(
                                    PrefUtils.getString(Constants.TAG_EMAIL, "").toString()
                                )
                                GetSet.setAuthToken(
                                    PrefUtils.getString(ApiConstants.TAG_AUTHORIZATION, "")
                                        .toString()
                                )
                                GetSet.setMobile(
                                    PrefUtils.getString(Constants.TAG_MOBILE, "").toString()
                                )
                                GetSet.setUserImage(
                                    PrefUtils.getString(Constants.TAG_USER_IMAGE, "").toString()
                                )
                                GetSet.setLocation(
                                    PrefUtils.getString(Constants.TAG_LOCATION, "").toString()
                                )
                                GetSet.setRating(PrefUtils.getFloat(Constants.TAG_RATING, 0F))
                                GetSet.setLoggedIn(
                                    PrefUtils.getBoolean(
                                        Constants.TAG_IS_LOGGED_IN,
                                        false
                                    )
                                )

                                if (from == Constants.TAG_DESPACHO) {
                                    val intent = Intent(mContext, OfficeStaffActivity::class.java)
                                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK)
                                    startActivity(intent)
                                    finish()
                                } else {
                                    val intent: Intent = Intent(this@LoginActivity, HomeActivity::class.java)
                                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK)
                                    startActivity(intent)
                                    finish()
                                }
                            }else{
                                if(profileResponse.type == Constants.TAG_USER){
                                    Toast.makeText(applicationContext,"Mobile Number existing in User Please login with User",Toast.LENGTH_LONG).show()
                                }else Toast.makeText(applicationContext,"Mobile Number existing in Tasker Please login with Tasker",Toast.LENGTH_LONG).show()
                            }
                        } else if (profileResponse?.statusCode == ApiConstants.INVALID_REQUEST) {
                            if(profileResponse.accountExists==0){
                                if(from.equals(Constants.TAG_USER)){
                                    val intent: Intent = Intent(mContext, SignupActivity::class.java)
                                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                                    intent.putExtra(Constants.TAG_FROM, Constants.TAG_TASKER)
                                    intent.putExtra(Constants.TAG_MOBILE,loginPhoneStr)
                                    startActivity(intent)
                                }else{
                                    val intent: Intent = Intent(mContext, TaskerSignupActivity::class.java)
                                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                                    intent.putExtra(Constants.TAG_FROM, Constants.TAG_TASKER)
                                    intent.putExtra(Constants.TAG_MOBILE,loginPhoneStr)
                                    startActivity(intent)
                                }

                            }else {
                                AppUtils.makeToast(profileResponse.message)
                            }
                        } else {
                            AppUtils.makeToast(profileResponse?.message.toString())
                        }
                    } else {
                        if (response.code() == 502) {
                            AppUtils.showMaintenanceDialog(this@LoginActivity)
                        } else {
                            AppUtils.makeToast(getString(R.string.something_went_wrong))
                        }
                    }
                    hideLoading()

                }

                override fun onFailure(call: Call<ProfileResponse>, t: Throwable) {
                    call.cancel()
                    t.printStackTrace()
                    hideLoading()
                    AppUtils.showMaintenanceDialog(this@LoginActivity)
                }

            })
        } else {
            AppUtils.showNoInternetSnack(this, binding.parentLay, false)
        }
    }


    // extension function to get bitmap from url
    private fun URL.toBitmap(): Bitmap? {
        return try {
            BitmapFactory.decodeStream(openStream())
        } catch (e: IOException) {
            null
        }
    }

    private fun uploadImage(fileUri: Uri) {
        if (NetworkStatus.isConnected) {
            uploadInterface = com.app.lexone.api.ApiClient.createUploadService(ApiInterface::class.java)
            showLoading()
            val realPath: String = FileUriUtils.getRealPath(mContext, fileUri).toString()
            val file: File = File(realPath)
            val mimeType: String = contentResolver.getType(fileUri).toString()
            // create RequestBody instance from file
            val requestBody: RequestBody = com.app.lexone.api.ApiClient.createUploadRequestBody(
                file, mimeType
            )
            val filePart: MultipartBody.Part =
                MultipartBody.Part.createFormData(
                    Constants.TAG_IMAGE,
                    FileUriUtils.getFileName(fileUri),
                    requestBody
                )
            val userId: RequestBody = com.app.lexone.api.ApiClient.toPlainTextBody(GetSet.getUserId().toString())

            val call: Call<HashMap<String, String>> =
                uploadInterface.uploadUserProfile(filePart, userId)

            call.enqueue(object : Callback<HashMap<String, String>> {
                override fun onResponse(
                    call: Call<HashMap<String, String>>,
                    response: Response<HashMap<String, String>>
                ) {
                    hideLoading()
                    if (response.isSuccessful) {
                        val uploadResponse: HashMap<String, String>? = response.body()
                        if (uploadResponse?.get(ApiConstants.TAG_STATUS_CODE)
                                ?.toInt() == ApiConstants.OK
                        ) {
                            PrefUtils.save(
                                Constants.TAG_USER_IMAGE,
                                uploadResponse[Constants.TAG_IMAGE].toString()
                            )
                            GetSet.setUserImage(
                                PrefUtils.getString(Constants.TAG_USER_IMAGE, "").toString()
                            )
                            goToUserHome()
                        }
                    }
                }

                override fun onFailure(call: Call<HashMap<String, String>>, t: Throwable) {
                    call.cancel()
                    t.printStackTrace()
                    hideLoading()
                    goToUserHome()
                }

            })
        } else {
            AppUtils.showNoInternetSnack(this@LoginActivity, binding.parentLay, false)
        }
    }

    fun onForgotClicked(txtForgotPassword: View) {
//        showForgotDialog()
        val intent = Intent(this, ForgotPasswordActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        intent.putExtra(Constants.TAG_FROM, from)
        startActivity(intent)
    }

    private fun showForgotDialog() {
        val dialog =
            Dialog(this@LoginActivity, com.stripe.android.R.style.Theme_MaterialComponents_Light_Dialog_Alert_Bridge)
        dialog.setCancelable(true)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(R.layout.dialog_forgot_password)
        val displayMetrics = DisplayMetrics()
        this@LoginActivity.windowManager.defaultDisplay.getMetrics(displayMetrics)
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
        val edtEmail = dialog.findViewById(R.id.edtEmail) as TextInputEditText
        val btnReset = dialog.findViewById(R.id.btnReset) as Button
        btnReset.setOnClickListener {
            if (TextUtils.isEmpty(edtEmail.text)) {
                edtEmail.error = getString(R.string.enter_email)
            } else if (!AppUtils.isValidEmail(edtEmail.text.toString())) {
                edtEmail.error = getString(R.string.enter_valid_email)
            } else {
                btnReset.isEnabled = false
                sendResetPassword(edtEmail.text.toString(), dialog, btnReset)
            }
        }
        dialog.show()

    }

    private fun sendResetPassword(email: String, dialog: Dialog, btnReset: Button) {
        if (NetworkStatus.isConnected) {
            var call: Call<HashMap<String, String>>? = null
            if (from != null && from.equals(Constants.TAG_USER)) {
                call = apiInterface.userForgotPassword(email)
            } else {
                call = apiInterface.taskerForgotPassword(email)
            }
            call.enqueue(object : Callback<HashMap<String, String>> {
                override fun onResponse(
                    call: Call<HashMap<String, String>>,
                    response: Response<HashMap<String, String>>
                ) {
                    if (response.isSuccessful) {
                        dialog.dismiss()
                        if (response.body()?.get(ApiConstants.TAG_STATUS_CODE)
                                .equals("" + ApiConstants.OK)
                        ) {
                            AppUtils.makeToast(getString(R.string.reset_password_sent))
                        } else if (response.body()?.get(ApiConstants.TAG_STATUS_CODE)
                                .equals("" + ApiConstants.INVALID_REQUEST)
                        ) {
                            AppUtils.makeToast(
                                response.body()?.get(ApiConstants.TAG_MESSAGE).toString()
                            )
                            /*if (response.body()?.get(ApiConstants.TAG_MESSAGE)
                                    .equals(ApiConstants.EMAIL_NOT_REGISTERED)
                            ) {
                                AppUtils.makeToast(getString(R.string.email_not_registered))
                            }*/
                        }
                    } else {
                        btnReset.isEnabled = true
                    }
                }

                override fun onFailure(call: Call<HashMap<String, String>>, t: Throwable) {
                    call.cancel()
                    t.printStackTrace()
                    btnReset.isEnabled = true
                }

            })
        } else {
            AppUtils.showNoInternetSnack(this, binding.parentLay, false)
        }
    }

    private fun showLoading() {
        if (!dialogLoading.isAdded)
            dialogLoading.show(supportFragmentManager, TAG)
    }

    private fun hideLoading() {
        if (dialogLoading.isAdded)
            dialogLoading.dismissAllowingStateLoss()
    }

    fun showErrorDialog(title: String?) {
        val display: Display
        display = this@LoginActivity.windowManager.defaultDisplay
        val dialog = Dialog(this)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.window!!.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dialog.setContentView(R.layout.default_popup)
        dialog.window!!.setLayout(display.width * 90 / 100, ViewGroup.LayoutParams.WRAP_CONTENT)
        dialog.setCancelable(false)
        val title1 = dialog.findViewById<TextView>(R.id.title)
        val yes = dialog.findViewById<TextView>(R.id.yes)
        val no = dialog.findViewById<TextView>(R.id.no)
        no.text = getString(R.string.ok)
        title1.text = title
        yes.visibility = View.INVISIBLE
        yes.visibility = View.GONE
        yes.setOnClickListener { dialog.dismiss() }
        no.setOnClickListener { dialog.dismiss() }
        if (!dialog.isShowing) {
            dialog.show()
        }
    }

}
