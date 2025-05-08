package com.app.tudoayuda.ui.needs

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.app.tudoayuda.R
import com.app.tudoayuda.api.ApiConstants
import com.app.tudoayuda.api.ApiInterface
import com.app.tudoayuda.app.BaseActivity
import com.app.tudoayuda.databinding.ActivityMyNeedsBinding
import com.app.tudoayuda.helper.EqualSpacingItemDecoration
import com.app.tudoayuda.helper.LocaleManager
import com.app.tudoayuda.helper.RecyclerViewLoadMoreScroll
import com.app.tudoayuda.helper.callback.OnItemClicked
import com.app.tudoayuda.helper.callback.OnLoadMoreListener
import com.app.tudoayuda.helper.connectivity.NetworkStatus
import com.app.tudoayuda.livedata.IDemandViewModel
import com.app.tudoayuda.model.MyNeedsResponse
import com.app.tudoayuda.model.PostNeedResponse
import com.app.tudoayuda.ui.booking.TaskerBookingDetailsActivity
import com.app.tudoayuda.utils.AppUtils
import com.app.tudoayuda.utils.Constants
import com.app.tudoayuda.utils.GetSet
import com.app.tudoayuda.utils.PrefUtils
import java.util.*

class MyNeedsActivity : BaseActivity(), OnItemClicked, View.OnClickListener {

    companion object {
        val TAG = MyNeedsActivity::class.java.simpleName
    }

    lateinit var binding: ActivityMyNeedsBinding
    lateinit var adapter: MyNeedsAdapter
    lateinit var apiInterface: ApiInterface
    lateinit var viewModel: IDemandViewModel
    val needsList: MutableList<PostNeedResponse?> = ArrayList()
    private var selectedPosition = -1
    private var limit = 20
    private var offset = 0
    private lateinit var scrollListener: RecyclerViewLoadMoreScroll
    private var isLoadedAllItems: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMyNeedsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        initValues()
        initView()
    }

    private fun initValues() {

        apiInterface = com.app.tudoayuda.api.ApiClient.createService(ApiInterface::class.java)
        viewModel = ViewModelProvider(this).get(IDemandViewModel::class.java)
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
        binding.toolBar.txtTitle.text = getString(R.string.my_needs)
        binding.nullLay.txtNull.text = getString(R.string.no_needs_found)

        setAdapter()
        binding.swipeRefreshLay.setOnRefreshListener {
            offset = 0
            isLoadedAllItems = false
            adapter.removeLoadingView()
            getMyNeeds()
        }
        scrollListener.setOnLoadMoreListener(object : OnLoadMoreListener {
            override fun onLoadMore() {
                if (!isLoadedAllItems) {
                    offset++
                    getMyNeeds()
                }
            }
        })
        binding.rvTasks.addOnScrollListener(scrollListener)
        setSwipeRefresh(true)

        binding.btnAdd.setOnClickListener(this)
    }

    private fun setAdapter() {
        binding.rvTasks.addItemDecoration(
            EqualSpacingItemDecoration(
                resources.getDimension(R.dimen.activity_horizontal_margin).toInt(),
                EqualSpacingItemDecoration.VERTICAL
            )
        )
        adapter = MyNeedsAdapter(this, needsList, "", this)
        binding.rvTasks.adapter = adapter
        adapter.notifyDataSetChanged()
    }

    private fun getMyNeeds() {
        if (NetworkStatus.isConnected) {
            //Add the Loading View
            if (offset > 0) adapter.addLoadingView()
            viewModel.getMyNeedsRepo(
                GetSet.getUserId(),
                PrefUtils.getString(Constants.TAG_USER_TYPE, "").toString(), offset * limit,
                limit
            )
                .observe(this, androidx.lifecycle.Observer { response ->
                    if (offset > 0) adapter.removeLoadingView()
                    if (response != null) {
                        when (response.statusCode) {
                            ApiConstants.OK -> {
                                if (binding.swipeRefreshLay.isRefreshing) {
                                    binding.swipeRefreshLay.isRefreshing = false
                                    needsList.clear()
                                    binding.rvTasks.post { adapter.notifyDataSetChanged() }
                                }
                                needsList.addAll(response.needsList)
                                scrollListener.setLoaded()
                                binding.rvTasks.post { adapter.notifyDataSetChanged() }
                            }
                            ApiConstants.INVALID_REQUEST -> {
//                                AppUtils.makeToast(response.message)
                                isLoadedAllItems = true
                            }
                            ApiConstants.UNAUTHORIZED -> {
                                AppUtils.makeToast(response.message)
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
//                        isLoadedAllItems = true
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
            getMyNeeds()
        }
    }

    private fun setNullLay() {
        binding.nullLay.parentLay.visibility =
            if (needsList.isEmpty()) View.VISIBLE else View.GONE
    }

    override fun onClick(v: View?) {
        if (v?.id == R.id.btnAdd) {
            val intent: Intent = Intent(this, PostNeedActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            startActivity(intent)
        }
    }

    override fun onItemClicked(obj: Any?, itemType: String, position: Int) {
        if (PrefUtils.getString(Constants.TAG_USER_TYPE, "") == Constants.TAG_TASKER) {
            val item = obj as MyNeedsResponse.Needs
            val intent = Intent(this, TaskerBookingDetailsActivity::class.java)
            intent.putExtra(Constants.TAG_FROM, Constants.TAG_NEED)
            intent.putExtra(Constants.TAG_BOOKING_ID, item.itemId)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            startActivityForResult(intent, Constants.POST_NEED_REQ_CODE)
        } else {
            if (itemType == Constants.TAG_EDIT) {
                selectedPosition = position
                val item = obj as PostNeedResponse
                val intent = Intent(this, PostNeedActivity::class.java)
                intent.putExtra(Constants.TAG_FROM, Constants.TAG_EDIT)
                intent.putExtra(Constants.TAG_DATA, item)
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                startActivityForResult(intent, Constants.POST_NEED_REQ_CODE)
            }
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == Constants.POST_NEED_REQ_CODE && resultCode == RESULT_OK) {
            if (selectedPosition != -1 && data != null) {
                if (data.getStringExtra(Constants.TAG_TYPE) == Constants.TAG_EDIT) {
                    val needsResponse =
                        data.getSerializableExtra(Constants.TAG_DATA) as PostNeedResponse
                    needsList[selectedPosition] = needsResponse
                    adapter.notifyItemChanged(selectedPosition)
                    selectedPosition = -1
                } else if (data.getStringExtra(Constants.TAG_TYPE) == Constants.TAG_DELETE) {
                    needsList.removeAt(selectedPosition)
                    adapter.notifyItemRemoved(selectedPosition)
                    adapter.notifyItemRangeChanged(selectedPosition, needsList.size)
                    selectedPosition = -1
                    setNullLay()
                }
            }

        }
    }

    override fun onNetworkStateChanged(isConnected: Boolean) {
        AppUtils.showNoInternetSnack(this, binding.parentLay, isConnected)
    }
}