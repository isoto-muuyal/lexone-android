package com.app.tudoayuda.ui.home.profile.tasker

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextUtils
import android.view.View
import com.app.tudoayuda.R
import com.app.tudoayuda.api.ApiConstants
import com.app.tudoayuda.api.ApiInterface
import com.app.tudoayuda.app.BaseActivity
import com.app.tudoayuda.databinding.ActivityAboutBinding
import com.app.tudoayuda.helper.connectivity.NetworkStatus
import com.app.tudoayuda.helper.LocaleManager
import com.app.tudoayuda.model.ProfileResponse
import com.app.tudoayuda.ui.DialogLoadingProgress
import com.app.tudoayuda.utils.AppUtils
import com.app.tudoayuda.utils.Constants
import com.app.tudoayuda.utils.GetSet
import com.app.tudoayuda.utils.PrefUtils
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class AboutActivity : BaseActivity() {
    companion object {
        private val TAG: String = AboutActivity::class.java.simpleName
    }

    private lateinit var binding: ActivityAboutBinding
    private lateinit var apiInterface: ApiInterface
    private lateinit var mContext: Context
    private var from: String? = ""
    private lateinit var dialogLoading: DialogLoadingProgress

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAboutBinding.inflate(layoutInflater)
        setContentView(binding.root)
        apiInterface = com.app.tudoayuda.api.ApiClient.createService(ApiInterface::class.java)
        mContext = this
        if (intent.hasExtra(Constants.TAG_FROM))
            from = intent.getStringExtra(Constants.TAG_FROM)
        initView()
    }

    private fun initView() {
        dialogLoading = DialogLoadingProgress()
        binding.toolBar.txtTitle.text = getString(R.string.your_bio)
        binding.toolBar.btnBack.rotation = if (LocaleManager.isRTL()) 180f else 0f
        binding.toolBar.btnBack.setOnClickListener(View.OnClickListener {
            onBackPressed()
        })
        if (GetSet.getLoggedIn() && GetSet.getAbout() != null) {
            binding.edtBio.text = Editable.Factory.getInstance().newEditable(GetSet.getAbout())
        }
    }

    override fun onNetworkStateChanged(isConnected: Boolean) {
        AppUtils.showNoInternetSnack(this, binding.parentLay, isConnected)
    }

    fun onNextClicked(view: View) {
        if (TextUtils.isEmpty(binding.edtBio.text)) {
            AppUtils.makeToast(getString(R.string.enter_bio_description))
        } else {
            binding.edtBio.error = null
            saveProfile()
        }
    }

    private fun saveProfile() {
        if (NetworkStatus.isConnected) {
            showLoading()
            val requestMap: HashMap<String, String> = HashMap()
            requestMap[Constants.TAG_USER_ID] = GetSet.getUserId()
            requestMap[Constants.TAG_ABOUT] = binding.edtBio.text.toString()
            val call: Call<ProfileResponse> = if (PrefUtils.getString(Constants.TAG_USER_TYPE, "")
                    .equals(Constants.TAG_USER)
            ) {
                apiInterface.userProfile(requestMap)
            } else {
                apiInterface.getTaskerProfile(requestMap)
            }

            call.enqueue(object : Callback<ProfileResponse> {
                override fun onResponse(
                    call: Call<ProfileResponse>,
                    response: Response<ProfileResponse>
                ) {
                    if (response.isSuccessful) {
                        hideLoading()
                        val profileResponse: ProfileResponse? = response.body()
                        if (profileResponse?.statusCode == ApiConstants.OK) {
                            if (PrefUtils.getString(Constants.TAG_USER_TYPE, "")
                                    .equals(Constants.TAG_TASKER)
                            ) {
                                PrefUtils.save(Constants.TAG_ABOUT, profileResponse.about)
                                GetSet.setAbout(
                                    PrefUtils.getString(Constants.TAG_ABOUT, "").toString()
                                )
                            }
                            AppUtils.makeToast(mContext.getString(R.string.profile_updated_successfully))
                            if (from == Constants.TAG_SIGNUP) {
                                val intent: Intent =
                                    Intent(this@AboutActivity, VerificationActivity::class.java)
                                intent.putExtra(Constants.TAG_FROM, from)
                                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                                startActivity(intent)
                            } else {
                                finish()
                            }
                        } else if (profileResponse?.statusCode == ApiConstants.UNAUTHORIZED) {
                            AppUtils.makeToast(profileResponse.message)
                            GetSet.logout(this@AboutActivity)
                        } else if (profileResponse?.statusCode == ApiConstants.INVALID_REQUEST) {
                            AppUtils.makeToast(profileResponse.message)
                        } else {
                            AppUtils.makeToast(getString(R.string.something_went_wrong))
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
            AppUtils.showNoInternetSnack(this@AboutActivity, binding.parentLay, false)
        }
    }

    /*override fun onBackPressed() {
        if (!from.isNullOrEmpty() && from.toString() == Constants.TAG_SIGNUP) {
            AppUtils.showSignupAlertDialog(this)
        } else {
            super.onBackPressed()
        }
    }*/

    private fun showLoading() {
        if (!dialogLoading.isAdded)
            dialogLoading.show(supportFragmentManager, TAG)
    }

    private fun hideLoading() {
        if (dialogLoading.isAdded)
            dialogLoading.dismissAllowingStateLoss()
    }
}