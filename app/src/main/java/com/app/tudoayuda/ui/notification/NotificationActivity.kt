package com.app.tudoayuda.ui.notification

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
import com.app.tudoayuda.databinding.ActivityNotificationBinding
import com.app.tudoayuda.helper.connectivity.NetworkStatus
import com.app.tudoayuda.helper.LocaleManager
import com.app.tudoayuda.helper.RecyclerViewLoadMoreScroll
import com.app.tudoayuda.helper.callback.OnItemClicked
import com.app.tudoayuda.helper.callback.OnLoadMoreListener
import com.app.tudoayuda.livedata.IDemandViewModel
import com.app.tudoayuda.model.NotificationResponse
import com.app.tudoayuda.ui.booking.BookingDetailsActivity
import com.app.tudoayuda.ui.booking.TaskerBookingDetailsActivity
import com.app.tudoayuda.utils.AppUtils
import com.app.tudoayuda.utils.Constants
import com.app.tudoayuda.utils.GetSet
import com.app.tudoayuda.utils.PrefUtils
import java.util.*

class NotificationActivity : BaseActivity(), OnItemClicked {
    companion object {
        val TAG = NotificationActivity::class.java.simpleName
    }

    lateinit var binding: ActivityNotificationBinding
    lateinit var viewModel: IDemandViewModel
    lateinit var adapter: NotificationAdapter
    private val notificationList: MutableList<NotificationResponse.Items?> = ArrayList()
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
        binding = ActivityNotificationBinding.inflate(layoutInflater)
        setContentView(binding.root)

        initValues()
        initView()
    }

    private fun initValues() {
        mContext = this
        apiInterface = com.app.tudoayuda.api.ApiClient.createService(ApiInterface::class.java)
        viewModel = ViewModelProvider(this).get(IDemandViewModel::class.java)
        from = intent.getStringExtra(Constants.TAG_FROM)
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
        binding.toolBar.txtTitle.text = getString(R.string.notification)
        binding.nullLay.txtNull.text = getString(R.string.no_notifications_found)
        setAdapter()
        binding.swipeRefreshLay.setOnRefreshListener {
            offset = 0
            isLoadedAllItems = false
            adapter.removeLoadingView()
            getNotificationList()
        }
        scrollListener.setOnLoadMoreListener(object : OnLoadMoreListener {
            override fun onLoadMore() {
                if (!isLoadedAllItems) {
                    offset++
                    getNotificationList()
                }
            }
        })
        binding.rvNotification.addOnScrollListener(scrollListener)
        setSwipeRefresh(true)
    }

    private fun setAdapter() {
        val dividerItemDecoration = DividerItemDecoration(
            binding.rvNotification.context,
            RecyclerView.VERTICAL
        )
        val horizontalSpacing = resources.getDimension(R.dimen.activity_horizontal_margin).toInt()
        val verticalSpacing = resources.getDimension(R.dimen.activity_vertical_margin).toInt()
        binding.rvNotification.addItemDecoration(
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
        binding.rvNotification.addItemDecoration(dividerItemDecoration)
        adapter = NotificationAdapter(this, notificationList, "", this)
        binding.rvNotification.adapter = adapter
        adapter.notifyDataSetChanged()
    }

    private fun getNotificationList() {
        if (NetworkStatus.isConnected) {
            //Add the Loading View
            if (offset > 0) adapter.addLoadingView()
            viewModel.getNotificationsRepo(
                GetSet.getUserId(),
                PrefUtils.getString(Constants.TAG_USER_TYPE, "").toString(),
                offset * limit, limit
            )
                .observe(this, androidx.lifecycle.Observer { response ->
                    if (offset > 0) adapter.removeLoadingView()
                    if (response != null) {
                        when (response.statusCode) {
                            ApiConstants.OK -> {
                                if (binding.swipeRefreshLay.isRefreshing) {
                                    binding.swipeRefreshLay.isRefreshing = false
                                    notificationList.clear()
                                    binding.rvNotification.post { adapter.notifyDataSetChanged() }
                                }
                                notificationList.addAll(response.items)
                                scrollListener.setLoaded()
                                binding.rvNotification.post { adapter.notifyDataSetChanged() }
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
            getNotificationList()
        }
    }

    private fun setNullLay() {
        binding.nullLay.parentLay.visibility =
            if (notificationList.isEmpty()) View.VISIBLE else View.GONE
    }

    override fun onItemClicked(obj: Any?, itemType: String, position: Int) {
        val item = obj as NotificationResponse.Items
        val intent: Intent
        if (PrefUtils.getString(Constants.TAG_USER_TYPE, "") == Constants.TAG_USER) {
            intent = Intent(this, BookingDetailsActivity::class.java)
        } else {
            intent = Intent(this, TaskerBookingDetailsActivity::class.java)
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        intent.putExtra(Constants.TAG_FROM, Constants.TAG_NOTIFICATION)
        intent.putExtra(Constants.TAG_BOOKING_ID, item.itemId)
        startActivity(intent)
    }

    override fun onNetworkStateChanged(isConnected: Boolean) {
        AppUtils.showNoInternetSnack(this, binding.parentLay, isConnected)
    }
}