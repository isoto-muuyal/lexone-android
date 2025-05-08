package com.app.tudoayuda.ui.taskerservices

import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.os.Bundle
import android.view.View
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.app.tudoayuda.R
import com.app.tudoayuda.api.ApiConstants
import com.app.tudoayuda.api.ApiInterface
import com.app.tudoayuda.app.BaseActivity
import com.app.tudoayuda.databinding.ActivityMyCategoryBinding
import com.app.tudoayuda.helper.connectivity.NetworkStatus
import com.app.tudoayuda.helper.LocaleManager
import com.app.tudoayuda.helper.callback.OnItemClicked
import com.app.tudoayuda.livedata.IDemandViewModel
import com.app.tudoayuda.model.CategoryResponse
import com.app.tudoayuda.ui.home.category.SubCategoryActivity
import com.app.tudoayuda.utils.AppUtils
import com.app.tudoayuda.utils.Constants
import com.app.tudoayuda.utils.GetSet

class MyCategoryActivity : BaseActivity(), OnItemClicked {
    companion object {
        val TAG = MyCategoryActivity::class.java.simpleName
    }

    private lateinit var binding: ActivityMyCategoryBinding
    private lateinit var apiInterface: ApiInterface
    private lateinit var mContext: Context
    private var from: String? = null
    private var type: String? = null
    private lateinit var homeViewModel: IDemandViewModel
    private val categoryList: MutableList<CategoryResponse.Category> = ArrayList()
    private var adapter: MyCategoryAdapter? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMyCategoryBinding.inflate(layoutInflater)
        setContentView(binding.root)
        mContext = this
        apiInterface = com.app.tudoayuda.api.ApiClient.createService(ApiInterface::class.java)
        if (intent.hasExtra(Constants.TAG_FROM)) {
            from = intent.getStringExtra(Constants.TAG_FROM)
        }
        if (intent.hasExtra(Constants.TAG_TYPE)) {
            type = intent.getStringExtra(Constants.TAG_TYPE)
        }
        homeViewModel = ViewModelProvider(this).get(IDemandViewModel::class.java)

        initView()
    }

    override fun onNetworkStateChanged(isConnected: Boolean) {
        AppUtils.showNoInternetSnack(this, binding.parentLay, isConnected)
    }

    private fun initView() {
        if (LocaleManager.isRTL()) {
            binding.toolBar.btnBack.rotation = 180f
        } else {
            binding.toolBar.btnBack.rotation = 0f
        }
        if (!from.isNullOrEmpty() && from.equals(Constants.TAG_PROFILE)) {
            binding.toolBar.txtTitle.text = getString(R.string.my_services)
            binding.btnAddService.visibility = View.VISIBLE
        } else {
            binding.toolBar.txtTitle.text = getString(R.string.category)
            binding.btnAddService.visibility = View.GONE
        }
        if (!type.isNullOrEmpty() && type.equals(Constants.TAG_ADD)) {
            binding.searchLay.visibility = View.VISIBLE
        } else {
            binding.searchLay.visibility = View.GONE
        }
        binding.nullLay.txtNull.text = getString(R.string.service_not_found)
        binding.toolBar.btnBack.setOnClickListener(View.OnClickListener {
            onBackPressed()
        })
        binding.swipeRefreshLay.setOnRefreshListener {
            getCategoryItems()
        }

        setAdapter()
        setSwipeRefresh(true)
        getCategoryItems()
    }

    private fun setAdapter() {
        val spacing = resources.getDimension(R.dimen.activity_horizontal_margin).toInt()
        val gridSpacing = resources.getDimension(R.dimen.size_10).toInt()
        binding.rvCategory.addItemDecoration(
            object : RecyclerView.ItemDecoration() {
                override fun getItemOffsets(
                    outRect: Rect,
                    view: View,
                    parent: RecyclerView,
                    state: RecyclerView.State
                ) {
                    val position = parent.getChildViewHolder(view).adapterPosition
                    val itemCount = state.itemCount
                    val layoutManager = parent.layoutManager as GridLayoutManager
                    if (layoutManager != null) {
                        val cols = layoutManager.spanCount
                        val rows = itemCount / cols
                        if (LocaleManager.isRTL()) {
                            outRect.left = if (position % cols == cols - 1) spacing else gridSpacing
                            outRect.right =
                                if (position % cols == cols - 1) gridSpacing else spacing
                            outRect.top = spacing
                            outRect.bottom = if (position / cols == rows - 1) spacing else 0
                        } else {
                            outRect.left = if (position % cols == cols - 1) gridSpacing else spacing
                            outRect.right =
                                if (position % cols == cols - 1) spacing else gridSpacing
                            outRect.top = spacing
                            outRect.bottom = if (position / cols == rows - 1) spacing else 0
                        }
                    }
                }
            }
        )
        if (adapter == null) {
            adapter = MyCategoryAdapter(this, categoryList, this, "")
            binding.rvCategory.adapter = adapter
            adapter?.notifyDataSetChanged()
        } else {
            adapter?.notifyDataSetChanged()
        }
    }

    private fun getCategoryItems() {
        if (NetworkStatus.isConnected) {
            homeViewModel.getMyServiceCategoryRepo()
                .observe(this, { response ->
                    if (response != null) {
                        when (response.statusCode) {
                            ApiConstants.OK -> {
                                //Remove the Loading View
                                if (binding.swipeRefreshLay.isRefreshing) {
                                    categoryList.clear()
                                }
                                categoryList.addAll(response.serviceCategory)
                                adapter?.notifyDataSetChanged()
                            }
                            ApiConstants.UNAUTHORIZED -> {
                                AppUtils.makeToast(response.message.toString())
                                GetSet.logout(this)
                            }
                            ApiConstants.INVALID_REQUEST -> {
                                AppUtils.makeToast(response.message.toString())
                            }
                            else -> {
                                AppUtils.makeToast(getString(R.string.something_went_wrong))
                            }
                        }
                    }
                    setSwipeRefresh(false)
                    setNullLay()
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

    private fun setNullLay() {
        binding.nullLay.parentLay.visibility =
            if (categoryList.isEmpty()) View.VISIBLE else View.GONE
    }

    fun onAddClicked(view: View) {
        val intent = Intent(this, SelectCategoryActivity::class.java)
        intent.putExtra(Constants.TAG_FROM, from)
        intent.putExtra(Constants.TAG_TYPE, Constants.TAG_ADD)
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        startActivity(intent)
    }

    override fun onItemClicked(obj: Any?, itemType: String, position: Int) {
        if (!from.isNullOrEmpty() && (from.equals(Constants.TAG_SIGNUP))) {
            val item: CategoryResponse.Category = obj as CategoryResponse.Category
            val intent: Intent = Intent(this, SubCategoryActivity::class.java)
            intent.putExtra(Constants.TAG_CATEGORY_ID, item.categoryId)
            intent.putExtra(Constants.TAG_CATEGORY_NAME, item.categoryName)
            intent.putExtra(Constants.TAG_CATEGORY_IMAGE, item.categoryImage)
            intent.putExtra(Constants.TAG_CATEGORY_TYPE, item.categoryType)
            intent.putExtra(Constants.TAG_FROM, from)
            intent.putExtra(Constants.TAG_TYPE, Constants.TAG_ADD)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            startActivity(intent)
        } else if (!from.isNullOrEmpty() && (from.equals(Constants.TAG_PROFILE))) {
            val item: CategoryResponse.Category = obj as CategoryResponse.Category
            val intent: Intent = Intent(this, MyServicesActivity::class.java)
            intent.putExtra(Constants.TAG_CATEGORY_ID, item.categoryId)
            intent.putExtra(Constants.TAG_CATEGORY_NAME, item.categoryName)
            intent.putExtra(Constants.TAG_CATEGORY_IMAGE, item.categoryImage)
            intent.putExtra(Constants.TAG_CATEGORY_TYPE, item.categoryType)
            intent.putExtra(Constants.TAG_FROM, from)
            intent.putExtra(Constants.TAG_TYPE, itemType)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            startActivity(intent)
        } else {
            val item: CategoryResponse.Category = obj as CategoryResponse.Category
            val intent: Intent = Intent(this, SubCategoryActivity::class.java)
            intent.putExtra(Constants.TAG_CATEGORY_ID, item.categoryId)
            intent.putExtra(Constants.TAG_CATEGORY_NAME, item.categoryName)
            intent.putExtra(Constants.TAG_CATEGORY_IMAGE, item.categoryImage)
            intent.putExtra(Constants.TAG_FROM, Constants.TAG_CATEGORY)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            startActivity(intent)
        }
    }
}