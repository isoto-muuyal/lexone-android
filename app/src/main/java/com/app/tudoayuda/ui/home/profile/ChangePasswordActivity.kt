package com.app.tudoayuda.ui.home.profile

import android.content.Context
import android.os.Bundle
import android.text.TextUtils
import android.view.View
import com.app.tudoayuda.R
import com.app.tudoayuda.api.ApiConstants
import com.app.tudoayuda.api.ApiInterface
import com.app.tudoayuda.app.BaseActivity
import com.app.tudoayuda.databinding.ActivityChangePasswordBinding
import com.app.tudoayuda.helper.LocaleManager
import com.app.tudoayuda.helper.connectivity.NetworkStatus
import com.app.tudoayuda.ui.DialogLoadingProgress
import com.app.tudoayuda.utils.AppUtils
import com.app.tudoayuda.utils.Constants
import com.app.tudoayuda.utils.GetSet
import com.app.tudoayuda.utils.PrefUtils
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class ChangePasswordActivity : BaseActivity() {
    companion object {
        private val TAG = ChangePasswordActivity::class.simpleName
    }

    private lateinit var binding: ActivityChangePasswordBinding
    private lateinit var mContext: Context
    lateinit var apiInterface: ApiInterface
    private lateinit var dialogLoading: DialogLoadingProgress

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val inflate: ActivityChangePasswordBinding =
            ActivityChangePasswordBinding.inflate(layoutInflater)
        binding = inflate;
        setContentView(inflate.root)
        mContext = this
        apiInterface = com.app.tudoayuda.api.ApiClient.createService(ApiInterface::class.java)

        initView()
    }

    private fun initView() {
        dialogLoading = DialogLoadingProgress()
        if (LocaleManager.isRTL()) {
            binding.toolBar.btnBack.rotation = 180F
        } else {
            binding.toolBar.btnBack.rotation = 0F
        }
        binding.toolBar.txtTitle.text = getString(R.string.change_password)
        binding.toolBar.txtTitle.visibility = View.VISIBLE
        binding.toolBar.btnBack.setOnClickListener {
            onBackPressed()
        }
    }

    fun onChangePasswordClicked(view: View) {
        when {
            TextUtils.isEmpty(binding.edtPassword.text) -> {
                binding.edtPassword.error = getString(R.string.enter_password)
            }
            binding.edtPassword.text.toString().length < Constants.MINIMUM_PASSWORD_LENGTH -> {
                binding.edtPassword.error = getString(R.string.password_minimum_characters)
            }
            TextUtils.isEmpty(binding.edtNewPassword.text) -> {
                binding.edtNewPassword.error =
                    getString(R.string.enter_new_password)
            }
            binding.edtNewPassword.text.toString().length < Constants.MINIMUM_PASSWORD_LENGTH -> {
                binding.edtNewPassword.error = getString(R.string.password_minimum_characters)
            }
            TextUtils.isEmpty(binding.edtConfirmPassword.text) -> {
                binding.edtConfirmPassword.error =
                    getString(R.string.enter_confirm_password)
            }
            binding.edtNewPassword.text.toString() != binding.edtConfirmPassword.text.toString() -> {
                binding.edtConfirmPassword.error =
                    getString(R.string.confirm_password_mismatched)
            }
            else -> {
                changePassword()
            }
        }
    }

    private fun changePassword() {
        if (NetworkStatus.isConnected) {
            showLoading()
            val requestMap = HashMap<String, String>()
            requestMap[Constants.TAG_USER_ID] = GetSet.getUserId()
            requestMap[Constants.TAG_CURRENT_PASSWORD] = binding.edtPassword.text.toString()
            requestMap[Constants.TAG_NEW_PASSWORD] = binding.edtNewPassword.text.toString()
            val call = if (PrefUtils.getString(Constants.TAG_USER_TYPE, "")
                    .equals(Constants.TAG_USER)
            ) {
                apiInterface.userResetPassword(requestMap)
            } else {
                apiInterface.taskerResetPassword(requestMap)
            }
            call.enqueue(object : Callback<HashMap<String, String>> {
                override fun onResponse(
                    call: Call<HashMap<String, String>>,
                    response: Response<HashMap<String, String>>
                ) {
                    hideLoading()
                    if (response.isSuccessful) {
                        if (response.body()?.get(ApiConstants.TAG_STATUS_CODE)
                                ?.toInt() == ApiConstants.OK
                        ) {
                            AppUtils.makeToast(
                                response.body()?.get(Constants.TAG_MESSAGE).toString()
                            )
//                            AppUtils.makeToast(mContext.getString(R.string.password_changed_successfully))
                            finish()
                        } else if (response.body()?.get(ApiConstants.TAG_STATUS_CODE)
                                ?.toInt() == ApiConstants.INVALID_REQUEST
                        ) {
                            AppUtils.makeToast(
                                response.body()?.get(Constants.TAG_MESSAGE).toString()
                            )
                        } else {
                            AppUtils.makeToast(getString(R.string.something_went_wrong))
                        }
                    }
                }

                override fun onFailure(call: Call<HashMap<String, String>>, t: Throwable) {
                    hideLoading()
                    call.cancel()
                    t.printStackTrace()
                }

            })
        } else {
            AppUtils.showNoInternetSnack(
                this@ChangePasswordActivity,
                binding.parentLay,
                false
            )
        }
    }

    override fun onNetworkStateChanged(isConnected: Boolean) {
        AppUtils.showNoInternetSnack(
            this@ChangePasswordActivity,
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