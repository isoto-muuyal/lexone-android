package com.app.tudoayuda.ui.taskerservices

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.DividerItemDecoration
import androidx.recyclerview.widget.LinearLayoutManager
import com.app.tudoayuda.R
import com.app.tudoayuda.api.ApiConstants
import com.app.tudoayuda.api.ApiInterface
import com.app.tudoayuda.app.BaseActivity
import com.app.tudoayuda.databinding.ActivityMyServicesBinding
import com.app.tudoayuda.helper.connectivity.NetworkStatus
import com.app.tudoayuda.helper.EqualSpacingItemDecoration
import com.app.tudoayuda.helper.LocaleManager
import com.app.tudoayuda.helper.callback.OnItemClicked
import com.app.tudoayuda.livedata.IDemandViewModel
import com.app.tudoayuda.model.ServiceResponse
import com.app.tudoayuda.ui.DialogLoadingProgress
import com.app.tudoayuda.utils.AppUtils
import com.app.tudoayuda.utils.Constants
import com.app.tudoayuda.utils.GetSet


class MyServicesActivity : BaseActivity(), OnItemClicked {
    companion object {
        private val TAG: String = MyServicesActivity::class.java.simpleName
    }

    private lateinit var binding: ActivityMyServicesBinding
    private lateinit var apiInterface: ApiInterface
    private lateinit var homeViewModel: IDemandViewModel
    private var serviceList: MutableList<ServiceResponse.Service> = ArrayList()
    private var adapter: MyServicesAdapter? = null
    private var from: String? = null
    private var type: String? = null
    private var categoryId: String? = null
    private var categoryName: String? = null
    private var categoryImage: String? = null
    private var categoryType: String? = null
    private lateinit var mContext: Context
    private var selectedPosition: Int = -1
    private lateinit var dialogLoading: DialogLoadingProgress

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_my_services)
        binding = ActivityMyServicesBinding.inflate(layoutInflater)
        setContentView(binding.root)

        initValues()
        initView()
        getServiceItems()
    }

    private fun initValues() {
        mContext = this
        apiInterface = com.app.tudoayuda.api.ApiClient.createService(ApiInterface::class.java)
        homeViewModel = ViewModelProvider(this).get(IDemandViewModel::class.java)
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
    }

    private fun initView() {
        if (LocaleManager.isRTL()) {
            binding.toolBar.btnBack.rotation = 180f
        } else {
            binding.toolBar.btnBack.rotation = 0f
        }
        binding.nullLay.txtNull.text = getString(R.string.service_not_found)
        dialogLoading = DialogLoadingProgress()
        binding.toolBar.btnBack.setOnClickListener(
            View.OnClickListener {
                onBackPressed()
            }
        )
        binding.toolBar.txtTitle.text =
            if (categoryName != null) categoryName
            else ""
        binding.swipeRefreshLay.setOnRefreshListener {
            getServiceItems()
        }
        setAdapter()
        setSwipeRefresh(true)
    }

    private fun setAdapter() {
        if (adapter == null) {
            adapter = MyServicesAdapter(
                this,
                serviceList,
                this,
                if (from != null) from.toString() else "",
                ""
            )
            binding.rvServices.addItemDecoration(
                EqualSpacingItemDecoration(
                    resources.getDimension(R.dimen.activity_horizontal_margin).toInt(),
                    EqualSpacingItemDecoration.VERTICAL
                )
            )
            val divider = DividerItemDecoration(
                binding.rvServices.context,
                (binding.rvServices.layoutManager as LinearLayoutManager).orientation
            )
            try {
                divider.setDrawable(ContextCompat.getDrawable(this, R.drawable.divider)!!)
            } catch (e: Exception) {
                e.printStackTrace()
            }
            binding.rvServices.addItemDecoration(divider)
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
                ""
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

    override fun onItemClicked(obj: Any?, type: String, position: Int) {
        selectedPosition = position
        val item: ServiceResponse.Service = obj as ServiceResponse.Service
        val intent = Intent(this, AddPriceActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        intent.putExtra(Constants.TAG_FROM, Constants.TAG_MY_SERVICE)
        intent.putExtra(Constants.TAG_CATEGORY_ID, categoryId)
        intent.putExtra(Constants.TAG_CATEGORY_NAME, categoryName)
        intent.putExtra(Constants.TAG_CATEGORY_IMAGE, categoryImage)
        intent.putExtra(Constants.TAG_CATEGORY_TYPE, categoryType)
        intent.putExtra(Constants.TAG_SUBCATEGORY_ID, item.subCategoryId)
        intent.putExtra(Constants.TAG_SUBCATEGORY_NAME, item.subCategoryName)
        intent.putExtra(Constants.TAG_SUBCATEGORY_IMAGE, item.subCategoryImage)
        intent.putExtra(Constants.TAG_SERVICE_ID, item.serviceId)
        intent.putExtra(Constants.TAG_SERVICE_NAME, item.serviceName)
        intent.putExtra(Constants.TAG_SERVICE_IMAGE, item.serviceImage)
        intent.putExtra(Constants.TAG_SERVICE_PRICE, item.servicePrice)
        intent.putExtra(Constants.TAG_PRICING_TYPE, item.servicePricing)
        startActivityForResult(intent, Constants.SERVICE_EDIT_REQ_CODE)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == Constants.SERVICE_EDIT_REQ_CODE && resultCode == Activity.RESULT_OK) {
            if (data != null && selectedPosition != -1) {
                if (data.getStringExtra(Constants.TAG_TYPE) == Constants.TAG_EDIT) {
                    serviceList[selectedPosition].servicePrice =
                        data.getStringExtra(Constants.TAG_SERVICE_PRICE)!!
                    adapter?.notifyItemChanged(selectedPosition)
                } else if (data.getStringExtra(Constants.TAG_TYPE) == Constants.TAG_DELETE) {
                    serviceList.removeAt(selectedPosition)
                    adapter?.notifyItemRemoved(selectedPosition)
                    adapter?.notifyItemRangeChanged(selectedPosition, serviceList.size)
                    selectedPosition = -1
                    if (serviceList.size == 0) {
                        val intent = Intent(this@MyServicesActivity, MyCategoryActivity::class.java)
                        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                        intent.putExtra(Constants.TAG_FROM, from)
                        startActivity(intent)
                        finish()
                    }
                }
            }
        }
    }
}