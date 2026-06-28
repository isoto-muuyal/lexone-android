package com.app.lexone.ui.needs

import android.app.Activity
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.InputFilter
import android.text.TextUtils
import android.view.View
import androidx.core.content.ContextCompat
import com.firebase.ui.auth.AuthUI
import com.firebase.ui.auth.IdpResponse
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.datepicker.*
import com.google.android.material.datepicker.CalendarConstraints.DateValidator
import com.google.firebase.auth.FirebaseAuth
import com.google.gson.Gson
import com.app.lexone.R
import com.app.lexone.api.ApiConstants
import com.app.lexone.api.ApiInterface
import com.app.lexone.app.BaseActivity
import com.app.lexone.databinding.ActivityPostNeedBinding
import com.app.lexone.databinding.BottomAlertDialogBinding
import com.app.lexone.helper.LocaleManager
import com.app.lexone.helper.MyDateValidator
import com.app.lexone.helper.connectivity.NetworkStatus
import com.app.lexone.model.BookingStatus
import com.app.lexone.model.LocationType
import com.app.lexone.model.PostNeedResponse
import com.app.lexone.model.ProfileResponse
import com.app.lexone.ui.DialogLoadingProgress
import com.app.lexone.ui.account.SignupActivity
import com.app.lexone.ui.booking.ProfessionalBookingActivity
import com.app.lexone.ui.location.MapsActivity
import com.app.lexone.ui.location.SelectLocationActivity
import com.app.lexone.ui.taskerservices.SelectCategoryActivity
import com.app.lexone.utils.*
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import timber.log.Timber
import java.util.*
import kotlin.collections.HashMap


class PostNeedActivity : BaseActivity(), View.OnClickListener {
    companion object {
        val TAG = PostNeedActivity::class.java.simpleName
    }

    private lateinit var binding: ActivityPostNeedBinding
    private lateinit var mContext: Context
    private lateinit var apiInterface: ApiInterface
    private var from: String? = null
    private var needs: PostNeedResponse? = null
    private var categoryId: String? = null
    private var subCategoryId: String? = null
    private var serviceId: String? = null
    private var location: String? = null
//    private var destLocation: String? = null
    private var locationType: String? = null
    private var locationFrom: String? = null
    private var lat: Double = 0.0
    private var lng: Double = 0.0
//    private var destLat: Double = 0.0
//    private var destLng: Double = 0.0
    private var selectedDate: String? = null
    private var selectedDateInMillis: Long = 0
    private var today: Long = 0
    private var maxDate: Long = 0
    private lateinit var dialogLoading: DialogLoadingProgress

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPostNeedBinding.inflate(layoutInflater)
        setContentView(binding.root)
        initValues()
        initView()
        AppUtils.initAd(binding.adLay.adView)
    }

    private fun initValues() {
        mContext = this
        apiInterface = com.app.lexone.api.ApiClient.createService(ApiInterface::class.java)
//        initMaterialDatePickerValues()
        initDatePickerValues()
        if (intent.hasExtra(Constants.TAG_FROM)) {
            from = intent.getStringExtra(Constants.TAG_FROM)
            if (intent.getStringExtra(Constants.TAG_FROM) == Constants.TAG_EDIT) {
                needs = intent.getSerializableExtra(Constants.TAG_DATA) as PostNeedResponse
                categoryId = needs?.categoryId
                subCategoryId = needs?.subCategoryId
                serviceId = needs?.serviceId
                selectedDate = needs?.date
                locationType = needs?.locationType
            }
        }
    }

    private fun initMaterialDatePickerValues() {
        val calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        calendar.timeInMillis = MaterialDatePicker.todayInUtcMilliseconds()
        /*Add one day from the current date*/
        calendar.add(Calendar.DAY_OF_MONTH, 0)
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
        // Disabling adding one day since it's not restricted any more
        calendar.add(Calendar.DAY_OF_MONTH, 0)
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

    private fun initView() {
        dialogLoading = DialogLoadingProgress()
        // LexOne: the location wrappers in this layout are hidden — the user
        // never enters an address. Pre-populate the (hidden) txtLocation with
        // the placeholder so the existing TextUtils.isEmpty(...) validations
        // pass without backend changes. See Constants.PLACEHOLDER_OFFICE_ADDRESS.
        binding.txtLocation.text = Constants.PLACEHOLDER_OFFICE_ADDRESS
        if (LocaleManager.isRTL()) {
            binding.toolBar.btnBack.rotation = 180F
            binding.btnLocation.rotation = 180F
//            binding.btnDestLocation.rotation = 180F
            binding.btnCategory.rotation = 180F
            binding.btnPost.background =
                ContextCompat.getDrawable(mContext, R.drawable.bottom_btn_left)
            binding.btnPost.backgroundTintList =
                ContextCompat.getColorStateList(
                    this@PostNeedActivity,
                    R.color.colorPrimary
                )
            binding.btnCancel.background =
                ContextCompat.getDrawable(mContext, R.drawable.bottom_btn_right)
            binding.btnCancel.backgroundTintList =
                ContextCompat.getColorStateList(
                    this@PostNeedActivity,
                    R.color.colorPrimaryDark
                )
        } else {
            binding.toolBar.btnBack.rotation = 0F
            binding.btnLocation.rotation = 0F
//            binding.btnDestLocation.rotation = 0F
            binding.btnCategory.rotation = 0F
            binding.btnCancel.background =
                ContextCompat.getDrawable(mContext, R.drawable.bottom_btn_left)
            binding.btnCancel.backgroundTintList =
                ContextCompat.getColorStateList(
                    this@PostNeedActivity,
                    R.color.colorPrimaryDark
                )
            binding.btnPost.background =
                ContextCompat.getDrawable(mContext, R.drawable.bottom_btn_right)
            binding.btnPost.backgroundTintList =
                ContextCompat.getColorStateList(
                    this@PostNeedActivity,
                    R.color.colorPrimary
                )
        }
        binding.locationLay.visibility = View.GONE
        binding.destLocationLay.visibility = View.GONE

        binding.toolBar.btnBack.setOnClickListener(View.OnClickListener { onBackPressed() })
        binding.toolBar.txtTitle.text = getString(R.string.post_your_needs)
        binding.txtCurrency.text = com.app.lexone.api.AdminData.currencyCode + "-" + com.app.lexone.api.AdminData.currencySymbol
        binding.edtPrice.hint = Editable.Factory.getInstance()
            .newEditable(getString(R.string.minimum) + " (" + com.app.lexone.api.AdminData.currencySymbol + com.app.lexone.api.AdminData.minimumPaymentPrice + ")")
        binding.edtPrice.filters = arrayOf<InputFilter>(
            AppUtils.DecimalDigitsInputFilter(com.app.lexone.api.AdminData.beforeDecimal, com.app.lexone.api.AdminData.afterDecimal)
        )
        if (from != null && from == Constants.TAG_EDIT) {
            binding.btnPost.text = getString(R.string.post)
            binding.btnCancel.text = getString(R.string.delete)
            binding.txtSelectCategory.text = getString(R.string.service)
            binding.btnCategory.visibility = View.GONE
            setNeeds(needs)
        } else {
            binding.btnPost.text = getString(R.string.post)
            binding.btnCancel.text = getString(R.string.cancel)
        }
        binding.categoryLay.setOnClickListener(this)
        binding.btnCategory.setOnClickListener(this)
        binding.dateLay.setOnClickListener(this)
        binding.btnDate.setOnClickListener(this)
        binding.locationLay.setOnClickListener(this)
        binding.txtLocation.setOnClickListener(this)
        binding.btnLocation.setOnClickListener(this)
        binding.destLocationLay.setOnClickListener(this)
//        binding.txtDestLocation.setOnClickListener(this)
//        binding.btnDestLocation.setOnClickListener(this)
        binding.btnCancel.setOnClickListener(this)
        binding.btnPost.setOnClickListener(this)
    }

    private fun setNeeds(needs: PostNeedResponse?) {
        binding.txtCategory.text = needs?.serviceName
        binding.txtDate.text = DateUtils.getDateInUIFormat(needs?.date.toString())
        binding.txtLocation.text = needs?.location
        binding.edtName.text = Editable.Factory.getInstance().newEditable(needs?.name)
        binding.edtPrice.text = Editable.Factory.getInstance().newEditable(needs?.bookingPrice)
        binding.edtDescription.text = Editable.Factory.getInstance().newEditable(needs?.description)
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
//                binding.labelDestLocation.text = getString(R.string.drop)
                location = needs?.location
//                destLocation = needs?.destLocation
                if (location != null) binding.txtLocation.text = location
//                if (destLocation != null) binding.txtDestLocation.text = destLocation
                try {
                    lat = needs?.lat!!
                    lng = needs?.lng!!
//                    destLat = needs?.destLat!!
//                    destLng = needs?.destLng!!
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            else -> { // SealedClass.LocationType.Home
                binding.locationLay.visibility = View.VISIBLE
                location = needs?.location
                try {
                    lat = needs?.lat!!
                    lng = needs?.lng!!
                } catch (e: Exception) {
                    e.printStackTrace()
                }
                if (location != null) binding.txtLocation.text = location
//                binding.destLocationLay.visibility = View.GONE
            }
        }
    }

    override fun onNetworkStateChanged(isConnected: Boolean) {
        AppUtils.showNoInternetSnack(this, binding.parentLay, isConnected)
    }

    override fun onClick(v: View?) {
        when (v?.id) {
            R.id.categoryLay, R.id.btnCategory -> {
                onCategoryClicked()
            }
            R.id.dateLay, R.id.btnDate -> {
//                showCalendar()
                showDatePicker()
            }
            R.id.locationLay, R.id.btnLocation, R.id.txtLocation -> {
                onLocationClicked()
            }
//            R.id.destLocationLay, R.id.btnDestLocation, R.id.txtDestLocation -> {
//                onDestLocationClicked()
//            }
            R.id.btnCancel -> {
                onCancelClicked()
            }
            R.id.btnPost -> {
                onPostClicked()
            }
        }
    }

    fun onCategoryClicked() {
        if (from == null || from != Constants.TAG_EDIT) {
            val intent: Intent = Intent(this, SelectCategoryActivity::class.java)
            intent.putExtra(Constants.TAG_FROM, Constants.TAG_NEED);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
            startActivityForResult(intent, Constants.POST_NEED_REQ_CODE)
        }
    }

    private fun showCalendar() {
        //Date Picker
        val builder = MaterialDatePicker.Builder.datePicker()
        val constraints = CalendarConstraints.Builder()
        constraints.setStart(today)
        val listValidators = ArrayList<DateValidator>()
        val dateValidatorMin: DateValidator = DateValidatorPointForward.from(today)
        val dateValidatorMax: DateValidator = DateValidatorPointBackward.before(maxDate)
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
            binding.txtDate.error = null
            binding.txtDate.text = DateUtils.getDateInUIFormat(it)
            selectedDateInMillis = it
            selectedDate = DateUtils.getInUTCFormat(it)
        }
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

    fun onLocationClicked() {
        locationFrom = Constants.TAG_SOURCE
        if (com.app.lexone.api.AdminData.LIVE_TRACKING) {
            val intent: Intent = Intent(mContext, MapsActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            intent.putExtra(Constants.TAG_FROM, Constants.TAG_NEED)
            if (!location.isNullOrEmpty()) {
                intent.putExtra(Constants.TAG_LOCATION, location.toString().toLowerCase())
                intent.putExtra(Constants.TAG_LAT, lat)
                intent.putExtra(Constants.TAG_LON, lng)
            }
            intent.putExtra(Constants.TAG_FROM, Constants.TAG_BOOKING)
            startActivityForResult(intent, Constants.LOCATION_REQ_CODE)
        } else {
            val intent: Intent = Intent(mContext, SelectLocationActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            intent.putExtra(Constants.TAG_FROM, Constants.TAG_NEED)
            if (!location.isNullOrEmpty()) {
                intent.putExtra(Constants.TAG_LOCATION, location.toString().toLowerCase())
            }
            startActivityForResult(intent, Constants.LOCATION_REQ_CODE)
        }
    }

//    fun onDestLocationClicked() {
//        locationFrom = Constants.TAG_DESTINATION
//        if (com.app.tudoayuda.api.AdminData.LIVE_TRACKING) {
//            val intent: Intent = Intent(mContext, MapsActivity::class.java)
//            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
//            intent.putExtra(Constants.TAG_FROM, Constants.TAG_NEED)
//            if (!destLocation.isNullOrEmpty()) {
//                intent.putExtra(Constants.TAG_LOCATION, destLocation.toString().toLowerCase())
//            }
//            intent.putExtra(Constants.TAG_LAT, destLat)
//            intent.putExtra(Constants.TAG_LON, destLng)
//            intent.putExtra(Constants.TAG_FROM, Constants.TAG_BOOKING)
//            startActivityForResult(intent, Constants.LOCATION_REQ_CODE)
//        } else {
//            val intent: Intent = Intent(mContext, SelectLocationActivity::class.java)
//            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
//            intent.putExtra(Constants.TAG_FROM, Constants.TAG_NEED)
//            if (!destLocation.isNullOrEmpty()) {
//                intent.putExtra(Constants.TAG_LOCATION, destLocation.toString().toLowerCase())
//            }
//            startActivityForResult(intent, Constants.LOCATION_REQ_CODE)
//        }
//    }

    fun onPostClicked() {
        when {
            binding.edtName.text.toString().trim().isEmpty() -> {
                binding.edtName.error = getString(R.string.enter_your_need)
                binding.scrollView.scrollTo(0, binding.edtName.y.toInt())
            }
            binding.txtCategory.text.toString().isEmpty() -> {
                AppUtils.makeToast(getString(R.string.select_your_service))
                binding.scrollView.scrollTo(0, binding.txtCategory.y.toInt())
                binding.txtCategory.error = getString(R.string.select_your_service)
            }
            binding.txtDate.text.toString().isEmpty() -> {
                AppUtils.makeToast(getString(R.string.select_date))
                binding.scrollView.scrollTo(0, binding.txtDate.y.toInt())
                binding.txtDate.error = getString(R.string.select_date)
            }

//            !validateLocation() -> {
//
//            }
            binding.edtPrice.text.toString().isEmpty() -> {
                binding.scrollView.scrollTo(0, binding.edtPrice.y.toInt())
                binding.edtPrice.error = getString(R.string.enter_your_price)
                AppUtils.makeToast(getString(R.string.enter_your_price))
            }
            binding.edtPrice.text.toString()
                .toDouble() < com.app.lexone.api.AdminData.minimumPaymentPrice.toDouble() -> {
                binding.scrollView.scrollTo(0, binding.edtPrice.y.toInt())
                binding.edtPrice.error = String.format(
                    getString(R.string.price_should_not_be_less_than),
                    com.app.lexone.api.AdminData.currencySymbol + AppUtils.getNumberFormat()
                        ?.format(com.app.lexone.api.AdminData.minimumPaymentPrice)
                )
            }
            binding.edtDescription.text.toString().trim().isEmpty() -> {
                binding.scrollView.scrollTo(0, binding.edtDescription.y.toInt())
                AppUtils.makeToast(getString(R.string.enter_your_task_details))
            }
            PrefUtils.getString(Constants.TAG_MOBILE, "").toString().isEmpty() -> {
                showMobileAlertDialog(
                    getString(R.string.alert),
                    getString(R.string.mobile_number_mandatory_for_booking)
                )
            }
            else -> {
                postNeed()
            }
        }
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
                    com.app.lexone.api.AdminData.LIVE_TRACKING -> {
//                        val distance = getDistance()
                        return true
//                        return when {
////                            !distance.isNullOrEmpty() && distance == LocationHelper.TAG_ZERO_RESULTS -> {
////                                AppUtils.makeToast(mContext.getString(R.string.service_distance_exceeded))
////                                false
////                            }
////                            !distance.isNullOrEmpty() && distance.toDouble() == 0.0 -> {
////                                AppUtils.makeToast(getString(R.string.pickup_drop_cant_be_same))
////                                false
////                            }
////                            !distance.isNullOrEmpty() && (distance.toDouble() / 1000) > com.app.tudoayuda.api.AdminData.maxRideDistance -> {
////                                AppUtils.makeToast(mContext.getString(R.string.service_distance_exceeded))
////                                false
////                            }
////                            else -> {
////                                true
////                            }
//                        }
                    }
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

//    private fun getDistance(): String {
//        val result: Deferred<String> = GlobalScope.async {
//            LocationHelper.getDistanceBetweenLatLang(
//                mContext,
//                LatLng(lat, lng),
//                LatLng(destLat, destLng)
//            )
//        }
//        var differenceKm = ""
//        runBlocking {
//            val distanceValue = result.await()
//            differenceKm = when {
//                distanceValue.isNullOrEmpty() -> {
//                    (0.0).toString()
//                }
//                distanceValue == LocationHelper.TAG_ZERO_RESULTS -> {
//                    distanceValue
//                }
//                else -> {
//                    distanceValue
//                }
//            }
//        }
//        return differenceKm
//    }

    private fun postNeed() {
        if (NetworkStatus.isConnected) {
            showLoading()
            val requestMap = HashMap<String, String>()
            if (from != null && from.equals(Constants.TAG_EDIT)) {
                requestMap[Constants.TAG_NEED_ID] = needs?.itemId.toString()
            }
            requestMap[Constants.TAG_USER_ID] = GetSet.getUserId()
            requestMap[Constants.TAG_PARENT_CATEGORY_ID] = categoryId.toString()
            requestMap[Constants.TAG_SUBCATEGORY_ID] = subCategoryId.toString()
            requestMap[Constants.TAG_SERVICE_ID] = serviceId.toString()
            requestMap[Constants.TAG_NAME] = binding.edtName.text.toString()
            requestMap[Constants.TAG_PRICE] =
                AppUtils.getNumberFormat()?.format(binding.edtPrice.text.toString().toDouble())
                    .toString()
            requestMap[Constants.TAG_DATE] = selectedDate.toString()
            // LexOne: client never enters an address — every request is anchored
            // to the lawyer's office. Send the placeholder office address so the
            // existing TUDO `addneed` endpoint still validates without backend
            // changes. See Constants.PLACEHOLDER_OFFICE_ADDRESS / _LAT / _LON.
            requestMap[Constants.TAG_LOCATION_TYPE] = locationType.toString()
            when (locationType) {
                LocationType.Home -> {
                    requestMap[Constants.TAG_SOURCE_LOCATION] = Constants.PLACEHOLDER_OFFICE_ADDRESS
                    if (com.app.lexone.api.AdminData.LIVE_TRACKING) {
                        requestMap[Constants.TAG_SOURCE_LAT] = Constants.PLACEHOLDER_OFFICE_LAT
                        requestMap[Constants.TAG_SOURCE_LON] = Constants.PLACEHOLDER_OFFICE_LON
                    }
                }
                LocationType.Transport -> {
                    requestMap[Constants.TAG_SOURCE_LOCATION] = Constants.PLACEHOLDER_OFFICE_ADDRESS
                    requestMap[Constants.TAG_DEST_LOCATION] = Constants.PLACEHOLDER_OFFICE_ADDRESS
                    if (com.app.lexone.api.AdminData.LIVE_TRACKING) {
                        requestMap[Constants.TAG_SOURCE_LAT] = Constants.PLACEHOLDER_OFFICE_LAT
                        requestMap[Constants.TAG_SOURCE_LON] = Constants.PLACEHOLDER_OFFICE_LON
                        requestMap[Constants.TAG_DEST_LAT] = Constants.PLACEHOLDER_OFFICE_LAT
                        requestMap[Constants.TAG_DEST_LON] = Constants.PLACEHOLDER_OFFICE_LON
                    }
                }
                else -> {

                }
            }
            requestMap[Constants.TAG_DESCRIPTION] = binding.edtDescription.text.toString()
            Timber.tag(TAG).d("postNeedReq: %s", Gson().toJson(requestMap))
            val call: Call<PostNeedResponse> = apiInterface.postNeed(requestMap)
            call.enqueue(object : Callback<PostNeedResponse> {
                override fun onResponse(
                    call: Call<PostNeedResponse>,
                    response: Response<PostNeedResponse>
                ) {
                    hideLoading()
                    if (response.isSuccessful) {
                        if (response.body()?.statusCode == ApiConstants.OK) {
                            if (from != null && from.equals(Constants.TAG_EDIT)) {
                                val needResponse = response.body()
                                val intent = Intent()
                                intent.putExtra(Constants.TAG_DATA, needResponse)
                                intent.putExtra(Constants.TAG_TYPE, Constants.TAG_EDIT)
                                setResult(RESULT_OK, intent)
                                finish()
                            } else {
                                val intent =
                                    Intent(this@PostNeedActivity, MyNeedsActivity::class.java)
                                intent.putExtra(Constants.TAG_FROM, Constants.TAG_VIEW)
                                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                                startActivity(intent)
                                finish()
                            }
                        } else if (response.body()?.statusCode == ApiConstants.UNAUTHORIZED) {
                            AppUtils.makeToast(
                                response.body()?.message.toString()
                            )
                            GetSet.logout(this@PostNeedActivity)
                        }
                    } else {
                        AppUtils.makeToast(getString(R.string.something_went_wrong))
                    }
                }

                override fun onFailure(call: Call<PostNeedResponse>, t: Throwable) {
                    t.printStackTrace()
                    call.cancel()
                    hideLoading()
                }
            })
        } else {
            onNetworkStateChanged(false)
        }
    }

    fun onCancelClicked() {
        if (binding.btnCancel.text.toString() == getString(R.string.cancel)) {
            finish()
        } else if (binding.btnCancel.text.toString() == getString(R.string.delete)) {
            changeBookingStatus(needs?.itemId, BookingStatus.TAG_CANCELLED)
        }
    }

    private fun changeBookingStatus(needId: String?, bookingStatus: String) {
        if (NetworkStatus.isConnected) {
            showLoading()
            val requestMap: HashMap<String, String> = HashMap()
            requestMap[Constants.TAG_USER_ID] = GetSet.getUserId()
            requestMap[Constants.TAG_BOOKING_ID] = needId.toString()
            requestMap[Constants.TAG_STATUS] = bookingStatus
            val call: Call<HashMap<String, String>> =
                apiInterface.changeUserBookStatus(requestMap)
            call.enqueue(object : Callback<HashMap<String, String>> {
                override fun onResponse(
                    call: Call<HashMap<String, String>>,
                    response: Response<HashMap<String, String>>
                ) {
                    hideLoading()
                    if (response.isSuccessful) {
                        if (response.body()?.get(ApiConstants.TAG_STATUS_CODE)
                                ?.toInt() == ApiConstants.OK
                        ) {
                            val intent = Intent()
                            intent.putExtra(Constants.TAG_TYPE, Constants.TAG_DELETE)
                            setResult(RESULT_OK, intent)
                            finish()
                            AppUtils.makeToast(
                                response.body()?.get(ApiConstants.TAG_MESSAGE).toString()
                            )
                        } else {
                            AppUtils.makeToast(
                                response.body()?.get(ApiConstants.TAG_MESSAGE).toString()
                            )
                        }
                    } else {
                        AppUtils.makeToast(getString(R.string.something_went_wrong))
                    }
                }

                override fun onFailure(call: Call<HashMap<String, String>>, t: Throwable) {
                    t.printStackTrace()
                    call.cancel()
                    hideLoading()
                }

            })
        } else {
            onNetworkStateChanged(false)
        }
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
        if (requestCode == Constants.POST_NEED_REQ_CODE && resultCode == RESULT_OK) {
            if (data != null) {
                val bundle = data.extras
                if (bundle != null) {
                    binding.txtCategory.text = bundle.getString(Constants.TAG_SERVICE_NAME)
                    binding.txtCategory.error = null
                    categoryId = bundle.getString(Constants.TAG_CATEGORY_ID)
                    subCategoryId = bundle.getString(Constants.TAG_SUBCATEGORY_ID)
                    serviceId = bundle.getString(Constants.TAG_SERVICE_ID)
                    locationType = bundle.getString(Constants.TAG_LOCATION_TYPE)
                    binding.txtLocation.text = ""
//                    binding.txtDestLocation.text = ""
                    location = null
//                    destLocation = null
                    setLocationView()
                    /*bundle.getString(Constants.TAG_CATEGORY_IMAGE)
                    bundle.getString(Constants.TAG_SUBCATEGORY_IMAGE)
                    bundle.getString(Constants.TAG_SERVICE_IMAGE)*/
                }
            }
        } else if (requestCode == Constants.LOCATION_REQ_CODE) {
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
//                        destLocation = data.getStringExtra(Constants.TAG_LOCATION)
//                        destLat = data.getDoubleExtra(Constants.TAG_LAT, 0.0)
//                        destLng = data.getDoubleExtra(Constants.TAG_LON, 0.0)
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
                    } else if (data != null && locationFrom == Constants.TAG_DESTINATION) {
//                        destLocation = data.getStringExtra(Constants.TAG_LOCATION)
//                        binding.txtDestLocation.error = null
//                        binding.txtDestLocation.text = destLocation
                        locationFrom = null
                    }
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
            val requestMap: java.util.HashMap<String, String> = java.util.HashMap()
            requestMap[Constants.TAG_USER_ID] = GetSet.getUserId()
            requestMap[Constants.TAG_MOBILE] = AppUtils.getApiPhoneNumber(mobileNumber)
            Timber.tag(ProfessionalBookingActivity.TAG)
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
                                postNeed()
                            }
                            ApiConstants.UNAUTHORIZED -> {
                                AppUtils.makeToast(profileResponse.message)
                                GetSet.logout(this@PostNeedActivity)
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
            AppUtils.showNoInternetSnack(this@PostNeedActivity, binding.parentLay, false)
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