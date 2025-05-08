package com.app.tudoayuda.ui.account

import android.app.Dialog
import android.content.Context
import android.os.Bundle
import android.text.InputFilter
import android.text.TextUtils
import android.util.DisplayMetrics
import android.view.View
import android.view.Window
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.app.tudoayuda.R
import com.app.tudoayuda.api.ApiConstants
import com.app.tudoayuda.api.ApiInterface
import com.app.tudoayuda.app.BaseActivity
import com.app.tudoayuda.databinding.ActivityForgotPasswordBinding
import com.app.tudoayuda.helper.LocaleManager
import com.app.tudoayuda.helper.connectivity.NetworkStatus
import com.app.tudoayuda.utils.AppUtils
import com.app.tudoayuda.utils.Constants
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class ForgotPasswordActivity : BaseActivity() {
    companion object {
        val TAG = ForgotPasswordActivity::class.java.simpleName
    }

    private lateinit var apiInterface: ApiInterface
    private lateinit var mContext: Context
    private lateinit var binding: ActivityForgotPasswordBinding
    private var from: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityForgotPasswordBinding.inflate(layoutInflater)
        setContentView(binding.root)
        mContext = this
        apiInterface = com.app.tudoayuda.api.ApiClient.createService(ApiInterface::class.java)
        if (intent.hasExtra(Constants.TAG_FROM)) {
            from = intent.getStringExtra(Constants.TAG_FROM)
        }
        initView()
    }

    private fun initView() {
        if (LocaleManager.isRTL())
            binding.btnBack.rotation = 180f
        else
            binding.btnBack.rotation = 0f

        binding.btnBack.setOnClickListener(View.OnClickListener {
            onBackPressed()
        })
        binding.edtEmail.filters =
            arrayOf<InputFilter>(
                AppUtils.EMAIL_FILTER
            )
    }

    override fun onNetworkStateChanged(isConnected: Boolean) {
        AppUtils.showNoInternetSnack(this, binding.parentLay, isConnected)
    }

    fun onForgotClicked(view: View) {
        if (TextUtils.isEmpty(binding.edtEmail.text)) {
            binding.edtEmail.error = getString(R.string.enter_email)
        } else if (!AppUtils.isValidEmail(binding.edtEmail.text.toString())) {
            binding.edtEmail.error = getString(R.string.enter_valid_email)
        } else {
            binding.btnReset.isEnabled = false
            sendResetPassword(binding.edtEmail.text.toString())
        }
    }

    private fun sendResetPassword(email: String) {
        if (NetworkStatus.isConnected) {
            var call: Call<java.util.HashMap<String, String>> =
                if (from != null && from.equals(Constants.TAG_USER)) {
                    apiInterface.userForgotPassword(email)
                } else {
                    apiInterface.taskerForgotPassword(email)
                }

            call.enqueue(object : Callback<HashMap<String, String>> {
                override fun onResponse(
                    call: Call<HashMap<String, String>>,
                    response: Response<HashMap<String, String>>
                ) {
                    if (response.isSuccessful) {
                        binding.btnReset.isEnabled = true
                        if (response.body()?.get(ApiConstants.TAG_STATUS_CODE)
                                .equals("" + ApiConstants.OK)
                        ) {
//                            AppUtils.makeToast(getString(R.string.reset_password_sent))
                            showAlertDialog(
                                response.body()?.get(ApiConstants.TAG_MESSAGE).toString()
                            )
                        } else {
                            AppUtils.makeToast(
                                response.body()?.get(ApiConstants.TAG_MESSAGE).toString()
                            )
                        }
                    } else {
                        binding.btnReset.isEnabled = true
                    }
                }

                override fun onFailure(call: Call<HashMap<String, String>>, t: Throwable) {
                    call.cancel()
                    t.printStackTrace()
                    binding.btnReset.isEnabled = true
                }

            })
        } else {
            AppUtils.showNoInternetSnack(this, binding.parentLay, false)
            binding.btnReset.isEnabled = true
        }
    }

    private fun showAlertDialog(message: String) {
        val dialog =
            Dialog(this, com.stripe.android.R.style.MaterialAlertDialog_Material3)
        dialog.setCancelable(false)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(R.layout.dialog_permission_alert)
        val displayMetrics = DisplayMetrics()
        windowManager.defaultDisplay.getMetrics(displayMetrics)
        dialog.window?.setLayout(
            displayMetrics.widthPixels * 90 / 100,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )

        dialog.window?.setBackgroundDrawable(
            ContextCompat.getDrawable(
                mContext, R.drawable.rounded_square_white_bg
            )
        )
        dialog.window?.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
        dialog.window?.addFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS)
        val txtTitle = dialog.findViewById(R.id.txtTitle) as TextView
        val txtMessage = dialog.findViewById(R.id.txtMessage) as TextView
        val btnOk = dialog.findViewById(R.id.btnOk) as Button
        val btnCancel = dialog.findViewById(R.id.btnCancel) as Button
        txtTitle.visibility = View.GONE
        btnCancel.visibility = View.GONE
        txtMessage.text = message
        btnOk.setOnClickListener {
            finish()
        }
        btnCancel.setOnClickListener {
            dialog.dismiss()
        }
        dialog.show()
    }
}