package com.app.lexone.ui.booking

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.core.content.ContextCompat
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.app.lexone.R
import com.app.lexone.api.ApiConstants
import com.app.lexone.api.ApiInterface
import com.app.lexone.app.BaseActivity
import com.app.lexone.databinding.ActivityHireListBinding
import com.app.lexone.databinding.BottomAlertDialogBinding
import com.app.lexone.databinding.BottomDialogSortBinding
import com.app.lexone.helper.*
import com.app.lexone.helper.callback.OnItemClicked
import com.app.lexone.helper.callback.OnLoadMoreListener
import com.app.lexone.helper.connectivity.NetworkStatus
import com.app.lexone.livedata.IDemandViewModel
import com.app.lexone.model.*
import com.app.lexone.ui.DialogLoadingProgress
import com.app.lexone.ui.home.profile.tasker.ViewTaskerActivity
import com.app.lexone.utils.AppUtils
import com.app.lexone.utils.Constants
import com.app.lexone.utils.GetSet
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import timber.log.Timber

class HireListActivity : BaseActivity(), OnItemClicked {
    companion object {
        val TAG = HireListActivity::class.java.simpleName
    }

    private lateinit var binding: ActivityHireListBinding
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
    private var date: String? = null
    private var description: String? = null
    private var from: String? = null
    private var sort: String = TaskerSortingType.LOW.toString()
    private var hireAdapter: HireListAdapter? = null
    private var hireList: MutableList<HireResponse.Items?> = ArrayList()
    private lateinit var service: ServiceResponse.Service
    lateinit var viewModel: IDemandViewModel
    var page = 1
    private lateinit var dialogLoading: DialogLoadingProgress
    private lateinit var sortingDialog: BottomSheetDialog
    private lateinit var sortBinding: BottomDialogSortBinding
    private lateinit var scrollListener: RecyclerViewLoadMoreScroll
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
        binding = ActivityHireListBinding.inflate(layoutInflater)
        setContentView(binding.root)
        initValues()
        initView()
        setSwipeRefresh(true)
        getHireList()
    }

    private fun initValues() {
        mContext = this
        apiInterface = com.app.lexone.api.ApiClient.createService(ApiInterface::class.java)
        viewModel = ViewModelProvider(this).get(IDemandViewModel::class.java)

        from = intent.getStringExtra(Constants.TAG_FROM)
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

        if (intent.hasExtra(Constants.TAG_SERVICE)) {
            service =
                intent.getSerializableExtra(Constants.TAG_SERVICE) as ServiceResponse.Service
            serviceId = service.serviceId

            serviceName = service.serviceName
            serviceImage = service.serviceImage
            servicePrice = service.servicePrice
            pricingType = service.servicePricing
        }

        date = intent.getStringExtra(Constants.TAG_DATE)
        locationType = intent.getStringExtra(Constants.TAG_LOCATION_TYPE)
        when (locationType) {
            LocationType.Home -> {
                location = intent.getStringExtra(Constants.TAG_LOCATION)
                if (intent.hasExtra(Constants.TAG_LAT)) {
                    lat = intent.getDoubleExtra(Constants.TAG_LAT, 0.0)
                    lng = intent.getDoubleExtra(Constants.TAG_LON, 0.0)
                }
            }
            LocationType.Transport -> {
                location = intent.getStringExtra(Constants.TAG_LOCATION)
                destLocation = intent.getStringExtra(Constants.TAG_DEST_LOCATION)
                if (intent.hasExtra(Constants.TAG_LAT)) {
                    lat = intent.getDoubleExtra(Constants.TAG_LAT, 0.0)
                    lng = intent.getDoubleExtra(Constants.TAG_LON, 0.0)
                    destLat = intent.getDoubleExtra(Constants.TAG_DEST_LAT, 0.0)
                    destLng = intent.getDoubleExtra(Constants.TAG_DEST_LON, 0.0)
                }
            }
            else -> { // LocationType.Remote

            }
        }

        if (intent.hasExtra(Constants.TAG_LAT)) {
            lat = intent.getDoubleExtra(Constants.TAG_LAT, 0.0)
            lng = intent.getDoubleExtra(Constants.TAG_LON, 0.0)
        }
        description = intent.getStringExtra(Constants.TAG_DESCRIPTION)
        scrollListener = RecyclerViewLoadMoreScroll(LinearLayoutManager(this))
    }

    private fun initView() {
        dialogLoading = DialogLoadingProgress()
        initSortingDialog()
        binding.toolBar.txtTitle.text = categoryName
        binding.toolBar.btnBack.rotation = if (LocaleManager.isRTL()) 180F else 0F
        binding.toolBar.btnBack.setOnClickListener(View.OnClickListener { onBackPressed() })
        binding.toolBar.btnSettings.setImageDrawable(
            ContextCompat.getDrawable(
                this,
                R.drawable.sort
            )
        )
        binding.toolBar.btnSettings.setColorFilter(ContextCompat.getColor(this, R.color.colorWhite))
        binding.toolBar.btnSettings.visibility = View.VISIBLE
        binding.toolBar.btnSettings.setOnClickListener(View.OnClickListener {
            openSortingDialog()
        })
        binding.nullLay.txtNull.text = getString(R.string.no_taskers_found)
        binding.swipeRefreshLay.setOnRefreshListener {
            page = 1
            getHireList()
        }

        scrollListener.setOnLoadMoreListener(object : OnLoadMoreListener {
            override fun onLoadMore() {
                page++
//                getHireList()
            }
        })

        binding.rvTaskers.addOnScrollListener(scrollListener)

        hireAdapter =
            HireListAdapter(
                this,
                hireList,
                this,
                if (pricingType != null) pricingType.toString() else ""
            )
        binding.rvTaskers.addItemDecoration(
            EqualSpacingItemDecoration(
                resources.getDimension(R.dimen.activity_horizontal_margin).toInt(),
                EqualSpacingItemDecoration.VERTICAL
            )
        )
        binding.rvTaskers.adapter = hireAdapter
        hireAdapter?.notifyDataSetChanged()
    }

    private fun getHireList() {
        if (NetworkStatus.isConnected) {
            //Add the Loading View
            if (page > 1) {
                hireAdapter?.addLoadingView()
            }
            val requestMap = HashMap<String, String>()
            requestMap[Constants.TAG_USER_ID] = GetSet.getUserId()
            requestMap[Constants.TAG_SERVICE_ID] = serviceId.toString()
            requestMap[Constants.TAG_PARENT_CATEGORY_ID] = categoryId.toString()
            requestMap[Constants.TAG_DESCRIPTION] = description.toString()
            requestMap[Constants.TAG_SORT] = sort
            requestMap[Constants.TAG_PAGE] = page.toString()
            // LexOne: HireList request uses the placeholder office address.
            // The client doesn't supply a location in this flow either.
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
            Timber.tag(TAG).d("getHireList: %s", Gson().toJson(requestMap))
            viewModel.getHireListRepo(requestMap)
                .observe(this, Observer { response ->
                    if (binding.swipeRefreshLay.isRefreshing) {
                        hireList.clear()
                        hireAdapter?.notifyDataSetChanged()
                        binding.swipeRefreshLay.isRefreshing = false
                    }
                    if (response != null) {
                        if (response.statusCode == ApiConstants.OK) {
                            if (page == 1) {
                                hireList.clear()
                            } else {
                                //Remove the Loading View
                                hireAdapter?.removeLoadingView()
                            }
                            if (response.items.isEmpty())
                                resetPage()
                            hireList.addAll(response.items)
                            hireAdapter?.notifyDataSetChanged()
                        } else if (response.statusCode == ApiConstants.UNAUTHORIZED) {
                            AppUtils.makeToast(response.message.toString())
                            GetSet.logout(this)
                        } else {
                            if (page > 1) {
                                hireAdapter?.removeLoadingView()
                            }
                            resetPage()
                        }
                        scrollListener.setLoaded()
                        setSwipeRefresh(false)
                        setNullLay()
                    } else {
                        resetPage()
                        setSwipeRefresh(false)
                        setNullLay()
                        AppUtils.makeToast(getString(R.string.something_went_wrong))
                    }
                })
        } else {
            resetPage()
            onNetworkStateChanged(false)
            setSwipeRefresh(false)
            setNullLay()
        }
    }

    override fun onNetworkStateChanged(isConnected: Boolean) {
        AppUtils.showNoInternetSnack(this, binding.parentLay, isConnected)
    }

    private fun resetPage() {
        if (page > 1) {
            page--
        }
    }

    private fun setSwipeRefresh(isRefresh: Boolean) {
        binding.swipeRefreshLay.isRefreshing = isRefresh
    }

    private fun setNullLay() {
        binding.nullLay.parentLay.visibility =
            if (hireList.isEmpty()) View.VISIBLE else View.GONE
    }

    override fun onItemClicked(obj: Any?, itemType: String, position: Int) {
        if (itemType == Constants.TAG_HIRE) {
            val tasker = obj as HireResponse.Items
            showBottomAlertDialog(
                getString(R.string.hire),
                getString(R.string.are_you_sure_want_to_hire_tasker),
                tasker
            )
        } else if (itemType == Constants.TAG_PROFILE) {
            val tasker = obj as HireResponse.Items
            /*val servicePrice: Double = tasker.price * service.serviceQuantity.toInt()
            val commissionTotal: Double = servicePrice * (AdminData.siteCommission / 100.toDouble())
            val taxTotal: Double = servicePrice * (AdminData.siteTax / 100.toDouble())
            val totalPrice: Double = servicePrice + commissionTotal + taxTotal*/
            val requestMap = getHireRequest(tasker)
            val intent = Intent(this, ViewTaskerActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            intent.putExtra(Constants.TAG_TASKER_ID, tasker.userId)
            intent.putExtra(Constants.TAG_TASKER_PRICE, tasker.price)
            intent.putExtra(
                Constants.TAG_SERVICE_PRICE,
                if (!servicePrice.isNullOrEmpty()) servicePrice?.toDouble() else 0.0
            )
            intent.putExtra(Constants.TAG_PRICING_TYPE, pricingType)
            intent.putExtra(Constants.TAG_CATEGORY_TYPE, Constants.TAG_MARKETPLACE)
            intent.putExtra(Constants.TAG_DATA, requestMap)
            intent.putExtra(Constants.TAG_FROM, Constants.TAG_HIRE)
            startActivity(intent)
        }
    }

    private fun bookService(tasker: HireResponse.Items) {
        if (NetworkStatus.isConnected) {
            showLoading()
            val requestMap = getHireRequest(tasker)
            Timber.tag(TAG).d("bookService: %s", Gson().toJson(requestMap))
            val call = apiInterface.bookService(requestMap)
            call.enqueue(object : Callback<BookingResponse> {
                override fun onResponse(
                    call: Call<BookingResponse>,
                    response: Response<BookingResponse>
                ) {
                    hideLoading()
                    if (response.isSuccessful) {
                        if (response.body()?.statusCode == ApiConstants.OK) {
                            val bookingId = response.body()?.bookingId
                            val chatId = response.body()?.chatId
                            val jsonObject = AppUtils.getBookingObject(
                                this@HireListActivity,
                                chatId.toString(),
                                bookingId.toString(),
                                tasker.userId,
                                MessageType.TAG_REQUEST,
                                getString(R.string.request_for_service),
                                AppUtils.getNumberFormat()
                                    ?.format(requestMap[Constants.TAG_PRICE]?.toDouble())
                                    .toString(),
                                true.toString()
                            )
                            SocketIO.getInstance(this@HireListActivity)?.sendSocket(jsonObject)
                            val intent = Intent(mContext, BookingDetailsActivity::class.java)
                            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                            intent.putExtra(Constants.TAG_FROM, Constants.TAG_HIRE)
                            intent.putExtra(Constants.TAG_BOOKING_ID, bookingId)
                            intent.putExtra(Constants.TAG_CHAT_ID, chatId.toString())
                            intent.putExtra(Constants.TAG_CATEGORY_ID, categoryId)
                            intent.putExtra(Constants.TAG_CATEGORY_NAME, categoryName)
                            intent.putExtra(Constants.TAG_CATEGORY_IMAGE, categoryImage)
                            intent.putExtra(Constants.TAG_CATEGORY_TYPE, categoryType)
                            intent.putExtra(Constants.TAG_SUBCATEGORY_ID, subCategoryId)
                            intent.putExtra(Constants.TAG_SUBCATEGORY_NAME, subCategoryName)
                            intent.putExtra(Constants.TAG_SUBCATEGORY_IMAGE, subCategoryImage)
                            intent.putExtra(Constants.TAG_LOCATION, location)
                            intent.putExtra(Constants.TAG_DATE, date)
                            intent.putExtra(Constants.TAG_DESCRIPTION, description)
                            startActivity(intent)
                            finish()
                        } else if (response.body()?.statusCode == ApiConstants.UNAUTHORIZED) {
                            AppUtils.makeToast(response.body()?.message.toString())
                            GetSet.logout(this@HireListActivity)
                        } else {
                            AppUtils.makeToast(response.body()?.message.toString())
                        }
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

    private fun getHireRequest(tasker: HireResponse.Items): HashMap<String, String> {
        val servicePrice: Double = tasker.price * service.serviceQuantity.toInt()
        val commissionTotal: Double = servicePrice * (com.app.lexone.api.AdminData.siteCommission / 100.toDouble())
        val taxTotal: Double = servicePrice * (com.app.lexone.api.AdminData.siteTax / 100.toDouble())
        val totalPrice: Double = servicePrice + commissionTotal + taxTotal

        val requestMap = HashMap<String, String>()
        requestMap[Constants.TAG_USER_ID] = GetSet.getUserId()
        requestMap[Constants.TAG_TASKER_ID] = tasker.userId
        requestMap[Constants.TAG_PARENT_CATEGORY_ID] = categoryId.toString()
        requestMap[Constants.TAG_SUBCATEGORY_ID] = subCategoryId.toString()
        requestMap[Constants.TAG_DATE] = date.toString()
        // LexOne: bookservice (hire flow) uses the placeholder office address.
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
        requestMap[Constants.TAG_DESCRIPTION] = description.toString()
        requestMap[Constants.TAG_PRICE] =
            AppUtils.getNumberFormat()?.format(servicePrice).toString()
        requestMap[Constants.TAG_TOTAL] =
            AppUtils.getNumberFormat()?.format(totalPrice.toString().toDouble()).toString()
        var serviceList: MutableList<ServiceResponse.Service> = ArrayList()
        service.servicePrice = tasker.price.toString()
        service.serviceTotalPrice = servicePrice.toString()
        serviceList.add(service)
        val gson = Gson()
        val element =
            gson.toJsonTree(
                serviceList,
                object : TypeToken<List<ServiceResponse.Service>>() {}.type
            )
        val jsonArray = element.asJsonArray
        Timber.tag(TAG).d("getHireRequest: %s", jsonArray.toString())
        requestMap[Constants.TAG_SERVICES] = jsonArray.toString()
        return requestMap
    }

    private fun getMessageId(): String {
        return GetSet.getUserId() + System.currentTimeMillis().toString()
    }

    private fun initSortingDialog() {
        sortingDialog = BottomSheetDialog(this, R.style.BottomSheetDialog)
        sortBinding = BottomDialogSortBinding.inflate(layoutInflater)
        sortingDialog.setContentView(sortBinding.root)
        sortingDialog.setOnShowListener { dialogInterface ->
            val dialog = dialogInterface as BottomSheetDialog
            val bottomSheet = dialog.findViewById<View>(R.id.design_bottom_sheet)
            if (bottomSheet != null) {
                BottomSheetBehavior.from(bottomSheet).state =
                    BottomSheetBehavior.STATE_EXPANDED
                BottomSheetBehavior.from(bottomSheet).skipCollapsed = true
                BottomSheetBehavior.from(bottomSheet).isHideable = true
            }
        }

        sortingDialog.setOnDismissListener { dialogInterface ->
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

    private fun openSortingDialog() {
        if (!sortingDialog.isShowing)
            sortingDialog.show()
        if (sort == TaskerSortingType.LOW.toString()) {
            sortBinding.txtLow.setTextColor(ContextCompat.getColor(this, R.color.colorPrimary))
            sortBinding.txtHigh.setTextColor(ContextCompat.getColor(this, R.color.colorPrimaryText))
            sortBinding.txtPositive.setTextColor(
                ContextCompat.getColor(
                    this,
                    R.color.colorPrimaryText
                )
            )
            sortBinding.txtCompleted.setTextColor(
                ContextCompat.getColor(
                    this,
                    R.color.colorPrimaryText
                )
            )
        } else if (sort == TaskerSortingType.HIGH.toString()) {
            sortBinding.txtLow.setTextColor(ContextCompat.getColor(this, R.color.colorPrimaryText))
            sortBinding.txtHigh.setTextColor(ContextCompat.getColor(this, R.color.colorPrimary))
            sortBinding.txtPositive.setTextColor(
                ContextCompat.getColor(
                    this,
                    R.color.colorPrimaryText
                )
            )
            sortBinding.txtCompleted.setTextColor(
                ContextCompat.getColor(
                    this,
                    R.color.colorPrimaryText
                )
            )
        } else if (sort == TaskerSortingType.POSITIVE_REVIEW.toString()) {
            sortBinding.txtLow.setTextColor(ContextCompat.getColor(this, R.color.colorPrimaryText))
            sortBinding.txtHigh.setTextColor(ContextCompat.getColor(this, R.color.colorPrimaryText))
            sortBinding.txtPositive.setTextColor(ContextCompat.getColor(this, R.color.colorPrimary))
            sortBinding.txtCompleted.setTextColor(
                ContextCompat.getColor(
                    this,
                    R.color.colorPrimaryText
                )
            )
        } else {
            sortBinding.txtLow.setTextColor(ContextCompat.getColor(this, R.color.colorPrimaryText))
            sortBinding.txtHigh.setTextColor(ContextCompat.getColor(this, R.color.colorPrimaryText))
            sortBinding.txtPositive.setTextColor(
                ContextCompat.getColor(
                    this,
                    R.color.colorPrimaryText
                )
            )
            sortBinding.txtCompleted.setTextColor(
                ContextCompat.getColor(
                    this,
                    R.color.colorPrimary
                )
            )
        }
        sortBinding.txtLow.setOnClickListener(View.OnClickListener {
            sortingDialog.dismiss()
            sort = TaskerSortingType.LOW.toString()
            setSwipeRefresh(true)
            getHireList()
        })
        sortBinding.txtHigh.setOnClickListener(View.OnClickListener {
            sortingDialog.dismiss()
            sort = TaskerSortingType.HIGH.toString()
            setSwipeRefresh(true)
            getHireList()
        })
        sortBinding.txtPositive.setOnClickListener(View.OnClickListener {
            sortingDialog.dismiss()
            sort = TaskerSortingType.POSITIVE_REVIEW.toString()
            setSwipeRefresh(true)
            getHireList()
        })
        sortBinding.txtCompleted.setOnClickListener(View.OnClickListener {
            sortingDialog.dismiss()
            sort = TaskerSortingType.COMPLETED_REVIEW.toString()
            setSwipeRefresh(true)
            getHireList()
        })
    }

    private fun showBottomAlertDialog(title: String, message: String, tasker: HireResponse.Items) {
        val dialogBinding = BottomAlertDialogBinding.inflate(layoutInflater)
        val alertDialog = BottomSheetDialog(this, R.style.BottomSheetDialog)
        alertDialog.setContentView(dialogBinding.root)
        dialogBinding.txtTitle.text = title
        dialogBinding.txtMessage.text = message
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
            bookService(tasker)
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

    private fun showLoading() {
        if (!dialogLoading.isAdded)
            dialogLoading.show(supportFragmentManager, TAG)
    }

    private fun hideLoading() {
        if (dialogLoading.isAdded)
            dialogLoading.dismissAllowingStateLoss()
    }
}