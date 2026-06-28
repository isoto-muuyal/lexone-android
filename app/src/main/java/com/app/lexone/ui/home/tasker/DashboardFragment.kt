package com.app.lexone.ui.home.tasker

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import android.util.DisplayMetrics
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.PopupWindow
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.github.mikephil.charting.components.Legend
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.components.YAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.github.mikephil.charting.formatter.ValueFormatter
import com.app.lexone.R
import com.app.lexone.api.ApiConstants
import com.app.lexone.api.ApiInterface
import com.app.lexone.databinding.FragmentDashboardBinding
import com.app.lexone.databinding.PopUpListBinding
import com.app.lexone.eventbus.ProfileVerifiedEvent
import com.app.lexone.helper.EqualSpacingItemDecoration
import com.app.lexone.helper.ThemeHelper
import com.app.lexone.helper.callback.OnClicked
import com.app.lexone.helper.callback.OnItemClicked
import com.app.lexone.helper.connectivity.NetworkStatus
import com.app.lexone.livedata.IDemandViewModel
import com.app.lexone.model.DashboardResponse
import com.app.lexone.ui.booking.TaskerBookingDetailsActivity
import com.app.lexone.ui.home.HomeActivity
import com.app.lexone.ui.home.profile.SettingsActivity
import com.app.lexone.ui.home.tasker.CalendarActivity
import com.app.lexone.ui.home.tasker.CasesActivity
import com.app.lexone.ui.home.tasker.ClientsActivity
import com.app.lexone.ui.menu.PopupMenuAdapter
import com.app.lexone.ui.mybookings.MyBookingsActivity
import com.app.lexone.ui.notification.NotificationActivity
import com.app.lexone.utils.*
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import org.greenrobot.eventbus.ThreadMode
import kotlin.math.roundToInt


class DashboardFragment : Fragment(),
    OnItemClicked {

    companion object {
        val TAG = DashboardFragment::class.java.simpleName
    }

    private lateinit var activity: HomeActivity
    private lateinit var binding: FragmentDashboardBinding
    lateinit var apiInterface: ApiInterface
    private lateinit var earn: DashboardResponse.Earn
    private var weekEarningList: MutableList<DashboardResponse.Count> = ArrayList()
    private var monthEarningList: MutableList<DashboardResponse.Count> = ArrayList()
    private var yearEarningList: MutableList<DashboardResponse.Count> = ArrayList()
    private var upcomingList: MutableList<DashboardResponse.UpcomingTask?> = ArrayList()
    lateinit var homeViewModel: IDemandViewModel
    private var upcomingAdapter: UpcomingAdapter? = null
    private var sortType: String = Constants.TAG_WEEK
    private var dashboardResponse: DashboardResponse? = null
    private val lineData = LineData()
    private var popUpWindow: PopupWindow? = null
    var dashboardList: MutableList<HashMap<String, String>> = ArrayList()
    lateinit var dashboardAdapter: DashboardAdapter
    private lateinit var themePref: SharedPreferences
    private lateinit var theme: String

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
        return inflater.inflate(R.layout.fragment_dashboard, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding = FragmentDashboardBinding.bind(view)
        activity = requireActivity() as HomeActivity
        initValues()
        initView()
        getDashboardData()
    }

    private fun initValues() {
        apiInterface = com.app.lexone.api.ApiClient.createService(ApiInterface::class.java)
        homeViewModel = ViewModelProvider(this).get(IDemandViewModel::class.java)
        themePref = AppUtils.getThemePref(activity)
        theme = themePref.getString(AppPref.TAG_THEME_PREF, ThemeHelper.DEFAULT_MODE).toString()
    }

    private fun initView() {
        binding.swipeRefreshLay.setOnRefreshListener(SwipeRefreshLayout.OnRefreshListener {
            getDashboardData()
        })
        initGraph()
        setAdapter()
        setRefresh(true)

        binding.btnSort.setOnClickListener(View.OnClickListener {
            openMenu(it)
        })
        binding.sortLay.setOnClickListener(View.OnClickListener {
            openMenu(it)
        })

        binding.btnNotification.setOnClickListener(View.OnClickListener {
            val intent = Intent(activity, NotificationActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            intent.putExtra(Constants.TAG_FROM, Constants.TAG_VIEW)
            startActivity(intent)
        })

        binding.btnCalendar.setOnClickListener {
            val intent = Intent(activity, CalendarActivity::class.java)
            startActivity(intent)
        }

        binding.txtViewAll.setOnClickListener(View.OnClickListener {
            val intent = Intent(activity, CasesActivity::class.java)
            startActivity(intent)
        })

        binding.txtClientsViewAll.setOnClickListener {
            val intent = Intent(activity, ClientsActivity::class.java)
            startActivity(intent)
        }

        binding.nullLay.txtNull.text = getString(R.string.no_statistics_found)
        initStatistics()
    }

    private fun initStatistics() {
        dashboardList = ArrayList()
        var hashMap = HashMap<String, String>()
        hashMap[Constants.TAG_ITEM_NAME] = activity.getString(R.string.total_task)
        hashMap[Constants.TAG_DATA] = 0.toString()
        dashboardList.add(hashMap)
        hashMap = HashMap<String, String>()
        hashMap[Constants.TAG_ITEM_NAME] = activity.getString(R.string.accepted_task)
        hashMap[Constants.TAG_DATA] = 0.toString()
        dashboardList.add(hashMap)
        hashMap = HashMap<String, String>()
        hashMap[Constants.TAG_ITEM_NAME] = activity.getString(R.string.total_earnings)
        hashMap[Constants.TAG_DATA] =
            com.app.lexone.api.AdminData.currencySymbol + 0.toString()
        dashboardList.add(hashMap)
        hashMap = HashMap<String, String>()
        hashMap[Constants.TAG_ITEM_NAME] = activity.getString(R.string.completed_task)
        hashMap[Constants.TAG_DATA] = 0.toString()
        dashboardList.add(hashMap)
        hashMap = HashMap<String, String>()
        hashMap[Constants.TAG_ITEM_NAME] = activity.getString(R.string.total_pending)
        hashMap[Constants.TAG_DATA] =
            com.app.lexone.api.AdminData.currencySymbol + 0.toString()
        dashboardList.add(hashMap)
        dashboardAdapter = DashboardAdapter(activity, dashboardList)
        binding.rvDashboard.addItemDecoration(
            EqualSpacingItemDecoration(
                activity.resources.getDimension(
                    R.dimen.activity_horizontal_margin
                ).toInt(), EqualSpacingItemDecoration.HORIZONTAL
            )
        )
        binding.rvDashboard.adapter = dashboardAdapter
        dashboardAdapter.notifyDataSetChanged()
    }

    private fun initGraph() {
        binding.mpChart.axisRight.isEnabled = false
        binding.mpChart.description.isEnabled = false
        binding.mpChart.setNoDataText("")
        binding.mpChart.setScaleEnabled(false)
        val legend: Legend = binding.mpChart.legend
        legend.isEnabled = false
        /*legend.setTextColor(ContextCompat.getColor(this, R.color.white));
        legend.setVerticalAlignment(Legend.LegendVerticalAlignment.BOTTOM);
        legend.setHorizontalAlignment(Legend.LegendHorizontalAlignment.CENTER);
        legend.setForm(Legend.LegendForm.CIRCLE); legend.setWordWrapEnabled(true);
        legend.setDrawInside(false); legend.getCalculatedLineSizes();*/
        binding.mpChart.invalidate()
    }

    private fun setAdapter() {
        binding.rvUpcomingTask.addItemDecoration(
            EqualSpacingItemDecoration(
                resources.getDimension(R.dimen.activity_horizontal_margin).toInt(),
                EqualSpacingItemDecoration.HORIZONTAL
            )
        )
        if (upcomingAdapter == null) {
            upcomingAdapter = UpcomingAdapter(activity, upcomingList, this)
            binding.rvUpcomingTask.adapter = upcomingAdapter
            upcomingAdapter?.notifyDataSetChanged()
        } else {
            upcomingAdapter?.notifyDataSetChanged()
        }
    }

    private fun getDashboardData() {
        Log.e("checkhed","-"+ PrefUtils.getString(ApiConstants.TAG_AUTHORIZATION, ""))
        if (NetworkStatus.isConnected) {
            homeViewModel.getDashboardRepository()
                ?.observe(activity, Observer { response ->
                    if (response != null) {
                        when (response.statusCode) {
                            ApiConstants.OK -> {
                                dashboardResponse = response
                                setDashboardData()
                            }
                            ApiConstants.UNAUTHORIZED -> {
                                AppUtils.makeToast(response.message)
                                GetSet.logout(activity)
                            }
                            ApiConstants.INVALID_REQUEST -> {
                                AppUtils.makeToast(response.message+" dashborad400")
                            }
                            ApiConstants.SERVER_ERROR -> {
                                AppUtils.makeToast(activity.getString(R.string.something_went_wrong)+" Dashborad servererro")
                            }
                            else -> {
                                AppUtils.makeToast(activity.getString(R.string.something_went_wrong)+" Dashborad else error")
                            }
                        }
                    }
                    setRefresh(false)
                })
        } else {
            setRefresh(false)
            activity.onNetworkStateChanged(false)
        }
    }

    private fun setRefresh(isRefresh: Boolean) {
        binding.swipeRefreshLay.isRefreshing = isRefresh
    }

    private fun setApproveLay() {
        if (GetSet.getPaymentVerified()) {
            binding.approveLay.paymentLay.visibility = View.GONE
            if (GetSet.getProfileVerified()) {
                binding.approveLay.parentLay.visibility = View.GONE
                binding.approveLay.profileVerifyLay.visibility = View.GONE
                binding.contentLay.visibility = View.VISIBLE
                binding.swipeRefreshLay.isEnabled = true
                binding.graphLay.visibility = View.VISIBLE
                setUpcomingLay()
                binding.scrollView.setScrollingEnabled(true)
                try {
                    if (dashboardResponse?.completedTasks!! <= 0) {
                        binding.nullLay.parentLay.visibility = View.VISIBLE
                        binding.mpChart.visibility = View.GONE
                        binding.graphHeader.visibility = View.GONE
                    } else {
                        binding.mpChart.visibility = View.VISIBLE
                        binding.graphHeader.visibility = View.VISIBLE
                        binding.nullLay.parentLay.visibility = View.GONE
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            } else {
                binding.approveLay.parentLay.visibility = View.VISIBLE
                binding.approveLay.profileVerifyLay.visibility = View.VISIBLE
                binding.contentLay.visibility = View.GONE
                binding.swipeRefreshLay.isEnabled = false
                binding.scrollView.isEnabled = false
                binding.scrollView.setScrollingEnabled(false)
                binding.graphLay.visibility = View.GONE
                binding.upcomingLay.visibility = View.GONE
            }
        } else {
            binding.approveLay.parentLay.visibility = View.VISIBLE
            binding.contentLay.visibility = View.GONE
            binding.approveLay.paymentLay.visibility = View.VISIBLE
            binding.approveLay.profileVerifyLay.visibility = View.GONE
        }
        binding.approveLay.txtPaymentPending.setOnClickListener(View.OnClickListener {
            val intent = Intent(activity, SettingsActivity::class.java)
            intent.putExtra(Constants.TAG_FROM, Constants.TAG_HOME)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            startActivity(intent)
        })

    }

    private fun setDashboardData() {
        if (GetSet.getProfileVerified()) {
            setApiStatistics()
        }
        upcomingList.clear()
        upcomingList.addAll(dashboardResponse?.upcomingList!!)
        upcomingAdapter?.notifyDataSetChanged()
        setUpcomingLay()
        
        binding.clientsLay.visibility = View.VISIBLE

        if (binding.swipeRefreshLay.isRefreshing) {
            binding.swipeRefreshLay.isRefreshing = false
        }
        try {
            weekEarningList = dashboardResponse?.earn?.weekList?.toMutableList()!!
            monthEarningList = dashboardResponse?.earn?.monthList?.toMutableList()!!
        } catch (e: Exception) {
            e.printStackTrace()
        }
        setApproveLay()
        initWeekGraph()
    }

    private fun setUpcomingLay() {
        if (upcomingList.isNullOrEmpty()) {
            binding.upcomingLay.visibility = View.GONE
        } else {
            binding.upcomingLay.visibility = View.VISIBLE
        }
    }

    private fun setApiStatistics() {
        dashboardList.clear()
        var hashMap = HashMap<String, String>()
        hashMap[Constants.TAG_ITEM_NAME] = activity.getString(R.string.total_task)
        hashMap[Constants.TAG_DATA] = dashboardResponse?.totalTasks?.toInt().toString()
        dashboardList.add(hashMap)
        hashMap = HashMap<String, String>()
        hashMap[Constants.TAG_ITEM_NAME] = activity.getString(R.string.accepted_task)
        hashMap[Constants.TAG_DATA] = dashboardResponse?.upcomingTasks?.toInt().toString()
        dashboardList.add(hashMap)
        hashMap = HashMap<String, String>()
        hashMap[Constants.TAG_ITEM_NAME] = activity.getString(R.string.total_earnings)
        hashMap[Constants.TAG_DATA] =
            com.app.lexone.api.AdminData.currencySymbol + dashboardResponse?.totalEarnings.toString()
//                    AdminData.currencySymbol + "128999078678.88"
        dashboardList.add(hashMap)
        hashMap = HashMap<String, String>()
        hashMap[Constants.TAG_ITEM_NAME] = activity.getString(R.string.completed_task)
        hashMap[Constants.TAG_DATA] = dashboardResponse?.completedTasks.toString()
        dashboardList.add(hashMap)
        hashMap = HashMap<String, String>()
        hashMap[Constants.TAG_ITEM_NAME] = activity.getString(R.string.total_pending)
        hashMap[Constants.TAG_DATA] =
            com.app.lexone.api.AdminData.currencySymbol + dashboardResponse?.pendingEarnings.toString()
        dashboardList.add(hashMap)
        dashboardAdapter.notifyDataSetChanged()
    }

    private fun initWeekGraph() {
        val values: ArrayList<Entry> = ArrayList()
        val xAxisData = arrayOfNulls<String>(weekEarningList.size)
        for (j in 0 until weekEarningList.size) {
            values.add(Entry(j.toFloat(), weekEarningList[j].earns.toFloat()))
//            xAxisData[j] = DateUtils.getGraphWeeks(weekEarningList[j].duration)
            xAxisData[j] = weekEarningList[j].duration
        }
        updateGraph(values, xAxisData)
    }

    fun openAction(from: String) {
        when (from) {
            getString(R.string.weekly) -> {
                val values: ArrayList<Entry> = ArrayList()
                val xAxisData = arrayOfNulls<String>(weekEarningList.size)
                for (j in 0 until weekEarningList.size) {
                    values.add(Entry(j.toFloat(), weekEarningList[j].earns.toFloat()))
                    //                xAxisData[j] = DateUtils.getGraphWeeks(weekEarningList[j].duration)
                    xAxisData[j] = weekEarningList[j].duration
                }
                updateGraph(values, xAxisData)
            }
            getString(R.string.monthly) -> {
                val values: ArrayList<Entry> = ArrayList()
                val xAxisData = arrayOfNulls<String>(monthEarningList.size)
                for (j in 0 until monthEarningList.size) {
                    values.add(Entry(j.toFloat(), monthEarningList[j].earns.toFloat()))
                    //                xAxisData[j] = DateUtils.getGraphMonths(monthEarningList[j].duration)
                    xAxisData[j] = monthEarningList[j].duration
                }
                updateGraph(values, xAxisData)
            }
            getString(R.string.yearly) -> {
                val values: ArrayList<Entry> = ArrayList()
                val xAxisData = arrayOfNulls<String>(yearEarningList.size)
                for (j in 0 until yearEarningList.size) {
                    values.add(Entry(j.toFloat(), yearEarningList[j].earns.toFloat()))
                    //                xAxisData[j] = DateUtils.getGraphYears(yearEarningList[j].duration)
                    xAxisData[j] = yearEarningList[j].duration
                }
                updateGraph(values, xAxisData)
            }
        }
    }

    private fun updateGraph(values: ArrayList<Entry>, xAxisData: Array<String?>) {
        getLineData(values)
        val xAxis: XAxis = binding.mpChart.xAxis
        xAxis.position = XAxis.XAxisPosition.BOTTOM
        xAxis.setDrawGridLines(false)
        xAxis.isEnabled = true
        xAxis.axisMinimum = 0f
        xAxis.axisMaximum = (values.size - 1).toFloat()
        xAxis.labelCount = values.size - 1
        xAxis.isGranularityEnabled = true
        xAxis.granularity = 0.5f
        xAxis.valueFormatter = IndexAxisValueFormatter(xAxisData)

        val yAxis: YAxis = binding.mpChart.axisLeft
        yAxis.setPosition(YAxis.YAxisLabelPosition.OUTSIDE_CHART)
        yAxis.axisMinimum = -0.1f
        yAxis.setDrawGridLines(true)
        yAxis.valueFormatter = object : ValueFormatter() {
            override fun getFormattedValue(value: Float): String {
                return AppUtils.getNumberFormat()?.format(value.roundToInt()).toString()
            }
        }
        yAxis.isEnabled = true

        if (theme == ThemeHelper.DARK_MODE) {
            xAxis.textColor = ContextCompat.getColor(
                activity.applicationContext,
                R.color.colorWhite
            )

            yAxis.textColor = ContextCompat.getColor(
                activity.applicationContext,
                R.color.colorWhite
            )
        } else {
            xAxis.textColor = ContextCompat.getColor(
                activity.applicationContext,
                R.color.colorPrimaryText
            )

            yAxis.textColor = ContextCompat.getColor(
                activity.applicationContext,
                R.color.colorPrimaryText
            )
        }

        binding.mpChart.data = lineData
        lineData.notifyDataChanged()
        binding.mpChart.notifyDataSetChanged()
        binding.mpChart.invalidate()
    }

    private fun getLineData(values: ArrayList<Entry>): LineData? {
        lineData.clearValues()
        val set1 = LineDataSet(values, "DataSet 1")
        set1.mode = LineDataSet.Mode.HORIZONTAL_BEZIER
        set1.cubicIntensity = 1f
        set1.setDrawFilled(true)
        set1.setDrawValues(false)
        set1.lineWidth = 0f
        set1.setDrawCircles(false)
        set1.setDrawCircleHole(true)
        set1.circleRadius = 5f
        set1.circleHoleRadius = 3f
        val fillGradient = ContextCompat.getDrawable(requireContext(), R.drawable.fade_red)
        set1.fillDrawable = fillGradient
        set1.setCircleColor(
            ContextCompat.getColor(
                activity.applicationContext,
                R.color.colorPrimary
            )
        )
        if (theme == ThemeHelper.DARK_MODE) {
            set1.circleHoleColor = ContextCompat.getColor(
                activity.applicationContext,
                R.color.colorPrimaryText
            )
            set1.valueTextColor = ContextCompat.getColor(
                activity.applicationContext,
                R.color.colorWhite
            )
        } else {
            set1.circleHoleColor = ContextCompat.getColor(
                activity.applicationContext,
                R.color.colorWhite
            )
            set1.valueTextColor = ContextCompat.getColor(
                activity.applicationContext,
                R.color.colorPrimaryText
            )
        }
        set1.valueTextSize = 10f
        set1.isHighlightEnabled = false
//        set1.valueFormatter = valueFormatter

        lineData.addDataSet(set1)
        return lineData
    }

    private val valueFormatter: ValueFormatter = object : ValueFormatter() {
    }

    private fun openMenu(view: View) {
        popUpWindow = getPopUpWindow()
        popUpWindow?.isOutsideTouchable = true
        popUpWindow?.isFocusable = true
        popUpWindow?.setBackgroundDrawable(
            ContextCompat.getDrawable(
                activity,
                R.drawable.rounded_solid_10dp
            )
        )
//        popUpWindow?.setBackgroundDrawable(ColorDrawable(Color.WHITE))
        // Set an elevation for the popup window
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            popUpWindow?.elevation = 10.0F
        }
        popUpWindow?.showAsDropDown(binding.btnSort)
    }

    private fun getPopUpWindow(): PopupWindow {
        val menuBinding = PopUpListBinding.inflate(layoutInflater)

        val adapter = PopupMenuAdapter(activity, object : OnClicked {
            override fun onItemClicked(obj: Any?) {
                val menu = obj as String
                openAction(menu)
                dismissPopup()
            }
        })

        val values: MutableList<String> = ArrayList()
        values.add(getString(R.string.weekly))
        values.add(getString(R.string.monthly))
//        values.add(getString(R.string.yearly))
        adapter.addMenuValues(values)
        menuBinding.rvMenu.adapter = adapter

        val displayMetrics = DisplayMetrics()
        activity.windowManager.defaultDisplay.getMetrics(displayMetrics)
        val popUpWindow = PopupWindow(activity)
        popUpWindow.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        popUpWindow.contentView = menuBinding.root
        popUpWindow.width = displayMetrics.widthPixels * 40 / 100
        popUpWindow.height = ViewGroup.LayoutParams.WRAP_CONTENT
        popUpWindow.softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING

        return popUpWindow
    }

    private fun dismissPopup() {
        popUpWindow?.let {
            if (it.isShowing) {
                it.dismiss()
            }
            popUpWindow = null
        }
    }

    override fun onItemClicked(obj: Any?, itemType: String, position: Int) {
        val item = obj as DashboardResponse.UpcomingTask
        val intent = Intent(activity, TaskerBookingDetailsActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        intent.putExtra(Constants.TAG_FROM, Constants.TAG_DASHBOARD)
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
        super.onDestroyView()
    }


}