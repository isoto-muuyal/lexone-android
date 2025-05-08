package com.app.tudoayuda.ui.mybookings

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.app.tudoayuda.R
import com.app.tudoayuda.api.ApiConstants
import com.app.tudoayuda.api.ApiInterface
import com.app.tudoayuda.databinding.FragmentMyBookingsBinding
import com.app.tudoayuda.eventbus.BookingEvent
import com.app.tudoayuda.helper.connectivity.NetworkStatus
import com.app.tudoayuda.helper.EqualSpacingItemDecoration
import com.app.tudoayuda.helper.callback.OnItemClicked
import com.app.tudoayuda.livedata.IDemandViewModel
import com.app.tudoayuda.model.BookingStatus
import com.app.tudoayuda.model.MyBookingsResponse
import com.app.tudoayuda.ui.booking.BookingDetailsActivity
import com.app.tudoayuda.ui.booking.TaskerBookingDetailsActivity
import com.app.tudoayuda.utils.AppUtils
import com.app.tudoayuda.utils.Constants
import com.app.tudoayuda.utils.GetSet
import com.app.tudoayuda.utils.PrefUtils
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import org.greenrobot.eventbus.ThreadMode

class CompletedFragment(val activity: MyBookingsActivity) : Fragment(), OnItemClicked {
    companion object {
        val TAG = CompletedFragment::class.java.simpleName
    }

    private var adapter: MyBookingsAdapter? = null
    val bookingList: MutableList<MyBookingsResponse.BookingList> = ArrayList()
    private var binding: FragmentMyBookingsBinding? = null
    lateinit var apiInterface: ApiInterface
    private lateinit var viewModel: IDemandViewModel
    private val limit = 20
    private var offset = 0
    private var visibleItemCount = 0
    private var totalItemCount: Int = 0
    private var firstVisibleItem: Int = 0
    private var previousTotal: Int = 0
    private var visibleThreshold: Int = limit
    private var isLoading = true

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // Inflate the layout for this fragment
        return inflater.inflate(R.layout.fragment_my_bookings, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding = FragmentMyBookingsBinding.bind(view)
        apiInterface = com.app.tudoayuda.api.ApiClient.createService(ApiInterface::class.java)
        viewModel = ViewModelProvider(this).get(IDemandViewModel::class.java)
        initView()
        setAdapter()
        setSwipeRefresh(true)
    }

    private fun initView() {
        binding?.nullLay?.txtNull?.text = getString(R.string.no_bookings_found)
        binding?.swipeRefreshLay?.setOnRefreshListener {
            adapter?.showLoading(false)
            offset = 0
            getMyBookings()
        }
        binding?.rvBookings?.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                super.onScrollStateChanged(recyclerView, newState)
            }

            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                super.onScrolled(recyclerView, dx, dy)
                try {
                    val layoutManager = binding!!.rvBookings.layoutManager!! as LinearLayoutManager
                    visibleItemCount = recyclerView.childCount;
                    totalItemCount = layoutManager.itemCount;
                    firstVisibleItem = layoutManager.findFirstVisibleItemPosition();
                    if (dy > 0) {//check for scroll down
                        if (isLoading) {
                            if (totalItemCount > previousTotal) {
                                isLoading = false;
                                previousTotal = totalItemCount;
                                offset++;
                            }
                        }

                        if (!isLoading && (totalItemCount - visibleItemCount)
                            <= (firstVisibleItem + visibleThreshold)
                        ) {
                            // End has been reached
                            isLoading = true;
                            getMyBookings();
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        })
    }

    private fun setAdapter() {
        binding?.rvBookings?.addItemDecoration(
            EqualSpacingItemDecoration(
                activity.resources.getDimension(
                    R.dimen.activity_horizontal_margin
                ).toInt(), EqualSpacingItemDecoration.VERTICAL
            )
        )
        adapter = MyBookingsAdapter(activity, bookingList, BookingStatus.TAG_COMPLETED, this)
        binding?.rvBookings?.adapter = adapter
        adapter?.notifyDataSetChanged()
    }

    private fun getMyBookings() {
        if (NetworkStatus.isConnected) {
            try {
                if (!binding?.swipeRefreshLay?.isRefreshing!!) {
                    adapter?.showLoading(true)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
            val requestMap = HashMap<String, String>()
            requestMap[Constants.TAG_USER_ID] = GetSet.getUserId()
            requestMap[Constants.TAG_LIMIT] = limit.toString()
            requestMap[Constants.TAG_OFFSET] = (offset * limit).toString()
            requestMap[Constants.TAG_TYPE] = BookingStatus.TAG_COMPLETED
            viewModel.getMyBookings(
                requestMap,
                PrefUtils.getString(Constants.TAG_USER_TYPE, "").toString()
            )
                .observe(activity, Observer { response ->
                    if (response != null) {
                        when (response.statusCode) {
                            ApiConstants.OK -> {
                                if (offset == 0) {
                                    bookingList.clear()
                                    refreshAdapter()
                                }
                                bookingList.addAll(response.bookingList)
                                refreshAdapter()
                            }
                            ApiConstants.UNAUTHORIZED -> {
                                AppUtils.makeToast(response.message)
                                GetSet.logout(activity)
                            }
                            ApiConstants.INVALID_REQUEST -> {
//                                AppUtils.makeToast(response.message)
                                if (offset == 0) {
                                    bookingList.clear()
                                    refreshAdapter()
                                }
                            }
                            else -> {
                                resetPage()
                                AppUtils.makeToast(getString(R.string.something_went_wrong))
                            }
                        }
                        adapter?.showLoading(false)
                        setNullLay()
                        setSwipeRefresh(false)
                    } else {
                        resetPage()
                        setNullLay()
                        setSwipeRefresh(false)
                        AppUtils.makeToast(getString(R.string.something_went_wrong))
                    }
                })
        } else {
            resetPage()
            activity.onNetworkStateChanged(false)
            setSwipeRefresh(false)
            setNullLay()
        }
    }

    private fun refreshAdapter() {
        binding?.rvBookings?.post(Runnable {
            adapter?.notifyDataSetChanged()
        })
    }

    override fun onDestroyView() {
        // Consider not storing the binding instance in a field
        // if not needed.
        binding = null
        super.onDestroyView()
    }

    override fun onItemClicked(obj: Any?, itemType: String, position: Int) {
        val item = obj as MyBookingsResponse.BookingList
        val intent = Intent(
            activity,
            if (PrefUtils.getString(Constants.TAG_USER_TYPE, "")
                    .equals(Constants.TAG_USER)
            ) BookingDetailsActivity::class.java else TaskerBookingDetailsActivity::class.java
        )
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        intent.putExtra(Constants.TAG_FROM, BookingStatus.TAG_COMPLETED)
        intent.putExtra(Constants.TAG_BOOKING_ID, item.itemId)
        startActivity(intent)
    }

    private fun setSwipeRefresh(isRefresh: Boolean) {
        binding?.swipeRefreshLay?.isRefreshing = isRefresh
        if (isRefresh) {
            previousTotal = 0
            offset = 0
            totalItemCount = 0
            visibleItemCount = 0
            firstVisibleItem = 0
            getMyBookings()
        }
    }

    private fun resetPage() {
        if (offset > 0) {
            offset--
        }
    }

    private fun setNullLay() {
        binding?.nullLay?.parentLay?.visibility =
            if (bookingList.isEmpty()) View.VISIBLE else View.GONE
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onBookingEvent(event: BookingEvent) { /* Do something */
        setSwipeRefresh(true)
    }

    override fun onStart() {
        super.onStart()
        if (!EventBus.getDefault().isRegistered(this))
            EventBus.getDefault().register(this)
    }

    override fun onStop() {
        super.onStop()
    }

    override fun onDestroy() {
        EventBus.getDefault().unregister(this)
        super.onDestroy()
    }
}