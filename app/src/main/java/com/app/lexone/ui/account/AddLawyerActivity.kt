package com.app.lexone.ui.account

import android.app.Activity
import android.os.Bundle
import android.text.Editable
import android.text.TextUtils
import android.text.TextWatcher
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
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
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import timber.log.Timber

/**
 * "Agregar integrante" for a law office (POST despacho/addlawyer, web API).
 * Lawyer: needs a cédula verified for the same name (CedulaVerificationActivity) and uses a seat.
 * Staff: no cédula, no seat, no areas of expertise. Contract: LexOneWeb-API/CedulaVerification.md
 */
class AddLawyerActivity : BaseActivity() {

    companion object {
        /** Optional: true when the office has no lawyer seats left (only staff can be added). */
        const val EXTRA_SEATS_FULL = "seats_full"
        const val EXTRA_SEAT_PRICE = "seat_price"
        private const val MEMBER_LAWYER = "lawyer"
        private const val MEMBER_STAFF = "staff"
    }

    private lateinit var binding: ActivityAddLawyerBinding
    private var cedulaToken: String? = null
    private var cedulaName: String? = null
    private var isSaving = false

    private val isLawyer: Boolean get() = binding.rgMemberType.checkedRadioButtonId == R.id.rbLawyer

    private val cedulaLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val token = result.data?.getStringExtra(CedulaVerificationActivity.EXTRA_TOKEN)
        if (result.resultCode == Activity.RESULT_OK && !token.isNullOrEmpty()) {
            cedulaToken = token
            cedulaName = result.data?.getStringExtra(CedulaVerificationActivity.EXTRA_NAME)
            submit()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddLawyerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        initView()
    }

    private fun initView() {
        val toolbarBinding = ActivityToolbarBinding.bind(binding.toolBar.root)
        toolbarBinding.txtTitle.text = getString(R.string.add_member_title)
        if (LocaleManager.isRTL()) toolbarBinding.btnBack.rotation = 180f
        toolbarBinding.btnBack.setOnClickListener { onBackPressed() }

        binding.btnPickFiles.setOnClickListener {
            AppUtils.makeToast("Proximamente")
        }

        if (intent.getBooleanExtra(EXTRA_SEATS_FULL, false)) {
            binding.rbLawyer.isEnabled = false
            binding.rbStaff.isChecked = true
            showSeatLimit(intent.getStringExtra(EXTRA_SEAT_PRICE))
        }
        binding.rgMemberType.setOnCheckedChangeListener { _, _ -> applyMemberType() }
        applyMemberType()

        // A different name needs a new cédula verification.
        binding.edtName.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                if (s.toString().trim() != cedulaName) cedulaToken = null
            }
        })

        binding.btnAdd.setOnClickListener { validateAndAdd() }
    }

    private fun applyMemberType() {
        val lawyer = isLawyer
        binding.txtNameLabel.text = getString(if (lawyer) R.string.member_full_name_lawyer else R.string.member_full_name)
        binding.txtExpertiseLabel.visibility = if (lawyer) View.VISIBLE else View.GONE
        binding.edtExpertise.visibility = if (lawyer) View.VISIBLE else View.GONE
    }

    private fun showSeatLimit(price: String?) {
        binding.txtSeatLimit.text = getString(R.string.member_seat_limit, price ?: "0")
        binding.txtSeatLimit.visibility = View.VISIBLE
    }

    private fun validateAndAdd() {
        val name = binding.edtName.text.toString().trim()
        val email = binding.edtEmail.text.toString().trim()
        val pin = binding.edtPin.text.toString().trim()

        if (name.length < 3 || TextUtils.isEmpty(email) || !AppUtils.isValidEmail(email) || pin.length != 4) {
            AppUtils.makeToast(getString(R.string.member_fill_fields))
            return
        }
        if (isLawyer && (cedulaToken.isNullOrEmpty() || cedulaName != name)) {
            cedulaToken = null
            cedulaLauncher.launch(CedulaVerificationActivity.intent(this, name, useWebApi = true))
            return
        }
        submit()
    }

    private fun submit() {
        if (isSaving) return
        val lawyer = isLawyer
        val text = "text/plain".toMediaType()
        val params = HashMap<String, RequestBody>()
        params["name"] = binding.edtName.text.toString().trim().toRequestBody(text)
        params["email"] = binding.edtEmail.text.toString().trim().toRequestBody(text)
        params["pin"] = binding.edtPin.text.toString().trim().toRequestBody(text)
        params["member_type"] = (if (lawyer) MEMBER_LAWYER else MEMBER_STAFF).toRequestBody(text)
        if (lawyer) params["cedula_token"] = cedulaToken.orEmpty().toRequestBody(text)

        // One "areas_of_expertise" part per area (the API reads repeated fields).
        val areaParts = if (lawyer) {
            binding.edtExpertise.text.toString().split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .map { MultipartBody.Part.createFormData("areas_of_expertise", it) }
        } else {
            emptyList()
        }

        isSaving = true
        binding.btnAdd.isEnabled = false
        ApiClient.createWebService(WebApiInterface::class.java).addLawyer(params, areaParts)
            .enqueue(object : Callback<AddLawyerResponse> {
                override fun onResponse(call: Call<AddLawyerResponse>, response: Response<AddLawyerResponse>) {
                    isSaving = false
                    binding.btnAdd.isEnabled = true
                    val body = response.body()
                    // The API answers HTTP 200 with the result in status_code.
                    when {
                        body == null -> AppUtils.makeToast(getString(R.string.member_add_failed))
                        body.statusCode == 200 -> {
                            AppUtils.makeToast(getString(if (lawyer) R.string.member_added_lawyer else R.string.member_added_staff))
                            setResult(Activity.RESULT_OK)
                            finish()
                        }
                        body.errorCode?.startsWith("CEDULA") == true -> {
                            cedulaToken = null
                            AppUtils.makeToast(
                                CedulaVerificationActivity.errorText(this@AddLawyerActivity, body.errorCode)
                                    ?: body.message ?: getString(R.string.member_add_failed)
                            )
                        }
                        body.statusCode == 409 && body.lawyerSeatPrice != null -> {
                            showSeatLimit(body.lawyerSeatPrice)
                            binding.rbLawyer.isEnabled = false
                            binding.rbStaff.isChecked = true
                        }
                        else -> AppUtils.makeToast(body.message ?: getString(R.string.member_add_failed))
                    }
                }

                override fun onFailure(call: Call<AddLawyerResponse>, t: Throwable) {
                    Timber.e(t, "add member failed")
                    isSaving = false
                    binding.btnAdd.isEnabled = true
                    AppUtils.makeToast(getString(R.string.member_add_failed))
                }
            })
    }

    override fun onNetworkStateChanged(isConnected: Boolean) {}
}
