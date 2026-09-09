package com.app.lexone.ui.home.profile.tasker

import android.content.Context
import android.os.Bundle
import android.text.Editable
import android.text.TextUtils
import android.view.View
import com.app.lexone.R
import com.app.lexone.api.ApiConstants
import com.app.lexone.api.ApiInterface
import com.app.lexone.app.BaseActivity
import com.app.lexone.databinding.ActivityStripeKeyBinding
import com.app.lexone.helper.connectivity.NetworkStatus
import com.app.lexone.helper.LocaleManager
import com.app.lexone.model.ProfileResponse
import com.app.lexone.ui.DialogLoadingProgress
import com.app.lexone.utils.AppUtils
import com.app.lexone.utils.Constants
import com.app.lexone.utils.GetSet
import com.app.lexone.utils.PrefUtils
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class StripeKeyActivity : BaseActivity() {
    companion object {
        private val TAG = StripeKeyActivity::class.simpleName
    }

    private lateinit var binding: ActivityStripeKeyBinding
    private lateinit var mContext: Context
    lateinit var apiInterface: ApiInterface
    private lateinit var dialogLoading: DialogLoadingProgress

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityStripeKeyBinding.inflate(layoutInflater)
        setContentView(binding.root)
        mContext = this
        apiInterface = com.app.lexone.api.ApiClient.createService(ApiInterface::class.java)

        initView()
    }

    private fun initView() {
        dialogLoading = DialogLoadingProgress()
        if (LocaleManager.isRTL()) {
            binding.toolBar.btnBack.rotation = 180F
        } else {
            binding.toolBar.btnBack.rotation = 0F
        }
        binding.toolBar.txtTitle.text = getString(R.string.paypal_settings)
        binding.toolBar.txtTitle.visibility = View.VISIBLE
        binding.toolBar.btnBack.setOnClickListener(
            View.OnClickListener {
                onBackPressed()
            }
        )
        // LexOne: Use PayPal email for now. Stripe keys are pre-filled but hidden in layout.
        binding.edtPayPalEmail.text = Editable.Factory.getInstance().newEditable(GetSet.getEmail())
        binding.edtPublicKey.text = Editable.Factory.getInstance().newEditable(GetSet.getStripePublicKey())
        binding.edtPrivateKey.text = Editable.Factory.getInstance().newEditable(GetSet.getStripePrivateKey())
    }

    fun onSaveClicked(view: View) {
        when {
            TextUtils.isEmpty(binding.edtPayPalEmail.text) -> {
                binding.edtPayPalEmail.error = getString(R.string.enter_paypal_email)
            }
            !AppUtils.isValidEmail(binding.edtPayPalEmail.text.toString()) -> {
                binding.edtPayPalEmail.error = getString(R.string.enter_valid_email)
            }
            else -> {
                saveProfile()
            }
        }
    }

    private fun saveProfile() {
        if (NetworkStatus.isConnected) {
            showLoading()
            val requestMap: HashMap<String, String> = HashMap()
            requestMap[Constants.TAG_USER_ID] = GetSet.getUserId()
            requestMap[Constants.TAG_STRIPE_PUBLIC_KEY] = binding.edtPublicKey.text.toString()
            requestMap[Constants.TAG_STRIPE_PRIVATE_KEY] = binding.edtPrivateKey.text.toString()
            val call: Call<ProfileResponse> = apiInterface.getTaskerProfile(requestMap)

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
                                    Constants.TAG_STRIPE_PUBLIC_KEY,
                                    profileResponse.stripePublicKey
                                )
                                PrefUtils.save(
                                    Constants.TAG_STRIPE_PRIVATE_KEY,
                                    profileResponse.stripePrivateKey
                                )
                                GetSet.setStripePublicKey(
                                    PrefUtils.getString(Constants.TAG_STRIPE_PUBLIC_KEY, "")
                                        .toString()
                                )
                                GetSet.setStripePrivateKey(
                                    PrefUtils.getString(Constants.TAG_STRIPE_PRIVATE_KEY, "")
                                        .toString()
                                )
                                AppUtils.makeToast(mContext.getString(R.string.profile_updated_successfully))
                                finish()
                            }
                            ApiConstants.UNAUTHORIZED -> {
                                AppUtils.makeToast(profileResponse.message)
                                GetSet.logout(this@StripeKeyActivity)
                            }
                            ApiConstants.INVALID_REQUEST -> {
                                AppUtils.makeToast(profileResponse.message)
                            }
                            else -> {
                                AppUtils.makeToast(getString(R.string.something_went_wrong))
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
            AppUtils.showNoInternetSnack(this@StripeKeyActivity, binding.parentLay, false)
        }
    }

    override fun onNetworkStateChanged(isConnected: Boolean) {
        AppUtils.showNoInternetSnack(
            this@StripeKeyActivity,
            binding.parentLay,
            isConnected
        )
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