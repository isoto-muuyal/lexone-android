package com.app.lexone.ui.account

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.app.lexone.R
import androidx.appcompat.app.AlertDialog
import com.app.lexone.databinding.DialogPinEntryBinding
import com.app.lexone.api.ApiClient
import com.app.lexone.api.WebApiInterface
import com.app.lexone.app.BaseActivity
import com.app.lexone.databinding.ActivityOfficeStaffBinding
import com.app.lexone.databinding.ActivityToolbarBinding
import com.app.lexone.databinding.ItemOfficeStaffBinding
import com.app.lexone.helper.LocaleManager
import com.app.lexone.model.DespachoRosterResponse
import com.app.lexone.ui.home.HomeActivity
import com.app.lexone.utils.AppUtils
import com.app.lexone.utils.Constants
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class OfficeStaffActivity : BaseActivity() {

    private lateinit var binding: ActivityOfficeStaffBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOfficeStaffBinding.inflate(layoutInflater)
        setContentView(binding.root)

        initView()
        getRoster()
    }

    private fun initView() {
        val toolbarBinding = ActivityToolbarBinding.bind(binding.toolBar.root)
        toolbarBinding.txtTitle.text = getString(R.string.i_am_legal_office)
        if (LocaleManager.isRTL()) toolbarBinding.btnBack.rotation = 180f
        toolbarBinding.btnBack.setOnClickListener { onBackPressed() }
    }

    private fun getRoster() {
        val call = ApiClient.createWebService(WebApiInterface::class.java).getDespachoRoster()
        call.enqueue(object : Callback<DespachoRosterResponse> {
            override fun onResponse(
                call: Call<DespachoRosterResponse>,
                response: Response<DespachoRosterResponse>
            ) {
                if (response.isSuccessful && response.body() != null) {
                    val roster = response.body()!!
                    setupList(roster)
                }
            }

            override fun onFailure(call: Call<DespachoRosterResponse>, t: Throwable) {
                AppUtils.makeToast(getString(R.string.something_went_wrong))
            }
        })
    }

    private fun setupList(roster: DespachoRosterResponse) {
        val staffList = mutableListOf<StaffMember>()
        staffList.add(StaffMember(roster.assistant.name, false, roster.assistant.userId, true))
        // lawyers and staff both sign in with their own PIN (despacho/lawyersignin)
        RosterLabels.members(roster).forEach {
            staffList.add(StaffMember(RosterLabels.label(this, it), false, it.userId, false))
        }

        binding.rvStaff.adapter = StaffAdapter(staffList) { member ->
            showPinDialog(member)
        }
    }

    private fun showPinDialog(member: StaffMember) {
        val dialogBinding = DialogPinEntryBinding.inflate(layoutInflater)
        val dialog = AlertDialog.Builder(this)
            .setView(dialogBinding.root)
            .create()

        dialogBinding.txtSubtitle.text = "Signing in as ${member.name.substringBefore('\n')}"

        dialogBinding.btnSubmit.setOnClickListener {
            val pin = dialogBinding.edtPin.text.toString()
            if (pin.length != 4) return@setOnClickListener

            if (member.isAssistant) {
                callAssistantSignIn(pin, dialog)
            } else {
                callLawyerSignIn(member.id, pin, dialog)
            }
        }
        dialog.show()
    }

    private fun callAssistantSignIn(pin: String, dialog: AlertDialog) {
        val params = HashMap<String, String>()
        params["pin"] = pin
        
        ApiClient.createWebService(WebApiInterface::class.java).despachoAssistantSignIn(params)
            .enqueue(object : Callback<com.app.lexone.model.ProfileResponse> {
                override fun onResponse(
                    call: Call<com.app.lexone.model.ProfileResponse>,
                    response: Response<com.app.lexone.model.ProfileResponse>
                ) {
                    if (response.isSuccessful && response.body()?.statusCode == 200) {
                        dialog.dismiss()
                        val profile = response.body()!!
                        com.app.lexone.utils.PrefUtils.save(Constants.TAG_USER_ID, profile.userId)
                        com.app.lexone.utils.PrefUtils.save(com.app.lexone.api.ApiConstants.TAG_AUTHORIZATION, profile.accessToken)
                        com.app.lexone.utils.PrefUtils.save(Constants.TAG_USER_TYPE, Constants.TAG_DESPACHO)
                        
                        val intent = Intent(this@OfficeStaffActivity, HomeActivity::class.java)
                        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK)
                        startActivity(intent)
                        finish()
                    } else {
                        AppUtils.makeToast("Invalid PIN")
                    }
                }
                override fun onFailure(call: Call<com.app.lexone.model.ProfileResponse>, t: Throwable) {
                    AppUtils.makeToast("Assistant signin failed")
                }
            })
    }

    private fun callLawyerSignIn(taskerId: String, pin: String, dialog: AlertDialog) {
        val params = HashMap<String, String>()
        params["tasker_id"] = taskerId
        params["pin"] = pin
        
        ApiClient.createWebService(WebApiInterface::class.java).despachoLawyerSignIn(params)
            .enqueue(object : Callback<com.app.lexone.model.ProfileResponse> {
                override fun onResponse(
                    call: Call<com.app.lexone.model.ProfileResponse>,
                    response: Response<com.app.lexone.model.ProfileResponse>
                ) {
                    if (response.isSuccessful && response.body()?.statusCode == 200) {
                        dialog.dismiss()
                        val profile = response.body()!!
                        com.app.lexone.utils.PrefUtils.save(Constants.TAG_USER_ID, profile.userId)
                        com.app.lexone.utils.PrefUtils.save(com.app.lexone.api.ApiConstants.TAG_AUTHORIZATION, profile.accessToken)
                        com.app.lexone.utils.PrefUtils.save(Constants.TAG_USER_TYPE, Constants.TAG_TASKER)
                        
                        val intent = Intent(this@OfficeStaffActivity, HomeActivity::class.java)
                        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK)
                        startActivity(intent)
                        finish()
                    } else {
                        AppUtils.makeToast("Invalid PIN")
                    }
                }

                override fun onFailure(call: Call<com.app.lexone.model.ProfileResponse>, t: Throwable) {
                    AppUtils.makeToast("Lawyer signin failed")
                }
            })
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

    data class StaffMember(val name: String, val hasPin: Boolean, val id: String, val isAssistant: Boolean)
}