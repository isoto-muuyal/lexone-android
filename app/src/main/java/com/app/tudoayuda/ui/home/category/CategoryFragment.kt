package com.app.tudoayuda.ui.home.category

import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.app.tudoayuda.R
import com.app.tudoayuda.api.ApiConstants
import com.app.tudoayuda.api.ApiInterface
import com.app.tudoayuda.databinding.FragmentCategoryBinding
import com.app.tudoayuda.helper.connectivity.NetworkStatus
import com.app.tudoayuda.helper.LocaleManager
import com.app.tudoayuda.helper.callback.OnClicked
import com.app.tudoayuda.livedata.IDemandViewModel
import com.app.tudoayuda.model.CategoryResponse
import com.app.tudoayuda.ui.home.HomeActivity
import com.app.tudoayuda.ui.search.SearchActivity
import com.app.tudoayuda.utils.AppUtils
import com.app.tudoayuda.utils.Constants
import com.app.tudoayuda.utils.GetSet

class CategoryFragment : Fragment(), OnClicked {

    companion object {
        val TAG = CategoryFragment::class.java.simpleName
    }

    private lateinit var activity: HomeActivity
    private lateinit var binding: FragmentCategoryBinding
    lateinit var apiInterface: ApiInterface
    private lateinit var homeViewModel: IDemandViewModel
    private val categoryList: MutableList<CategoryResponse.Category> = ArrayList()
    private var adapter: CategoryAdapter? = null

    override fun onAttach(context: Context) {
        super.onAttach(context)
        if (context is HomeActivity) {
            activity = context
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // Inflate the layout for this fragment
        return inflater.inflate(R.layout.fragment_category, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding = FragmentCategoryBinding.bind(view)
        apiInterface = com.app.tudoayuda.api.ApiClient.createService(ApiInterface::class.java)
        homeViewModel = ViewModelProvider(this).get(IDemandViewModel::class.java)
        activity = requireActivity() as HomeActivity
        initView()
        AppUtils.initAd(binding.adLay.adView)
        getCategoryItems()
    }

    private fun initView() {
        binding.toolBar.txtTitle.text = getString(R.string.categories)
        binding.toolBar.btnBack.visibility = View.INVISIBLE
        setAdapter()
        binding.swipeRefreshLay.setOnRefreshListener {
            getCategoryItems()
        }
        binding.edtSearch.setOnClickListener(View.OnClickListener {
            val intent: Intent = Intent(activity, SearchActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            intent.putExtra(Constants.TAG_FROM, Constants.TAG_CATEGORY)
            intent.putExtra(Constants.TAG_TYPE, Constants.TAG_VIEW)
            startActivity(intent)
        })
        setSwipeRefresh(true)
    }

    private fun setAdapter() {
        val spacing = activity.resources.getDimension(R.dimen.activity_horizontal_margin).toInt()
        val gridSpacing = activity.resources.getDimension(R.dimen.size_10).toInt()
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
            adapter = CategoryAdapter(activity, categoryList, this, "")
            binding.rvCategory.adapter = adapter
            adapter?.notifyDataSetChanged()
        } else {
            adapter?.notifyDataSetChanged()
        }
    }

    private fun getCategoryItems() {
        if (NetworkStatus.isConnected) {
            homeViewModel.getCategoryRepo()
                .observe(viewLifecycleOwner, { response ->
                    if (response != null) {
                        when (response.statusCode) {
                            ApiConstants.OK -> {
                                //Remove the Loading View
                                if (binding.swipeRefreshLay.isRefreshing) {
                                    categoryList.clear()
                                }
                                categoryList.addAll(response.categoryList)
                                adapter?.notifyDataSetChanged()
                                setNullLay()
                            }
                            ApiConstants.UNAUTHORIZED -> {
                                AppUtils.makeToast(response.message)
                                GetSet.logout(activity)
                            }
                            ApiConstants.INVALID_REQUEST -> {
                                setNullLay()
                                AppUtils.makeToast(response.message)
                            }
                            else -> {
                                AppUtils.makeToast(activity.getString(R.string.something_went_wrong))
                            }
                        }
                    } else {
                        setNullLay()
                    }
                    setSwipeRefresh(false)
                })
        } else {
            activity.onNetworkStateChanged(false)
            setSwipeRefresh(false)
        }
    }

    private fun setNullLay() {
        if (categoryList.isNullOrEmpty()) {
            binding.nullLay.parentLay.visibility = View.VISIBLE
        } else {
            binding.nullLay.parentLay.visibility = View.GONE
        }
    }

    private fun setSwipeRefresh(isRefresh: Boolean) {
        binding.swipeRefreshLay.isRefreshing = isRefresh
    }

    override fun onItemClicked(obj: Any?) {
        val item: CategoryResponse.Category = obj as CategoryResponse.Category
        val intent: Intent = Intent(activity, SubCategoryActivity::class.java)
        intent.putExtra(Constants.TAG_CATEGORY_ID, item.categoryId)
        intent.putExtra(Constants.TAG_CATEGORY_NAME, item.categoryName)
        intent.putExtra(Constants.TAG_CATEGORY_IMAGE, item.categoryImage)
        intent.putExtra(Constants.TAG_CATEGORY_TYPE, item.categoryType)
        intent.putExtra(Constants.TAG_LOCATION_TYPE, item.locationType)
        intent.putExtra(Constants.TAG_FROM, Constants.TAG_CATEGORY)
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        startActivity(intent)
    }

}