package com.app.lexone.ui.account

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import com.app.lexone.R
import com.app.lexone.api.ApiClient
import com.app.lexone.api.ApiInterface
import com.app.lexone.api.WebApiInterface
import com.app.lexone.app.BaseActivity
import com.app.lexone.databinding.ActivityCedulaVerificationBinding
import com.app.lexone.databinding.ActivityToolbarBinding
import com.app.lexone.helper.LocaleManager
import com.app.lexone.model.CedulaVerifyResponse
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import timber.log.Timber

/**
 * Cédula profesional verification step (lawyer sign-up and "add lawyer" to a law office).
 * The user picks the PDF of the cédula; POST cedula/verify reads the number, checks SEP and
 * compares the name. On success the activity returns the verification token (valid 1 hour),
 * which the caller sends as `cedula_token`. Contract: LexOneWeb-API/CedulaVerification.md
 */
class CedulaVerificationActivity : BaseActivity() {

    companion object {
        const val EXTRA_NAME = "cedula_name"
        const val EXTRA_USE_WEB_API = "cedula_use_web_api"
        const val EXTRA_TOKEN = "cedula_token"
        private const val MAX_PDF_BYTES = 5 * 1024 * 1024

        /** @param useWebApi true for law-office screens (web API), false for lawyer sign-up (mobile API). */
        fun intent(context: Context, name: String, useWebApi: Boolean): Intent =
            Intent(context, CedulaVerificationActivity::class.java)
                .putExtra(EXTRA_NAME, name)
                .putExtra(EXTRA_USE_WEB_API, useWebApi)

        /** Maps an API `error_code` to the text shown to the user; null when the code is unknown. */
        fun errorText(context: Context, errorCode: String?, holderName: String? = null): String? =
            when (errorCode) {
                "CEDULA_NUMBER_MISMATCH" -> context.getString(R.string.cedula_number_mismatch)
                "CEDULA_NUMBER_INVALID" -> context.getString(R.string.cedula_number_invalid)
                "CEDULA_NOT_FOUND" -> context.getString(R.string.cedula_not_found)
                "CEDULA_NAME_MISMATCH" -> listOfNotNull(
                    context.getString(R.string.cedula_name_mismatch), holderName
                ).joinToString(" ")
                "CEDULA_NOT_LAW_PROFESSION" -> context.getString(R.string.cedula_not_law)
                "CEDULA_ALREADY_REGISTERED" -> context.getString(R.string.cedula_already_registered)
                "CEDULA_FILE_INVALID", "CEDULA_FILE_TOO_LARGE" -> context.getString(R.string.cedula_file_invalid)
                "CEDULA_TOO_MANY_ATTEMPTS" -> context.getString(R.string.cedula_too_many)
                "CEDULA_SERVICE_UNAVAILABLE" -> context.getString(R.string.cedula_service_unavailable)
                "CEDULA_REQUIRED", "CEDULA_TOKEN_INVALID" -> context.getString(R.string.cedula_required)
                else -> null
            }
    }

    private lateinit var binding: ActivityCedulaVerificationBinding
    private var fullName = ""
    private var useWebApi = false
    private var pdfBytes: ByteArray? = null
    private var pdfName = "cedula.pdf"
    private var token: String? = null

    private val pickPdf = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) loadPdf(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCedulaVerificationBinding.inflate(layoutInflater)
        setContentView(binding.root)

        fullName = intent.getStringExtra(EXTRA_NAME).orEmpty().trim()
        useWebApi = intent.getBooleanExtra(EXTRA_USE_WEB_API, false)

        val toolbarBinding = ActivityToolbarBinding.bind(binding.toolBar.root)
        toolbarBinding.txtTitle.text = getString(R.string.cedula_title)
        if (LocaleManager.isRTL()) toolbarBinding.btnBack.rotation = 180f
        toolbarBinding.btnBack.setOnClickListener { onBackPressed() }

        binding.txtName.text = getString(R.string.cedula_name_label, fullName)
        binding.btnPickPdf.setOnClickListener { pickPdf.launch(arrayOf("application/pdf")) }
        binding.btnVerify.setOnClickListener { verify() }
        binding.btnContinue.setOnClickListener {
            val result = Intent().putExtra(EXTRA_TOKEN, token).putExtra(EXTRA_NAME, fullName)
            setResult(Activity.RESULT_OK, result)
            finish()
        }
    }

    private fun loadPdf(uri: Uri) {
        try {
            val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() }
            if (bytes == null || bytes.size > MAX_PDF_BYTES) {
                showMessage(getString(R.string.cedula_file_invalid))
                return
            }
            pdfBytes = bytes
            pdfName = displayName(uri) ?: "cedula.pdf"
            binding.txtFile.text = pdfName
            resetResult()
            binding.btnVerify.isEnabled = true
        } catch (e: Exception) {
            Timber.e(e, "cedula: could not read PDF")
            showMessage(getString(R.string.cedula_file_unreadable))
        }
    }

    private fun displayName(uri: Uri): String? =
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }

    private fun verify() {
        val bytes = pdfBytes ?: return
        val askingNumber = binding.edtNumber.visibility == View.VISIBLE
        val number = binding.edtNumber.text.toString().trim()
        if (askingNumber && number.length !in 4..10) {
            showMessage(getString(R.string.cedula_number_invalid))
            return
        }

        val text = "text/plain".toMediaType()
        val params = HashMap<String, RequestBody>()
        params["name"] = fullName.toRequestBody(text)
        if (askingNumber) params["cedula_number"] = number.toRequestBody(text)
        val filePart = MultipartBody.Part.createFormData(
            "file", pdfName, bytes.toRequestBody("application/pdf".toMediaType())
        )

        val call = if (useWebApi) {
            ApiClient.createWebService(WebApiInterface::class.java).verifyCedula(filePart, params)
        } else {
            ApiClient.createService(ApiInterface::class.java).verifyCedula(filePart, params)
        }
        setLoading(true)
        call.enqueue(object : Callback<CedulaVerifyResponse> {
            override fun onResponse(call: Call<CedulaVerifyResponse>, response: Response<CedulaVerifyResponse>) {
                setLoading(false)
                val body = response.body()
                if (body == null) {
                    showMessage(getString(R.string.cedula_service_unavailable))
                    return
                }
                handle(body)
            }

            override fun onFailure(call: Call<CedulaVerifyResponse>, t: Throwable) {
                Timber.e(t, "cedula: verify failed")
                setLoading(false)
                showMessage(getString(R.string.cedula_service_unavailable))
            }
        })
    }

    private fun handle(body: CedulaVerifyResponse) {
        if (body.statusCode == 200 && !body.verificationToken.isNullOrEmpty()) {
            token = body.verificationToken
            val cedula = body.cedula
            binding.txtResult.text = listOf(
                "✓ " + getString(R.string.cedula_verified),
                cedula?.nombreCompleto.orEmpty(),
                getString(R.string.cedula_number_label, cedula?.numero.orEmpty()),
                cedula?.profesion.orEmpty(),
                cedula?.institucion.orEmpty()
            ).filter { it.isNotBlank() }.joinToString("\n")
            binding.txtResult.visibility = View.VISIBLE
            binding.btnContinue.visibility = View.VISIBLE
            binding.btnVerify.visibility = View.GONE
            binding.btnPickPdf.isEnabled = false
            binding.edtNumber.isEnabled = false
            return
        }
        if (body.errorCode == "CEDULA_NUMBER_NOT_FOUND") {
            binding.txtNumberHint.visibility = View.VISIBLE
            binding.edtNumber.visibility = View.VISIBLE
            binding.edtNumber.requestFocus()
            return
        }
        showMessage(
            errorText(this, body.errorCode, body.cedula?.nombreCompleto)
                ?: body.message
                ?: getString(R.string.cedula_service_unavailable)
        )
    }

    private fun resetResult() {
        token = null
        binding.txtResult.visibility = View.GONE
        binding.btnContinue.visibility = View.GONE
        binding.btnVerify.visibility = View.VISIBLE
    }

    private fun setLoading(loading: Boolean) {
        binding.progress.visibility = if (loading) View.VISIBLE else View.GONE
        binding.btnVerify.isEnabled = !loading
        binding.btnPickPdf.isEnabled = !loading
    }

    private fun showMessage(message: String) {
        if (isFinishing) return
        AlertDialog.Builder(this)
            .setMessage(message)
            .setPositiveButton(android.R.string.ok, null)
            .show()
    }

    override fun onNetworkStateChanged(isConnected: Boolean) {}
}
