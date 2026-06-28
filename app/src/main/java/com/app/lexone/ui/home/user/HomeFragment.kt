package com.app.lexone.ui.home.user

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Rect
import android.net.Uri
import android.os.Bundle
import android.util.DisplayMetrics
import android.util.Patterns
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.core.widget.NestedScrollView
import androidx.fragment.app.Fragment
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.RecyclerView
import com.app.lexone.R
import com.app.lexone.api.ApiConstants
import com.app.lexone.api.ApiInterface
import com.app.lexone.databinding.FragmentHomeBinding
import com.app.lexone.external.loopingviewpager.AutoScrollViewPager
import com.app.lexone.helper.RecyclerViewLoadMoreScroll
import com.app.lexone.helper.callback.OnHomeItemClicked
import com.app.lexone.helper.connectivity.NetworkStatus
import com.app.lexone.livedata.IDemandViewModel
import com.app.lexone.model.HomeItemResponse
import com.app.lexone.ui.booking.BookingDetailsActivity
import com.app.lexone.ui.home.HomeActivity
import com.app.lexone.ui.home.category.SubCategoryActivity
import com.app.lexone.ui.mybookings.MyBookingsActivity
import com.app.lexone.ui.needs.PostNeedActivity
import com.app.lexone.ui.notification.NotificationActivity
import com.app.lexone.ui.search.SearchActivity
import com.app.lexone.utils.AppUtils
import com.app.lexone.utils.Constants
import com.app.lexone.utils.GetSet
import com.app.lexone.utils.MetricsUtils
import com.app.lexone.utils.PermissionUtils

class HomeFragment : Fragment(),
    OnHomeItemClicked {
    companion object {
        val TAG = HomeFragment::class.java.simpleName
    }

    private lateinit var activity: HomeActivity
    private lateinit var binding: FragmentHomeBinding
    lateinit var apiInterface: ApiInterface
    private lateinit var scrollListener: RecyclerViewLoadMoreScroll
    lateinit var viewModel: IDemandViewModel
    var limit = 20
    var offset = 0
    var displayWidth = 0
    var displayHeight = 0
    var hasData: Boolean = false

    override fun onAttach(context: Context) {
        super.onAttach(context)
        if (context is HomeActivity) {
            activity = context
        }
    }
    private val requestNotificationPermission = registerForActivityResult<String, Boolean>(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            // Permission is granted, perform your action here
//            showLocaleNotification("Dummy Notification")
        } else {
            Toast.makeText(getActivity(), "Permission denied", Toast.LENGTH_SHORT).show()
        }
    }
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // Inflate the layout for this fragment
        return inflater.inflate(R.layout.fragment_home, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding = FragmentHomeBinding.bind(view)
        initValues()
        initView()
        AppUtils.initAd(binding.adLay.adView)
        getHomeItems()
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            var permission= PermissionUtils.NOTIFICATION
            if (ActivityCompat.checkSelfPermission(activity, permission) == PackageManager.PERMISSION_GRANTED){

            } else if (shouldShowRequestPermissionRationale(permission)) {

            } else {
                requestNotificationPermission.launch(permission);
            }
        } else {// handle below android 13 , just call showNotification()
        }
    }

    private fun initValues() {
        apiInterface = com.app.lexone.api.ApiClient.createService(ApiInterface::class.java)
        val displayMetrics = DisplayMetrics()
        if (requireActivity() is HomeActivity) {
            activity = requireActivity() as HomeActivity
            activity.windowManager.defaultDisplay.getMetrics(displayMetrics)
        }
        displayWidth = displayMetrics.widthPixels
        displayHeight = displayMetrics.heightPixels
        viewModel = ViewModelProvider(this).get(IDemandViewModel::class.java)
    }

    private fun initView() {
        binding.scrollView.visibility = View.GONE
        binding.scrollView.setOnScrollChangeListener(NestedScrollView.OnScrollChangeListener { v, scrollX, scrollY, oldScrollX, oldScrollY ->
            if (scrollY > oldScrollY && binding.btnAdd.isShown)
                binding.btnAdd.hide()
            else binding.btnAdd.show()
        }
        )
        binding.nullLay.txtNull.text = getString(R.string.no_data_found)
        binding.appBar.btnSearch.setOnClickListener(View.OnClickListener {
            val intent: Intent = Intent(activity, SearchActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            intent.putExtra(Constants.TAG_FROM, Constants.TAG_CATEGORY)
            intent.putExtra(Constants.TAG_TYPE, Constants.TAG_VIEW)
            startActivity(intent)
        })

        binding.appBar.btnNotification.setOnClickListener(View.OnClickListener {
            val intent = Intent(activity, NotificationActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            intent.putExtra(Constants.TAG_FROM, Constants.TAG_VIEW)
            startActivity(intent)
        })

        binding.btnAdd.setOnClickListener(View.OnClickListener {
            val intent: Intent = Intent(activity, PostNeedActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            startActivity(intent)
        })
        binding.txtViewAll.setOnClickListener(View.OnClickListener {
            activity.goToCategory()
        })
        binding.findLawyersLay.setOnClickListener {
            activity.setFindLawyerFragment()
        }
        binding.swipeRefreshLay.setOnRefreshListener {
            offset = 0
            getHomeItems()
        }
        /*scrollListener = RecyclerViewLoadMoreScroll(LinearLayoutManager(activity))
        scrollListener.setOnLoadMoreListener(object : OnLoadMoreListener {
            override fun onLoadMore() {
                offset++
                getHomeItems()
            }
        })
        binding.rvHome.addOnScrollListener(scrollListener)*/
        binding.swipeRefreshLay.isRefreshing = true
        setMargins()
    }

    private fun setMargins() {
        val horizontalSpacing =
            resources.getDimension(R.dimen.activity_horizontal_margin).toInt()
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
                    outRect.left = horizontalSpacing
                    if (position == itemCount - 1) {
                        outRect.right = horizontalSpacing
                    } else {
                        outRect.right = 0
                    }
                }
            }
        )

        val verticalSpacing = resources.getDimension(R.dimen.activity_vertical_margin).toInt()
        binding.rvRecentTasks.addItemDecoration(
            object : RecyclerView.ItemDecoration() {
                override fun getItemOffsets(
                    outRect: Rect,
                    view: View,
                    parent: RecyclerView,
                    state: RecyclerView.State
                ) {
                    val position = parent.getChildViewHolder(view).adapterPosition
                    val itemCount = state.itemCount
                    outRect.left = horizontalSpacing
                    if (position == itemCount - 1) {
                        outRect.right = horizontalSpacing
                    } else {
                        outRect.right = 0
                    }
                    outRect.top = verticalSpacing
                    outRect.bottom = verticalSpacing
                }
            }
        )
    }

    override fun onHomeItemClicked(obj: Any?, type: String) {
        if (type == Constants.TAG_BANNER) {
            val item = obj as HomeItemResponse.BannerItems
            if (Patterns.WEB_URL.matcher(item.itemLink).matches()) {
                try {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(item.itemLink))
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                    startActivity(intent)
                } catch (e: ActivityNotFoundException) {
                    AppUtils.makeToast(getString(R.string.something_went_wrong))
                    e.printStackTrace()
                }
            } else {
                AppUtils.makeToast(getString(R.string.invalid_url))
            }
        } else if (type == Constants.TAG_CATEGORY) {
            val item: HomeItemResponse.CategoryItems = obj as HomeItemResponse.CategoryItems
            val intent: Intent = Intent(activity, SubCategoryActivity::class.java)
            intent.putExtra(Constants.TAG_CATEGORY_ID, item.itemId)
            intent.putExtra(Constants.TAG_CATEGORY_NAME, item.itemName)
            intent.putExtra(Constants.TAG_CATEGORY_IMAGE, item.itemImage)
            intent.putExtra(Constants.TAG_CATEGORY_TYPE, item.itemType)
            intent.putExtra(Constants.TAG_LOCATION_TYPE, item.locationType)
            intent.putExtra(Constants.TAG_FROM, Constants.TAG_CATEGORY)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            startActivity(intent)
        } else if (type == Constants.TAG_RECENT_TASK) {
            val item = obj as HomeItemResponse.RecentTasks
            val intent = Intent(activity, BookingDetailsActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            intent.putExtra(Constants.TAG_FROM, Constants.TAG_HOME)
            intent.putExtra(Constants.TAG_BOOKING_ID, item.itemId)
            startActivity(intent)
        }
    }

    private fun getHomeItems() {
        if (NetworkStatus.isConnected) {
            viewModel.getHomeRepository()
                ?.observe(viewLifecycleOwner, Observer { response ->
                    if (binding.swipeRefreshLay.isRefreshing) {
                        binding.swipeRefreshLay.isRefreshing = false
                    }
                    if (response != null) {
                        when (response.statusCode) {
                            ApiConstants.OK -> {
                                if (response.bannerItems.isNotEmpty() || response.categoryItems.isNotEmpty() ||
                                    response.recentTasks.isNotEmpty() || response.featureItems.isNotEmpty()
                                ) {
                                    hasData = true
                                    binding.nullLay.parentLay.visibility = View.GONE
                                    setBannerItems(response.bannerItems)
                                    setCategoryItems(response.categoryItems)
                                    setRecentTasks(response.recentTasks)
                                    setFeatureCategoryItems(response.featureItems)
                                    binding.scrollView.visibility = View.VISIBLE
                                } else {
                                    binding.bannerLay.visibility = View.GONE
                                    binding.categoryLay.visibility = View.GONE
                                    binding.recentLay.visibility = View.GONE
                                    binding.rvFeatureCategory.visibility = View.GONE
                                    binding.nullLay.parentLay.visibility = View.VISIBLE
                                }
                            }
                            ApiConstants.UNAUTHORIZED -> {
                                AppUtils.makeToast(response.message.toString())
                                GetSet.logout(activity)
                            }
                            ApiConstants.INVALID_REQUEST -> {
                                setNullLay()
                                AppUtils.makeToast(response.message.toString())
                            }
                            else -> {
                                AppUtils.makeToast(getString(R.string.something_went_wrong))
                                setNullLay()
                            }
                        }
                    } else {
                        setNullLay()
                    }
                })
        } else {
            binding.swipeRefreshLay.isRefreshing = false
            activity.onNetworkStateChanged(false)
        }
    }

    private fun setBannerItems(bannerItems: List<HomeItemResponse.BannerItems>) {
//        var bannerHeight = (displayWidth * 0.45).roundToInt()
        if (bannerItems.isNotEmpty()) {
            binding.bannerLay.visibility = View.VISIBLE
            binding.viewPager.layoutParams.height = MetricsUtils.dpToPx(activity, 180F).toInt()
            val adapter: BannerPagerAdapter =
                BannerPagerAdapter(activity, bannerItems, this)

            binding.viewPager.adapter = adapter
            binding.viewPager.setInterval(5000)
            binding.viewPager.setDirection(AutoScrollViewPager.Direction.RIGHT)
            binding.viewPager.setCycle(true)
            binding.viewPager.setBorderAnimation(false)
            binding.viewPager.setStopScrollWhenTouch(true)
            binding.viewPager.startAutoScroll()
            binding.indicator.setViewPager(binding.viewPager)
            adapter.notifyDataSetChanged()
        } else {
            binding.bannerLay.visibility = View.GONE
        }
    }

    private fun setCategoryItems(categoryItems: List<HomeItemResponse.CategoryItems>) {
        if (categoryItems.isNullOrEmpty()) {
            binding.categoryLay.visibility = View.GONE
        } else {
            binding.categoryLay.visibility = View.VISIBLE
            val adapter: HomeCategoryAdapter =
                HomeCategoryAdapter(
                    activity,
                    categoryItems,
                    this
                )
            binding.rvCategory.adapter = adapter
            adapter.notifyDataSetChanged()
        }
    }

    private fun setRecentTasks(recentTasks: List<HomeItemResponse.RecentTasks>) {
        if (recentTasks.isNotEmpty()) {
            binding.recentLay.visibility = View.VISIBLE
            val adapter: HomeRecentTaskAdapter =
                HomeRecentTaskAdapter(activity, recentTasks, this)
            binding.rvRecentTasks.adapter = adapter
            adapter.notifyDataSetChanged()
            if (recentTasks.size > 1) {
                binding.txtRecentViewAll.visibility = View.VISIBLE
                binding.txtRecentViewAll.setOnClickListener(View.OnClickListener {
                    val intent = Intent(activity, MyBookingsActivity::class.java)
                    intent.putExtra(Constants.TAG_FROM, Constants.TAG_HOME)
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                    startActivity(intent)
                })
            } else {
                binding.txtRecentViewAll.visibility = View.GONE
            }
        } else {
            binding.recentLay.visibility = View.GONE
        }
    }

    private fun setFeatureCategoryItems(categoryItems: List<HomeItemResponse.FeatureCategory>) {
        if (categoryItems.isNotEmpty()) {
            val tempList: MutableList<HomeItemResponse.FeatureCategory> = ArrayList()
            for (categoryItem in categoryItems) {
                if (categoryItem.featureItems.isNotEmpty())
                    tempList.add(categoryItem)
            }
            binding.rvFeatureCategory.visibility = View.VISIBLE
            val adapter =
                HomeFeatureCategoryAdapter(activity, tempList)
            binding.rvFeatureCategory.adapter = adapter
            adapter.notifyDataSetChanged()
        } else {
            binding.rvFeatureCategory.visibility = View.GONE
        }
    }

    private fun setNullLay() {
        if (hasData) {
            binding.nullLay.parentLay.visibility = View.GONE
        } else {
            binding.nullLay.parentLay.visibility = View.VISIBLE
        }
    }

    override fun onDestroyView() {
        // Consider not storing the binding instance in a field
        // if not needed.
        super.onDestroyView()
    }
}