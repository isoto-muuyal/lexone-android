package com.app.lexone.ui.booking

import android.annotation.SuppressLint
import android.app.Activity
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.text.TextUtils
import android.view.View
import androidx.core.content.ContextCompat
import com.firebase.ui.auth.AuthUI
import com.firebase.ui.auth.IdpResponse
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.datepicker.*
import com.google.firebase.auth.FirebaseAuth
import com.app.lexone.R
import com.app.lexone.api.ApiConstants
import com.app.lexone.api.ApiInterface
import com.app.lexone.app.BaseActivity
import com.app.lexone.databinding.ActivityMarketplaceBookingBinding
import com.app.lexone.databinding.BottomAlertDialogBinding
import com.app.lexone.helper.LocaleManager
import com.app.lexone.helper.MyDateValidator
import com.app.lexone.helper.callback.OnItemClicked
import com.app.lexone.helper.connectivity.NetworkStatus
import com.app.lexone.model.LocationType
import com.app.lexone.model.ProfileResponse
import com.app.lexone.model.ServiceResponse
import com.app.lexone.ui.DialogLoadingProgress
import com.app.lexone.ui.account.SignupActivity
import com.app.lexone.ui.location.MapsActivity
import com.app.lexone.ui.location.SelectLocationActivity
import com.app.lexone.utils.*
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.io.Serializable
import java.util.*

class MarketPlaceBookingActivity : BaseActivity(), OnItemClicked {

    companion object {
        val TAG = MarketPlaceBookingActivity::class.java.simpleName
    }

    private lateinit var binding: ActivityMarketplaceBookingBinding
    private lateinit var mContext: Context
    private lateinit var apiInterface: ApiInterface
    private var categoryId: String? = null
    private var categoryName: String? = null
    private var categoryImage: String? = null
    private var categoryType: String? = null
    private var subCategoryId: String? = null
    private var subCategoryName: String? = null
    private var subCategoryImage: String? = null
    private var serviceId: String? = null
    private var serviceName: String? = null
    private var serviceImage: String? = null
    private var servicePrice: String? = null
    private var pricingType: String? = null
    private var selectedDate: String? = null
    private var from: String? = null
    private var selectedDateInMillis: Long = 0
    private var today: Long = 0
    private var maxDate: Long = 0
    private lateinit var dialogLoading: DialogLoadingProgress
    private var locationType: String? = null
    private var locationFrom: String? = null
    private var location: String? = null
    private var destLocation: String? = null
    private var lat: Double = 0.0
    private var lng: Double = 0.0
    private var destLat: Double = 0.0
    private var destLng: Double = 0.0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMarketplaceBookingBinding.inflate(layoutInflater)
        setContentView(binding.root)
        initValues()
        initView()
    }

    private fun initValues() {
        mContext = this
        apiInterface = com.app.lexone.api.ApiClient.createService(ApiInterface::class.java)
        from = intent.getStringExtra(Constants.TAG_FROM)
        //        initMaterialDatePickerValues()
        initDatePickerValues()
        if (intent.hasExtra(Constants.TAG_CATEGORY_ID)) {
            categoryId = intent.getStringExtra(Constants.TAG_CATEGORY_ID)
            categoryName = intent.getStringExtra(Constants.TAG_CATEGORY_NAME)
            categoryImage = intent.getStringExtra(Constants.TAG_CATEGORY_IMAGE)
            categoryType = intent.getStringExtra(Constants.TAG_CATEGORY_TYPE)
            locationType = intent.getStringExtra(Constants.TAG_LOCATION_TYPE)
        }
        if (intent.hasExtra(Constants.TAG_SUBCATEGORY_ID)) {
            subCategoryId = intent.getStringExtra(Constants.TAG_SUBCATEGORY_ID)
            subCategoryName = intent.getStringExtra(Constants.TAG_SUBCATEGORY_NAME)
            subCategoryImage = intent.getStringExtra(Constants.TAG_SUBCATEGORY_IMAGE)
        }
        if (intent.hasExtra(Constants.TAG_SERVICE_ID)) {
            serviceId = intent.getStringExtra(Constants.TAG_SERVICE_ID)
            serviceName = intent.getStringExtra(Constants.TAG_SERVICE_NAME)
            serviceImage = intent.getStringExtra(Constants.TAG_SERVICE_IMAGE)
            servicePrice = intent.getStringExtra(Constants.TAG_SERVICE_PRICE)
            pricingType = intent.getStringExtra(Constants.TAG_PRICING_TYPE)
        }
    }

    private fun initMaterialDatePickerValues() {
        val calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        calendar.timeInMillis = MaterialDatePicker.todayInUtcMilliseconds()
        /*Add one day from the current date*/
        //calendar.add(Calendar.DAY_OF_MONTH, 1)
        today = calendar.timeInMillis
        selectedDateInMillis = today
        /*Set end date one month from current Date*/
        calendar.add(Calendar.MONTH, 1)
        calendar.set(Calendar.HOUR, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        maxDate = calendar.timeInMillis
    }

    private fun initDatePickerValues() {
        val calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        /*Add one day from the current date*/
        //calendar.add(Calendar.DAY_OF_MONTH, 1)
        today = calendar.timeInMillis
        selectedDateInMillis = today
        selectedDate = DateUtils.getInUTCFormat(selectedDateInMillis)
        /*Set end date one month from current Date*/
        calendar.add(Calendar.MONTH, 1)
        calendar.set(Calendar.HOUR, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        maxDate = calendar.timeInMillis
    }

    @SuppressLint("SetTextI18n")
    private fun initView() {
        binding.txtCategory.text = "$categoryName - $subCategoryName - $serviceName"
        dialogLoading = DialogLoadingProgress()
        binding.toolBar.txtTitle.text = getString(R.string.booking)
        // LexOne: location wrappers are hidden in this layout. Pre-populate
        // txtLocation with the placeholder so TextUtils.isEmpty(...) passes.
        binding.txtLocation.text = Constants.PLACEHOLDER_OFFICE_ADDRESS
        if (LocaleManager.isRTL()) {
            binding.toolBar.btnBack.rotation = 180F
            binding.btnLocation.rotation = 180F
//            binding.btnDestLocation.rotation = 180F
            binding.btnHire.background =
                ContextCompat.getDrawable(mContext, R.drawable.bottom_btn_left)
            binding.btnHire.backgroundTintList =
                ContextCompat.getColorStateList(
                    this@MarketPlaceBookingActivity,
                    R.color.colorPrimary
                )
            binding.btnCancel.background =
                ContextCompat.getDrawable(mContext, R.drawable.bottom_btn_right)
            binding.btnCancel.backgroundTintList =
                ContextCompat.getColorStateList(
                    this@MarketPlaceBookingActivity,
                    R.color.colorPrimaryDark
                )
        } else {
            binding.toolBar.btnBack.rotation = 0F
            binding.btnLocation.rotation = 0F
//            binding.btnDestLocation.rotation = 0F
            binding.btnCancel.background =
                ContextCompat.getDrawable(mContext, R.drawable.bottom_btn_left)
            binding.btnCancel.backgroundTintList =
                ContextCompat.getColorStateList(
                    this@MarketPlaceBookingActivity,
                    R.color.colorPrimaryDark
                )
            binding.btnHire.background =
                ContextCompat.getDrawable(mContext, R.drawable.bottom_btn_right)
            binding.btnHire.backgroundTintList =
                ContextCompat.getColorStateList(
                    this@MarketPlaceBookingActivity,
                    R.color.colorPrimary
                )
        }
        binding.toolBar.btnBack.setOnClickListener(View.OnClickListener { onBackPressed() })
        setLocationView()
    }

    private fun setLocationView() {
        when (locationType) {
            LocationType.Remote -> {
                binding.locationLay.visibility = View.GONE
                binding.destLocationLay.visibility = View.GONE
            }
            LocationType.Transport -> {
                binding.locationLay.visibility = View.VISIBLE
                binding.destLocationLay.visibility = View.VISIBLE
                binding.labelLocation.text = getString(R.string.pickup)
                if (location != null) binding.txtLocation.text = location
//                if (destLocation != null) binding.txtDestLocation.text = destLocation
            }
            else -> { // SealedClass.LocationType.Home
                binding.locationLay.visibility = View.VISIBLE
                if (location != null) binding.txtLocation.text = location
                binding.destLocationLay.visibility = View.GONE
            }
        }
    }

    override fun onNetworkStateChanged(isConnected: Boolean) {
        AppUtils.showNoInternetSnack(this, binding.parentLay, isConnected)
    }

    fun onDateClicked(view: View) {
        //        showCalendar()
        showDatePicker()
    }

    private fun showDatePicker() {
        Locale.setDefault(Locale.US)
        val calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        val timeInMillis = DateUtils.getTimeFromUTC(selectedDate.toString())
        calendar.timeInMillis = timeInMillis
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH)
        val day = calendar.get(Calendar.DAY_OF_MONTH)

        val dpd = DatePickerDialog(
            mContext,
            DatePickerDialog.OnDateSetListener { view, year, monthOfYear, dayOfMonth ->
                binding.txtDate.error = null
                val calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
                calendar.set(year, monthOfYear, dayOfMonth, 0, 0, 0)

                //set time
                val hour = calendar.get(Calendar.HOUR_OF_DAY)
                val minute = calendar.get(Calendar.MINUTE)

                val tpd = TimePickerDialog(
                    mContext,
                    TimePickerDialog.OnTimeSetListener { view, hourOfDay, minute ->
                        calendar.set(Calendar.HOUR_OF_DAY, hourOfDay)
                        calendar.set(Calendar.MINUTE, minute)
                        calendar.set(Calendar.SECOND, 0)
                        calendar.set(Calendar.MILLISECOND, 0)

                        selectedDateInMillis = calendar.timeInMillis
                        selectedDate = DateUtils.getInUTCFormat(selectedDateInMillis)
                        binding.txtDate.text = DateUtils.getDateInUIFormat(selectedDate.toString())
                    },
                    hour,
                    minute,
                    true
                )
                tpd.show()

//                selectedDateInMillis = calendar.timeInMillis
//                selectedDate = DateUtils.getInUTCFormat(selectedDateInMillis)
//                binding.txtDate.text = DateUtils.getDateInUIFormat(selectedDate.toString())
//                Timber.tag(TAG).d("showDatePicker: %s", selectedDate)
            },
            year,
            month,
            day
        )

        dpd.setOnDismissListener {
            dpd.datePicker.resources.configuration.setLocale(
                Locale(
                    AppPref.getString(
                        Constants.TAG_LANGUAGE_CODE,
                        Constants.DEFAULT_LANGUAGE_CODE
                    ).toString()
                )
            )
        }

        dpd.datePicker.minDate = today
        dpd.datePicker.maxDate = maxDate
        dpd.datePicker.resources.configuration.setLocale(Locale.US)
        dpd.show()
    }

    override fun onItemClicked(obj: Any?, itemType: String, position: Int) {

    }

    fun onLocationClicked(view: View) {
        locationFrom = Constants.TAG_SOURCE
        if (com.app.lexone.api.AdminData.LIVE_TRACKING) {
            val intent: Intent = Intent(mContext, MapsActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            if (!TextUtils.isEmpty(binding.txtLocation.text)) {
                intent.putExtra(Constants.TAG_LOCATION, binding.txtLocation.text.toString())
                intent.putExtra(Constants.TAG_LAT, lat)
                intent.putExtra(Constants.TAG_LON, lng)
            }
            intent.putExtra(Constants.TAG_FROM, Constants.TAG_BOOKING)
            startActivityForResult(intent, Constants.LOCATION_REQ_CODE)
        } else {
            val intent: Intent = Intent(mContext, SelectLocationActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            if (!TextUtils.isEmpty(binding.txtLocation.text)) {
                intent.putExtra(Constants.TAG_LOCATION, binding.txtLocation.text.toString())
            }
            startActivityForResult(intent, Constants.LOCATION_REQ_CODE)
        }
    }

    fun onDestLocationClicked(view: View) {
        locationFrom = Constants.TAG_DESTINATION
        if (com.app.lexone.api.AdminData.LIVE_TRACKING) {
            val intent: Intent = Intent(mContext, MapsActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
//            if (!TextUtils.isEmpty(binding.txtDestLocation.text)) {
//                intent.putExtra(Constants.TAG_LOCATION, binding.txtDestLocation.text.toString())
//                intent.putExtra(Constants.TAG_LAT, destLat)
//                intent.putExtra(Constants.TAG_LON, destLng)
//            }
            intent.putExtra(Constants.TAG_FROM, Constants.TAG_BOOKING)
            startActivityForResult(intent, Constants.LOCATION_REQ_CODE)
        } else {
            val intent: Intent = Intent(mContext, SelectLocationActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
//            if (!TextUtils.isEmpty(binding.txtDestLocation.text)) {
//                intent.putExtra(Constants.TAG_LOCATION, binding.txtDestLocation.text.toString())
//            }
            startActivityForResult(intent, Constants.LOCATION_REQ_CODE)
        }
    }

    fun onAddClicked(view: View) {
        binding.btnMinus.setColorFilter(
            ContextCompat.getColor(
                this,
                R.color.colorActive
            )
        )
        if (binding.txtQuantity.text.toString().toInt() < com.app.lexone.api.AdminData.userServiceLimit) {
            binding.txtQuantity.text = (binding.txtQuantity.text.toString().toInt() + 1).toString()
            if (binding.txtQuantity.text.toString().toInt() == com.app.lexone.api.AdminData.userServiceLimit) {
                binding.btnAdd.setColorFilter(
                    ContextCompat.getColor(
                        this,
                        R.color.colorInActive
                    )
                )
            } else {
                binding.btnAdd.setColorFilter(
                    ContextCompat.getColor(
                        this,
                        R.color.colorPrimary
                    )
                )
            }
        } else {
            AppUtils.makeToast(getString(R.string.maximum_limit_exceeds))
        }
    }

    fun onMinusClicked(view: View) {
        binding.btnAdd.setColorFilter(
            ContextCompat.getColor(
                this,
                R.color.colorActive
            )
        )
        if (binding.txtQuantity.text.toString().toInt() > 1) {
            binding.txtQuantity.text = (binding.txtQuantity.text.toString().toInt() - 1).toString()
            if (binding.txtQuantity.text.toString().toInt() == 1) {
                binding.btnMinus.setColorFilter(
                    ContextCompat.getColor(
                        this,
                        R.color.colorInActive
                    )
                )
            } else {
                binding.btnMinus.setColorFilter(
                    ContextCompat.getColor(
                        this,
                        R.color.colorPrimary
                    )
                )
            }
        }
    }

    fun onCancelClicked(view: View) {
        finish()
    }

    private fun validateLocation(): Boolean {
        when (locationType) {
            LocationType.Remote -> {
                return true
            }
            LocationType.Transport -> {
                return when {
                    TextUtils.isEmpty(binding.txtLocation.text) -> {
                        binding.txtLocation.error = getString(R.string.select_pickup_location)
                        binding.scrollView.scrollTo(0, binding.txtLocation.y.toInt())
                        false
                    }
//                    TextUtils.isEmpty(binding.txtDestLocation.text) -> {
//                        binding.txtLocation.error = null
////                        binding.txtDestLocation.error = getString(R.string.select_drop_location)
//                        binding.scrollView.scrollTo(0, binding.txtDestLocation.y.toInt())
//                        false
//                    }
//                    com.app.tudoayuda.api.AdminData.LIVE_TRACKING -> {
//                        val distance = getDistance()
//                        return when {
//                            !distance.isNullOrEmpty() && distance == LocationHelper.TAG_ZERO_RESULTS -> {
//                                AppUtils.makeToast(mContext.getString(R.string.service_distance_exceeded))
//                                false
//                            }
////                            !distance.isNullOrEmpty() && distance.toDouble() == 0.0 -> {
////                                AppUtils.makeToast(getString(R.string.pickup_drop_cant_be_same))
////                                false
////                            }
//                            !distance.isNullOrEmpty() && (distance.toDouble() / 1000) > com.app.tudoayuda.api.AdminData.maxRideDistance -> {
//                                AppUtils.makeToast(mContext.getString(R.string.service_distance_exceeded))
//                                false
//                            }
//                            else -> {
//                                true
//                            }
//                        }
//                    }
                    else -> {
//                        binding.txtDestLocation.error = null
                        true
                    }
                }
            }
            else -> {
                return if (TextUtils.isEmpty(binding.txtLocation.text)) {
                    binding.txtLocation.error = getString(R.string.select_your_location)
                    binding.scrollView.scrollTo(0, binding.txtLocation.y.toInt())
                    false
                } else {
                    binding.txtLocation.error = null
                    true
                }
            }
        }
    }

    fun onBookNowClicked(view: View) {
        when {
            TextUtils.isEmpty(binding.txtDate.text) -> {
                binding.txtDate.error = getString(R.string.select_date)
                binding.scrollView.scrollTo(0, binding.txtDate.y.toInt())
            }
            !validateLocation() -> {

            }
            TextUtils.isEmpty(binding.edtDescription.text.toString().trim()) -> {
                binding.scrollView.scrollTo(0, binding.edtDescription.y.toInt())
                AppUtils.makeToast(getString(R.string.enter_the_details_of_your_task))
            }
            PrefUtils.getString(Constants.TAG_MOBILE, "").toString().isEmpty() -> {
                showMobileAlertDialog(
                    getString(R.string.alert),
                    getString(R.string.mobile_number_mandatory_for_booking)
                )
            }
            else -> {
                goToHireList()
            }
        }
    }

    private fun goToHireList() {
        val intent = Intent(this, HireListActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        intent.putExtra(Constants.TAG_FROM, Constants.TAG_SERVICE)
        intent.putExtra(Constants.TAG_CATEGORY_ID, categoryId)
        intent.putExtra(Constants.TAG_CATEGORY_NAME, categoryName)
        intent.putExtra(Constants.TAG_CATEGORY_IMAGE, categoryImage)
        intent.putExtra(Constants.TAG_CATEGORY_TYPE, categoryType)
        intent.putExtra(Constants.TAG_SUBCATEGORY_ID, subCategoryId)
        intent.putExtra(Constants.TAG_SUBCATEGORY_NAME, subCategoryName)
        intent.putExtra(Constants.TAG_SUBCATEGORY_IMAGE, subCategoryImage)
        intent.putExtra(Constants.TAG_LOCATION_TYPE, locationType.toString())
        when (locationType) {
            LocationType.Home -> {
                intent.putExtra(Constants.TAG_LOCATION, binding.txtLocation.text.toString())
                if (com.app.lexone.api.AdminData.LIVE_TRACKING) {
                    intent.putExtra(Constants.TAG_LAT, lat)
                    intent.putExtra(Constants.TAG_LON, lng)
                }
            }
            LocationType.Transport -> {
                intent.putExtra(Constants.TAG_LOCATION, binding.txtLocation.text.toString())
//                intent.putExtra(
//                    Constants.TAG_DEST_LOCATION,
////                    binding.txtDestLocation.text.toString()
//                )
                if (com.app.lexone.api.AdminData.LIVE_TRACKING) {
                    intent.putExtra(Constants.TAG_LAT, lat)
                    intent.putExtra(Constants.TAG_LON, lng)
                    intent.putExtra(Constants.TAG_DEST_LAT, destLat)
                    intent.putExtra(Constants.TAG_DEST_LON, destLng)
                }
            }
            else -> {

            }
        }
        intent.putExtra(Constants.TAG_DATE, selectedDate)
        intent.putExtra(Constants.TAG_DESCRIPTION, binding.edtDescription.text.toString())
        var service: ServiceResponse.Service = ServiceResponse.Service(
            serviceId.toString(),
            serviceName.toString(),
            serviceImage.toString(),
            "",
            pricingType.toString(),
            "",
            subCategoryId.toString(),
            subCategoryName.toString(),
            subCategoryName.toString(),
            false,
            "",
            "",
            binding.txtQuantity.text.toString(),
            "", false
        )
        intent.putExtra(Constants.TAG_SERVICE, service as Serializable)
        startActivity(intent)
    }

    private fun showMobileAlertDialog(title: String, message: String) {
        val dialogBinding = BottomAlertDialogBinding.inflate(layoutInflater)
        val alertDialog = BottomSheetDialog(this, R.style.BottomSheetDialog)
        alertDialog.setContentView(dialogBinding.root)
        dialogBinding.txtTitle.text = title
        dialogBinding.txtMessage.text = message
        dialogBinding.btnYes.text = getString(R.string.yes)
        dialogBinding.btnCancel.text = getString(R.string.no)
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
            alertDialog.dismiss()
        })

        dialogBinding.btnYes.setOnClickListener(View.OnClickListener {
            alertDialog.dismiss()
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
        })

        alertDialog.setOnShowListener { dialogInterface ->
            val dialog = dialogInterface as BottomSheetDialog
            val bottomSheet = dialog.findViewById<View>(R.id.design_bottom_sheet)
            if (bottomSheet != null) {
                BottomSheetBehavior.from(bottomSheet).state =
                    BottomSheetBehavior.STATE_EXPANDED
                BottomSheetBehavior.from(bottomSheet).skipCollapsed = true
                BottomSheetBehavior.from(bottomSheet).isHideable = true
            }
        }

        alertDialog.setOnDismissListener { dialogInterface ->
            val dialog = dialogInterface as BottomSheetDialog
            val bottomSheet = dialog.findViewById<View>(R.id.design_bottom_sheet)
            if (bottomSheet != null) {
                BottomSheetBehavior.from(bottomSheet).state =
                    BottomSheetBehavior.STATE_COLLAPSED
                BottomSheetBehavior.from(bottomSheet).skipCollapsed = true
                BottomSheetBehavior.from(bottomSheet).isHideable = true
            }
        }

        if (!alertDialog.isShowing) alertDialog.show()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == Constants.LOCATION_REQ_CODE) {
            if (resultCode == Activity.RESULT_OK) {
                if (com.app.lexone.api.AdminData.LIVE_TRACKING) {
                    if (data != null && locationFrom == Constants.TAG_SOURCE) {
                        location = data.getStringExtra(Constants.TAG_LOCATION)
                        lat = data.getDoubleExtra(Constants.TAG_LAT, 0.0)
                        lng = data.getDoubleExtra(Constants.TAG_LON, 0.0)
                        binding.txtLocation.error = null
                        binding.txtLocation.text = location
                        locationFrom = null
                    } else if (data != null && locationFrom == Constants.TAG_DESTINATION) {
                        destLocation = data.getStringExtra(Constants.TAG_LOCATION)
                        destLat = data.getDoubleExtra(Constants.TAG_LAT, 0.0)
                        destLng = data.getDoubleExtra(Constants.TAG_LON, 0.0)
//                        binding.txtDestLocation.error = null
//                        binding.txtDestLocation.text = destLocation
                        locationFrom = null
                    }
                } else {
                    if (data != null && locationFrom == Constants.TAG_SOURCE) {
                        location = data.getStringExtra(Constants.TAG_LOCATION)
                        binding.txtLocation.error = null
                        binding.txtLocation.text = location
                        locationFrom = null
                    }
//                    else if (data != null && locationFrom == Constants.TAG_DESTINATION) {
//                        destLocation = data.getStringExtra(Constants.TAG_LOCATION)
//                        binding.txtDestLocation.error = null
//                        binding.txtDestLocation.text = destLocation
//                        locationFrom = null
//                    }
                }
            } else {
                locationFrom = null
            }
        } else if (requestCode == SignupActivity.MOBILE_SIGN_IN) {
            val response = IdpResponse.fromResultIntent(data)
            if (resultCode == Activity.RESULT_OK) {
                // Successfully signed in
                val user = FirebaseAuth.getInstance().currentUser
                updateMobileNumber(user?.phoneNumber.toString())
                AuthUI.getInstance()
                    .signOut(this)
                    .addOnCompleteListener {}
            }
        }
    }

    private fun updateMobileNumber(mobileNumber: String) {
        if (NetworkStatus.isConnected) {
            showLoading()
            val requestMap: HashMap<String, String> = HashMap()
            requestMap[Constants.TAG_USER_ID] = GetSet.getUserId()
            requestMap[Constants.TAG_MOBILE] = AppUtils.getApiPhoneNumber(mobileNumber)
            val call: Call<ProfileResponse> = apiInterface.userProfile(requestMap)

            call.enqueue(object : Callback<ProfileResponse> {
                override fun onResponse(
                    call: Call<ProfileResponse>,
                    response: Response<ProfileResponse>
                ) {
                    if (response.isSuccessful) {
                        hideLoading()
                        val profileResponse: ProfileResponse? = response.body()
                        when (profileResponse?.statusCode) {
                            ApiConstants.OK -> {
                                PrefUtils.save(
                                    Constants.TAG_MOBILE,
                                    if (profileResponse.mobile != null) profileResponse.mobile.toString() else ""
                                )
                                GetSet.setMobile(
                                    PrefUtils.getString(Constants.TAG_MOBILE, "").toString()
                                )
                                goToHireList()
                            }
                            ApiConstants.UNAUTHORIZED -> {
                                AppUtils.makeToast(profileResponse.message)
                                GetSet.logout(this@MarketPlaceBookingActivity)
                            }
                            else -> {

                            }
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
            AppUtils.showNoInternetSnack(this@MarketPlaceBookingActivity, binding.parentLay, false)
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

    private fun getClearedUtc(): Calendar {
        val utc: Calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        utc.clear()
        return utc
    }

    private fun showCalendar() {
        //Date Picker
        val builder = MaterialDatePicker.Builder.datePicker()
        val constraints = CalendarConstraints.Builder()
        constraints.setStart(today)
        val listValidators = ArrayList<CalendarConstraints.DateValidator>()
        val dateValidatorMin: CalendarConstraints.DateValidator =
            DateValidatorPointForward.from(today)
        val dateValidatorMax: CalendarConstraints.DateValidator =
            DateValidatorPointBackward.before(maxDate)
        listValidators.add(MyDateValidator(today))
        listValidators.add(dateValidatorMin)
        listValidators.add(dateValidatorMax)
        val validators = CompositeDateValidator.allOf(listValidators)
        constraints.setValidator(validators)
        builder.setCalendarConstraints(constraints.build())
        builder.setSelection(selectedDateInMillis)
        val picker = builder.build()
        picker.show(supportFragmentManager, picker.toString())
        picker.addOnCancelListener {

        }
        picker.addOnNegativeButtonClickListener {

        }
        picker.addOnPositiveButtonClickListener {
            selectedDate = DateUtils.getInUTCFormat(it)
            selectedDateInMillis = it
            binding.txtDate.error = null
            binding.txtDate.text = DateUtils.getDateInUIFormat(it)
        }
    }

}