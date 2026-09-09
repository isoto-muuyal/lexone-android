package com.app.lexone.ui.home.tasker

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.RecyclerView
import com.app.lexone.api.ApiClient
import com.app.lexone.api.WebApiInterface
import com.app.lexone.databinding.FragmentDespachoDashboardBinding
import com.app.lexone.databinding.ItemOfficeStaffBinding
import com.app.lexone.model.DespachoRosterResponse
import com.app.lexone.ui.account.AddLawyerActivity
import com.app.lexone.ui.home.HomeActivity
import com.app.lexone.utils.AppUtils
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class DespachoDashboardFragment : Fragment() {

    private lateinit var binding: FragmentDespachoDashboardBinding
    private lateinit var activity: HomeActivity

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentDespachoDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        activity = requireActivity() as HomeActivity

        initView()
        loadLawyers()
    }

    private fun initView() {
        binding.swipeRefresh.setOnRefreshListener { loadLawyers() }
        binding.btnAddLawyer.setOnClickListener {
            val intent = Intent(activity, AddLawyerActivity::class.java)
            startActivity(intent)
        }
    }

    private fun loadLawyers() {
        binding.swipeRefresh.isRefreshing = true
        ApiClient.createWebService(WebApiInterface::class.java).getDespachoRoster()
            .enqueue(object : Callback<DespachoRosterResponse> {
                override fun onResponse(
                    call: Call<DespachoRosterResponse>,
                    response: Response<DespachoRosterResponse>
                ) {
                    binding.swipeRefresh.isRefreshing = false
                    if (response.isSuccessful && response.body() != null) {
                        setupList(response.body()!!.lawyers)
                    }
                }

                override fun onFailure(call: Call<DespachoRosterResponse>, t: Throwable) {
                    binding.swipeRefresh.isRefreshing = false
                    AppUtils.makeToast("Failed to load roster")
                }
            })
    }

    private fun setupList(lawyers: List<DespachoRosterResponse.LawyerRoster>) {
        binding.rvLawyers.adapter = object : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
                val itemBinding = ItemOfficeStaffBinding.inflate(LayoutInflater.from(parent.context), parent, false)
                return object : RecyclerView.ViewHolder(itemBinding.root) {}
            }

            override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
                val item = lawyers[position]
                val itemBinding = ItemOfficeStaffBinding.bind(holder.itemView)
                itemBinding.txtName.text = item.name
                itemBinding.ivPin.visibility = View.GONE
            }

            override fun getItemCount(): Int = lawyers.size
        }
    }
}