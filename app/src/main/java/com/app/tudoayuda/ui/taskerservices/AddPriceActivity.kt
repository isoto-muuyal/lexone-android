package com.app.tudoayuda.ui.taskerservices

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.InputFilter
import android.text.TextUtils
import android.view.View
import androidx.core.content.ContextCompat
import com.bumptech.glide.Glide
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.gson.Gson
import com.app.tudoayuda.R
import com.app.tudoayuda.api.ApiConstants
import com.app.tudoayuda.api.ApiInterface
import com.app.tudoayuda.app.BaseActivity
import com.app.tudoayuda.databinding.ActivityAddPriceBinding
import com.app.tudoayuda.databinding.BottomAlertDialogBinding
import com.app.tudoayuda.helper.connectivity.NetworkStatus
import com.app.tudoayuda.helper.LocaleManager
import com.app.tudoayuda.ui.DialogLoadingProgress
import com.app.tudoayuda.utils.AppUtils
import com.app.tudoayuda.utils.Constants
import com.app.tudoayuda.utils.GetSet
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import timber.log.Timber

class AddPriceActivity : BaseActivity() {
    companion object {
        private val TAG: String = AddPriceActivity::class.java.simpleName
    }

    private lateinit var binding: ActivityAddPriceBinding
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
    private var from: String = ""
    private lateinit var mContext: Context
    private lateinit var dialogLoading: DialogLoadingProgress

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddPriceBinding.inflate(layoutInflater)
        setContentView(binding.root)
        initValues()
        initView()
    }

    private fun initValues() {
        mContext = this
        apiInterface = com.app.tudoayuda.api.ApiClient.createService(ApiInterface::class.java)
        from = intent.getStringExtra(Constants.TAG_FROM)!!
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
        if (intent.hasExtra(Constants.TAG_SERVICE_ID)) {
            serviceId = intent.getStringExtra(Constants.TAG_SERVICE_ID)
            serviceName = intent.getStringExtra(Constants.TAG_SERVICE_NAME)
            serviceImage = intent.getStringExtra(Constants.TAG_SERVICE_IMAGE)
            servicePrice = intent.getStringExtra(Constants.TAG_SERVICE_PRICE)
            pricingType = intent.getStringExtra(Constants.TAG_PRICING_TYPE)
        }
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
        if (serviceName != null) {
            binding.toolBar.txtTitle.text = serviceName
            binding.txtServiceName.text = serviceName
        } else {
            binding.toolBar.txtTitle.text = ""
            binding.txtServiceName.text = ""
        }
        binding.edtPrice.text = if (servicePrice != null) Editable.Factory.getInstance()
            .newEditable(servicePrice) else Editable.Factory.getInstance().newEditable("")
        binding.txtServiceType.text =
            getString(R.string.price) + "/" + if (pricingType.equals(Constants.TAG_UNIT)) getString(
                R.string.unit
            ) else getString(R.string.hr)
        binding.txtCurrency.text = com.app.tudoayuda.api.AdminData.currencyCode + "-" + com.app.tudoayuda.api.AdminData.currencySymbol
        binding.edtPrice.isEnabled = !categoryType.equals(Constants.TAG_PROFESSIONAL)
        binding.btnSave.visibility = if (categoryType.toString() == Constants.TAG_MARKETPLACE)
            View.VISIBLE else View.GONE
        Glide.with(mContext.applicationContext)
            .load(serviceImage)
            .error(AppUtils.getErrorImage())
            .placeholder(AppUtils.getPlaceHolderImage())
            .into(binding.itemImage)
        binding.edtPrice.filters = arrayOf<InputFilter>(
            AppUtils.DecimalDigitsInputFilter(com.app.tudoayuda.api.AdminData.beforeDecimal, com.app.tudoayuda.api.AdminData.afterDecimal)
        )
    }

    override fun onNetworkStateChanged(isConnected: Boolean) {
        AppUtils.showNoInternetSnack(this, binding.parentLay, isConnected)
    }

    fun onDeleteClicked(view: View) {
        if (from == Constants.TAG_MY_SERVICE) {
            showBottomAlertDialog(getString(R.string.alert), getString(R.string.are_you_want_to_delete))
        } else {
            val intent: Intent = Intent()
            intent.putExtra(Constants.TAG_TYPE, Constants.TAG_DELETE)
            setResult(RESULT_OK, intent)
            finish()
        }
    }

    fun onSaveClicked(view: View) {
        if (from == Constants.TAG_MY_SERVICE) {
            when {
                TextUtils.isEmpty(binding.edtPrice.text.toString()) -> {
                    binding.edtPrice.error = getString(R.string.enter_your_price)
                }
                binding.edtPrice.text.toString()
                    .toDouble() < com.app.tudoayuda.api.AdminData.minimumPaymentPrice.toDouble() -> {
                    binding.edtPrice.error = String.format(
                        getString(R.string.price_should_not_be_less_than),
                        com.app.tudoayuda.api.AdminData.currencySymbol + AppUtils.getNumberFormat()
                            ?.format(com.app.tudoayuda.api.AdminData.minimumPaymentPrice)
                    )
                }
                else -> {
                    addServices()
                }
            }
        } else {
            val intent: Intent = Intent()
            intent.putExtra(Constants.TAG_TYPE, Constants.TAG_EDIT)
            intent.putExtra(Constants.TAG_SERVICE_PRICE, AppUtils.getNumberFormat()?.format(binding.edtPrice.text.toString().toDouble())
                .toString())
            setResult(RESULT_OK, intent)
            finish()
        }
    }

    private fun showBottomAlertDialog(title: String, message: String) {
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
            deleteService()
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

    private fun addServices() {
        if (NetworkStatus.isConnected) {
            showLoading()
            val requestMap = HashMap<String, String>()
            requestMap[Constants.TAG_USER_ID] = GetSet.getUserId()
//            requestMap[Constants.TAG_ITEM_ID] = ""
            requestMap[Constants.TAG_PARENT_CATEGORY_ID] = categoryId.toString()
            requestMap[Constants.TAG_SUBCATEGORY_ID] = subCategoryId.toString()
            val serviceApiList: MutableList<HashMap<String, String>> = ArrayList()
            val serviceMap = HashMap<String, String>()
            serviceMap[Constants.TAG_SERVICE_ID] = serviceId.toString()
            serviceMap[Constants.TAG_SERVICE_PRICE] = AppUtils.getNumberFormat()?.format(binding.edtPrice.text.toString().toDouble())
                .toString()
            serviceApiList.add(serviceMap)
            requestMap[Constants.TAG_SERVICES] = Gson().toJson(serviceApiList)
            requestMap[Constants.TAG_TYPE] = Constants.TAG_EDIT
            Timber.tag(TAG)
                .d("addServicesReq: %s", Gson().toJson(requestMap))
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
                            if (from == Constants.TAG_MY_SERVICE) {
                                val intent: Intent = Intent()
                                intent.putExtra(Constants.TAG_TYPE, Constants.TAG_EDIT)
                                intent.putExtra(
                                    Constants.TAG_SERVICE_PRICE,
                                    AppUtils.getNumberFormat()?.format(binding.edtPrice.text.toString().toDouble())
                                        .toString()
                                )
                                setResult(RESULT_OK, intent)
                                finish()
                            } else {
                                val intent: Intent = Intent()
                                intent.putExtra(Constants.TAG_TYPE, Constants.TAG_DELETE)
                                setResult(RESULT_OK, intent)
                                finish()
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

    private fun deleteService() {
        if (NetworkStatus.isConnected) {
            showLoading()
            val requestMap = HashMap<String, String>()
            requestMap[Constants.TAG_USER_ID] = GetSet.getUserId()
            requestMap[Constants.TAG_PARENT_CATEGORY_ID] = categoryId.toString()
            requestMap[Constants.TAG_SUBCATEGORY_ID] = subCategoryId.toString()
            requestMap[Constants.TAG_SERVICE_ID] = serviceId.toString()
            Timber.tag(TAG).d("deleteServiceReq: %s", Gson().toJson(requestMap))
            val call = apiInterface.deleteService(requestMap)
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
                            if (from == Constants.TAG_MY_SERVICE) {
                                val intent: Intent = Intent()
                                intent.putExtra(Constants.TAG_TYPE, Constants.TAG_DELETE)
                                setResult(RESULT_OK, intent)
                                finish()
                            } else {
                                val intent: Intent = Intent()
                                intent.putExtra(Constants.TAG_TYPE, Constants.TAG_DELETE)
                                setResult(RESULT_OK, intent)
                                finish()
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

    private fun showLoading() {
        if (!dialogLoading.isAdded)
            dialogLoading.show(supportFragmentManager, TAG)
    }

    private fun hideLoading() {
        if (dialogLoading.isAdded)
            dialogLoading.dismissAllowingStateLoss()
    }
}