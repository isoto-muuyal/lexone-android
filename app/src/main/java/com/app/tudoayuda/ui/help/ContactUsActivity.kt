package com.app.tudoayuda.ui.help

import android.content.Context
import android.os.Bundle
import android.text.Editable
import android.text.InputFilter
import android.text.TextUtils
import android.view.View
import com.app.tudoayuda.R
import com.app.tudoayuda.api.ApiConstants
import com.app.tudoayuda.api.ApiInterface
import com.app.tudoayuda.app.BaseActivity
import com.app.tudoayuda.databinding.ActivityContactUsBinding
import com.app.tudoayuda.helper.LocaleManager
import com.app.tudoayuda.utils.AppUtils
import com.app.tudoayuda.utils.Constants
import com.app.tudoayuda.utils.GetSet
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class ContactUsActivity : BaseActivity() {

    companion object {
        val TAG = ContactUsActivity::class.java.simpleName
    }

    lateinit var mContext: Context
    lateinit var apiInterface: ApiInterface
    private lateinit var binding: ActivityContactUsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityContactUsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        mContext = this
        apiInterface = com.app.tudoayuda.api.ApiClient.createService(ApiInterface::class.java)

        initView()
    }

    private fun initView() {
        if (LocaleManager.isRTL()) {
            binding.toolBar.btnBack.rotation = 180F
        } else {
            binding.toolBar.btnBack.rotation = 0F
        }
        binding.toolBar.txtTitle.text = getString(R.string.contact_us)
        binding.edtEmail.filters =
            arrayOf<InputFilter>(
                AppUtils.EMAIL_FILTER
            )
        binding.edtName.text = Editable.Factory.getInstance().newEditable(GetSet.getName())
        binding.edtEmail.text = Editable.Factory.getInstance().newEditable(GetSet.getEmail())
        binding.edtMobile.text = Editable.Factory.getInstance().newEditable(GetSet.getMobile())

        binding.toolBar.btnBack.setOnClickListener(
            View.OnClickListener {
                onBackPressed()
            }
        )
    }

    fun onSendClicked(view: View) {
        when {
            TextUtils.isEmpty(binding.edtName.text) -> {
                binding.edtName.error = getString(R.string.enter_name)
            }
            binding.edtName.text.toString().length < 3 -> {
                binding.edtName.error = getString(R.string.name_minimum_characters)
            }
            TextUtils.isEmpty(binding.edtEmail.text) -> {
                binding.edtEmail.error = getString(R.string.enter_email)
            }
            !AppUtils.isValidEmail(binding.edtEmail.text.toString()) -> {
                binding.edtEmail.error = getString(R.string.enter_valid_email)
            }
            TextUtils.isEmpty(binding.edtMobile.text) -> {
                binding.edtMobile.error = getString(R.string.enter_mobile_number)
            }
            TextUtils.isEmpty(binding.edtMessage.text) -> {
                binding.edtMessage.error = getString(R.string.enter_message)
            }
            else -> {
                callContactUs()
            }
        }
    }

    private fun callContactUs() {
        val requestMap: HashMap<String, String> = HashMap()
        requestMap[Constants.TAG_USER_ID] = GetSet.getUserId().toString()
        requestMap[Constants.TAG_NAME] = binding.edtName.text.toString()
        requestMap[Constants.TAG_EMAIL] = binding.edtEmail.text.toString()
        requestMap[Constants.TAG_MOBILE] = binding.edtMobile.text.toString()
        requestMap[Constants.TAG_DESCRIPTION] = binding.edtMessage.text.toString()
        val call: Call<HashMap<String, String>> = apiInterface.sendContactUs(requestMap)
        call.enqueue(object : Callback<HashMap<String, String>> {
            override fun onResponse(
                call: Call<HashMap<String, String>>,
                response: Response<HashMap<String, String>>
            ) {
                if (response.code() == ApiConstants.OK && response.body()
                        ?.get(ApiConstants.TAG_STATUS_CODE)
                        ?.toInt() == ApiConstants.OK
                ) {
                    AppUtils.makeToast(getString(R.string.mail_send_successfully))
                    finish()
                } else if (response.code() == ApiConstants.UNAUTHORIZED) {
                    GetSet.logout(this@ContactUsActivity)
                }
            }

            override fun onFailure(call: Call<HashMap<String, String>>, t: Throwable) {
                call.cancel()
                t.printStackTrace()
            }

        })
    }

    override fun onNetworkStateChanged(isConnected: Boolean) {
        AppUtils.showNoInternetSnack(
            this@ContactUsActivity,
            binding.parentLay,
            isConnected
        )
    }

}