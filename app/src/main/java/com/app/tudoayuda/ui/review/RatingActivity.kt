package com.app.tudoayuda.ui.review

import android.app.Activity
import android.content.Context
import android.os.Bundle
import android.text.Editable
import android.text.TextUtils
import android.view.View
import com.bumptech.glide.Glide
import com.google.gson.Gson
import com.app.tudoayuda.R
import com.app.tudoayuda.api.ApiConstants
import com.app.tudoayuda.api.ApiInterface
import com.app.tudoayuda.app.BaseActivity
import com.app.tudoayuda.databinding.ActivityRatingBinding
import com.app.tudoayuda.helper.connectivity.NetworkStatus
import com.app.tudoayuda.helper.LocaleManager
import com.app.tudoayuda.ui.DialogLoadingProgress
import com.app.tudoayuda.utils.AppUtils
import com.app.tudoayuda.utils.Constants
import com.app.tudoayuda.utils.GetSet
import com.willy.ratingbar.BaseRatingBar
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import timber.log.Timber

class RatingActivity : BaseActivity() {

    companion object {
        val TAG: String = RatingActivity::class.java.simpleName
    }

    private lateinit var mContext: Context
    lateinit var binding: ActivityRatingBinding
    lateinit var apiInterface: ApiInterface
    private lateinit var dialogLoading: DialogLoadingProgress
    private lateinit var bookingId: String
    private var from: String? = null
    private var type: String? = null
    private var reviewId: String? = null
    private var userId: String? = null
    private var userName: String? = null
    private var userImage: String? = null
    private var rating: Float = 0F
    private var description: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRatingBinding.inflate(layoutInflater)
        setContentView(binding.root)
        apiInterface = com.app.tudoayuda.api.ApiClient.createService(ApiInterface::class.java)
        initValues()
        initView()
    }

    private fun initValues() {
        mContext = this
        apiInterface = com.app.tudoayuda.api.ApiClient.createService(ApiInterface::class.java)
        from = intent.getStringExtra(Constants.TAG_FROM)
        type = intent.getStringExtra(Constants.TAG_TYPE)
        bookingId = intent.getStringExtra(Constants.TAG_BOOKING_ID)!!
        userId = intent.getStringExtra(Constants.TAG_USER_ID)
        userName = intent.getStringExtra(Constants.TAG_NAME)
        userImage = intent.getStringExtra(Constants.TAG_USER_IMAGE)
        if (type != null && type.equals(Constants.TAG_EDIT)) {
            reviewId = intent.getStringExtra(Constants.TAG_REVIEW_ID)
            rating = intent.getFloatExtra(Constants.TAG_RATING, 0F)
            description = intent.getStringExtra(Constants.TAG_DESCRIPTION)
        }
    }

    private fun initView() {
        dialogLoading = DialogLoadingProgress()
        if (LocaleManager.isRTL()) {
            binding.toolBar.btnBack.rotation = 180f
        } else {
            binding.toolBar.btnBack.rotation = 0f
        }
        binding.toolBar.btnBack.setOnClickListener(View.OnClickListener {
            onBackPressed()
        })
        binding.toolBar.txtTitle.visibility = View.VISIBLE
        binding.toolBar.txtTitle.text = getString(R.string.rate_and_review)
        Glide.with(this.applicationContext)
            .load(userImage)
            .error(AppUtils.getProfilePlaceHolder())
            .placeholder(AppUtils.getProfilePlaceHolder())
            .into(binding.profileImage)
        binding.txtName.text = userName
        binding.ratingBar.rating = rating
        binding.txtRatingCount.text = "$rating/" + Constants.MAX_RATING
            .toString()
        if (type != null && type.equals(Constants.TAG_EDIT) && description != null) {
            binding.edtMessage.text = Editable.Factory.getInstance().newEditable(description)
        } else {
            binding.edtMessage.text = Editable.Factory.getInstance().newEditable("")
            binding.txtRatingCount.text = "$rating/" + Constants.MAX_RATING
                .toString()
        }
        binding.ratingBar.setOnRatingChangeListener(BaseRatingBar.OnRatingChangeListener { ratingBar, rating, fromUser ->
            if (fromUser)
                binding.txtRatingCount.text = "$rating/" + Constants.MAX_RATING.toString()
        })
    }

    override fun onNetworkStateChanged(isConnected: Boolean) {
        AppUtils.showNoInternetSnack(this, binding.parentLay, isConnected)
    }

    fun onPostClicked(view: View) {
        if (TextUtils.isEmpty(binding.edtMessage.text)) {
            AppUtils.makeToast(getString(R.string.enter_review))
        } else {
            postReview()
        }
    }

    private fun postReview() {
        if (NetworkStatus.isConnected) {
            showLoading()
            val requestMap = HashMap<String, String>()
            requestMap[Constants.TAG_USER_ID] = GetSet.getUserId()
            requestMap[Constants.TAG_BOOKING_ID] = bookingId
            if (type != null && type.equals(Constants.TAG_EDIT)) {
                requestMap[Constants.TAG_REVIEW_ID] = reviewId.toString()
            }
            requestMap[Constants.TAG_DESCRIPTION] = binding.edtMessage.text.toString()
            requestMap[Constants.TAG_RATING] = binding.ratingBar.rating.toString()
            Timber.tag(TAG).d("payReward: %s", Gson().toJson(requestMap))
            val call = apiInterface.postReview(requestMap)
            call.enqueue(object : Callback<HashMap<String, String>> {
                override fun onResponse(
                    call: Call<HashMap<String, String>>,
                    response: Response<HashMap<String, String>>
                ) {
                    hideLoading()
                    if (response.isSuccessful) {
                        when {
                            response.body()?.get(ApiConstants.TAG_STATUS_CODE)
                                ?.toInt() == ApiConstants.OK -> {
                                AppUtils.makeToast(
                                    response.body()?.get(ApiConstants.TAG_MESSAGE).toString()
                                )
                                setResult(Activity.RESULT_OK)
                                finish()
                            }
                            response.body()?.get(ApiConstants.TAG_STATUS_CODE)
                                ?.toInt() == ApiConstants.UNAUTHORIZED -> {
                                AppUtils.makeToast(
                                    response.body()?.get(ApiConstants.TAG_MESSAGE).toString()
                                )
                                GetSet.logout(this@RatingActivity)
                            }
                            else -> {
                                AppUtils.makeToast(
                                    response.body()?.get(ApiConstants.TAG_MESSAGE).toString()
                                )
                            }
                        }
                    }
                }

                override fun onFailure(call: Call<HashMap<String, String>>, t: Throwable) {
                    t.printStackTrace()
                    call.cancel()
                    hideLoading()
                }

            })
        } else {
            onNetworkStateChanged(false)
        }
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