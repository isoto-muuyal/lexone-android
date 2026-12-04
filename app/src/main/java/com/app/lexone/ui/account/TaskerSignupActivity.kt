package com.app.lexone.ui.account

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.content.pm.PackageManager
import android.graphics.Color
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.text.*
import android.text.method.LinkMovementMethod
import android.text.style.ClickableSpan
import android.text.style.ForegroundColorSpan
import android.view.MotionEvent
import android.view.View
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.firebase.ui.auth.AuthUI
import com.firebase.ui.auth.IdpResponse
import com.google.android.gms.common.api.ResolvableApiException
import com.google.android.gms.location.*
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.android.gms.tasks.Task
import com.google.firebase.auth.FirebaseAuth
import com.google.gson.Gson
import com.app.lexone.R
import com.app.lexone.api.ApiConstants
import com.app.lexone.api.ApiInterface
import com.app.lexone.app.BaseActivity
import com.app.lexone.databinding.ActivityTaskerSignupBinding
import com.app.lexone.helper.LocaleManager
import com.app.lexone.helper.callback.GetAddressListener
import com.app.lexone.helper.callback.OnOkayCancelClicked
import com.app.lexone.helper.connectivity.NetworkStatus
import com.app.lexone.model.ProfileResponse
import com.app.lexone.ui.DialogLoadingProgress
import com.app.lexone.ui.location.LocationHelper
import com.app.lexone.ui.location.SelectLocationActivity
import com.app.lexone.ui.taskerservices.SelectCategoryActivity
import com.app.lexone.ui.webview.WebViewActivity
import com.app.lexone.utils.*
import com.karumi.dexter.Dexter
import com.karumi.dexter.MultiplePermissionsReport
import com.karumi.dexter.PermissionToken
import com.karumi.dexter.listener.PermissionRequest
import com.karumi.dexter.listener.multi.MultiplePermissionsListener
import androidx.activity.result.contract.ActivityResultContracts
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import timber.log.Timber

class TaskerSignupActivity : BaseActivity(), View.OnClickListener {
    private lateinit var binding: ActivityTaskerSignupBinding

    // Cédula verification token (valid 1 hour) and the name it was verified for.
    private var cedulaToken: String? = null
    private var cedulaName: String? = null
    private val cedulaLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val token = result.data?.getStringExtra(CedulaVerificationActivity.EXTRA_TOKEN)
        if (result.resultCode == Activity.RESULT_OK && !token.isNullOrEmpty()) {
            cedulaToken = token
            cedulaName = result.data?.getStringExtra(CedulaVerificationActivity.EXTRA_NAME)
            callSignup()
        }
    }
    lateinit var mContext: Context
    lateinit var apiInterface: ApiInterface
    private lateinit var dialogLoading: DialogLoadingProgress
    var lat = 0.0
    var lng = 0.0
    var selectedLocation: String? = null
    private lateinit var locationManager: LocationManager
    private var mLocationRequest: LocationRequest? = null
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private var pressTime = 0L
    private var limit = 500L

    // Allows class to cancel the location request if it exits the activity.
    // Typically, you use one cancellation source per lifecycle.
    private var cancellationTokenSource: CancellationTokenSource? = null
    private var isPermissionDialogNeeded = true
    val permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        arrayListOf<String>(
            PermissionUtils.NOTIFICATION,
            PermissionUtils.ACCESS_BACKGROUND_LOCATION,
            PermissionUtils.ACCESS_FINE_LOCATION,
            PermissionUtils.ACCESS_COARSE_LOCATION
        )
    }
    else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
        arrayListOf<String>(
            PermissionUtils.ACCESS_BACKGROUND_LOCATION,
            PermissionUtils.ACCESS_FINE_LOCATION,
            PermissionUtils.ACCESS_COARSE_LOCATION


        )
    else {
        arrayListOf<String>(
            PermissionUtils.ACCESS_FINE_LOCATION,
            PermissionUtils.ACCESS_COARSE_LOCATION
        )
    }

    companion object {
        private val TAG = TaskerSignupActivity::class.simpleName
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTaskerSignupBinding.inflate(layoutInflater)
        setContentView(binding.root)
        initValues()
        initView()
    }

    private fun initValues() {
        mContext = this
        apiInterface = com.app.lexone.api.ApiClient.createService(ApiInterface::class.java)
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        createLocationRequest()

        /*  if(intent.hasExtra(Constants.TAG_MOBILE)){
              val phoneStr:String = intent.getStringExtra(Constants.TAG_MOBILE)!!
              binding.edtMobile.text =
                  Editable.Factory.getInstance()
                      .newEditable(phoneStr)
          }*/
    }

    private fun initView() {
        dialogLoading = DialogLoadingProgress()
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

        binding.locationLay.visibility = if (com.app.lexone.api.AdminData.LIVE_TRACKING) View.VISIBLE else View.GONE
        
        setTermsLink()
        setLoginLink()
        binding.txtUserType.setOnClickListener(this)
        binding.btnUserType.setOnClickListener(this)
        binding.edtMobile.setOnClickListener(this)
//        binding.edtLocation.setOnClickListener(this)
        binding.btnSignup.setOnClickListener(this)
        binding.btnGoogle.setOnClickListener(this)
        binding.edtLocation.setOnTouchListener(object : View.OnTouchListener {
            @SuppressLint("ClickableViewAccessibility")
            override fun onTouch(v: View?, event: MotionEvent?): Boolean {
                when (event?.action) {
                    MotionEvent.ACTION_DOWN -> {
                        pressTime = System.currentTimeMillis();
                        return false
                    }
                    MotionEvent.ACTION_UP -> {
                        val now = System.currentTimeMillis()
                        val clicked = (now - pressTime) <= limit
                        if (clicked) {
                            checkLocation()
                        }
                        return clicked
                    }
                }
                return false
            }
        })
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
                        this@TaskerSignupActivity,
                        binding.parentLay,
                        false
                    )
                } else {
                    val intent = Intent(mContext, WebViewActivity::class.java)
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                    intent.putExtra(Constants.TAG_FROM, Constants.TAG_TASKER_TERMS)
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
                intent.putExtra(Constants.TAG_FROM, Constants.TAG_TASKER)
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

    private fun checkLocation() {
        if (com.app.lexone.api.AdminData.LIVE_TRACKING) {
            cancellationTokenSource = CancellationTokenSource()
            Dexter.withContext(this)
                .withPermissions(
                    permissions
                )
                .withListener(object : MultiplePermissionsListener, OnOkayCancelClicked {
                    override fun onPermissionsChecked(report: MultiplePermissionsReport?) {
                        if (report != null) {
                            if (report.areAllPermissionsGranted()) {
                                getLocationUpdates()
                            } else if (report.isAnyPermissionPermanentlyDenied) {
                                if (report.deniedPermissionResponses.size == 1 && report.deniedPermissionResponses[0].requestedPermission.name ==
                                    PermissionUtils.ACCESS_BACKGROUND_LOCATION
                                ) {
                                    isPermissionDialogNeeded = false
                                    getLocationUpdates()
                                } else {
                                    isPermissionDialogNeeded = false
                                    AppUtils.showPermissionAlert(
                                        this@TaskerSignupActivity,
                                        getString(R.string.permission_rationale_title),
                                        getString(R.string.tasker_location_permission_description),
                                        this
                                    )
                                }
                            } else {
                                if (report.deniedPermissionResponses.size == 1 && report.deniedPermissionResponses[0].requestedPermission.name ==
                                    PermissionUtils.ACCESS_BACKGROUND_LOCATION
                                ) {
                                    isPermissionDialogNeeded = false
                                    Timber.tag(TAG).d(
                                        "checkLocation: %s",
                                        report.deniedPermissionResponses[0].requestedPermission.name
                                    )
                                    getLocationUpdates()
                                }
                            }
                        }
                    }

                    override fun onOkayClicked(obj: Any?) {
                        isPermissionDialogNeeded = true
                    }

                    override fun onCancelClicked(obj: Any?) {
                        isPermissionDialogNeeded = true
                    }

                    override fun onPermissionRationaleShouldBeShown(
                        permissions: MutableList<PermissionRequest>?,
                        token: PermissionToken?
                    ) {
                        token?.continuePermissionRequest()
                    }
                })
                .onSameThread()
                .check()
        } else {
            val intent: Intent = Intent(mContext, SelectLocationActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            if (!TextUtils.isEmpty(binding.edtLocation.text)) {
                intent.putExtra(
                    Constants.TAG_LOCATION,
                    binding.edtLocation.text.toString()
                )
            }
            startActivityForResult(intent, Constants.LOCATION_REQ_CODE)
        }
    }

    private fun getLocationUpdates() {
        if (!checkGPS()) {
            turnGPSOn()
        } else {
            getLastLocation()
        }
    }

    override fun onStop() {
        super.onStop()
        // Cancels location request (if in flight).
        if (cancellationTokenSource != null) {
            cancellationTokenSource!!.cancel()
        }
    }

    fun checkGPS(): Boolean {
        return locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
    }

    fun turnGPSOn() {
        if (mLocationRequest != null) {
            val builder = LocationSettingsRequest.Builder()
                .addLocationRequest(mLocationRequest!!)
            val client: SettingsClient = LocationServices.getSettingsClient(this)
            val task: Task<LocationSettingsResponse> =
                client.checkLocationSettings(builder.build())
            task.addOnSuccessListener { locationSettingsResponse ->
                // All location settings are satisfied. The client can initialize
                // location requests here.
                // ...
                Timber.tag(TAG)
                    .d("turnGPSOn: %s ", Gson().toJson(locationSettingsResponse))
                getLastLocation()
            }

            task.addOnFailureListener { exception ->
                Timber.tag(TAG).e("turnGPSOn: %s ", exception.message)
                if (exception is ResolvableApiException) {
                    // Location settings are not satisfied, but this can be fixed
                    // by showing the user a dialog.
                    try {
                        // Show the dialog by calling startResolutionForResult(),
                        // and check the result in onActivityResult().
                        exception.startResolutionForResult(
                            this@TaskerSignupActivity,
                            PermissionUtils.REQUEST_CHECK_SETTINGS_GPS
                        )
                    } catch (sendEx: IntentSender.SendIntentException) {
                        // Ignore the error.
                    }
                }
            }
        }
    }

    private fun createLocationRequest() {
        mLocationRequest = LocationRequest.create()?.apply {
            interval = LocationHelper.UPDATE_INTERVAL_IN_MILLISECONDS
            fastestInterval = LocationHelper.FASTEST_UPDATE_INTERVAL_IN_MILLISECONDS
            priority = LocationRequest.PRIORITY_HIGH_ACCURACY
        }
    }

    private fun getLastLocation() {
        binding.locationProgress.visibility = View.VISIBLE
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(PermissionUtils.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED && checkSelfPermission(
                    PermissionUtils.ACCESS_COARSE_LOCATION
                ) != PackageManager.PERMISSION_GRANTED  && checkSelfPermission(
                    PermissionUtils.ACCESS_BACKGROUND_LOCATION
                ) != PackageManager.PERMISSION_GRANTED
            )  {
                // TODO: Consider calling
                //    Activity#requestPermissions
                // here to request the missing permissions, and then overriding
                //   public void onRequestPermissionsResult(int requestCode, String[] permissions,
                //                                          int[] grantResults)
                // to handle the case where the user grants the permission. See the documentation
                // for Activity#requestPermissions for more details.
                return
            }
        }else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (checkSelfPermission(PermissionUtils.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED && checkSelfPermission(
                    PermissionUtils.ACCESS_COARSE_LOCATION
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                // TODO: Consider calling
                //    Activity#requestPermissions
                // here to request the missing permissions, and then overriding
                //   public void onRequestPermissionsResult(int requestCode, String[] permissions,
                //                                          int[] grantResults)
                // to handle the case where the user grants the permission. See the documentation
                // for Activity#requestPermissions for more details.
                return
            }
        }
        // Returns a single current location fix on the device. Unlike getLastLocation() that
        // returns a cached location, this method could cause active location computation on the
        // device. A single fresh location will be returned if the device location can be
        // determined within reasonable time (tens of seconds), otherwise null will be returned.
        //
        // Both arguments are required.
        // PRIORITY type is self-explanatory. (Other options are PRIORITY_BALANCED_POWER_ACCURACY,
        // PRIORITY_LOW_POWER, and PRIORITY_NO_POWER.)
        // The second parameter, [CancellationToken] allows the activity to cancel the request
        // before completion.
        if (cancellationTokenSource != null) {
            val currentLocationTask: Task<Location> =
                fusedLocationClient.getCurrentLocation(
                    LocationRequest.PRIORITY_HIGH_ACCURACY,
                    cancellationTokenSource!!.token
                )
            currentLocationTask.addOnCompleteListener { task: Task<Location> ->
                if (task.isSuccessful && task.result != null) {
                    val result: Location = task.result
                    lat = result.latitude
                    lng = result.longitude
                    LocationHelper.getAddressFromLatLng(
                        mContext,
                        lat,
                        lng,
                        object : GetAddressListener {
                            override fun onGetAddress(
                                mContext: Context,
                                location: String,
                                lat: Double,
                                lng: Double
                            ) {
                                binding.locationProgress.visibility = View.GONE
                                binding.edtLocation.error = null
                                binding.edtLocation.text =
                                    Editable.Factory.getInstance().newEditable(location)
                            }

                        },
                        LocaleManager.getLocale(mContext.resources)
                    )
                } else {
                    binding.locationProgress.visibility = View.GONE
                    val exception = task.exception
                    Timber.tag(TAG).e("getCurrentLocation() result: %s", exception?.message)
                }
            }
        }
    }

    override fun onNetworkStateChanged(isConnected: Boolean) {
        AppUtils.showNoInternetSnack(
            this@TaskerSignupActivity,
            binding.parentLay,
            isConnected
        )
    }

    override fun onClick(view: View?) {
        when (view?.id) {
            R.id.edtMobile -> {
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
                        .setTheme(R.style.OTPTheme)
                        .build(),
                    SignupActivity.MOBILE_SIGN_IN
                )
            }
            R.id.txtUserType, R.id.btnUserType -> {
                val intent: Intent = Intent(mContext, LoginActivity::class.java)
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                intent.putExtra(Constants.TAG_FROM, Constants.TAG_USER)
                startActivity(intent)
            }
            R.id.edtLocation -> {
                checkLocation()
            }
            R.id.btnGoogle -> {

            }
            R.id.btnSignup -> {
                validateSignup()
            }
        }
    }

    private fun validateSignup() {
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
            com.app.lexone.api.AdminData.LIVE_TRACKING && TextUtils.isEmpty(binding.edtLocation.text) -> {
                binding.edtLocation.error = getString(R.string.select_your_location)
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
                binding.edtPassword.error =
                    getString(R.string.password_minimum_characters)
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
                verifyCedulaThenSignup()
            }
        }
    }

    /** Every lawyer account needs a cédula verified for the exact name being registered. */
    private fun verifyCedulaThenSignup() {
        val name = binding.edtName.text.toString().trim()
        if (!cedulaToken.isNullOrEmpty() && cedulaName == name) {
            callSignup()
            return
        }
        cedulaToken = null
        cedulaLauncher.launch(CedulaVerificationActivity.intent(this, name, useWebApi = false))
    }

    private fun callSignup() {
        val token = cedulaToken ?: return
        if (NetworkStatus.isConnected) {
            showLoading()
            val requestMap = HashMap<String, String>()
            requestMap["cedula_token"] = token
            requestMap[Constants.TAG_NAME] = binding.edtName.text.toString()
            requestMap[Constants.TAG_EMAIL] = binding.edtEmail.text.toString()
            
            if (com.app.lexone.api.AdminData.LIVE_TRACKING) {
                requestMap[Constants.TAG_LOCATION] = binding.edtLocation.text.toString()
                requestMap[Constants.TAG_LAT] = lat.toString()
                requestMap[Constants.TAG_LON] = lng.toString()
            } else {
                requestMap[Constants.TAG_LOCATION] = Constants.PLACEHOLDER_OFFICE_ADDRESS
                requestMap[Constants.TAG_LAT] = Constants.PLACEHOLDER_OFFICE_LAT
                requestMap[Constants.TAG_LON] = Constants.PLACEHOLDER_OFFICE_LON
            }

            requestMap[Constants.TAG_MOBILE] =
                AppUtils.getApiPhoneNumber(binding.edtMobile.text.toString())
            requestMap[Constants.TAG_PASSWORD] = binding.edtPassword.text.toString()
            requestMap[Constants.TAG_DEVICE_TOKEN] =
                AppPref.getString(Constants.TAG_DEVICE_TOKEN, "").toString()
            requestMap[Constants.TAG_DEVICE_MODE] = Constants.ANDROID
            requestMap[Constants.TAG_DEVICE_PLATFORM] = Constants.TAG_ANDROID
            requestMap[Constants.TAG_LANGUAGE_TYPE] =
                LocaleManager.getLanguageCode(mContext).toString()
            Timber.tag(TAG).d("callSignup: %s", Gson().toJson(requestMap))
            val call = apiInterface.taskerSignUp(requestMap)
            call.enqueue(object : Callback<ProfileResponse> {
                override fun onResponse(
                    call: Call<ProfileResponse>,
                    response: Response<ProfileResponse>
                ) {
                    hideLoading()
                    if (response.isSuccessful) {
                        val profileResponse: ProfileResponse? = response.body()
                        if (profileResponse?.statusCode == ApiConstants.OK) {
                            PrefUtils.save(
                                Constants.TAG_USER_TYPE,
                                Constants.TAG_TASKER
                            )
                            PrefUtils.save(
                                Constants.TAG_USER_ID,
                                profileResponse.userId
                            )
                            PrefUtils.save(Constants.TAG_NAME, profileResponse.name)
                            PrefUtils.save(Constants.TAG_EMAIL, profileResponse.email)
                            PrefUtils.save(
                                Constants.TAG_MOBILE,
                                if (profileResponse.mobile != null) profileResponse.mobile.toString() else ""
                            )
                            PrefUtils.save(
                                Constants.TAG_LOCATION,
                                profileResponse.location
                            )
                            PrefUtils.save(
                                ApiConstants.TAG_AUTHORIZATION,
                                profileResponse.accessToken
                            )
                            PrefUtils.save(Constants.TAG_RATING, profileResponse.rating)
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
                            PrefUtils.save(Constants.TAG_PROFILE_VERIFIED, false)
                            PrefUtils.save(Constants.TAG_PAYMENT_VERIFIED, false)
                            PrefUtils.save(Constants.TAG_WORK_MODE, false)
                            GetSet.setUserId(
                                PrefUtils.getString(Constants.TAG_USER_ID, "")
                                    .toString()
                            )
                            GetSet.setName(
                                PrefUtils.getString(Constants.TAG_NAME, "").toString()
                            )
                            GetSet.setEmail(
                                PrefUtils.getString(Constants.TAG_EMAIL, "").toString()
                            )
                            GetSet.setMobile(
                                PrefUtils.getString(Constants.TAG_MOBILE, "").toString()
                            )
                            GetSet.setAuthToken(
                                PrefUtils.getString(ApiConstants.TAG_AUTHORIZATION, "")
                                    .toString()
                            )

                            GetSet.setLocation(
                                PrefUtils.getString(Constants.TAG_LOCATION, "")
                                    .toString()
                            )
                            GetSet.setRating(
                                PrefUtils.getFloat(
                                    Constants.TAG_RATING,
                                    0F
                                )
                            )
                            GetSet.setLoggedIn(
                                PrefUtils.getBoolean(
                                    Constants.TAG_IS_LOGGED_IN,
                                    false
                                )
                            )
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
                            GetSet.setPlan(
                                PrefUtils.getString(
                                    Constants.TAG_PLAN,
                                    ""
                                ).toString()
                            )
                            GetSet.setWorkMode(
                                PrefUtils.getBoolean(
                                    Constants.TAG_WORK_MODE,
                                    false
                                )
                            )
                            val intent: Intent =
                                Intent(
                                    this@TaskerSignupActivity,
                                    SelectCategoryActivity::class.java
                                )
                            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK)
                            intent.putExtra(Constants.TAG_FROM, Constants.TAG_SIGNUP)
                            intent.putExtra(Constants.TAG_TYPE, Constants.TAG_ADD)
                            startActivity(intent)
                            finish()
                        } else if (profileResponse?.errorCode?.startsWith("CEDULA") == true) {
                            // expired token, name changed or cédula taken meanwhile: verify again
                            cedulaToken = null
                            AppUtils.makeToast(
                                CedulaVerificationActivity.errorText(mContext, profileResponse.errorCode)
                                    ?: profileResponse.message
                            )
                        } else if (profileResponse?.statusCode == ApiConstants.INVALID_REQUEST) {
                            /*if (profileResponse.message == ApiConstants.EMAIL_ALREADY_EXISTS) {
                                AppUtils.makeToast(getString(R.string.email_already_exists))
                            }*/
                            AppUtils.makeToast(profileResponse.message)
                        } else {
                            AppUtils.makeToast(getString(R.string.something_went_wrong))
                        }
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

    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == SignupActivity.MOBILE_SIGN_IN) {
            hideLoading()
            val response = IdpResponse.fromResultIntent(data)
            if (resultCode == Activity.RESULT_OK) {
                // Successfully signed in
                val user = FirebaseAuth.getInstance().currentUser
                binding.edtMobile.error = null
                binding.edtMobile.text =
                    Editable.Factory.getInstance()
                        .newEditable(AppUtils.getFormattedPhoneNumber(user?.phoneNumber.toString()))
                AuthUI.getInstance()
                    .signOut(this)
                    .addOnCompleteListener {}
            }
        } else if (requestCode == Constants.LOCATION_REQ_CODE) {
            if (resultCode == Activity.RESULT_OK) {
                selectedLocation = data?.getStringExtra(Constants.TAG_LOCATION)
                try {
                    if (data?.hasExtra(Constants.TAG_LAT)!!) {
                        lat = data.getDoubleExtra(Constants.TAG_LAT, 0.0)
                        lng = data.getDoubleExtra(Constants.TAG_LON, 0.0)
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
                binding.edtLocation.error = null
                binding.edtLocation.text = Editable.Factory.getInstance()
                    .newEditable(selectedLocation)
            }
        } else if (requestCode == PermissionUtils.REQUEST_CHECK_SETTINGS_GPS) {
            checkLocation()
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