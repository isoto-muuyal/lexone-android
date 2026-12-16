package com.app.lexone.ui.home.tasker

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.net.Uri
import android.widget.ArrayAdapter
import android.widget.EditText
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.recyclerview.widget.RecyclerView
import com.app.lexone.ui.DialogLoadingProgress
import com.app.lexone.utils.FileUriUtils
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import com.app.lexone.R
import com.app.lexone.api.ApiClient
import com.app.lexone.api.WebApiInterface
import com.app.lexone.app.BaseActivity
import com.app.lexone.databinding.ActivityCaseDetailBinding
import com.app.lexone.databinding.ActivityToolbarBinding
import com.app.lexone.databinding.DialogAddActivityBinding
import com.app.lexone.databinding.ItemCaseDocumentBinding
import com.app.lexone.helper.LocaleManager
import com.app.lexone.model.*
import com.app.lexone.utils.AppUtils
import com.app.lexone.utils.GetSet
import com.app.lexone.utils.AppLinks
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class CaseDetailActivity : BaseActivity() {

    private lateinit var binding: ActivityCaseDetailBinding
    private var caseId: String = ""
    private var colleagues = mutableListOf<ColleaguesResponse.Colleague>()
    private var activities = mutableListOf<CaseActivity>()
    private var dialogLoading: DialogLoadingProgress? = null

    private val docPicker = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { showDocTypeDialog(it) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCaseDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        caseId = intent.getStringExtra("case_id") ?: ""

        initView()
        loadCaseDetail()
        loadActivities()
        checkColleagues()
    }

    private fun initView() {
        val toolbarBinding = ActivityToolbarBinding.bind(binding.toolBar.root)
        toolbarBinding.txtTitle.text = "Case Detail"
        if (LocaleManager.isRTL()) toolbarBinding.btnBack.rotation = 180f
        toolbarBinding.btnBack.setOnClickListener { onBackPressed() }

        binding.btnUploadDoc.setOnClickListener {
            docPicker.launch("*/*")
        }
        
        binding.btnAddActivity.setOnClickListener {
            showAddActivityDialog()
        }

        binding.btnAssignColleagues.setOnClickListener {
            showSharingDialog()
        }

        binding.btnSettleCase.setOnClickListener {
            showSettlementDialog()
        }
    }

    private fun showDocTypeDialog(uri: Uri) {
        val editText = EditText(this)
        editText.hint = "e.g. Contract, Invoice, ID"
        val padding = (16 * resources.displayMetrics.density).toInt()
        editText.setPadding(padding, padding, padding, padding)

        AlertDialog.Builder(this)
            .setTitle("Document Type")
            .setMessage("Enter a label for this document")
            .setView(editText)
            .setPositiveButton("Upload") { _, _ ->
                val type = editText.text.toString().trim()
                if (type.isNotEmpty()) {
                    uploadDocument(uri, type)
                } else {
                    AppUtils.makeToast("Type is required")
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun uploadDocument(uri: Uri, docType: String) {
        val filePath = FileUriUtils.getRealPath(this, uri)
        if (filePath == null) {
            AppUtils.makeToast("Could not get file path")
            return
        }

        val file = File(filePath)
        val requestFile = file.asRequestBody(contentResolver.getType(uri)?.toMediaTypeOrNull())
        val body = MultipartBody.Part.createFormData("file", file.name, requestFile)
        val taskerId = GetSet.getUserId().toRequestBody("text/plain".toMediaTypeOrNull())
        val type = docType.toRequestBody("text/plain".toMediaTypeOrNull())

        showLoading()
        ApiClient.createWebService(WebApiInterface::class.java)
            .uploadDocument(caseId, taskerId, type, body)
            .enqueue(object : Callback<UploadDocumentResponse> {
                override fun onResponse(call: Call<UploadDocumentResponse>, response: Response<UploadDocumentResponse>) {
                    hideLoading()
                    if (response.isSuccessful) {
                        AppUtils.makeToast("Document uploaded")
                        loadCaseDetail()
                    } else {
                        AppUtils.makeToast("Upload failed")
                    }
                }

                override fun onFailure(call: Call<UploadDocumentResponse>, t: Throwable) {
                    hideLoading()
                    AppUtils.makeToast("Upload error")
                }
            })
    }

    private fun showLoading() {
        if (dialogLoading == null) dialogLoading = DialogLoadingProgress()
        if (dialogLoading?.isAdded == false)
            dialogLoading?.show(supportFragmentManager, "Loading")
    }

    private fun hideLoading() {
        if (dialogLoading?.isAdded == true)
            dialogLoading?.dismissAllowingStateLoss()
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

    private fun loadActivities() {
        ApiClient.createWebService(WebApiInterface::class.java)
            .getCaseActivities(caseId, GetSet.getUserId())
            .enqueue(object : Callback<CaseActivitiesResponse> {
                override fun onResponse(call: Call<CaseActivitiesResponse>, response: Response<CaseActivitiesResponse>) {
                    if (response.isSuccessful && response.body() != null) {
                        activities = response.body()!!.activities.toMutableList()
                        renderActivities()
                    }
                }
                override fun onFailure(call: Call<CaseActivitiesResponse>, t: Throwable) {}
            })
    }

    private fun renderActivities() {
        binding.rvActivities.adapter = CaseActivityAdapter(activities) { activity ->
            showStatusPicker(activity)
        }
    }

    private fun renderCase(cas: Case) {
        binding.txtReference.text = cas.referenceId
        binding.txtDescription.text = cas.description ?: "No description"
        
        binding.rvDocuments.adapter = DocumentAdapter(cas.documents, !cas.clientUserId.isNullOrEmpty()) as RecyclerView.Adapter<*>
        
        if (cas.assignedTaskerIds.isNullOrEmpty()) {
            binding.txtColleagues.text = "Not shared"
        } else {
            binding.txtColleagues.text = "Shared with: ${cas.assignedTaskerIds.joinToString(", ")}"
        }

        if (cas.status == "settled") {
            binding.btnSettleCase.visibility = View.GONE
            binding.txtSettlementTitle.visibility = View.VISIBLE
            binding.txtSettlementNotes.visibility = View.VISIBLE
            binding.settleDivider.visibility = View.VISIBLE
            binding.txtSettlementNotes.text = cas.settlementNotes ?: "No settlement notes."
        } else {
            binding.btnSettleCase.visibility = View.VISIBLE
            binding.txtSettlementTitle.visibility = View.GONE
            binding.txtSettlementNotes.visibility = View.GONE
            binding.settleDivider.visibility = View.GONE
        }
    }

    private fun showSettlementDialog() {
        val editText = EditText(this)
        editText.hint = "Enter settlement notes..."
        val padding = (16 * resources.displayMetrics.density).toInt()
        editText.setPadding(padding, padding, padding, padding)

        AlertDialog.Builder(this)
            .setTitle("Settle Case")
            .setMessage("Are you sure you want to settle this case? This action will close the case.")
            .setView(editText)
            .setPositiveButton("Settle") { _, _ ->
                val notes = editText.text.toString().trim()
                settleCase(notes)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun settleCase(notes: String) {
        val params = HashMap<String, String>()
        params["status"] = "settled"
        params["settlement_notes"] = notes
        params["tasker_id"] = GetSet.getUserId()

        showLoading()
        ApiClient.createWebService(WebApiInterface::class.java)
            .updateCase(caseId, params)
            .enqueue(object : Callback<CaseDetailResponse> {
                override fun onResponse(call: Call<CaseDetailResponse>, response: Response<CaseDetailResponse>) {
                    hideLoading()
                    if (response.isSuccessful) {
                        AppUtils.makeToast("Case settled successfully")
                        loadCaseDetail()
                    }
                }
                override fun onFailure(call: Call<CaseDetailResponse>, t: Throwable) {
                    hideLoading()
                    AppUtils.makeToast("Failed to settle case")
                }
            })
    }

    private fun showAddActivityDialog() {
        val dialogBinding = DialogAddActivityBinding.inflate(layoutInflater)
        val dialog = AlertDialog.Builder(this)
            .setView(dialogBinding.root)
            .create()

        val statuses = listOf("en_progreso", "pausada", "completada", "cancelada")
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, statuses.map { it.replace("_", " ").uppercase() })
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        dialogBinding.spnStatus.adapter = adapter

        dialogBinding.btnSave.setOnClickListener {
            val desc = dialogBinding.edtDescription.text.toString().trim()
            val date = dialogBinding.edtDate.text.toString().trim()
            val status = statuses[dialogBinding.spnStatus.selectedItemPosition]

            if (desc.isEmpty()) return@setOnClickListener

            val params = HashMap<String, String>()
            params["description"] = desc
            params["date"] = date
            params["status"] = status
            params["tasker_id"] = GetSet.getUserId()

            ApiClient.createWebService(WebApiInterface::class.java)
                .createCaseActivity(caseId, params)
                .enqueue(object : Callback<CaseActivityResponse> {
                    override fun onResponse(call: Call<CaseActivityResponse>, response: Response<CaseActivityResponse>) {
                        if (response.isSuccessful) {
                            dialog.dismiss()
                            loadActivities()
                        }
                    }
                    override fun onFailure(call: Call<CaseActivityResponse>, t: Throwable) {}
                })
        }
        dialog.show()
    }

    private fun showStatusPicker(activity: CaseActivity) {
        val statuses = listOf("en_progreso", "pausada", "completada", "cancelada")
        AlertDialog.Builder(this)
            .setTitle("Update Status")
            .setItems(statuses.map { it.replace("_", " ").uppercase() }.toTypedArray()) { dialog, which ->
                updateActivityStatus(activity, statuses[which])
            }
            .show()
    }

    private fun updateActivityStatus(activity: CaseActivity, status: String) {
        val params = HashMap<String, String>()
        params["status"] = status
        params["tasker_id"] = GetSet.getUserId()

        ApiClient.createWebService(WebApiInterface::class.java)
            .updateCaseActivity(caseId, activity.activityId, params)
            .enqueue(object : Callback<CaseActivityResponse> {
                override fun onResponse(call: Call<CaseActivityResponse>, response: Response<CaseActivityResponse>) {
                    if (response.isSuccessful) {
                        loadActivities()
                    }
                }
                override fun onFailure(call: Call<CaseActivityResponse>, t: Throwable) {}
            })
    }

    private fun checkColleagues() {
        ApiClient.createWebService(WebApiInterface::class.java)
            .getColleagues(GetSet.getUserId())
            .enqueue(object : Callback<ColleaguesResponse> {
                override fun onResponse(call: Call<ColleaguesResponse>, response: Response<ColleaguesResponse>) {
                    if (response.isSuccessful && response.body() != null) {
                        colleagues = response.body()!!.colleagues.toMutableList()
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

    private fun showSharingDialog() {
        if (colleagues.isEmpty()) return

        val names = colleagues.map { it.name }.toTypedArray()
        val checked = BooleanArray(colleagues.size) { false }

        AlertDialog.Builder(this)
            .setTitle("Share with Colleagues")
            .setMultiChoiceItems(names, checked) { dialog, which, isChecked ->
                checked[which] = isChecked
            }
            .setPositiveButton("Save") { dialog, which ->
                val selectedIds = colleagues.filterIndexed { index, _ -> checked[index] }.map { it.userId }
                assignColleagues(selectedIds)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun assignColleagues(ids: List<String>) {
        ApiClient.createWebService(WebApiInterface::class.java)
            .assignCase(caseId, GetSet.getUserId(), ids)
            .enqueue(object : Callback<CaseDetailResponse> {
                override fun onResponse(call: Call<CaseDetailResponse>, response: Response<CaseDetailResponse>) {
                    if (response.isSuccessful) {
                        AppUtils.makeToast("Sharing updated")
                        loadCaseDetail()
                    }
                }
                override fun onFailure(call: Call<CaseDetailResponse>, t: Throwable) {
                    AppUtils.makeToast("Failed to update sharing")
                }
            })
    }

    override fun onNetworkStateChanged(isConnected: Boolean) {}

    /** Opens the document through a signed URL (the browser cannot send the Authorization header). */
    private fun openDocument(doc: CaseDocument) {
        ApiClient.createWebService(WebApiInterface::class.java)
            .getCaseDocumentUrl(caseId, doc.docId, GetSet.getUserId())
            .enqueue(object : Callback<SignedUrlResponse> {
                override fun onResponse(call: Call<SignedUrlResponse>, response: Response<SignedUrlResponse>) {
                    val body = response.body()
                    val url = if (response.isSuccessful && body?.statusCode == 200) AppLinks.safeWebUrl(body.url) else null
                    if (url != null) AppLinks.open(this@CaseDetailActivity, url)
                    else AppUtils.makeToast(body?.message ?: getString(R.string.something_went_wrong))
                }

                override fun onFailure(call: Call<SignedUrlResponse>, t: Throwable) {
                    AppUtils.makeToast(getString(R.string.something_went_wrong))
                }
            })
    }

    private fun shareDocument(doc: CaseDocument, shared: Boolean) {
        val body = hashMapOf<String, Any>("tasker_id" to GetSet.getUserId(), "shared" to shared)
        ApiClient.createWebService(WebApiInterface::class.java)
            .shareCaseDocument(caseId, doc.docId, body)
            .enqueue(object : Callback<BaseResponse> {
                override fun onResponse(call: Call<BaseResponse>, response: Response<BaseResponse>) {
                    val result = response.body()
                    if (!(response.isSuccessful && result?.statusCode == 200)) {
                        AppUtils.makeToast(result?.message ?: getString(R.string.something_went_wrong))
                    }
                    loadCaseDetail()
                }

                override fun onFailure(call: Call<BaseResponse>, t: Throwable) {
                    AppUtils.makeToast(getString(R.string.something_went_wrong))
                    loadCaseDetail()
                }
            })
    }

    inner class DocumentAdapter(private val list: List<CaseDocument>, private val clientLinked: Boolean) :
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
            holder.itemBinding.btnDownload.setOnClickListener { openDocument(item) }
            holder.itemBinding.root.setOnClickListener { openDocument(item) }
            holder.itemBinding.switchShare.setOnCheckedChangeListener(null)
            holder.itemBinding.switchShare.isChecked = item.sharedWithClient
            holder.itemBinding.switchShare.isEnabled = clientLinked
            holder.itemBinding.switchShare.setOnCheckedChangeListener { _, checked -> shareDocument(item, checked) }
        }

        override fun getItemCount(): Int = list.size
    }
}