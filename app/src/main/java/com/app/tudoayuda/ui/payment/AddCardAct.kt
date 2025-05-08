package com.app.tudoayuda.ui.payment

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.gson.Gson
import com.app.tudoayuda.R
import com.app.tudoayuda.api.ApiConstants
import com.app.tudoayuda.api.ApiInterface
import com.app.tudoayuda.databinding.BottomDialogAcceptPriceBinding
import com.app.tudoayuda.databinding.GooglePayActivityBinding
import com.app.tudoayuda.helper.LocaleManager
import com.app.tudoayuda.helper.connectivity.NetworkStatus
import com.app.tudoayuda.ui.DialogLoadingProgress
import com.app.tudoayuda.ui.booking.BookingDetailsActivity
import com.app.tudoayuda.ui.mybookings.MyBookingsActivity
import com.app.tudoayuda.utils.AppUtils
import com.app.tudoayuda.utils.Constants
import com.app.tudoayuda.utils.GetSet
import com.stripe.android.PaymentConfiguration
import com.stripe.android.paymentsheet.PaymentSheet
import com.stripe.android.paymentsheet.PaymentSheetResult
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import timber.log.Timber

class AddCardAct  : AppCompatActivity() {

    private lateinit var mContext: Context
    private lateinit var apiInterface: ApiInterface
    private lateinit var dialogLoading: DialogLoadingProgress
    private lateinit var stripePublishableKey: String
    private lateinit var bookingId: String
    private lateinit var payAmount: String


    private var from: String? = null
    private var paymentFor: String? = null

    private lateinit var binding: GooglePayActivityBinding
    private var paymentSheet: PaymentSheet? = null
    private var paymentIntentClientSecret: String? = null
    private var customerId: String? = null
    private var ephemeralKeySecret: String? = null
    private var paymentNonce: String? = null

    companion object {
        val TAG = AddCardAct::class.java.simpleName
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
            window.setFlags(
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
            )
        }
        binding = GooglePayActivityBinding.inflate(layoutInflater)
        setContentView(binding.root)

        Log.e("getDatas","-"+ com.app.tudoayuda.api.AdminData.stripePublicKey+" "+ com.app.tudoayuda.api.AdminData.currencyCode)
        initValues()
        initStripe()
    }

    private fun initValues() {
        mContext = this
        apiInterface = com.app.tudoayuda.api.ApiClient.createService(ApiInterface::class.java)
        stripePublishableKey = com.app.tudoayuda.api.AdminData.stripePublicKey.toString()
        from = intent.getStringExtra(Constants.TAG_FROM)
        paymentFor = intent.getStringExtra(Constants.TAG_PAYMENT_FOR)
        bookingId = intent.getStringExtra(Constants.TAG_BOOKING_ID)!!
        payAmount = intent.getStringExtra(Constants.TAG_AMOUNT)!!
    }


    private fun initStripe(){
        dialogLoading = DialogLoadingProgress()

        PaymentConfiguration.init(this, stripePublishableKey)

        paymentSheet =
            PaymentSheet(this) { result: PaymentSheetResult -> onPaymentSheetResult(result) }

        roundOfAmount()

        fetchInitData()
    }

    private fun roundOfAmount(){

        com.app.tudoayuda.api.AdminData.currencyCode = com.app.tudoayuda.api.AdminData.currencyCode!!.trim();
        if(com.app.tudoayuda.api.AdminData.currencyCode.equals("BIF",ignoreCase = true) || com.app.tudoayuda.api.AdminData.currencyCode.equals("CLP",ignoreCase = true)
            || com.app.tudoayuda.api.AdminData.currencyCode.equals("GNF",ignoreCase = true) || com.app.tudoayuda.api.AdminData.currencyCode.equals("JPY",ignoreCase = true)
            || com.app.tudoayuda.api.AdminData.currencyCode.equals("KMF",ignoreCase = true) || com.app.tudoayuda.api.AdminData.currencyCode.equals("KRW",ignoreCase = true)
            || com.app.tudoayuda.api.AdminData.currencyCode.equals("MGA",ignoreCase = true) || com.app.tudoayuda.api.AdminData.currencyCode.equals("PYG",ignoreCase = true)
            || com.app.tudoayuda.api.AdminData.currencyCode.equals("RWF",ignoreCase = true) || com.app.tudoayuda.api.AdminData.currencyCode.equals("UGX",ignoreCase = true)
            || com.app.tudoayuda.api.AdminData.currencyCode.equals("VND",ignoreCase = true) || com.app.tudoayuda.api.AdminData.currencyCode.equals("VUV",ignoreCase = true)
            || com.app.tudoayuda.api.AdminData.currencyCode.equals("XAF",ignoreCase = true) || com.app.tudoayuda.api.AdminData.currencyCode.equals("XOF",ignoreCase = true)
            || com.app.tudoayuda.api.AdminData.currencyCode.equals("XPF",ignoreCase = true)){

                val vaal = payAmount.toDouble()
                payAmount = Math.round(vaal).toString()
            }

    }

    private fun fetchInitData() {
        if (NetworkStatus.isConnected) {
            showLoading()
            val map = HashMap<String, String>()
            map.put("currency", com.app.tudoayuda.api.AdminData.currencyCode!!)
            map.put("amount", payAmount)
            map.put(Constants.TAG_USER_ID,GetSet.getUserId())

            Log.i("Update", "paymentsheet: " + Gson().toJson(map))
            val call = apiInterface!!.createPaymentIntent(map)
            call.enqueue(object : Callback<HashMap<String, String>> {
                override fun onResponse(
                    call: Call<HashMap<String, String>>,
                    response: Response<HashMap<String, String>>
                ) {
                    if (response.isSuccessful) {
                        hideLoading()
                        Log.e("response", "" + response.body().toString())
                        runOnUiThread {
                            when {
                                response.body()?.get(ApiConstants.TAG_STATUS_CODE)
                                    ?.toInt() == ApiConstants.OK -> {
                                    paymentIntentClientSecret = response.body()!!.get("paymentIntent_id");
                                    customerId = response.body()!!.get("customer_id")
                                    ephemeralKeySecret = response.body()!!.get("ephemeralkey_id")
                                    if (paymentIntentClientSecret != null) {
                                        if (!paymentIntentClientSecret.equals("", ignoreCase = true)) {
                                            val arr = paymentIntentClientSecret!!.split("_secret")
                                                .toTypedArray()
                                            paymentNonce = arr[0]
                                        }
                                    }

                                    Log.e(
                                        "valuee",
                                        "$paymentNonce paymentIntet $paymentIntentClientSecret $customerId $ephemeralKeySecret"
                                    )

                                    presentPaymentSheet()
                                }

                                response.body()?.get(ApiConstants.TAG_STATUS_CODE)
                                    ?.toInt() == ApiConstants.UNAUTHORIZED -> {
                                    AppUtils.makeToast(
                                        response.body()?.get(ApiConstants.TAG_MESSAGE).toString()
                                    )
                                    GetSet.logout(this@AddCardAct)
                                }
                                else -> {
                                    finish()
                                    AppUtils.makeToast(
                                        response.body()?.get(ApiConstants.TAG_MESSAGE).toString()
                                    )
                                }

                            }
                        }
                    } else {
                        hideLoading()
                        Toast.makeText(
                            applicationContext,
                            getString(R.string.something_went_wrong),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }

                override fun onFailure(call: Call<HashMap<String, String>>, t: Throwable) {
                    Log.e("UpdatedCardActivity", "payNowError: " + t.message)
                    hideLoading()
                    call.cancel()
                }
            })
        }
    }

    private fun presentPaymentSheet() {
        paymentSheet!!.presentWithPaymentIntent(
            paymentIntentClientSecret!!,
            PaymentSheet.Configuration(
                "TUDO, Inc.",
                PaymentSheet.CustomerConfiguration(
                    customerId!!,
                    ephemeralKeySecret!!
                ),
                PaymentSheet.GooglePayConfiguration(
                    PaymentSheet.GooglePayConfiguration.Environment.Production,
                    "IN"
                )
            )
        )
    }


    private fun onPaymentSheetResult(
        paymentSheetResult: PaymentSheetResult
    ) {
        if (paymentSheetResult is PaymentSheetResult.Canceled) {
            /*Toast.makeText(
                this,
                "Payment Canceled",
                Toast.LENGTH_LONG
            ).show()*/
            if (from.toString() == Constants.TAG_PROFESSIONAL) {
                openBottomAlertDialog(
                    getString(R.string.alert),
                    getString(R.string.payment_not_yet_done_want_close)
                )
            }else{
                finish()
            }

        } else if (paymentSheetResult is PaymentSheetResult.Failed) {
            Toast.makeText(
                this,
                "Payment Failed. See logcat for details.",
                Toast.LENGTH_LONG
            ).show()
        } else if (paymentSheetResult is PaymentSheetResult.Completed) {
            showLoading()
            when (paymentFor) {
                Constants.TAG_PROFESSIONAL -> {
                    payBooking(paymentNonce!!)
                }
                Constants.TAG_MARKETPLACE -> {
                    payBooking(paymentNonce!!)
                }
                Constants.TAG_REWARD -> {
                    payReward(paymentNonce!!)
                }
            }
        }
    }


    private fun payBooking(payNonce: String) {
        if (NetworkStatus.isConnected) {
            //showLoading()
            val requestMap = HashMap<String, String>()
            requestMap[Constants.TAG_USER_ID] = GetSet.getUserId()
            requestMap[Constants.TAG_BOOKING_ID] = bookingId
            requestMap[Constants.TAG_PAYMENT_TOKEN] = payNonce
            requestMap["total_amount"] = payAmount
            Timber.tag(AddCardAct.TAG).d(
                "payBooking: %s",
                Gson().toJson(requestMap)
            )
            Log.e("payparam","-"+ Gson().toJson(requestMap))
            val call = apiInterface.payBooking(requestMap)
            call.enqueue(object : Callback<HashMap<String, String>> {
                override fun onResponse(
                    call: Call<HashMap<String, String>>,
                    response: Response<HashMap<String, String>>
                ) {
              //      hideLoading()
                    if (response.isSuccessful) {
                        when {
                            response.body()?.get(ApiConstants.TAG_STATUS_CODE)
                                ?.toInt() == ApiConstants.OK -> {
                                val intent =
                                    Intent(this@AddCardAct, BookingDetailsActivity::class.java)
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
                                GetSet.logout(this@AddCardAct)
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
            //onNetworkStateChanged(false)
        }
    }

    private fun payReward(payNonce: String) {
        if (NetworkStatus.isConnected) {
            //showLoading()
            val requestMap = HashMap<String, String>()
            requestMap[Constants.TAG_USER_ID] = GetSet.getUserId()
            requestMap[Constants.TAG_BOOKING_ID] = bookingId
            requestMap[Constants.TAG_AMOUNT] = payAmount
            requestMap[Constants.TAG_PAYMENT_TOKEN] = payNonce
            Timber.tag(AddCardAct.TAG).d(
                "payReward: %s", Gson().toJson(requestMap)
            )
            val call = apiInterface.payReward(requestMap)
            call.enqueue(object : Callback<HashMap<String, String>> {
                override fun onResponse(
                    call: Call<HashMap<String, String>>,
                    response: Response<HashMap<String, String>>
                ) {
              //      hideLoading()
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
                                GetSet.logout(this@AddCardAct)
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
            //onNetworkStateChanged(false)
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
                    this@AddCardAct,
                    R.color.colorPrimary
                )
            dialogBinding.btnCancel.background =
                ContextCompat.getDrawable(mContext, R.drawable.bottom_btn_right)
            dialogBinding.btnCancel.backgroundTintList =
                ContextCompat.getColorStateList(
                    this@AddCardAct,
                    R.color.colorPrimaryDark
                )
        } else {
            dialogBinding.btnAccept.background =
                ContextCompat.getDrawable(mContext, R.drawable.bottom_btn_right)
            dialogBinding.btnAccept.backgroundTintList =
                ContextCompat.getColorStateList(
                    this@AddCardAct,
                    R.color.colorPrimary
                )
            dialogBinding.btnCancel.background =
                ContextCompat.getDrawable(mContext, R.drawable.bottom_btn_left)
            dialogBinding.btnCancel.backgroundTintList =
                ContextCompat.getColorStateList(
                    this@AddCardAct,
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
            if(paymentIntentClientSecret!=null)
            presentPaymentSheet()
        })
        if (!bottomAcceptDialog.isShowing)
            bottomAcceptDialog.show()
    }



    private fun showLoading() {
        if (!dialogLoading.isAdded)
            dialogLoading.show(supportFragmentManager, AddCardAct.TAG)
    }

    private fun hideLoading() {
        if (dialogLoading.isAdded)
            dialogLoading.dismissAllowingStateLoss()
    }

}