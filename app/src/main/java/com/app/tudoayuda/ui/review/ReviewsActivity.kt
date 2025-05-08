package com.app.tudoayuda.ui.review

import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.os.Bundle
import android.view.View
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.DividerItemDecoration
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.app.tudoayuda.R
import com.app.tudoayuda.api.ApiConstants
import com.app.tudoayuda.api.ApiInterface
import com.app.tudoayuda.app.BaseActivity
import com.app.tudoayuda.databinding.ActivityReviewsBinding
import com.app.tudoayuda.helper.LocaleManager
import com.app.tudoayuda.helper.RecyclerViewLoadMoreScroll
import com.app.tudoayuda.helper.callback.OnItemClicked
import com.app.tudoayuda.helper.callback.OnLoadMoreListener
import com.app.tudoayuda.helper.connectivity.NetworkStatus
import com.app.tudoayuda.livedata.IDemandViewModel
import com.app.tudoayuda.model.ReviewsResponse
import com.app.tudoayuda.ui.home.HomeActivity
import com.app.tudoayuda.utils.AppUtils
import com.app.tudoayuda.utils.Constants
import com.app.tudoayuda.utils.GetSet
import timber.log.Timber
import java.util.*

class ReviewsActivity : BaseActivity(), OnItemClicked {

    companion object {
        val TAG = ReviewsActivity::class.java.simpleName
    }

    lateinit var binding: ActivityReviewsBinding
    lateinit var viewModel: IDemandViewModel
    lateinit var adapter: ReviewAdapter
    private val reviewsList: MutableList<ReviewsResponse.Reviews?> = ArrayList()
    lateinit var apiInterface: ApiInterface
    private lateinit var mContext: Context
    private var from: String? = null
    lateinit var reviewId: String
    private var limit = 20
    private var offset = 0
    private lateinit var scrollListener: RecyclerViewLoadMoreScroll
    private var isLoadedAllItems: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityReviewsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        initValues()
        initView()
    }

    private fun initValues() {
        mContext = this
        apiInterface = com.app.tudoayuda.api.ApiClient.createService(ApiInterface::class.java)
        viewModel = ViewModelProvider(this).get(IDemandViewModel::class.java)
        from = intent.getStringExtra(Constants.TAG_FROM)
        reviewId = intent.getStringExtra(Constants.TAG_ID)!!
        scrollListener = RecyclerViewLoadMoreScroll(LinearLayoutManager(this))
    }

    private fun initView() {
        if (LocaleManager.isRTL())
            binding.toolBar.btnBack.rotation = 180f
        else
            binding.toolBar.btnBack.rotation = 0f

        binding.toolBar.btnBack.setOnClickListener(View.OnClickListener {
            onBackPressed()
        })
        binding.toolBar.txtTitle.text = getString(R.string.reviews)
        binding.nullLay.txtNull.text = getString(R.string.no_reviews_found)
        setAdapter()
        binding.swipeRefreshLay.setOnRefreshListener {
            offset = 0
            isLoadedAllItems = false
            adapter.removeLoadingView()
            getReviewList()
        }
        scrollListener.setOnLoadMoreListener(object : OnLoadMoreListener {
            override fun onLoadMore() {
                if (!isLoadedAllItems) {
                    offset++
                    getReviewList()
                }
            }
        })
        binding.rvReviews.addOnScrollListener(scrollListener)
        setSwipeRefresh(true)
    }

    private fun setAdapter() {
        val dividerItemDecoration = DividerItemDecoration(
            binding.rvReviews.context,
            RecyclerView.VERTICAL
        )
        val horizontalSpacing = resources.getDimension(R.dimen.activity_horizontal_margin).toInt()
        val verticalSpacing = resources.getDimension(R.dimen.size_14).toInt()
        binding.rvReviews.addItemDecoration(
            object : RecyclerView.ItemDecoration() {
                override fun getItemOffsets(
                    outRect: Rect,
                    view: View,
                    parent: RecyclerView,
                    state: RecyclerView.State
                ) {
                    outRect.left = horizontalSpacing
                    outRect.right = horizontalSpacing
                    outRect.top = verticalSpacing
                    outRect.bottom = verticalSpacing
                }
            }
        )
        binding.rvReviews.addItemDecoration(dividerItemDecoration)
        adapter = ReviewAdapter(this, reviewsList, "", this)
        binding.rvReviews.adapter = adapter
        adapter.notifyDataSetChanged()
    }

    private fun getReviewList() {
        if (NetworkStatus.isConnected) {
            if (offset > 0) adapter.addLoadingView()
            viewModel.getReviews(
                if (from != null && from.equals(Constants.TAG_CATEGORY)) Constants.TAG_CATEGORY else Constants.TAG_TASKER,
                reviewId,
                offset * limit,
                limit
            )
                .observe(this, androidx.lifecycle.Observer { response ->
                    if (offset > 0) adapter.removeLoadingView()
                    if (response != null) {
                        when (response.statusCode) {
                            ApiConstants.OK -> {
                                if (binding.swipeRefreshLay.isRefreshing) {
                                    binding.swipeRefreshLay.isRefreshing = false
                                    reviewsList.clear()
                                    binding.rvReviews.post { adapter.notifyDataSetChanged() }
                                }
                                reviewsList.addAll(response.reviews)
                                scrollListener.setLoaded()
                                binding.rvReviews.post { adapter.notifyDataSetChanged() }
                            }
                            ApiConstants.INVALID_REQUEST -> {
//                                AppUtils.makeToast(response.message)
                                isLoadedAllItems = true
                            }
                            ApiConstants.UNAUTHORIZED -> {
                                AppUtils.makeToast(response.message)
                                GetSet.logout(this)
                                GetSet.logout(this)
                            }
                            else -> {
                                isLoadedAllItems = true
                                AppUtils.makeToast(response.message)
                            }
                        }
                        setSwipeRefresh(false)
                        setNullLay()
                    } else {
                        setSwipeRefresh(false)
                        setNullLay()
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
        if (isRefresh) {
            offset = 0
            getReviewList()
        }
    }

    private fun setNullLay() {
        binding.nullLay.parentLay.visibility =
            if (reviewsList.isEmpty()) View.VISIBLE else View.GONE
    }

    override fun onItemClicked(obj: Any?, itemType: String, position: Int) {

    }

    override fun onNetworkStateChanged(isConnected: Boolean) {
        AppUtils.showNoInternetSnack(this, binding.parentLay, isConnected)
    }

    override fun onBackPressed() {
        Timber.tag(TAG).d("onBackPressed: %b", isTaskRoot)
        if (isTaskRoot) {
            val i = Intent(this, HomeActivity::class.java)
            i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            startActivity(i)
            finish()
        } else super.onBackPressed()
    }
}