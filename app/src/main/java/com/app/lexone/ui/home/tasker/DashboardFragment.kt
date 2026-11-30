package com.app.lexone.ui.home.tasker

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.PopupWindow
import androidx.fragment.app.Fragment
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.app.lexone.R
import com.app.lexone.api.ApiConstants
import com.app.lexone.api.ApiInterface
import com.app.lexone.api.ApiClient
import com.app.lexone.api.WebApiInterface
import com.app.lexone.databinding.FragmentDashboardBinding
import com.app.lexone.databinding.ItemCaseBinding
import com.app.lexone.eventbus.ProfileVerifiedEvent
import com.app.lexone.helper.ThemeHelper
import com.app.lexone.helper.callback.OnItemClicked
import com.app.lexone.helper.connectivity.NetworkStatus
import com.app.lexone.livedata.IDemandViewModel
import com.app.lexone.databinding.ItemClientBinding
import com.app.lexone.model.*
import com.app.lexone.ui.home.HomeActivity
import com.app.lexone.ui.home.profile.SettingsActivity
import com.app.lexone.ui.notification.NotificationActivity
import com.app.lexone.utils.*
import com.bumptech.glide.Glide
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import org.greenrobot.eventbus.ThreadMode
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class DashboardFragment : Fragment(), OnItemClicked {

    companion object {
        val TAG = DashboardFragment::class.java.simpleName
    }

    private lateinit var activity: HomeActivity
    private lateinit var binding: FragmentDashboardBinding
    lateinit var apiInterface: ApiInterface
    lateinit var homeViewModel: IDemandViewModel
    
    private var appointmentsAdapter: AppointmentsPreviewAdapter? = null
    private var casesAdapter: CasesPreviewAdapter? = null
    private var clientsAdapter: ClientsPreviewAdapter? = null
    private var activitiesAdapter: CaseActivityAdapter? = null
    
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
        return inflater.inflate(R.layout.fragment_dashboard, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding = FragmentDashboardBinding.bind(view)
        activity = requireActivity() as HomeActivity
        initValues()
        initView()
        setApproveLay()
        getDashboardData()
    }

    private fun initValues() {
        apiInterface = ApiClient.createService(ApiInterface::class.java)
        homeViewModel = ViewModelProvider(this).get(IDemandViewModel::class.java)
        themePref = AppUtils.getThemePref(activity)
        theme = themePref.getString(AppPref.TAG_THEME_PREF, ThemeHelper.DEFAULT_MODE).toString()
    }

    private fun initView() {
        binding.swipeRefreshLay.setOnRefreshListener {
            getDashboardData()
        }
        
        Glide.with(this).load(GetSet.getUserImage()).placeholder(R.drawable.default_user_image).into(binding.profileImage)

        binding.btnNotification.setOnClickListener {
            val intent = Intent(activity, NotificationActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            intent.putExtra(Constants.TAG_FROM, Constants.TAG_VIEW)
            startActivity(intent)
        }

        binding.btnShareProfile.setOnClickListener {
            val shareUrl = "https://lex-one.online/lawyers/${GetSet.getUserId()}"
            val sendIntent: Intent = Intent().apply {
                action = Intent.ACTION_SEND
                putExtra(Intent.EXTRA_TEXT, "Consult my legal profile on LexOne: $shareUrl")
                type = "text/plain"
            }
            val shareIntent = Intent.createChooser(sendIntent, null)
            startActivity(shareIntent)
        }

        binding.searchBar.setOnClickListener {
            val intent = Intent(activity, CasesActivity::class.java)
            intent.putExtra("search_focus", true)
            startActivity(intent)
        }

        binding.btnCalendar.setOnClickListener {
            val intent = Intent(activity, CalendarActivity::class.java)
            startActivity(intent)
        }

        binding.txtAppointmentsViewAll.setOnClickListener {
            val intent = Intent(activity, CalendarActivity::class.java)
            startActivity(intent)
        }

        binding.txtClientsViewAll.setOnClickListener {
            val intent = Intent(activity, ClientsActivity::class.java)
            startActivity(intent)
        }

        val greeting = if (GetSet.getName().isNotEmpty()) {
            "¿Qué quieres hacer hoy, ${GetSet.getName().split(" ")[0]}?"
        } else {
            "¿Qué quieres hacer hoy?"
        }
        binding.txtGreeting.text = greeting
    }

    private fun getDashboardData() {
        if (NetworkStatus.isConnected) {
            setRefresh(true)
            getUpcomingAppointments()
            getOpenCases()
            getGlobalActivities()
            getClients()
        } else {
            setRefresh(false)
            activity.onNetworkStateChanged(false)
        }
    }

    private fun setRefresh(isRefresh: Boolean) {
        binding.swipeRefreshLay.isRefreshing = isRefresh
    }

    private fun getUpcomingAppointments() {
        ApiClient.createWebService(WebApiInterface::class.java)
            .getAppointments(GetSet.getUserId())
            .enqueue(object : Callback<AppointmentsResponse> {
                override fun onResponse(call: Call<AppointmentsResponse>, response: Response<AppointmentsResponse>) {
                    if (response.isSuccessful && response.body() != null) {
                        val appointments = response.body()!!.appointments
                        if (appointments.isNotEmpty()) {
                            binding.txtNoAppointments.visibility = View.GONE
                            binding.rvUpcomingAppointments.visibility = View.VISIBLE
                            appointmentsAdapter = AppointmentsPreviewAdapter(appointments.take(5)) {
                                val intent = Intent(activity, CalendarActivity::class.java)
                                startActivity(intent)
                            }
                            binding.rvUpcomingAppointments.adapter = appointmentsAdapter
                        } else {
                            binding.txtNoAppointments.visibility = View.VISIBLE
                            binding.rvUpcomingAppointments.visibility = View.GONE
                        }
                    } else {
                        binding.txtNoAppointments.visibility = View.VISIBLE
                    }
                }
                override fun onFailure(call: Call<AppointmentsResponse>, t: Throwable) {
                    binding.txtNoAppointments.visibility = View.VISIBLE
                }
            })
    }

    private fun getOpenCases() {
        ApiClient.createWebService(WebApiInterface::class.java)
            .getCases(GetSet.getUserId())
            .enqueue(object : Callback<CasesResponse> {
                override fun onResponse(call: Call<CasesResponse>, response: Response<CasesResponse>) {
                    if (response.isSuccessful && response.body() != null) {
                        val allCases = response.body()!!.cases
                        val openCases = allCases.filter { it.status != "completed" }
                        
                        binding.txtCasesHeader.text = "Casos abiertos (${openCases.size})"
                        if (openCases.isNotEmpty()) {
                            binding.txtNoCases.visibility = View.GONE
                            binding.rvCases.visibility = View.VISIBLE
                            casesAdapter = CasesPreviewAdapter(openCases.take(3)) { cas ->
                                val intent = Intent(activity, CaseDetailActivity::class.java)
                                intent.putExtra("case_id", cas.caseId)
                                startActivity(intent)
                            }
                            binding.rvCases.adapter = casesAdapter as RecyclerView.Adapter<*>
                        } else {
                            binding.txtNoCases.visibility = View.VISIBLE
                            binding.rvCases.visibility = View.GONE
                        }
                    }
                }
                override fun onFailure(call: Call<CasesResponse>, t: Throwable) {
                }
            })
    }

    private fun getGlobalActivities() {
        ApiClient.createWebService(WebApiInterface::class.java)
            .getGlobalActivities(GetSet.getUserId())
            .enqueue(object : Callback<CaseActivitiesResponse> {
                override fun onResponse(call: Call<CaseActivitiesResponse>, res: Response<CaseActivitiesResponse>) {
                    if (res.isSuccessful && res.body() != null) {
                        val activities = res.body()!!.activities.filter { it.status == "en_progreso" || it.status == "pausada" }
                        if (activities.isNotEmpty()) {
                            binding.txtNoActivities.visibility = View.GONE
                            binding.rvUpcomingActivities.visibility = View.VISIBLE
                            activitiesAdapter = CaseActivityAdapter(activities.take(5)) { act ->
                                // Note: For global activities, we'd need the case_id in the model 
                                // to navigate to CaseDetail. Assuming the API might be updated 
                                // to include it if needed, or we just show them.
                                AppUtils.makeToast("Activity: ${act.description}")
                            }
                            binding.rvUpcomingActivities.adapter = activitiesAdapter
                        } else {
                            binding.txtNoActivities.visibility = View.VISIBLE
                            binding.rvUpcomingActivities.visibility = View.GONE
                        }
                    }
                }
                override fun onFailure(call: Call<CaseActivitiesResponse>, t: Throwable) {}
            })
    }

    private fun getClients() {
        ApiClient.createWebService(WebApiInterface::class.java)
            .getClients(GetSet.getUserId())
            .enqueue(object : Callback<ClientsResponse> {
                override fun onResponse(call: Call<ClientsResponse>, response: Response<ClientsResponse>) {
                    setRefresh(false)
                    if (response.isSuccessful && response.body() != null) {
                        val clients = response.body()!!.clients
                        if (clients.isNotEmpty()) {
                            binding.txtNoClients.visibility = View.GONE
                            binding.rvClients.visibility = View.VISIBLE
                            clientsAdapter = ClientsPreviewAdapter(clients.take(5)) { client ->
                                val intent = Intent(activity, ClientDetailActivity::class.java)
                                intent.putExtra("client_id", client.clientId)
                                startActivity(intent)
                            }
                            binding.rvClients.adapter = clientsAdapter as RecyclerView.Adapter<*>
                        } else {
                            binding.txtNoClients.visibility = View.VISIBLE
                            binding.rvClients.visibility = View.GONE
                        }
                    }
                }
                override fun onFailure(call: Call<ClientsResponse>, t: Throwable) {
                    setRefresh(false)
                }
            })
    }

    override fun onResume() {
        super.onResume()
        checkLawyerApprovalProfile()
    }

    private fun checkLawyerApprovalProfile() {
        if (PrefUtils.getString(Constants.TAG_USER_TYPE, "") == Constants.TAG_USER) return

        val requestMap = HashMap<String, String>()
        requestMap[Constants.TAG_USER_ID] = GetSet.getUserId()

        apiInterface.getTaskerProfile(requestMap).enqueue(object : Callback<ProfileResponse> {
            override fun onResponse(call: Call<ProfileResponse>, response: Response<ProfileResponse>) {
                if (response.isSuccessful && response.body() != null) {
                    val profileResponse = response.body()!!
                    if (profileResponse.statusCode == ApiConstants.OK) {
                        PrefUtils.save(Constants.TAG_PROFILE_VERIFIED, profileResponse.profileVerified)
                        GetSet.setProfileVerified(profileResponse.profileVerified)
                        PrefUtils.save(Constants.TAG_PLAN, profileResponse.plan ?: "")
                        GetSet.setPlan(profileResponse.plan ?: "")
                        setApproveLay()
                    }
                }
            }

            override fun onFailure(call: Call<ProfileResponse>, t: Throwable) {}
        })
    }

    private fun setApproveLay() {
        Log.d(TAG, "setApproveLay: plan=${GetSet.getPlan()}")
        
        if (PrefUtils.getString(Constants.TAG_USER_TYPE, "") == Constants.TAG_USER) {
            binding.approveLay.parentLay.visibility = View.GONE
            binding.contentLay.visibility = View.VISIBLE
            binding.swipeRefreshLay.isEnabled = true
            return
        }

        if (GetSet.getPlan() == "expired") {
            binding.approveLay.parentLay.visibility = View.VISIBLE
            binding.approveLay.profileVerifyLay.visibility = View.GONE
            binding.approveLay.paymentLay.visibility = View.GONE
            binding.approveLay.planExpiredLay.visibility = View.VISIBLE
            binding.contentLay.visibility = View.GONE
            binding.swipeRefreshLay.isEnabled = false
        } else {
            binding.approveLay.parentLay.visibility = View.GONE
            binding.approveLay.planExpiredLay.visibility = View.GONE
            binding.approveLay.paymentLay.visibility = View.GONE
            binding.approveLay.profileVerifyLay.visibility = View.GONE
            binding.contentLay.visibility = View.VISIBLE
            binding.swipeRefreshLay.isEnabled = true
        }

        binding.approveLay.txtRenewPlan.setOnClickListener {
            val intent = Intent(activity, com.app.lexone.ui.home.profile.tasker.AccountPlanActivity::class.java)
            startActivity(intent)
        }
    }

    override fun onItemClicked(obj: Any?, itemType: String, position: Int) {}

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onProfileVerifiedEvent(event: ProfileVerifiedEvent) {
        setApproveLay()
        getDashboardData()
    }

    override fun onStart() {
        super.onStart()
        EventBus.getDefault().register(this)
    }

    override fun onStop() {
        super.onStop()
        EventBus.getDefault().unregister(this)
    }

    inner class CasesPreviewAdapter(
        private val list: List<Case>,
        private val onClick: (Case) -> Unit
    ) : RecyclerView.Adapter<CasesPreviewAdapter.ViewHolder>() {

        inner class ViewHolder(val itemBinding: ItemCaseBinding) :
            RecyclerView.ViewHolder(itemBinding.root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            return ViewHolder(ItemCaseBinding.inflate(LayoutInflater.from(parent.context), parent, false))
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val item = list[position]
            holder.itemBinding.txtReference.text = item.referenceId
            holder.itemBinding.txtStatus.text = item.status.uppercase()
            holder.itemBinding.txtClient.text = item.clientName ?: "N/A"
            holder.itemBinding.txtDescription.text = item.description ?: ""
            holder.itemBinding.txtDate.text = item.createdDate
            holder.itemBinding.root.setOnClickListener { onClick(item) }
        }

        override fun getItemCount(): Int = list.size
    }

    inner class ClientsPreviewAdapter(
        private val list: List<Client>,
        private val onClick: (Client) -> Unit
    ) : RecyclerView.Adapter<ClientsPreviewAdapter.ViewHolder>() {

        inner class ViewHolder(val itemBinding: ItemClientBinding) :
            RecyclerView.ViewHolder(itemBinding.root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val binding = ItemClientBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            binding.root.layoutParams.width = (parent.context.resources.displayMetrics.widthPixels * 0.7).toInt()
            return ViewHolder(binding)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val item = list[position]
            holder.itemBinding.txtName.text = item.name
            holder.itemBinding.txtEmail.text = item.email
            holder.itemBinding.txtCasesCount.text = "${item.caseIds.size} Cases"
            holder.itemBinding.root.setOnClickListener { onClick(item) }
        }

        override fun getItemCount(): Int = list.size
    }
}
