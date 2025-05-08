package com.app.tudoayuda.ui.home.category

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import com.app.tudoayuda.R
import com.app.tudoayuda.api.ApiConstants
import com.app.tudoayuda.api.ApiInterface
import com.app.tudoayuda.app.BaseActivity
import com.app.tudoayuda.databinding.ActivitySubCategoryBinding
import com.app.tudoayuda.helper.EqualSpacingItemDecoration
import com.app.tudoayuda.helper.LocaleManager
import com.app.tudoayuda.helper.callback.OnItemClicked
import com.app.tudoayuda.helper.connectivity.NetworkStatus
import com.app.tudoayuda.livedata.IDemandViewModel
import com.app.tudoayuda.model.SubCategoryResponse
import com.app.tudoayuda.ui.review.ReviewsActivity
import com.app.tudoayuda.ui.taskerservices.TaskerServicesActivity
import com.app.tudoayuda.ui.webview.WebViewActivity
import com.app.tudoayuda.utils.AppUtils
import com.app.tudoayuda.utils.Constants
import com.app.tudoayuda.utils.GetSet
import com.app.tudoayuda.utils.PrefUtils


class SubCategoryActivity : BaseActivity(), OnItemClicked {
    companion object {
        private val TAG = SubCategoryActivity::class.java.simpleName
    }

    private lateinit var apiInterface: ApiInterface
    private lateinit var binding: ActivitySubCategoryBinding
    private lateinit var homeViewModel: IDemandViewModel
    private var categoryResponse: SubCategoryResponse? = null
    private val categoryList: MutableList<SubCategoryResponse.SubCategory> = ArrayList()
    private var adapter: SubCategoryAdapter? = null
    private var from: String? = null
    private var type: String? = null
    private var categoryId: String? = null
    private var categoryName: String? = null
    private var categoryImage: String? = null
    private var categoryType: String? = null
    private var locationType: String? = null
    private lateinit var mContext: Context

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySubCategoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        initValues()
        initView()
        getSubCategoryItems()
    }

    private fun initValues() {
        mContext = this
        homeViewModel = ViewModelProvider(this).get(IDemandViewModel::class.java)
        apiInterface = com.app.tudoayuda.api.ApiClient.createService(ApiInterface::class.java)
        if (intent.hasExtra(Constants.TAG_FROM))
            from = intent.getStringExtra(Constants.TAG_FROM)
        if (intent.hasExtra(Constants.TAG_TYPE))
            type = intent.getStringExtra(Constants.TAG_TYPE)
        if (intent.hasExtra(Constants.TAG_CATEGORY_ID)) {
            categoryId = intent.getStringExtra(Constants.TAG_CATEGORY_ID)
            categoryName = intent.getStringExtra(Constants.TAG_CATEGORY_NAME)
            categoryImage = intent.getStringExtra(Constants.TAG_CATEGORY_IMAGE)
            categoryType = intent.getStringExtra(Constants.TAG_CATEGORY_TYPE)
            locationType = intent.getStringExtra(Constants.TAG_LOCATION_TYPE)
        }
    }

    private fun initView() {
        if (LocaleManager.isRTL()) {
            binding.toolBar.btnBack.rotation = 180f
            binding.btnHowItWorks.rotation = 180f
            binding.btnAbout.rotation = 180f
            binding.btnReview.rotation = 180f
            binding.btnFaq.rotation = 180f
//            binding.btnHowItWorks.scaleType = ImageView.ScaleType.FIT_START
//            binding.btnAbout.scaleType = ImageView.ScaleType.FIT_START
//            binding.btnReview.scaleType = ImageView.ScaleType.FIT_START
//            binding.btnFaq.scaleType = ImageView.ScaleType.FIT_START
        } else {
            binding.toolBar.btnBack.rotation = 0f
            binding.btnHowItWorks.rotation = 0f
            binding.btnAbout.rotation = 0f
            binding.btnReview.rotation = 0f
            binding.btnFaq.rotation = 0f
//            binding.btnHowItWorks.scaleType = ImageView.ScaleType.FIT_END
//            binding.btnAbout.scaleType = ImageView.ScaleType.FIT_END
//            binding.btnReview.scaleType = ImageView.ScaleType.FIT_END
//            binding.btnFaq.scaleType = ImageView.ScaleType.FIT_END
        }

        binding.toolBar.btnBack.setOnClickListener(
            View.OnClickListener {
                onBackPressed()
            }
        )

        if (categoryType.toString().equals(Constants.TAG_PROFESSIONAL)) {
            binding.reviewLay.visibility = View.VISIBLE
        } else {
            binding.reviewLay.visibility = View.GONE
        }
        binding.toolBar.txtTitle.text = if (categoryName != null)
            categoryName else ""
        binding.swipeRefreshLay.setOnRefreshListener {
            getSubCategoryItems()
        }
        setAdapter()
        setSwipeRefresh(true)
    }

    private fun setAdapter() {
        binding.rvSubCategory.addItemDecoration(
            EqualSpacingItemDecoration(
                resources.getDimension(R.dimen.activity_vertical_margin).toInt(),
                EqualSpacingItemDecoration.VERTICAL
            )
        )
        if (adapter == null) {
            adapter = SubCategoryAdapter(this, categoryList, this)
            binding.rvSubCategory.adapter = adapter
            adapter?.notifyDataSetChanged()
        } else {
            adapter?.notifyDataSetChanged()
        }
    }

    private fun getSubCategoryItems() {
        if (NetworkStatus.isConnected) {
            homeViewModel.getSubCategoryRepo(
                if (categoryId != null) categoryId.toString() else "",
                this
            )
                .observe(this, Observer { response ->
                    if (response != null) {
                        when (response.statusCode) {
                            ApiConstants.OK -> {
                                if (binding.swipeRefreshLay.isRefreshing) {
                                    categoryList.clear()
                                }
                                categoryResponse = response
                                categoryList.addAll(response.subCategoryList)
                                adapter?.notifyDataSetChanged()
                            }
                            ApiConstants.UNAUTHORIZED -> {
                                AppUtils.makeToast(response.message)
                                GetSet.logout(this)
                            }
                            ApiConstants.INVALID_REQUEST -> {
                                AppUtils.makeToast(response.message)
                            }
                            else -> {
                                AppUtils.makeToast(getString(R.string.something_went_wrong))
                            }
                        }
                        setNullLay()
                        setSwipeRefresh(false)
                    } else {
                        setNullLay()
                        setSwipeRefresh(false)
                        AppUtils.makeToast(getString(R.string.something_went_wrong))
                    }
                })
        } else {
            onNetworkStateChanged(false)
            setSwipeRefresh(false)
            setNullLay()
        }
    }

    private fun setSwipeRefresh(isRefresh: Boolean) {
        binding.swipeRefreshLay.isRefreshing = isRefresh
    }

    override fun onItemClicked(obj: Any?, itemType: String, position: Int) {
        if (PrefUtils.getString(Constants.TAG_USER_TYPE, "")
                .equals(Constants.TAG_USER)
        ) {
            val item: SubCategoryResponse.SubCategory = obj as SubCategoryResponse.SubCategory
            val intent: Intent = Intent(mContext, UserServicesActivity::class.java)
            intent.putExtra(Constants.TAG_CATEGORY_ID, categoryId)
            intent.putExtra(Constants.TAG_CATEGORY_NAME, categoryName)
            intent.putExtra(Constants.TAG_CATEGORY_IMAGE, categoryImage)
            intent.putExtra(Constants.TAG_CATEGORY_TYPE, categoryType)
            intent.putExtra(Constants.TAG_LOCATION_TYPE, locationType)
            intent.putExtra(Constants.TAG_SUBCATEGORY_ID, item.subCategoryId)
            intent.putExtra(Constants.TAG_SUBCATEGORY_NAME, item.subCategoryName)
            intent.putExtra(Constants.TAG_SUBCATEGORY_IMAGE, item.subCategoryImage)
            intent.putExtra(
                Constants.TAG_FROM, if (!from.isNullOrEmpty()) from else Constants.TAG_SUBCATEGORY
            )
            intent.putExtra(Constants.TAG_TYPE, type)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            if (!from.isNullOrEmpty() && from.equals(Constants.TAG_NEED)) {
                startActivityForResult(intent, Constants.POST_NEED_REQ_CODE)
            } else {
                startActivity(intent)
            }
        } else {
            var intent: Intent
            val item: SubCategoryResponse.SubCategory = obj as SubCategoryResponse.SubCategory
            if (!from.isNullOrEmpty() && from.equals(Constants.TAG_SIGNUP)) {
                intent = Intent(mContext, TaskerServicesActivity::class.java)
            } else {
                intent = Intent(mContext, TaskerServicesActivity::class.java)
            }
            intent.putExtra(Constants.TAG_FROM, from)
            intent.putExtra(Constants.TAG_CATEGORY_ID, categoryId)
            intent.putExtra(Constants.TAG_CATEGORY_NAME, categoryName)
            intent.putExtra(Constants.TAG_CATEGORY_IMAGE, categoryImage)
            intent.putExtra(Constants.TAG_CATEGORY_TYPE, categoryType)
            intent.putExtra(Constants.TAG_SUBCATEGORY_ID, item.subCategoryId)
            intent.putExtra(Constants.TAG_SUBCATEGORY_NAME, item.subCategoryName)
            intent.putExtra(Constants.TAG_SUBCATEGORY_IMAGE, item.subCategoryImage)
            intent.putExtra(Constants.TAG_FROM, if (!from.isNullOrEmpty()) from else "")
            intent.putExtra(Constants.TAG_TYPE, type)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            startActivity(intent)
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == Constants.POST_NEED_REQ_CODE && resultCode == RESULT_OK) {
            if (data != null) {
                val bundle = data.extras
                val intent = Intent()
                if (bundle != null) {
                    intent.putExtras(bundle)
                }
                setResult(RESULT_OK, intent)
                finish()
            }
        }
    }

    override fun onNetworkStateChanged(isConnected: Boolean) {
        AppUtils.showNoInternetSnack(this, binding.parentLay, isConnected)
    }

    fun onHowItClicked(view: View) {
        if (categoryResponse != null) {
            val intent = Intent(this, WebViewActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            intent.putExtra(Constants.TAG_FROM, Constants.TAG_SUBCATEGORY)
            intent.putExtra(Constants.TAG_TITLE, getString(R.string.how_it_works))
            intent.putExtra(Constants.TAG_DESCRIPTION, categoryResponse?.howItWorks)
            startActivity(intent)
        }
    }

    fun onAboutClicked(view: View) {
        if (categoryResponse != null) {
            val intent = Intent(this, WebViewActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            intent.putExtra(Constants.TAG_FROM, Constants.TAG_SUBCATEGORY)
            intent.putExtra(Constants.TAG_TITLE, getString(R.string.about))
            intent.putExtra(Constants.TAG_DESCRIPTION, categoryResponse?.about)
            startActivity(intent)
        }
    }

    fun onReviewClicked(view: View) {
        val intent = Intent(this, ReviewsActivity::class.java)
        intent.putExtra(Constants.TAG_FROM, Constants.TAG_CATEGORY)
        intent.putExtra(Constants.TAG_ID, categoryId)
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        startActivity(intent)
    }

    fun onFAQClicked(view: View) {
        if (categoryResponse != null) {
            val intent = Intent(this, WebViewActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            intent.putExtra(Constants.TAG_FROM, Constants.TAG_SUBCATEGORY)
            intent.putExtra(Constants.TAG_TITLE, getString(R.string.faq))
            intent.putExtra(Constants.TAG_DESCRIPTION, categoryResponse?.faq)
            startActivity(intent)
        }
    }

    private fun setNullLay() {
        if (categoryList.isNullOrEmpty()) {
            binding.nullLay.parentLay.visibility = View.VISIBLE
        } else {
            binding.nullLay.parentLay.visibility = View.GONE
        }
    }
}