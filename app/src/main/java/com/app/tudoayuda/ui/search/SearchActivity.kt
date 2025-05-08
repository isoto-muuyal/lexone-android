package com.app.tudoayuda.ui.search

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.inputmethod.InputMethodManager
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.app.tudoayuda.R
import com.app.tudoayuda.api.ApiConstants
import com.app.tudoayuda.api.ApiInterface
import com.app.tudoayuda.app.BaseActivity
import com.app.tudoayuda.databinding.ActivitySearchBinding
import com.app.tudoayuda.helper.LocaleManager
import com.app.tudoayuda.helper.RecyclerViewLoadMoreScroll
import com.app.tudoayuda.helper.callback.OnItemClicked
import com.app.tudoayuda.helper.callback.OnLoadMoreListener
import com.app.tudoayuda.helper.connectivity.NetworkStatus
import com.app.tudoayuda.livedata.IDemandViewModel
import com.app.tudoayuda.model.SearchResponse
import com.app.tudoayuda.ui.home.category.SubCategoryActivity
import com.app.tudoayuda.ui.home.category.UserServicesActivity
import com.app.tudoayuda.ui.taskerservices.TaskerServicesActivity
import com.app.tudoayuda.utils.AppUtils
import com.app.tudoayuda.utils.Constants
import com.app.tudoayuda.utils.GetSet
import com.app.tudoayuda.utils.PrefUtils
import timber.log.Timber


class SearchActivity : BaseActivity(), OnItemClicked {

    companion object {
        val TAG = SearchActivity::class.java.simpleName
    }

    private lateinit var binding: ActivitySearchBinding
    private lateinit var apiInterface: ApiInterface
    private lateinit var mContext: Context
    private var from: String? = null
    private var type: String? = null
    private lateinit var homeViewModel: IDemandViewModel
    private val searchList: MutableList<SearchResponse.Category?> = ArrayList()
    private var adapter: SearchAdapter? = null
    private var limit = 20
    private var offset = 1
    private lateinit var scrollListener: RecyclerViewLoadMoreScroll
    private var isLoadedAllItems: Boolean = false
    var lastEdited: Long = 0
    var handler: Handler = Handler()
    private val inputFinishChecker = Runnable {
        if (System.currentTimeMillis() > lastEdited + Constants.TYPING_DELAY - 500) {
            getSearchItems()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySearchBinding.inflate(layoutInflater)
        setContentView(binding.root)
        initValues()
        initView()
    }

    private fun initValues() {
        apiInterface = com.app.tudoayuda.api.ApiClient.createService(ApiInterface::class.java)
        mContext = this
        if (intent.hasExtra(Constants.TAG_FROM)) {
            from = intent.getStringExtra(Constants.TAG_FROM)
        }
        if (intent.hasExtra(Constants.TAG_TYPE)) {
            type = intent.getStringExtra(Constants.TAG_TYPE)
        }
        homeViewModel = ViewModelProvider(this).get(IDemandViewModel::class.java)
    }

    private fun initView() {
        binding.searchLay.edtSearch.hint =
            Editable.Factory.getInstance().newEditable(getString(R.string.search_for_services));
        Handler().post(
            Runnable {
                val inputMethodManager: InputMethodManager =
                    getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
                inputMethodManager.toggleSoftInputFromWindow(
                    binding.searchLay.edtSearch.applicationWindowToken,
                    InputMethodManager.SHOW_FORCED,
                    0
                )
                binding.searchLay.edtSearch.requestFocus()
            })
        binding.toolBar.btnBack.rotation = if (LocaleManager.isRTL()) 180F else 0F
        binding.toolBar.txtTitle.text = getString(R.string.search)
        binding.toolBar.btnBack.setOnClickListener(View.OnClickListener {
            finish()
        })
        setAdapter()

        binding.searchLay.edtSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(p0: CharSequence, p1: Int, p2: Int, p3: Int) {

            }

            override fun onTextChanged(char: CharSequence, p1: Int, p2: Int, p3: Int) {
                handler.removeCallbacks(inputFinishChecker)
            }

            override fun afterTextChanged(editable: Editable) {
                if (editable.isEmpty()) {
                    binding.nullLay.parentLay.visibility = View.GONE
                }
                offset = 1
                lastEdited = System.currentTimeMillis()
                handler.postDelayed(inputFinishChecker, Constants.TYPING_DELAY)
                binding.searchLay.btnClear.visibility =
                    if (editable.isNotEmpty()) View.VISIBLE else View.GONE
            }
        })

        binding.searchLay.btnClear.setOnClickListener(View.OnClickListener {
            binding.searchLay.edtSearch.text = Editable.Factory.getInstance().newEditable("")
        })

        binding.swipeRefreshLay.setOnRefreshListener {
            offset = 1
            isLoadedAllItems = false
            adapter?.removeLoadingView()
            getSearchItems()
        }
        scrollListener = RecyclerViewLoadMoreScroll(LinearLayoutManager(this))
        scrollListener.setOnLoadMoreListener(object : OnLoadMoreListener {
            override fun onLoadMore() {
                if (!isLoadedAllItems) {
                    offset++
                    getSearchItems()
                }
            }
        })
        binding.rvCategory.addOnScrollListener(scrollListener)
        setSwipeRefresh(true)
    }

    private fun setAdapter() {
        if (adapter == null) {
            adapter = SearchAdapter(
                this,
                searchList,
                this,
                if (from != null) from.toString() else "",
                ""
            )
            binding.rvCategory.adapter = adapter
            adapter?.notifyDataSetChanged()
        } else {
            adapter?.notifyDataSetChanged()
        }
    }

    private fun getSearchItems() {
        if (NetworkStatus.isConnected) {
            if (!binding.searchLay.edtSearch.text.isNullOrEmpty() && binding.searchLay.edtSearch.text.toString().length > 2) {
                Timber.tag(TAG).d("getSearchItems: %s", binding.searchLay.edtSearch.text)
                //Add the Loading View
                if (offset > 1) adapter?.addLoadingView()
                homeViewModel.getSearchRepo(
                    binding.searchLay.edtSearch.text.toString(),
                    offset
                )
                    .observe(this, { response ->
                        if (offset > 1) adapter?.removeLoadingView()
                        if (response != null) {
                            when (response.statusCode) {
                                ApiConstants.OK -> {
                                    if (binding.swipeRefreshLay.isRefreshing || offset == 1) {
                                        binding.swipeRefreshLay.isRefreshing = false
                                        searchList.clear()
                                        binding.rvCategory.post { adapter?.notifyDataSetChanged() }
                                    }
                                    if (response.category.isEmpty()) {
                                        isLoadedAllItems = true
                                    }
                                    searchList.addAll(response.category)
                                    scrollListener.setLoaded()
                                    binding.rvCategory.post { adapter?.notifyDataSetChanged() }
                                }
                                ApiConstants.UNAUTHORIZED -> {
                                    AppUtils.makeToast(response.message)
                                    GetSet.logout(this)
                                }
                                ApiConstants.INVALID_REQUEST -> {
                                    isLoadedAllItems = true
                                    AppUtils.makeToast(response.message)
                                }
                                else -> {
                                    isLoadedAllItems = true
                                    AppUtils.makeToast(getString(R.string.something_went_wrong))
                                }
                            }
                            setSwipeRefresh(false)
                            setNullLay()
                        } else {
                            setSwipeRefresh(false)
                            setNullLay()
                        }
                    })
            } else {
                setSwipeRefresh(false)
                setNullLay()
            }
        } else {
            onNetworkStateChanged(false)
            setSwipeRefresh(false)
            setNullLay()
        }
    }

    override fun onItemClicked(obj: Any?, itemType: String, position: Int) {
        if (!from.isNullOrEmpty()) {
            val item = obj as SearchResponse.Category
            when (item.type) {
                Constants.TAG_CATEGORY -> {
                    val intent: Intent = if (PrefUtils.getString(Constants.TAG_USER_TYPE, "")
                            .equals(Constants.TAG_USER)
                    ) {
                        Intent(this, SubCategoryActivity::class.java)
                    } else {
                        Intent(this, SubCategoryActivity::class.java)
                    }
                    intent.putExtra(Constants.TAG_CATEGORY_ID, item.categoryId)
                    intent.putExtra(Constants.TAG_CATEGORY_NAME, item.categoryName)
                    intent.putExtra(Constants.TAG_CATEGORY_IMAGE, item.categoryImage)
                    intent.putExtra(Constants.TAG_CATEGORY_TYPE, item.categoryType)
                    intent.putExtra(Constants.TAG_LOCATION_TYPE, item.locationType)
                    intent.putExtra(Constants.TAG_FROM, from)
                    intent.putExtra(Constants.TAG_TYPE, type)
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                    if (!from.isNullOrEmpty() && from.equals(Constants.TAG_NEED)) {
                        startActivityForResult(intent, Constants.POST_NEED_REQ_CODE)
                    } else {
                        startActivity(intent)
                    }
                }
                Constants.TAG_SUBCATEGORY -> {
                    val intent: Intent = if (PrefUtils.getString(Constants.TAG_USER_TYPE, "")
                            .equals(Constants.TAG_USER)
                    ) {
                        Intent(this, UserServicesActivity::class.java)
                    } else {
                        Intent(this, TaskerServicesActivity::class.java)
                    }
                    intent.putExtra(Constants.TAG_CATEGORY_ID, item.categoryId)
                    intent.putExtra(Constants.TAG_CATEGORY_NAME, item.categoryName)
                    intent.putExtra(Constants.TAG_CATEGORY_IMAGE, item.categoryImage)
                    intent.putExtra(Constants.TAG_CATEGORY_TYPE, item.categoryType)
                    intent.putExtra(Constants.TAG_LOCATION_TYPE, item.locationType)
                    intent.putExtra(Constants.TAG_SUBCATEGORY_ID, item.subCategoryId)
                    intent.putExtra(Constants.TAG_SUBCATEGORY_NAME, item.subCategoryName)
                    intent.putExtra(Constants.TAG_SUBCATEGORY_IMAGE, item.subCategoryImage)
                    intent.putExtra(Constants.TAG_FROM, from)
                    intent.putExtra(Constants.TAG_TYPE, type)
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                    if (!from.isNullOrEmpty() && from.equals(Constants.TAG_NEED)) {
                        startActivityForResult(intent, Constants.POST_NEED_REQ_CODE)
                    } else {
                        startActivity(intent)
                    }
                }
                Constants.TAG_SERVICE -> {
                    if (!from.isNullOrEmpty() && from.equals(Constants.TAG_NEED)) {
                        val intent = Intent()
                        val bundle = Bundle()
                        bundle.putString(Constants.TAG_CATEGORY_ID, item.categoryId)
                        bundle.putString(Constants.TAG_CATEGORY_NAME, item.categoryName)
                        bundle.putString(Constants.TAG_CATEGORY_IMAGE, item.categoryImage)
                        bundle.putString(Constants.TAG_CATEGORY_TYPE, item.categoryType)
                        intent.putExtra(Constants.TAG_LOCATION_TYPE, item.locationType)
                        bundle.putString(Constants.TAG_SUBCATEGORY_ID, item.subCategoryId)
                        bundle.putString(Constants.TAG_SUBCATEGORY_NAME, item.subCategoryName)
                        bundle.putString(Constants.TAG_SUBCATEGORY_IMAGE, item.subCategoryImage)
                        bundle.putString(Constants.TAG_SERVICE_ID, item.serviceId)
                        bundle.putString(Constants.TAG_SERVICE_NAME, item.serviceName)
                        bundle.putString(Constants.TAG_SERVICE_IMAGE, item.serviceImage)
                        intent.putExtras(bundle)
                        setResult(RESULT_OK, intent)
                        finish()
                    } else {
                        val intent: Intent = if (PrefUtils.getString(Constants.TAG_USER_TYPE, "")
                                .equals(Constants.TAG_USER)
                        ) {
                            Intent(this, UserServicesActivity::class.java)
                        } else {
                            Intent(this, TaskerServicesActivity::class.java)
                        }
                        intent.putExtra(Constants.TAG_CATEGORY_ID, item.categoryId)
                        intent.putExtra(Constants.TAG_CATEGORY_NAME, item.categoryName)
                        intent.putExtra(Constants.TAG_CATEGORY_IMAGE, item.categoryImage)
                        intent.putExtra(Constants.TAG_CATEGORY_TYPE, item.categoryType)
                        intent.putExtra(Constants.TAG_LOCATION_TYPE, item.locationType)
                        intent.putExtra(Constants.TAG_SUBCATEGORY_ID, item.subCategoryId)
                        intent.putExtra(Constants.TAG_SUBCATEGORY_NAME, item.subCategoryName)
                        intent.putExtra(Constants.TAG_SUBCATEGORY_IMAGE, item.subCategoryImage)
                        intent.putExtra(Constants.TAG_SERVICE_ID, item.serviceId)
                        intent.putExtra(Constants.TAG_SERVICE_NAME, item.serviceName)
                        intent.putExtra(Constants.TAG_SERVICE_IMAGE, item.serviceImage)
                        intent.putExtra(Constants.TAG_FROM, from)
                        intent.putExtra(Constants.TAG_TYPE, type)
                        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                        startActivity(intent)
                    }
                }
            }
        }
    }

    private fun setSwipeRefresh(isRefresh: Boolean) {
        binding.swipeRefreshLay.isRefreshing = isRefresh
        if (isRefresh) {
            offset = 1
            getSearchItems()
        }
    }

    private fun setNullLay() {
        if (binding.searchLay.edtSearch.text.isNullOrEmpty()) {
            binding.nullLay.parentLay.visibility = View.GONE
        } else {
            binding.nullLay.parentLay.visibility =
                if (searchList.isEmpty()) View.VISIBLE else View.GONE
        }
    }

    override fun onNetworkStateChanged(isConnected: Boolean) {
        AppUtils.showNoInternetSnack(this, binding.parentLay, isConnected)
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
}

