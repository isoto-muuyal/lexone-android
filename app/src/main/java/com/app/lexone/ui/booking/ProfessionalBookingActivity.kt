package com.app.lexone.ui.booking

import android.annotation.SuppressLint
import android.app.Activity
import android.app.DatePickerDialog
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.text.TextUtils
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.firebase.ui.auth.AuthUI
import com.firebase.ui.auth.IdpResponse
import com.google.android.gms.maps.model.LatLng
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.datepicker.*
import com.google.firebase.auth.FirebaseAuth
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.app.lexone.R
import com.app.lexone.api.ApiClient
import com.app.lexone.api.ApiConstants
import com.app.lexone.api.ApiInterface
import com.app.lexone.api.WebApiInterface
import com.app.lexone.app.BaseActivity
import com.app.lexone.databinding.ActivityProfessionalBookingBinding
import com.app.lexone.databinding.BottomAlertDialogBinding
import com.app.lexone.databinding.ItemAvailabilitySlotBinding
import com.app.lexone.helper.BookingServices
import com.app.lexone.helper.EqualSpacingItemDecoration
import com.app.lexone.helper.LocaleManager
import com.app.lexone.helper.MyDateValidator
import com.app.lexone.helper.callback.OnItemClicked
import com.app.lexone.helper.connectivity.NetworkStatus
import com.app.lexone.model.*
import com.app.lexone.ui.DialogLoadingProgress
import com.app.lexone.ui.account.SignupActivity
import com.app.lexone.ui.home.tasker.EditAvailabilityActivity
import com.app.lexone.ui.location.LocationHelper
import com.app.lexone.ui.location.MapsActivity
import com.app.lexone.ui.location.SelectLocationActivity
import com.app.lexone.ui.payment.AddCardAct
import com.app.lexone.utils.*
import kotlinx.coroutines.*
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import timber.log.Timber
import java.util.*
import kotlin.collections.HashMap

class ProfessionalBookingActivity : BaseActivity(), OnItemClicked {
    companion object {
        private val DAY_PATTERN = Regex("^\\d{4}-\\d{2}-\\d{2}")

        /** "2026-12-16T00:00:00.000Z" or "2026-12-16" → "2026-12-16"; null if unparseable. */
        fun slotDay(value: String?): String? = value?.let { DAY_PATTERN.find(it)?.value }

        val TAG = ProfessionalBookingActivity::class.java.simpleName
    }

    private lateinit var binding: ActivityProfessionalBookingBinding
    private lateinit var mContext: Context
    private lateinit var apiInterface: ApiInterface
    private var categoryId: String? = null
    private var categoryName: String? = null
    private var categoryImage: String? = null
    private var categoryType: String? = null
    private var subCategoryId: String? = null
    private var subCategoryName: String? = null
    private var subCategoryImage: String? = null
    private var selectedDate: String? = null
    private var selectedSlot: TimeSlot? = null
    private var taskerId: String? = null
    private var serviceList: MutableList<ServiceResponse.Service> = ArrayList()
    private var servicesAdapter: BookingServicesAdapter? = null
    private var slotsAdapter: SlotsAdapter? = null
    private var serviceTotal: Double = 0.0
    private var commissionTotal: Double = 0.0
    private var taxTotal: Double = 0.0
    private var finalTotal: Double = 0.0
    private var today: Long = 0
    private var selectedDateInMillis: Long = 0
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
        binding = ActivityProfessionalBookingBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        taskerId = intent.getStringExtra(Constants.TAG_TASKER_ID)
        
        initValues()
        initView()
    }

    private fun initValues() {
        mContext = this
        apiInterface = com.app.lexone.api.ApiClient.createService(ApiInterface::class.java)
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
        serviceTotal = intent.getDoubleExtra(Constants.TAG_SERVICE_TOTAL, 0.0)
    }

    private fun initDatePickerValues() {
        val calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        today = calendar.timeInMillis
        selectedDateInMillis = today
        selectedDate = DateUtils.getInUTCFormat(selectedDateInMillis)
        
        // Material Date Picker logic for max date (1 month forward)
        calendar.add(Calendar.MONTH, 1)
        maxDate = calendar.timeInMillis
    }

    @SuppressLint("SetTextI18n")
    private fun initView() {
        dialogLoading = DialogLoadingProgress()
        binding.toolBar.txtTitle.text = getString(R.string.booking)
        binding.txtLocation.text = Constants.PLACEHOLDER_OFFICE_ADDRESS
        binding.txtDestLocation.text = Constants.PLACEHOLDER_OFFICE_ADDRESS
        
        binding.toolBar.btnBack.setOnClickListener(View.OnClickListener { onBackPressed() })
        binding.txtCategory.text = "$categoryName - $subCategoryName"
        
        serviceList = try {
            if (BookingServices.getBookingServices() != null) {
                BookingServices.getBookingServices()!!
            } else {
                ArrayList()
            }
        } catch (e: Exception) {
            ArrayList()
        }
        BookingServices.setBookingServices(null)

        servicesAdapter = BookingServicesAdapter(this, serviceList, this, "")
        binding.rvServices.adapter = servicesAdapter
        
        if (taskerId != null) {
            binding.timeSlotsLay.visibility = View.VISIBLE
            loadAvailableSlots()
        } else {
            binding.timeSlotsLay.visibility = View.GONE
        }
        
        setPriceUI()
    }

    private var selectedSlotTime: String? = null

    /**
     * The API expects plain calendar days (`from`/`to` = "yyyy-MM-dd", the lawyer's local days).
     * Sending ISO timestamps ("2026-12-16T00:00:00.000Z") made it answer 400, so no slots
     * appeared after picking a date (backlog lexone-web#52).
     */
    private fun loadAvailableSlots() {
        val tasker = taskerId ?: return
        val day = slotDay(selectedDate) ?: return
        val bookingType = "online"
        selectedSlot = null
        selectedSlotTime = null

        ApiClient.createWebService(WebApiInterface::class.java)
            .getAvailableSlots(tasker, day, day, bookingType, includeBooked = 1)
            .enqueue(object : Callback<AvailableSlotsResponse> {
                override fun onResponse(call: Call<AvailableSlotsResponse>, response: Response<AvailableSlotsResponse>) {
                    val body = response.body()
                    if (response.isSuccessful && body != null && body.statusCode == 200) {
                        renderSlots(body.slots.filter { it.localDate == day })
                    } else {
                        renderSlots(emptyList())
                    }
                }
                override fun onFailure(call: Call<AvailableSlotsResponse>, t: Throwable) {
                    renderSlots(emptyList())
                }
            })
    }

    private fun renderSlots(apiSlots: List<TimeSlot>?) {
        val slotsList = apiSlots ?: emptyList()
        val displaySlots = slotsList.map { slot ->
            SlotUIModel(
                time = slot.localStartTime,
                status = slot.status ?: "available",
                isSelected = (selectedSlotTime == slot.localStartTime)
            )
        }

        slotsAdapter = SlotsAdapter(displaySlots) { slot ->
            selectedSlotTime = slot.time
            selectedSlot = slotsList.firstOrNull { it.localStartTime == slot.time }
            renderSlots(slotsList)
            binding.toolBar.txtTitle.text = getString(R.string.booking) + " at " + slot.time
        }
        binding.rvTimeSlots.adapter = slotsAdapter
    }

    data class SlotUIModel(
        val time: String,
        val status: String,
        val isSelected: Boolean
    )

    inner class SlotsAdapter(
        private val list: List<SlotUIModel>,
        private val onClick: (SlotUIModel) -> Unit
    ) : RecyclerView.Adapter<SlotsAdapter.ViewHolder>() {

        inner class ViewHolder(val itemBinding: ItemAvailabilitySlotBinding) :
            RecyclerView.ViewHolder(itemBinding.root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            return ViewHolder(ItemAvailabilitySlotBinding.inflate(LayoutInflater.from(parent.context), parent, false))
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val item = list[position]
            holder.itemBinding.txtTime.text = item.time

            when {
                item.isSelected -> {
                    // Selected slot (Blue)
                    holder.itemBinding.txtTime.setTextColor(ContextCompat.getColor(mContext, R.color.colorWhite))
                    holder.itemBinding.root.setCardBackgroundColor(ContextCompat.getColor(mContext, R.color.colorPrimary))
                }
                item.status == "available" -> {
                    // Available slot (Green)
                    holder.itemBinding.txtTime.setTextColor(ContextCompat.getColor(mContext, R.color.colorWhite))
                    holder.itemBinding.root.setCardBackgroundColor(ContextCompat.getColor(mContext, R.color.colorGreenText))
                }
                else -> {
                    // Busy or Unavailable slot (Grey)
                    holder.itemBinding.txtTime.setTextColor(ContextCompat.getColor(mContext, R.color.colorSecondaryText))
                    holder.itemBinding.root.setCardBackgroundColor(ContextCompat.getColor(mContext, R.color.colorGray))
                }
            }

            holder.itemBinding.root.setOnClickListener {
                if (item.status == "available") onClick(item)
            }
        }

        override fun getItemCount(): Int = list.size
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
            DatePickerDialog.OnDateSetListener { _, y, m, d ->
                binding.txtDate.error = null
                val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
                cal.set(y, m, d, 0, 0, 0)
                selectedDateInMillis = cal.timeInMillis
                selectedDate = DateUtils.getInUTCFormat(selectedDateInMillis)
                binding.txtDate.text = DateUtils.getDateInUIFormat(selectedDate.toString())
                if (taskerId != null) loadAvailableSlots()
            },
            year,
            month,
            day
        )
        dpd.datePicker.minDate = today
        dpd.datePicker.maxDate = maxDate
        dpd.show()
    }

    override fun onItemClicked(obj: Any?, itemType: String, position: Int) {
        if (itemType == Constants.TAG_REMOVE) {
            val service = obj as ServiceResponse.Service
            serviceTotal -= service.serviceTotalPrice.toDouble()
            serviceList.removeAt(position)
            servicesAdapter?.notifyItemRemoved(position)
            servicesAdapter?.notifyItemRangeChanged(position, serviceList.size)
            setPriceUI()
        }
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
            if (!TextUtils.isEmpty(binding.txtDestLocation.text)) {
                intent.putExtra(Constants.TAG_LOCATION, binding.txtDestLocation.text.toString())
                intent.putExtra(Constants.TAG_LAT, destLat)
                intent.putExtra(Constants.TAG_LON, destLng)
            }
            intent.putExtra(Constants.TAG_FROM, Constants.TAG_BOOKING)
            startActivityForResult(intent, Constants.LOCATION_REQ_CODE)
        } else {
            val intent: Intent = Intent(mContext, SelectLocationActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            if (!TextUtils.isEmpty(binding.txtDestLocation.text)) {
                intent.putExtra(Constants.TAG_LOCATION, binding.txtDestLocation.text.toString())
            }
            startActivityForResult(intent, Constants.LOCATION_REQ_CODE)
        }
    }

    fun onCancelClicked(view: View) {
        finish()
    }

    fun onBookingClicked(view: View) {
        when {
            TextUtils.isEmpty(binding.txtDate.text.toString().trim()) -> {
                binding.txtDate.error = getString(R.string.select_date)
                binding.scrollView.scrollTo(0, binding.txtDate.y.toInt())
            }
            !validateLocation() -> {

            }
            TextUtils.isEmpty(binding.edtDescription.text) -> {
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
                bookService()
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
                    TextUtils.isEmpty(binding.txtDestLocation.text) -> {
                        binding.txtLocation.error = null
                        binding.txtDestLocation.error = getString(R.string.select_drop_location)
                        binding.scrollView.scrollTo(0, binding.txtDestLocation.y.toInt())
                        false
                    }
                    com.app.lexone.api.AdminData.LIVE_TRACKING -> {
                        val distance = getDistance()
                        return when {
                            !distance.isNullOrEmpty() && distance == LocationHelper.TAG_ZERO_RESULTS -> {
                                AppUtils.makeToast(mContext.getString(R.string.service_distance_exceeded))
                                false
                            }
                            !distance.isNullOrEmpty() && distance.toDouble() == 0.0 -> {
                                AppUtils.makeToast(getString(R.string.pickup_drop_cant_be_same))
                                false
                            }
                            !distance.isNullOrEmpty() && (distance.toDouble() / 1000) > com.app.lexone.api.AdminData.maxRideDistance -> {
                                AppUtils.makeToast(mContext.getString(R.string.service_distance_exceeded))
                                false
                            }
                            else -> {
                                true
                            }
                        }
                    }
                    else -> {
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

    private fun getDistance(): String {
        val result: Deferred<String> = GlobalScope.async {
            LocationHelper.getDistanceBetweenLatLang(
                mContext,
                LatLng(lat, lng),
                LatLng(destLat, destLng)
            )
        }
        var differenceKm = ""
        runBlocking {
            val distanceValue = result.await()
            differenceKm = when {
                distanceValue.isNullOrEmpty() -> {
                    (0.0).toString()
                }
                distanceValue == LocationHelper.TAG_ZERO_RESULTS -> {
                    distanceValue
                }
                else -> {
                    distanceValue
                }
            }
        }
        return differenceKm
    }

    private fun bookService() {
        if (NetworkStatus.isConnected) {
            showLoading()
            val requestMap = HashMap<String, String>()
            requestMap[Constants.TAG_USER_ID] = GetSet.getUserId()
            requestMap[Constants.TAG_PARENT_CATEGORY_ID] = categoryId.toString()
            requestMap[Constants.TAG_SUBCATEGORY_ID] = subCategoryId.toString()
            requestMap[Constants.TAG_DATE] = selectedDate.toString()
            requestMap[Constants.TAG_DESCRIPTION] = binding.edtDescription.text.toString()
            requestMap[Constants.TAG_PRICE] =
                AppUtils.getNumberFormat()?.format(serviceTotal).toString()
            requestMap[Constants.TAG_TOTAL] =
                AppUtils.getNumberFormat()?.format(finalTotal).toString()
            // LexOne: bookservice uses the placeholder office address instead of
            // a client-supplied location. The location wrappers in
            // activity_professional_booking.xml are hidden (visibility="gone").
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

            val gson = Gson()
            val element =
                gson.toJsonTree(
                    serviceList,
                    object : TypeToken<List<ServiceResponse.Service>>() {}.type
                )
            val jsonArray = element.asJsonArray
            Timber.tag(TAG).d("bookService: %s", jsonArray.toString())
            requestMap[Constants.TAG_SERVICES] = jsonArray.toString()
            Timber.tag(TAG).d("bookService: %s", Gson().toJson(requestMap))
            Log.e("bookparam","-"+Gson().toJson(requestMap))
            val call = apiInterface.bookService(requestMap)
            call.enqueue(object : Callback<BookingResponse> {
                override fun onResponse(
                    call: Call<BookingResponse>,
                    response: Response<BookingResponse>
                ) {
                    if (response.isSuccessful) {
                        if (response.body()?.statusCode == ApiConstants.OK) {
                            hideLoading()
                            if (response.body()?.availability.toString() == "true") {
                                val bookingId = response.body()?.bookingId
                                
                                // LexOne: Skip payment screen for end users in the new subscription model.
                                // The backend will handle the booking as confirmed immediately.
                                val intent = Intent(
                                    this@ProfessionalBookingActivity,
                                    com.app.lexone.ui.booking.BookingDetailsActivity::class.java
                                )
                                intent.putExtra(Constants.TAG_FROM, Constants.TAG_HOME)
                                intent.putExtra(Constants.TAG_BOOKING_ID, bookingId)
                                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                                startActivity(intent)
                                finish()
                                
                                /*val intent = Intent(
                                    this@ProfessionalBookingActivity,
                                    AddCardAct::class.java
                                )
                                intent.putExtra(Constants.TAG_FROM, Constants.TAG_PROFESSIONAL)
                                intent.putExtra(
                                    Constants.TAG_PAYMENT_FOR,
                                    Constants.TAG_PROFESSIONAL
                                )
                                intent.putExtra(Constants.TAG_BOOKING_ID, bookingId)
                                intent.putExtra(
                                    Constants.TAG_AMOUNT,
                                    AppUtils.getNumberFormat()?.format(finalTotal)
                                )
                                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                                startActivity(intent)*/
                            } else {
                                AppUtils.makeToast(
                                    response.body()?.message.toString()
                                )
                            }
                        } else if (response.body()?.statusCode == ApiConstants.INVALID_REQUEST) {
                            val unavailableService = response.body()?.unavailableServices
                            if (unavailableService != null) {
                                for (service in serviceList) {
                                    service.isNotAvailable =
                                        unavailableService.contains(service.serviceId)
                                }
                            }
                            servicesAdapter?.notifyDataSetChanged()
                            setPriceUI()
                            AppUtils.makeToast(response.body()?.message.toString())
                            hideLoading()
                        } else if (response.body()?.statusCode == ApiConstants.UNAUTHORIZED) {
                            hideLoading()
                            AppUtils.makeToast(response.body()?.message.toString())
                            GetSet.logout(this@ProfessionalBookingActivity)
                        } else {
                            hideLoading()
                            AppUtils.makeToast(response.body()?.message.toString())
                        }
                    } else {
                        hideLoading()
                        AppUtils.makeToast(getString(R.string.something_went_wrong))
                    }
                }

                override fun onFailure(call: Call<BookingResponse>, t: Throwable) {
                    t.printStackTrace()
                    call.cancel()
                    hideLoading()
                }

            })
        } else {
            onNetworkStateChanged(false)
        }
    }

    private fun setPriceUI() {
        commissionTotal = serviceTotal * (com.app.lexone.api.AdminData.siteCommission / 100.toDouble())
        taxTotal = serviceTotal * (com.app.lexone.api.AdminData.siteTax / 100.toDouble())
        finalTotal = serviceTotal + commissionTotal + taxTotal
        Log.e("beforeCheck","-after "+finalTotal+" tax "+taxTotal)
        binding.txtBookingPrice.text =
            com.app.lexone.api.AdminData.currencySymbol + " " + AppUtils.getNumberFormat()?.format(serviceTotal+taxTotal)
        binding.txtCommission.text =
            com.app.lexone.api.AdminData.currencySymbol + " " + AppUtils.getNumberFormat()?.format(commissionTotal)
        binding.txtTax.text =
            com.app.lexone.api.AdminData.currencySymbol + " " + AppUtils.getNumberFormat()?.format(taxTotal)
        binding.txtTotalAmount.text =
            com.app.lexone.api.AdminData.currencySymbol + " " + AppUtils.getNumberFormat()?.format(finalTotal)
    }

    override fun onNetworkStateChanged(isConnected: Boolean) {
        AppUtils.showNoInternetSnack(this, binding.parentLay, isConnected)
    }

    fun onDateClicked(view: View) {
        showDatePicker()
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
                        binding.txtDestLocation.error = null
                        binding.txtDestLocation.text = destLocation
                        locationFrom = null
                    }
                } else {
                    if (data != null && locationFrom == Constants.TAG_SOURCE) {
                        location = data.getStringExtra(Constants.TAG_LOCATION)
                        binding.txtLocation.error = null
                        binding.txtLocation.text = location
                        locationFrom = null
                    } else if (data != null && locationFrom == Constants.TAG_DESTINATION) {
                        destLocation = data.getStringExtra(Constants.TAG_LOCATION)
                        binding.txtDestLocation.error = null
                        binding.txtDestLocation.text = destLocation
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
                                bookService()
                            }
                            ApiConstants.UNAUTHORIZED -> {
                                AppUtils.makeToast(profileResponse.message)
                                GetSet.logout(this@ProfessionalBookingActivity)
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
            AppUtils.showNoInternetSnack(this@ProfessionalBookingActivity, binding.parentLay, false)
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