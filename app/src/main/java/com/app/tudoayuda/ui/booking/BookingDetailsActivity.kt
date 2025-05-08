package com.app.tudoayuda.ui.booking

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Rect
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.InputFilter
import android.text.TextUtils
import android.util.Log
import android.util.Log.*
import android.view.View
import android.view.WindowManager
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
import com.app.tudoayuda.databinding.ActivityUserBookingDetailsBinding
import com.app.tudoayuda.databinding.BottomDialogAcceptPriceBinding
import com.app.tudoayuda.databinding.BottomDialogRewardBinding
import com.app.tudoayuda.helper.LocaleManager
import com.app.tudoayuda.helper.callback.OnItemClicked
import com.app.tudoayuda.helper.connectivity.NetworkStatus
import com.app.tudoayuda.livedata.IDemandViewModel
import com.app.tudoayuda.model.*
import com.app.tudoayuda.ui.DialogLoadingProgress
import com.app.tudoayuda.ui.home.HomeActivity
import com.app.tudoayuda.ui.home.chat.ChatActivity
import com.app.tudoayuda.ui.home.profile.tasker.ViewTaskerActivity
import com.app.tudoayuda.ui.location.MapsActivity
import com.app.tudoayuda.ui.payment.AddCardAct

import com.app.tudoayuda.ui.review.RatingActivity
import com.app.tudoayuda.utils.*
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class BookingDetailsActivity : BaseActivity(), OnItemClicked {
    companion object {
        val TAG = BookingDetailsActivity::class.java.simpleName
    }

    private lateinit var binding: ActivityUserBookingDetailsBinding
    private lateinit var mContext: Context
    private lateinit var apiInterface: ApiInterface
    private var bookingId: String? = null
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
    private var serviceTotal: Double = 0.0
    private var commissionTotal: Double = 0.0
    private var taxTotal: Double = 0.0
    private var price: Double = 0.0
    private var finalTotal: Double = 0.0
    private var today: Long = 0
    private var todayPair: Pair<Long, Long>? = null
    private lateinit var dialogLoading: DialogLoadingProgress
    private lateinit var viewModel: IDemandViewModel
    private var bookingResponse: BookingDetailsResponse? = null
    private lateinit var bottomRewardDialog: BottomSheetDialog
    private lateinit var rewardDialogBinding: BottomDialogRewardBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityUserBookingDetailsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        initValues()
        initView()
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
        if (from != null && (from.equals(Constants.TAG_PROFESSIONAL) || from.equals(Constants.TAG_MARKETPLACE))
            || from.equals(Constants.TAG_HIRE)
        ) {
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
        binding.ratingLay.visibility = View.GONE
        dialogLoading = DialogLoadingProgress()
        binding.toolBar.txtTitle.text = getString(R.string.booking_details)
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
            BookingServicesAdapter(this, serviceList, this, "")
        binding.rvServices.adapter = servicesAdapter
        servicesAdapter?.notifyDataSetChanged()

        if (from != null && (from.equals(Constants.TAG_PROFESSIONAL) || from.equals(Constants.TAG_MARKETPLACE)
                    || from.equals(Constants.TAG_HIRE))
        ) {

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

            //Toast.makeText(applicationContext,bookingId+" ",Toast.LENGTH_LONG).show()
            e("bookingdetails params "," - "+bookingId+" usertype  "+PrefUtils.getString(Constants.TAG_USER_TYPE, ""))
            viewModel.getBookingDetailsRepo(
                bookingId.toString(),
                PrefUtils.getString(Constants.TAG_USER_TYPE, "").toString()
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
        binding.ratingLay.visibility = View.VISIBLE
        binding.otpLay.visibility = View.VISIBLE
        binding.txtOtp.text = response.otp
        try {
            Log.e("settlementt","-"+bookingResponse!!.settlement)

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
        initBottomSheet(response.tasker)

        Glide.with(this.applicationContext)
            .load(response.tasker.userImage)
            .placeholder(AppUtils.getProfilePlaceHolder())
            .error(AppUtils.getProfilePlaceHolder())
            .into(binding.taskerImage)
        binding.txtName.text = response.tasker.name
        binding.txtReviews.text = response.tasker.rating.toString()
        binding.txtReviewsCount.text =
            "(" + response.tasker.reviews.toString() + " " + getString(R.string.reviews) + ")"
        binding.txtJobsCount.text =
            Editable.Factory.getInstance()
                .newEditable(response.tasker.completedTasks.toString() + " " + getString(R.string.jobs))
        var phone = AppUtils.getFormattedPhoneNumber(response.tasker.phone)
        binding.txtMobile.text = phone
        binding.txtMobile.setOnClickListener(View.OnClickListener {
                                val callIntent = Intent(Intent.ACTION_DIAL)
                                callIntent.data =
                                    Uri.parse("tel:" + response.tasker.phone)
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

    private fun setLocationView(bookingResponse: BookingDetailsResponse?) {
        binding.toolBar.btnSettings.setImageDrawable(
            ContextCompat.getDrawable(
                mContext,
                R.drawable.track
            )!!
        )
        binding.toolBar.btnSettings.setOnClickListener(View.OnClickListener {
            trackLocation()
        })
        binding.toolBar.btnSettings.visibility = View.GONE
        when (bookingResponse?.locationType) {
            LocationType.Remote -> {
                binding.locationLay.visibility = View.GONE
                binding.destLocationLay.visibility = View.GONE
                binding.toolBar.btnSettings.visibility = View.GONE
            }
            LocationType.Transport -> {
                binding.locationLay.visibility = View.VISIBLE
                binding.destLocationLay.visibility = View.VISIBLE
                binding.labelLocation.text = getString(R.string.pickup)
                binding.labelDestLocation.text = getString(R.string.drop)
                binding.txtLocation.text = bookingResponse.sourceLocation
                binding.txtDestLocation.text = bookingResponse.destLocation
                if (bookingResponse.bookingStatus == BookingStatus.TAG_STARTED) {
                    binding.toolBar.btnSettings.visibility =
                        if (com.app.tudoayuda.api.AdminData.LIVE_TRACKING) View.VISIBLE else View.GONE
                }
            }
            else -> { // LocationType.Home
                binding.locationLay.visibility = View.VISIBLE
                binding.txtLocation.text = bookingResponse?.sourceLocation
                binding.destLocationLay.visibility = View.GONE
                if (bookingResponse?.bookingStatus == BookingStatus.TAG_STARTED) {
                    binding.toolBar.btnSettings.visibility =
                        if (com.app.tudoayuda.api.AdminData.LIVE_TRACKING) View.VISIBLE else View.GONE
                }
            }
        }
    }

    private fun trackLocation() {
        when (bookingResponse?.locationType) {
            LocationType.Remote -> {
                binding.locationLay.visibility = View.GONE
                binding.destLocationLay.visibility = View.GONE
            }
            LocationType.Transport -> {
                val intent: Intent = Intent(mContext, MapsActivity::class.java)
                intent.putExtra(Constants.TAG_FROM, Constants.TAG_TRACK)
                intent.putExtra(Constants.TAG_TASKER_ID, bookingResponse?.tasker?.userId)
                intent.putExtra(Constants.TAG_LOCATION_TYPE, bookingResponse?.locationType)
                intent.putExtra(Constants.TAG_LOCATION, bookingResponse?.sourceLocation)
                intent.putExtra(Constants.TAG_LAT, bookingResponse?.sourceLat?.toDouble())
                intent.putExtra(Constants.TAG_LON, bookingResponse?.sourceLng?.toDouble())
                intent.putExtra(Constants.TAG_DEST_LOCATION, bookingResponse?.destLocation)
                intent.putExtra(Constants.TAG_DEST_LAT, bookingResponse?.destLat?.toDouble())
                intent.putExtra(Constants.TAG_DEST_LON, bookingResponse?.destLng?.toDouble())
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                startActivity(intent)
            }
            else -> { // SealedClass.LocationType.Home
                val intent: Intent = Intent(mContext, MapsActivity::class.java)
                intent.putExtra(Constants.TAG_FROM, Constants.TAG_TRACK)
                intent.putExtra(Constants.TAG_TASKER_ID, bookingResponse?.tasker?.userId)
                intent.putExtra(Constants.TAG_LOCATION_TYPE, bookingResponse?.locationType)
                intent.putExtra(Constants.TAG_LOCATION, bookingResponse?.sourceLocation)
                intent.putExtra(Constants.TAG_LAT, bookingResponse?.sourceLat?.toDouble())
                intent.putExtra(Constants.TAG_LON, bookingResponse?.sourceLng?.toDouble())
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                startActivity(intent)
            }
        }
    }

    private fun initBottomSheet(tasker: BookingDetailsResponse.Tasker) {
        rewardDialogBinding = BottomDialogRewardBinding.inflate(layoutInflater)
        bottomRewardDialog = BottomSheetDialog(this, R.style.BottomSheetDialog)
        bottomRewardDialog.setContentView(rewardDialogBinding.root)
        bottomRewardDialog.setCancelable(true)

        Glide.with(this.applicationContext)
            .load(tasker.userImage)
            .placeholder(AppUtils.getProfilePlaceHolder())
            .error(AppUtils.getProfilePlaceHolder())
            .into(rewardDialogBinding.profileImage)
        rewardDialogBinding.txtCurrency.text = com.app.tudoayuda.api.AdminData.currencySymbol
        rewardDialogBinding.txtName.text = tasker.name
        rewardDialogBinding.ratingBar.rating = tasker.rating

        bottomRewardDialog.setOnShowListener { dialogInterface ->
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

        bottomRewardDialog.setOnDismissListener { dialogInterface ->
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
                            .equals(Constants.TAG_NEED) || response.bookingType == Constants.TAG_USER_NEEDS
                    ) {

                    } else if (!from?.toString().equals(Constants.TAG_VIEW)) {
                        if (response.categoryType == Constants.TAG_PROFESSIONAL) {
                            setOkayCancelButton(getString(R.string.cancel), getString(R.string.pay))
                        } else if (response.categoryType == Constants.TAG_MARKETPLACE) {
                            setOkayCancelButton(
                                getString(R.string.cancel),
                                getString(R.string.chat)
                            )
                        }
                    }
                }
                BookingStatus.TAG_ACCEPTED -> {
                    binding.txtBookingStatus.text = getString(R.string.accepted)
                    binding.txtBookingStatus.setTextColor(
                        ContextCompat.getColor(
                            mContext,
                            R.color.colorGreenText
                        )
                    )
                    if (!from?.toString().equals(Constants.TAG_VIEW)) {
                        if (response.bookingType == Constants.TAG_USER_NEEDS) {
                            setOkayCancelButton(
                                getString(R.string.chat),
                                getString(R.string.pay)
                            )
                        } else {
                            if (response.categoryType == Constants.TAG_MARKETPLACE) {
                                setOkayCancelButton(
                                    getString(R.string.chat),
                                    getString(R.string.pay)
                                )
                            }
                        }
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
                    if (from?.toString().equals(Constants.TAG_NEED) ||
                        response.bookingType == Constants.TAG_USER_NEEDS
                    ) {
                        setOkayButton(getString(R.string.chat))
                    } else {
                        if (!from?.toString().equals(Constants.TAG_VIEW)) {
                            if (response.categoryType == Constants.TAG_MARKETPLACE) {
                                setOkayButton(getString(R.string.chat))
                            } else {
                                setOkayCancelButton(
                                    getString(R.string.cancel),
                                    getString(R.string.chat)
                                )
                            }
                        }
                    }
                }
                BookingStatus.TAG_STARTED -> {
                    binding.txtBookingStatus.text = getString(R.string.paid)
                    binding.txtBookingStatus.setTextColor(
                        ContextCompat.getColor(
                            mContext,
                            R.color.colorPending
                        )
                    )
                    if (from?.toString()
                            .equals(Constants.TAG_NEED) || response.bookingType == Constants.TAG_USER_NEEDS
                    ) {
                        setOkayButton(getString(R.string.chat))
                    } else {
                        if (!from?.toString().equals(Constants.TAG_VIEW)) {
                            setOkayButton(getString(R.string.chat))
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
                    if (!from?.toString().equals(Constants.TAG_VIEW)) {
                        setRatingButtons()
                    }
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
                    binding.txtBookingStatus.text =
                        getString(R.string.cancelled) + "-" + getString(R.string.amount_refunded)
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

    private fun setRatingButtons() {
        try {
            if (bookingResponse!!.reward.status) {
                if (bookingResponse!!.review.status) {
                    setCancelButton(getString(R.string.edit_review))
                } else {
                    setCancelButton(getString(R.string.review))
                }
            } else {
                if(bookingResponse?.settlement.equals("true")){
                    if (bookingResponse!!.review.status) {
                        setCancelButton(getString(R.string.edit_review))
                    } else {
                        setCancelButton(getString(R.string.review))
                    }
                }
                else if (bookingResponse!!.review.status) {
                    setOkayCancelButton(
                        getString(R.string.edit_review),
                        getString(R.string.tips)
                    )
                } else {
                    setOkayCancelButton(
                        getString(R.string.review),
                        getString(R.string.tips)
                    )
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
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
                    this@BookingDetailsActivity,
                    R.color.colorPrimary
                )
            binding.btnCancel.background =
                ContextCompat.getDrawable(mContext, R.drawable.bottom_btn_right)
            binding.btnCancel.backgroundTintList =
                ContextCompat.getColorStateList(
                    this@BookingDetailsActivity,
                    R.color.colorPrimaryDark
                )
        } else {
            binding.btnOkay.background =
                ContextCompat.getDrawable(mContext, R.drawable.bottom_btn_right)
            binding.btnOkay.backgroundTintList =
                ContextCompat.getColorStateList(
                    this@BookingDetailsActivity,
                    R.color.colorPrimary
                )
            binding.btnCancel.background =
                ContextCompat.getDrawable(mContext, R.drawable.bottom_btn_left)
            binding.btnCancel.backgroundTintList =
                ContextCompat.getColorStateList(
                    this@BookingDetailsActivity,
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
                this@BookingDetailsActivity,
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
                this@BookingDetailsActivity,
                R.color.colorPrimaryDark
            )
    }

    fun onOkayClicked(view: View) {
        when (binding.btnOkay.text.toString()) {
            getString(R.string.pay) -> {
                val intent = Intent(this, AddCardAct::class.java)
                intent.putExtra(Constants.TAG_FROM, from)
                intent.putExtra(Constants.TAG_PAYMENT_FOR, bookingResponse?.categoryType)
                intent.putExtra(Constants.TAG_BOOKING_ID, bookingId)
                intent.putExtra(
                    Constants.TAG_AMOUNT, bookingResponse?.total.toString()
                )
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                startActivity(intent)
            }
            getString(R.string.tips) -> {
                openRewardDialog()
            }
            getString(R.string.chat) -> {
                when {
                    from?.toString().equals(Constants.TAG_CHAT) -> {
                        finish()
                    }
                    chatId.isNullOrEmpty() -> {
                        createChat()
                    }
                    else -> {
                        getChatInfo()
                    }
                }
            }

        }
    }

    fun onCancelClicked(view: View) {
        val status = binding.btnCancel.text.toString()
        if (status == getString(R.string.chat)) {
            when {
                from?.toString().equals(Constants.TAG_CHAT) -> {
                    finish()
                }
                chatId.isNullOrEmpty() -> {
                    createChat()
                }
                else -> {
                    getChatInfo()
                }
            }
        } else if (status == getString(R.string.review) || status == getString(R.string.edit_review)) {
            val intent = Intent(this, RatingActivity::class.java)
            intent.putExtra(Constants.TAG_FROM, Constants.TAG_PROFESSIONAL)
            intent.putExtra(Constants.TAG_BOOKING_ID, bookingId)
            intent.putExtra(Constants.TAG_USER_ID, bookingResponse?.tasker?.userId)
            intent.putExtra(Constants.TAG_NAME, bookingResponse?.tasker?.name)
            intent.putExtra(Constants.TAG_USER_IMAGE, bookingResponse?.tasker?.userImage)
            try {
                if (bookingResponse!!.review.status) {
                    intent.putExtra(Constants.TAG_TYPE, Constants.TAG_EDIT)
                    intent.putExtra(
                        Constants.TAG_REVIEW_ID,
                        bookingResponse?.review?.reviewId.toString()
                    )
                    intent.putExtra(Constants.TAG_RATING, bookingResponse?.review?.rating)
                    intent.putExtra(Constants.TAG_DESCRIPTION, bookingResponse?.review?.description)
                } else {
                    intent.putExtra(Constants.TAG_TYPE, Constants.TAG_ADD)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                intent.putExtra(Constants.TAG_TYPE, Constants.TAG_ADD)
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            startActivityForResult(intent, Constants.REVIEW_REQ_CODE)
        } else if (status == getString(R.string.cancel)) {
            openStatusAlertDialog(
                getString(R.string.are_you_sure_want_to_cancel_this_service),
                BookingStatus.TAG_CANCELLED
            )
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
                    this@BookingDetailsActivity,
                    R.color.colorPrimary
                )
            dialogBinding.btnCancel.background =
                ContextCompat.getDrawable(mContext, R.drawable.bottom_btn_right)
            dialogBinding.btnCancel.backgroundTintList =
                ContextCompat.getColorStateList(
                    this@BookingDetailsActivity,
                    R.color.colorPrimaryDark
                )
        } else {
            dialogBinding.btnAccept.background =
                ContextCompat.getDrawable(mContext, R.drawable.bottom_btn_right)
            dialogBinding.btnAccept.backgroundTintList =
                ContextCompat.getColorStateList(
                    this@BookingDetailsActivity,
                    R.color.colorPrimary
                )
            dialogBinding.btnCancel.background =
                ContextCompat.getDrawable(mContext, R.drawable.bottom_btn_left)
            dialogBinding.btnCancel.backgroundTintList =
                ContextCompat.getColorStateList(
                    this@BookingDetailsActivity,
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
        if (bookingResponse != null) {
            val intent = Intent(this, ViewTaskerActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            intent.putExtra(Constants.TAG_TASKER_ID, bookingResponse?.tasker?.userId)
            intent.putExtra(Constants.TAG_TOTAL, bookingResponse?.total.toString())
            intent.putExtra(Constants.TAG_FROM, Constants.TAG_BOOKING)
            startActivity(intent)
        }
    }

    private fun createChat() {
        if (NetworkStatus.isConnected) {
            showLoading()
            val call: Call<HashMap<String, String>> =
                apiInterface.createUserChat(GetSet.getUserId(), bookingId.toString())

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
                            getChatInfo()
                        } else if (response.body()?.get(ApiConstants.TAG_STATUS_CODE)
                                ?.toInt() == ApiConstants.UNAUTHORIZED
                        ) {
                            GetSet.logout(this@BookingDetailsActivity)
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
                                        this@BookingDetailsActivity,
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
                                    bookingResponse?.tasker?.name
                                )
                                intent.putExtra(
                                    Constants.TAG_RECEIVER_IMAGE,
                                    bookingResponse?.tasker?.userImage
                                )
                                intent.putExtra(
                                    Constants.TAG_BLOCKED,
                                    chatResponse?.block
                                )
                                intent.putExtra(
                                    Constants.TAG_BLOCKED_BY,
                                    if (chatResponse?.blockedBy != null)
                                        chatResponse.blockedBy.toString() else null
                                )
                                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                                startActivity(intent)
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                        } else if (response.body()?.statusCode == ApiConstants.UNAUTHORIZED) {
                            GetSet.logout(this@BookingDetailsActivity)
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

    private fun changeBookingStatus(status: String) {
        if (NetworkStatus.isConnected) {
            showLoading()
            val requestMap: HashMap<String, String> = HashMap()
            requestMap[Constants.TAG_USER_ID] = GetSet.getUserId()
            requestMap[Constants.TAG_BOOKING_ID] = bookingId.toString()
            requestMap[Constants.TAG_STATUS] = status
            if (status == BookingStatus.TAG_ACCEPTED) {
                requestMap[Constants.TAG_PRICE] = bookingResponse?.total.toString()
            } else if (status == BookingStatus.TAG_COMPLETED) {
                requestMap[Constants.TAG_OTP] = bookingResponse?.otp.toString()
            }
            val call: Call<HashMap<String, String>> =
                apiInterface.changeUserBookStatus(requestMap)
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
        if (from.equals(Constants.TAG_BOOKING_PAYMENT) ||
            from.equals(Constants.TAG_HIRE)
        ) {
            val intent: Intent = Intent(this, HomeActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
            finish()
        } else {
            if (isTaskRoot) {
                val i = Intent(this, HomeActivity::class.java)
                i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                startActivity(i)
                finish()
            } else super.onBackPressed()
        }
    }

    override fun onItemClicked(obj: Any?, itemType: String, position: Int) {

    }

    private fun openRewardDialog() {
        if (!bottomRewardDialog.isShowing) bottomRewardDialog.show()
        rewardDialogBinding.edtAmount.text?.clear()
        rewardDialogBinding.edtAmount.hint = Editable.Factory.getInstance()
            .newEditable(getString(R.string.minimum_price_description) + " (" + com.app.tudoayuda.api.AdminData.currencySymbol + com.app.tudoayuda.api.AdminData.minimumPaymentPrice + ")")
        rewardDialogBinding.edtAmount.filters = arrayOf<InputFilter>(
            AppUtils.DecimalDigitsInputFilter(com.app.tudoayuda.api.AdminData.beforeDecimal, com.app.tudoayuda.api.AdminData.afterDecimal)
        )
        rewardDialogBinding.btnPay.setOnClickListener(View.OnClickListener {
            when {
                TextUtils.isEmpty(rewardDialogBinding.edtAmount.text) -> {
                    rewardDialogBinding.edtAmount.error = getString(R.string.enter_amount)
                }
                rewardDialogBinding.edtAmount.text.toString()
                    .toDouble() < com.app.tudoayuda.api.AdminData.minimumPaymentPrice.toDouble() -> {
                    rewardDialogBinding.edtAmount.error =
                        getString(R.string.minimum_price_description) + " (" + com.app.tudoayuda.api.AdminData.currencySymbol + com.app.tudoayuda.api.AdminData.minimumPaymentPrice + ")"
                }
                else -> {
                    val intent = Intent(this, AddCardAct::class.java)
                    intent.putExtra(Constants.TAG_FROM, Constants.TAG_REWARD)
                    intent.putExtra(Constants.TAG_PAYMENT_FOR, Constants.TAG_REWARD)
                    intent.putExtra(Constants.TAG_BOOKING_ID, bookingId)
                    intent.putExtra(
                        Constants.TAG_AMOUNT,
                        AppUtils.getNumberFormat()
                            ?.format(rewardDialogBinding.edtAmount.text.toString().toDouble())
                            .toString()
                    )
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                    startActivityForResult(intent, Constants.PAY_REWARD_REQ_CODE)
                    bottomRewardDialog.dismiss()
                }
            }
        })
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode == Activity.RESULT_OK && requestCode == Constants.PAY_REWARD_REQ_CODE) {
            getBookingDetails()
        } else if (resultCode == Activity.RESULT_OK && requestCode == Constants.REVIEW_REQ_CODE) {
            getBookingDetails()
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

    override fun onNetworkStateChanged(isConnected: Boolean) {
        AppUtils.showNoInternetSnack(this, binding.parentLay, isConnected)
    }
}