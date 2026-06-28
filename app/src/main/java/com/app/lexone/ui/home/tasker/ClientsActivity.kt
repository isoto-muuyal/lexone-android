package com.app.lexone.ui.home.tasker

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.app.lexone.R
import com.app.lexone.api.ApiClient
import com.app.lexone.api.WebApiInterface
import com.app.lexone.app.BaseActivity
import com.app.lexone.databinding.ActivityClientsBinding
import com.app.lexone.databinding.ActivityToolbarBinding
import com.app.lexone.databinding.ItemClientBinding
import com.app.lexone.helper.LocaleManager
import com.app.lexone.model.Client
import com.app.lexone.model.ClientsResponse
import com.app.lexone.utils.AppUtils
import com.app.lexone.utils.GetSet
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class ClientsActivity : BaseActivity() {

    private lateinit var binding: ActivityClientsBinding
    lateinit var mContext: Context
    private var adapter: ClientsAdapter? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityClientsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        mContext = this

        initView()
        loadClients()
    }

    private fun initView() {
        val toolbarBinding = ActivityToolbarBinding.bind(binding.toolBar.root)
        toolbarBinding.txtTitle.text = getString(R.string.my_clients)
        if (LocaleManager.isRTL()) toolbarBinding.btnBack.rotation = 180f
        toolbarBinding.btnBack.setOnClickListener { onBackPressed() }

        binding.swipeRefresh.setOnRefreshListener { loadClients() }
    }

    private fun loadClients() {
        binding.swipeRefresh.isRefreshing = true
        ApiClient.createWebService(WebApiInterface::class.java).getClients(GetSet.getUserId())
            .enqueue(object : Callback<ClientsResponse> {
                override fun onResponse(call: Call<ClientsResponse>, response: Response<ClientsResponse>) {
                    binding.swipeRefresh.isRefreshing = false
                    if (response.isSuccessful && response.body() != null) {
                        val clients = response.body()!!.clients
                        if (clients.isEmpty()) {
                            binding.nullLay.parentLay.visibility = View.VISIBLE
                            binding.rvClients.visibility = View.GONE
                        } else {
                            binding.nullLay.parentLay.visibility = View.GONE
                            binding.rvClients.visibility = View.VISIBLE
                            setupAdapter(clients)
                        }
                    }
                }

                override fun onFailure(call: Call<ClientsResponse>, t: Throwable) {
                    binding.swipeRefresh.isRefreshing = false
                    AppUtils.makeToast(getString(R.string.something_went_wrong))
                }
            })
    }

    private fun setupAdapter(clients: List<Client>) {
        adapter = ClientsAdapter(clients) { client ->
            // Go to client detail
            val intent = Intent(this, ClientDetailActivity::class.java)
            intent.putExtra("client_id", client.clientId)
            startActivity(intent)
        }
        binding.rvClients.adapter = adapter
    }

    override fun onNetworkStateChanged(isConnected: Boolean) {}

    inner class ClientsAdapter(
        private val list: List<Client>,
        private val onClick: (Client) -> Unit
    ) : RecyclerView.Adapter<ClientsAdapter.ViewHolder>() {

        inner class ViewHolder(val itemBinding: ItemClientBinding) :
            RecyclerView.ViewHolder(itemBinding.root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            return ViewHolder(
                ItemClientBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            )
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val item = list[position]
            holder.itemBinding.txtName.text = item.name
            holder.itemBinding.txtEmail.text = item.email
            holder.itemBinding.txtCasesCount.text = "${item.caseIds.size} ${getString(R.string.jobs)}"
            holder.itemBinding.root.setOnClickListener { onClick(item) }
        }

        override fun getItemCount(): Int = list.size
    }
}