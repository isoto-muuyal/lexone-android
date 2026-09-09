package com.app.lexone.ui.payment

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.text.TextUtils
import android.util.Log
import android.view.View
import android.view.WindowManager
import androidx.core.content.ContextCompat
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.gson.Gson
import com.app.lexone.R
import com.app.lexone.api.ApiConstants
import com.app.lexone.api.ApiInterface
import com.app.lexone.app.BaseActivity
import com.app.lexone.databinding.ActivityAddCardBinding
import com.app.lexone.databinding.BottomDialogAcceptPriceBinding
import com.app.lexone.helper.connectivity.NetworkStatus
import com.app.lexone.helper.LocaleManager
import com.app.lexone.ui.DialogLoadingProgress
import com.app.lexone.ui.booking.BookingDetailsActivity
import com.app.lexone.ui.mybookings.MyBookingsActivity
import com.app.lexone.utils.AppUtils
import com.app.lexone.utils.Constants
import com.app.lexone.utils.GetSet
import com.stripe.android.ApiResultCallback
import com.stripe.android.PaymentAuthConfig
import com.stripe.android.PaymentAuthConfig.Stripe3ds2UiCustomization
import com.stripe.android.PaymentConfiguration
import com.stripe.android.Stripe
import com.stripe.android.model.PaymentMethodCreateParams
import com.stripe.android.model.Token
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import timber.log.Timber


class AddCardActivity : BaseActivity() {
    companion object {
        val TAG = AddCardActivity::class.java.simpleName
    }

    private lateinit var binding: ActivityAddCardBinding
    private lateinit var mContext: Context
    private lateinit var apiInterface: ApiInterface
    private lateinit var dialogLoading: DialogLoadingProgress
    private lateinit var stripePublishableKey: String
    private lateinit var bookingId: String
    private lateinit var payAmount: String
    private var stripe: Stripe? = null
    private var from: String? = null
    private var paymentFor: String? = null
    var uiCustomization: Stripe3ds2UiCustomization? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddCardBinding.inflate(layoutInflater)
        setContentView(binding.root)
        initValues()
        initView()
    }

    private fun initValues() {
        mContext = this
        apiInterface = com.app.lexone.api.ApiClient.createService(ApiInterface::class.java)
        stripePublishableKey = com.app.lexone.api.AdminData.stripePublicKey.toString()
        from = intent.getStringExtra(Constants.TAG_FROM)
        paymentFor = intent.getStringExtra(Constants.TAG_PAYMENT_FOR)
        bookingId = intent.getStringExtra(Constants.TAG_BOOKING_ID)!!
        payAmount = intent.getStringExtra(Constants.TAG_AMOUNT)!!
    }

    @SuppressLint("SetTextI18n")
    private fun initView() {
        dialogLoading = DialogLoadingProgress()
        binding.toolBar.txtTitle.text =
            getString(R.string.pay) + " " + com.app.lexone.api.AdminData.currencySymbol + payAmount
        binding.toolBar.btnBack.rotation = if (LocaleManager.isRTL()) 180F else 0F
        binding.toolBar.btnBack.setOnClickListener(View.OnClickListener { onBackPressed() })
        binding.cardMultiWidget.postalCodeRequired = false
        binding.cardMultiWidget.clear()
        onRetrievedKey(stripePublishableKey)
        binding.cardMultiWidget.postalCodeRequired = false
        binding.cardMultiWidget.setShouldShowPostalCode(false)
        binding.cardMultiWidget.setCardValidCallback { isValid, invalidFields ->
            binding.btnPay.isEnabled = isValid
        }
    }

    private fun onRetrievedKey(stripePublishableKey: String) {
        // LexOne: Stripe is disabled for now.
        /*// Configure the SDK with your Stripe publishable key so that it can make requests to the Stripe API
        val applicationContext = mContext.applicationContext
        uiCustomization = Stripe3ds2UiCustomization.Builder()
            .setLabelCustomization(
                PaymentAuthConfig.Stripe3ds2LabelCustomization.Builder()
                    .setTextFontSize(12)
                    .build()
            )
            .build()
        PaymentAuthConfig.init(
            PaymentAuthConfig.Builder()
                .set3ds2Config(
                    PaymentAuthConfig.Stripe3ds2Config.Builder()
                        .setTimeout(5)
                        .setUiCustomization(uiCustomization!!)
                        .build()
                )
                .build()
        )
        PaymentConfiguration.init(applicationContext, stripePublishableKey)
        stripe = Stripe(
            applicationContext,
            PaymentConfiguration.getInstance(applicationContext).publishableKey
        )*/
        AppUtils.makeToast("Stripe disabled. Using PayPal instead.")
        finish()
    }

    override fun onNetworkStateChanged(isConnected: Boolean) {
        AppUtils.showNoInternetSnack(this, binding.parentLay, isConnected)
    }

    private fun payBooking(payNonce: String) {
        if (NetworkStatus.isConnected) {
            showLoading()
            val requestMap = HashMap<String, String>()
            requestMap[Constants.TAG_USER_ID] = GetSet.getUserId()
            requestMap[Constants.TAG_BOOKING_ID] = bookingId
            requestMap[Constants.TAG_PAYMENT_TOKEN] = payNonce
            Timber.tag(TAG).d(
                "payBooking: %s",
                Gson().toJson(requestMap)
            )
            Log.e("payparam","-"+Gson().toJson(requestMap))
            val call = apiInterface.payBooking(requestMap)
            call.enqueue(object : Callback<HashMap<String, String>> {
                override fun onResponse(
                    call: Call<HashMap<String, String>>,
                    response: Response<HashMap<String, String>>
                ) {
                    hideLoading()
                    if (response.isSuccessful) {
                        when {
                            response.body()?.get(ApiConstants.TAG_STATUS_CODE)
                                ?.toInt() == ApiConstants.OK -> {
                                val intent =
                                    Intent(this@AddCardActivity, BookingDetailsActivity::class.java)
                                intent.putExtra(Constants.TAG_FROM, Constants.TAG_BOOKING_PAYMENT)
                                intent.putExtra(Constants.TAG_BOOKING_ID, bookingId)
                                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                                startActivity(intent)
                                finish()
                            }
                            response.body()?.get(ApiConstants.TAG_STATUS_CODE)
                                ?.toInt() == ApiConstants.UNAUTHORIZED -> {
                                AppUtils.makeToast(
                                    response.body()?.get(ApiConstants.TAG_MESSAGE).toString()
                                )
                                GetSet.logout(this@AddCardActivity)
                            }
                            else -> {
                                AppUtils.makeToast(
                                    response.body()?.get(ApiConstants.TAG_MESSAGE).toString()
                                )
                            }
                        }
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

    private fun payReward(payNonce: String) {
        if (NetworkStatus.isConnected) {
            showLoading()
            val requestMap = HashMap<String, String>()
            requestMap[Constants.TAG_USER_ID] = GetSet.getUserId()
            requestMap[Constants.TAG_BOOKING_ID] = bookingId
            requestMap[Constants.TAG_AMOUNT] = payAmount
            requestMap[Constants.TAG_PAYMENT_TOKEN] = payNonce
            Timber.tag(TAG).d(
                "payReward: %s", Gson().toJson(requestMap)
            )
            val call = apiInterface.payReward(requestMap)
            call.enqueue(object : Callback<HashMap<String, String>> {
                override fun onResponse(
                    call: Call<HashMap<String, String>>,
                    response: Response<HashMap<String, String>>
                ) {
                    hideLoading()
                    if (response.isSuccessful) {
                        when {
                            response.body()?.get(ApiConstants.TAG_STATUS_CODE)
                                ?.toInt() == ApiConstants.OK -> {
                                setResult(Activity.RESULT_OK)
                                finish()
                                AppUtils.makeToast(
                                    response.body()?.get(ApiConstants.TAG_MESSAGE).toString()
                                )
                            }
                            response.body()?.get(ApiConstants.TAG_STATUS_CODE)
                                ?.toInt() == ApiConstants.UNAUTHORIZED -> {
                                AppUtils.makeToast(
                                    response.body()?.get(ApiConstants.TAG_MESSAGE).toString()
                                )
                                GetSet.logout(this@AddCardActivity)
                            }
                            else -> {
                                AppUtils.makeToast(
                                    response.body()?.get(ApiConstants.TAG_MESSAGE).toString()
                                )
                            }
                        }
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

    fun onPayClicked(view: View) {
        try {
            val params: PaymentMethodCreateParams =
                binding.cardMultiWidget.paymentMethodCreateParams!!
            if (params != null) {
                showLoading()
                if (!TextUtils.isEmpty(stripePublishableKey)) {
                    getStripeNonce()
                } else {
                    /*AppUtils.dialog(
                        this@AddCardActivity,
                        getString(R.string.alert),
                        getString(R.string.stripe_key_error)
                    )*/
                    AppUtils.makeToast(getString(R.string.stripe_key_error))
                }
            } else {
                Timber.tag(TAG).e("onPayClicked: NullParams")
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun getStripeNonce() {
        runOnUiThread {
            try {
                stripe?.createCardToken(binding.cardMultiWidget.cardParams!!, null, null,
                    object : ApiResultCallback<Token> {
                        override fun onSuccess(token: Token) {
                            when (paymentFor) {
                                Constants.TAG_PROFESSIONAL -> {
                                    payBooking(token.id)
                                }
                                Constants.TAG_MARKETPLACE -> {
                                    payBooking(token.id)
                                }
                                Constants.TAG_REWARD -> {
                                    payReward(token.id)
                                }
                            }
                        }

                        override fun onError(error: java.lang.Exception) {
                            Timber.tag(TAG).e("onError: " + error.message)
                            hideLoading()
                        }
                    }
                )
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    override fun onBackPressed() {
        if (from.toString() == Constants.TAG_PROFESSIONAL) {
            openBottomAlertDialog(
                getString(R.string.alert),
                getString(R.string.payment_not_yet_done_want_close)
            )
        } else {
            super.onBackPressed()
        }
    }

    private fun openBottomAlertDialog(title: String, message: String) {
        val dialogBinding = BottomDialogAcceptPriceBinding.inflate(layoutInflater)
        val bottomAcceptDialog = BottomSheetDialog(this, R.style.BottomSheetDialog)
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
                    this@AddCardActivity,
                    R.color.colorPrimary
                )
            dialogBinding.btnCancel.background =
                ContextCompat.getDrawable(mContext, R.drawable.bottom_btn_right)
            dialogBinding.btnCancel.backgroundTintList =
                ContextCompat.getColorStateList(
                    this@AddCardActivity,
                    R.color.colorPrimaryDark
                )
        } else {
            dialogBinding.btnAccept.background =
                ContextCompat.getDrawable(mContext, R.drawable.bottom_btn_right)
            dialogBinding.btnAccept.backgroundTintList =
                ContextCompat.getColorStateList(
                    this@AddCardActivity,
                    R.color.colorPrimary
                )
            dialogBinding.btnCancel.background =
                ContextCompat.getDrawable(mContext, R.drawable.bottom_btn_left)
            dialogBinding.btnCancel.backgroundTintList =
                ContextCompat.getColorStateList(
                    this@AddCardActivity,
                    R.color.colorPrimaryDark
                )
        }
        dialogBinding.txtTitle.text = title
        dialogBinding.txtMessage.text = message
        dialogBinding.btnAccept.text = getString(R.string.okay)
        dialogBinding.btnAccept.setOnClickListener(View.OnClickListener {
            bottomAcceptDialog.dismiss()
            val intent: Intent = Intent(this, MyBookingsActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            intent.putExtra(Constants.TAG_FROM, Constants.TAG_PAYMENT)
            startActivity(intent)
            finish()
        })
        dialogBinding.btnCancel.setOnClickListener(View.OnClickListener {
            bottomAcceptDialog.dismiss()
        })
        if (!bottomAcceptDialog.isShowing)
            bottomAcceptDialog.show()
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