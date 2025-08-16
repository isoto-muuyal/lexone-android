package com.app.tudoayuda.ui.booking

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Rect
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.InputFilter
import android.text.TextUtils
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.app.tudoayuda.R
import com.app.tudoayuda.api.ApiConstants
import com.app.tudoayuda.api.ApiInterface
import com.app.tudoayuda.app.BaseActivity
import com.app.tudoayuda.databinding.ActivityTaskerBookingDetailsBinding
import com.app.tudoayuda.databinding.BottomDialogAcceptPriceBinding
import com.app.tudoayuda.databinding.BottomDialogOtpBinding
import com.app.tudoayuda.databinding.BottomDialogQuotePriceBinding
import com.app.tudoayuda.helper.connectivity.NetworkStatus
import com.app.tudoayuda.helper.LocaleManager
import com.app.tudoayuda.helper.SocketIO
import com.app.tudoayuda.helper.callback.OnItemClicked
import com.app.tudoayuda.livedata.IDemandViewModel
import com.app.tudoayuda.model.*
import com.app.tudoayuda.ui.DialogLoadingProgress
import com.app.tudoayuda.ui.home.HomeActivity
import com.app.tudoayuda.ui.home.chat.ChatActivity
import com.app.tudoayuda.ui.location.MapsActivity
import com.app.tudoayuda.utils.*
import org.json.JSONObject
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class TaskerBookingDetailsActivity : BaseActivity(), OnItemClicked {
    companion object {
        val TAG = TaskerBookingDetailsActivity::class.java.simpleName
    }

    private lateinit var binding: ActivityTaskerBookingDetailsBinding
    private lateinit var mContext: Context
    private lateinit var apiInterface: ApiInterface
    private var bookingId: String? = null
    private var bookingType: String? = null
    private var chatId: String? = null
    private var categoryId: String? = null
    private var categoryName: String? = null
    private var categoryImage: String? = null
    private var categoryType: String? = null
    private var subCategoryId: String? = null
    private var subCategoryName: String? = null
    private var subCategoryImage: String? = null
    private var from: String? = null
    private var serviceList: MutableList<ServiceResponse.Service> = ArrayList()
    private var servicesAdapter: BookingServicesAdapter? = null
    private var otp: String? = null
    private var serviceTotal: Double = 0.0
    private var commissionTotal: Double = 0.0
    private var taxTotal: Double = 0.0
    private var price: Double = 0.0
    private var finalTotal: Double = 0.0
    private lateinit var dialogLoading: DialogLoadingProgress
    private lateinit var viewModel: IDemandViewModel
    private var bookingResponse: BookingDetailsResponse? = null
    private var resultCode: Int = RESULT_CANCELED

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTaskerBookingDetailsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        initValues()
        initView()
        googleMapsLink()
    }

    private fun googleMapsLink() {
        binding.txtLocation.setOnClickListener {
            val address = binding.txtLocation.text.toString()
            if (address.isNotBlank()) {
                val gmmIntentUri = Uri.parse("geo:0,0?q=${Uri.encode(address)}")
                val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri)
                mapIntent.setPackage("com.google.android.apps.maps")

                if (mapIntent.resolveActivity(packageManager) != null) {
                    startActivity(mapIntent)
                } else {
                    Toast.makeText(this, "Google Maps app not found", Toast.LENGTH_SHORT).show()
                }
            } else {
                Toast.makeText(this, "Address is empty", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun initValues() {
        mContext = this
        apiInterface = com.app.tudoayuda.api.ApiClient.createService(ApiInterface::class.java)
        viewModel = ViewModelProvider(this).get(IDemandViewModel::class.java)
        bookingId = intent.getStringExtra(Constants.TAG_BOOKING_ID)
        if (intent.hasExtra(Constants.TAG_CHAT_ID))
            chatId = intent.getStringExtra(Constants.TAG_CHAT_ID)
        if (intent.hasExtra(Constants.TAG_FROM)) {
            from = intent.getStringExtra(Constants.TAG_FROM)
        }
        if (intent.hasExtra(Constants.TAG_BOOKING_TYPE)) {
            bookingType = intent.getStringExtra(Constants.TAG_BOOKING_TYPE)
        }
        if (from != null && (from.equals(Constants.TAG_PROFESSIONAL) || from.equals(Constants.TAG_MARKETPLACE))) {
            if (intent.hasExtra(Constants.TAG_CATEGORY_ID)) {
                categoryId = intent.getStringExtra(Constants.TAG_CATEGORY_ID)
                categoryName = intent.getStringExtra(Constants.TAG_CATEGORY_NAME)
                categoryImage = intent.getStringExtra(Constants.TAG_CATEGORY_IMAGE)
                categoryType = intent.getStringExtra(Constants.TAG_CATEGORY_TYPE)
            }
            if (intent.hasExtra(Constants.TAG_SUBCATEGORY_ID)) {
                subCategoryId = intent.getStringExtra(Constants.TAG_SUBCATEGORY_ID)
                subCategoryName = intent.getStringExtra(Constants.TAG_SUBCATEGORY_NAME)
                subCategoryImage = intent.getStringExtra(Constants.TAG_SUBCATEGORY_IMAGE)
            }
            serviceTotal = intent.getDoubleExtra(Constants.TAG_SERVICE_TOTAL, 0.0)
        }
    }

    @SuppressLint("SetTextI18n")
    private fun initView() {
        binding.scrollView.visibility = View.GONE
        binding.bottomLay.visibility = View.GONE
        binding.otpLay.visibility = View.GONE
        dialogLoading = DialogLoadingProgress()

        binding.toolBar.txtTitle.text = getString(R.string.job_details)
        if (intent.hasExtra(Constants.TAG_NAME)) {
            binding.needLay.visibility = View.VISIBLE
            binding.txtNeedName.text = intent.getStringExtra(Constants.TAG_NAME)
        }
        binding.toolBar.btnBack.rotation = if (LocaleManager.isRTL()) 180F else 0F
        binding.toolBar.btnBack.setOnClickListener(View.OnClickListener { onBackPressed() })
        val horizontalSpacing = resources.getDimension(R.dimen.activity_horizontal_margin).toInt()
        val verticalSpacing = resources.getDimension(R.dimen.activity_vertical_margin).toInt()
        binding.rvServices.addItemDecoration(
            object : RecyclerView.ItemDecoration() {
                override fun getItemOffsets(
                    outRect: Rect,
                    view: View,
                    parent: RecyclerView,
                    state: RecyclerView.State
                ) {
                    outRect.left = horizontalSpacing
                    outRect.right = horizontalSpacing
                    outRect.top = verticalSpacing
                    outRect.bottom = verticalSpacing
                }
            }
        )
        servicesAdapter =
            BookingServicesAdapter(this, serviceList, this, from.toString())
        binding.rvServices.adapter = servicesAdapter
        servicesAdapter?.notifyDataSetChanged()

        if (from != null && (from.equals(Constants.TAG_PROFESSIONAL) || from.equals(Constants.TAG_MARKETPLACE))) {
            binding.txtCategory.text = "$categoryName - $subCategoryName"
            commissionTotal = serviceTotal * (com.app.tudoayuda.api.AdminData.siteCommission / 100.toDouble())
            taxTotal = serviceTotal * (com.app.tudoayuda.api.AdminData.siteTax / 100.toDouble())
            finalTotal = serviceTotal + commissionTotal + taxTotal
            binding.txtBookingPrice.text =
                com.app.tudoayuda.api.AdminData.currencySymbol + " " + AppUtils.getNumberFormat()?.format(serviceTotal+taxTotal)
            binding.txtCommission.text =
                com.app.tudoayuda.api.AdminData.currencySymbol + " " + AppUtils.getNumberFormat()?.format(commissionTotal)
            binding.txtTax.text =
                com.app.tudoayuda.api.AdminData.currencySymbol + " " + AppUtils.getNumberFormat()?.format(taxTotal)
            binding.txtTotalAmount.text =
                com.app.tudoayuda.api.AdminData.currencySymbol + " " + AppUtils.getNumberFormat()?.format(finalTotal)
        }
        getBookingDetails()
    }

    private fun getBookingDetails() {
        if (NetworkStatus.isConnected) {
            showLoading()
            //Toast.makeText(applicationContext,bookingId+"", Toast.LENGTH_LONG).show()
            viewModel.getBookingDetailsRepo(
                bookingId.toString(),
                Constants.TAG_TASKER
            ).observe(this, Observer { response ->
                if (response != null) {
                    when (response.statusCode) {
                        ApiConstants.OK -> {
                            try {
                                bookingResponse = response
                                chatId = response.chatId
                                setBookingDetails(response)
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                        }
                        ApiConstants.UNAUTHORIZED -> {
                            AppUtils.makeToast(response.message)
                            GetSet.logout(this)
                        }
                        ApiConstants.INVALID_REQUEST -> {
//                                AppUtils.makeToast(response.message)
                        }
                        else -> {
                            AppUtils.makeToast(getString(R.string.something_went_wrong))
                        }
                    }
                } else {
                    AppUtils.makeToast(getString(R.string.something_went_wrong))
                }
                hideLoading()
            })
        } else {
            onNetworkStateChanged(false)
        }
    }

    private fun setBookingDetails(response: BookingDetailsResponse) {
        binding.scrollView.visibility = View.VISIBLE
        categoryId = response.categoryId
        categoryName = response.categoryName
        categoryImage = response.categoryImage
        subCategoryId = response.subCategoryId
        subCategoryName = response.subCategoryName
        subCategoryImage = response.subCategoryImage
        try {
            if (bookingResponse!!.reward.status) {
                binding.tipsLay.visibility = View.VISIBLE
                binding.txtTips.text = com.app.tudoayuda.api.AdminData.currencySymbol + (bookingResponse?.reward?.amount)
            } else {
                binding.tipsLay.visibility = View.GONE
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        setBottomButton(response)
        serviceList.clear()
        serviceList.addAll(response.serviceList)
        servicesAdapter?.notifyDataSetChanged()
        Glide.with(this.applicationContext)
            .load(response.user.userImage)
            .placeholder(AppUtils.getProfilePlaceHolder())
            .error(AppUtils.getProfilePlaceHolder())
            .into(binding.taskerImage)

        binding.txtName.text = response.user.name
        val phone = AppUtils.getFormattedPhoneNumber(response.user.phone)
        binding.txtMobile.text = phone
        binding.txtMobile.setOnClickListener(View.OnClickListener {
            var phone = response.user.phone
            val callIntent = Intent(Intent.ACTION_DIAL)
            callIntent.data =
                Uri.parse("tel:$phone")
            startActivity(callIntent)

        })
        binding.txtCategory.text = "$categoryName - $subCategoryName"
        binding.txtBookingId.text = response.referenceId.toUpperCase()
        binding.txtDate.text = DateUtils.getDateInUIFormat(response.date)
        setLocationView(bookingResponse)
        binding.txtDescription.text = response.description

        price = response.price
        commissionTotal = response.commission
        taxTotal = response.tax
        finalTotal = response.total
        binding.txtBookingPrice.text =
            com.app.tudoayuda.api.AdminData.currencySymbol + " " + AppUtils.getNumberFormat()?.format(price+taxTotal)
        binding.txtCommission.text =
            com.app.tudoayuda.api.AdminData.currencySymbol + " " + AppUtils.getNumberFormat()?.format(commissionTotal)
        binding.txtTax.text =
            com.app.tudoayuda.api.AdminData.currencySymbol + " " + AppUtils.getNumberFormat()?.format(taxTotal)
        binding.txtTotalAmount.text =
            com.app.tudoayuda.api.AdminData.currencySymbol + " " + AppUtils.getNumberFormat()?.format(finalTotal)
    }

    private fun setBottomButton(response: BookingDetailsResponse?) {
        binding.bottomLay.visibility = View.GONE
        if (response != null) {
            when (response.bookingStatus) {
                BookingStatus.TAG_REQUESTED -> {
                    binding.txtBookingStatus.text = mContext.getString(R.string.payment_pending)
                    binding.txtBookingStatus.setTextColor(
                        ContextCompat.getColor(
                            mContext,
                            R.color.colorPending
                        )
                    )
                    if (from?.toString()
                            .equals(Constants.TAG_NEED) || bookingType.equals(Constants.TAG_USER_NEEDS)
                    ) {
                        /*setOkayCancelButton(
                            resources.getString(R.string.quote_price),
                            resources.getString(R.string.accept)
                        )*/
                        setCancelButton(resources.getString(R.string.quote_price))
                    } else if (!from?.toString().equals(Constants.TAG_VIEW)) {
                        if (response.categoryType == Constants.TAG_PROFESSIONAL) {
                            setCancelButton(getString(R.string.cancel))
                        } else {
                            setOkayCancelButton(
                                getString(R.string.cancel),
                                getString(R.string.chat)
                            )
                        }
                    }
                }
                BookingStatus.TAG_ACCEPTED -> {
                    binding.txtBookingStatus.setTextColor(
                        ContextCompat.getColor(
                            mContext,
                            R.color.colorGreenText
                        )
                    )
                    binding.txtBookingStatus.text = getString(R.string.accepted)
                    if (from?.toString()
                            .equals(Constants.TAG_NEED) || bookingType.equals(Constants.TAG_USER_NEEDS)
                    ) {
                        setOkayCancelButton(getString(R.string.cancel), getString(R.string.chat))
                    } else if (!from?.toString().equals(Constants.TAG_VIEW)) {
                        setOkayCancelButton(getString(R.string.cancel), getString(R.string.chat))
                    }
                }
                BookingStatus.TAG_PAID -> {
                    binding.txtBookingStatus.text = getString(R.string.paid)
                    binding.txtBookingStatus.setTextColor(
                        ContextCompat.getColor(
                            mContext,
                            R.color.colorPending
                        )
                    )
                    if (!from?.toString().equals(Constants.TAG_VIEW)) {
                        if (response.categoryType == Constants.TAG_PROFESSIONAL) {
                            setOkayCancelButton(getString(R.string.chat), getString(R.string.start))
                        } else {
                            setOkayCancelButton(getString(R.string.chat), getString(R.string.start))
                        }
                    }
                }
                BookingStatus.TAG_STARTED -> {
                    binding.txtBookingStatus.text = getString(R.string.started)
                    binding.txtBookingStatus.setTextColor(
                        ContextCompat.getColor(
                            mContext,
                            R.color.colorPending
                        )
                    )
                    if (!from?.toString().equals(Constants.TAG_VIEW)) {
                        if (response.categoryType == Constants.TAG_PROFESSIONAL) {
                            setOkayCancelButton(
                                getString(R.string.chat),
                                getString(R.string.complete)
                            )
                        } else {
                            setOkayCancelButton(
                                getString(R.string.chat),
                                getString(R.string.complete)
                            )
                        }
                    }
                }
                BookingStatus.TAG_COMPLETED -> {
                    binding.txtBookingStatus.text = getString(R.string.completed)
                    binding.txtBookingStatus.setTextColor(
                        ContextCompat.getColor(
                            mContext,
                            R.color.colorGreenText
                        )
                    )
                }
                BookingStatus.TAG_CANCELLED -> {
                    binding.txtBookingStatus.setTextColor(
                        Color.RED
                    )
                    binding.txtBookingStatus.text = getString(R.string.cancelled)
                }
                BookingStatus.TAG_REFUNDED -> {
                    binding.txtBookingStatus.setTextColor(
                        Color.RED
                    )
                    binding.txtBookingStatus.text = getString(R.string.cancelled)
                }
                else -> {
                    binding.txtBookingStatus.setTextColor(
                        ContextCompat.getColor(
                            mContext,
                            R.color.colorPending
                        )
                    )
                    binding.txtBookingStatus.text = response.bookingStatus
                }
            }
        }
    }

    private fun setLocationView(bookingResponse: BookingDetailsResponse?) {
        binding.toolBar.btnSettings.setImageDrawable(ContextCompat.getDrawable(mContext, R.drawable.track)!!)
        binding.toolBar.btnSettings.setOnClickListener(View.OnClickListener {
            trackLocation()
        })
        binding.toolBar.btnSettings.visibility = View.GONE
//        binding.toolBar.btnSettings.visibility = if (AdminData.LIVE_TRACKING) View.VISIBLE else View.GONE
        when (bookingResponse?.locationType) {
            LocationType.Remote -> {
                binding.locationLay.visibility = View.GONE
//                binding.destLocationLay.visibility = View.GONE
//                binding.toolBar.btnSettings.visibility = View.GONE
            }
            LocationType.Transport -> {
                binding.locationLay.visibility = View.VISIBLE
//                binding.destLocationLay.visibility = View.VISIBLE
                binding.labelLocation.text = getString(R.string.pickup)
//                binding.labelDestLocation.text = getString(R.string.drop)
                binding.txtLocation.text = bookingResponse.sourceLocation
//                binding.txtDestLocation.text = bookingResponse.destLocation
            }
            else -> { // LocationType.Home
                binding.locationLay.visibility = View.VISIBLE
                binding.txtLocation.text = bookingResponse?.sourceLocation
//                binding.destLocationLay.visibility = View.GONE
            }
        }
    }

    private fun trackLocation() {
        when (bookingResponse?.locationType) {
            LocationType.Remote -> {
                binding.locationLay.visibility = View.GONE
//                binding.destLocationLay.visibility = View.GONE
            }
            LocationType.Transport -> {
                val intent: Intent = Intent(mContext, MapsActivity::class.java)
                intent.putExtra(Constants.TAG_FROM, Constants.TAG_TRACK)
                intent.putExtra(Constants.TAG_TASKER_ID, GetSet.getUserId())
                intent.putExtra(Constants.TAG_LOCATION_TYPE, bookingResponse?.locationType)
                intent.putExtra(Constants.TAG_LOCATION, bookingResponse?.sourceLocation)
                intent.putExtra(Constants.TAG_LAT, bookingResponse?.sourceLat?.toDouble())
                intent.putExtra(Constants.TAG_LON, bookingResponse?.sourceLng?.toDouble())
//                intent.putExtra(Constants.TAG_DEST_LOCATION, bookingResponse?.destLocation)
//                intent.putExtra(Constants.TAG_DEST_LAT, bookingResponse?.destLat?.toDouble())
//                intent.putExtra(Constants.TAG_DEST_LON, bookingResponse?.destLng?.toDouble())
                intent.putExtra(Constants.TAG_DEST_LOCATION, bookingResponse?.sourceLocation)
                intent.putExtra(Constants.TAG_DEST_LAT, bookingResponse?.sourceLat?.toDouble())
                intent.putExtra(Constants.TAG_DEST_LON, bookingResponse?.sourceLng?.toDouble())
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                startActivity(intent)
            }
            else -> { // LocationType.Home
                val intent: Intent = Intent(mContext, MapsActivity::class.java)
                intent.putExtra(Constants.TAG_FROM, Constants.TAG_TRACK)
                intent.putExtra(Constants.TAG_TASKER_ID, GetSet.getUserId())
                intent.putExtra(Constants.TAG_LOCATION_TYPE, bookingResponse?.locationType)
                intent.putExtra(Constants.TAG_LOCATION, bookingResponse?.sourceLocation)
                intent.putExtra(Constants.TAG_LAT, bookingResponse?.sourceLat?.toDouble())
                intent.putExtra(Constants.TAG_LON, bookingResponse?.sourceLng?.toDouble())
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                startActivity(intent)
            }
        }
    }

    private fun setOkayCancelButton(cancelStatus: String, okayStatus: String) {
        binding.bottomLay.visibility = View.VISIBLE
        binding.btnOkay.visibility = View.VISIBLE
        binding.btnCancel.visibility = View.VISIBLE
        binding.btnOkay.text = okayStatus
        binding.btnCancel.text = cancelStatus
        if (LocaleManager.isRTL()) {
            binding.btnOkay.background =
                ContextCompat.getDrawable(mContext, R.drawable.bottom_btn_left)
            binding.btnOkay.backgroundTintList =
                ContextCompat.getColorStateList(
                    this@TaskerBookingDetailsActivity,
                    R.color.colorPrimary
                )
            binding.btnCancel.background =
                ContextCompat.getDrawable(mContext, R.drawable.bottom_btn_right)
            binding.btnCancel.backgroundTintList =
                ContextCompat.getColorStateList(
                    this@TaskerBookingDetailsActivity,
                    R.color.colorPrimaryDark
                )
        } else {
            binding.btnOkay.background =
                ContextCompat.getDrawable(mContext, R.drawable.bottom_btn_right)
            binding.btnOkay.backgroundTintList =
                ContextCompat.getColorStateList(
                    this@TaskerBookingDetailsActivity,
                    R.color.colorPrimary
                )
            binding.btnCancel.background =
                ContextCompat.getDrawable(mContext, R.drawable.bottom_btn_left)
            binding.btnCancel.backgroundTintList =
                ContextCompat.getColorStateList(
                    this@TaskerBookingDetailsActivity,
                    R.color.colorPrimaryDark
                )
        }
    }

    private fun setOkayButton(status: String) {
        binding.bottomLay.visibility = View.VISIBLE
        binding.btnOkay.visibility = View.VISIBLE
        binding.btnCancel.visibility = View.GONE
        binding.btnOkay.text = status
        binding.btnOkay.background =
            ContextCompat.getDrawable(mContext, R.drawable.bottom_btn_primary)
        binding.btnOkay.backgroundTintList =
            ContextCompat.getColorStateList(
                this@TaskerBookingDetailsActivity,
                R.color.colorPrimary
            )
    }

    private fun setCancelButton(status: String) {
        binding.bottomLay.visibility = View.VISIBLE
        binding.btnCancel.visibility = View.VISIBLE
        binding.btnOkay.visibility = View.GONE
        binding.btnCancel.text = status
        binding.btnCancel.background =
            ContextCompat.getDrawable(mContext, R.drawable.bottom_btn_primary)
        binding.btnCancel.backgroundTintList =
            ContextCompat.getColorStateList(
                this@TaskerBookingDetailsActivity,
                R.color.colorPrimaryDark
            )
    }

    fun onOkayClicked(view: View) {
        when (binding.btnOkay.text.toString()) {
            getString(R.string.accept) -> {
                if (from?.toString()
                        .equals(Constants.TAG_NEED) || bookingType.equals(Constants.TAG_USER_NEEDS)
                ) {
                    val jsonObject = JSONObject()
                    jsonObject.put(Constants.TAG_TYPE, SocketIO.ACCEPT_NEED)
                    jsonObject.put(Constants.TAG_USER_ID, bookingResponse?.user?.userId)
                    jsonObject.put(Constants.TAG_BOOKING_ID, bookingId)
                    jsonObject.put(Constants.TAG_PRICE, bookingResponse?.total)
                    jsonObject.put(Constants.TAG_TASKER_ID, GetSet.getUserId())
                    SocketIO.getInstance(this)?.sendSocket(jsonObject)
                    sendBookingMessage()
                } else {
                    changeBookingStatus(BookingStatus.TAG_ACCEPTED)
                }
            }
            getString(R.string.chat) -> {
                when {
                    from?.toString().equals(Constants.TAG_CHAT) -> {
                        finish()
                    }
                    chatId.isNullOrEmpty() -> {
                        createChat(true, true)
                    }
                    else -> {
                        getChatInfo()
                    }
                }
            }
            getString(R.string.start) -> {
                if (bookingResponse?.bookingStatus == BookingStatus.TAG_PAID) {
                    changeBookingStatus(BookingStatus.TAG_STARTED)
                } else {
                    AppUtils.makeToast(getString(R.string.user_not_paid_yet))
                }
            }
            getString(R.string.complete) -> {
                openOtpDialog()
            }
            else -> {

            }
        }
    }

    fun onCancelClicked(view: View) {
        when (binding.btnCancel.text.toString()) {
            getString(R.string.cancel) -> {
                openStatusAlertDialog(
                    getString(R.string.are_you_sure_want_to_cancel_this_service),
                    BookingStatus.TAG_CANCELLED
                )
            }
            getString(R.string.chat) -> {
                when {
                    from?.toString().equals(Constants.TAG_CHAT) -> {
                        finish()
                    }
                    chatId.isNullOrEmpty() -> {
                        createChat(true, true)
                    }
                    else -> {
                        getChatInfo()
                    }
                }
            }
            getString(R.string.quote_price) -> {
                openQuotePriceDialog()
            }
            else -> {

            }
        }
    }

    private fun openStatusAlertDialog(message: String, status: String) {
        var dialogBinding = BottomDialogAcceptPriceBinding.inflate(layoutInflater)
        var bottomAcceptDialog = BottomSheetDialog(this, R.style.BottomSheetDialog)
        bottomAcceptDialog.setContentView(dialogBinding.root)
        bottomAcceptDialog.setOnShowListener { dialogInterface ->
            val dialog = dialogInterface as BottomSheetDialog
            val bottomSheet = dialog.findViewById<View>(R.id.design_bottom_sheet)
            if (bottomSheet != null) {
                dialog.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
                BottomSheetBehavior.from(bottomSheet).state =
                    BottomSheetBehavior.STATE_EXPANDED
                BottomSheetBehavior.from(bottomSheet).skipCollapsed = true
                BottomSheetBehavior.from(bottomSheet).isHideable = true
            }
        }

        bottomAcceptDialog.setOnDismissListener { dialogInterface ->
            val dialog = dialogInterface as BottomSheetDialog
            val bottomSheet = dialog.findViewById<View>(R.id.design_bottom_sheet)
            if (bottomSheet != null) {
                dialog.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN)
                BottomSheetBehavior.from(bottomSheet).state =
                    BottomSheetBehavior.STATE_COLLAPSED
                BottomSheetBehavior.from(bottomSheet).skipCollapsed = true
                BottomSheetBehavior.from(bottomSheet).isHideable = true
            }
        }
        if (LocaleManager.isRTL()) {
            dialogBinding.btnAccept.background =
                ContextCompat.getDrawable(mContext, R.drawable.bottom_btn_left)
            dialogBinding.btnAccept.backgroundTintList =
                ContextCompat.getColorStateList(
                    this@TaskerBookingDetailsActivity,
                    R.color.colorPrimary
                )
            dialogBinding.btnCancel.background =
                ContextCompat.getDrawable(mContext, R.drawable.bottom_btn_right)
            dialogBinding.btnCancel.backgroundTintList =
                ContextCompat.getColorStateList(
                    this@TaskerBookingDetailsActivity,
                    R.color.colorPrimaryDark
                )
        } else {
            dialogBinding.btnAccept.background =
                ContextCompat.getDrawable(mContext, R.drawable.bottom_btn_right)
            dialogBinding.btnAccept.backgroundTintList =
                ContextCompat.getColorStateList(
                    this@TaskerBookingDetailsActivity,
                    R.color.colorPrimary
                )
            dialogBinding.btnCancel.background =
                ContextCompat.getDrawable(mContext, R.drawable.bottom_btn_left)
            dialogBinding.btnCancel.backgroundTintList =
                ContextCompat.getColorStateList(
                    this@TaskerBookingDetailsActivity,
                    R.color.colorPrimaryDark
                )
        }
        dialogBinding.txtMessage.text = message
        dialogBinding.btnAccept.text = getString(R.string.okay)
        dialogBinding.btnAccept.setOnClickListener(View.OnClickListener {
            bottomAcceptDialog.dismiss()
            changeBookingStatus(status)
        })
        dialogBinding.btnCancel.setOnClickListener(View.OnClickListener {
            bottomAcceptDialog.dismiss()
        })
        if (!bottomAcceptDialog.isShowing)
            bottomAcceptDialog.show()
    }

    fun onProfileClicked(view: View) {
        /*if (bookingResponse != null) {
            val intent = Intent(this, ViewTaskerActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            intent.putExtra(Constants.TAG_TASKER_ID, bookingResponse?.user?.userId)
            intent.putExtra(Constants.TAG_TOTAL, bookingResponse?.total.toString())
            intent.putExtra(Constants.TAG_FROM, Constants.TAG_BOOKING)
            startActivity(intent)
        }*/
    }

    private fun sendBookingMessage() {
        val bookingObject = getBookingObject(
            MessageType.TAG_ACCEPT,
            bookingResponse?.price.toString(),
            getString(R.string.accepted)
        )
        AppUtils.makeToast(getString(R.string.message_sent_successfully))
        SocketIO.getInstance(this)?.sendSocket(bookingObject)
        bookingResponse?.bookingStatus = BookingStatus.TAG_ACCEPTED
        setBottomButton(bookingResponse)
    }

    private fun getBookingObject(
        messageType: String,
        quotePrice: String,
        message: String
    ): JSONObject {
        val jsonObject = JSONObject()
        jsonObject.put(Constants.TAG_TYPE, SocketIO.BOOKING_CHAT)
        jsonObject.put(Constants.TAG_USER_ID, GetSet.getUserId())
        jsonObject.put(Constants.TAG_USER_NAME, GetSet.getName())
        jsonObject.put(Constants.TAG_USER_IMAGE, GetSet.getUserImage())
        jsonObject.put(Constants.TAG_RECEIVER_ID, bookingResponse?.user?.userId)
        jsonObject.put(Constants.TAG_CHAT_ID, chatId)
        jsonObject.put(
            Constants.TAG_MESSAGE_ID,
            GetSet.getUserId() + System.currentTimeMillis().toString()
        )
        jsonObject.put(Constants.TAG_DATE, DateUtils.getInUTCFormat(System.currentTimeMillis()))
        jsonObject.put(Constants.TAG_MESSAGE_TYPE, messageType)
        val messageObject = JSONObject()
        messageObject.put(Constants.TAG_MESSAGE, message)
        messageObject.put(Constants.TAG_ATTACHMENT, "")
        messageObject.put(Constants.TAG_LAT, "")
        messageObject.put(Constants.TAG_LON, "")
        messageObject.put(Constants.TAG_BOOKING_ID, bookingId)
        messageObject.put(Constants.TAG_QUOTE_PRICE, quotePrice)
        messageObject.put(Constants.TAG_IS_ACTIVE, false)
        messageObject.put(Constants.TAG_MESSAGE_TYPE, messageType)
        jsonObject.put(Constants.TAG_MESSAGE, messageObject)
        return jsonObject
    }

    private fun openQuotePriceDialog() {
        val dialogBinding = BottomDialogQuotePriceBinding.inflate(layoutInflater)
        val bottomQuoteDialog = BottomSheetDialog(this, R.style.BottomSheetDialog)
        bottomQuoteDialog.setContentView(dialogBinding.root)
        bottomQuoteDialog.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        bottomQuoteDialog.setOnShowListener { dialogInterface ->
            val dialog = dialogInterface as BottomSheetDialog
            val bottomSheet = dialog.findViewById<View>(R.id.design_bottom_sheet)
            if (bottomSheet != null) {
                BottomSheetBehavior.from(bottomSheet).state =
                    BottomSheetBehavior.STATE_EXPANDED
                BottomSheetBehavior.from(bottomSheet).skipCollapsed = true
                BottomSheetBehavior.from(bottomSheet).isHideable = true
            }
        }

        bottomQuoteDialog.setOnDismissListener { dialogInterface ->
            val dialog = dialogInterface as BottomSheetDialog
            val bottomSheet = dialog.findViewById<View>(R.id.design_bottom_sheet)
            if (bottomSheet != null) {
                BottomSheetBehavior.from(bottomSheet).state =
                    BottomSheetBehavior.STATE_COLLAPSED
                BottomSheetBehavior.from(bottomSheet).skipCollapsed = true
                BottomSheetBehavior.from(bottomSheet).isHideable = true
            }
        }

        if (!bottomQuoteDialog.isShowing) bottomQuoteDialog.show()
        dialogBinding.txtAskPrice.text =
            com.app.tudoayuda.api.AdminData.currencySymbol + bookingResponse?.price.toString()
        Glide.with(this.applicationContext)
            .load(serviceList[0].serviceImage)
            .error(AppUtils.getPlaceHolderImage())
            .placeholder(AppUtils.getErrorImage())
            .into(dialogBinding.serviceImage)
        dialogBinding.txtServiceName.text = serviceList[0].serviceName
        dialogBinding.txtCurrency.text = com.app.tudoayuda.api.AdminData.currencySymbol
        dialogBinding.edtAmount.filters = arrayOf<InputFilter>(
            AppUtils.DecimalDigitsInputFilter(com.app.tudoayuda.api.AdminData.beforeDecimal, com.app.tudoayuda.api.AdminData.afterDecimal)
        )
        dialogBinding.edtAmount.hint = Editable.Factory.getInstance()
            .newEditable(getString(R.string.minimum_price_description) + " (" + com.app.tudoayuda.api.AdminData.currencySymbol + com.app.tudoayuda.api.AdminData.minimumPaymentPrice + ")")
        dialogBinding.edtAmount.text =
            Editable.Factory.getInstance().newEditable(bookingResponse?.price.toString())
        dialogBinding.btnSend.setOnClickListener(View.OnClickListener {
            when {
                TextUtils.isEmpty(dialogBinding.edtAmount.text) -> {
                    dialogBinding.edtAmount.error = getString(R.string.enter_amount)
                }
                dialogBinding.edtAmount.text.toString()
                    .toDouble() < com.app.tudoayuda.api.AdminData.minimumPaymentPrice.toDouble() -> {
                    dialogBinding.edtAmount.error =
                        getString(R.string.minimum_price_description) + " (" + com.app.tudoayuda.api.AdminData.currencySymbol + com.app.tudoayuda.api.AdminData.minimumPaymentPrice + ")"
                }
                TextUtils.isEmpty(dialogBinding.edtMessage.text) -> {
                    dialogBinding.edtMessage.error = getString(R.string.enter_message)
                }
                else -> {
                    if (chatId.isNullOrEmpty()) {
                        getChatId(
                            AppUtils.getNumberFormat()
                                ?.format(dialogBinding.edtAmount.text.toString().toDouble())
                                .toString(),
                            dialogBinding.edtMessage.text.toString()
                        )
                    } else {
                        val jsonObject = AppUtils.getTaskerQuoteObject(
                            this,
                            chatId.toString(),
                            bookingId.toString(),
                            bookingResponse?.user?.userId.toString(),
                            MessageType.TAG_QUOTE,
                            getString(R.string.quoted_price)
                                    + " " + com.app.tudoayuda.api.AdminData.currencySymbol + AppUtils.getNumberFormat()
                                ?.format(dialogBinding.edtAmount.text.toString().toDouble())
                                .toString()
                                    + " " + getString(R.string.for_your_booking),
                            dialogBinding.edtMessage.text.toString(),
                            true.toString(),
                            AppUtils.getNumberFormat()
                                ?.format(dialogBinding.edtAmount.text.toString().toDouble())
                                .toString()
                        )
                        SocketIO.getInstance(this)?.sendSocket(jsonObject)
                        AppUtils.makeToast(resources.getString(R.string.message_sent_successfully))
                    }
                    bottomQuoteDialog.dismiss()
                }
            }
        })
        if (!bottomQuoteDialog.isShowing)
            bottomQuoteDialog.show()
    }

    private fun openOtpDialog() {
        val otpDialogBinding = BottomDialogOtpBinding.inflate(layoutInflater)
        val bottomOtpDialog = BottomSheetDialog(this, R.style.BottomSheetDialog)
        bottomOtpDialog.setContentView(otpDialogBinding.root)
        bottomOtpDialog.setCancelable(true)

        bottomOtpDialog.setOnShowListener { dialogInterface ->
            val dialog = dialogInterface as BottomSheetDialog
            val bottomSheet = dialog.findViewById<View>(R.id.design_bottom_sheet)
            if (bottomSheet != null) {
                otpDialogBinding.edtOTP.text?.clear()
                dialog.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
                BottomSheetBehavior.from(bottomSheet).state =
                    BottomSheetBehavior.STATE_EXPANDED
                BottomSheetBehavior.from(bottomSheet).skipCollapsed = true
                BottomSheetBehavior.from(bottomSheet).isHideable = true
            }
        }

        bottomOtpDialog.setOnDismissListener { dialogInterface ->
            val dialog = dialogInterface as BottomSheetDialog
            val bottomSheet = dialog.findViewById<View>(R.id.design_bottom_sheet)
            if (bottomSheet != null) {
                dialog.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN)
                BottomSheetBehavior.from(bottomSheet).state =
                    BottomSheetBehavior.STATE_COLLAPSED
                BottomSheetBehavior.from(bottomSheet).skipCollapsed = true
                BottomSheetBehavior.from(bottomSheet).isHideable = true
            }
        }
        otpDialogBinding.btnDone.setOnClickListener(View.OnClickListener {
            if (TextUtils.isEmpty(otpDialogBinding.edtOTP.text)) {
                otpDialogBinding.edtOTP.error = getString(R.string.enter_otp)
            } else {
                otp = otpDialogBinding.edtOTP.text.toString()
                changeBookingStatus(BookingStatus.TAG_COMPLETED)
                bottomOtpDialog.dismiss()
            }
        })
        if (!bottomOtpDialog.isShowing) bottomOtpDialog.show()
    }

    override fun onItemClicked(obj: Any?, itemType: String, position: Int) {

    }

    private fun getChatInfo() {
        if (NetworkStatus.isConnected) {
            showLoading()
            val requestMap: HashMap<String, String> = HashMap()
            requestMap[Constants.TAG_USER_ID] = GetSet.getUserId()
            requestMap[Constants.TAG_CHAT_ID] = chatId.toString()
            val call: Call<ChatInfoResponse> =
                if (PrefUtils.getString(Constants.TAG_USER_TYPE, "")
                        .toString() == Constants.TAG_USER
                ) {
                    apiInterface.getChatInfo(requestMap)
                } else {
                    apiInterface.getTaskerChatInfo(requestMap)
                }

            call.enqueue(object : Callback<ChatInfoResponse> {
                override fun onResponse(
                    call: Call<ChatInfoResponse>,
                    response: Response<ChatInfoResponse>
                ) {
                    if (response.isSuccessful) {
                        if (response.body()?.statusCode == ApiConstants.OK) {
                            val chatResponse = response.body()
                            try {
                                hideLoading()
                                val intent =
                                    Intent(
                                        this@TaskerBookingDetailsActivity,
                                        ChatActivity::class.java
                                    )
                                intent.putExtra(Constants.TAG_FROM, Constants.TAG_BOOKING)
                                intent.putExtra(
                                    Constants.TAG_CATEGORY_TYPE,
                                    bookingResponse?.categoryType
                                )
                                intent.putExtra(Constants.TAG_BOOKING_ID, bookingId)
                                intent.putExtra(Constants.TAG_CHAT_ID, chatId)
                                intent.putExtra(Constants.TAG_RECEIVER_ID, chatResponse?.userId)
                                intent.putExtra(
                                    Constants.TAG_RECEIVER_NAME,
                                    chatResponse?.name
                                )
                                intent.putExtra(
                                    Constants.TAG_RECEIVER_IMAGE,
                                    chatResponse?.userImage
                                )
                                intent.putExtra(
                                    Constants.TAG_BLOCKED,
                                    chatResponse?.block
                                )
                                intent.putExtra(
                                    Constants.TAG_BLOCKED_BY, if (chatResponse?.blockedBy != null)
                                        chatResponse.blockedBy else null
                                )
                                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                                startActivity(intent)
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                        } else if (response.body()?.statusCode == ApiConstants.UNAUTHORIZED) {
                            GetSet.logout(this@TaskerBookingDetailsActivity)
                        } else {
                            AppUtils.makeToast(
                                getString(R.string.something_went_wrong)
                            )
                        }
                    } else {
                        AppUtils.makeToast(getString(R.string.something_went_wrong))
                    }
                }

                override fun onFailure(call: Call<ChatInfoResponse>, t: Throwable) {
                    t.printStackTrace()
                    call.cancel()
                }

            })
        } else {
            onNetworkStateChanged(false)
        }
    }

    private fun getChatId(amount: String, message: String) {
        if (NetworkStatus.isConnected) {
            val call: Call<HashMap<String, String>> =
                apiInterface.createTaskerChat(GetSet.getUserId(), bookingId.toString())

            call.enqueue(object : Callback<HashMap<String, String>> {
                override fun onResponse(
                    call: Call<HashMap<String, String>>,
                    response: Response<HashMap<String, String>>
                ) {
                    if (response.isSuccessful) {
                        if (response.body()?.get(ApiConstants.TAG_STATUS_CODE)
                                ?.toInt() == ApiConstants.OK
                        ) {
                            val chatResponse = response.body()
                            chatId = chatResponse?.get(Constants.TAG_CHAT_ID)
                            val jsonObject = AppUtils.getTaskerQuoteObject(
                                mContext,
                                chatId.toString(),
                                bookingId.toString(),
                                bookingResponse?.user?.userId.toString(),
                                MessageType.TAG_QUOTE,
                                getString(R.string.quoted_price)
                                        + " " + com.app.tudoayuda.api.AdminData.currencySymbol + amount
                                        + " " + getString(R.string.for_your_booking),
                                message,
                                true.toString(),
                                amount
                            )
                            SocketIO.getInstance(mContext)?.sendSocket(jsonObject)
                            AppUtils.makeToast(getString(R.string.message_sent_successfully))
                        } else if (response.body()?.get(ApiConstants.TAG_STATUS_CODE)
                                ?.toInt() == ApiConstants.UNAUTHORIZED
                        ) {
                            GetSet.logout(this@TaskerBookingDetailsActivity)
                        } else {
                            AppUtils.makeToast(
                                getString(R.string.something_went_wrong)
                            )
                        }
                    } else {
                        AppUtils.makeToast(getString(R.string.something_went_wrong))
                    }
                }

                override fun onFailure(call: Call<HashMap<String, String>>, t: Throwable) {
                    t.printStackTrace()
                    call.cancel()
                }

            })
        } else {
            onNetworkStateChanged(false)
        }
    }

    private fun createChat(showLoading: Boolean, goToChat: Boolean) {
        if (NetworkStatus.isConnected) {
            if (showLoading)
                showLoading()
            val call: Call<HashMap<String, String>> =
                apiInterface.createTaskerChat(GetSet.getUserId(), bookingId.toString())

            call.enqueue(object : Callback<HashMap<String, String>> {
                override fun onResponse(
                    call: Call<HashMap<String, String>>,
                    response: Response<HashMap<String, String>>
                ) {
                    if (response.isSuccessful) {
                        if (response.body()?.get(ApiConstants.TAG_STATUS_CODE)
                                ?.toInt() == ApiConstants.OK
                        ) {
                            val chatResponse = response.body()
                            chatId = chatResponse?.get(Constants.TAG_CHAT_ID)
                            if (goToChat)
                                getChatInfo()
                        } else if (response.body()?.get(ApiConstants.TAG_STATUS_CODE)
                                ?.toInt() == ApiConstants.UNAUTHORIZED
                        ) {
                            GetSet.logout(this@TaskerBookingDetailsActivity)
                        } else {
                            AppUtils.makeToast(
                                getString(R.string.something_went_wrong)
                            )
                        }
                    } else {
                        AppUtils.makeToast(getString(R.string.something_went_wrong))
                    }
                }

                override fun onFailure(call: Call<HashMap<String, String>>, t: Throwable) {
                    t.printStackTrace()
                    call.cancel()
                }

            })
        } else {
            onNetworkStateChanged(false)
        }
    }

    private fun changeBookingStatus(status: String) {
        if (NetworkStatus.isConnected) {
            showLoading()
            val requestMap: HashMap<String, String> = HashMap()
            requestMap[Constants.TAG_USER_ID] = GetSet.getUserId()
            requestMap[Constants.TAG_STATUS] = status
            requestMap[Constants.TAG_BOOKING_ID] = bookingId.toString()
            if (status == BookingStatus.TAG_ACCEPTED) {
                requestMap[Constants.TAG_PRICE] = bookingResponse?.total.toString()
            } else if (status == BookingStatus.TAG_COMPLETED) {
                requestMap[Constants.TAG_OTP] = otp.toString()
            }
            val call: Call<HashMap<String, String>> =
                apiInterface.changeTaskerBookStatus(requestMap)
            call.enqueue(object : Callback<HashMap<String, String>> {
                override fun onResponse(
                    call: Call<HashMap<String, String>>,
                    response: Response<HashMap<String, String>>
                ) {
                    hideLoading()
                    if (response.isSuccessful) {
                        val responseMap = response.body()
                        if (responseMap?.get(ApiConstants.TAG_STATUS_CODE)
                                ?.toInt() == ApiConstants.OK
                        ) {
                            bookingResponse?.bookingStatus = status
                            otp = null
                            if (status == BookingStatus.TAG_COMPLETED && (from.equals(Constants.TAG_ONGOING) ||
                                        from.equals(BookingStatus.TAG_COMPLETED))
                            ) {
                                resultCode = RESULT_OK
                            }
                            setBottomButton(bookingResponse)
                            AppUtils.makeToast(
                                response.body()?.get(ApiConstants.TAG_MESSAGE).toString()
                            )
                        } else if (responseMap?.get(ApiConstants.TAG_STATUS_CODE)
                                ?.toInt() == ApiConstants.INVALID_REQUEST
                        ) {
                            try {
                                if (responseMap.containsKey("booking_status")) {
                                    val bookingStatus = responseMap["booking_status"].toString()
                                    bookingResponse?.bookingStatus = bookingStatus
                                    setBottomButton(bookingResponse)
                                    AppUtils.makeToast(
                                        response.body()?.get(ApiConstants.TAG_MESSAGE).toString()
                                    )
                                } else {
                                    AppUtils.makeToast(
                                        response.body()?.get(ApiConstants.TAG_MESSAGE).toString()
                                    )
                                }
                            } catch (e: Exception) {
                                e.printStackTrace()
                                AppUtils.makeToast(
                                    response.body()?.get(ApiConstants.TAG_MESSAGE).toString()
                                )
                            }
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

    override fun onBackPressed() {
        if (isTaskRoot) {
            val i = Intent(this, HomeActivity::class.java)
            i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            startActivity(i)
            finish()
        } else if (bookingResponse?.bookingStatus == BookingStatus.TAG_COMPLETED && from.equals(
                Constants.TAG_ONGOING
            )
        ) {
            setResult(resultCode)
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

    override fun onNetworkStateChanged(isConnected: Boolean) {
        AppUtils.showNoInternetSnack(this, binding.parentLay, isConnected)
    }

}