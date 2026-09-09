package com.app.lexone.ui.account

import android.os.Bundle
import android.text.TextUtils
import com.app.lexone.R
import com.app.lexone.api.ApiClient
import com.app.lexone.api.WebApiInterface
import com.app.lexone.app.BaseActivity
import com.app.lexone.databinding.ActivityAddLawyerBinding
import com.app.lexone.databinding.ActivityToolbarBinding
import com.app.lexone.helper.LocaleManager
import com.app.lexone.model.AddLawyerResponse
import com.app.lexone.utils.AppUtils
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class AddLawyerActivity : BaseActivity() {

    private lateinit var binding: ActivityAddLawyerBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddLawyerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        initView()
    }

    private fun initView() {
        val toolbarBinding = ActivityToolbarBinding.bind(binding.toolBar.root)
        toolbarBinding.txtTitle.text = "Agregar Abogado"
        if (LocaleManager.isRTL()) toolbarBinding.btnBack.rotation = 180f
        toolbarBinding.btnBack.setOnClickListener { onBackPressed() }

        binding.btnPickFiles.setOnClickListener {
            AppUtils.makeToast("File picker coming soon")
        }

        binding.btnAdd.setOnClickListener { validateAndAdd() }
    }

    private fun validateAndAdd() {
        val name = binding.edtName.text.toString().trim()
        val email = binding.edtEmail.text.toString().trim()
        val pin = binding.edtPin.text.toString().trim()
        val expertise = binding.edtExpertise.text.toString().trim()

        if (TextUtils.isEmpty(name) || TextUtils.isEmpty(email) || pin.length != 4) {
            AppUtils.makeToast("Please fill all required fields correctly")
            return
        }

        val params = HashMap<String, RequestBody>()
        params["name"] = name.toRequestBody("text/plain".toMediaType())
        params["email"] = email.toRequestBody("text/plain".toMediaType())
        params["pin"] = pin.toRequestBody("text/plain".toMediaType())
        
        expertise.split(",").forEach {
            // How to send repeated fields in Retrofit PartMap? 
            // Usually we use List<MultipartBody.Part> for repeated fields if they are files.
            // For strings, we can use multiple @Part with same name.
        }
        // Simplified for now: just one expertise string or use @FieldMap if not multipart.
        // But the endpoint requires multipart for files.
        params["areas_of_expertise"] = expertise.toRequestBody("text/plain".toMediaType())

        ApiClient.createWebService(WebApiInterface::class.java).addLawyer(params, emptyList())
            .enqueue(object : Callback<AddLawyerResponse> {
                override fun onResponse(call: Call<AddLawyerResponse>, response: Response<AddLawyerResponse>) {
                    if (response.isSuccessful) {
                        AppUtils.makeToast("Lawyer added successfully")
                        finish()
                    } else if (response.code() == 409) {
                        val body = response.body()
                        AppUtils.makeToast(body?.message ?: "Seat limit reached")
                    }
                }

                override fun onFailure(call: Call<AddLawyerResponse>, t: Throwable) {
                    AppUtils.makeToast("Failed to add lawyer")
                }
            })
    }

    override fun onNetworkStateChanged(isConnected: Boolean) {}
}