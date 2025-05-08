package com.app.tudoayuda.ui.home.profile

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import com.google.gson.Gson
import com.app.tudoayuda.R
import com.app.tudoayuda.api.ApiInterface
import com.app.tudoayuda.app.BaseActivity
import com.app.tudoayuda.databinding.ActivityLanguageBinding
import com.app.tudoayuda.helper.EqualSpacingItemDecoration
import com.app.tudoayuda.helper.LocaleManager
import com.app.tudoayuda.helper.callback.OnClicked
import com.app.tudoayuda.helper.connectivity.NetworkStatus
import com.app.tudoayuda.model.LanguageModel
import com.app.tudoayuda.model.ProfileResponse
import com.app.tudoayuda.ui.home.HomeActivity
import com.app.tudoayuda.utils.*
import kotlinx.coroutines.*
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import timber.log.Timber

class LanguageActivity : BaseActivity(), OnClicked {

    companion object {
        private val TAG = LanguageActivity::class.simpleName
    }

    private lateinit var binding: ActivityLanguageBinding
    lateinit var mContext: Context
    lateinit var locationAdapter: LanguageAdapter
    private var resourceArray: Array<String> = arrayOf()
    private var languageList: MutableList<LanguageModel> = ArrayList()
    private var from: String? = null
    private lateinit var apiInterface: ApiInterface

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val inflate = ActivityLanguageBinding.inflate(layoutInflater)
        binding = inflate;
        setContentView(inflate.root)
        initValues()
        initView()
    }

    private fun initValues() {
        mContext = this
        from = intent.getStringExtra(Constants.TAG_FROM)
        apiInterface = com.app.tudoayuda.api.ApiClient.createService(ApiInterface::class.java)
    }

    private fun initView() {
        if (LocaleManager.isRTL()) {
            binding.toolBar.btnBack.rotation = 180F
        } else {
            binding.toolBar.btnBack.rotation = 0F
        }
        binding.toolBar.txtTitle.text = getString(R.string.change_language)
        binding.toolBar.btnBack.setOnClickListener(View.OnClickListener {
            onBackPressed()
        })
        setAdapter()
    }

    private fun setAdapter() {
        binding.rvLanguage.addItemDecoration(
            EqualSpacingItemDecoration(
                resources.getDimension(R.dimen.activity_horizontal_margin).toInt(),
                EqualSpacingItemDecoration.VERTICAL
            )
        )
        if (from.equals(Constants.TAG_CHAT)) {
            val result: Deferred<MutableList<LanguageModel>> = GlobalScope.async {
                AppUtils.getLanguages(mContext)
            }
            GlobalScope.launch(Dispatchers.Main) {
                languageList = result.await()
                locationAdapter =
                    LanguageAdapter(mContext, languageList, this@LanguageActivity, from)
                binding.rvLanguage.adapter = locationAdapter
                locationAdapter.notifyDataSetChanged()
            }
        } else {
            languageList.clear()
            resourceArray = resources.getStringArray(R.array.language_array)
            for (language in resourceArray) {
                val languageSplit = language.split("-")
                val langName = languageSplit[0]
                val langCode: String = languageSplit[1]
                val model = LanguageModel(langName, langCode)
                languageList.add(model)
            }
            locationAdapter = LanguageAdapter(mContext, languageList, this, from)
            binding.rvLanguage.adapter = locationAdapter
            locationAdapter.notifyDataSetChanged()
        }
    }

    override fun onItemClicked(obj: Any?) {
        val item = obj as LanguageModel
        if (from.equals(Constants.TAG_CHAT)) {
            PrefUtils.save(Constants.TAG_TRANSLATE_LANGUAGE_CODE, item.languageCode)
            finish()
        } else {
            LocaleManager.setNewLocale(mContext, item.languageCode)
            val requestMap: HashMap<String, String> = HashMap()
            requestMap[Constants.TAG_USER_ID] = GetSet.getUserId()
            requestMap[Constants.TAG_DEVICE_TOKEN] =
                AppPref.getString(Constants.TAG_DEVICE_TOKEN, "").toString()
            requestMap[Constants.TAG_LANGUAGE_TYPE] = item.languageCode
            saveProfile(requestMap)
            val intent = Intent(mContext, HomeActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            startActivity(intent)
            finish()
        }
    }

    private fun saveProfile(requestMap: HashMap<String, String>) {
        if (NetworkStatus.isConnected) {
            Timber.tag(SettingsActivity.TAG).d("saveProfile: %s", Gson().toJson(requestMap))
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

                }

                override fun onFailure(call: Call<ProfileResponse>, t: Throwable) {
                    call.cancel()
                    Timber.tag(SettingsActivity.TAG).e("saveProfile: %s", t.message)
                }
            })
        } else {
            AppUtils.showNoInternetSnack(this@LanguageActivity, binding.parentLay, false)
        }
    }

    override fun onNetworkStateChanged(isConnected: Boolean) {
        AppUtils.showNoInternetSnack(
            this@LanguageActivity,
            binding.parentLay,
            isConnected
        )
    }
}