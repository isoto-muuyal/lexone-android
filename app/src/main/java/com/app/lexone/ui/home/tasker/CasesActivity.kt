package com.app.lexone.ui.home.tasker

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.app.lexone.R
import com.app.lexone.api.ApiClient
import com.app.lexone.api.WebApiInterface
import com.app.lexone.app.BaseActivity
import com.app.lexone.databinding.ActivityCasesBinding
import com.app.lexone.databinding.ActivityToolbarBinding
import com.app.lexone.databinding.ItemCaseBinding
import com.app.lexone.helper.LocaleManager
import com.app.lexone.model.Case
import com.app.lexone.model.CasesResponse
import com.app.lexone.utils.AppUtils
import com.app.lexone.utils.GetSet
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class CasesActivity : BaseActivity() {

    private lateinit var binding: ActivityCasesBinding
    lateinit var mContext: Context
    private var adapter: CasesAdapter? = null
    private var allCases = mutableListOf<Case>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCasesBinding.inflate(layoutInflater)
        setContentView(binding.root)
        mContext = this

        initView()
        loadCases()
        
        if (intent.getBooleanExtra("search_focus", false)) {
            binding.edtSearch.requestFocus()
            AppUtils.showKeyboard(this, binding.edtSearch)
        }
    }

    private fun initView() {
        val toolbarBinding = ActivityToolbarBinding.bind(binding.toolBar.root)
        toolbarBinding.txtTitle.text = getString(R.string.my_tasks)
        if (LocaleManager.isRTL()) toolbarBinding.btnBack.rotation = 180f
        toolbarBinding.btnBack.setOnClickListener { onBackPressed() }

        binding.swipeRefresh.setOnRefreshListener { loadCases() }
        
        binding.btnAddCase.setOnClickListener {
            // Go to create case
            val intent = Intent(this, CreateCaseActivity::class.java)
            startActivity(intent)
        }

        binding.edtSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filterCases(s.toString())
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun loadCases() {
        binding.swipeRefresh.isRefreshing = true
        ApiClient.createWebService(WebApiInterface::class.java).getCases(GetSet.getUserId())
            .enqueue(object : Callback<CasesResponse> {
                override fun onResponse(call: Call<CasesResponse>, response: Response<CasesResponse>) {
                    binding.swipeRefresh.isRefreshing = false
                    if (response.isSuccessful && response.body() != null) {
                        allCases = response.body()!!.cases.toMutableList()
                        if (allCases.isEmpty()) {
                            binding.nullLay.parentLay.visibility = View.VISIBLE
                            binding.rvCases.visibility = View.GONE
                        } else {
                            binding.nullLay.parentLay.visibility = View.GONE
                            binding.rvCases.visibility = View.VISIBLE
                            filterCases(binding.edtSearch.text.toString())
                        }
                    }
                }

                override fun onFailure(call: Call<CasesResponse>, t: Throwable) {
                    binding.swipeRefresh.isRefreshing = false
                    AppUtils.makeToast(getString(R.string.something_went_wrong))
                }
            })
    }

    private fun filterCases(query: String) {
        val filtered = if (query.isEmpty()) {
            allCases
        } else {
            val words = query.lowercase().split(" ").filter { it.isNotEmpty() }
            allCases.filter { cas ->
                words.any { word ->
                    cas.referenceId.lowercase().contains(word) ||
                    (cas.description?.lowercase()?.contains(word) ?: false) ||
                    (cas.clientName?.lowercase()?.contains(word) ?: false)
                }
            }
        }
        setupAdapter(filtered)
    }

    private fun setupAdapter(cases: List<Case>) {
        adapter = CasesAdapter(cases) { cas ->
            val intent = Intent(this, CaseDetailActivity::class.java)
            intent.putExtra("case_id", cas.caseId)
            startActivity(intent)
        }
        binding.rvCases.adapter = adapter
    }

    override fun onNetworkStateChanged(isConnected: Boolean) {}

    inner class CasesAdapter(
        private val list: List<Case>,
        private val onClick: (Case) -> Unit
    ) : RecyclerView.Adapter<CasesAdapter.ViewHolder>() {

        inner class ViewHolder(val itemBinding: ItemCaseBinding) :
            RecyclerView.ViewHolder(itemBinding.root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            return ViewHolder(
                ItemCaseBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            )
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val item = list[position]
            holder.itemBinding.txtReference.text = item.referenceId
            holder.itemBinding.txtStatus.text = item.status.uppercase()
            holder.itemBinding.txtClient.text = "Client: ${item.clientName ?: "N/A"}"
            holder.itemBinding.txtDate.text = item.createdDate
            holder.itemBinding.txtDocsCount.text = "${item.documents.size} Documents"
            holder.itemBinding.root.setOnClickListener { onClick(item) }
        }

        override fun getItemCount(): Int = list.size
    }
}