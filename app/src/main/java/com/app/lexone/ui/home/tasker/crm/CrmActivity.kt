package com.app.lexone.ui.home.tasker.crm

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AlertDialog
import com.app.lexone.R
import com.app.lexone.api.ApiClient
import com.app.lexone.api.WebApiInterface
import com.app.lexone.app.BaseActivity
import com.app.lexone.databinding.ActivityCrmBinding
import com.app.lexone.databinding.ActivityToolbarBinding
import com.app.lexone.helper.LocaleManager
import com.app.lexone.model.CrmClientsResponse
import com.app.lexone.model.CrmEvent
import com.app.lexone.model.CrmEventsResponse
import com.app.lexone.model.CrmFeedResponse
import com.app.lexone.model.CrmLeadsResponse
import com.app.lexone.ui.home.tasker.CaseDetailActivity
import com.app.lexone.utils.AppUtils
import com.google.android.material.tabs.TabLayout
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.util.Calendar
import java.util.Date

/**
 * "CRM" (Administración de clientes), lawyers only: clients (active / past), leads and the
 * consolidated calendar with "Sync with Google Calendar". API: lexone-api src/routes/crm.js.
 */
class CrmActivity : BaseActivity() {

    private enum class Tab { CLIENTS, LEADS, CALENDAR }

    private lateinit var binding: ActivityCrmBinding
    private val adapter = CrmRowAdapter()
    private var tab = Tab.CLIENTS
    private val api by lazy { ApiClient.createWebService(WebApiInterface::class.java) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCrmBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val toolbarBinding = ActivityToolbarBinding.bind(binding.toolBar.root)
        toolbarBinding.txtTitle.text = getString(R.string.crm_title)
        if (LocaleManager.isRTL()) toolbarBinding.btnBack.rotation = 180f
        toolbarBinding.btnBack.setOnClickListener { onBackPressed() }

        binding.rvItems.adapter = adapter
        listOf(R.string.crm_tab_clients, R.string.crm_tab_leads, R.string.crm_tab_calendar).forEach {
            binding.tabs.addTab(binding.tabs.newTab().setText(it))
        }
        binding.tabs.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(selected: TabLayout.Tab) {
                tab = Tab.values()[selected.position]
                updateControls()
                load()
            }
            override fun onTabUnselected(t: TabLayout.Tab) {}
            override fun onTabReselected(t: TabLayout.Tab) {}
        })
        binding.statusToggle.addOnButtonCheckedListener { _, _, isChecked -> if (isChecked) load() }
        binding.btnSync.setOnClickListener { showSyncOptions() }
        binding.swipeRefresh.setOnRefreshListener { load() }
        updateControls()
    }

    override fun onResume() {
        super.onResume()
        load()
    }

    override fun onNetworkStateChanged(isConnected: Boolean) {}

    private fun updateControls() {
        binding.statusToggle.visibility = if (tab == Tab.CLIENTS) View.VISIBLE else View.GONE
        binding.btnSync.visibility = if (tab == Tab.CALENDAR) View.VISIBLE else View.GONE
    }

    private fun show(rows: List<CrmRow>, emptyText: Int) {
        binding.swipeRefresh.isRefreshing = false
        adapter.submit(rows)
        binding.txtEmpty.setText(emptyText)
        binding.txtEmpty.visibility = if (rows.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun failed() {
        binding.swipeRefresh.isRefreshing = false
        AppUtils.makeToast(getString(R.string.something_went_wrong))
    }

    private fun load() {
        binding.swipeRefresh.isRefreshing = true
        binding.txtEmpty.visibility = View.GONE
        when (tab) {
            Tab.CLIENTS -> loadClients()
            Tab.LEADS -> loadLeads()
            Tab.CALENDAR -> loadCalendar()
        }
    }

    private fun loadClients() {
        val status = if (binding.statusToggle.checkedButtonId == R.id.btnPast) "past" else "active"
        api.getCrmClients(status).enqueue(object : Callback<CrmClientsResponse> {
            override fun onResponse(call: Call<CrmClientsResponse>, response: Response<CrmClientsResponse>) {
                if (tab != Tab.CLIENTS) return
                val clients = response.body()?.clients ?: emptyList()
                val rows = clients.map { client ->
                    val contact = listOfNotNull(client.phone, client.email).filter { it.isNotEmpty() }.joinToString(" · ")
                    val detail = client.nextAppointmentAt?.let { "${getString(R.string.crm_next_appointment)}: ${CrmDates.dateTime(it)}" }
                        ?: getString(R.string.crm_cases_count, client.openCasesCount, client.casesCount)
                    CrmRow.Item(
                        title = client.name?.takeIf { it.isNotEmpty() } ?: getString(R.string.crm_no_name),
                        subtitle = contact,
                        detail = detail,
                        status = getString(if (client.status == "active") R.string.crm_active_one else R.string.crm_past_one),
                        muted = client.status != "active",
                        onClick = {
                            startActivity(Intent(this@CrmActivity, CrmClientDetailActivity::class.java)
                                .putExtra(CrmClientDetailActivity.EXTRA_CRM_ID, client.crmId))
                        }
                    )
                }
                show(rows, if (status == "active") R.string.crm_empty_active else R.string.crm_empty_past)
            }

            override fun onFailure(call: Call<CrmClientsResponse>, t: Throwable) = failed()
        })
    }

    private fun loadLeads() {
        api.getCrmLeads().enqueue(object : Callback<CrmLeadsResponse> {
            override fun onResponse(call: Call<CrmLeadsResponse>, response: Response<CrmLeadsResponse>) {
                if (tab != Tab.LEADS) return
                val rows = (response.body()?.leads ?: emptyList()).map { lead ->
                    val sources = (lead.sources ?: emptyList()).joinToString(", ") {
                        getString(if (it == "consultation") R.string.crm_source_consultation else R.string.crm_source_appointment)
                    }
                    val contact = listOfNotNull(lead.phone, lead.email).filter { it.isNotEmpty() }.joinToString(" · ")
                    CrmRow.Item(
                        title = lead.name?.takeIf { it.isNotEmpty() } ?: getString(R.string.crm_no_name),
                        subtitle = lead.subject ?: "",
                        detail = listOf(contact, CrmDates.dateTime(lead.lastContactAt)).filter { it.isNotEmpty() }.joinToString("\n"),
                        status = sources,
                        onClick = contactAction(lead.phone, lead.email)
                    )
                }
                show(rows, R.string.crm_empty_leads)
            }

            override fun onFailure(call: Call<CrmLeadsResponse>, t: Throwable) = failed()
        })
    }

    /** Call when there is a phone, otherwise email; null when neither is known. */
    private fun contactAction(phone: String?, email: String?): (() -> Unit)? = when {
        !phone.isNullOrEmpty() -> { { openUri("tel:${phone.filter { it.isDigit() || it == '+' }}") } }
        !email.isNullOrEmpty() -> { { openUri("mailto:$email") } }
        else -> null
    }

    private fun loadCalendar() {
        val from = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        val to = (from.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 60) }
        api.getCrmCalendar(CrmDates.toIso(from.time), CrmDates.toIso(to.time)).enqueue(object : Callback<CrmEventsResponse> {
            override fun onResponse(call: Call<CrmEventsResponse>, response: Response<CrmEventsResponse>) {
                if (tab != Tab.CALENDAR) return
                show(calendarRows(response.body()?.events ?: emptyList()), R.string.crm_empty_calendar)
            }

            override fun onFailure(call: Call<CrmEventsResponse>, t: Throwable) = failed()
        })
    }

    private fun calendarRows(events: List<CrmEvent>): List<CrmRow> {
        val rows = mutableListOf<CrmRow>()
        var lastDay = ""
        events.mapNotNull { event -> CrmDates.parse(event.startAt)?.let { it to event } }
            .sortedBy { it.first }
            .forEach { (start: Date, event: CrmEvent) ->
                val day = CrmDates.dayKey(start)
                if (day != lastDay) {
                    rows.add(CrmRow.Header(CrmDates.dayTitle(start)))
                    lastDay = day
                }
                val kind = getString(when (event.kind) {
                    "block" -> R.string.crm_event_block
                    "case_activity" -> R.string.crm_event_activity
                    else -> R.string.crm_event_appointment
                })
                rows.add(CrmRow.Item(
                    title = event.title ?: "",
                    subtitle = if (event.allDay) getString(R.string.crm_all_day) else CrmDates.time(start),
                    detail = listOfNotNull(event.clientName, event.caseReference).filter { it.isNotEmpty() }.joinToString(" · "),
                    status = kind,
                    muted = event.status == "cancelled",
                    onClick = event.caseId?.let { caseId ->
                        { startActivity(Intent(this, CaseDetailActivity::class.java).putExtra("case_id", caseId)) }
                    }
                ))
            }
        return rows
    }

    // Google Calendar sync: a private iCalendar feed URL that Google Calendar subscribes to.

    private fun showSyncOptions() {
        val options = arrayOf(
            getString(R.string.crm_sync_add),
            getString(R.string.crm_sync_copy),
            getString(R.string.crm_sync_disable)
        )
        AlertDialog.Builder(this)
            .setTitle(R.string.crm_sync_google)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> createFeed(copyOnly = false)
                    1 -> createFeed(copyOnly = true)
                    else -> disableFeed()
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun createFeed(copyOnly: Boolean) {
        api.createCrmCalendarFeed().enqueue(object : Callback<CrmFeedResponse> {
            override fun onResponse(call: Call<CrmFeedResponse>, response: Response<CrmFeedResponse>) {
                val body = response.body()
                val feedUrl = body?.feedUrl
                if (body?.statusCode != 200 || feedUrl == null) {
                    AppUtils.makeToast(body?.message ?: getString(R.string.something_went_wrong))
                    return
                }
                if (copyOnly) {
                    val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("LexOne", feedUrl))
                    AppUtils.makeToast(getString(R.string.crm_sync_copied))
                } else {
                    AppUtils.makeToast(getString(R.string.crm_sync_message))
                    body.googleCalendarUrl?.let { openUri(it) }
                }
            }

            override fun onFailure(call: Call<CrmFeedResponse>, t: Throwable) {
                AppUtils.makeToast(getString(R.string.something_went_wrong))
            }
        })
    }

    private fun disableFeed() {
        api.deleteCrmCalendarFeed().enqueue(object : Callback<CrmFeedResponse> {
            override fun onResponse(call: Call<CrmFeedResponse>, response: Response<CrmFeedResponse>) {
                AppUtils.makeToast(getString(
                    if (response.body()?.statusCode == 200) R.string.crm_sync_disabled else R.string.something_went_wrong
                ))
            }

            override fun onFailure(call: Call<CrmFeedResponse>, t: Throwable) {
                AppUtils.makeToast(getString(R.string.something_went_wrong))
            }
        })
    }

    private fun openUri(uri: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(uri)))
        } catch (e: android.content.ActivityNotFoundException) {
            AppUtils.makeToast(getString(R.string.something_went_wrong))
        }
    }
}
