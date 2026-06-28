package com.app.lexone.ui.home.tasker

import android.os.Bundle
import android.text.TextUtils
import com.app.lexone.R
import com.app.lexone.api.ApiClient
import com.app.lexone.api.WebApiInterface
import com.app.lexone.app.BaseActivity
import com.app.lexone.databinding.ActivityCreateCaseBinding
import com.app.lexone.databinding.ActivityToolbarBinding
import com.app.lexone.helper.LocaleManager
import com.app.lexone.model.CaseDetailResponse
import com.app.lexone.utils.AppUtils
import com.app.lexone.utils.GetSet
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class CreateCaseActivity : BaseActivity() {

    private lateinit var binding: ActivityCreateCaseBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCreateCaseBinding.inflate(layoutInflater)
        setContentView(binding.root)

        initView()
    }

    private fun initView() {
        val toolbarBinding = ActivityToolbarBinding.bind(binding.toolBar.root)
        toolbarBinding.txtTitle.text = "New Case"
        if (LocaleManager.isRTL()) toolbarBinding.btnBack.rotation = 180f
        toolbarBinding.btnBack.setOnClickListener { onBackPressed() }

        binding.btnCreate.setOnClickListener { validateAndCreate() }
    }

    private fun validateAndCreate() {
        val reference = binding.edtReference.text.toString().trim()
        val clientName = binding.edtClientName.text.toString().trim()
        val description = binding.edtDescription.text.toString().trim()

        if (TextUtils.isEmpty(reference)) {
            binding.edtReference.error = "Required"
            return
        }

        val params = HashMap<String, String>()
        params["tasker_id"] = GetSet.getUserId()
        params["reference_id"] = reference
        if (clientName.isNotEmpty()) params["client_name"] = clientName
        if (description.isNotEmpty()) params["description"] = description

        ApiClient.createWebService(WebApiInterface::class.java).createCase(params)
            .enqueue(object : Callback<CaseDetailResponse> {
                override fun onResponse(call: Call<CaseDetailResponse>, response: Response<CaseDetailResponse>) {
                    if (response.isSuccessful) {
                        AppUtils.makeToast("Case created successfully")
                        finish()
                    }
                }

                override fun onFailure(call: Call<CaseDetailResponse>, t: Throwable) {
                    AppUtils.makeToast(getString(R.string.something_went_wrong))
                }
            })
    }

    override fun onNetworkStateChanged(isConnected: Boolean) {}
}