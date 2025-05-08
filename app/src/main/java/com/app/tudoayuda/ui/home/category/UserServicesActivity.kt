package com.app.tudoayuda.ui.home.category

import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.os.Bundle
import android.view.View
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.app.tudoayuda.R
import com.app.tudoayuda.api.ApiConstants
import com.app.tudoayuda.api.ApiInterface
import com.app.tudoayuda.app.BaseActivity
import com.app.tudoayuda.databinding.ActivityUserServicesBinding
import com.app.tudoayuda.databinding.BottomDialogServicePriceBinding
import com.app.tudoayuda.helper.BookingServices
import com.app.tudoayuda.helper.LocaleManager
import com.app.tudoayuda.helper.callback.OnItemClicked
import com.app.tudoayuda.helper.connectivity.NetworkStatus
import com.app.tudoayuda.livedata.IDemandViewModel
import com.app.tudoayuda.model.ServiceResponse
import com.app.tudoayuda.ui.DialogLoadingProgress
import com.app.tudoayuda.ui.booking.MarketPlaceBookingActivity
import com.app.tudoayuda.ui.booking.ProfessionalBookingActivity
import com.app.tudoayuda.utils.AppUtils
import com.app.tudoayuda.utils.Constants
import com.app.tudoayuda.utils.GetSet
import com.app.tudoayuda.utils.PrefUtils


class UserServicesActivity : BaseActivity(), OnItemClicked {

    companion object {
        private val TAG: String = UserServicesActivity::class.java.simpleName
    }

    private lateinit var binding: ActivityUserServicesBinding
    private lateinit var apiInterface: ApiInterface
    private lateinit var homeViewModel: IDemandViewModel
    private var serviceList: MutableList<ServiceResponse.Service> = ArrayList()
    private var adapter: UserServicesAdapter? = null
    private var from: String? = null
    private var type: String? = null
    private var categoryId: String? = null
    private var categoryName: String? = null
    private var categoryImage: String? = null
    private var categoryType: String? = null
    private var locationType: String? = null
    private var subCategoryId: String? = null
    private var subCategoryName: String? = null
    private var subCategoryImage: String? = null
    private var serviceId: String? = null
    private lateinit var mContext: Context
    private lateinit var bottomPriceDialog: BottomSheetDialog
    private var selectedPosition: Int = -1
    var finalTotal = 0.0
    private lateinit var dialogLoading: DialogLoadingProgress
    private lateinit var dialogBinding: BottomDialogServicePriceBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityUserServicesBinding.inflate(layoutInflater)
        setContentView(binding.root)

        initValues()
        initView()
        getServiceItems()
    }

    private fun initValues() {
        mContext = this
        apiInterface = com.app.tudoayuda.api.ApiClient.createService(ApiInterface::class.java)
        if (intent.hasExtra(Constants.TAG_FROM))
            from = intent.getStringExtra(Constants.TAG_FROM)
        if (intent.hasExtra(Constants.TAG_TYPE))
            type = intent.getStringExtra(Constants.TAG_TYPE)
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
        homeViewModel = ViewModelProvider(this).get(IDemandViewModel::class.java)
    }

    private fun initView() {
        if (LocaleManager.isRTL()) {
            binding.toolBar.btnBack.rotation = 180f
        } else {
            binding.toolBar.btnBack.rotation = 0f
        }
        if (!from.isNullOrEmpty() && from.equals(Constants.TAG_NEED)) {
            binding.bottomLay.visibility = View.GONE
        } else {
            if (categoryType.toString().equals(Constants.TAG_PROFESSIONAL)) {
                binding.bottomLay.visibility = View.VISIBLE
            } else {
                binding.bottomLay.visibility = View.GONE
            }
        }

        dialogLoading = DialogLoadingProgress()
        binding.toolBar.btnBack.setOnClickListener(
            View.OnClickListener {
                onBackPressed()
            }
        )
        binding.toolBar.txtTitle.text =
            if (subCategoryName != null) subCategoryName
            else ""
        binding.nullLay.txtNull.text = getString(R.string.service_not_found)
        binding.swipeRefreshLay.setOnRefreshListener {
            getServiceItems()
        }

        binding.txtCurrency.text = com.app.tudoayuda.api.AdminData.currencySymbol
        binding.txtTotalPrice.text = AppUtils.getNumberFormat()?.format(0)
        setAdapter()
        setSwipeRefresh(true)
        initBottomSheet()
    }

    private fun initBottomSheet() {
        dialogBinding = BottomDialogServicePriceBinding.inflate(layoutInflater)
        bottomPriceDialog = BottomSheetDialog(this, R.style.BottomSheetDialog)
        bottomPriceDialog.setContentView(dialogBinding.root)
        bottomPriceDialog.setOnShowListener { dialogInterface ->
            val dialog = dialogInterface as BottomSheetDialog
            val bottomSheet = dialog.findViewById<View>(R.id.design_bottom_sheet)
            if (bottomSheet != null) {
                BottomSheetBehavior.from(bottomSheet).state =
                    BottomSheetBehavior.STATE_EXPANDED
                BottomSheetBehavior.from(bottomSheet).skipCollapsed = true
                BottomSheetBehavior.from(bottomSheet).isHideable = true
            }
        }

        bottomPriceDialog.setOnDismissListener { dialogInterface ->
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

    private fun setAdapter() {
        if (adapter == null) {
            var type: String
            if (!from.isNullOrEmpty() && from.equals(Constants.TAG_NEED)) {
                type = Constants.TAG_MARKETPLACE
            } else {
                type = if (categoryType != null) categoryType.toString() else ""
            }
            val horizontalSpacing =
                resources.getDimension(R.dimen.activity_horizontal_margin).toInt()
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
            adapter = UserServicesAdapter(
                this,
                serviceList,
                this,
                type,
                if (serviceId != null) serviceId.toString() else ""
            )
            binding.rvServices.adapter = adapter
            adapter?.notifyDataSetChanged()
        } else {
            adapter?.notifyDataSetChanged()
        }
    }

    private fun getServiceItems() {
        if (NetworkStatus.isConnected) {
            homeViewModel.getServicesRepo(
                if (categoryId != null) categoryId.toString() else "",
                if (subCategoryId != null) subCategoryId.toString() else "",
                this
            ).observe(this, Observer { response ->
                if (response != null) {
                    when (response.statusCode) {
                        ApiConstants.OK -> {
                            if (binding.swipeRefreshLay.isRefreshing) {
                                serviceList.clear()
                                adapter?.notifyDataSetChanged()
                                finalTotal = 0.0
                                binding.txtTotalPrice.text =
                                    AppUtils.getNumberFormat()?.format(finalTotal)
                            }
                            serviceList.addAll(response.serviceList)
                            adapter?.notifyDataSetChanged()
                        }
                        ApiConstants.UNAUTHORIZED -> {
                            AppUtils.makeToast(response.message.toString())
                            GetSet.logout(this)
                        }
                        ApiConstants.INVALID_REQUEST -> {
                            AppUtils.makeToast(response.message.toString())
                        }
                        else -> {
                            AppUtils.makeToast(getString(R.string.something_went_wrong))
                        }
                    }
                }
                setNullLay()
                setSwipeRefresh(false)
            })
        } else {
            onNetworkStateChanged(false)
            setSwipeRefresh(false)
        }
    }

    private fun setNullLay() {
        if (serviceList.isNullOrEmpty()) {
            binding.nullLay.parentLay.visibility = View.VISIBLE
        } else {
            binding.nullLay.parentLay.visibility = View.GONE
        }
    }

    private fun setSwipeRefresh(isRefresh: Boolean) {
        binding.swipeRefreshLay.isRefreshing = isRefresh
    }

    override fun onNetworkStateChanged(isConnected: Boolean) {
        AppUtils.showNoInternetSnack(this, binding.parentLay, isConnected)
    }

    override fun onItemClicked(obj: Any?, itemType: String, position: Int) {
        if (PrefUtils.getString(Constants.TAG_USER_TYPE, "").equals(Constants.TAG_USER)) {
            selectedPosition = position
            val item: ServiceResponse.Service = obj as ServiceResponse.Service
            serviceId = item.serviceId
            if (!from.isNullOrEmpty() && from.equals(Constants.TAG_NEED)) {
                val intent = Intent()
                val bundle = Bundle()
                bundle.putString(Constants.TAG_CATEGORY_ID, categoryId)
                bundle.putString(Constants.TAG_CATEGORY_NAME, categoryName)
                bundle.putString(Constants.TAG_CATEGORY_IMAGE, categoryImage)
                bundle.putString(Constants.TAG_CATEGORY_TYPE, categoryType)
                bundle.putString(Constants.TAG_LOCATION_TYPE, locationType)
                bundle.putString(Constants.TAG_SUBCATEGORY_ID, subCategoryId)
                bundle.putString(Constants.TAG_SUBCATEGORY_NAME, subCategoryName)
                bundle.putString(Constants.TAG_SUBCATEGORY_IMAGE, subCategoryImage)
                bundle.putString(Constants.TAG_SERVICE_ID, item.serviceId)
                bundle.putString(Constants.TAG_SERVICE_NAME, item.serviceName)
                bundle.putString(Constants.TAG_SERVICE_IMAGE, item.serviceImage)
                intent.putExtras(bundle)
                setResult(RESULT_OK, intent)
                finish()
            } else {
                if (categoryType != null && categoryType.equals(Constants.TAG_PROFESSIONAL)) {
                    if (itemType == Constants.TAG_ADD) {
                        finalTotal += item.servicePrice.toDouble()
                        binding.txtTotalPrice.text =
                            AppUtils.getNumberFormat()?.format(finalTotal)
                    } else if (itemType == Constants.TAG_MINUS) {
                        finalTotal -= item.servicePrice.toDouble()
                        if (finalTotal < 0) finalTotal = 0.0
                        binding.txtTotalPrice.text = AppUtils.getNumberFormat()?.format(finalTotal)
                    }
                } else if (categoryType != null && categoryType.equals(Constants.TAG_MARKETPLACE)) {
                    val intent = Intent(this, MarketPlaceBookingActivity::class.java)
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                    intent.putExtra(Constants.TAG_FROM, Constants.TAG_SERVICE)
                    intent.putExtra(Constants.TAG_CATEGORY_ID, categoryId)
                    intent.putExtra(Constants.TAG_CATEGORY_NAME, categoryName)
                    intent.putExtra(Constants.TAG_CATEGORY_IMAGE, categoryImage)
                    intent.putExtra(Constants.TAG_CATEGORY_TYPE, categoryType)
                    intent.putExtra(Constants.TAG_LOCATION_TYPE, locationType)
                    intent.putExtra(Constants.TAG_SUBCATEGORY_ID, subCategoryId)
                    intent.putExtra(Constants.TAG_SUBCATEGORY_NAME, subCategoryName)
                    intent.putExtra(Constants.TAG_SUBCATEGORY_IMAGE, subCategoryImage)
                    intent.putExtra(Constants.TAG_SERVICE_ID, item.serviceId)
                    intent.putExtra(Constants.TAG_SERVICE_NAME, item.serviceName)
                    intent.putExtra(Constants.TAG_SERVICE_IMAGE, item.serviceImage)
                    intent.putExtra(Constants.TAG_SERVICE_PRICE, item.servicePrice)
                    intent.putExtra(Constants.TAG_PRICING_TYPE, item.servicePricing)
                    startActivity(intent)
                }
            }
        }
    }

    fun onNextClicked(view: View) {
        if (checkQuantityAdded()) {
            val intent = Intent(this, ProfessionalBookingActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            intent.putExtra(Constants.TAG_CATEGORY_ID, categoryId)
            intent.putExtra(Constants.TAG_CATEGORY_NAME, categoryName)
            intent.putExtra(Constants.TAG_CATEGORY_IMAGE, categoryImage)
            intent.putExtra(Constants.TAG_CATEGORY_TYPE, categoryType)
            intent.putExtra(Constants.TAG_LOCATION_TYPE, locationType)
            intent.putExtra(Constants.TAG_SUBCATEGORY_ID, subCategoryId)
            intent.putExtra(Constants.TAG_SUBCATEGORY_NAME, subCategoryName)
            intent.putExtra(Constants.TAG_SUBCATEGORY_IMAGE, subCategoryImage)
            intent.putExtra(Constants.TAG_SERVICE_TOTAL, finalTotal)
            val bookingServices: MutableList<ServiceResponse.Service> = ArrayList()

            for (service in serviceList) {
                service.isNotAvailable = false
                if (!service.serviceQuantity.isNullOrEmpty() && !service.serviceQuantity.equals(
                        getString(R.string.add),
                        ignoreCase = false
                    ) && service.serviceQuantity != "0"
                ) {
                    bookingServices.add(service)
                }
            }
//            intent.putExtra(Constants.TAG_DATA,bookingServices as Serializable)
            BookingServices.setBookingServices(bookingServices)
            startActivity(intent)
        } else {
            AppUtils.makeToast(getString(R.string.select_at_least_one_service))
        }
    }

    private fun checkQuantityAdded(): Boolean {
        for (service in serviceList) {
            if (!service.serviceQuantity.isNullOrEmpty() && service.serviceQuantity != getString(R.string.add) && service.serviceQuantity.toDouble() > 0) {
                return true
            }
        }
        return false
    }

    private fun showLoading() {
        if (!dialogLoading.isAdded)
            dialogLoading.show(supportFragmentManager, TAG)
    }

    private fun hideLoading() {
        if (dialogLoading.isAdded)
            dialogLoading.dismissAllowingStateLoss()
    }

    override fun onDestroy() {
        super.onDestroy()
        BookingServices.setBookingServices(null)
    }
}