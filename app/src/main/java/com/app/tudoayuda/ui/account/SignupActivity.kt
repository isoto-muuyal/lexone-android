package com.app.tudoayuda.ui.account

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.text.*
import android.text.method.LinkMovementMethod
import android.text.style.ClickableSpan
import android.text.style.ForegroundColorSpan
import android.view.View
import android.widget.TextView
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.firebase.ui.auth.AuthUI
import com.firebase.ui.auth.IdpResponse
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.tasks.Task
import com.google.firebase.auth.FirebaseAuth
import com.google.gson.Gson
import com.app.tudoayuda.R
import com.app.tudoayuda.api.ApiConstants
import com.app.tudoayuda.api.ApiInterface
import com.app.tudoayuda.app.BaseActivity
import com.app.tudoayuda.databinding.ActivitySignupBinding
import com.app.tudoayuda.helper.LocaleManager
import com.app.tudoayuda.helper.connectivity.NetworkStatus
import com.app.tudoayuda.model.ProfileResponse
import com.app.tudoayuda.ui.DialogLoadingProgress
import com.app.tudoayuda.ui.home.HomeActivity
import com.app.tudoayuda.ui.webview.WebViewActivity
import com.app.tudoayuda.utils.*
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


class SignupActivity : BaseActivity(), View.OnClickListener {
    private lateinit var binding: ActivitySignupBinding
    lateinit var mContext: Context

    private lateinit var mGoogleSignInClient: GoogleSignInClient
    private var socialName: String? = null
    private var socialEmail: String? = null
    private var socialImage: String? = null
    private var loginId: String? = null
    var loginType: String = Constants.TAG_EMAIL
    private var from: String? = null
    lateinit var apiInterface: ApiInterface
    lateinit var uploadInterface: ApiInterface
    private lateinit var dialogLoading: DialogLoadingProgress
    private lateinit var otpResultLauncher: ActivityResultLauncher<Intent>
    companion object {
        private val TAG = SignupActivity::class.simpleName
        public const val RC_SIGN_IN = 100
        public const val MOBILE_SIGN_IN = 120
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySignupBinding.inflate(layoutInflater)
        setContentView(binding.root)
        initValues()
        getFromIntent()
        initView()
        initGoogleClient()
        initResultLauncher()
    }

    private fun initResultLauncher() {
        otpResultLauncher = registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->
            val data: Intent? = result.data
            if (result.resultCode == Activity.RESULT_OK) {
                val response = IdpResponse.fromResultIntent(data)
                if (response != null && response.isNewUser) {
                    // Successfully signed in
                    val user = FirebaseAuth.getInstance().currentUser
                    binding.edtMobile.text = Editable.Factory.getInstance()
                        .newEditable(AppUtils.getFormattedPhoneNumber(user?.phoneNumber.toString()))

                    // Sign out the user after fetching the phone number
                    AuthUI.getInstance().signOut(this).addOnCompleteListener {}
                }
            } else {
                // Sign in failed
                val response = IdpResponse.fromResultIntent(data)
                if (response == null) {
                    // User canceled sign-in
                } else {
                    // Handle error based on response.getError().getErrorCode()
                }
            }
        }
    }

    private fun initValues() {
        mContext = this
        apiInterface = com.app.tudoayuda.api.ApiClient.createService(ApiInterface::class.java)
        uploadInterface = com.app.tudoayuda.api.ApiClient.createUploadService(ApiInterface::class.java)
        dialogLoading = DialogLoadingProgress()
    }

    private fun getFromIntent() {
        if (intent.hasExtra(Constants.TAG_FROM)) {
            from = intent.getStringExtra(Constants.TAG_FROM)
        }
        if (intent.hasExtra(Constants.TAG_EMAIL)) {
            socialEmail = intent.getStringExtra(Constants.TAG_EMAIL)
            socialName = intent.getStringExtra(Constants.TAG_NAME)
            socialImage = intent.getStringExtra(Constants.TAG_IMAGE)
            loginId = intent.getStringExtra(Constants.TAG_LOGIN_ID)
            loginType = intent.getStringExtra(Constants.TAG_LOGIN_TYPE)!!
        }

        /*if(intent.hasExtra(Constants.TAG_MOBILE)){
          val phoneStr:String = intent.getStringExtra(Constants.TAG_MOBILE)!!
          binding.edtMobile.text =
                Editable.Factory.getInstance()
                    .newEditable(phoneStr)
        }*/
    }

    private fun initView() {
        if (LocaleManager.isRTL()) {
            binding.btnUserType.rotation = 180F
        } else {
            binding.btnUserType.rotation = 0F
        }
        binding.edtName.filters =
            arrayOf<InputFilter>(
                AppUtils.EMOJI_FILTER,
                InputFilter.LengthFilter(30)
            )

        binding.edtEmail.filters =
            arrayOf<InputFilter>(
                AppUtils.EMAIL_FILTER
            )

        if (socialEmail != null && socialEmail.toString().isNotEmpty()) {
            binding.edtEmail.text = Editable.Factory.getInstance().newEditable(socialEmail)
            binding.edtName.text = Editable.Factory.getInstance().newEditable(socialName)
        }

        setTermsLink()
        setLoginLink()
        binding.txtUserType.setOnClickListener(this)
        binding.btnUserType.setOnClickListener(this)
        binding.edtMobile.setOnClickListener(this)
        binding.btnSignup.setOnClickListener(this)
        binding.btnFacebook.setOnClickListener(this)
        binding.btnGoogle.setOnClickListener(this)
    }

    private fun setTermsLink() {
        val desc = getString(R.string.terms_and_conditions)
        binding.txtTerms.text = desc
        val startIndex: Int = 0
        val endIndex: Int = desc.length
        val str = SpannableStringBuilder(desc)
        val clickableSpan: ClickableSpan = object : ClickableSpan() {
            override fun onClick(view: View) {
                if (!NetworkStatus.isConnected) {
                    AppUtils.showNoInternetSnack(
                        this@SignupActivity,
                        binding.parentLay,
                        false
                    )
                } else {
                    val intent = Intent(mContext, WebViewActivity::class.java)
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                    intent.putExtra(Constants.TAG_FROM, Constants.TAG_USER_TERMS)
                    startActivity(intent)

                }
            }
        }
        try {
            str.setSpan(
                ForegroundColorSpan(ContextCompat.getColor(mContext, R.color.colorPrimary)),
                startIndex, endIndex, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            str.setSpan(clickableSpan, startIndex, endIndex, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        binding.txtTerms.movementMethod = LinkMovementMethod.getInstance()
        binding.txtTerms.text = str
        binding.txtTerms.highlightColor = Color.TRANSPARENT
    }

    private fun setLoginLink() {
        val desc = getString(R.string.have_an_account)
        val split = desc.indexOf(getString(R.string.login))
        val str = SpannableString(desc)
        val startIndex: Int = split
        val endIndex: Int = desc.length
        val clickableSpan: ClickableSpan = object : ClickableSpan() {
            override fun onClick(view: View) {
                val intent: Intent = Intent(mContext, LoginActivity::class.java)
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                intent.putExtra(Constants.TAG_FROM, Constants.TAG_USER)
                startActivity(intent)
            }
        }
        str.setSpan(
            ForegroundColorSpan(Color.RED),
            startIndex, endIndex, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
        )
        str.setSpan(clickableSpan, startIndex, endIndex, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        binding.txtLogin.movementMethod = LinkMovementMethod.getInstance()
        binding.txtLogin.highlightColor = Color.TRANSPARENT
        binding.txtLogin.setText(str, TextView.BufferType.SPANNABLE)
    }

    private fun initGoogleClient() {
        // Configure sign-in to request the user's ID, email address, and basic
        // profile. ID and basic profile are included in DEFAULT_SIGN_IN.
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .build()
        // Build a GoogleSignInClient with the options specified by gso.
        mGoogleSignInClient = GoogleSignIn.getClient(this, gso);
    }

    override fun onNetworkStateChanged(isConnected: Boolean) {
        AppUtils.showNoInternetSnack(
            this@SignupActivity,
            binding.parentLay,
            isConnected
        )
    }

    override fun onClick(v: View?) {
        when (v?.id) {
            R.id.edtMobile -> {
                onMobileClicked()
            }
            R.id.txtUserType, R.id.btnUserType -> {
                val intent: Intent = Intent(mContext, LoginActivity::class.java)
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                intent.putExtra(Constants.TAG_FROM, Constants.TAG_TASKER)
                startActivity(intent)
            }
            R.id.btnSignup -> {
                onSignupClicked()
            }
            R.id.btnGoogle -> {
                onGoogleClicked()
            }
            R.id.btnFacebook -> {

            }
        }
    }

    fun onSignupClicked() {
        when {
            TextUtils.isEmpty(binding.edtName.text) -> {
                binding.edtName.error = getString(R.string.enter_name)
            }
            binding.edtName.text.toString().length < 3 -> {
                binding.edtName.error = getString(R.string.name_minimum_characters)
            }
            TextUtils.isEmpty(binding.edtEmail.text) -> {
                binding.edtEmail.error = getString(R.string.enter_email)
            }
            !AppUtils.isValidEmail(binding.edtEmail.text.toString()) -> {
                binding.edtEmail.error = getString(R.string.enter_valid_email)
            }
            TextUtils.isEmpty(binding.edtMobile.text) -> {
                binding.edtMobile.error = getString(R.string.enter_mobile_number)
            }
            TextUtils.isEmpty(binding.edtPassword.text) -> {
                binding.edtMobile.error = null
                binding.edtPassword.error = getString(R.string.enter_password)
            }
            binding.edtPassword.text.toString().length < Constants.MINIMUM_PASSWORD_LENGTH -> {
                binding.edtMobile.error = null
                binding.edtPassword.error = getString(R.string.password_minimum_characters)
            }
            TextUtils.isEmpty(binding.edtConfirmPassword.text) -> {
                binding.edtConfirmPassword.error =
                    getString(R.string.enter_confirm_password)
            }
            binding.edtPassword.text.toString() != binding.edtConfirmPassword.text.toString() -> {
                binding.edtConfirmPassword.error =
                    getString(R.string.confirm_password_mismatched)
            }
            !binding.btnTerms.isChecked -> {
                AppUtils.makeToast(getString(R.string.accept_terms_description))
            }
            else -> {
                callSignup(loginType)
            }
        }
    }

    private fun callSignup(loginType: String) {
        if (NetworkStatus.isConnected) {
            showLoading()
            val requestMap = HashMap<String, String>()
            if (loginType == Constants.TAG_EMAIL) {
                requestMap[Constants.TAG_NAME] = binding.edtName.text.toString()
                requestMap[Constants.TAG_EMAIL] = binding.edtEmail.text.toString()
                loginId = binding.edtEmail.text.toString()
            } else {
                requestMap[Constants.TAG_NAME] = socialName.toString()
                requestMap[Constants.TAG_EMAIL] =
                    if (socialEmail.isNullOrEmpty()) binding.edtEmail.text.toString()
                    else socialEmail.toString()
            }
            requestMap[Constants.TAG_MOBILE] =
                AppUtils.getApiPhoneNumber(binding.edtMobile.text.toString())
            requestMap[Constants.TAG_PASSWORD] = binding.edtPassword.text.toString()

            requestMap[Constants.TAG_LOGIN_TYPE] = loginType
            requestMap[Constants.TAG_LOGIN_ID] = loginId.toString()
            requestMap[Constants.TAG_DEVICE_TOKEN] =
                AppPref.getString(Constants.TAG_DEVICE_TOKEN, "").toString()
            requestMap[Constants.TAG_DEVICE_MODE] = Constants.ANDROID
            requestMap[Constants.TAG_DEVICE_PLATFORM] = Constants.TAG_ANDROID
            requestMap[Constants.TAG_LANGUAGE_TYPE] =
                LocaleManager.getLanguageCode(mContext).toString()
            Timber.tag(TAG).d("callSignup: %s", Gson().toJson(requestMap))
            val call = apiInterface.userSignUp(requestMap)
            call.enqueue(object : Callback<ProfileResponse> {
                override fun onResponse(
                    call: Call<ProfileResponse>,
                    response: Response<ProfileResponse>
                ) {
                    if (response.isSuccessful) {
                        val profileResponse: ProfileResponse? = response.body()
                        if (profileResponse?.statusCode == ApiConstants.OK) {
                            PrefUtils.save(Constants.TAG_USER_TYPE, Constants.TAG_USER)
                            PrefUtils.save(Constants.TAG_USER_ID, profileResponse.userId)
                            PrefUtils.save(Constants.TAG_NAME, profileResponse.name)
                            PrefUtils.save(Constants.TAG_EMAIL, profileResponse.email)
                            PrefUtils.save(
                                Constants.TAG_MOBILE,
                                if (profileResponse.mobile != null) profileResponse.mobile.toString() else ""
                            )
                            PrefUtils.save(Constants.TAG_RATING, profileResponse.rating)
                            PrefUtils.save(
                                ApiConstants.TAG_AUTHORIZATION,
                                profileResponse.accessToken
                            )
                            PrefUtils.save(
                                Constants.TAG_CHAT_NOTIFICATION, true
                            )
                            PrefUtils.save(
                                Constants.TAG_BOOKING_NOTIFICATION, true
                            )
                            PrefUtils.save(
                                Constants.TAG_BOOKING_EMAIL, true
                            )
                            PrefUtils.save(
                                Constants.TAG_PAYMENT_EMAIL, true
                            )
                            PrefUtils.save(Constants.TAG_IS_LOGGED_IN, true)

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
                            GetSet.setLoggedIn(
                                PrefUtils.getBoolean(
                                    Constants.TAG_IS_LOGGED_IN,
                                    false
                                )
                            )
                            hideLoading()
                            goToUserHome()
                        } else if (profileResponse?.statusCode == ApiConstants.INVALID_REQUEST) {
                            hideLoading()
                            AppUtils.makeToast(profileResponse.message)
                        } else {
                            hideLoading()
                            AppUtils.makeToast(getString(R.string.something_went_wrong))
                        }
                    } else {
                        hideLoading()
                    }
                }

                override fun onFailure(call: Call<ProfileResponse>, t: Throwable) {
                    call.cancel()
                    t.printStackTrace()
                    hideLoading()
                }

            })
        } else {
            AppUtils.showNoInternetSnack(this, binding.parentLay, false)
        }
    }

    private fun goToUserHome() {
        val intent: Intent =
            Intent(this@SignupActivity, HomeActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)
        finish()
    }



    fun onGoogleClicked() {
        if (!NetworkStatus.isConnected) {
            AppUtils.showNoInternetSnack(this@SignupActivity, binding.parentLay, false)
        } else {
            mGoogleSignInClient.signOut()
            val signInIntent: Intent = mGoogleSignInClient.signInIntent
            startActivityForResult(signInIntent, RC_SIGN_IN)
        }
    }

    fun onMobileClicked() {
        AppUtils.hideSoftKeyBoard(this)
        // Choose authentication providers
        val providers = arrayListOf(
            AuthUI.IdpConfig.PhoneBuilder().build()
        )
        // Create and launch sign-in intent
 /*       startActivityForResult(
            AuthUI.getInstance()
                .createSignInIntentBuilder()
                .setAvailableProviders(providers)
                .setTheme(R.style.OTPTheme)
                .build(),
            MOBILE_SIGN_IN
        )*/
        val intent = AuthUI.getInstance()
            .createSignInIntentBuilder()
            .setAvailableProviders(providers)
            .setTheme(R.style.OTPTheme)
            .build()
        otpResultLauncher.launch(intent)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        // Result returned from launching the Intent from GoogleSignInClient.getSignInIntent(...);
        if (requestCode == RC_SIGN_IN) {
            // The Task returned from this call is always completed, no need to attach
            // a listener.
            val task: Task<GoogleSignInAccount> = GoogleSignIn.getSignedInAccountFromIntent(data)
            handleSignInResult(task)
        } else if (requestCode == MOBILE_SIGN_IN) {
            val response = IdpResponse.fromResultIntent(data)
            if (resultCode == Activity.RESULT_OK) {
                // Successfully signed in
                val user = FirebaseAuth.getInstance().currentUser
                binding.edtMobile.text =
                    Editable.Factory.getInstance()
                        .newEditable(AppUtils.getFormattedPhoneNumber(user?.phoneNumber.toString()))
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
            socialName = account?.displayName.toString()
            socialEmail = account?.email.toString()
            loginType = Constants.TAG_GOOGLE
            loginId = account?.id.toString()
            if (account?.photoUrl != null) {
                socialImage = account.photoUrl.toString()
            }
            mGoogleSignInClient.signOut()
            callSocialLogin()
        } catch (e: ApiException) {
            // The ApiException status code indicates the detailed failure reason.
            // Please refer to the GoogleSignInStatusCodes class reference for more information.
            Timber.tag(TAG).e("signInResult:failed code= %s", e.message)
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
            requestMap[Constants.TAG_DEVICE_TOKEN] =
                AppPref.getString(Constants.TAG_DEVICE_TOKEN, "").toString()
            requestMap[Constants.TAG_DEVICE_MODE] = Constants.ANDROID
            requestMap[Constants.TAG_DEVICE_PLATFORM] = Constants.TAG_ANDROID
            requestMap[Constants.TAG_LANGUAGE_TYPE] =
                LocaleManager.getLanguageCode(mContext).toString()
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
                            if (profileResponse.type == Constants.TAG_USER) {
                                PrefUtils.save(Constants.TAG_USER_TYPE, Constants.TAG_USER)
                            } else {
                                PrefUtils.save(Constants.TAG_USER_TYPE, Constants.TAG_TASKER)
                            }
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
                        } else {
                            binding.edtName.text = Editable.Factory.getInstance()
                                .newEditable(if (socialName != null) socialName.toString() else "")
                            binding.edtEmail.text = Editable.Factory.getInstance()
                                .newEditable(if (socialEmail != null) socialEmail.toString() else "")
                            hideLoading()
                            /*if (profileResponse?.statusCode == ApiConstants.INVALID_REQUEST) {
                                if (profileResponse.message.equals(ApiConstants.INVALID_CREDENTIALS)) {
                                    AppUtils.makeToast(getString(R.string.invalid_email_or_password))
                                } else if (profileResponse.message == ApiConstants.EMAIL_ALREADY_EXISTS) {
                                    AppUtils.makeToast(getString(R.string.email_already_exists))
                                }
                            } else if (profileResponse?.statusCode == ApiConstants.SERVER_ERROR) {
                                AppUtils.makeToast(getString(R.string.something_went_wrong))
                            }*/
                        }
                    }
                }

                override fun onFailure(call: Call<ProfileResponse>, t: Throwable) {
                    hideLoading()
                }

            })
        } else {
            AppUtils.showNoInternetSnack(this@SignupActivity, binding.parentLay, false)
        }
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
            uploadInterface = com.app.tudoayuda.api.ApiClient.createUploadService(ApiInterface::class.java)
            showLoading()
            val realPath: String = FileUriUtils.getRealPath(mContext, fileUri).toString()
            val file: File = File(realPath)
            val mimeType: String = contentResolver.getType(fileUri).toString()
            // create RequestBody instance from file
            val requestBody: RequestBody = com.app.tudoayuda.api.ApiClient.createUploadRequestBody(
                file, mimeType
            )
            val filePart: MultipartBody.Part =
                MultipartBody.Part.createFormData(
                    Constants.TAG_IMAGE,
                    FileUriUtils.getFileName(fileUri),
                    requestBody
                )
            val userId: RequestBody = com.app.tudoayuda.api.ApiClient.toPlainTextBody(GetSet.getUserId().toString())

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
            AppUtils.showNoInternetSnack(this@SignupActivity, binding.parentLay, false)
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
}