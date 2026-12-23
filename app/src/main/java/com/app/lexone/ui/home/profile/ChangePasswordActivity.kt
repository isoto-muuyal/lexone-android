package com.app.lexone.ui.home.profile

import android.content.Context
import android.os.Bundle
import android.text.TextUtils
import android.view.View
import com.app.lexone.R
import com.app.lexone.api.ApiConstants
import com.app.lexone.api.ApiInterface
import com.app.lexone.app.BaseActivity
import com.app.lexone.databinding.ActivityChangePasswordBinding
import com.app.lexone.helper.LocaleManager
import com.app.lexone.helper.connectivity.NetworkStatus
import com.app.lexone.ui.DialogLoadingProgress
import com.app.lexone.utils.AppUtils
import com.app.lexone.utils.Constants
import com.app.lexone.utils.GetSet
import com.app.lexone.utils.PrefUtils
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
        binding.toolBar.txtTitle.text = getString(R.string.change_password)
        binding.toolBar.txtTitle.visibility = View.VISIBLE
        if (PrefUtils.getBoolean(Constants.TAG_MUST_CHANGE_PASSWORD, false)) {
            binding.toolBar.btnBack.visibility = View.GONE
        }
        binding.toolBar.btnBack.setOnClickListener {
            if (!PrefUtils.getBoolean(Constants.TAG_MUST_CHANGE_PASSWORD, false)) onBackPressed()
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
                            if (PrefUtils.getBoolean(Constants.TAG_MUST_CHANGE_PASSWORD, false)) {
                                PrefUtils.save(Constants.TAG_MUST_CHANGE_PASSWORD, false)
                                val intent = android.content.Intent(this@ChangePasswordActivity, HomeActivity::class.java)
                                intent.addFlags(android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK or android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                startActivity(intent)
                            }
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

    @Deprecated("Legacy back callback")
    override fun onBackPressed() {
        if (!PrefUtils.getBoolean(Constants.TAG_MUST_CHANGE_PASSWORD, false)) super.onBackPressed()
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
