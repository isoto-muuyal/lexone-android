package com.app.lexone.ui.home.documents

import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.text.format.Formatter
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.RecyclerView
import com.app.lexone.R
import com.app.lexone.api.ApiClient
import com.app.lexone.api.WebApiInterface
import com.app.lexone.databinding.FragmentClientDocumentsBinding
import com.app.lexone.model.BaseResponse
import com.app.lexone.model.ClientDocumentsResponse
import com.app.lexone.model.ClientOwnDocument
import com.app.lexone.model.ClientSharedDocument
import com.app.lexone.model.SignedUrlResponse
import com.app.lexone.utils.AppLinks
import com.app.lexone.utils.AppUtils
import com.google.android.material.tabs.TabLayout
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import timber.log.Timber

/**
 * Client tab "Mis documentos": own files (upload PDF/image/Word, open, delete) and documents the
 * client's lawyers shared in their cases (open only).
 * API: GET/POST user/documents, GET user/documents/{id}/download, DELETE user/documents/{id},
 * GET user/cases/{case_id}/documents/{doc_id}/download. See LexOneWeb-API/Endpoints.md.
 */
class ClientDocumentsFragment : Fragment() {

    private lateinit var binding: FragmentClientDocumentsBinding
    private val api by lazy { ApiClient.createWebService(WebApiInterface::class.java) }
    private var mine: List<ClientOwnDocument> = emptyList()
    private var shared: List<ClientSharedDocument> = emptyList()
    private var busy = false

    private val pickFile = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { upload(it) }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        binding = FragmentClientDocumentsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.toolBar.txtTitle.text = getString(R.string.my_documents)
        binding.toolBar.btnBack.visibility = View.INVISIBLE
        binding.toolBar.btnSettings.visibility = View.VISIBLE
        binding.toolBar.btnSettings.setImageResource(R.drawable.plus)
        binding.toolBar.btnSettings.setOnClickListener { pickFile.launch(ALLOWED_TYPES) }

        binding.tabs.addTab(binding.tabs.newTab().setText(R.string.documents_mine))
        binding.tabs.addTab(binding.tabs.newTab().setText(R.string.documents_shared))
        binding.tabs.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) = render()
            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })
        load()
    }

    override fun onHiddenChanged(hidden: Boolean) {
        super.onHiddenChanged(hidden)
        if (!hidden && ::binding.isInitialized) load()
    }

    private val showingMine get() = binding.tabs.selectedTabPosition != 1

    private fun setLoading(loading: Boolean) {
        busy = loading
        binding.progress.visibility = if (loading) View.VISIBLE else View.GONE
    }

    private fun load() {
        setLoading(true)
        api.getClientDocuments().enqueue(object : Callback<ClientDocumentsResponse> {
            override fun onResponse(call: Call<ClientDocumentsResponse>, response: Response<ClientDocumentsResponse>) {
                if (!isAdded) return
                setLoading(false)
                val body = response.body()
                if (response.isSuccessful && body?.statusCode == 200) {
                    mine = body.myDocuments.orEmpty()
                    shared = body.sharedDocuments.orEmpty()
                } else {
                    AppUtils.makeToast(body?.message ?: getString(R.string.something_went_wrong))
                }
                render()
            }

            override fun onFailure(call: Call<ClientDocumentsResponse>, t: Throwable) {
                if (!isAdded) return
                Timber.e(t, "client documents failed")
                setLoading(false)
                AppUtils.makeToast(getString(R.string.something_went_wrong))
                render()
            }
        })
    }

    private fun render() {
        val rows: List<Row> = if (showingMine) {
            mine.map { doc ->
                Row(doc.fileName.orEmpty(),
                    listOfNotNull(doc.createdAt?.take(10), doc.sizeBytes?.let { Formatter.formatShortFileSize(requireContext(), it) }).joinToString(" · "),
                    onOpen = { openUrl(api.getClientDocumentUrl(doc.documentId)) },
                    onLongPress = { confirmDelete(doc) })
            }
        } else {
            shared.map { doc ->
                Row(doc.fileName.orEmpty(),
                    listOfNotNull(doc.lawyerName, doc.referenceId, doc.date?.take(10)).filter { it.isNotBlank() }.joinToString(" · "),
                    onOpen = { openUrl(api.getSharedDocumentUrl(doc.caseId, doc.docId)) },
                    onLongPress = null)
            }
        }
        binding.rvDocuments.adapter = RowAdapter(rows)
        binding.txtEmpty.text = getString(if (showingMine) R.string.documents_empty_mine else R.string.documents_empty_shared)
        binding.txtEmpty.visibility = if (rows.isEmpty() && !busy) View.VISIBLE else View.GONE
    }

    private fun upload(uri: Uri) {
        if (busy) return
        val resolver = requireContext().contentResolver
        var name = "documento"
        var size = -1L
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                cursor.getString(0)?.let { name = it }
                if (!cursor.isNull(1)) size = cursor.getLong(1)
            }
        }
        if (size > MAX_BYTES) {
            AppUtils.makeToast(getString(R.string.documents_too_big))
            return
        }
        val bytes = try {
            resolver.openInputStream(uri)?.use { it.readBytes() }
        } catch (e: Exception) {
            Timber.e(e, "read document failed")
            null
        }
        if (bytes == null || bytes.size > MAX_BYTES) {
            AppUtils.makeToast(getString(if (bytes == null) R.string.something_went_wrong else R.string.documents_too_big))
            return
        }
        val mime = resolver.getType(uri) ?: "application/octet-stream"
        val part = MultipartBody.Part.createFormData("file", name, bytes.toRequestBody(mime.toMediaTypeOrNull()))
        setLoading(true)
        api.uploadClientDocument(part).enqueue(object : Callback<BaseResponse> {
            override fun onResponse(call: Call<BaseResponse>, response: Response<BaseResponse>) {
                if (!isAdded) return
                setLoading(false)
                val body = response.body()
                if (!(response.isSuccessful && body?.statusCode == 200)) {
                    AppUtils.makeToast(body?.message ?: getString(R.string.something_went_wrong))
                }
                binding.tabs.getTabAt(0)?.select()
                load()
            }

            override fun onFailure(call: Call<BaseResponse>, t: Throwable) {
                if (!isAdded) return
                Timber.e(t, "upload document failed")
                setLoading(false)
                AppUtils.makeToast(getString(R.string.something_went_wrong))
            }
        })
    }

    private fun openUrl(call: Call<SignedUrlResponse>) {
        if (busy) return
        setLoading(true)
        call.enqueue(object : Callback<SignedUrlResponse> {
            override fun onResponse(call: Call<SignedUrlResponse>, response: Response<SignedUrlResponse>) {
                if (!isAdded) return
                setLoading(false)
                val body = response.body()
                val url = if (response.isSuccessful && body?.statusCode == 200) AppLinks.safeWebUrl(body.url) else null
                if (url != null) AppLinks.open(requireContext(), url)
                else AppUtils.makeToast(body?.message ?: getString(R.string.something_went_wrong))
            }

            override fun onFailure(call: Call<SignedUrlResponse>, t: Throwable) {
                if (!isAdded) return
                Timber.e(t, "document url failed")
                setLoading(false)
                AppUtils.makeToast(getString(R.string.something_went_wrong))
            }
        })
    }

    private fun confirmDelete(doc: ClientOwnDocument) {
        AlertDialog.Builder(requireContext())
            .setTitle(doc.fileName)
            .setMessage(R.string.documents_delete_confirm)
            .setNegativeButton(R.string.no, null)
            .setPositiveButton(R.string.yes) { _, _ ->
                api.deleteClientDocument(doc.documentId).enqueue(object : Callback<BaseResponse> {
                    override fun onResponse(call: Call<BaseResponse>, response: Response<BaseResponse>) {
                        if (isAdded) load()
                    }

                    override fun onFailure(call: Call<BaseResponse>, t: Throwable) {
                        if (!isAdded) return
                        Timber.e(t, "delete document failed")
                        AppUtils.makeToast(getString(R.string.something_went_wrong))
                    }
                })
            }
            .show()
    }

    private data class Row(val title: String, val subtitle: String, val onOpen: () -> Unit, val onLongPress: (() -> Unit)?)

    private inner class RowAdapter(private val rows: List<Row>) : RecyclerView.Adapter<RowAdapter.Holder>() {
        inner class Holder(view: View) : RecyclerView.ViewHolder(view) {
            val title: TextView = view.findViewById(android.R.id.text1)
            val subtitle: TextView = view.findViewById(android.R.id.text2)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
            val view = LayoutInflater.from(parent.context).inflate(android.R.layout.simple_list_item_2, parent, false)
            return Holder(view)
        }

        override fun onBindViewHolder(holder: Holder, position: Int) {
            val row = rows[position]
            holder.title.text = row.title
            holder.title.setTextColor(ContextCompat.getColor(holder.itemView.context, R.color.colorBlack))
            holder.subtitle.text = row.subtitle
            holder.subtitle.setTextColor(ContextCompat.getColor(holder.itemView.context, R.color.colorSecondaryText))
            holder.itemView.setOnClickListener { row.onOpen() }
            holder.itemView.setOnLongClickListener {
                row.onLongPress?.invoke()
                row.onLongPress != null
            }
        }

        override fun getItemCount(): Int = rows.size
    }

    companion object {
        private const val MAX_BYTES = 25L * 1024 * 1024
        private val ALLOWED_TYPES = arrayOf(
            "application/pdf", "image/jpeg", "image/png", "image/heic",
            "application/msword",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
        )
    }
}
