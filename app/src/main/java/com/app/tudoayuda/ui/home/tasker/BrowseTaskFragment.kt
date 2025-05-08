package com.app.tudoayuda.ui.home.tasker

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.gson.Gson
import com.app.tudoayuda.R
import com.app.tudoayuda.api.ApiConstants
import com.app.tudoayuda.api.ApiInterface
import com.app.tudoayuda.databinding.FragmentBrowseTaskBinding
import com.app.tudoayuda.eventbus.ProfileVerifiedEvent
import com.app.tudoayuda.helper.EqualSpacingItemDecoration
import com.app.tudoayuda.helper.RecyclerViewLoadMoreScroll
import com.app.tudoayuda.helper.callback.OnItemClicked
import com.app.tudoayuda.helper.callback.OnLoadMoreListener
import com.app.tudoayuda.helper.connectivity.NetworkStatus
import com.app.tudoayuda.livedata.IDemandViewModel
import com.app.tudoayuda.model.BrowseNeedsResponse
import com.app.tudoayuda.ui.booking.TaskerBookingDetailsActivity
import com.app.tudoayuda.ui.home.HomeActivity
import com.app.tudoayuda.ui.home.profile.SettingsActivity
import com.app.tudoayuda.utils.AppUtils
import com.app.tudoayuda.utils.Constants
import com.app.tudoayuda.utils.GetSet
import com.app.tudoayuda.utils.PrefUtils
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import org.greenrobot.eventbus.ThreadMode
import timber.log.Timber

class BrowseTaskFragment : Fragment(),
    OnItemClicked {

    companion object {
        val TAG = BrowseTaskFragment::class.java.simpleName
    }

    private lateinit var activity: HomeActivity
    private lateinit var apiInterface: ApiInterface
    lateinit var viewModel: IDemandViewModel
    private var binding: FragmentBrowseTaskBinding? = null
    private var adapter: BrowseTasksAdapter? = null
    private val needsList: MutableList<BrowseNeedsResponse.Needs?> = ArrayList()
    private var limit = 20
    private var offset = 0
    private lateinit var scrollListener: RecyclerViewLoadMoreScroll
    private var isLoadedAllItems: Boolean = false
    var lastEdited: Long = 0
    var handler: Handler = Handler()
    private val inputFinishChecker = Runnable {
        if (System.currentTimeMillis() > lastEdited + Constants.TYPING_DELAY - 500) {
            binding?.swipeRefreshLay?.isRefreshing = true
            getMyNeeds()
        }
    }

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
        return inflater.inflate(R.layout.fragment_browse_task, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding = FragmentBrowseTaskBinding.bind(view)
        initValues()
        initView()
        AppUtils.initAd(binding?.adLay?.adView)
    }

    private fun initValues() {
        apiInterface = com.app.tudoayuda.api.ApiClient.createService(ApiInterface::class.java)
        viewModel = ViewModelProvider(this).get(IDemandViewModel::class.java)
        if (requireActivity() is HomeActivity) {
            activity = requireActivity() as HomeActivity
        }
        scrollListener = RecyclerViewLoadMoreScroll(LinearLayoutManager(activity))
    }

    private fun initView() {
        binding?.toolBar?.btnBack?.visibility = View.INVISIBLE
        binding?.toolBar?.txtTitle?.text = getString(R.string.user_needs)
        binding?.nullLay?.txtNull?.text = getString(R.string.no_needs_found)
        setApproveLay()
        setAdapter()
        binding?.swipeRefreshLay?.setOnRefreshListener {
            offset = 0
            isLoadedAllItems = false
            adapter?.removeLoadingView()
            getMyNeeds()
        }
        binding?.edtSearch?.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(p0: CharSequence, p1: Int, p2: Int, p3: Int) {

            }

            override fun onTextChanged(char: CharSequence, p1: Int, p2: Int, p3: Int) {
                handler.removeCallbacks(inputFinishChecker)
            }

            override fun afterTextChanged(editable: Editable) {
                if (editable.isEmpty()) {
                    binding?.nullLay?.parentLay?.visibility = View.GONE
                }
                offset = 0
                lastEdited = System.currentTimeMillis()
                handler.postDelayed(inputFinishChecker, Constants.TYPING_DELAY)
                binding?.btnClear?.visibility =
                    if (editable.isNotEmpty()) View.VISIBLE else View.GONE
            }
        })

        binding?.btnClear?.setOnClickListener(View.OnClickListener {
            binding?.edtSearch?.text = Editable.Factory.getInstance().newEditable("")
        })
        scrollListener.setOnLoadMoreListener(object : OnLoadMoreListener {
            override fun onLoadMore() {
                if (!isLoadedAllItems) {
                    offset++
                    getMyNeeds()
                }
            }
        })
        binding?.rvNeeds?.addOnScrollListener(scrollListener)
        setSwipeRefresh(true)
    }

    private fun setAdapter() {
        binding?.rvNeeds?.addItemDecoration(
            EqualSpacingItemDecoration(
                resources.getDimension(R.dimen.activity_horizontal_margin).toInt(),
                RecyclerView.VERTICAL
            )
        )
        adapter = BrowseTasksAdapter(activity, needsList, "", this)
        binding?.rvNeeds?.adapter = adapter
        adapter?.notifyDataSetChanged()
    }

    private fun setApproveLay() {
        if (GetSet.getPaymentVerified()) {
            binding?.approveLay?.paymentLay?.visibility = View.GONE
            if (GetSet.getProfileVerified()) {
                binding?.swipeRefreshLay?.isEnabled = true
                binding?.scrollView?.visibility = View.VISIBLE
                binding?.approveLay?.parentLay?.visibility = View.GONE
                binding?.approveLay?.profileVerifyLay?.visibility = View.GONE
                setNullLay()
            } else {
                binding?.swipeRefreshLay?.isEnabled = false
                binding?.scrollView?.visibility = View.GONE
                binding?.approveLay?.parentLay?.visibility = View.VISIBLE
                binding?.approveLay?.profileVerifyLay?.visibility = View.VISIBLE
                binding?.nullLay?.parentLay?.visibility = View.GONE
            }
        } else {
            binding?.approveLay?.parentLay?.visibility = View.VISIBLE
            binding?.approveLay?.paymentLay?.visibility = View.VISIBLE
            binding?.approveLay?.profileVerifyLay?.visibility = View.GONE
            setNullLay()
        }

        if(!GetSet.getPaymentVerified() || !GetSet.getProfileVerified()){
            binding?.scrollView?.visibility = View.GONE
        }else binding?.scrollView?.visibility = View.VISIBLE

        binding?.approveLay?.txtPaymentPending?.setOnClickListener(View.OnClickListener {
            val intent = Intent(activity, SettingsActivity::class.java)
            intent.putExtra(Constants.TAG_FROM, Constants.TAG_HOME)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            startActivity(intent)
        })
    }

    private fun getMyNeeds() {
        if (NetworkStatus.isConnected) {
            //Add the Loading View
            if (offset > 0) adapter?.addLoadingView()
            val requestMap = HashMap<String, String>()
            requestMap[Constants.TAG_USER_ID] = GetSet.getUserId()
            requestMap[Constants.TAG_SEARCH_KEY] = binding?.edtSearch?.text.toString()
            requestMap[Constants.TAG_OFFSET] = (offset * limit).toString()
            requestMap[Constants.TAG_LIMIT] = limit.toString()
            if (com.app.tudoayuda.api.AdminData.LIVE_TRACKING) {
                requestMap[Constants.TAG_SOURCE_LAT] = GetSet.getLat().toString()
                requestMap[Constants.TAG_SOURCE_LON] = GetSet.getLng().toString()
            }
            requestMap[Constants.TAG_SOURCE_LOCATION] = GetSet.getLocation()
            Timber.tag(TAG).d("getMyNeeds: %s", Gson().toJson(requestMap))
            Log.e("authorizationkey", PrefUtils.getString(ApiConstants.TAG_AUTHORIZATION, "").toString())
            viewModel.browseNeedsRepo(requestMap)
                .observe(activity, { response ->
                    if (offset > 0) adapter?.removeLoadingView()
                    try {
                        if (binding!!.swipeRefreshLay.isRefreshing) {
                            binding?.swipeRefreshLay?.isRefreshing = false
                            needsList.clear()
                            binding?.rvNeeds?.post { adapter?.notifyDataSetChanged() }
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                    if (response != null) {
                        when (response.statusCode) {
                            ApiConstants.OK -> {
                                needsList.addAll(response.needsList)
                                scrollListener.setLoaded()
                                binding?.rvNeeds?.post { adapter?.notifyDataSetChanged() }
                            }
                            ApiConstants.INVALID_REQUEST -> {
//                                AppUtils.makeToast(response.message)
                                isLoadedAllItems = true
                            }
                            ApiConstants.UNAUTHORIZED -> {
                                AppUtils.makeToast(response.message)
                                GetSet.logout(activity)
                            }
                            else -> {
                                isLoadedAllItems = true
                                AppUtils.makeToast(response.message)
                            }
                        }
                        setSwipeRefresh(false)
                        setNullLay()
                        setApproveLay()
                    } else {
                        setSwipeRefresh(false)
                        setNullLay()
                        AppUtils.makeToast(getString(R.string.something_went_wrong))
                    }
                })
        } else {
            activity.onNetworkStateChanged(false)
            setSwipeRefresh(false)
            setNullLay()
        }
    }

    private fun setSwipeRefresh(isRefresh: Boolean) {
        binding?.swipeRefreshLay?.isRefreshing = isRefresh
        if (isRefresh) {
            offset = 0
            getMyNeeds()
        }
    }

    private fun setNullLay() {
        if (GetSet.getProfileVerified()) {
            binding?.nullLay?.parentLay?.visibility =
                if (needsList.isEmpty()) View.VISIBLE else View.GONE
        } else {
            binding?.nullLay?.parentLay?.visibility = View.GONE
        }
    }

    override fun onItemClicked(obj: Any?, itemType: String, position: Int) {
        val item = obj as BrowseNeedsResponse.Needs
        val intent = Intent(activity, TaskerBookingDetailsActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        intent.putExtra(Constants.TAG_FROM, Constants.TAG_NEED)
        intent.putExtra(Constants.TAG_NAME, item.name)
        intent.putExtra(Constants.TAG_BOOKING_ID, item.itemId)
        startActivity(intent)
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onProfileVerifiedEvent(event: ProfileVerifiedEvent) {
        setApproveLay()
    }

    override fun onStart() {
        super.onStart()
        EventBus.getDefault().register(this)
    }

    override fun onStop() {
        super.onStop()
        EventBus.getDefault().unregister(this)
    }

    override fun onDestroyView() {
        // Consider not storing the binding instance in a field
        // if not needed.
        binding = null
        super.onDestroyView()
    }
}