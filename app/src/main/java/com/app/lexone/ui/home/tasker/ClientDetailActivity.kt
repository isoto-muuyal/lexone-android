package com.app.lexone.ui.home.tasker

import android.os.Bundle
import android.view.View
import com.app.lexone.R
import com.app.lexone.api.ApiClient
import com.app.lexone.api.WebApiInterface
import com.app.lexone.app.BaseActivity
import com.app.lexone.databinding.ActivityClientDetailBinding
import com.app.lexone.databinding.ActivityToolbarBinding
import com.app.lexone.helper.LocaleManager
import com.app.lexone.model.BaseResponse
import com.app.lexone.model.Client
import com.app.lexone.model.ClientDetailResponse
import com.app.lexone.utils.AppUtils
import com.app.lexone.utils.GetSet
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class ClientDetailActivity : BaseActivity() {

    private lateinit var binding: ActivityClientDetailBinding
    private var clientId: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityClientDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        clientId = intent.getStringExtra("client_id") ?: ""

        initView()
        loadClientDetail()
    }

    private fun initView() {
        val toolbarBinding = ActivityToolbarBinding.bind(binding.toolBar.root)
        toolbarBinding.txtTitle.text = "Client Detail"
        if (LocaleManager.isRTL()) toolbarBinding.btnBack.rotation = 180f
        toolbarBinding.btnBack.setOnClickListener { onBackPressed() }

        binding.btnSaveNotes.setOnClickListener { saveNotes() }
    }

    private fun loadClientDetail() {
        ApiClient.createWebService(WebApiInterface::class.java)
            .getClientDetail(GetSet.getUserId(), clientId)
            .enqueue(object : Callback<ClientDetailResponse> {
                override fun onResponse(call: Call<ClientDetailResponse>, response: Response<ClientDetailResponse>) {
                    if (response.isSuccessful && response.body() != null) {
                        renderClient(response.body()!!.client)
                    }
                }

                override fun onFailure(call: Call<ClientDetailResponse>, t: Throwable) {
                    AppUtils.makeToast(getString(R.string.something_went_wrong))
                }
            })
    }

    private fun renderClient(client: Client) {
        binding.txtName.text = client.name
        binding.txtEmail.text = client.email
        binding.txtPhone.text = client.phone
        binding.txtAddress.text = client.address
        binding.edtNotes.setText(client.notes ?: "")
    }

    private fun saveNotes() {
        val notes = binding.edtNotes.text.toString()
        ApiClient.createWebService(WebApiInterface::class.java)
            .saveClientNotes(clientId, GetSet.getUserId(), notes)
            .enqueue(object : Callback<BaseResponse> {
                override fun onResponse(call: Call<BaseResponse>, response: Response<BaseResponse>) {
                    if (response.isSuccessful) {
                        AppUtils.makeToast("Notes saved")
                    }
                }

                override fun onFailure(call: Call<BaseResponse>, t: Throwable) {
                    AppUtils.makeToast("Failed to save notes")
                }
            })
    }

    override fun onNetworkStateChanged(isConnected: Boolean) {}
}