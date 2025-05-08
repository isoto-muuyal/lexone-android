package com.app.tudoayuda.ui.taskerservices

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.InputFilter
import android.view.View
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.DividerItemDecoration
import androidx.recyclerview.widget.LinearLayoutManager
import com.bumptech.glide.Glide
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.gson.Gson
import com.app.tudoayuda.R
import com.app.tudoayuda.api.ApiConstants
import com.app.tudoayuda.api.ApiInterface
import com.app.tudoayuda.app.BaseActivity
import com.app.tudoayuda.databinding.ActivityTaskerServicesBinding
import com.app.tudoayuda.databinding.BottomDialogServicePriceBinding
import com.app.tudoayuda.helper.EqualSpacingItemDecoration
import com.app.tudoayuda.helper.LocaleManager
import com.app.tudoayuda.helper.callback.OnItemClicked
import com.app.tudoayuda.helper.connectivity.NetworkStatus
import com.app.tudoayuda.livedata.IDemandViewModel
import com.app.tudoayuda.model.ServiceResponse
import com.app.tudoayuda.ui.DialogLoadingProgress
import com.app.tudoayuda.ui.home.profile.tasker.AboutActivity
import com.app.tudoayuda.utils.AppUtils
import com.app.tudoayuda.utils.Constants
import com.app.tudoayuda.utils.GetSet
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import timber.log.Timber

class TaskerServicesActivity : BaseActivity(), OnItemClicked {
    companion object {
        private val TAG: String = TaskerServicesActivity::class.java.simpleName
    }

    private lateinit var binding: ActivityTaskerServicesBinding
    private lateinit var apiInterface: ApiInterface
    private lateinit var homeViewModel: IDemandViewModel
    private var serviceList: MutableList<ServiceResponse.Service> = ArrayList()
    private var adapter: TaskerServicesAdapter? = null
    private var from: String? = null
    private var type: String? = null
    private var categoryId: String? = null
    private var categoryName: String? = null
    private var categoryImage: String? = null
    private var categoryType: String? = null
    private var subCategoryId: String? = null
    private var subCategoryName: String? = null
    private var subCategoryImage: String? = null
    private var serviceId: String? = null
    private lateinit var mContext: Context
    private var selectedPosition: Int = -1
    private lateinit var dialogLoading: DialogLoadingProgress

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTaskerServicesBinding.inflate(layoutInflater)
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
        if (!from.isNullOrEmpty() && (from.equals(Constants.TAG_SIGNUP))) {
            binding.btnNext.visibility = View.VISIBLE
            binding.btnNext.text = getString(R.string.next)
        } else if (!from.isNullOrEmpty() && (from.equals(Constants.TAG_PROFILE))) {
            binding.btnNext.text = getString(R.string.save)
            binding.btnNext.visibility = View.VISIBLE
        } else {
            binding.btnNext.visibility = View.GONE
        }
        setAdapter()
        setSwipeRefresh(true)
    }

    private fun setAdapter() {
        binding.rvServices.addItemDecoration(
            EqualSpacingItemDecoration(
                resources.getDimension(R.dimen.activity_vertical_margin).toInt(),
                EqualSpacingItemDecoration.VERTICAL
            )
        )
        val divider = DividerItemDecoration(
            binding.rvServices.context,
            (binding.rvServices.layoutManager as LinearLayoutManager).orientation
        )
        ContextCompat.getDrawable(this, R.drawable.divider)?.let { divider.setDrawable(it) }
        binding.rvServices.addItemDecoration(divider)
        if (adapter == null) {
            adapter = TaskerServicesAdapter(
                this,
                serviceList,
                this,
                if (categoryType != null) categoryType.toString() else "",
                ""
            )
            binding.rvServices.adapter = adapter
            adapter?.notifyDataSetChanged()
        } else {
            adapter?.notifyDataSetChanged()
        }
    }

    private fun getServiceItems() {
        if (NetworkStatus.isConnected) {
            homeViewModel.getTaskerAllServices(
                if (categoryId != null) categoryId.toString() else "",
                if (subCategoryId != null) subCategoryId.toString() else ""
            ).observe(this, { response ->
                if (response != null) {
                    when (response.statusCode) {
                        ApiConstants.OK -> {
                            if (binding.swipeRefreshLay.isRefreshing) {
                                serviceList.clear()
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
        val item: ServiceResponse.Service = obj as ServiceResponse.Service
        if (!from.isNullOrEmpty() && (from.equals(Constants.TAG_PROFILE) && type == Constants.TAG_EDIT)) {
            selectedPosition = position
            val intent = Intent(this, AddPriceActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            intent.putExtra(Constants.TAG_SERVICE_ID, item.serviceId)
            intent.putExtra(Constants.TAG_SERVICE_NAME, item.serviceName)
            intent.putExtra(Constants.TAG_SERVICE_IMAGE, item.serviceImage)
            intent.putExtra(Constants.TAG_SERVICE_PRICE, item.servicePrice)
            intent.putExtra(Constants.TAG_PRICING_TYPE, item.servicePricing)
            intent.putExtra(Constants.TAG_FROM, Constants.TAG_TASKER_SERVICE)
            startActivity(intent)
        } else if ((!from.isNullOrEmpty() && (from.equals(Constants.TAG_SIGNUP))) || type == Constants.TAG_ADD) {
            selectedPosition = position
            if (categoryType.toString() == Constants.TAG_MARKETPLACE) {
                openBottomPriceDialog()
            } else {
                serviceList[selectedPosition].isNew = !serviceList[selectedPosition].isNew
                adapter?.notifyItemChanged(selectedPosition)
            }
        }
    }

    private fun openBottomPriceDialog() {
        val bottomDialogBinding: BottomDialogServicePriceBinding =
            BottomDialogServicePriceBinding.inflate(layoutInflater)
        val bottomPriceDialog: BottomSheetDialog =
            BottomSheetDialog(this, R.style.BottomSheetDialog)
        bottomPriceDialog.setContentView(bottomDialogBinding.root)
        bottomDialogBinding.edtPrice.filters = arrayOf<InputFilter>(
            AppUtils.DecimalDigitsInputFilter(com.app.tudoayuda.api.AdminData.beforeDecimal, com.app.tudoayuda.api.AdminData.afterDecimal)
        )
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

        if (!bottomPriceDialog.isShowing) bottomPriceDialog.show()
        bottomDialogBinding.txtCurrency.text = com.app.tudoayuda.api.AdminData.currencySymbol
        if (selectedPosition != -1) {
            bottomDialogBinding.txtTitle.text = serviceList[selectedPosition].serviceName
            Glide.with(this.applicationContext)
                .load(serviceList[selectedPosition].serviceImage)
                .placeholder(AppUtils.getPlaceHolderImage())
                .error(AppUtils.getErrorImage())
                .into(bottomDialogBinding.itemImage)
            if (!serviceList[selectedPosition].servicePrice.isNullOrEmpty()) {
                bottomDialogBinding.edtPrice.text = Editable.Factory.getInstance()
                    .newEditable(serviceList[selectedPosition].servicePrice)
            }
        }

        bottomDialogBinding.btnSave.setOnClickListener(View.OnClickListener {
            when {
                bottomDialogBinding.edtPrice.text.isNullOrEmpty() -> {
                    bottomDialogBinding.edtPrice.error = getString(R.string.enter_price)
                }
                bottomDialogBinding.edtPrice.text.toString()
                    .toDouble() < com.app.tudoayuda.api.AdminData.minimumPaymentPrice.toDouble() -> {
                    bottomDialogBinding.edtPrice.error =
                        String.format(
                            getString(R.string.price_should_not_be_less_than),
                            com.app.tudoayuda.api.AdminData.currencySymbol + AppUtils.getNumberFormat()
                                ?.format(com.app.tudoayuda.api.AdminData.minimumPaymentPrice)
                        )
                }
                else -> {
                    serviceList[selectedPosition].servicePrice =
                        AppUtils.getNumberFormat()
                            ?.format(bottomDialogBinding.edtPrice.text.toString().toDouble())
                            .toString()
                    serviceList[selectedPosition].isNew = false
                    adapter?.notifyItemChanged(selectedPosition)
                    bottomPriceDialog.dismiss()
                }
            }
        })
    }

    fun onNextClicked(view: View) {
        if (!from.isNullOrEmpty() && (from.equals(Constants.TAG_SIGNUP) || from.equals(Constants.TAG_PROFILE))) {
            if (categoryType.toString() == Constants.TAG_PROFESSIONAL) {
                if (checkPriceAdded()) {
                    addServices()
                } else {
                    AppUtils.makeToast(getString(R.string.select_at_least_one_service))
                }
            } else {
                if (checkPriceAdded()) {
                    addServices()
                } else {
                    AppUtils.makeToast(getString(R.string.add_price_for_one_service))
                }
            }
        } else {
            val intent: Intent = Intent(mContext, MyCategoryActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            intent.putExtra(Constants.TAG_FROM, from)
            intent.putExtra(Constants.TAG_TYPE, Constants.TAG_VIEW)
            startActivity(intent)
        }
    }

    private fun addServices() {
        if (NetworkStatus.isConnected) {
            showLoading()
            val requestMap = HashMap<String, String>()
            requestMap[Constants.TAG_USER_ID] = GetSet.getUserId()
//            requestMap[Constants.TAG_ITEM_ID] = ""
            requestMap[Constants.TAG_PARENT_CATEGORY_ID] = categoryId.toString()
            requestMap[Constants.TAG_SUBCATEGORY_ID] = subCategoryId.toString()
            val serviceApiList: MutableList<HashMap<String, String>> = ArrayList()
            for (service in serviceList) {
                if (!service.isNew) {
                    val serviceMap = HashMap<String, String>()
                    serviceMap[Constants.TAG_SERVICE_ID] = service.serviceId
                    serviceMap[Constants.TAG_SERVICE_PRICE] = service.servicePrice
                    serviceApiList.add(serviceMap)
                }
            }
            requestMap[Constants.TAG_SERVICES] = Gson().toJson(serviceApiList)
            requestMap[Constants.TAG_TYPE] = Constants.TAG_ADD
            Timber.tag(TAG).d("addServicesReq: %s", Gson().toJson(requestMap))
            val call = apiInterface.addServices(requestMap)
            call.enqueue(object : Callback<HashMap<String, String>> {
                override fun onResponse(
                    call: Call<HashMap<String, String>>,
                    response: Response<HashMap<String, String>>
                ) {
                    if (response.isSuccessful) {
                        val responseMap = response.body()
                        if (responseMap?.get(ApiConstants.TAG_STATUS_CODE)
                                ?.toInt() == ApiConstants.OK
                        ) {
                            if (from.equals(Constants.TAG_SIGNUP)) {
                                val intent: Intent =
                                    Intent(this@TaskerServicesActivity, AboutActivity::class.java)
                                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                                intent.putExtra(Constants.TAG_FROM, from)
                                startActivity(intent)
                            } else {
                                val intent: Intent =
                                    Intent(mContext, MyCategoryActivity::class.java)
                                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                                intent.putExtra(Constants.TAG_FROM, from)
                                intent.putExtra(Constants.TAG_TYPE, Constants.TAG_VIEW)
                                startActivity(intent)
                            }
                            AppUtils.makeToast(responseMap[ApiConstants.TAG_MESSAGE].toString())
                        }
                        hideLoading()
                    }
                }

                override fun onFailure(call: Call<HashMap<String, String>>, t: Throwable) {
                    hideLoading()
                }

            })
        } else {
            onNetworkStateChanged(false)
        }
    }

    private fun checkPriceAdded(): Boolean {
        for (service in serviceList) {
            if (!service.isNew) {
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
}