package com.app.lexone.ui.home.tasker

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.app.lexone.R
import com.app.lexone.api.ApiClient
import com.app.lexone.api.WebApiInterface
import com.app.lexone.app.BaseActivity
import com.app.lexone.databinding.ActivityCaseDetailBinding
import com.app.lexone.databinding.ActivityToolbarBinding
import com.app.lexone.databinding.ItemCaseDocumentBinding
import com.app.lexone.helper.LocaleManager
import com.app.lexone.model.Case
import com.app.lexone.model.CaseDetailResponse
import com.app.lexone.model.CaseDocument
import com.app.lexone.model.ColleaguesResponse
import com.app.lexone.utils.AppUtils
import com.app.lexone.utils.GetSet
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class CaseDetailActivity : BaseActivity() {

    private lateinit var binding: ActivityCaseDetailBinding
    private var caseId: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCaseDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        caseId = intent.getStringExtra("case_id") ?: ""

        initView()
        loadCaseDetail()
        checkColleagues()
    }

    private fun initView() {
        val toolbarBinding = ActivityToolbarBinding.bind(binding.toolBar.root)
        toolbarBinding.txtTitle.text = "Case Detail"
        if (LocaleManager.isRTL()) toolbarBinding.btnBack.rotation = 180f
        toolbarBinding.btnBack.setOnClickListener { onBackPressed() }

        binding.btnUploadDoc.setOnClickListener { 
            // Mock upload for now
            AppUtils.makeToast("Upload feature coming soon")
        }
        
        binding.btnAssignColleagues.setOnClickListener {
            AppUtils.makeToast("Sharing feature coming soon")
        }
    }

    private fun loadCaseDetail() {
        ApiClient.createWebService(WebApiInterface::class.java)
            .getCaseDetail(GetSet.getUserId(), caseId)
            .enqueue(object : Callback<CaseDetailResponse> {
                override fun onResponse(call: Call<CaseDetailResponse>, response: Response<CaseDetailResponse>) {
                    if (response.isSuccessful && response.body() != null) {
                        renderCase(response.body()!!.case)
                    }
                }

                override fun onFailure(call: Call<CaseDetailResponse>, t: Throwable) {
                    AppUtils.makeToast(getString(R.string.something_went_wrong))
                }
            })
    }

    private fun renderCase(cas: Case) {
        binding.txtReference.text = cas.referenceId
        binding.txtDescription.text = cas.description ?: "No description"
        
        binding.rvDocuments.adapter = DocumentAdapter(cas.documents)
        
        // Show/hide sharing based on whether it's shared
        if (cas.assignedTaskerIds.isNullOrEmpty()) {
            binding.txtColleagues.text = "Not shared"
        } else {
            binding.txtColleagues.text = "Shared with: ${cas.assignedTaskerIds.joinToString(", ")}"
        }
    }

    private fun checkColleagues() {
        ApiClient.createWebService(WebApiInterface::class.java)
            .getColleagues(GetSet.getUserId())
            .enqueue(object : Callback<ColleaguesResponse> {
                override fun onResponse(call: Call<ColleaguesResponse>, response: Response<ColleaguesResponse>) {
                    if (response.isSuccessful && response.body() != null) {
                        val colleagues = response.body()!!.colleagues
                        if (colleagues.isEmpty()) {
                            binding.sharingDivider.visibility = View.GONE
                            binding.txtSharingTitle.visibility = View.GONE
                            binding.txtColleagues.visibility = View.GONE
                            binding.btnAssignColleagues.visibility = View.GONE
                        } else {
                            binding.sharingDivider.visibility = View.VISIBLE
                            binding.txtSharingTitle.visibility = View.VISIBLE
                            binding.txtColleagues.visibility = View.VISIBLE
                            binding.btnAssignColleagues.visibility = View.VISIBLE
                        }
                    }
                }

                override fun onFailure(call: Call<ColleaguesResponse>, t: Throwable) {}
            })
    }

    override fun onNetworkStateChanged(isConnected: Boolean) {}

    inner class DocumentAdapter(private val list: List<CaseDocument>) :
        RecyclerView.Adapter<DocumentAdapter.ViewHolder>() {

        inner class ViewHolder(val itemBinding: ItemCaseDocumentBinding) :
            RecyclerView.ViewHolder(itemBinding.root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            return ViewHolder(
                ItemCaseDocumentBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            )
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val item = list[position]
            holder.itemBinding.txtFileName.text = item.fileName
            holder.itemBinding.txtMeta.text = "Version ${item.version} • ${item.date}"
            holder.itemBinding.btnDownload.setOnClickListener {
                AppUtils.makeToast("Downloading ${item.fileName}...")
            }
        }

        override fun getItemCount(): Int = list.size
    }
}