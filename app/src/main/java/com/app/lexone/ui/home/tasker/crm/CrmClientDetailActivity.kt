package com.app.lexone.ui.home.tasker.crm

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import com.app.lexone.R
import com.app.lexone.api.ApiClient
import com.app.lexone.api.WebApiInterface
import com.app.lexone.app.BaseActivity
import com.app.lexone.databinding.ActivityCrmClientDetailBinding
import com.app.lexone.databinding.ActivityToolbarBinding
import com.app.lexone.helper.LocaleManager
import com.app.lexone.model.CrmClient
import com.app.lexone.model.CrmClientResponse
import com.app.lexone.ui.home.tasker.CaseDetailActivity
import com.app.lexone.utils.AppUtils
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

/** CRM client: contact information (tap to call, email or open maps), address, cases and appointments. */
class CrmClientDetailActivity : BaseActivity() {

    companion object {
        const val EXTRA_CRM_ID = "crm_id"
    }

    private lateinit var binding: ActivityCrmClientDetailBinding
    private val adapter = CrmRowAdapter()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCrmClientDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val toolbarBinding = ActivityToolbarBinding.bind(binding.toolBar.root)
        toolbarBinding.txtTitle.text = getString(R.string.crm_client)
        if (LocaleManager.isRTL()) toolbarBinding.btnBack.rotation = 180f
        toolbarBinding.btnBack.setOnClickListener { onBackPressed() }
        binding.rvDetail.adapter = adapter

        val crmId = intent.getStringExtra(EXTRA_CRM_ID)
        if (crmId.isNullOrEmpty()) {
            finish()
            return
        }
        load(crmId)
    }

    override fun onNetworkStateChanged(isConnected: Boolean) {}

    private fun load(crmId: String) {
        binding.progress.visibility = View.VISIBLE
        ApiClient.createWebService(WebApiInterface::class.java).getCrmClient(crmId)
            .enqueue(object : Callback<CrmClientResponse> {
                override fun onResponse(call: Call<CrmClientResponse>, response: Response<CrmClientResponse>) {
                    binding.progress.visibility = View.GONE
                    val client = response.body()?.client
                    if (client == null) {
                        AppUtils.makeToast(response.body()?.message ?: getString(R.string.something_went_wrong))
                        return
                    }
                    adapter.submit(rows(client))
                }

                override fun onFailure(call: Call<CrmClientResponse>, t: Throwable) {
                    binding.progress.visibility = View.GONE
                    AppUtils.makeToast(getString(R.string.something_went_wrong))
                }
            })
    }

    private fun rows(client: CrmClient): List<CrmRow> {
        val rows = mutableListOf<CrmRow>()
        rows.add(CrmRow.Header(getString(R.string.crm_contact)))
        rows.add(CrmRow.Item(
            title = client.name?.takeIf { it.isNotEmpty() } ?: getString(R.string.crm_no_name),
            subtitle = getString(if (client.kind == "contact") R.string.crm_kind_contact else R.string.crm_kind_app_user),
            status = getString(if (client.status == "active") R.string.crm_active_one else R.string.crm_past_one),
            muted = client.status != "active"
        ))
        client.email?.takeIf { it.isNotEmpty() }?.let { email ->
            rows.add(CrmRow.Item(title = email, subtitle = getString(R.string.crm_email), onClick = { openUri("mailto:$email") }))
        }
        client.phone?.takeIf { it.isNotEmpty() }?.let { phone ->
            val digits = phone.filter { it.isDigit() || it == '+' }
            rows.add(CrmRow.Item(title = phone, subtitle = getString(R.string.crm_phone), onClick = { openUri("tel:$digits") }))
        }
        client.address?.takeIf { it.isNotEmpty() }?.let { address ->
            rows.add(CrmRow.Item(title = address, subtitle = getString(R.string.crm_address),
                onClick = { openUri("geo:0,0?q=${Uri.encode(address)}") }))
        }
        client.notes?.takeIf { it.isNotEmpty() }?.let { notes ->
            rows.add(CrmRow.Item(title = getString(R.string.crm_notes), detail = notes))
        }

        val cases = client.cases ?: emptyList()
        rows.add(CrmRow.Header("${getString(R.string.crm_cases)} (${cases.size})"))
        cases.forEach { cas ->
            rows.add(CrmRow.Item(
                title = cas.referenceId?.takeIf { it.isNotEmpty() } ?: getString(R.string.crm_no_reference),
                subtitle = CrmDates.date(cas.createdDate),
                detail = cas.description ?: "",
                status = CrmDates.caseStatus(this, cas.status),
                muted = cas.status == "completed" || cas.status == "settled",
                onClick = { startActivity(Intent(this, CaseDetailActivity::class.java).putExtra("case_id", cas.caseId)) }
            ))
        }

        val appointments = client.appointments ?: emptyList()
        if (appointments.isNotEmpty()) {
            rows.add(CrmRow.Header(getString(R.string.crm_appointments)))
            appointments.forEach { appt ->
                rows.add(CrmRow.Item(
                    title = appt.title ?: "",
                    subtitle = CrmDates.dateTime(appt.startAt),
                    muted = appt.status == "cancelled"
                ))
            }
        }
        return rows
    }

    private fun openUri(uri: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(uri)))
        } catch (e: ActivityNotFoundException) {
            AppUtils.makeToast(getString(R.string.something_went_wrong))
        }
    }
}
