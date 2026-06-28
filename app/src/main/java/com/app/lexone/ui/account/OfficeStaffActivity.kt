package com.app.lexone.ui.account

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.app.lexone.R
import com.app.lexone.app.BaseActivity
import com.app.lexone.databinding.ActivityOfficeStaffBinding
import com.app.lexone.databinding.ActivityToolbarBinding
import com.app.lexone.databinding.ItemOfficeStaffBinding
import com.app.lexone.helper.LocaleManager
import com.app.lexone.ui.home.HomeActivity
import com.app.lexone.utils.Constants

class OfficeStaffActivity : BaseActivity() {

    private lateinit var binding: ActivityOfficeStaffBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOfficeStaffBinding.inflate(layoutInflater)
        setContentView(binding.root)

        initView()
    }

    private fun initView() {
        val toolbarBinding = ActivityToolbarBinding.bind(binding.toolBar.root)
        toolbarBinding.txtTitle.text = getString(R.string.i_am_legal_office)
        if (LocaleManager.isRTL()) toolbarBinding.btnBack.rotation = 180f
        toolbarBinding.btnBack.setOnClickListener { onBackPressed() }

        val staffList = listOf(
            StaffMember("Abogado Pepe", true),
            StaffMember("Abogado Juan", false),
            StaffMember("Asistente", false)
        )

        binding.rvStaff.adapter = StaffAdapter(staffList) { member ->
            val intent = Intent(this, HomeActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
        }
    }

    override fun onNetworkStateChanged(isConnected: Boolean) {}

    inner class StaffAdapter(
        private val list: List<StaffMember>,
        private val onClick: (StaffMember) -> Unit
    ) : RecyclerView.Adapter<StaffAdapter.ViewHolder>() {

        inner class ViewHolder(val itemBinding: ItemOfficeStaffBinding) :
            RecyclerView.ViewHolder(itemBinding.root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            return ViewHolder(
                ItemOfficeStaffBinding.inflate(
                    LayoutInflater.from(parent.context),
                    parent,
                    false
                )
            )
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val item = list[position]
            holder.itemBinding.txtName.text = item.name
            holder.itemBinding.ivPin.visibility = if (item.hasPin) View.VISIBLE else View.GONE
            holder.itemBinding.root.setOnClickListener { onClick(item) }
        }

        override fun getItemCount(): Int = list.size
    }

    data class StaffMember(val name: String, val hasPin: Boolean)
}